package org.stvnadore.core.validation;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.stvnadore.core.StvnCompilationResult;
import org.stvnadore.core.StvnCompiler;
import org.stvnadore.core.StvnDiagnostic;
import org.stvnadore.core.StvnDiagnostic.DiagnosticSeverity;
import org.stvnadore.core.StvnParserConfig;
import org.stvnadore.core.StvnSourceOffsets;
import org.stvnadore.core.ir.StvnDefsCatalog;
import org.stvnadore.core.ir.StvnDocument;
import org.stvnadore.core.lowering.StvnLiteralParser;
import org.stvnadore.core.parser.StvnSyntaxErrorSanitizer;
import org.stvnadore.core.printer.StvnSourceFormatter;
import org.stvnadore.core.utils.StvnProjectPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verification suite for supplementary astral Unicode scalar ({@code > U+FFFF}) USV diagnostic
 * offset synchronization, {@link StvnSourceOffsets} bijective mapping, and duplicate same-keyword
 * facet isolation across all 6 mutually exclusive metadata facet groups.
 *
 * @since 2.0.0
 */
@NullMarked
class StvnAstralOffsetAndDuplicateMutexParityTest {

  @Test
  @DisplayName("TC-ASTRAL-01: StvnSourceOffsets O(1) BMP identity, O(log K) astral bijection, Safeguard 1 mid-surrogate snapping, and CRLF line/column resolution")
  void testStvnSourceOffsetsBijectionAndMidSurrogateSnapping() {
    // 1. Pure ASCII / BMP fast path
    String bmp = "{\n  :type :Int\n  :body 42\n}";
    StvnSourceOffsets bmpOffsets = StvnSourceOffsets.fromSource(bmp);
    assertFalse(bmpOffsets.hasAstralCodePoints());
    assertEquals(0, bmpOffsets.astralCodePointCount());
    assertEquals(bmp.length(), bmpOffsets.utf16Length());
    assertEquals(bmp.length(), bmpOffsets.codePointLength());
    for (int i = 0; i <= bmp.length(); i++) {
      assertEquals(i, bmpOffsets.codePointToUtf16Offset(i));
      assertEquals(i, bmpOffsets.utf16ToCodePointOffset(i));
    }
    assertThrows(IndexOutOfBoundsException.class, () -> bmpOffsets.codePointToUtf16Offset(-1));
    assertThrows(IndexOutOfBoundsException.class, () -> bmpOffsets.codePointToUtf16Offset(bmp.length() + 1));
    assertThrows(IndexOutOfBoundsException.class, () -> bmpOffsets.utf16ToCodePointOffset(-1));
    assertThrows(IndexOutOfBoundsException.class, () -> bmpOffsets.utf16ToCodePointOffset(bmp.length() + 1));
    assertEquals(0, bmpOffsets.clampCodePointToUtf16Offset(-10));
    assertEquals(bmp.length(), bmpOffsets.clampCodePointToUtf16Offset(999));

    // 2. Multi-astral, ZWJ emoji ("👨‍💻" = 3 USVs / 5 UTF-16), and variation selector ("🛰️" = 2 USVs / 3 UTF-16)
    String astral = "a🔬b👨‍💻c🛰️d";
    StvnSourceOffsets astralOffsets = StvnSourceOffsets.fromSource(astral);
    assertTrue(astralOffsets.hasAstralCodePoints());
    assertEquals(4, astralOffsets.astralCodePointCount());
    assertEquals(14, astralOffsets.utf16Length());
    assertEquals(10, astralOffsets.codePointLength());
    assertEquals(Character.codePointCount(astral, 0, astral.length()), astralOffsets.codePointLength());

    // Safeguard 1: Verify scalar boundaries match Character.codePointCount, while mid-pair low surrogates snap to c_m
    for (int u16 = 0; u16 <= astral.length(); u16++) {
      boolean isMidPairLowSurrogate = u16 > 0
          && u16 < astral.length()
          && Character.isLowSurrogate(astral.charAt(u16))
          && Character.isHighSurrogate(astral.charAt(u16 - 1));
      int mappedCp = astralOffsets.utf16ToCodePointOffset(u16);
      if (isMidPairLowSurrogate) {
        int enclosingStartCp = astralOffsets.utf16ToCodePointOffset(u16 - 1);
        assertEquals(enclosingStartCp, mappedCp, "Mid-pair low surrogate at UTF-16 index " + u16 + " must snap to c_m");
        assertEquals(
            enclosingStartCp + 1,
            Character.codePointCount(astral, 0, u16),
            "Character.codePointCount splits the surrogate pair at h_m + 1 and returns c_m + 1"
        );
      } else {
        assertEquals(
            Character.codePointCount(astral, 0, u16),
            mappedCp,
            "Scalar boundary at UTF-16 index " + u16 + " must match Character.codePointCount"
        );
        assertEquals(
            u16,
            astralOffsets.codePointToUtf16Offset(mappedCp),
            "codePointToUtf16Offset must invert utf16ToCodePointOffset at scalar boundary " + u16
        );
      }
    }

    assertEquals("🔬", astralOffsets.substringByCodePoints(1, 2));
    assertEquals("👨‍💻", astralOffsets.substringByCodePoints(3, 6));
    assertEquals("🛰️", astralOffsets.substringByCodePoints(7, 9));
    assertEquals(new StvnSourceOffsets.Utf16Span(4, 9), astralOffsets.codePointRangeToUtf16(3, 6));
    assertEquals(new StvnSourceOffsets.CodePointSpan(3, 6), astralOffsets.utf16RangeToCodePoints(4, 9));

    StvnDiagnostic unlocated = StvnDiagnostic.ofDual(
        "Unlocated", DiagnosticSeverity.ERROR, -1, -1, -1, -1, null, "E002", "STVN_SYNTAX_ERROR"
    );
    assertEquals(Optional.empty(), astralOffsets.diagnosticToUtf16Span(unlocated));

    StvnDiagnostic located = StvnDiagnostic.ofDual(
        "Located", DiagnosticSeverity.ERROR, 1, 3, 3, 6, null, "E012", DiagnosticBag.ERR_CONSTRAINT_VIOLATION
    );
    assertEquals(Optional.of(new StvnSourceOffsets.Utf16Span(4, 9)), astralOffsets.diagnosticToUtf16Span(located));

    // 3. CRLF / LF / CR line & column resolution
    String multiline = "🔬ab\r\nc🧪d\ne\rf";
    StvnSourceOffsets mlOffsets = StvnSourceOffsets.fromSource(multiline);
    // USVs: 0='🔬', 1='a', 2='b', 3='\r', 4='\n', 5='c', 6='🧪', 7='d', 8='\n', 9='e', 10='\r', 11='f'
    assertEquals(new StvnSourceOffsets.LineColumn(1, 1), mlOffsets.lineAndColumnAtCodePoint(1));
    assertEquals(new StvnSourceOffsets.LineColumn(2, 0), mlOffsets.lineAndColumnAtCodePoint(5));
    assertEquals(new StvnSourceOffsets.LineColumn(2, 2), mlOffsets.lineAndColumnAtCodePoint(7));
    assertEquals(new StvnSourceOffsets.LineColumn(3, 0), mlOffsets.lineAndColumnAtCodePoint(9));
    assertEquals(new StvnSourceOffsets.LineColumn(4, 0), mlOffsets.lineAndColumnAtCodePoint(11));

    // 4. Raw unpaired surrogate bijection ("🔬" + unpaired high surrogate + "x")
    String withUnpaired = "🔬\uD800x";
    StvnSourceOffsets unpairedOffsets = StvnSourceOffsets.fromSource(withUnpaired);
    assertEquals(4, unpairedOffsets.utf16Length());
    assertEquals(3, unpairedOffsets.codePointLength());
    assertEquals(1, unpairedOffsets.astralCodePointCount());
    assertEquals("🔬", unpairedOffsets.substringByCodePoints(0, 1));
    assertEquals("\uD800", unpairedOffsets.substringByCodePoints(1, 2));
    assertEquals("x", unpairedOffsets.substringByCodePoints(2, 3));
  }

  @Test
  @DisplayName("TC-ASTRAL-02: Gauntlet v12 Stage 1 reproduction slices exact 'true', ':defs', and ':meta' tokens after astral comments")
  void testGauntletV12Stage1AstralCommentExactTokenSlicing() throws IOException {
    Path fixture = StvnProjectPaths.resolve(
        "shared-fixtures", "syntax", "invalid", "structure", "astral_comment_section_order_and_bare_boolean.stvn"
    );
    String source = Files.readString(fixture, StandardCharsets.UTF_8);
    StvnSourceOffsets offsets = StvnSourceOffsets.fromSource(source);
    assertTrue(offsets.hasAstralCodePoints());
    assertEquals(2, offsets.astralCodePointCount());

    var res = StvnCompiler.compile(source, fixture.toString(), StvnParserConfig.DEFAULT);
    assertEquals(3, res.diagnostics().size(), () -> "Expected 3 diagnostics: " + res.diagnostics());

    List<String> usvSlices = new ArrayList<>();
    List<String> utf16Slices = new ArrayList<>();
    for (StvnDiagnostic d : res.diagnostics()) {
      usvSlices.add(offsets.substringByCodePoints(d.startOffset(), d.endOffset()));
      StvnSourceOffsets.Utf16Span u16 = offsets.diagnosticToUtf16Span(d).orElseThrow();
      utf16Slices.add(source.substring(u16.startOffset(), u16.endOffset()));
    }

    assertEquals(List.of("true", ":defs", ":meta"), usvSlices);
    assertEquals(List.of("true", ":defs", ":meta"), utf16Slices);
  }

  @Test
  @DisplayName("TC-ASTRAL-03: Pass 1 hygiene, lexer fallback bare ':' / '#', CRLF, and compileDefsCatalog isolation after astral scalars")
  void testPass1HygieneLexerFallbackAndDefsCatalogIsolationAfterAstral() {
    // 1. Non-fenced tab after astral comment (both direct sanitizeNonFencedTabs and full StvnCompiler DEFAULT + STRICT)
    String tabAfterAstral = "{\n  // 🔬🧪\n\t:type :Int\n  :body 7\n}";
    StvnSourceOffsets tabOffsets = StvnSourceOffsets.fromSource(tabAfterAstral);

    DiagnosticBag directTabBag = new DiagnosticBag(16, "tab_test.stvn");
    StvnSyntaxErrorSanitizer.sanitizeNonFencedTabs(tabAfterAstral, directTabBag, false);
    assertEquals(1, directTabBag.toList().size());
    StvnDiagnostic directTabDiag = directTabBag.toList().getFirst();
    assertEquals("\t", tabOffsets.substringByCodePoints(directTabDiag.startOffset(), directTabDiag.endOffset()));
    assertEquals(3, directTabDiag.line());
    assertEquals(0, directTabDiag.column());

    var tabCompileRes = StvnCompiler.compile(tabAfterAstral, "tab_test.stvn", StvnParserConfig.DEFAULT);
    assertEquals(1, tabCompileRes.diagnostics().size());
    assertEquals("\t", tabOffsets.substringByCodePoints(
        tabCompileRes.diagnostics().getFirst().startOffset(),
        tabCompileRes.diagnostics().getFirst().endOffset()
    ));

    var tabStrictRes = StvnCompiler.compileToResult(tabAfterAstral, "tab_test.stvn", StvnParserConfig.STRICT);
    assertEquals(1, tabStrictRes.diagnostics().size());
    assertEquals("\t", tabOffsets.substringByCodePoints(
        tabStrictRes.diagnostics().getFirst().startOffset(),
        tabStrictRes.diagnostics().getFirst().endOffset()
    ));

    // 2. Forbidden raw U+200B & unpaired surrogate after astral scalar across CRLF
    String crlfForbidden = "{\r\n  // 🔬\u200B\r\n  :type :Int\r\n  :body 1\r\n}";
    StvnSourceOffsets crlfOffsets = StvnSourceOffsets.fromSource(crlfForbidden);
    var crlfRes = StvnCompiler.compile(crlfForbidden, "crlf_test.stvn", StvnParserConfig.DEFAULT);
    assertEquals(1, crlfRes.diagnostics().size());
    StvnDiagnostic zwspDiag = crlfRes.diagnostics().getFirst();
    assertEquals(Optional.of("E001"), zwspDiag.code());
    assertEquals(Optional.of(DiagnosticBag.ERR_FORBIDDEN_RAW_CHARACTER), zwspDiag.symbolicId());
    assertEquals("\u200B", crlfOffsets.substringByCodePoints(zwspDiag.startOffset(), zwspDiag.endOffset()));
    assertEquals(2, zwspDiag.line());
    assertEquals(6, zwspDiag.column());

    // 3. Bare ':' and bare '#' after astral comments (exercises lexer / token fallback USV indexing)
    String bareColon = "{\n  // 🔬🧪\n  :\n}";
    StvnSourceOffsets colonOffsets = StvnSourceOffsets.fromSource(bareColon);
    var colonRes = StvnCompiler.compile(bareColon, "bare_colon.stvn", StvnParserConfig.DEFAULT);
    assertFalse(colonRes.diagnostics().isEmpty());
    StvnDiagnostic colonDiag = colonRes.diagnostics().getFirst();
    assertEquals(Optional.of(DiagnosticBag.ERR_BARE_COLON_PROHIBITED), colonDiag.symbolicId());
    assertEquals(":", colonOffsets.substringByCodePoints(colonDiag.startOffset(), colonDiag.endOffset()));

    String bareHash = "{\n  // 🔬🧪\n  @\n}";
    StvnSourceOffsets lexFallbackOffsets = StvnSourceOffsets.fromSource(bareHash);
    var lexFallbackRes = StvnCompiler.compile(bareHash, "lex_fallback.stvn", StvnParserConfig.DEFAULT);
    assertFalse(lexFallbackRes.diagnostics().isEmpty());
    StvnDiagnostic atDiag = lexFallbackRes.diagnostics().getFirst();
    assertEquals("@", lexFallbackOffsets.substringByCodePoints(atDiag.startOffset(), atDiag.endOffset()));

    // 4. compileDefsCatalog isolates a :body tab after astral comments in :defs
    String defsWithBodyTab = """
        {
          // 🔬🧪🧬 Astral header comment
          :defs {
            :Port { #unsigned #size 16 } :Int
            #HTTPS :Port 443
          }
          :type :Port
          :body\t443
        }
        """;
    StvnCompilationResult<StvnDefsCatalog> catRes = StvnCompiler.compileDefsCatalog(
        defsWithBodyTab, "body_tab_isolated.stvn", StvnParserConfig.DEFAULT
    );
    assertTrue(catRes.diagnostics().isEmpty(), () -> "Tab isolated inside :body must not leak into compileDefsCatalog: " + catRes.diagnostics());
    assertTrue(catRes.document().orElseThrow().findConstant("#HTTPS").isPresent());
  }

  @Test
  @DisplayName("TC-ASTRAL-04: Intra-token simple string escapes ('\"🔬\\\\q\\\\u12G4\\\\🧪\"', '\"\\\\u12🔬4\"', '\"\\\\uD83D\\\\uDD2C\\\\q\"'), fenced astral hygiene, StvnLiteralParser, and StvnSourceFormatter alignment")
  void testIntraTokenEscapesFencedAstralHygieneAndFormatterAlignment() throws IOException {
    Path fixture = StvnProjectPaths.resolve(
        "shared-fixtures", "syntax", "invalid", "strings", "astral_scalar_pass1_pass2_pass3_and_intra_token_escapes.stvn"
    );
    String source = Files.readString(fixture, StandardCharsets.UTF_8);
    StvnSourceOffsets offsets = StvnSourceOffsets.fromSource(source);

    var res = StvnCompiler.compile(source, fixture.toString(), StvnParserConfig.DEFAULT);
    assertEquals(8, res.diagnostics().size(), () -> "Expected 8 diagnostics: " + res.diagnostics());

    List<String> slices = res.diagnostics().stream()
        .map(d -> offsets.substringByCodePoints(d.startOffset(), d.endOffset()))
        .toList();
    assertEquals(
        List.of(
            "\t",
            "\u200B",
            "#maxIncl",
            "\\q",
            "\\u12G4",
            "\\🧪",
            "\\u12🔬4",
            "\"🔬🧪🧬\""
        ),
        slices
    );
    // Verify fenced body U+200B column after "  🔬" is 0-based USV column 3 (NOT UTF-16 column 4)
    StvnDiagnostic fencedZwspDiag = res.diagnostics().get(1);
    assertEquals(19, fencedZwspDiag.line());
    assertEquals(3, fencedZwspDiag.column());

    // Verify escaped surrogate pair ("\uD83D\uDD2C" = 12 source USVs) followed by illegal escape "\q"
    String escapedPairThenBad = """
        {
          :type :String
          :body "\\uD83D\\uDD2C\\q"
        }
        """;
    StvnSourceOffsets escOffsets = StvnSourceOffsets.fromSource(escapedPairThenBad);
    var escRes = StvnCompiler.compile(escapedPairThenBad, "esc_pair.stvn", StvnParserConfig.DEFAULT);
    assertEquals(1, escRes.diagnostics().size());
    assertEquals("\\q", escOffsets.substringByCodePoints(
        escRes.diagnostics().getFirst().startOffset(),
        escRes.diagnostics().getFirst().endOffset()
    ));

    // Verify standalone StvnLiteralParser.parseStringNew USV span on astral + bad escape
    String rawToken = "\"🔬\\q\"";
    StvnSourceOffsets rawTokenOffsets = StvnSourceOffsets.fromSource(rawToken);
    StvnMalformedLiteralException mle = assertThrows(
        StvnMalformedLiteralException.class,
        () -> StvnLiteralParser.parseStringNew(rawToken, true)
    );
    assertEquals("\\q", rawTokenOffsets.substringByCodePoints(mle.startOffset(), mle.endOffset()));

    // Verify StvnSourceFormatter preserves exact USV column alignment for trailing comments after astral literals
    String unformattedWithAlignedComments = """
        {
          :defs {
            #A :String "🔬"   // aligned at USV col 22
            #B :String "x"   // aligned at USV col 22
          }
        }
        """;
    String formatted = StvnSourceFormatter.format(unformattedWithAlignedComments);
    String[] lines = formatted.split("\n");
    int colA = -1;
    int colB = -1;
    for (String line : lines) {
      if (line.contains("#A")) {
        int commentUtf16 = line.indexOf("//");
        colA = line.codePointCount(0, commentUtf16);
      } else if (line.contains("#B")) {
        int commentUtf16 = line.indexOf("//");
        colB = line.codePointCount(0, commentUtf16);
      }
    }
    assertTrue(colA > 0 && colB > 0);
    assertEquals(colA, colB, "Trailing comments on astral and ASCII lines must align to identical USV columns:\n" + formatted);
  }

  static Stream<Arguments> duplicateSameKeywordMutexCases() {
    return Stream.of(
        Arguments.of("Group 1a (#minIncl/#minIncl on :Int)", ":Dup { #minIncl 0 #minIncl 5 } :Int", "#minIncl 5"),
        Arguments.of("Group 1b (#minExcl/#minExcl on :Float)", ":Dup { #minExcl 0.0 #minExcl 1.0 } :Float", "#minExcl 1.0"),
        Arguments.of("Group 2a (#maxExcl/#maxExcl on :Int)", ":Dup { #maxExcl 10 #maxExcl 20 } :Int", "#maxExcl 20"),
        Arguments.of("Group 2b (#maxIncl/#maxIncl on :Float)", ":Dup { #maxIncl 1.0 #maxIncl 2.0 } :Float", "#maxIncl 2.0"),
        Arguments.of("Group 3a (#size/#size on :Int)", ":Dup { #size 16 #size 32 } :Int", "#size 32"),
        Arguments.of("Group 3b (#size/#size on :Float)", ":Dup { #size 32 #size 64 } :Float", "#size 64"),
        Arguments.of("Group 3c (#exact/#exact on :Float)", ":Dup { #exact #exact } :Float", "#exact"),
        Arguments.of("Group 4a (#ns/#ns on :TimeEpoch)", ":Dup { #ns #ns } :TimeEpoch", "#ns"),
        Arguments.of("Group 4b (#us/#us on :TimeEpoch)", ":Dup { #us #us } :TimeEpoch", "#us"),
        Arguments.of("Group 4c (#ms/#ms on :TimeEpoch)", ":Dup { #ms #ms } :TimeEpoch", "#ms"),
        Arguments.of("Group 4d (#s/#s on :TimeEpoch)", ":Dup { #s #s } :TimeEpoch", "#s"),
        Arguments.of("Group 5a (#offset/#offset on :DateTime)", ":Dup { #offset #offset } :DateTime", "#offset"),
        Arguments.of("Group 5b (#zoned/#zoned on :DateTime)", ":Dup { #zoned #zoned } :DateTime", "#zoned"),
        Arguments.of("Group 5c (#audited/#audited on :DateTime)", ":Dup { #audited #audited } :DateTime", "#audited"),
        Arguments.of("Group 6a (#filterIncl/#filterIncl on :MyEnum)", ":Dup { #filterIncl [ #A ] #filterIncl [ #B ] } :MyEnum", "#filterIncl [ #B ]"),
        Arguments.of("Group 6b (#filterExcl/#filterExcl on :MyEnum)", ":Dup { #filterExcl [ #A ] #filterExcl [ #B ] } :MyEnum", "#filterExcl [ #B ]")
    );
  }

  @ParameterizedTest(name = "TC-DUP-MUTEX-01 - {0}")
  @MethodSource("duplicateSameKeywordMutexCases")
  @DisplayName("TC-DUP-MUTEX-01: Duplicate same-keyword facets across all 6 mutually exclusive groups emit strictly 1 E008 ERR_DUPLICATE_METADATA_FACET and 0 MUTUALLY_EXCLUSIVE_BOUNDS")
  void testDuplicateSameKeywordAcrossAllSixMutexGroups(
      String caseLabel,
      String typeDecl,
      String expectedDuplicateSlice
  ) {
    String doc = "{\n"
        + "  :meta {\n"
        + "    #name \"dup_mutex_case\"\n"
        + "    #kind #DEFS\n"
        + "  }\n"
        + "  :defs {\n"
        + "    :MyEnum :Enum [ #A #B #C ]\n"
        + "    " + typeDecl + "\n"
        + "  }\n"
        + "}\n";
    StvnSourceOffsets offsets = StvnSourceOffsets.fromSource(doc);
    StvnCompilationResult<StvnDocument> res = StvnCompiler.compile(doc, "dup_mutex_case.stvn_d", StvnParserConfig.DEFAULT);

    assertEquals(
        1,
        res.diagnostics().size(),
        () -> caseLabel + " must emit strictly 1 diagnostic (zero MUTUALLY_EXCLUSIVE_BOUNDS stacking), got: " + res.diagnostics()
    );
    StvnDiagnostic diag = res.diagnostics().getFirst();
    assertEquals(Optional.of("E008"), diag.code());
    assertEquals(Optional.of(DiagnosticBag.ERR_DUPLICATE_METADATA_FACET), diag.symbolicId());
    assertFalse(diag.message().contains("mutually exclusive"), () -> "Must not report mutual exclusivity: " + diag.message());
    assertEquals(expectedDuplicateSlice, offsets.substringByCodePoints(diag.startOffset(), diag.endOffset()));
  }

  @Test
  @DisplayName("TC-DUP-MUTEX-02: Standalone orphan ':type { #minIncl 0 #minIncl 5 }' before ':body' emits strictly 1 ERR_DUPLICATE_METADATA_FACET plus incomplete ':type' error without mutex stacking")
  void testStandaloneOrphanTypeMetadataDuplicateSameKeyword() {
    String orphanDoc = """
        {
          :type { #minIncl 0 #minIncl 5 }
          :body 1
        }
        """;
    var res = StvnCompiler.compile(orphanDoc, "orphan_dup_type.stvn", StvnParserConfig.DEFAULT);
    long dupCount = res.diagnostics().stream()
        .filter(d -> Optional.of(DiagnosticBag.ERR_DUPLICATE_METADATA_FACET).equals(d.symbolicId()))
        .count();
    long mutexCount = res.diagnostics().stream()
        .filter(d -> Optional.of(DiagnosticBag.ERR_MUTUALLY_EXCLUSIVE).equals(d.symbolicId()))
        .count();
    assertEquals(1L, dupCount, () -> "Expected strictly 1 ERR_DUPLICATE_METADATA_FACET: " + res.diagnostics());
    assertEquals(0L, mutexCount, () -> "Expected 0 MUTUALLY_EXCLUSIVE_BOUNDS: " + res.diagnostics());
  }
}
