package org.stvnadore.core;

import org.antlr.v4.runtime.BailErrorStrategy;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.misc.ParseCancellationException;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.stvnadore.core.binary.StvnBinaryDecoder;
import org.stvnadore.core.binary.StvnBinaryDecoder.RootPointer;
import org.stvnadore.core.io.CanonicalStvnWriter;
import org.stvnadore.core.ir.StvnDefsCatalog;
import org.stvnadore.core.ir.StvnDocument;
import org.stvnadore.core.ir.StvnDocumentKind;
import org.stvnadore.core.ir.StvnDocumentMeta;
import org.stvnadore.core.ir.StvnSchema;
import org.stvnadore.core.ir.StvnValue;
import org.stvnadore.core.lowering.StvnDefsLowerer;
import org.stvnadore.core.lowering.StvnPayloadLowerer;
import org.stvnadore.core.lowering.StvnReachabilityAndCasVerifier;
import org.stvnadore.core.parser.StvnErrorListener;
import org.stvnadore.core.parser.StvnErrorStrategy;
import org.stvnadore.core.parser.StvnLexer;
import org.stvnadore.core.parser.StvnParser;
import org.stvnadore.core.parser.StvnSyntaxErrorSanitizer;
import org.stvnadore.core.printer.AstCompactPrinter;
import org.stvnadore.core.printer.PrinterOptions;
import org.stvnadore.core.validation.DiagnosticBag;
import org.stvnadore.core.validation.StvnSyntaxCancellationException;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Primary stateless entry-point facade for compilation, canonical serialization,
 * and content-addressable storage (CAS) fingerprinting of Strongly Typed Value Notation (STVN) documents.
 * <p>
 * Coordinates the STVN 2.0.0 4-pass stateless lowering pipeline:
 * <ol>
 *   <li>Pass 1: Lexing, parsing, and deterministic syntax error sanitization ({@code StvnSyntaxErrorSanitizer})</li>
 *   <li>Pass 2: Metadata, definitions catalog, and tautology-purged schema lowering ({@code StvnDefsLowerer})</li>
 *   <li>Pass 3: CPU-bias-free payload lowering with container fault isolation ({@code StvnPayloadLowerer})</li>
 *   <li>Pass 4: Transitive reachability, alias desugaring, and topological catalog ordering ({@code StvnReachabilityAndCasVerifier})</li>
 * </ol>
 *
 * @since 1.0.0
 */
@NullMarked
public final class StvnCompiler {

  private StvnCompiler() {
    // Non-instantiable facade class
  }

  /**
   * Compiles a raw STVN text document into a monadic {@link StvnCompilationResult} containing a pure-IR {@link StvnDocument}.
   *
   * @param input the raw STVN document text to compile
   * @return the monadic compilation result enclosing the lowered IR document and accumulated diagnostics
   * @throws NullPointerException if {@code input} is {@code null}
   * @since 2.0.0
   */
  public static StvnCompilationResult<StvnDocument> compile(String input) {
    return compile(input, null, StvnParserConfig.DEFAULT);
  }

  /**
   * Compiles a raw STVN text document into a monadic {@link StvnCompilationResult} with an optional document path.
   *
   * @param input   the raw STVN document text to compile
   * @param docPath the optional URI or file path identifier for document identity and relative include resolution, or {@code null}
   * @return the monadic compilation result enclosing the lowered IR document and accumulated diagnostics
   * @throws NullPointerException if {@code input} is {@code null}
   * @since 2.0.0
   */
  public static StvnCompilationResult<StvnDocument> compile(String input, @Nullable String docPath) {
    return compile(input, docPath, StvnParserConfig.DEFAULT);
  }

  private record TextCompilationOutcome(
      StvnCompilationResult<StvnDocument> result,
      Optional<StvnDocumentMeta> loweredMeta,
      boolean parsedDocument
  ) {
  }

  /**
   * Compiles a raw STVN text document with an optional document path and custom parser configuration
   * through the 4-pass stateless STVN 2.0.0 lowering pipeline.
   *
   * @param input   the raw STVN document text to compile
   * @param docPath the optional URI or file path identifier for document identity and relative include resolution, or {@code null}
   * @param config  the parser configuration specifying diagnostics threshold and strictness
   * @return the monadic compilation result enclosing the lowered IR document and accumulated diagnostics
   * @throws NullPointerException if {@code input} or {@code config} is {@code null}
   * @since 2.0.0
   */
  public static StvnCompilationResult<StvnDocument> compile(
      String input,
      @Nullable String docPath,
      StvnParserConfig config
  ) {
    return compileTextInternal(input, docPath, config).result();
  }

  /**
   * Compiles a root STVN document and any transitively included {@code .stvn_d}/{@code .stvn_di}
   * modules strictly from an in-memory virtual workspace map without performing filesystem I/O.
   *
   * @param workspace      map of virtual file paths to raw UTF-8 STVN contents
   * @param entryPointPath the virtual path of the root document inside {@code workspace}
   * @return the monadic compilation result enclosing the lowered IR document and accumulated diagnostics
   * @throws IllegalArgumentException if {@code entryPointPath} is absent from {@code workspace}
   * @since 2.1.0
   */
  public static StvnCompilationResult<StvnDocument> compileInWorkspace(
      Map<String, String> workspace,
      String entryPointPath
  ) {
    return compileInWorkspace(workspace, entryPointPath, StvnParserConfig.DEFAULT);
  }

  /**
   * Compiles a root STVN document and any transitively included {@code .stvn_d}/{@code .stvn_di}
   * modules strictly from an in-memory virtual workspace map using the supplied {@link StvnParserConfig}.
   *
   * @param workspace      map of virtual file paths to raw UTF-8 STVN contents
   * @param entryPointPath the virtual path of the root document inside {@code workspace}
   * @param config         the parser configuration specifying diagnostics threshold and strictness
   * @return the monadic compilation result enclosing the lowered IR document and accumulated diagnostics
   * @throws IllegalArgumentException if {@code entryPointPath} is absent from {@code workspace}
   * @since 2.1.0
   */
  public static StvnCompilationResult<StvnDocument> compileInWorkspace(
      Map<String, String> workspace,
      String entryPointPath,
      StvnParserConfig config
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
    return compileTextInternal(
        rootSource,
        normEntry,
        config,
        false,
        Optional.of(normalizedWorkspace)
    ).result();
  }

  /**
   * Compiles the {@code :defs} catalog of a textual STVN document using {@link StvnParserConfig#DEFAULT},
   * returning all lowered {@link StvnDefsCatalog} nominal types and constants even when sibling declarations,
   * {@code :type}, or {@code :body} sections contain errors.
   *
   * @param input   the raw STVN document text
   * @param docPath the optional URI or file path identifier for document identity and relative include resolution, or {@code null}
   * @return a {@link StvnCompilationResult} carrying the lowered {@link StvnDefsCatalog} and accumulated {@code :meta}/{@code :defs} diagnostics
   * @throws NullPointerException if {@code input} is {@code null}
   * @since 2.0.0
   */
  public static StvnCompilationResult<StvnDefsCatalog> compileDefsCatalog(
      String input,
      @Nullable String docPath
  ) {
    return compileDefsCatalog(input, docPath, StvnParserConfig.DEFAULT);
  }

  /**
   * Compiles the {@code :defs} catalog of a textual STVN document with fault isolation,
   * preserving lowered healthy {@link StvnDefsCatalog.StvnConstant} sum spines and nominal types
   * when sibling declarations emit errors and isolating {@code :meta}/{@code :defs} lowering from
   * in-flight {@code :type} or {@code :body} syntax errors.
   *
   * @param input   the raw STVN document text
   * @param docPath the optional URI or file path identifier for document identity and relative include resolution, or {@code null}
   * @param config  the parser configuration specifying diagnostics threshold and strictness
   * @return a {@link StvnCompilationResult} carrying the lowered {@link StvnDefsCatalog} and accumulated {@code :meta}/{@code :defs} diagnostics
   * @throws NullPointerException if {@code input} or {@code config} is {@code null}
   * @since 2.0.0
   */
  public static StvnCompilationResult<StvnDefsCatalog> compileDefsCatalog(
      String input,
      @Nullable String docPath,
      StvnParserConfig config
  ) {
    Objects.requireNonNull(input, "input must not be null");
    Objects.requireNonNull(config, "config must not be null");

    var pass1Bag = new DiagnosticBag(config.maxDiagnostics(), docPath);
    var defsBag = new DiagnosticBag(config.maxDiagnostics(), docPath);
    StvnParser parser = null;

    try {
      String sanitizedInput = StvnSyntaxErrorSanitizer.sanitizeSourceHygiene(input, pass1Bag, config.strict());
      var lexer = new StvnLexer(CharStreams.fromString(sanitizedInput));
      lexer.removeErrorListeners();

      var tokens = new CommonTokenStream(lexer);
      parser = new StvnParser(tokens);
      parser.removeErrorListeners();

      if (config.strict()) {
        parser.setErrorHandler(new BailErrorStrategy());
        var errorListener = StvnErrorListener.strict();
        lexer.addErrorListener(errorListener);
        parser.addErrorListener(errorListener);
      } else {
        var listener = StvnErrorListener.accumulating(pass1Bag);
        lexer.addErrorListener(listener);
        parser.addErrorListener(listener);
        parser.setErrorHandler(new StvnErrorStrategy(pass1Bag));
      }

      var docCtx = parser.stvnDocument();
      StvnSyntaxErrorSanitizer.scanMalformedFenceTokens(tokens, parser, pass1Bag, config.strict());
      var docBody = docCtx.documentBody();

      List<StvnDiagnostic> pass1Diags = pass1Bag.toList();
      boolean hasHeaderOrDefsSyntaxError = false;
      for (StvnDiagnostic d : pass1Diags) {
        if (docBody != null && isDiagnosticIsolatedToTypeOrBody(d, docBody)) {
          continue;
        }
        defsBag.add(d);
        if (d.severity() == StvnDiagnostic.DiagnosticSeverity.ERROR) {
          hasHeaderOrDefsSyntaxError = true;
        }
      }
      if (!hasHeaderOrDefsSyntaxError && parser.getNumberOfSyntaxErrors() > 0 && pass1Diags.isEmpty()) {
        hasHeaderOrDefsSyntaxError = true;
      }

      StvnDefsLowerer.DefsLoweringResult defsRes = StvnDefsLowerer.lowerDefsCatalogForRecovery(
          docCtx, docPath, config, defsBag, hasHeaderOrDefsSyntaxError
      );
      return defsBag.hasErrors()
          ? StvnCompilationResult.partial(defsRes.defs(), defsBag.toList())
          : StvnCompilationResult.success(defsRes.defs(), defsBag.toList());
    } catch (StvnSyntaxCancellationException e) {
      String raw = e.getMessage() != null ? e.getMessage() : "STVN Syntax Error";
      String msg = StvnSyntaxErrorSanitizer.purgeResidualAntlrJargon(raw);
      String symbolicId = e.getSymbolicId();
      if (symbolicId == null) {
        symbolicId = msg.contains(StvnVocabulary.KEYWORD_META)
            ? DiagnosticBag.ERR_META_POSITION_INVALID
            : "STVN_SYNTAX_ERROR";
      }
      String canonicalCode = e.getCanonicalCode();
      if (canonicalCode == null) {
        canonicalCode = DiagnosticBag.resolveCanonicalCode(symbolicId).orElse("E002");
      }
      defsBag.add(new StvnDiagnostic(
          msg,
          StvnDiagnostic.DiagnosticSeverity.ERROR,
          e.getLine(),
          e.getColumn(),
          e.getStartOffset(),
          e.getEndOffset(),
          e.getCause(),
          Optional.of(canonicalCode),
          Optional.of(symbolicId)
      ));
      return StvnCompilationResult.partial(StvnDefsCatalog.EMPTY, defsBag.toList());
    } catch (ParseCancellationException e) {
      Throwable cause = e.getCause();
      if (cause instanceof RecognitionException re && parser != null) {
        Token token = re.getOffendingToken();
        int line = token != null ? token.getLine() : 1;
        int column = token != null ? token.getCharPositionInLine() : 0;
        var sanitized = StvnSyntaxErrorSanitizer.sanitize(
            parser,
            token,
            line,
            column,
            re.getMessage() != null ? re.getMessage() : "",
            re
        );
        defsBag.add(sanitized.toDiagnostic(re));
      } else {
        String raw = e.getMessage() != null ? e.getMessage() : "STVN Syntax Error";
        String msg = StvnSyntaxErrorSanitizer.purgeResidualAntlrJargon(raw);
        String symbolicId = msg.contains(StvnVocabulary.KEYWORD_META)
            ? DiagnosticBag.ERR_META_POSITION_INVALID
            : "STVN_SYNTAX_ERROR";
        String canonicalCode = DiagnosticBag.resolveCanonicalCode(symbolicId).orElse("E002");
        defsBag.add(new StvnDiagnostic(
            msg,
            StvnDiagnostic.DiagnosticSeverity.ERROR,
            -1,
            -1,
            -1,
            -1,
            cause != null ? cause : e,
            Optional.of(canonicalCode),
            Optional.of(symbolicId)
        ));
      }
      return StvnCompilationResult.partial(StvnDefsCatalog.EMPTY, defsBag.toList());
    } catch (Throwable t) {
      mapUnexpectedLoweringException(t, input, defsBag);
      return StvnCompilationResult.partial(StvnDefsCatalog.EMPTY, defsBag.toList());
    }
  }

  private static boolean isDiagnosticIsolatedToTypeOrBody(
      StvnDiagnostic diag,
      StvnParser.DocumentBodyContext docBody
  ) {
    int ds = diag.startOffset();
    int de = diag.endOffset();
    if (ds < 0 || de < ds) {
      return false;
    }
    for (var te : docBody.typeEntry()) {
      if (te.getStart() != null && te.getStop() != null) {
        int start = te.getStart().getStartIndex();
        int stop = te.getStop().getStopIndex() + 1;
        if (ds >= start && ds <= stop) {
          return true;
        }
      }
    }
    for (var be : docBody.bodyEntry()) {
      if (be.getStart() != null && be.getStop() != null) {
        int start = be.getStart().getStartIndex();
        int stop = be.getStop().getStopIndex() + 1;
        if (ds >= start && ds <= stop) {
          return true;
        }
      }
    }
    int firstTypeOrBodyStart = Integer.MAX_VALUE;
    for (var te : docBody.typeEntry()) {
      if (te.getStart() != null) {
        firstTypeOrBodyStart = Math.min(firstTypeOrBodyStart, te.getStart().getStartIndex());
      }
    }
    for (var be : docBody.bodyEntry()) {
      if (be.getStart() != null) {
        firstTypeOrBodyStart = Math.min(firstTypeOrBodyStart, be.getStart().getStartIndex());
      }
    }
    if (firstTypeOrBodyStart == Integer.MAX_VALUE) {
      return false;
    }
    int maxMetaOrDefsStop = -1;
    for (var me : docBody.metaEntry()) {
      var mb = me.metaBlock();
      if (me.getStart() == null || mb == null || mb.RBRACE() == null
          || mb.RBRACE().getSymbol().getText().startsWith("<missing")) {
        return false;
      }
      maxMetaOrDefsStop = Math.max(maxMetaOrDefsStop, mb.RBRACE().getSymbol().getStopIndex() + 1);
    }
    for (var defE : docBody.defsEntry()) {
      if (defE.getStart() == null || defE.RBRACE() == null
          || defE.RBRACE().getSymbol().getText().startsWith("<missing")) {
        return false;
      }
      maxMetaOrDefsStop = Math.max(maxMetaOrDefsStop, defE.RBRACE().getSymbol().getStopIndex() + 1);
    }
    return maxMetaOrDefsStop <= firstTypeOrBodyStart && ds >= firstTypeOrBodyStart;
  }

  private static TextCompilationOutcome compileTextInternal(
      String input,
      @Nullable String docPath,
      StvnParserConfig config
  ) {
    return compileTextInternal(input, docPath, config, false, Optional.empty());
  }

  private static TextCompilationOutcome compileTextInternal(
      String input,
      @Nullable String docPath,
      StvnParserConfig config,
      boolean embeddedBinaryDefsMode
  ) {
    return compileTextInternal(input, docPath, config, embeddedBinaryDefsMode, Optional.empty());
  }

  private static TextCompilationOutcome compileTextInternal(
      String input,
      @Nullable String docPath,
      StvnParserConfig config,
      boolean embeddedBinaryDefsMode,
      Optional<Map<String, String>> normalizedWorkspace
  ) {
    Objects.requireNonNull(input, "input must not be null");
    Objects.requireNonNull(config, "config must not be null");

    var diagnosticBag = new DiagnosticBag(config.maxDiagnostics(), docPath);
    StvnParser parser = null;

    try {
      // Pass 1: Source character & non-fenced tab hygiene sanitization, lexing, and parsing
      String sanitizedInput = StvnSyntaxErrorSanitizer.sanitizeSourceHygiene(input, diagnosticBag, config.strict());
      var lexer = new StvnLexer(CharStreams.fromString(sanitizedInput));
      lexer.removeErrorListeners();

      var tokens = new CommonTokenStream(lexer);
      parser = new StvnParser(tokens);
      parser.removeErrorListeners();

      StvnErrorStrategy errorStrategy = null;
      if (config.strict()) {
        parser.setErrorHandler(new BailErrorStrategy());
        var errorListener = StvnErrorListener.strict();
        lexer.addErrorListener(errorListener);
        parser.addErrorListener(errorListener);
      } else {
        var listener = StvnErrorListener.accumulating(diagnosticBag);
        lexer.addErrorListener(listener);
        parser.addErrorListener(listener);
        errorStrategy = new StvnErrorStrategy(diagnosticBag);
        parser.setErrorHandler(errorStrategy);
      }

      int errorsBeforePass1 = diagnosticBag.errorCount();
      var docCtx = parser.stvnDocument();
      List<StvnDiagnostic> malformedFenceDiags = StvnSyntaxErrorSanitizer.scanMalformedFenceTokens(
          tokens, parser, diagnosticBag, config.strict()
      );
      List<StvnDiagnostic> coalescedNumericDiags = errorStrategy != null
          ? errorStrategy.getCoalescedNumericDiagnostics()
          : List.of();
      var docBody = docCtx.documentBody();
      Set<StvnDiagnostic> preRecordedBodySyntaxSet = new LinkedHashSet<>(coalescedNumericDiags);
      if (docBody != null && docBody.bodyEntry(0) != null
          && docBody.bodyEntry(0).getStart() != null && docBody.bodyEntry(0).getStop() != null) {
        int bodyClauseStart = docBody.bodyEntry(0).getStart().getStartIndex();
        int bodyClauseStop = docBody.bodyEntry(0).getStop().getStopIndex() + 1;
        for (StvnDiagnostic fd : malformedFenceDiags) {
          if (fd.startOffset() >= bodyClauseStart && fd.endOffset() <= bodyClauseStop) {
            preRecordedBodySyntaxSet.add(fd);
          }
        }
      }
      List<StvnDiagnostic> preRecordedBodySyntaxDiags = List.copyOf(preRecordedBodySyntaxSet);
      int pass1Errors = diagnosticBag.errorCount() - errorsBeforePass1;
      boolean unitHasPass1SyntaxError =
          parser.getNumberOfSyntaxErrors() > 0 || pass1Errors > 0;
      boolean onlyBodyPreRecordedErrors = parser.getNumberOfSyntaxErrors() == 0
          && !preRecordedBodySyntaxDiags.isEmpty()
          && pass1Errors == preRecordedBodySyntaxDiags.size()
          && docBody != null
          && docBody.bodyEntry(0) != null
          && allDiagnosticsInsideContext(preRecordedBodySyntaxDiags, docBody.bodyEntry(0));
      boolean unitHasHeaderOrDefsSyntaxError = unitHasPass1SyntaxError && !onlyBodyPreRecordedErrors;
      boolean hasNoClauses = docBody == null
          || (docBody.metaEntry().isEmpty()
              && docBody.defsEntry().isEmpty()
              && docBody.typeEntry().isEmpty()
              && docBody.bodyEntry().isEmpty());

      if (hasNoClauses && unitHasPass1SyntaxError) {
        return new TextCompilationOutcome(StvnCompilationResult.failure(diagnosticBag.toList()), Optional.empty(), false);
      }

      // Pass 2: Stateless metadata, definitions catalog, and root schema lowering
      StvnDefsLowerer.DefsLoweringResult defsRes;
      try {
        if (embeddedBinaryDefsMode) {
          defsRes = StvnDefsLowerer.lowerEmbeddedBinaryDefs(
              docCtx, docPath, config, diagnosticBag, unitHasHeaderOrDefsSyntaxError
          );
        } else if (normalizedWorkspace.isPresent()) {
          String virtualEntry = docPath != null ? docPath : "<in-memory>";
          defsRes = StvnDefsLowerer.lowerDocumentInWorkspace(
              docCtx,
              virtualEntry,
              normalizedWorkspace.get(),
              config,
              diagnosticBag,
              unitHasHeaderOrDefsSyntaxError
          );
        } else {
          defsRes = StvnDefsLowerer.lowerDocumentHeaderAndDefs(
              docCtx, docPath, config, diagnosticBag, unitHasHeaderOrDefsSyntaxError
          );
        }
      } catch (Throwable t) {
        mapUnexpectedLoweringException(t, input, diagnosticBag);
        return new TextCompilationOutcome(StvnCompilationResult.failure(diagnosticBag.toList()), Optional.empty(), false);
      }

      if (hasNoClauses) {
        StvnCompilationResult<StvnDocument> res = diagnosticBag.hasErrors()
            ? StvnCompilationResult.failure(diagnosticBag.toList())
            : StvnCompilationResult.empty(diagnosticBag.toList());
        return new TextCompilationOutcome(res, defsRes.meta(), true);
      }

      boolean hasBodyClause = docBody != null && docBody.bodyEntry(0) != null;
      if (!hasBodyClause) {
        if (diagnosticBag.hasErrors()) {
          return new TextCompilationOutcome(
              StvnCompilationResult.failure(diagnosticBag.toList()),
              defsRes.meta(),
              true
          );
        }
        var rawDefsDoc = new StvnDocument(
            defsRes.meta(),
            defsRes.defs(),
            defsRes.rootType(),
            Optional.empty(),
            defsRes.hasDefsSection(),
            defsRes.hasIncludes()
        );
        var verifiedDefsDoc = StvnReachabilityAndCasVerifier.verifyAndOrder(rawDefsDoc, diagnosticBag);
        return new TextCompilationOutcome(
            StvnCompilationResult.success(verifiedDefsDoc, diagnosticBag.toList()),
            defsRes.meta(),
            true
        );
      }

      // Determine whether Pass 3 payload lowering is eligible under spatial fault-containment rules
      boolean cleanSingleTypeAndBody = docBody != null
          && docBody.typeEntry().size() == 1
          && docBody.typeEntry(0).schemaType() != null
          && docBody.bodyEntry().size() == 1
          && docBody.bodyEntry(0).value() != null;

      boolean canValidateBody = hasBodyClause
          && defsRes.sectionsEligible()
          && defsRes.rootType().isPresent()
          && cleanSingleTypeAndBody;

      if (canValidateBody && diagnosticBag.hasErrors()) {
        int defsStart = -1;
        int defsStop = -1;
        if (docBody.defsEntry().size() == 1) {
          var de = docBody.defsEntry(0);
          if (de.getStart() != null && de.LBRACE() != null && de.RBRACE() != null
              && !de.RBRACE().getSymbol().getText().startsWith("<missing")) {
            defsStart = de.getStart().getStartIndex();
            defsStop = de.RBRACE().getSymbol().getStopIndex() + 1;
          }
        }

        Optional<String> rootSourcePath = diagnosticBag.defaultSourcePath();
        for (var diag : diagnosticBag.toList()) {
          if (diag.severity() != StvnDiagnostic.DiagnosticSeverity.ERROR) {
            continue;
          }
          if (!Objects.equals(diag.sourcePath(), rootSourcePath)) {
            continue;
          }
          if (isCoalescedBodyDiagnostic(diag, preRecordedBodySyntaxDiags)) {
            continue;
          }
          String sym = diag.symbolicId().or(() -> diag.errorCode()).orElse("");
          if (DiagnosticBag.ERR_TAB_CHARACTER_FORBIDDEN.equals(sym)
              || DiagnosticBag.ERR_FORBIDDEN_RAW_CHARACTER.equals(sym)
              || DiagnosticBag.ERR_UNPAIRED_SURROGATE.equals(sym)
              || DiagnosticBag.ERR_SECTION_ORDER_VIOLATION.equals(sym)
              || DiagnosticBag.ERR_META_POSITION_INVALID.equals(sym)
              || DiagnosticBag.ERR_INVALID_FILENAME_STEM.equals(sym)
              || (DiagnosticBag.ERR_DOCUMENT_KIND_MISMATCH.equals(sym)
                  && diag.message().contains("requires " + StvnVocabulary.FACET_KW_META_KIND))) {
            continue;
          }
          if (sym.startsWith("ERR_DOCUMENT_")
              || sym.startsWith("ERR_SECTION_")
              || sym.equals(DiagnosticBag.ERR_ROOT_ENCLOSURE_MISSING)
              || sym.equals(DiagnosticBag.ERR_DUPLICATE_ROOT_SECTION)
              || sym.equals(DiagnosticBag.ERR_MALFORMED_SECTION_STRUCTURE)
              || sym.equals(DiagnosticBag.ERR_LEGACY_FILE_EXTENSION_PURGED)) {
            canValidateBody = false;
            break;
          }
          int ds = diag.startOffset();
          int de = diag.endOffset();
          boolean inMeta = false;
          for (var me : docBody.metaEntry()) {
            var mb = me.metaBlock();
            if (me.getStart() != null && mb != null && mb.LBRACE() != null && mb.RBRACE() != null
                && !mb.RBRACE().getSymbol().getText().startsWith("<missing")) {
              int mStart = me.getStart().getStartIndex();
              int mStop = mb.RBRACE().getSymbol().getStopIndex() + 1;
              if (ds >= mStart && de <= mStop) {
                inMeta = true;
                break;
              }
            }
          }
          boolean inDefs = defsStart >= 0 && ds >= defsStart && de <= defsStop;
          if (!inMeta && !inDefs) {
            canValidateBody = false;
            break;
          }
        }
      }

      if (!canValidateBody) {
        if (defsRes.sectionsEligible()
            && docBody != null
            && !docBody.bodyEntry().isEmpty()
            && docBody.bodyEntry(0).value() != null) {
          StvnPayloadLowerer.scanLexicalSimpleStringEscapesInSubtree(
              docBody.bodyEntry(0).value(),
              diagnosticBag
          );
          StvnPayloadLowerer.scanMalformedMapEntriesInSubtree(
              docBody.bodyEntry(0).value(),
              diagnosticBag
          );
        }
        return new TextCompilationOutcome(
            StvnCompilationResult.failure(diagnosticBag.toList()),
            defsRes.meta(),
            true
        );
      }

      // Pass 3: Stateless payload lowering with container cardinality fault isolation
      Optional<StvnValue> payload = Optional.empty();
      try {
        StvnValue loweredValue = StvnPayloadLowerer.lowerValue(
            docBody.bodyEntry(0).value(),
            defsRes.rootType().get(),
            defsRes.rootConstantResolver(),
            defsRes.nominalTypeLookup(),
            diagnosticBag,
            new ArrayList<>(preRecordedBodySyntaxDiags)
        );
        payload = Optional.of(loweredValue);
      } catch (Throwable t) {
        mapUnexpectedLoweringException(t, input, diagnosticBag);
      }

      // Pass 4: Reachability verification, alias desugaring check, and topological DFS post-order catalog ordering
      var rawDocument = new StvnDocument(
          defsRes.meta(),
          defsRes.defs(),
          defsRes.rootType(),
          payload,
          defsRes.hasDefsSection(),
          defsRes.hasIncludes()
      );
      var verifiedDocument = hasCanonicalStrictHeader(input)
          ? StvnReachabilityAndCasVerifier.verifyAndPruneCanonical(rawDocument, true, defsRes.definitionSpans(), diagnosticBag)
          : StvnReachabilityAndCasVerifier.verifyAndOrder(rawDocument, diagnosticBag);

      boolean hasErrors = diagnosticBag.hasErrors()
          || (payload.isPresent() && hasErrorNodes(payload.get()));
      if (hasErrors) {
        return new TextCompilationOutcome(
            StvnCompilationResult.partial(verifiedDocument, diagnosticBag.toList()),
            defsRes.meta(),
            true
        );
      }
      return new TextCompilationOutcome(
          StvnCompilationResult.success(verifiedDocument, diagnosticBag.toList()),
          defsRes.meta(),
          true
      );
    } catch (StvnSyntaxCancellationException e) {
      String raw = e.getMessage() != null ? e.getMessage() : "STVN Syntax Error";
      String msg = StvnSyntaxErrorSanitizer.purgeResidualAntlrJargon(raw);
      String symbolicId = e.getSymbolicId();
      if (symbolicId == null) {
        symbolicId = msg.contains(StvnVocabulary.KEYWORD_META)
            ? DiagnosticBag.ERR_META_POSITION_INVALID
            : "STVN_SYNTAX_ERROR";
      }
      String canonicalCode = e.getCanonicalCode();
      if (canonicalCode == null) {
        canonicalCode = DiagnosticBag.resolveCanonicalCode(symbolicId).orElse("E002");
      }
      diagnosticBag.add(new StvnDiagnostic(
          msg,
          StvnDiagnostic.DiagnosticSeverity.ERROR,
          e.getLine(),
          e.getColumn(),
          e.getStartOffset(),
          e.getEndOffset(),
          e.getCause(),
          Optional.of(canonicalCode),
          Optional.of(symbolicId)
      ));
      return new TextCompilationOutcome(StvnCompilationResult.failure(diagnosticBag.toList()), Optional.empty(), false);
    } catch (ParseCancellationException e) {
      Throwable cause = e.getCause();
      if (cause instanceof RecognitionException re) {
        Token token = re.getOffendingToken();
        int line = token != null ? token.getLine() : 1;
        int column = token != null ? token.getCharPositionInLine() : 0;
        var sanitized = StvnSyntaxErrorSanitizer.sanitize(
            parser,
            token,
            line,
            column,
            re.getMessage() != null ? re.getMessage() : "",
            re
        );
        diagnosticBag.add(sanitized.toDiagnostic(re));
      } else {
        String raw = e.getMessage() != null ? e.getMessage() : "STVN Syntax Error";
        String msg = StvnSyntaxErrorSanitizer.purgeResidualAntlrJargon(raw);
        String symbolicId = msg.contains(StvnVocabulary.KEYWORD_META)
            ? DiagnosticBag.ERR_META_POSITION_INVALID
            : "STVN_SYNTAX_ERROR";
        String canonicalCode = DiagnosticBag.resolveCanonicalCode(symbolicId).orElse("E002");
        diagnosticBag.add(new StvnDiagnostic(
            msg,
            StvnDiagnostic.DiagnosticSeverity.ERROR,
            -1,
            -1,
            -1,
            -1,
            cause != null ? cause : e,
            Optional.of(canonicalCode),
            Optional.of(symbolicId)
        ));
      }
      return new TextCompilationOutcome(StvnCompilationResult.failure(diagnosticBag.toList()), Optional.empty(), false);
    }
  }

  private static boolean allDiagnosticsInsideContext(
      List<StvnDiagnostic> diagnostics,
      org.antlr.v4.runtime.ParserRuleContext ctx
  ) {
    if (ctx.getStart() == null || ctx.getStop() == null) {
      return false;
    }
    int start = ctx.getStart().getStartIndex();
    int stop = ctx.getStop().getStopIndex() + 1;
    for (StvnDiagnostic d : diagnostics) {
      if (d.startOffset() < start || d.startOffset() > stop) {
        return false;
      }
    }
    return true;
  }

  private static boolean isCoalescedBodyDiagnostic(
      StvnDiagnostic diag,
      List<StvnDiagnostic> coalescedNumericDiags
  ) {
    for (StvnDiagnostic c : coalescedNumericDiags) {
      if (diag.startOffset() == c.startOffset()
          && diag.endOffset() == c.endOffset()
          && Objects.equals(diag.symbolicId(), c.symbolicId())) {
        return true;
      }
    }
    return false;
  }

  /**
   * Compiles an STVN document located at the given filesystem path using {@link StvnParserConfig#DEFAULT}.
   *
   * @param path the filesystem path of the STVN source or binary file
   * @return the monadic compilation result enclosing the lowered IR document
   * @throws IOException          if an I/O error occurs reading the file
   * @throws NullPointerException if {@code path} is {@code null}
   * @since 2.0.0
   */
  public static StvnCompilationResult<StvnDocument> compile(Path path) throws IOException {
    return compile(path, StvnParserConfig.DEFAULT);
  }

  /**
   * Compiles an STVN document located at the given filesystem path with custom parser configuration.
   *
   * @param path   the filesystem path of the STVN source or binary file
   * @param config the parser configuration
   * @return the monadic compilation result enclosing the lowered IR document
   * @throws IOException          if an I/O error occurs reading the file
   * @throws NullPointerException if {@code path} or {@code config} is {@code null}
   * @since 2.0.0
   */
  public static StvnCompilationResult<StvnDocument> compile(Path path, StvnParserConfig config) throws IOException {
    Objects.requireNonNull(path, "path must not be null");
    Objects.requireNonNull(config, "config must not be null");
    Path fileNamePath = path.getFileName();
    String fileName = fileNamePath != null ? fileNamePath.toString() : path.toString();
    if (fileName.endsWith(".stvn_b") || fileName.endsWith(".stvn_bd")) {
      byte[] bytes = Files.readAllBytes(path);
      return compile(bytes, path.toString(), config);
    }
    return compile(Files.readString(path), path.toString(), config);
  }

  /**
   * Compiles an STVN binary byte array payload ({@code .stvn_b} or {@code .stvn_bd}) into a monadic compilation result.
   *
   * @param bytes   the raw STVN binary bytes
   * @param docPath the optional URI or file path identifier
   * @param config  the parser configuration
   * @return the monadic compilation result enclosing the lowered IR document and diagnostics
   */
  public static StvnCompilationResult<StvnDocument> compile(
      byte[] bytes,
      @Nullable String docPath,
      StvnParserConfig config
  ) {
    Objects.requireNonNull(bytes, "bytes must not be null");
    Objects.requireNonNull(config, "config must not be null");
    return compile(ByteBuffer.wrap(bytes), docPath, config);
  }

  /**
   * Compiles an STVN binary {@link ByteBuffer} payload ({@code .stvn_b} or {@code .stvn_bd})
   * into a monadic compilation result.
   *
   * @param buffer  the raw STVN binary byte buffer
   * @param docPath the optional URI or file path identifier
   * @param config  the parser configuration
   * @return the monadic compilation result enclosing the lowered IR document and diagnostics
   */
  public static StvnCompilationResult<StvnDocument> compile(
      ByteBuffer buffer,
      @Nullable String docPath,
      StvnParserConfig config
  ) {
    Objects.requireNonNull(buffer, "buffer must not be null");
    Objects.requireNonNull(config, "config must not be null");

    int byteLength = buffer.remaining();
    var diagnosticBag = new DiagnosticBag(config.maxDiagnostics(), docPath);
    try {
      RootPointer root = StvnBinaryDecoder.open(buffer.duplicate());
      Optional<StvnDocumentMeta> irMeta = root.meta();

      StvnDefsLowerer.validateBinaryDocumentIdentity(
          irMeta.orElse(null),
          root.headerSpans(),
          docPath,
          config,
          diagnosticBag
      );

      StvnDocumentKind kind = irMeta.flatMap(StvnDocumentMeta::kind).orElse(StvnDocumentKind.BODY);
      if (kind == StvnDocumentKind.BODY_INCLUDE || kind == StvnDocumentKind.DEFS_INCLUDE) {
        return StvnCompilationResult.failure(diagnosticBag.toList());
      }

      if (kind == StvnDocumentKind.DEFS) {
        String defsSource;
        try {
          defsSource = StvnBinaryDecoder.extractDefinitionsSource(root);
        } catch (Throwable t) {
          diagnosticBag.addError(
              "Failed to unpack .stvn_bd definitions payload: " + t.getMessage(),
              0, byteLength, 1, 0, t,
              "MALFORMED_PAYLOAD"
          );
          return StvnCompilationResult.failure(diagnosticBag.toList());
        }

        TextCompilationOutcome innerOutcome = compileTextInternal(defsSource, docPath, config, true);
        mergeInnerDefinitionsDiagnostics(diagnosticBag, innerOutcome.result().diagnostics());

        Optional<StvnDocumentMeta> embeddedMeta = innerOutcome.result().document()
            .flatMap(StvnDocument::meta)
            .or(innerOutcome::loweredMeta);
        if (innerOutcome.parsedDocument() && irMeta.isPresent()) {
          verifyBinaryDefinitionsMetadataConsistency(
              irMeta.get(),
              embeddedMeta,
              defsSource,
              diagnosticBag
          );
        }

        if (innerOutcome.result().document().isPresent()) {
          StvnDocument defsDoc = innerOutcome.result().document().get();
          var decodedDefsDoc = new StvnDocument(
              irMeta,
              defsDoc.defs(),
              defsDoc.rootType(),
              Optional.empty(),
              defsDoc.hasDefsSection(),
              defsDoc.hasIncludes()
          );
          return diagnosticBag.hasErrors()
              ? StvnCompilationResult.partial(decodedDefsDoc, diagnosticBag.toList())
              : StvnCompilationResult.success(decodedDefsDoc, diagnosticBag.toList());
        }
        return StvnCompilationResult.failure(diagnosticBag.toList());
      }

      Optional<StvnValue> payload = Optional.empty();
      try {
        StvnValue unpacked = StvnBinaryDecoder.unpack(root, Optional.empty());
        payload = Optional.of(unpacked);
      } catch (Throwable t) {
        diagnosticBag.addError(
            "Failed to unpack binary payload: " + t.getMessage(),
            0, byteLength, 1, 0, t,
            "MALFORMED_PAYLOAD"
        );
      }

      Optional<StvnSchema> rootType = payload.map(StvnValue::schema);
      var document = new StvnDocument(
          irMeta,
          StvnDefsCatalog.EMPTY,
          rootType,
          payload,
          false,
          false
      );
      return diagnosticBag.hasErrors()
          ? StvnCompilationResult.partial(document, diagnosticBag.toList())
          : StvnCompilationResult.success(document, diagnosticBag.toList());
    } catch (Throwable t) {
      diagnosticBag.addError(
          t.getMessage() != null ? t.getMessage() : t.toString(),
          0, byteLength, 1, 0, t,
          "MALFORMED_PAYLOAD"
      );
      return StvnCompilationResult.failure(diagnosticBag.toList());
    }
  }

  private static void mergeInnerDefinitionsDiagnostics(
      DiagnosticBag targetBag,
      List<StvnDiagnostic> innerDiagnostics
  ) {
    List<StvnDiagnostic> existing = targetBag.toList();
    for (StvnDiagnostic diag : innerDiagnostics) {
      boolean duplicateHeaderDiagnostic = existing.stream().anyMatch(prev ->
          prev.severity() == diag.severity()
              && Objects.equals(prev.symbolicId(), diag.symbolicId())
              && Objects.equals(prev.message(), diag.message())
      );
      if (!duplicateHeaderDiagnostic) {
        targetBag.add(diag);
      }
    }
  }

  private static void verifyBinaryDefinitionsMetadataConsistency(
      StvnDocumentMeta outerMeta,
      Optional<StvnDocumentMeta> embeddedMetaOpt,
      String defsSource,
      DiagnosticBag diagnosticBag
  ) {
    if (embeddedMetaOpt.isEmpty()) {
      boolean alreadyReportedMetaStructureFault = diagnosticBag.toList().stream().anyMatch(d -> {
        String sym = d.symbolicId().orElse("");
        return (DiagnosticBag.ERR_DOCUMENT_KIND_MISMATCH.equals(sym)
                && d.message().contains("Mandatory " + StvnVocabulary.KEYWORD_META + " block"))
            || DiagnosticBag.ERR_EMPTY_META_BLOCK.equals(sym)
            || DiagnosticBag.ERR_META_POSITION_INVALID.equals(sym);
      });
      if (!alreadyReportedMetaStructureFault) {
        StvnSourceOffsets defsOffsets = StvnSourceOffsets.fromSource(defsSource);
        int foundBrace = defsSource.indexOf('{');
        int braceCp = foundBrace >= 0 ? defsOffsets.utf16ToCodePointOffset(foundBrace) : 0;
        int endCp = Math.min(defsOffsets.codePointLength(), braceCp + 1);
        if (endCp <= braceCp) {
          braceCp = 0;
          endCp = 1;
        }
        StvnSourceOffsets.LineColumn lineCol = defsOffsets.lineAndColumnAtCodePoint(braceCp);
        diagnosticBag.addError(
            "Mandatory " + StvnVocabulary.KEYWORD_META + " block missing in embedded definitions payload; binary Byte 5 header declares "
                + StvnBinaryDecoder.describeMetaSummary(outerMeta),
            braceCp,
            endCp,
            lineCol.line(),
            lineCol.column(),
            null,
            DiagnosticBag.ERR_DOCUMENT_KIND_MISMATCH
        );
      }
      return;
    }

    StvnDocumentMeta innerMeta = embeddedMetaOpt.get();
    if (!outerMeta.equals(innerMeta)) {
      Optional<String> containerSourcePath = diagnosticBag.defaultSourcePath();
      boolean innerMetaHasFacetParseError = innerMeta.sourceSpan().isPresent()
          && diagnosticBag.toList().stream().anyMatch(d -> {
            StvnDocumentMeta.SourceSpan ms = innerMeta.sourceSpan().get();
            return d.severity() == StvnDiagnostic.DiagnosticSeverity.ERROR
                && Objects.equals(d.sourcePath(), containerSourcePath)
                && d.startOffset() >= ms.startOffset()
                && d.endOffset() <= ms.endOffset()
                && !d.symbolicId().filter(DiagnosticBag.ERR_RESERVED_DOMAIN_PROHIBITED::equals).isPresent();
          });
      if (innerMetaHasFacetParseError) {
        return;
      }
      int defsCpLen = defsSource.codePointCount(0, defsSource.length());
      StvnDocumentMeta.SourceSpan span = innerMeta.sourceSpan()
          .orElseGet(() -> new StvnDocumentMeta.SourceSpan(1, 0, 0, Math.max(1, Math.min(1, defsCpLen))));
      diagnosticBag.addError(
          "Binary Byte 5 metadata header (" + StvnBinaryDecoder.describeMetaSummary(outerMeta)
              + ") contradicts embedded '" + StvnVocabulary.KEYWORD_META + "' block ("
              + StvnBinaryDecoder.describeMetaSummary(innerMeta) + ")",
          span.startOffset(),
          span.endOffset(),
          span.line(),
          span.column(),
          null,
          DiagnosticBag.ERR_DOCUMENT_KIND_MISMATCH
      );
    }
  }

  /**
   * Compiles a raw STVN text document into its corresponding pure-IR {@link StvnValue} payload.
   *
   * @param input the raw STVN document text to compile
   * @return an {@link Optional} enclosing the root {@link StvnValue} payload node, or empty if no payload is present
   * @throws NullPointerException if {@code input} is {@code null}
   * @throws RuntimeException     if a syntax error or semantic validation error occurs during compilation
   * @since 2.0.0
   */
  public static Optional<StvnValue> compilePayload(String input) {
    return compilePayload(input, null, StvnParserConfig.STRICT);
  }

  /**
   * Compiles a raw STVN text document into its corresponding pure-IR {@link StvnValue} payload with an optional document path.
   *
   * @param input   the raw STVN document text to compile
   * @param docPath the optional URI or file path identifier, or {@code null}
   * @return an {@link Optional} enclosing the root {@link StvnValue} payload node, or empty if no payload is present
   * @throws NullPointerException if {@code input} is {@code null}
   * @throws RuntimeException     if a syntax error or semantic validation error occurs during compilation
   * @since 2.0.0
   */
  public static Optional<StvnValue> compilePayload(String input, @Nullable String docPath) {
    return compilePayload(input, docPath, StvnParserConfig.STRICT);
  }

  /**
   * Compiles a raw STVN text document into its corresponding pure-IR {@link StvnValue} payload with custom configuration.
   *
   * @param input   the raw STVN document text to compile
   * @param docPath the optional URI or file path identifier, or {@code null}
   * @param config  the parser configuration defining error handling and strictness
   * @return an {@link Optional} enclosing the root {@link StvnValue} payload node, or empty if no payload is present
   * @throws NullPointerException if {@code input} or {@code config} is {@code null}
   * @throws RuntimeException     if a syntax error or semantic validation error occurs during compilation
   * @since 2.0.0
   */
  public static Optional<StvnValue> compilePayload(
      String input,
      @Nullable String docPath,
      StvnParserConfig config
  ) {
    var result = compile(input, docPath, config);
    if (result.hasErrors()) {
      var first = result.diagnostics().stream()
          .filter(d -> d.severity() == StvnDiagnostic.DiagnosticSeverity.ERROR)
          .findFirst()
          .orElseGet(() -> result.diagnostics().getFirst());
      if (first.cause() instanceof StvnSyntaxCancellationException sce) {
        throw new RuntimeException(sce.getMessage(), sce);
      }
      if (first.cause() instanceof RuntimeException re
          && !(re instanceof RecognitionException)
          && !(re instanceof ParseCancellationException)) {
        throw re;
      }
      throw new RuntimeException(first.message(), first.cause());
    }
    return result.document().flatMap(StvnDocument::payload);
  }

  /**
   * Compiles an STVN document located at the given filesystem path into its pure-IR {@link StvnValue} payload.
   *
   * @param path the filesystem path of the STVN source file
   * @return an {@link Optional} enclosing the root {@link StvnValue} payload node, or empty if no payload is present
   * @throws IOException          if an I/O error occurs reading the file
   * @throws NullPointerException if {@code path} is {@code null}
   * @throws RuntimeException     if compilation fails
   * @since 2.0.0
   */
  public static Optional<StvnValue> compilePayload(Path path) throws IOException {
    Objects.requireNonNull(path, "path must not be null");
    return compilePayload(Files.readString(path), path.toString(), StvnParserConfig.STRICT);
  }

  /**
   * Parses raw STVN text into an ANTLR parse tree root context using the specified parser configuration.
   *
   * @param input  the raw STVN document text to parse
   * @param config the parser configuration defining error handling and strictness
   * @return the parsed {@code StvnParser.StvnDocumentContext} parse tree root
   * @throws NullPointerException            if {@code input} or {@code config} is {@code null}
   * @throws StvnSyntaxCancellationException if {@code config.strict()} is true and a syntax error is encountered
   */
  static StvnParser.StvnDocumentContext parse(String input, StvnParserConfig config) {
    return StvnDefsLowerer.parseDocument(input, config);
  }

  /**
   * Serializes the given pure-IR {@link StvnValue} into its canonical, whitespace-normalized STVN text representation.
   *
   * @param value the pure-IR {@link StvnValue} node to serialize
   * @return the canonical STVN string representation of the value
   * @throws NullPointerException if {@code value} is {@code null}
   * @since 2.0.0
   */
  public static String toCanonicalString(StvnValue value) {
    return new CanonicalStvnWriter().printToString(value);
  }

  /**
   * Serializes the given pure-IR {@link StvnDocument} into its canonical, whitespace-normalized STVN text representation.
   *
   * @param document the pure-IR {@link StvnDocument} to serialize
   * @return the canonical STVN string representation of the document
   * @throws NullPointerException if {@code document} is {@code null}
   * @since 2.0.0
   */
  public static String toCanonicalString(StvnDocument document) {
    return new CanonicalStvnWriter().printToString(document);
  }

  /**
   * Serializes the given pure-IR {@link StvnDocument} to compact STVN text using custom options.
   *
   * @param document the pure-IR document to serialize
   * @param options  the printer options to apply
   * @return the compact STVN string representation
   * @since 2.0.0
   */
  public static String compactPrint(StvnDocument document, PrinterOptions options) {
    return AstCompactPrinter.print(document, options);
  }

  /**
   * Serializes the given pure-IR {@link StvnDocument} to compact STVN text using default compact options.
   *
   * @param document the pure-IR document to serialize
   * @return the compact STVN string representation
   * @since 2.0.0
   */
  public static String compactPrint(StvnDocument document) {
    return AstCompactPrinter.print(document);
  }

  /**
   * Serializes the given pure-IR {@link StvnValue} payload with an explicit {@link StvnSchema} to compact STVN text.
   *
   * @param payload the pure-IR value payload to serialize
   * @param schema  the explicit pure-IR target schema
   * @param options the printer options to apply
   * @return the compact STVN string representation
   * @since 2.0.0
   */
  public static String compactPrint(StvnValue payload, StvnSchema schema, PrinterOptions options) {
    return AstCompactPrinter.print(payload, schema, options);
  }

  /**
   * Serializes the given pure-IR {@link StvnValue} payload to compact STVN text using custom options.
   *
   * @param payload the pure-IR value payload to serialize
   * @param options the printer options to apply
   * @return the compact STVN string representation
   * @since 2.0.0
   */
  public static String compactPrint(StvnValue payload, PrinterOptions options) {
    return AstCompactPrinter.print(payload, options);
  }

  /**
   * Serializes the given pure-IR {@link StvnValue} payload to compact STVN text using default compact options.
   *
   * @param payload the pure-IR value payload to serialize
   * @return the compact STVN string representation
   * @since 2.0.0
   */
  public static String compactPrint(StvnValue payload) {
    return AstCompactPrinter.print(payload);
  }

  /**
   * Generates a stable SHA-256 content-addressable storage (CAS) fingerprint of the given pure-IR {@link StvnValue}.
   *
   * @param value the pure-IR {@link StvnValue} node to fingerprint
   * @return a 32-byte cryptographic SHA-256 hash array of the canonical text preimage
   * @throws NullPointerException if {@code value} is {@code null}
   * @since 2.0.0
   */
  public static byte[] computeCasFingerprint(StvnValue value) {
    return sha256Utf8(toCanonicalString(value));
  }

  /**
   * Generates a stable SHA-256 content-addressable storage (CAS) fingerprint of the given pure-IR {@link StvnDocument}.
   *
   * @param document the pure-IR {@link StvnDocument} to fingerprint
   * @return a 32-byte cryptographic SHA-256 hash array of the canonical text preimage
   * @throws NullPointerException if {@code document} is {@code null}
   * @since 2.0.0
   */
  public static byte[] computeCasFingerprint(StvnDocument document) {
    return sha256Utf8(toCanonicalString(document));
  }

  private static byte[] sha256Utf8(String canonical) {
    try {
      var digest = MessageDigest.getInstance("SHA-256");
      return digest.digest(canonical.getBytes(StandardCharsets.UTF_8));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 algorithm missing from environment", e);
    }
  }

  /**
   * Compiles an STVN document into a monadic {@link StvnCompilationResult}, accumulating all
   * syntax and semantic diagnostics while constructing pure-IR representations.
   *
   * @param source the raw STVN source string
   * @return the monadic compilation result containing the lowered IR document and accumulated diagnostics
   * @throws NullPointerException if {@code source} is {@code null}
   * @since 1.3.0
   */
  public static StvnCompilationResult<StvnDocument> compileToResult(String source) {
    return compile(source, null, StvnParserConfig.DEFAULT);
  }

  /**
   * Compiles an STVN document with a document path identifier into a monadic {@link StvnCompilationResult}.
   *
   * @param source  the raw STVN source string
   * @param docPath the optional URI or file path identifier for relative include resolution, or {@code null}
   * @return the monadic compilation result
   * @throws NullPointerException if {@code source} is {@code null}
   * @since 1.3.0
   */
  public static StvnCompilationResult<StvnDocument> compileToResult(String source, @Nullable String docPath) {
    return compile(source, docPath, StvnParserConfig.DEFAULT);
  }

  /**
   * Compiles an STVN document with a document path and custom parser configuration into a monadic {@link StvnCompilationResult}.
   *
   * @param source  the raw STVN source string
   * @param docPath the optional URI or file path identifier for relative include resolution, or {@code null}
   * @param config  the parser configuration specifying diagnostics threshold and strictness
   * @return the monadic compilation result
   * @throws NullPointerException if {@code source} or {@code config} is {@code null}
   * @since 1.3.0
   */
  public static StvnCompilationResult<StvnDocument> compileToResult(
      String source,
      @Nullable String docPath,
      StvnParserConfig config
  ) {
    return compile(source, docPath, config);
  }

  /**
   * Compiles an STVN binary payload with a document path identifier into a monadic {@link StvnCompilationResult}.
   *
   * @param bytes   the raw STVN binary bytes
   * @param docPath the optional URI or file path identifier, or {@code null}
   * @return the monadic compilation result
   * @throws NullPointerException if {@code bytes} is {@code null}
   * @since 2.0.0
   */
  public static StvnCompilationResult<StvnDocument> compileToResult(byte[] bytes, @Nullable String docPath) {
    return compile(bytes, docPath, StvnParserConfig.DEFAULT);
  }

  /**
   * Compiles an STVN binary payload with a document path and custom parser configuration into a monadic {@link StvnCompilationResult}.
   *
   * @param bytes   the raw STVN binary bytes
   * @param docPath the optional URI or file path identifier, or {@code null}
   * @param config  the parser configuration specifying diagnostics threshold and strictness
   * @return the monadic compilation result
   * @throws NullPointerException if {@code bytes} or {@code config} is {@code null}
   * @since 2.0.0
   */
  public static StvnCompilationResult<StvnDocument> compileToResult(
      byte[] bytes,
      @Nullable String docPath,
      StvnParserConfig config
  ) {
    return compile(bytes, docPath, config);
  }

  /**
   * Checks whether a pure-IR {@link StvnValue} node or any of its descendants contains an {@link StvnValue.StvnErrorValue}.
   *
   * @param val the pure-IR value node to inspect
   * @return {@code true} if an error sentinel node is present anywhere in the subtree
   * @since 2.0.0
   */
  public static boolean hasErrorNodes(StvnValue val) {
    Objects.requireNonNull(val, "val must not be null");
    return switch (val) {
      case StvnValue.StvnErrorValue ignored -> true;
      case StvnValue.StvnSeq seq -> seq.elements().stream().anyMatch(StvnCompiler::hasErrorNodes);
      case StvnValue.StvnSet set -> set.elements().stream().anyMatch(StvnCompiler::hasErrorNodes);
      case StvnValue.StvnTuple tuple -> tuple.elements().stream().anyMatch(StvnCompiler::hasErrorNodes);
      case StvnValue.StvnMap map -> map.entries().stream()
          .anyMatch(e -> hasErrorNodes(e.key()) || hasErrorNodes(e.value()));
      case StvnValue.StvnOption opt -> opt.value().map(StvnCompiler::hasErrorNodes).orElse(false);
      case StvnValue.StvnEither either -> hasErrorNodes(either.value());
      case StvnValue.StvnUnion union -> hasErrorNodes(union.value());
      default -> false;
    };
  }

  /**
   * Structured result describing a tripartite {@code :DateTime} literal validation failure,
   * returned by {@link #validateDateTimeLiteral(String, StvnSchema.DateTimeMode)} for IDE hover
   * inspection and external literal verification.
   *
   * @param canonicalCode canonical STVN 2.0.0 diagnostic code ({@code E019}, {@code E021}, {@code E022}, or {@code E028})
   * @param symbolicId    normative symbolic diagnostic identifier from {@link DiagnosticBag}
   * @param message       unified three-part diagnostic message
   * @since 2.0.0
   */
  public record DateTimeValidationFailure(
      String canonicalCode,
      String symbolicId,
      String message
  ) {
    /**
     * Validates non-null record components for a tripartite {@code :DateTime} validation failure.
     *
     * @param canonicalCode canonical STVN 2.0.0 diagnostic code
     * @param symbolicId    normative symbolic diagnostic identifier
     * @param message       unified three-part diagnostic message
     * @throws NullPointerException if any component is {@code null}
     */
    public DateTimeValidationFailure {
      Objects.requireNonNull(canonicalCode, "canonicalCode must not be null");
      Objects.requireNonNull(symbolicId, "symbolicId must not be null");
      Objects.requireNonNull(message, "message must not be null");
    }
  }

  /**
   * Validates a raw STVN string literal token (simple quoted or fenced) against the specified
   * tripartite {@link StvnSchema.DateTimeMode}, returning empty when valid or a unified
   * {@link DateTimeValidationFailure} when invalid.
   *
   * @param rawLiteralText raw STVN string literal text including enclosing quotes or fences
   * @param mode           governing {@link StvnSchema.DateTimeMode}
   * @return empty if the literal satisfies the mode contract; a {@link DateTimeValidationFailure} otherwise
   * @throws NullPointerException if {@code rawLiteralText} or {@code mode} is {@code null}
   * @since 2.0.0
   */
  public static Optional<DateTimeValidationFailure> validateDateTimeLiteral(
      String rawLiteralText,
      StvnSchema.DateTimeMode mode
  ) {
    return StvnPayloadLowerer.validateDateTimeLiteral(rawLiteralText, mode)
        .map(f -> new DateTimeValidationFailure(f.canonicalCode(), f.symbolicId(), f.message()));
  }

  /**
   * Analyzes a raw STVN text document deterministically, collecting any syntax or semantic diagnostics.
   *
   * @param source the raw STVN document text to analyze
   * @return a {@link StvnAnalysisResult} containing either the compiled {@link StvnDocument} or a list of diagnostics
   */
  public static StvnAnalysisResult<Optional<StvnDocument>, List<StvnDiagnostic>> analyze(String source) {
    return analyze(source, null, StvnParserConfig.STRICT);
  }

  /**
   * Analyzes a raw STVN text document deterministically with a document path, collecting any syntax or semantic diagnostics.
   *
   * @param source  the raw STVN document text to analyze
   * @param docPath the optional URI or file path identifier for relative include resolution, or {@code null}
   * @return a {@link StvnAnalysisResult} containing either the compiled {@link StvnDocument} or a list of diagnostics
   * @throws NullPointerException if {@code source} is {@code null}
   */
  public static StvnAnalysisResult<Optional<StvnDocument>, List<StvnDiagnostic>> analyze(
      String source,
      @Nullable String docPath
  ) {
    return analyze(source, docPath, StvnParserConfig.STRICT);
  }

  /**
   * Analyzes a raw STVN text document deterministically using the specified parser configuration,
   * collecting any syntax or semantic diagnostics.
   *
   * @param source  the raw STVN document text to analyze
   * @param docPath the optional URI or file path identifier for relative include resolution, or {@code null}
   * @param config  the parser configuration defining error handling and strictness
   * @return a {@link StvnAnalysisResult} containing either the compiled {@link StvnDocument} or a list of diagnostics
   * @throws NullPointerException if {@code source} or {@code config} is {@code null}
   */
  public static StvnAnalysisResult<Optional<StvnDocument>, List<StvnDiagnostic>> analyze(
      String source,
      @Nullable String docPath,
      StvnParserConfig config
  ) {
    Objects.requireNonNull(source, "source must not be null");
    Objects.requireNonNull(config, "config must not be null");

    var result = compile(source, docPath, config);
    if (result.hasErrors() || !result.diagnostics().isEmpty()) {
      return new StvnAnalysisResult<>(Optional.empty(), result.diagnostics());
    }
    return new StvnAnalysisResult<>(result.document(), List.of());
  }

  private static void mapUnexpectedLoweringException(
      Throwable t,
      String source,
      DiagnosticBag diagnosticBag
  ) {
    int startOffset = -1;
    int endOffset = -1;
    String symbolicId = DiagnosticBag.ERR_MALFORMED_SCHEMA;
    if (t instanceof org.stvnadore.core.validation.MalformedSchemaException e) {
      startOffset = e.startOffset();
      endOffset = e.endOffset();
      symbolicId = DiagnosticBag.ERR_MALFORMED_SCHEMA;
    } else if (t instanceof org.stvnadore.core.validation.StvnMalformedLiteralException e) {
      startOffset = e.startOffset();
      endOffset = e.endOffset();
      symbolicId = DiagnosticBag.ERR_INVALID_NUMERIC_LITERAL;
    } else if (t instanceof org.stvnadore.core.validation.StvnCollectionCollisionException e) {
      startOffset = e.startOffset();
      endOffset = e.endOffset();
      symbolicId = DiagnosticBag.ERR_DUPLICATE_SET_ELEMENT;
    } else if (t instanceof org.stvnadore.core.validation.StvnIntegerOverflowException e) {
      startOffset = e.startOffset();
      endOffset = e.endOffset();
      symbolicId = DiagnosticBag.ERR_INTEGER_OVERFLOW;
    } else if (t instanceof org.stvnadore.core.validation.MalformedPayloadException e) {
      startOffset = e.startOffset();
      endOffset = e.endOffset();
      symbolicId = DiagnosticBag.ERR_CONSTRAINT_VIOLATION;
    }
    int line = -1;
    int column = -1;
    StvnSourceOffsets sourceOffsets = StvnSourceOffsets.fromSource(source);
    if (startOffset >= 0 && startOffset <= sourceOffsets.codePointLength()) {
      StvnSourceOffsets.LineColumn resolved = sourceOffsets.lineAndColumnAtCodePoint(startOffset);
      line = resolved.line();
      column = resolved.column();
    }
    String rawMsg = t.getMessage() != null ? t.getMessage() : t.toString();
    String sanitizedMsg = StvnSyntaxErrorSanitizer.purgeResidualAntlrJargon(rawMsg);
    diagnosticBag.addError(sanitizedMsg, startOffset, endOffset, line, column, t, symbolicId);
  }

  private static boolean hasCanonicalStrictHeader(String source) {
    int limit = Math.min(source.length(), 512);
    int idx = 0;
    while (idx < limit) {
      while (idx < limit && (source.charAt(idx) == ' ' || source.charAt(idx) == '\r' || source.charAt(idx) == '\n')) {
        idx++;
      }
      if (idx + 1 < limit && source.charAt(idx) == '/' && source.charAt(idx + 1) == '/') {
        int lineEnd = source.indexOf('\n', idx);
        if (lineEnd < 0) {
          lineEnd = source.length();
        }
        String commentLine = source.substring(idx, lineEnd);
        if (commentLine.contains("@mode: CANONICAL_STRICT")) {
          return true;
        }
        idx = lineEnd + 1;
      } else {
        break;
      }
    }
    return false;
  }
}
