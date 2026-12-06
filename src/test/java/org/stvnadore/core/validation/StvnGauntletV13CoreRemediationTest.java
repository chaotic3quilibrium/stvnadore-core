package org.stvnadore.core.validation;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.stvnadore.core.StvnCompilationResult;
import org.stvnadore.core.StvnCompiler;
import org.stvnadore.core.StvnDiagnostic;
import org.stvnadore.core.StvnDiagnostic.DiagnosticSeverity;
import org.stvnadore.core.StvnParserConfig;
import org.stvnadore.core.StvnSchemaFlattener;
import org.stvnadore.core.StvnSourceOffsets;
import org.stvnadore.core.StvnVocabulary;
import org.stvnadore.core.binary.SchemaIdentityStrategy;
import org.stvnadore.core.binary.StvnBinaryDecoder;
import org.stvnadore.core.binary.StvnBinaryEncoder;
import org.stvnadore.core.ir.StvnDocument;
import org.stvnadore.core.ir.StvnDocumentKind;
import org.stvnadore.core.ir.StvnDocumentMeta;
import org.stvnadore.core.ir.StvnValue;
import org.stvnadore.core.printer.AstCompactPrinter;
import org.stvnadore.core.printer.AstPrettyPrinter;
import org.stvnadore.core.printer.StvnSourceFormatter;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * End-to-end regression suite verifying Gauntlet v13 Core Remediation invariants ({@code C1}–{@code C4}):
 * <ul>
 *   <li><b>C1:</b> Malformed {@code mapEntry} ({@code []}, {@code [k]}, {@code [k v extra ...]}, unclosed {@code [})
 *       recovery, exact {@code 0}-based USV coordinate pinning, STE prose (zero {@code :Enum[]} misclassification),
 *       {@code M == N} entry cardinality isolation, and {@link StvnSourceFormatter} fail-closed cancellation.</li>
 *   <li><b>C2:</b> Dependency-ordered {@code :Type}-before-{@code #CONST} topological emission across
 *       {@link StvnSchemaFlattener}, {@code CanonicalStvnWriter}, {@link AstPrettyPrinter}, {@link AstCompactPrinter},
 *       and {@code .stvn_bd} binary frames.</li>
 *   <li><b>C3:</b> Textual {@code E032} ({@code ERR_INVALID_FILENAME_STEM}) {@code :meta} {@code KW_META} / root
 *       {@code '{'} coordinate pinning, explicit stem-count and empty-stem STE prose, {@code W001}/{@code W002}
 *       suppression, and non-poisoning Pass 2 &amp; Pass 3 continuation.</li>
 *   <li><b>C4:</b> {@code :String} {@code E012} ({@code ERR_CONSTRAINT_VIOLATION}) astral USV and UTF-8 lexical
 *       bound violations co-existing with sibling single-line and multi-line {@code E025}/{@code E026} malformed
 *       fenced string slots.</li>
 * </ul>
 */
@NullMarked
class StvnGauntletV13CoreRemediationTest {

  private static int usvOffset(String source, int utf16Offset) {
    return StvnSourceOffsets.fromSource(source).utf16ToCodePointOffset(utf16Offset);
  }

  // ===========================================================================
  // Target C1 — Malformed mapEntry Recovery, Pinning, STE Prose & M == N
  // ===========================================================================

  @Test
  @DisplayName("C1-01: Stage 7 reproducer { [\"example\"] } on { #minSize 1 #maxSize 4 } :Map emits 1 E002 on ']' with 0 :Enum[] or E017 cascades")
  void testStage7SingleElementMapEntryPinsToCloseBracketWithZeroCardinalityCascade() {
    String source = """
        {
          :defs {
            :AxisCode { #minSize 2 #maxSize 12 } :String
            :CellNote { #minSize 1 #maxSize 32 } :String
          }
          :type { #minSize 1 #maxSize 4 } :Map(:AxisCode :CellNote)
          :body { ["example"] }
        }
        """;

    StvnCompilationResult<StvnDocument> result = StvnCompiler.compile(source, "stage7_probe.stvn", StvnParserConfig.DEFAULT);
    Assertions.assertTrue(result.hasErrors());
    Assertions.assertEquals(
        1,
        result.diagnostics().size(),
        "Expected strictly 1 E002 diagnostic with 0 secondary E017 underflow cascades: " + result.diagnostics()
    );

    StvnDiagnostic diag = result.diagnostics().getFirst();
    Assertions.assertEquals("E002", diag.canonicalCode().orElse(null));
    Assertions.assertEquals("STVN_SYNTAX_ERROR", diag.symbolicId().orElse(null));
    Assertions.assertFalse(diag.message().contains(":Enum"), "Must never misclassify mapEntry ']' as :Enum[]: " + diag.message());
    Assertions.assertEquals(
        "STVN Syntax Error: incomplete map entry: expected value before ']' in '[key value]'",
        diag.message()
    );

    int closeBracketUtf16 = source.indexOf("] }");
    int closeBracketUsv = usvOffset(source, closeBracketUtf16);
    Assertions.assertEquals(closeBracketUsv, diag.startOffset());
    Assertions.assertEquals(closeBracketUsv + 1, diag.endOffset());

    StvnValue payload = result.document().flatMap(StvnDocument::payload).orElseThrow();
    StvnValue.StvnMap mapVal = Assertions.assertInstanceOf(StvnValue.StvnMap.class, payload);
    Assertions.assertEquals(1, mapVal.entries().size(), "Must retain 1 StvnErrorValue-backed entry slot");
  }

  @Test
  @DisplayName("C1-02: Empty '[]', 1-element invalid key, >=3 excess slice, and invertible sibling isolation")
  void testMalformedMapEntryAllAritiesValidateHealthySlotsWithoutFalseCollisions() {
    String source = """
        {
          :defs {
            :AxisCode { #minSize 2 #maxSize 8 } :String
            :CellNote { #minSize 2 #maxSize 16 } :String
          }
          :type { #invertible #minSize 1 #maxSize 6 } :Map(:AxisCode :CellNote)
          :body {
            [   ]
            ["x"]
            ["K1" "V1" "ex1" "ex2"]
            ["K2"]
            ["K3" "V3"]
          }
        }
        """;

    var result = StvnCompiler.compile(source, "map_all_arities.stvn", StvnParserConfig.DEFAULT);
    List<StvnDiagnostic> diags = result.diagnostics();
    Assertions.assertEquals(5, diags.size(), "Expected 4 wrong-arity E002 + 1 key E012 with 0 duplicate/cardinality cascades: " + diags);

    // 1. Empty [   ] pinned across full bracket pair
    StvnDiagnostic d0 = diags.get(0);
    Assertions.assertEquals("E002", d0.canonicalCode().orElse(null));
    Assertions.assertEquals("STVN Syntax Error: empty map entry '[]': expected '[key value]'", d0.message());
    int emptyStart = usvOffset(source, source.indexOf("[   ]"));
    Assertions.assertEquals(emptyStart, d0.startOffset());
    Assertions.assertEquals(emptyStart + 5, d0.endOffset());

    // 2. ["x"] validates key against :AxisCode (#minSize 2) first, then pins E002 to ']'
    StvnDiagnostic d1 = diags.get(1);
    Assertions.assertEquals("E012", d1.canonicalCode().orElse(null));
    Assertions.assertEquals(DiagnosticBag.ERR_CONSTRAINT_VIOLATION, d1.symbolicId().orElse(null));

    StvnDiagnostic d2 = diags.get(2);
    Assertions.assertEquals("E002", d2.canonicalCode().orElse(null));
    Assertions.assertEquals("STVN Syntax Error: incomplete map entry: expected value before ']' in '[key value]'", d2.message());
    int xClose = usvOffset(source, source.indexOf("\"]", source.indexOf("[\"x\"]")) + 1);
    Assertions.assertEquals(xClose, d2.startOffset());
    Assertions.assertEquals(xClose + 1, d2.endOffset());

    // 3. ["K1" "V1" "ex1" "ex2"] pins strictly across excess slice ["ex1" .. "ex2"]
    StvnDiagnostic d3 = diags.get(3);
    Assertions.assertEquals("E002", d3.canonicalCode().orElse(null));
    Assertions.assertEquals("STVN Syntax Error: excess elements in map entry: expected '[key value]', found 4 elements", d3.message());
    int exStart = usvOffset(source, source.indexOf("\"ex1\""));
    int exEnd = usvOffset(source, source.indexOf("\"ex2\"") + 5);
    Assertions.assertEquals(exStart, d3.startOffset());
    Assertions.assertEquals(exEnd, d3.endOffset());

    // 4. Second incomplete ["K2"] does NOT collide on synthetic value sentinel in #invertible map
    StvnDiagnostic d4 = diags.get(4);
    Assertions.assertEquals("E002", d4.canonicalCode().orElse(null));
    Assertions.assertTrue(diags.stream().noneMatch(d -> "E017".equals(d.canonicalCode().orElse("")) || "E018".equals(d.canonicalCode().orElse(""))));
  }

  @Test
  @DisplayName("C1-03: Prefix-tagged '#Some' map key disambiguates :Enum key vs incomplete :Option key and formats cleanly")
  void testPrefixTaggedMapKeyAndSourceFormatterFailClosedBehavior() {
    String validEnumKeyMap = """
        {
          :defs {
            :Tag :Enum [ #Some #None ]
          }
          :type :Map(:Tag :String)
          :body {
            [#Some "alpha"]
          }
        }
        """;
    var validRes = StvnCompiler.compile(validEnumKeyMap, "enum_key_map.stvn", StvnParserConfig.DEFAULT);
    Assertions.assertTrue(validRes.isSuccess(), () -> "Expected valid #Some :Enum key map: " + validRes.diagnostics());
    Assertions.assertTrue(StvnSourceFormatter.tryFormat(validEnumKeyMap).isPresent());

    String incompleteOptionKeyMap = """
        {
          :type :Map(:Option(:String) :Int)
          :body { [#Some "alpha"] }
        }
        """;
    var incompleteRes = StvnCompiler.compile(incompleteOptionKeyMap, "opt_key_incomplete.stvn", StvnParserConfig.DEFAULT);
    Assertions.assertEquals(1, incompleteRes.diagnostics().size());
    Assertions.assertEquals("E002", incompleteRes.diagnostics().getFirst().canonicalCode().orElse(null));
    Assertions.assertTrue(incompleteRes.diagnostics().getFirst().message().contains("incomplete map entry"));

    // Operation 1 StvnSourceFormatter fails closed on [], [k], and [k v extra]
    Assertions.assertEquals(Optional.empty(), StvnSourceFormatter.tryFormat("{ :type :Map(:String :Int) :body { [] } }"));
    Assertions.assertEquals(Optional.empty(), StvnSourceFormatter.tryFormat("{ :type :Map(:String :Int) :body { [\"only\"] } }"));
    Assertions.assertEquals(Optional.empty(), StvnSourceFormatter.tryFormat("{ :type :Map(:String :Int) :body { [\"k\" 1 2] } }"));
    Assertions.assertThrows(
        StvnSyntaxCancellationException.class,
        () -> StvnSourceFormatter.format("{ :type :Map(:String :Int) :body { [\"only\"] } }")
    );
  }

  // ===========================================================================
  // Target C2 — Dependency-Ordered :Type-Before-#CONST Topological Emission
  // ===========================================================================

  @Test
  @DisplayName("C2-01: Stage 10c hermetic .stvn_d flattener, CanonicalStvnWriter, AstPrettyPrinter, AstCompactPrinter, and .stvn_bd emit :Type before dependent #CONST")
  void testStage10cTopologicalTypeBeforeDependentConstAcrossAllSerializers() {
    String stage10cSource = """
        {
          :meta {
            #name "v13_stage10c_array_correlator"
            #domain "interferometry"
            #kind #DEFS
          }
          :defs {
            #CALIB_NOTE :CorrelatorNote "BASELINE-OK"
            :package :interferometry/delay {
              #DEFAULT_WINDOW :RelayWindowTuple ( 0 2500 )
              :RelayWindowTuple :Tuple( :TickNs :SpanNs )
              :SpanNs { #ns #minIncl 1 #maxExcl 10000 } :TimeEpoch
              :TickNs { #ns #minIncl 0 #maxExcl 10000 } :TimeEpoch
            }
            :CorrelatorNote { #minSize 2 #maxSize 64 } :String
          }
        }
        """;

    String flattened = StvnSchemaFlattener.flatten(
        Map.of("v13_stage10c_array_correlator.interferometry.stvn_d", stage10cSource),
        "v13_stage10c_array_correlator.interferometry.stvn_d"
    );
    var compiled = StvnCompiler.compile(
        stage10cSource,
        "v13_stage10c_array_correlator.interferometry.stvn_d",
        StvnParserConfig.DEFAULT
    );
    Assertions.assertTrue(compiled.isSuccess(), () -> "Unexpected diagnostics: " + compiled.diagnostics());
    StvnDocument doc = compiled.document().orElseThrow();

    String canonical = StvnCompiler.toCanonicalString(doc);
    String pretty = AstPrettyPrinter.print(doc);
    String compact = AstCompactPrinter.print(doc);

    // 1:1 CanonicalStvnWriter == StvnSchemaFlattener preimage equivalence
    Assertions.assertEquals(canonical, flattened);

    for (String serialized : List.of(flattened, canonical, pretty, compact)) {
      int corType = serialized.indexOf(":CorrelatorNote");
      int spanType = serialized.indexOf(":interferometry/delay/SpanNs");
      int tickType = serialized.indexOf(":interferometry/delay/TickNs");
      int tupleType = serialized.indexOf(":interferometry/delay/RelayWindowTuple");
      int calibConst = serialized.indexOf("#CALIB_NOTE");
      int winConst = serialized.indexOf("#interferometry/delay/DEFAULT_WINDOW");

      Assertions.assertTrue(corType > 0 && spanType > 0 && tickType > 0 && tupleType > 0);
      Assertions.assertTrue(spanType < tupleType && tickType < tupleType, "Leaf types must precede :RelayWindowTuple in:\n" + serialized);
      Assertions.assertTrue(corType < calibConst, ":CorrelatorNote must precede #CALIB_NOTE in:\n" + serialized);
      Assertions.assertTrue(tupleType < winConst, ":RelayWindowTuple must precede #DEFAULT_WINDOW in:\n" + serialized);
    }

    // Verify binary .stvn_bd embedded definitions text also preserves :Type-before-#CONST order and round-trips cleanly
    StvnBinaryEncoder encoder = new StvnBinaryEncoder(true, new SchemaIdentityStrategy.UniversalDefault(), false);
    ByteBuffer encodedBd = encoder.encode(doc);
    byte[] bdBytes = new byte[encodedBd.remaining()];
    encodedBd.get(bdBytes);
    String bdUtf8Slice = new String(bdBytes, StandardCharsets.UTF_8);
    Assertions.assertTrue(bdUtf8Slice.indexOf(":CorrelatorNote") < bdUtf8Slice.indexOf("#CALIB_NOTE"));
    var decodedBdRes = StvnCompiler.compile(bdBytes, "v13_stage10c_array_correlator.interferometry.stvn_bd", StvnParserConfig.DEFAULT);
    Assertions.assertTrue(decodedBdRes.isSuccess(), () -> "Binary .stvn_bd round-trip failed: " + decodedBdRes.diagnostics());
  }

  // ===========================================================================
  // Target C3 — Textual E032 :meta Pinning, Multi-Stem Prose & Continuation
  // ===========================================================================

  @Test
  @DisplayName("C3-01: Stage 12 4-stem filename pins E032 to ':meta' KW_META, reports stem count, suppresses W001/W002, and continues Pass 2/3")
  void testStage12MultiStemPinsToKwMetaSuppressesStemWarningsAndContinuesBodyLowering() {
    String source = """
        // Leading header comment shifting offsets
        {
          :meta {
            #name "v13_stage12_astrometry"
            #kind #BODY
          }
          :defs {
            :ParallaxMas { #size 32 #minIncl 1 #maxExcl 500 } :Int
          }
          :type :ParallaxMas
          :body 999
        }
        """;
    String multiStemName = "v13_stage12_astrometry.astrometry.stvnv13_stage12_astrometry.astrometry.stvn";
    var res = StvnCompiler.compile(source, multiStemName, StvnParserConfig.DEFAULT);

    Assertions.assertTrue(res.hasErrors(), "Repository ingress hasErrors() check must remain true on E032");
    Assertions.assertFalse(res.isSuccess());
    Assertions.assertTrue(res.document().flatMap(StvnDocument::payload).isPresent(), "Must return partial document with lowered :body");

    List<StvnDiagnostic> diags = res.diagnostics();
    Assertions.assertEquals(3, diags.size(), "Expected E032 + W003 + :body E012 (0 W001/W002): " + diags);

    StvnDiagnostic e032 = diags.get(0);
    Assertions.assertEquals("E032", e032.canonicalCode().orElse(null));
    Assertions.assertEquals(DiagnosticBag.ERR_INVALID_FILENAME_STEM, e032.symbolicId().orElse(null));
    int kwMetaStart = usvOffset(source, source.indexOf(StvnVocabulary.KEYWORD_META));
    Assertions.assertEquals(kwMetaStart, e032.startOffset());
    Assertions.assertEquals(kwMetaStart + StvnVocabulary.KEYWORD_META.length(), e032.endOffset());
    Assertions.assertTrue(e032.message().contains("found 4 dot-separated stem segments before '.stvn'"));
    Assertions.assertTrue(e032.message().contains("filename must contain exactly one or two dot-separated stem segments"));

    Assertions.assertEquals("W003", diags.get(1).canonicalCode().orElse(null));
    Assertions.assertEquals("E012", diags.get(2).canonicalCode().orElse(null));
    Assertions.assertEquals(DiagnosticBag.ERR_CONSTRAINT_VIOLATION, diags.get(2).symbolicId().orElse(null));
  }

  @Test
  @DisplayName("C3-02: Missing :meta pins E032 to root '{' after comments; empty stem segments and binary Byte 5 [5, 6) verified")
  void testMissingMetaRootBracePinningEmptyStemAndBinaryByte5Invariance() {
    String noMetaWithComment = "// Comment on line 1\n{ :type { #minIncl 1 #maxExcl 10 } :Int :body 50 }";
    var noMetaRes = StvnCompiler.compile(noMetaWithComment, "a.b.c.stvn", StvnParserConfig.DEFAULT);
    Assertions.assertEquals(2, noMetaRes.diagnostics().size(), "Expected E032 on '{' + E012 on 50: " + noMetaRes.diagnostics());

    StvnDiagnostic rootBraceE032 = noMetaRes.diagnostics().get(0);
    int braceOffset = usvOffset(noMetaWithComment, noMetaWithComment.indexOf('{'));
    Assertions.assertEquals(braceOffset, rootBraceE032.startOffset());
    Assertions.assertEquals(braceOffset + 1, rootBraceE032.endOffset());
    Assertions.assertEquals(2, rootBraceE032.line());
    Assertions.assertEquals("E012", noMetaRes.diagnostics().get(1).canonicalCode().orElse(null));

    // Empty interior stem segment on textual and binary units
    var emptyStemText = StvnCompiler.compile("{ :meta { #kind #BODY } :type :Int :body 1 }", "bad..stvn", StvnParserConfig.DEFAULT);
    Assertions.assertTrue(emptyStemText.hasErrors());
    Assertions.assertEquals("E032", emptyStemText.diagnostics().getFirst().canonicalCode().orElse(null));
    Assertions.assertTrue(emptyStemText.diagnostics().getFirst().message().contains("empty stem segment before '.stvn' is prohibited"));

    StvnValue ir = StvnCompiler.compilePayload("{ :type :Int :body 7 }").orElseThrow();
    StvnBinaryEncoder binEncoder = new StvnBinaryEncoder(true, new SchemaIdentityStrategy.SelfDescribingSchema("{ :type :Int :body 0 }"));
    ByteBuffer buf = binEncoder.encode(ir, new StvnDocumentMeta(Optional.of("a"), Optional.empty(), Optional.of(StvnDocumentKind.BODY)));
    byte[] binBytes = new byte[buf.remaining()];
    buf.get(binBytes);
    StvnBinaryDecoder.open(ByteBuffer.wrap(binBytes));

    var binMultiRes = StvnCompiler.compile(binBytes, "a.b.c.stvn_b", StvnParserConfig.DEFAULT);
    Assertions.assertTrue(binMultiRes.hasErrors());
    StvnDiagnostic binDiag = binMultiRes.diagnostics().getFirst();
    Assertions.assertEquals("E032", binDiag.canonicalCode().orElse(null));
    Assertions.assertEquals(5, binDiag.startOffset());
    Assertions.assertEquals(6, binDiag.endOffset());
    Assertions.assertTrue(binDiag.message().contains("found 3 dot-separated stem segments before '.stvn_b'"));
  }

  // ===========================================================================
  // Target C4 — :String E012 Astral USV & UTF-8 Lexical Bounds + E025/E026
  // ===========================================================================

  @Test
  @DisplayName("C4-01: Stage 4 astral USV #minSize/#maxSize and #minExcl/#maxExcl emit (E012, ERR_CONSTRAINT_VIOLATION) alongside E025 and single/multi-line E026")
  void testStage4AstralUsvAndLexicalBoundsCoexistWithMalformedFencedStrings() {
    String source = """
        {
          :meta {
            #name "v13_stage4_epigraphy"
            #domain "epigraphy"
            #kind #BODY
          }
          :defs {
            :GlyphPair { #minSize 2 #maxSize 2 } :String
            :LexCode { #minExcl "B0" #maxExcl "ZZ99" } :String
          }
          :type :Tuple( :GlyphPair :GlyphPair :LexCode :LexCode :String :String :String :GlyphPair )
          :body (
            "🔬"
            "🔬🧪🌋"
            "B0"
            "ZZ99"
            \"\"\"[ALPHA]
              mismatched[BETA]\"\"\"
            \"\"\"->[LEGACY]
              prohibited multiline[LEGACY]\"\"\"
            \"\"\"->[INLINE] prohibited single line [INLINE]\"\"\"
            "🔭"
          )
        }
        """;

    var res = StvnCompiler.compile(source, "v13_stage4_epigraphy.epigraphy.stvn", StvnParserConfig.DEFAULT);
    Assertions.assertTrue(res.hasErrors());
    List<StvnDiagnostic> errors = res.diagnostics().stream()
        .filter(d -> d.severity() == DiagnosticSeverity.ERROR)
        .toList();
    Assertions.assertEquals(8, errors.size(), "Expected 5 E012 + 1 E025 + 2 E026 diagnostics: " + errors);

    List<StvnDiagnostic> e012List = errors.stream()
        .filter(d -> "E012".equals(d.canonicalCode().orElse("")))
        .toList();
    Assertions.assertEquals(5, e012List.size(), "All 5 :String bound violations (including trailing slot after single-line E026) must fire");
    for (StvnDiagnostic d : e012List) {
      Assertions.assertEquals(
          DiagnosticBag.ERR_CONSTRAINT_VIOLATION,
          d.symbolicId().orElse(null),
          "Every :String payload E012 must carry ERR_CONSTRAINT_VIOLATION so Plugin 30-inspection mode retains Pass A squigglies"
      );
    }

    // Verify exact 0-based USV offsets on astral scalar literals ("🔬" = 3 USVs including quotes; "🔬🧪🌋" = 5 USVs including quotes)
    int firstAstralStart = usvOffset(source, source.indexOf("\"🔬\""));
    Assertions.assertEquals(firstAstralStart, e012List.get(0).startOffset());
    Assertions.assertEquals(firstAstralStart + 3, e012List.get(0).endOffset());

    int secondAstralStart = usvOffset(source, source.indexOf("\"🔬🧪🌋\""));
    Assertions.assertEquals(secondAstralStart, e012List.get(1).startOffset());
    Assertions.assertEquals(secondAstralStart + 5, e012List.get(1).endOffset());

    int trailingAstralStart = usvOffset(source, source.indexOf("\"🔭\""));
    Assertions.assertEquals(trailingAstralStart, e012List.get(4).startOffset());
    Assertions.assertEquals(trailingAstralStart + 3, e012List.get(4).endOffset());

    Assertions.assertEquals(1L, errors.stream().filter(d -> "E025".equals(d.canonicalCode().orElse(""))).count());
    Assertions.assertEquals(2L, errors.stream().filter(d -> "E026".equals(d.canonicalCode().orElse(""))).count());
  }
}
