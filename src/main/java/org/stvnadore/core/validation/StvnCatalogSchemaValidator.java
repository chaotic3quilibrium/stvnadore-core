package org.stvnadore.core.validation;

import org.jspecify.annotations.NullMarked;
import org.stvnadore.core.StvnCompilationResult;
import org.stvnadore.core.StvnCompiler;
import org.stvnadore.core.StvnDiagnostic;
import org.stvnadore.core.StvnDiagnostic.DiagnosticSeverity;
import org.stvnadore.core.StvnParserConfig;
import org.stvnadore.core.StvnSchemaFlattener;
import org.stvnadore.core.StvnVocabulary;
import org.stvnadore.core.binary.SchemaIdentityStrategy;
import org.stvnadore.core.binary.StvnBinaryDecoder;
import org.stvnadore.core.binary.StvnBinaryDecoder.RootPointer;
import org.stvnadore.core.ir.StvnDefsCatalog;
import org.stvnadore.core.ir.StvnDocument;
import org.stvnadore.core.ir.StvnDocumentKind;
import org.stvnadore.core.ir.StvnDocumentMeta;
import org.stvnadore.core.ir.StvnDocumentMeta.SourceSpan;
import org.stvnadore.core.ir.StvnSchema;
import org.stvnadore.core.lowering.StvnDefsLowerer;
import org.stvnadore.core.lowering.StvnPayloadLowerer;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shared Tier 1 Pure-IR validator enforcing Repository Perimeter, Gate 1 (filename and extension
 * hygiene), and Gate 2 (explicit {@code :meta} identity, stem parity, and flat {@code #DEFS}
 * purity) rules strictly within normative diagnostic codes {@code E001}–{@code E040} and
 * {@code W001}–{@code W003}.
 * <p>
 * Guarantees 1:1 diagnostic code, symbolic identifier, {@code 0}-based Unicode Scalar Value (USV)
 * coordinate span, and Simplified Technical English (STE) message parity across server HTTP
 * {@code 422} ingress, CLI {@code stvn-repo} pre-flight checks, and IntelliJ IDEA schema
 * publishing actions.
 *
 * @since 2.1.0
 */
@NullMarked
public final class StvnCatalogSchemaValidator {

  /** Symbolic diagnostic identifier for missing or mismatched schema identity ({@code E031}). */
  public static final String ERR_SCHEMA_IDENTITY_MISMATCH = StvnVocabulary.ERR_SCHEMA_IDENTITY_MISMATCH;

  /** Symbolic diagnostic identifier for slot-1 filename domain mismatch ({@code E033}). */
  public static final String ERR_DOCUMENT_DOMAIN_MISMATCH = StvnVocabulary.ERR_DOCUMENT_DOMAIN_MISMATCH;

  /** Symbolic diagnostic identifier for non-ephemeral binary schema upload strategies ({@code E028}). */
  public static final String ERR_UNSUPPORTED_STRATEGY = StvnVocabulary.ERR_UNSUPPORTED_STRATEGY;

  private static final Pattern POSIX_STEM_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]{1,64}$");
  private static final Pattern QUOTED_INCLUDE_LITERAL_PATTERN =
      Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*\\.(?:stvn_di|stvn_d))\"");

  private StvnCatalogSchemaValidator() {
    // Non-instantiable stateless validator
  }

  /**
   * Validates a flat textual {@code .stvn_d} schema submission for repository catalog ingress.
   *
   * @param sourceText       the raw UTF-8 STVN schema text
   * @param targetSchemaName the submitted filename or path (for example {@code "orders.commerce.stvn_d"})
   * @return a {@link CatalogValidationOutcome.Valid} or {@link CatalogValidationOutcome.Rejected} outcome
   */
  public static CatalogValidationOutcome validateForRepository(
      String sourceText,
      String targetSchemaName
  ) {
    String normPath = StvnSchemaFlattener.normalizePath(targetSchemaName);
    String fileName = extractBasename(normPath);

    Optional<CatalogValidationOutcome.Rejected> perimeterRejection =
        checkTextPerimeterBounds(sourceText, normPath);
    if (perimeterRejection.isPresent()) {
      return perimeterRejection.get();
    }

    StvnCompilationResult<StvnDocument> compileResult = StvnCompiler.compile(
        sourceText,
        normPath,
        StvnParserConfig.DEFAULT
    );
    SourceSpan rootAnchorSpan = StvnDefsLowerer.findRootAnchorSourceSpan(sourceText);
    return validateCompiledHermeticSchema(
        normPath,
        fileName,
        sourceText,
        StvnVocabulary.EXT_STVN_D,
        rootAnchorSpan,
        compileResult
    );
  }

  /**
   * Validates a binary Strategy {@code 0x08} ({@code SelfDescribingSchema}) {@code .stvn_bd} frame
   * for repository catalog ingress.
   *
   * @param binaryPayload    the raw binary {@code .stvn_bd} frame bytes
   * @param targetSchemaName the submitted filename or path (for example {@code "orders.commerce.stvn_bd"})
   * @return a {@link CatalogValidationOutcome.Valid} or {@link CatalogValidationOutcome.Rejected} outcome
   */
  public static CatalogValidationOutcome validateBinaryForRepository(
      byte[] binaryPayload,
      String targetSchemaName
  ) {
    String normPath = StvnSchemaFlattener.normalizePath(targetSchemaName);
    String fileName = extractBasename(normPath);

    if (binaryPayload.length == 0) {
      return singleError(
          "Binary payload must not be empty",
          1, 0, 0, 0,
          "E028",
          StvnVocabulary.ERR_MALFORMED_PAYLOAD,
          normPath
      );
    }

    if (binaryPayload.length > StvnVocabulary.MAX_WIRE_UTF8_FRAME_BYTES) {
      return singleError(
          "Binary payload exceeds maximum wire frame size: " + StvnVocabulary.MAX_WIRE_UTF8_FRAME_BYTES + " bytes",
          1, 0, StvnVocabulary.MAX_WIRE_UTF8_FRAME_BYTES, binaryPayload.length,
          "E012",
          DiagnosticBag.ERR_CAPACITY_OVERFLOW,
          normPath
      );
    }

    if (binaryPayload.length < 5
        || binaryPayload[0] != (byte) 'S'
        || binaryPayload[1] != (byte) 'T'
        || binaryPayload[2] != (byte) 'V'
        || binaryPayload[3] != (byte) 'N') {
      return singleError(
          "Invalid STVN binary header: magic preamble must equal 'STVN'",
          1, 0, 0, Math.min(4, binaryPayload.length),
          "E028",
          StvnVocabulary.ERR_MALFORMED_PAYLOAD,
          normPath
      );
    }

    int strategyCode = binaryPayload[4] & 0x0F;
    if (strategyCode != 0x08) {
      return singleError(
          "Binary schema uploads must use Ephemeral Strategy (0x8); received: 0x"
              + Integer.toHexString(strategyCode).toUpperCase(Locale.ROOT),
          1, 4, 4, 5,
          "E028",
          ERR_UNSUPPORTED_STRATEGY,
          normPath
      );
    }

    RootPointer root;
    try {
      root = StvnBinaryDecoder.open(ByteBuffer.wrap(binaryPayload));
    } catch (RuntimeException decodeEx) {
      String detail = Optional.ofNullable(decodeEx.getMessage())
          .filter(m -> !m.isEmpty())
          .orElse("invalid frame");
      return singleError(
          "Binary frame decode failed: " + detail,
          1, 0, 0, binaryPayload.length,
          "E028",
          StvnVocabulary.ERR_MALFORMED_PAYLOAD,
          normPath
      );
    }

    if (root.context().identityStrategy().isEmpty()
        || !(root.context().identityStrategy().get() instanceof SchemaIdentityStrategy.SelfDescribingSchema self)) {
      return singleError(
          "Binary schema uploads must use Ephemeral Strategy (0x8); received: 0x"
              + Integer.toHexString(strategyCode).toUpperCase(Locale.ROOT),
          1, 4, 4, 5,
          "E028",
          ERR_UNSUPPORTED_STRATEGY,
          normPath
      );
    }

    String innerSourceText = self.schemaSourceText();
    int innerUsvCount = innerSourceText.codePointCount(0, innerSourceText.length());
    if (BigInteger.valueOf(innerUsvCount).compareTo(StvnVocabulary.DEFAULT_MAX_SIZE) > 0) {
      int bound = StvnVocabulary.DEFAULT_MAX_SIZE.intValueExact();
      return singleError(
          "Embedded schema exceeds maximum character cardinality: " + StvnVocabulary.DEFAULT_MAX_SIZE + " code points",
          1, 0, Math.min(bound, innerUsvCount), innerUsvCount,
          "E012",
          DiagnosticBag.ERR_CAPACITY_OVERFLOW,
          normPath
      );
    }

    StvnCompilationResult<StvnDocument> compileResult = StvnCompiler.compile(
        binaryPayload,
        normPath,
        StvnParserConfig.DEFAULT
    );
    if (!compileResult.hasErrors()) {
      try {
        RootPointer rawSlotRoot = new RootPointer(
            new StvnBinaryDecoder.DecodeContext(
                root.context().buffer(),
                root.context().offsetSize(),
                Optional.empty(),
                root.context().encodingStrategy(),
                root.context().payloadStart(),
                root.context().meta(),
                root.context().headerSpans()
            ),
            root.rootOffset(),
            Optional.empty(),
            root.meta()
        );
        String outlinedSourceText = StvnBinaryDecoder.extractDefinitionsSource(rawSlotRoot);
        if (!innerSourceText.equals(outlinedSourceText)) {
          String flattenerEntry = fileName.endsWith(StvnVocabulary.EXT_STVN_BD)
              ? fileName.substring(0, fileName.length() - StvnVocabulary.EXT_STVN_BD.length())
                  + StvnVocabulary.EXT_STVN_D
              : fileName;
          StvnCompilationResult<StvnDocument> headerCompiled = StvnCompiler.compile(
              innerSourceText,
              flattenerEntry,
              StvnParserConfig.DEFAULT
          );
          if (headerCompiled.hasErrors()) {
            List<StvnDiagnostic> errs = headerCompiled.diagnostics().stream()
                .filter(d -> d.severity() == DiagnosticSeverity.ERROR)
                .toList();
            List<StvnDiagnostic> warns = headerCompiled.diagnostics().stream()
                .filter(d -> d.severity() == DiagnosticSeverity.WARNING)
                .toList();
            return new CatalogValidationOutcome.Rejected(errs, warns);
          }
          String flatHeader = StvnSchemaFlattener.flatten(
              Map.of(flattenerEntry, innerSourceText),
              flattenerEntry
          );
          String flatOutlined = StvnSchemaFlattener.flatten(
              Map.of(flattenerEntry, outlinedSourceText),
              flattenerEntry
          );
          if (!flatHeader.equals(flatOutlined)) {
            return singleError(
                "Binary Strategy 0x8 self-describing schema text diverges from outlined definitions payload",
                1, 0, 0, binaryPayload.length,
                "E028",
                StvnVocabulary.ERR_MALFORMED_PAYLOAD,
                normPath
            );
          }
        }
      } catch (RuntimeException extractEx) {
        String detail = Optional.ofNullable(extractEx.getMessage())
            .filter(m -> !m.isEmpty())
            .orElse("corrupt binary definitions slot");
        return singleError(
            "Failed to extract outlined definitions payload: " + detail,
            1, 0, 0, binaryPayload.length,
            "E028",
            StvnVocabulary.ERR_MALFORMED_PAYLOAD,
            normPath
        );
      }
    }

    SourceSpan binaryControlSpan = root.headerSpans().metaControlSpan();
    return validateCompiledHermeticSchema(
        normPath,
        fileName,
        innerSourceText,
        StvnVocabulary.EXT_STVN_BD,
        binaryControlSpan,
        compileResult
    );
  }

  /**
   * Validates and prepares either a flat {@code .stvn_d} schema (preserving authored comments and
   * layout) or a modular {@code .stvn_di} schema dependency graph (flattening and pretty-projecting
   * into {@code <name>.<domain>.stvn_d}) from an in-memory virtual workspace.
   *
   * @param workspace      map of virtual file paths to raw UTF-8 STVN contents
   * @param entryPointPath the path of the root {@code .stvn_d} or {@code .stvn_di} file inside {@code workspace}
   * @return a {@link CatalogValidationOutcome.Valid} carrying the exact publishable {@code .stvn_d} text and 64-hex {@code casHash},
   *         or {@link CatalogValidationOutcome.Rejected} with {@code 0}-based USV diagnostics on the authored files
   * @throws IllegalArgumentException if {@code entryPointPath} is absent from {@code workspace}
   */
  public static CatalogValidationOutcome prepareForPublication(
      Map<String, String> workspace,
      String entryPointPath
  ) {
    Map<String, String> normalizedWorkspace = new LinkedHashMap<>();
    for (var entry : workspace.entrySet()) {
      normalizedWorkspace.put(StvnSchemaFlattener.normalizePath(entry.getKey()), entry.getValue());
    }
    String normEntry = StvnSchemaFlattener.normalizePath(entryPointPath);
    if (!normalizedWorkspace.containsKey(normEntry)) {
      throw new IllegalArgumentException("Entry point path not found in workspace: " + entryPointPath);
    }

    String rootSource = normalizedWorkspace.get(normEntry);
    String fileName = extractBasename(normEntry);
    if (!fileName.endsWith(StvnVocabulary.EXT_STVN_DI)) {
      return validateForRepository(rootSource, normEntry);
    }

    for (var entry : normalizedWorkspace.entrySet()) {
      Optional<CatalogValidationOutcome.Rejected> modPerimeter =
          checkTextPerimeterBounds(entry.getValue(), entry.getKey());
      if (modPerimeter.isPresent()) {
        return modPerimeter.get();
      }
    }

    StvnCompilationResult<StvnDocument> modularCompile = StvnCompiler.compileInWorkspace(
        normalizedWorkspace,
        normEntry,
        StvnParserConfig.DEFAULT
    );
    SourceSpan rootAnchorSpan = StvnDefsLowerer.findRootAnchorSourceSpan(rootSource);

    if (modularCompile.hasErrors()) {
      return rejectFromCompilerDiagnostics(modularCompile.diagnostics(), normEntry);
    }

    Optional<StvnDocument> docOpt = modularCompile.document();
    if (docOpt.isEmpty() || docOpt.get().meta().isEmpty()) {
      return singleError(
          "Mandatory " + StvnVocabulary.KEYWORD_META + " block missing from definitions schema: " + fileName,
          rootAnchorSpan.line(),
          rootAnchorSpan.column(),
          rootAnchorSpan.startOffset(),
          rootAnchorSpan.endOffset(),
          "E031",
          ERR_SCHEMA_IDENTITY_MISMATCH,
          normEntry
      );
    }

    StvnDocument modularDoc = docOpt.get();
    StvnDocumentMeta meta = modularDoc.meta().get();
    SourceSpan metaKeywordSpan = meta.keywordSpan().or(meta::sourceSpan).orElse(rootAnchorSpan);

    List<StvnDiagnostic> gate2Errors = new ArrayList<>();
    List<StvnDiagnostic> nonBlockingWarnings = new ArrayList<>();

    validatePosixFilenameStems(fileName, StvnVocabulary.EXT_STVN_DI, metaKeywordSpan, normEntry, gate2Errors);
    partitionAndPromoteIdentityWarnings(modularCompile.diagnostics(), normEntry, gate2Errors, nonBlockingWarnings);

    if (meta.name().isEmpty() || meta.domain().isEmpty()) {
      gate2Errors.add(dualError(
          "Repository schema must declare explicit " + StvnVocabulary.FACET_KW_META_NAME + " and "
              + StvnVocabulary.FACET_KW_META_DOMAIN + " facets in " + StvnVocabulary.KEYWORD_META
              + "; anonymous wildcards are prohibited",
          metaKeywordSpan,
          "E031",
          ERR_SCHEMA_IDENTITY_MISMATCH,
          normEntry
      ));
    }

    if (meta.kind().isEmpty() || meta.kind().get() != StvnDocumentKind.DEFS_INCLUDE) {
      SourceSpan kindSpan = meta.kindFacetSpan().or(meta::keywordSpan).orElse(metaKeywordSpan);
      gate2Errors.add(dualError(
          "Modular definitions schema must declare " + StvnVocabulary.FACET_KW_META_KIND + " "
              + StvnVocabulary.KIND_KW_DEFS_INCLUDE,
          kindSpan,
          "E031",
          DiagnosticBag.ERR_DOCUMENT_KIND_MISMATCH,
          normEntry
      ));
    }

    if (!modularDoc.hasDefsSection() || modularDoc.hasRootType() || modularDoc.hasPayload()) {
      gate2Errors.add(dualError(
          "Definitions schema must contain strictly a " + StvnVocabulary.KEYWORD_DEFS
              + " section without top-level " + StvnVocabulary.KEYWORD_TYPE + " or " + StvnVocabulary.KEYWORD_BODY,
          rootAnchorSpan,
          "E031",
          DiagnosticBag.ERR_DOCUMENT_KIND_MISMATCH,
          normEntry
      ));
    }

    if (containsPoisonedSchema(modularDoc.defs())) {
      gate2Errors.add(dualError(
          "Definitions catalog contains unrecovered PoisonedSchema nodes",
          rootAnchorSpan,
          "E002",
          StvnVocabulary.ERR_MALFORMED_SCHEMA,
          normEntry
      ));
    }

    if (!gate2Errors.isEmpty()) {
      return new CatalogValidationOutcome.Rejected(gate2Errors, nonBlockingWarnings);
    }

    StvnSchemaFlattener.ProjectedSchema projected;
    try {
      projected = StvnSchemaFlattener.projectPrettySchema(normalizedWorkspace, normEntry);
    } catch (RuntimeException flattenEx) {
      String detail = Optional.ofNullable(flattenEx.getMessage())
          .filter(m -> !m.isEmpty())
          .orElse("flattening error");
      return singleError(
          "Schema flattening failed: " + detail,
          rootAnchorSpan.line(),
          rootAnchorSpan.column(),
          rootAnchorSpan.startOffset(),
          rootAnchorSpan.endOffset(),
          "E002",
          StvnVocabulary.ERR_MALFORMED_SCHEMA,
          normEntry
      );
    }

    CatalogValidationOutcome verifiedFlat = validateForRepository(
        projected.prettyStvnD(),
        projected.canonicalSchemaName()
    );
    if (verifiedFlat instanceof CatalogValidationOutcome.Rejected rejectedFlat) {
      return rejectedFlat;
    }

    return new CatalogValidationOutcome.Valid(
        fileName,
        projected.canonicalSchemaName(),
        meta.domain().get(),
        projected.prettyStvnD(),
        projected.canonicalFlattened(),
        projected.casHash(),
        projected.document(),
        nonBlockingWarnings
    );
  }

  /**
   * Validates and prepares a filesystem {@code .stvn_d} or modular {@code .stvn_di} schema file
   * (loading any existing transitively included sibling modules) for repository publication.
   *
   * @param entryPointFile the filesystem path of the authored {@code .stvn_d} or {@code .stvn_di} file
   * @return a {@link CatalogValidationOutcome.Valid} or {@link CatalogValidationOutcome.Rejected} outcome
   * @throws IOException if reading {@code entryPointFile} itself fails
   */
  public static CatalogValidationOutcome prepareForPublication(Path entryPointFile) throws IOException {
    Path absEntry = entryPointFile.toAbsolutePath().normalize();
    String rootSource = Files.readString(absEntry, StandardCharsets.UTF_8);
    String normEntry = StvnSchemaFlattener.normalizePath(absEntry.toString());
    String fileName = extractBasename(normEntry);
    if (!fileName.endsWith(StvnVocabulary.EXT_STVN_DI)) {
      return validateForRepository(rootSource, normEntry);
    }

    Map<String, String> workspace = collectFilesystemWorkspaceGraph(absEntry, rootSource);
    return prepareForPublication(workspace, normEntry);
  }

  private static CatalogValidationOutcome validateCompiledHermeticSchema(
      String normPath,
      String fileName,
      String sourceText,
      String requiredExtension,
      SourceSpan rootAnchorSpan,
      StvnCompilationResult<StvnDocument> compileResult
  ) {
    // Gate 1a: Modular .stvn_di schemas must be flattened into .stvn_d prior to flat repository ingress
    if (fileName.endsWith(StvnVocabulary.EXT_STVN_DI)) {
      List<StvnDiagnostic> includeErrors = compileResult.diagnostics().stream()
          .filter(d -> d.symbolicId().filter(DiagnosticBag.ERR_INCLUDES_PROHIBITED_IN_FLAT_DOCUMENT::equals).isPresent())
          .toList();
      if (!includeErrors.isEmpty()) {
        List<StvnDiagnostic> warns = compileResult.diagnostics().stream()
            .filter(d -> d.severity() == DiagnosticSeverity.WARNING)
            .toList();
        return new CatalogValidationOutcome.Rejected(includeErrors, warns);
      }
      return singleError(
          "Modular schema (" + StvnVocabulary.EXT_STVN_DI + ") must be flattened into "
              + StvnVocabulary.EXT_STVN_D + " before publication: " + fileName,
          rootAnchorSpan.line(),
          rootAnchorSpan.column(),
          rootAnchorSpan.startOffset(),
          rootAnchorSpan.endOffset(),
          "E005",
          DiagnosticBag.ERR_INCLUDES_PROHIBITED_IN_FLAT_DOCUMENT,
          normPath
      );
    }

    if (compileResult.hasErrors()) {
      return rejectFromCompilerDiagnostics(compileResult.diagnostics(), normPath);
    }

    Optional<StvnDocument> docOpt = compileResult.document();
    Optional<StvnDocumentMeta> metaOpt = docOpt.flatMap(StvnDocument::meta);
    SourceSpan metaKeywordSpan = metaOpt
        .flatMap(m -> m.keywordSpan().or(m::sourceSpan))
        .orElse(rootAnchorSpan);

    // Gate 1d: Positive hermetic definitions extension whitelist (.stvn_d or .stvn_bd)
    if (!fileName.endsWith(requiredExtension)) {
      SourceSpan extSpan = metaOpt
          .flatMap(m -> m.kindFacetSpan().or(m::keywordSpan).or(m::sourceSpan))
          .orElse(rootAnchorSpan);
      return singleError(
          "Schema filename must end with '" + requiredExtension + "': " + fileName,
          extSpan.line(),
          extSpan.column(),
          extSpan.startOffset(),
          extSpan.endOffset(),
          "E031",
          DiagnosticBag.ERR_DOCUMENT_KIND_MISMATCH,
          normPath
      );
    }

    if (docOpt.isEmpty() || metaOpt.isEmpty()) {
      return singleError(
          "Mandatory " + StvnVocabulary.KEYWORD_META + " block missing from definitions schema: " + fileName,
          rootAnchorSpan.line(),
          rootAnchorSpan.column(),
          rootAnchorSpan.startOffset(),
          rootAnchorSpan.endOffset(),
          "E031",
          ERR_SCHEMA_IDENTITY_MISMATCH,
          normPath
      );
    }

    StvnDocument document = docOpt.get();
    StvnDocumentMeta meta = metaOpt.get();

    List<StvnDiagnostic> gate2Errors = new ArrayList<>();
    List<StvnDiagnostic> nonBlockingWarnings = new ArrayList<>();

    // Gate 1c: Validate POSIX stem characters on 1-stem and 2-stem filenames
    validatePosixFilenameStems(fileName, requiredExtension, metaKeywordSpan, normPath, gate2Errors);

    // Gate 2e & 2f: Promote W001 slot-0 (#name -> E031) and slot-1 (#domain -> E033) mismatches
    partitionAndPromoteIdentityWarnings(compileResult.diagnostics(), normPath, gate2Errors, nonBlockingWarnings);

    // Gate 2c: Mandatory explicit non-empty #name and #domain facets
    if (meta.name().isEmpty() || meta.domain().isEmpty()) {
      gate2Errors.add(dualError(
          "Repository schema must declare explicit " + StvnVocabulary.FACET_KW_META_NAME + " and "
              + StvnVocabulary.FACET_KW_META_DOMAIN + " facets in " + StvnVocabulary.KEYWORD_META
              + "; anonymous wildcards are prohibited",
          metaKeywordSpan,
          "E031",
          ERR_SCHEMA_IDENTITY_MISMATCH,
          normPath
      ));
    }

    // Gate 2d: Mandatory #kind #DEFS
    if (meta.kind().isEmpty() || meta.kind().get() != StvnDocumentKind.DEFS) {
      SourceSpan kindSpan = meta.kindFacetSpan().or(meta::keywordSpan).orElse(metaKeywordSpan);
      gate2Errors.add(dualError(
          "Definitions schema must declare " + StvnVocabulary.FACET_KW_META_KIND + " "
              + StvnVocabulary.KIND_KW_DEFS,
          kindSpan,
          "E031",
          DiagnosticBag.ERR_DOCUMENT_KIND_MISMATCH,
          normPath
      ));
    }

    // Gate 2g & 2h: Flat #DEFS-only structural purity
    if (!document.hasDefsSection() || document.hasRootType() || document.hasPayload()) {
      gate2Errors.add(dualError(
          "Definitions schema must contain strictly a " + StvnVocabulary.KEYWORD_DEFS
              + " section without top-level " + StvnVocabulary.KEYWORD_TYPE + " or " + StvnVocabulary.KEYWORD_BODY,
          rootAnchorSpan,
          "E031",
          DiagnosticBag.ERR_DOCUMENT_KIND_MISMATCH,
          normPath
      ));
    }
    if (document.hasIncludes()) {
      gate2Errors.add(dualError(
          "Hermetic definitions schema cannot contain " + StvnVocabulary.KEYWORD_INCLUDE + " directives",
          rootAnchorSpan,
          "E005",
          DiagnosticBag.ERR_INCLUDES_PROHIBITED_IN_FLAT_DOCUMENT,
          normPath
      ));
    }
    if (containsPoisonedSchema(document.defs())) {
      gate2Errors.add(dualError(
          "Definitions catalog contains unrecovered PoisonedSchema nodes",
          rootAnchorSpan,
          "E002",
          StvnVocabulary.ERR_MALFORMED_SCHEMA,
          normPath
      ));
    }

    if (!gate2Errors.isEmpty()) {
      return new CatalogValidationOutcome.Rejected(gate2Errors, nonBlockingWarnings);
    }

    String declaredName = meta.name().get();
    String declaredDomain = meta.domain().get();
    String canonicalSchemaName = declaredName + "." + declaredDomain + StvnVocabulary.EXT_STVN_D;
    String flattenerEntryName = fileName.endsWith(StvnVocabulary.EXT_STVN_BD)
        ? fileName.substring(0, fileName.length() - StvnVocabulary.EXT_STVN_BD.length())
            + StvnVocabulary.EXT_STVN_D
        : fileName;

    String canonicalFlattened;
    try {
      canonicalFlattened = StvnSchemaFlattener.flatten(
          Map.of(flattenerEntryName, sourceText),
          flattenerEntryName
      );
    } catch (RuntimeException flattenEx) {
      String detail = Optional.ofNullable(flattenEx.getMessage())
          .filter(m -> !m.isEmpty())
          .orElse("flattening error");
      return singleError(
          "Schema flattening failed: " + detail,
          rootAnchorSpan.line(),
          rootAnchorSpan.column(),
          rootAnchorSpan.startOffset(),
          rootAnchorSpan.endOffset(),
          "E002",
          StvnVocabulary.ERR_MALFORMED_SCHEMA,
          normPath
      );
    }

    String casHash = sha256Hex(canonicalFlattened);
    return new CatalogValidationOutcome.Valid(
        fileName,
        canonicalSchemaName,
        declaredDomain,
        sourceText,
        canonicalFlattened,
        casHash,
        document,
        nonBlockingWarnings
    );
  }

  private static Optional<CatalogValidationOutcome.Rejected> checkTextPerimeterBounds(
      String sourceText,
      String normPath
  ) {
    int usvCount = sourceText.codePointCount(0, sourceText.length());
    if (sourceText.isBlank()) {
      return Optional.of(singleError(
          "Source text must not be empty",
          1, 0, 0, usvCount,
          "E002",
          StvnVocabulary.ERR_MALFORMED_SCHEMA,
          normPath
      ));
    }

    if (BigInteger.valueOf(usvCount).compareTo(StvnVocabulary.DEFAULT_MAX_SIZE) > 0) {
      int bound = StvnVocabulary.DEFAULT_MAX_SIZE.intValueExact();
      return Optional.of(singleError(
          "Payload exceeds maximum character cardinality: " + StvnVocabulary.DEFAULT_MAX_SIZE + " code points",
          1, 0, Math.min(bound, usvCount), usvCount,
          "E012",
          DiagnosticBag.ERR_CAPACITY_OVERFLOW,
          normPath
      ));
    }

    byte[] utf8Bytes = sourceText.getBytes(StandardCharsets.UTF_8);
    if (utf8Bytes.length > StvnVocabulary.MAX_WIRE_UTF8_FRAME_BYTES) {
      return Optional.of(singleError(
          "UTF-8 payload exceeds maximum wire frame size: " + StvnVocabulary.MAX_WIRE_UTF8_FRAME_BYTES + " bytes",
          1, 0, 0, usvCount,
          "E012",
          DiagnosticBag.ERR_CAPACITY_OVERFLOW,
          normPath
      ));
    }
    return Optional.empty();
  }

  private static CatalogValidationOutcome.Rejected rejectFromCompilerDiagnostics(
      List<StvnDiagnostic> diagnostics,
      String defaultNormPath
  ) {
    String missingMetaPhrase = "Mandatory " + StvnVocabulary.KEYWORD_META + " block";
    List<StvnDiagnostic> errors = new ArrayList<>();
    List<StvnDiagnostic> warnings = new ArrayList<>();

    for (StvnDiagnostic diag : diagnostics) {
      String effectivePath = diag.sourcePath().orElse(defaultNormPath);
      if (diag.severity() == DiagnosticSeverity.ERROR) {
        if (diag.message().contains(missingMetaPhrase)) {
          errors.add(StvnDiagnostic.ofDual(
              diag.message(),
              DiagnosticSeverity.ERROR,
              diag.line(),
              diag.column(),
              diag.startOffset(),
              diag.endOffset(),
              "E031",
              ERR_SCHEMA_IDENTITY_MISMATCH
          ).withSourcePath(effectivePath));
        } else {
          errors.add(diag.sourcePath().isPresent() ? diag : diag.withSourcePath(effectivePath));
        }
      } else {
        warnings.add(diag.sourcePath().isPresent() ? diag : diag.withSourcePath(effectivePath));
      }
    }
    return new CatalogValidationOutcome.Rejected(errors, warnings);
  }

  private static void partitionAndPromoteIdentityWarnings(
      List<StvnDiagnostic> diagnostics,
      String defaultNormPath,
      List<StvnDiagnostic> gate2ErrorsOut,
      List<StvnDiagnostic> nonBlockingWarningsOut
  ) {
    String domainMismatchPrefix = "Declared " + StvnVocabulary.FACET_KW_META_DOMAIN + " ";
    for (StvnDiagnostic diag : diagnostics) {
      if (diag.severity() != DiagnosticSeverity.WARNING) {
        continue;
      }
      String effectivePath = diag.sourcePath().orElse(defaultNormPath);
      boolean isNameOrDomainStemMismatch = diag.symbolicId()
          .filter(DiagnosticBag.WARN_DOCUMENT_NAME_MISMATCH::equals)
          .isPresent();
      if (isNameOrDomainStemMismatch) {
        boolean isSlot1DomainMismatch = diag.message().startsWith(domainMismatchPrefix);
        String promotedCanonical = isSlot1DomainMismatch ? "E033" : "E031";
        String promotedSymbolic = isSlot1DomainMismatch
            ? ERR_DOCUMENT_DOMAIN_MISMATCH
            : ERR_SCHEMA_IDENTITY_MISMATCH;
        gate2ErrorsOut.add(StvnDiagnostic.ofDual(
            diag.message(),
            DiagnosticSeverity.ERROR,
            diag.line(),
            diag.column(),
            diag.startOffset(),
            diag.endOffset(),
            promotedCanonical,
            promotedSymbolic
        ).withSourcePath(effectivePath));
      } else {
        nonBlockingWarningsOut.add(diag.sourcePath().isPresent() ? diag : diag.withSourcePath(effectivePath));
      }
    }
  }

  private static void validatePosixFilenameStems(
      String fileName,
      String extension,
      SourceSpan anchorSpan,
      String normPath,
      List<StvnDiagnostic> errorsOut
  ) {
    if (!fileName.endsWith(extension) || fileName.length() <= extension.length()) {
      return;
    }
    String stemPart = fileName.substring(0, fileName.length() - extension.length());
    String[] stems = stemPart.split("\\.", -1);
    for (String stem : stems) {
      if (!POSIX_STEM_PATTERN.matcher(stem).matches()) {
        errorsOut.add(dualError(
            "Filename stem '" + stem + "' in '" + fileName
                + "' does not match required POSIX pattern ^[a-zA-Z0-9_-]{1,64}$",
            anchorSpan,
            "E032",
            DiagnosticBag.ERR_INVALID_FILENAME_STEM,
            normPath
        ));
      }
    }
  }

  private static Map<String, String> collectFilesystemWorkspaceGraph(
      Path absEntry,
      String rootSource
  ) throws IOException {
    Map<String, String> workspace = new LinkedHashMap<>();
    Deque<Path> queue = new ArrayDeque<>();
    Set<Path> visited = new HashSet<>();

    visited.add(absEntry);
    workspace.put(StvnSchemaFlattener.normalizePath(absEntry.toString()), rootSource);
    enqueueReferencedIncludes(absEntry, rootSource, queue);

    while (!queue.isEmpty()) {
      Path candidate = queue.removeFirst().toAbsolutePath().normalize();
      if (!visited.add(candidate) || !Files.isRegularFile(candidate)) {
        continue;
      }
      String content = Files.readString(candidate, StandardCharsets.UTF_8);
      workspace.put(StvnSchemaFlattener.normalizePath(candidate.toString()), content);
      enqueueReferencedIncludes(candidate, content, queue);
    }
    return workspace;
  }

  private static void enqueueReferencedIncludes(Path currentFile, String content, Deque<Path> queueOut) {
    Optional<Path> parentOpt = Optional.ofNullable(currentFile.getParent());
    if (parentOpt.isEmpty()) {
      return;
    }
    Path parent = parentOpt.get();
    Matcher matcher = QUOTED_INCLUDE_LITERAL_PATTERN.matcher(content);
    while (matcher.find()) {
      String relInclude = matcher.group(1);
      if (!relInclude.isEmpty()) {
        queueOut.addLast(parent.resolve(relInclude));
      }
    }
  }

  private static String extractBasename(String normalizedPath) {
    int slash = normalizedPath.lastIndexOf('/');
    return slash >= 0 ? normalizedPath.substring(slash + 1) : normalizedPath;
  }

  private static CatalogValidationOutcome.Rejected singleError(
      String message,
      int line,
      int column,
      int startOffset,
      int endOffset,
      String canonicalCode,
      String symbolicId,
      String normPath
  ) {
    return new CatalogValidationOutcome.Rejected(
        List.of(StvnDiagnostic.ofDual(
            message,
            DiagnosticSeverity.ERROR,
            line,
            column,
            startOffset,
            endOffset,
            canonicalCode,
            symbolicId
        ).withSourcePath(normPath)),
        List.of()
    );
  }

  private static StvnDiagnostic dualError(
      String message,
      SourceSpan span,
      String canonicalCode,
      String symbolicId,
      String normPath
  ) {
    return StvnDiagnostic.ofDual(
        message,
        DiagnosticSeverity.ERROR,
        span.line(),
        span.column(),
        span.startOffset(),
        span.endOffset(),
        canonicalCode,
        symbolicId
    ).withSourcePath(normPath);
  }

  private static boolean containsPoisonedSchema(StvnDefsCatalog catalog) {
    for (StvnSchema schema : catalog.nominalTypes().values()) {
      if (hasPoisonedNode(schema, new HashSet<>())) {
        return true;
      }
    }
    for (StvnDefsCatalog.StvnConstant constant : catalog.constants().values()) {
      if (hasPoisonedNode(constant.schema(), new HashSet<>())) {
        return true;
      }
    }
    return false;
  }

  private static boolean hasPoisonedNode(StvnSchema schema, Set<StvnSchema> visited) {
    if (!visited.add(schema)) {
      return false;
    }
    return switch (schema) {
      case StvnSchema.PoisonedSchema p ->
          !StvnPayloadLowerer.RECURSIVE_BACK_EDGE_SENTINEL.equals(p.primaryDiagnosticCode());
      case StvnSchema.TupleSchema t -> t.fieldSchemas().stream().anyMatch(f -> hasPoisonedNode(f, visited));
      case StvnSchema.OptionSchema o -> hasPoisonedNode(o.valueSchema(), visited);
      case StvnSchema.EitherSchema e ->
          hasPoisonedNode(e.leftSchema(), visited) || hasPoisonedNode(e.rightSchema(), visited);
      case StvnSchema.UnionSchema u -> u.branchSchemas().stream().anyMatch(b -> hasPoisonedNode(b, visited));
      case StvnSchema.SeqSchema s -> hasPoisonedNode(s.elementSchema(), visited);
      case StvnSchema.SetSchema s -> hasPoisonedNode(s.elementSchema(), visited);
      case StvnSchema.MapSchema m ->
          hasPoisonedNode(m.keySchema(), visited) || hasPoisonedNode(m.valueSchema(), visited);
      default -> false;
    };
  }

  private static String sha256Hex(String text) {
    try {
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      byte[] digest = md.digest(text.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 MessageDigest unavailable", e);
    }
  }
}
