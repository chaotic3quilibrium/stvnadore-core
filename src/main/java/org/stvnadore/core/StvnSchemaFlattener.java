package org.stvnadore.core;

import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.stvnadore.core.StvnDiagnostic.DiagnosticSeverity;
import org.stvnadore.core.io.CanonicalLayoutWriter;
import org.stvnadore.core.io.CanonicalStvnWriter;
import org.stvnadore.core.ir.StvnDefsCatalog;
import org.stvnadore.core.ir.StvnDocument;
import org.stvnadore.core.ir.StvnDocumentMeta;
import org.stvnadore.core.ir.StvnSchema;
import org.stvnadore.core.lowering.StvnDefsLowerer;
import org.stvnadore.core.lowering.StvnReachabilityAndCasVerifier;
import org.stvnadore.core.parser.StvnLexer;
import org.stvnadore.core.parser.StvnParser;
import org.stvnadore.core.parser.StvnSyntaxErrorSanitizer;
import org.stvnadore.core.printer.AstPrettyPrinter;
import org.stvnadore.core.printer.PrinterOptions;
import org.stvnadore.core.stdlib.StvnPrelude;
import org.stvnadore.core.validation.CyclicDependencyException;
import org.stvnadore.core.validation.DiagnosticBag;
import org.stvnadore.core.validation.DuplicateModuleImportException;
import org.stvnadore.core.validation.MalformedSchemaException;
import org.stvnadore.core.validation.NamespaceCollisionException;

import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Pure-IR utility engine for flattening multi-file STVN schema modules and {@code :include}
 * dependency graphs into a single self-contained, canonical {@code #DEFS} schema document,
 * and projecting modular {@code .stvn_di} schemas into CAS-invariant formatted {@code .stvn_d}
 * documents.
 * <p>
 * This class delegates module graph resolution, Section 4.2 eviction cascade evaluation,
 * package/use FQNI desugaring, and 5-tier facet normalization directly to {@code StvnDefsLowerer},
 * then serializes all resolved definitions in canonical 5-tier decimal order ({@code 1.1.1}
 * through {@code 5.0}, § 6.1) with zero {@code W003} tautologies and zero {@code ERR_FACET_ORDER_VIOLATION}
 * errors on recompilation.
 * </p>
 *
 * @since 1.0.0
 */
@NullMarked
public final class StvnSchemaFlattener {

  /**
   * Immutable projection result containing both the human-readable 2-space multi-line {@code .stvn_d}
   * text and the verified zero-bracket canonical CAS preimage and 64-hex SHA-256 digest.
   *
   * @param canonicalSchemaName the canonical target filename ({@code <name>.<domain>.stvn_d} when both are declared)
   * @param prettyStvnD         the formatted 2-space multi-line hermetic {@code .stvn_d} text ending with {@code \n}
   * @param canonicalFlattened  the zero-bracket canonical {@code .stvn_d} CAS preimage text
   * @param casHash             the verified 64-character lowercase hexadecimal SHA-256 Document CAS Hash
   * @param document            the lowered hermetic {@code #DEFS} {@link StvnDocument}
   * @since 2.1.0
   */
  public record ProjectedSchema(
      String canonicalSchemaName,
      String prettyStvnD,
      String canonicalFlattened,
      String casHash,
      StvnDocument document
  ) {
  }

  private StvnSchemaFlattener() {
    // Utility / Facade class
  }

  /**
   * Performs path normalization using pure string manipulation to avoid JDK Path resolution nuances on Windows.
   *
   * @param path the raw file path string to normalize
   * @return the normalized POSIX-style path string with forward slashes and redundant segments resolved
   * @throws NullPointerException if {@code path} is {@code null}
   */
  public static String normalizePath(String path) {
    Objects.requireNonNull(path, "path must not be null");
    String posix = path.replace('\\', '/');
    String[] parts = posix.split("/");
    List<String> stack = new ArrayList<>();
    for (String part : parts) {
      String trimmed = part.trim();
      if (trimmed.isEmpty() || trimmed.equals(".")) {
        continue;
      }
      if (trimmed.equals("..")) {
        if (!stack.isEmpty() && !stack.getLast().equals("..")) {
          stack.removeLast();
        } else {
          stack.add("..");
        }
      } else {
        stack.add(trimmed);
      }
    }
    String resolved = String.join("/", stack);
    if (posix.startsWith("/")) {
      return "/" + resolved;
    }
    return resolved;
  }

  /**
   * Resolves include paths relative to the current file using pure string manipulation.
   *
   * @param currentPath the normalized path of the importing document
   * @param includePath the relative or absolute target include path string
   * @return the normalized absolute or relative target include path string
   * @throws NullPointerException if {@code currentPath} or {@code includePath} is {@code null}
   */
  public static String resolveIncludePath(String currentPath, String includePath) {
    Objects.requireNonNull(currentPath, "currentPath must not be null");
    Objects.requireNonNull(includePath, "includePath must not be null");
    String normCurrent = normalizePath(currentPath);
    String posixInclude = includePath.replace('\\', '/');
    if (posixInclude.startsWith("/")) {
      return normalizePath(posixInclude);
    }
    int lastSlash = normCurrent.lastIndexOf('/');
    if (lastSlash == -1) {
      return normalizePath(posixInclude);
    }
    String parentDir = normCurrent.substring(0, lastSlash);
    return normalizePath(parentDir + "/" + posixInclude);
  }

  /**
   * Headless entry point for flattening user schema files within a virtual workspace into a canonical
   * {@code #DEFS} STVN schema document under {@link StvnParserConfig#DEFAULT}.
   *
   * @param workspace      a map of file paths to their raw STVN document contents representing the virtual filesystem
   * @param entryPointPath the path of the root schema document to flatten
   * @return the canonical flattened STVN schema string containing all resolved definitions
   * @throws IllegalArgumentException       if {@code entryPointPath} or an included module is not found in {@code workspace}
   * @throws CyclicDependencyException      if a circular include dependency is detected
   * @throws DuplicateModuleImportException if a document imports the same module multiple times
   * @throws NamespaceCollisionException    if conflicting unmitigated definitions are imported
   * @throws MalformedSchemaException       if a semantic or structural schema error is encountered
   * @throws NullPointerException           if {@code workspace} or {@code entryPointPath} is {@code null}
   */
  public static String flatten(Map<String, String> workspace, String entryPointPath) {
    return flatten(workspace, entryPointPath, StvnParserConfig.DEFAULT);
  }

  /**
   * Headless entry point for flattening schema files within a virtual workspace into a canonical
   * {@code #DEFS} STVN schema document under the supplied {@link StvnParserConfig}.
   *
   * @param workspace      a map of file paths to their raw STVN document contents representing the virtual filesystem
   * @param entryPointPath the path of the root schema document to flatten
   * @param config         the parser configuration controlling system authority for bundled system schemas
   * @return the canonical flattened STVN schema string containing all resolved definitions
   * @throws IllegalArgumentException       if {@code entryPointPath} or an included module is not found in {@code workspace}
   * @throws CyclicDependencyException      if a circular include dependency is detected
   * @throws DuplicateModuleImportException if a document imports the same module multiple times
   * @throws NamespaceCollisionException    if conflicting unmitigated definitions are imported
   * @throws MalformedSchemaException       if a semantic or structural schema error is encountered
   * @since 2.1.0
   */
  public static String flatten(Map<String, String> workspace, String entryPointPath, StvnParserConfig config) {
    Objects.requireNonNull(workspace, "workspace must not be null");
    Objects.requireNonNull(entryPointPath, "entryPointPath must not be null");
    Objects.requireNonNull(config, "config must not be null");

    Map<String, String> normalizedWorkspace = new LinkedHashMap<>();
    for (var entry : workspace.entrySet()) {
      normalizedWorkspace.put(normalizePath(entry.getKey()), entry.getValue());
    }
    String normEntryPoint = normalizePath(entryPointPath);
    if (!normalizedWorkspace.containsKey(normEntryPoint)) {
      throw new IllegalArgumentException("Entry point path not found in workspace: " + entryPointPath);
    }
    String rootContent = normalizedWorkspace.get(normEntryPoint);

    var errorListener = new BaseErrorListener() {
      @Override
      public void syntaxError(
          Recognizer<?, ?> recognizer,
          @Nullable Object offendingSymbol,
          int line,
          int charPositionInLine,
          String msg,
          @Nullable RecognitionException e
      ) {
        throw new MalformedSchemaException(
            "STVN Syntax Error at line " + line + ':' + charPositionInLine + " - " + msg,
            e
        );
      }
    };

    final String sanitizedRoot;
    try {
      sanitizedRoot = StvnSyntaxErrorSanitizer.sanitizeSourceHygiene(rootContent, null, true);
    } catch (RuntimeException hygieneEx) {
      throw new MalformedSchemaException(
          hygieneEx.getMessage() != null ? hygieneEx.getMessage() : "Forbidden source character in schema",
          hygieneEx
      );
    }
    var lexer = new StvnLexer(CharStreams.fromString(sanitizedRoot));
    lexer.removeErrorListeners();
    lexer.addErrorListener(errorListener);
    var tokens = new CommonTokenStream(lexer);
    var parser = new StvnParser(tokens);
    parser.removeErrorListeners();
    parser.addErrorListener(errorListener);
    var docCtx = parser.stvnDocument();
    try {
      StvnSyntaxErrorSanitizer.scanMalformedFenceTokens(tokens, parser, null, true);
    } catch (RuntimeException fenceEx) {
      throw new MalformedSchemaException(
          fenceEx.getMessage() != null ? fenceEx.getMessage() : "Malformed fenced string",
          fenceEx
      );
    }

    DiagnosticBag bag = new DiagnosticBag(32, normEntryPoint);
    StvnDefsLowerer.DefsLoweringResult lowered = StvnDefsLowerer.lowerForFlattener(
        docCtx,
        normEntryPoint,
        normalizedWorkspace,
        config,
        bag
    );

    if (bag.hasErrors()) {
      for (StvnDiagnostic diag : bag.toList()) {
        if (diag.severity() != DiagnosticSeverity.ERROR) {
          continue;
        }
        Throwable cause = diag.cause();
        if (cause instanceof CyclicDependencyException cde) {
          throw cde;
        }
        if (cause instanceof DuplicateModuleImportException dmie) {
          throw dmie;
        }
        if (cause instanceof NamespaceCollisionException nce) {
          throw nce;
        }
        if (cause instanceof IllegalArgumentException iae) {
          throw iae;
        }
        if (cause instanceof MalformedSchemaException mse) {
          throw mse;
        }
      }
      StvnDiagnostic firstErr = bag.toList().stream()
          .filter(d -> d.severity() == DiagnosticSeverity.ERROR)
          .findFirst()
          .orElseThrow();
      throw new MalformedSchemaException(firstErr.message(), firstErr.cause());
    }

    boolean isRepoApiSystemSchema = config.systemAuthority()
        && lowered.meta()
            .flatMap(StvnDocumentMeta::domain)
            .filter(StvnVocabulary.DOMAIN_STVN_REPO::equals)
            .isPresent();
    StvnDefsCatalog prelude = StvnPrelude.preludeCatalog();
    Map<String, StvnSchema> userNominalTypes = new LinkedHashMap<>();
    for (var typeEntry : lowered.defs().nominalTypes().entrySet()) {
      String typeName = typeEntry.getKey();
      boolean excludedSystemType = prelude.nominalTypes().containsKey(typeName)
          || (!isRepoApiSystemSchema && typeName.startsWith(StvnVocabulary.REPO_API_V1_PACKAGE + "/"));
      if (!excludedSystemType) {
        userNominalTypes.put(typeName, typeEntry.getValue());
      }
    }
    Map<String, StvnSchema> orderedNominalTypes =
        StvnReachabilityAndCasVerifier.topologicalSortLexicographical(userNominalTypes);

    TreeMap<String, StvnDefsCatalog.StvnConstant> sortedConstants = new TreeMap<>();
    for (var constEntry : lowered.defs().constants().entrySet()) {
      String constName = constEntry.getKey();
      boolean excludedSystemConst = prelude.constants().containsKey(constName)
          || (!isRepoApiSystemSchema && constName.startsWith(StvnVocabulary.CONST_PREFIX_REPO_API_V1));
      if (!excludedSystemConst) {
        sortedConstants.put(constName, constEntry.getValue());
      }
    }

    try {
      StringWriter sw = new StringWriter();
      CanonicalLayoutWriter layout = new CanonicalLayoutWriter(sw);
      layout.openGroup(StvnVocabulary.DELIM_OPEN_BRACE);

      layout.writeLiteral(StvnVocabulary.KEYWORD_META);
      layout.openGroup(StvnVocabulary.DELIM_OPEN_BRACE);
      if (lowered.meta().isPresent()) {
        StvnDocumentMeta meta = lowered.meta().get();
        if (meta.name().isPresent()) {
          layout.writeLiteral(StvnVocabulary.FACET_KW_META_NAME);
          layout.writeSimpleString(meta.name().get());
        }
        if (meta.domain().isPresent()) {
          layout.writeLiteral(StvnVocabulary.FACET_KW_META_DOMAIN);
          layout.writeSimpleString(meta.domain().get());
        }
      }
      layout.writeLiteral(StvnVocabulary.FACET_KW_META_KIND);
      layout.writeLiteral(StvnVocabulary.KIND_KW_DEFS);
      layout.closeGroup(StvnVocabulary.DELIM_CLOSE_BRACE);

      layout.writeLiteral(StvnVocabulary.KEYWORD_DEFS);
      layout.openGroup(StvnVocabulary.DELIM_OPEN_BRACE);
      for (var typeEntry : orderedNominalTypes.entrySet()) {
        layout.writeLiteral(typeEntry.getKey());
        CanonicalStvnWriter.writeSchemaDefinitionBody(typeEntry.getValue(), layout);
      }
      for (var constEntry : sortedConstants.entrySet()) {
        CanonicalStvnWriter.writeConstantDefinition(constEntry.getKey(), constEntry.getValue(), layout);
      }
      layout.closeGroup(StvnVocabulary.DELIM_CLOSE_BRACE);

      layout.closeGroup(StvnVocabulary.DELIM_CLOSE_BRACE);
      layout.flush();
      return sw.toString();
    } catch (IOException e) {
      throw new RuntimeException("Unreachable IOException in StringWriter", e);
    }
  }

  /**
   * Projects a modular {@code .stvn_di} (or flat {@code .stvn_d}) schema dependency graph into
   * a formatted 2-space multi-line hermetic {@code .stvn_d} document and verifies zero-error,
   * zero-warning recompilation alongside byte-for-byte SHA-256 CAS hash equivalence against the
   * zero-bracket canonical preimage.
   *
   * @param workspace      map of virtual file paths to raw UTF-8 STVN contents
   * @param entryPointPath the path of the root {@code .stvn_di} or {@code .stvn_d} schema inside {@code workspace}
   * @return the verified {@link ProjectedSchema}
   * @throws IllegalArgumentException       if {@code entryPointPath} or an included module is absent from {@code workspace}
   * @throws CyclicDependencyException      if a circular include dependency is detected
   * @throws DuplicateModuleImportException if a document imports the same module multiple times
   * @throws NamespaceCollisionException    if conflicting unmitigated definitions are imported
   * @throws MalformedSchemaException       if a semantic or structural schema error is encountered
   * @throws IllegalStateException          if pretty projection violates CAS preimage equivalence or emits compiler warnings
   * @since 2.1.0
   */
  public static ProjectedSchema projectPrettySchema(Map<String, String> workspace, String entryPointPath) {
    return projectPrettySchema(workspace, entryPointPath, StvnParserConfig.DEFAULT);
  }

  /**
   * Projects a modular {@code .stvn_di} (or flat {@code .stvn_d}) schema dependency graph into
   * a formatted 2-space multi-line hermetic {@code .stvn_d} document under the supplied
   * {@link StvnParserConfig}, verifying zero-warning recompilation and SHA-256 CAS invariance.
   *
   * @param workspace      map of virtual file paths to raw UTF-8 STVN contents
   * @param entryPointPath the path of the root {@code .stvn_di} or {@code .stvn_d} schema inside {@code workspace}
   * @param config         the parser configuration controlling system authority
   * @return the verified {@link ProjectedSchema}
   * @since 2.1.0
   */
  public static ProjectedSchema projectPrettySchema(
      Map<String, String> workspace,
      String entryPointPath,
      StvnParserConfig config
  ) {
    String canonicalFlattened = flatten(workspace, entryPointPath, config);
    String expectedCasHash = sha256Hex(canonicalFlattened);

    String fallbackFileName = deriveFallbackStvnDFileName(entryPointPath);
    StvnCompilationResult<StvnDocument> initialCompile = StvnCompiler.compile(
        canonicalFlattened,
        fallbackFileName,
        config
    );
    StvnDocument initialDoc = initialCompile.document()
        .filter(ignored -> !initialCompile.hasErrors())
        .orElseThrow(() -> new MalformedSchemaException(
            "Canonical flattened schema failed hermetic compilation: " + initialCompile.diagnostics()
        ));

    String canonicalSchemaName = initialDoc.meta()
        .flatMap(meta -> meta.name().map(name -> meta.domain()
            .map(dom -> name + "." + dom + StvnVocabulary.EXT_STVN_D)
            .orElse(name + StvnVocabulary.EXT_STVN_D)))
        .orElse(fallbackFileName);

    AstPrettyPrinter prettyPrinter = new AstPrettyPrinter(new PrinterOptions(
        PrinterOptions.Coverage.ALL_SECTIONS,
        AstPrettyPrinter.DEFAULT_INDENT_WIDTH,
        PrinterOptions.SymbolStyle.LONG_FORM,
        PrinterOptions.SumTypePolicy.HAPPY_PATH_INFERRED
    ));
    String printed = prettyPrinter.printToString(initialDoc);
    String prettyStvnD = printed.endsWith("\n") ? printed : printed + "\n";

    StvnCompilationResult<StvnDocument> verifiedPretty = StvnCompiler.compile(
        prettyStvnD,
        canonicalSchemaName,
        config
    );
    if (verifiedPretty.hasErrors() || !verifiedPretty.diagnostics().isEmpty()) {
      throw new IllegalStateException(
          "Pretty-projected .stvn_d emitted unexpected diagnostics under "
              + canonicalSchemaName + ": " + verifiedPretty.diagnostics()
      );
    }
    StvnDocument verifiedDoc = verifiedPretty.document()
        .orElseThrow(() -> new IllegalStateException("Pretty-projected .stvn_d produced empty document"));

    String reFlattened = flatten(Map.of(canonicalSchemaName, prettyStvnD), canonicalSchemaName, config);
    String actualCasHash = sha256Hex(reFlattened);
    if (!expectedCasHash.equals(actualCasHash) || !canonicalFlattened.equals(reFlattened)) {
      throw new IllegalStateException(
          "Pretty .stvn_d projection violated CAS preimage invariance: expected "
              + expectedCasHash + " but got " + actualCasHash
      );
    }
    return new ProjectedSchema(canonicalSchemaName, prettyStvnD, canonicalFlattened, expectedCasHash, verifiedDoc);
  }

  private static String deriveFallbackStvnDFileName(String entryPointPath) {
    String normalized = normalizePath(entryPointPath);
    int slash = normalized.lastIndexOf('/');
    String base = slash >= 0 ? normalized.substring(slash + 1) : normalized;
    if (base.endsWith(StvnVocabulary.EXT_STVN_DI)) {
      return base.substring(0, base.length() - StvnVocabulary.EXT_STVN_DI.length()) + StvnVocabulary.EXT_STVN_D;
    }
    if (base.endsWith(StvnVocabulary.EXT_STVN_BD)) {
      return base.substring(0, base.length() - StvnVocabulary.EXT_STVN_BD.length()) + StvnVocabulary.EXT_STVN_D;
    }
    if (base.endsWith(StvnVocabulary.EXT_STVN_D)) {
      return base;
    }
    int lastDot = base.lastIndexOf('.');
    return (lastDot > 0 ? base.substring(0, lastDot) : base) + StvnVocabulary.EXT_STVN_D;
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
