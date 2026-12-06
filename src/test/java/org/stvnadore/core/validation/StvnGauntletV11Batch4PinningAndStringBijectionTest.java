package org.stvnadore.core.validation;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.stvnadore.core.StvnCompiler;
import org.stvnadore.core.StvnDiagnostic;
import org.stvnadore.core.StvnParserConfig;
import org.stvnadore.core.StvnSchemaFlattener;
import org.stvnadore.core.StvnStringCharacterPolicy;
import org.stvnadore.core.binary.SchemaIdentityStrategy;
import org.stvnadore.core.binary.StvnBinaryDecoder;
import org.stvnadore.core.binary.StvnBinaryEncoder;
import org.stvnadore.core.binary.StvnSchemaHasher;
import org.stvnadore.core.io.CanonicalStvnWriter;
import org.stvnadore.core.ir.StvnDocument;
import org.stvnadore.core.ir.StvnValue;
import org.stvnadore.core.lowering.StvnDefsLowerer;
import org.stvnadore.core.lowering.StvnLiteralParser;
import org.stvnadore.core.printer.AstCompactPrinter;
import org.stvnadore.core.printer.AstPrettyPrinter;
import org.stvnadore.core.printer.StvnSourceFormatter;
import org.stvnadore.core.utils.StvnProjectPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Gauntlet V11 Batch 4 regression suite verifying:
 * <ol>
 *   <li><b>TC-B4-01 (Stage 10B):</b> {@code E004} ({@code ERR_EMPTY_DIRECTIVE_BLOCK}) pinned strictly to
 *       {@code [lbrack.startOffset, rbrack.endOffset)} on {@code :use []} and {@code :include []} with
 *       sibling {@code :use}, {@code :defs}, and {@code :body} fault isolation plus {@link StvnSourceFormatter}
 *       empty-bracket safety.</li>
 *   <li><b>TC-B4-02 (Stage 10C):</b> Per-element {@code :include} diagnostics ({@code E005}, {@code E006},
 *       {@code E007}, {@code E034}) pinned strictly to the offending {@code includeElement} path string literal,
 *       leaving {@code :include}, {@code [}, {@code ]}, and valid sibling module paths clean.</li>
 *   <li><b>TC-B4-03:</b> Golden Conformance Quartet #25 byte-for-byte parity, LF-only hygiene, and fixed-point convergence.</li>
 *   <li><b>TC-B4-04:</b> {@code .stvn_b} binary &harr; Pure-IR &harr; Pretty / Compact / CAS SHA-256 round-trip isomorphism
 *       across the 4-Rule Canonical Simple-String Escape Bijection and universal {@code [RAW]} ({@code RAW_1}, {@code RAW_2}) fencing.</li>
 * </ol>
 */
@NullMarked
class StvnGauntletV11Batch4PinningAndStringBijectionTest {

  @Test
  @DisplayName("TC-B4-01: Empty :use [] and :include [] pin E004 strictly to [] while preserving sibling :use, :defs, :body, and formatter safety")
  void testEmptyUseAndIncludeBracketPairPinningAndIsolation(@TempDir Path tempDir) throws IOException {
    // 1. Stage 10B topology: :use [] (inline, padded, multi-line, commented) inside :defs and :package
    var stage10bSrc = """
        {
          :meta {
            #name "stage10b_empty_use"
            #domain "core_test"
            #kind #BODY
          }
          :defs {
            :package :subsea/optics/dom {
              :use []
              :LaserDriveMa { #unsigned #size 16 #minIncl 100 #maxExcl 500 } :Int
              #DEFAULT_DRIVE :LaserDriveMa 250
            }
            :use [   ]
            :use [
              // interior note inside empty use
            ]
            :use [ :subsea/optics/dom { #strip } ]
            :LinkEnvelope :Tuple(:LaserDriveMa :LaserDriveMa)
          }
          :type :LinkEnvelope
          :body (#DEFAULT_DRIVE 999)
        }
        """;

    var res10b = StvnCompiler.compileToResult(stage10bSrc, "stage10b_empty_use.core_test.stvn", StvnParserConfig.DEFAULT);
    var diags10b = res10b.diagnostics();
    assertEquals(4, diags10b.size(), () -> "Expected 3 empty-use E004 + 1 Pass-3 :body E012 violation: " + diags10b);

    int pkgBracketStart = stage10bSrc.indexOf("[]");
    assertBracketPinnedE004(diags10b.get(0), pkgBracketStart, pkgBracketStart + 2, ":use []");

    int paddedBracketStart = stage10bSrc.indexOf("[   ]");
    assertBracketPinnedE004(diags10b.get(1), paddedBracketStart, paddedBracketStart + 5, ":use []");

    int multiUseStart = stage10bSrc.indexOf("[\n      // interior note inside empty use\n    ]");
    int multiUseEnd = multiUseStart + "[\n      // interior note inside empty use\n    ]".length();
    assertBracketPinnedE004(diags10b.get(2), multiUseStart, multiUseEnd, ":use []");

    // Sibling :use [ :subsea/optics/dom { #strip } ], #DEFAULT_DRIVE, and Pass 3 :body slot 1 (999 >= 500) must all work!
    var bodyDiag = diags10b.get(3);
    assertEquals(Optional.of("E012"), bodyDiag.canonicalCode());
    int nineNineNineStart = stage10bSrc.indexOf("999");
    assertEquals(nineNineNineStart, bodyDiag.startOffset());
    assertEquals(nineNineNineStart + 3, bodyDiag.endOffset());

    // 2. Empty :include [] (inline, padded, multi-line) alongside valid sibling :include
    Path validChild = tempDir.resolve("valid_optics.core_test.stvn_di");
    Files.writeString(validChild, """
        {
          :meta {
            #name "valid_optics"
            #domain "core_test"
            #kind #DEFS_INCLUDE
          }
          :defs {
            :package :subsea/optics/nav {
              :BearingDeg { #unsigned #size 16 #maxExcl 360 } :Int
            }
          }
        }
        """, StandardCharsets.UTF_8);

    Path modParent = tempDir.resolve("stage10b_empty_inc.core_test.stvn_i");
    var modParentSrc = """
        {
          :meta {
            #name "stage10b_empty_inc"
            #domain "core_test"
            #kind #BODY_INCLUDE
          }
          :defs {
            :include []
            :include [   ]
            :include [
            ]
            :include [ "valid_optics.core_test.stvn_di" ]
            :use [ :subsea/optics/nav { #strip } ]
          }
          :type :BearingDeg
          :body 180
        }
        """;
    Files.writeString(modParent, modParentSrc, StandardCharsets.UTF_8);

    var incRes = StvnCompiler.compileToResult(modParentSrc, modParent.toString(), StvnParserConfig.DEFAULT);
    assertEquals(3, incRes.diagnostics().size(), () -> "Expected strictly 3 E004 diagnostics on empty :include []: " + incRes.diagnostics());

    int inc1 = modParentSrc.indexOf("[]");
    assertBracketPinnedE004(incRes.diagnostics().get(0), inc1, inc1 + 2, ":include []");
    int inc2 = modParentSrc.indexOf("[   ]");
    assertBracketPinnedE004(incRes.diagnostics().get(1), inc2, inc2 + 5, ":include []");
    int inc3 = modParentSrc.indexOf("[\n    ]");
    assertBracketPinnedE004(incRes.diagnostics().get(2), inc3, inc3 + "[\n    ]".length(), ":include []");

    // 3. Anti-stacking guards: ':include [ {} ]' and unclosed ':use [' must emit E002 only (0 E004)
    var braceInInc = StvnCompiler.compileToResult("""
        {
          :meta { #name "inc_brace" #kind #BODY_INCLUDE }
          :defs { :include [ {} ] }
          :type :Int
          :body 1
        }
        """, "inc_brace.stvn_i", StvnParserConfig.DEFAULT);
    assertEquals(1, braceInInc.diagnostics().size(), () -> "Must not stack E004 on ':include [ {} ]': " + braceInInc.diagnostics());
    assertEquals(Optional.of("E002"), braceInInc.diagnostics().getFirst().canonicalCode());

    var unclosedUse = StvnCompiler.compileToResult("""
        {
          :defs {
            :use [
          }
          :type :Int
          :body 1
        }
        """);
    assertTrue(unclosedUse.diagnostics().stream().noneMatch(
        d -> Optional.of(DiagnosticBag.ERR_EMPTY_DIRECTIVE_BLOCK).equals(d.symbolicId())),
        () -> "Unclosed ':use [' must not emit E004: " + unclosedUse.diagnostics());

    // 4. StvnSourceFormatter empty [] safety (single-line, multi-line, and interior-commented)
    var fmtDraft = """
        {
          :defs {
            :include [   ]
            :include [
            ]
            :include [
              // pending module path
            ]
            :use [   ]
            :use [
            ]
            :use [
              // pending package target
            ]
            :Ok :Int
          }
          :type :Ok
          :body 7
        }""";
    var formattedDraft = StvnSourceFormatter.format(fmtDraft);
    var expectedDraft = """
        {
          :defs {
            :include []
            :include []
            :include [
              // pending module path
            ]
            :use []
            :use []
            :use [
              // pending package target
            ]
            :Ok :Int
          }
          :type :Ok
          :body 7
        }""";
    assertEquals(expectedDraft, formattedDraft);
    assertEquals(expectedDraft, StvnSourceFormatter.format(formattedDraft));
  }

  @Test
  @DisplayName("TC-B4-02: Stage 10C multi-element :include pins E005/E006/E007/E034 strictly to the failing includeElement path literal")
  void testMultiElementIncludePerLiteralCoordinatePinningAndChildCascadeIsolation(@TempDir Path tempDir) throws IOException {
    Path valid10a = tempDir.resolve("valid_10a.stvn_d");
    Files.writeString(valid10a, """
        {
          :meta { #name "valid_10a" #kind #DEFS }
          :defs {
            :package :stage10/alpha {
              :AlphaId { #unsigned #size 16 } :Int
            }
            :SharedCollision :Int
          }
        }
        """, StandardCharsets.UTF_8);

    Path bodyKind10b = tempDir.resolve("body_kind_10b.stvn_di");
    Files.writeString(bodyKind10b, """
        {
          :meta { #name "body_kind_10b" #kind #BODY_INCLUDE }
          :type :Int
          :body 42
        }
        """, StandardCharsets.UTF_8);

    Path colliding10c = tempDir.resolve("colliding_10c.stvn_di");
    Files.writeString(colliding10c, """
        {
          :meta { #name "colliding_10c" #kind #DEFS_INCLUDE }
          :defs {
            :SharedCollision :String
          }
        }
        """, StandardCharsets.UTF_8);

    Path cycleSelf = tempDir.resolve("cycle_parent.stvn_di");
    var cycleSrc = """
        {
          :meta { #name "cycle_parent" #kind #DEFS_INCLUDE }
          :defs {
            :include [ "valid_10a.stvn_d" "missing_10b.stvn_di" "valid_10a.stvn_d" "body_kind_10b.stvn_di" "colliding_10c.stvn_di" "cycle_parent.stvn_di" "legacy_10d.stvn_inclf" ]
            :use [ :stage10/alpha { #strip } ]
            :VerifiedAlpha :AlphaId
          }
        }
        """;
    Files.writeString(cycleSelf, cycleSrc, StandardCharsets.UTF_8);

    var res = StvnCompiler.compileToResult(cycleSrc, cycleSelf.toString(), StvnParserConfig.DEFAULT);
    var parentPathNorm = StvnSchemaFlattener.normalizePath(cycleSelf.toString());
    var parentErrors = res.diagnostics().stream()
        .filter(d -> d.severity() == StvnDiagnostic.DiagnosticSeverity.ERROR)
        .filter(d -> Optional.of(parentPathNorm).equals(d.sourcePath()))
        .toList();

    assertEquals(6, parentErrors.size(), () -> "Expected 6 strictly literal-pinned parent errors: " + res.diagnostics());

    int firstValidStart = cycleSrc.indexOf("\"valid_10a.stvn_d\"");
    int secondValidStart = cycleSrc.indexOf("\"valid_10a.stvn_d\"", firstValidStart + 1);
    assertSpanAndId(cycleSrc, parentErrors, "\"missing_10b.stvn_di\"", firstValidStart, "E005", DiagnosticBag.ERR_MODULE_IMPORT);
    assertSpanAndId(cycleSrc, parentErrors, "\"valid_10a.stvn_d\"", secondValidStart - 1, "E005", DiagnosticBag.ERR_DUPLICATE_MODULE_IMPORT);
    assertSpanAndId(cycleSrc, parentErrors, "\"body_kind_10b.stvn_di\"", firstValidStart, "E005", DiagnosticBag.ERR_MODULE_IMPORT);
    assertSpanAndId(cycleSrc, parentErrors, "\"colliding_10c.stvn_di\"", firstValidStart, "E006", DiagnosticBag.ERR_NAMESPACE_COLLISION);
    assertSpanAndId(cycleSrc, parentErrors, "\"cycle_parent.stvn_di\"", firstValidStart, "E007", "CYCLIC_MODULE_INCLUDE");
    assertSpanAndId(cycleSrc, parentErrors, "\"legacy_10d.stvn_inclf\"", firstValidStart, "E034", DiagnosticBag.ERR_LEGACY_FILE_EXTENSION_PURGED);

    // Verify ':include', '[', ']', and the first '"valid_10a.stvn_d"' literal have ZERO overlapping diagnostics
    int includeKwStart = cycleSrc.indexOf(":include");
    int firstValidEnd = firstValidStart + "\"valid_10a.stvn_d\"".length();
    for (var d : parentErrors) {
      assertTrue(d.startOffset() >= firstValidEnd,
          () -> "Diagnostic leaked onto ':include', '[', or valid sibling '\"valid_10a.stvn_d\"': " + d);
      assertTrue(d.startOffset() > includeKwStart);
    }

    // Verify Virtual Workspace parity + Child Compilation Error Provenance & Cascade Guard
    Map<String, String> virtualWs = new LinkedHashMap<>();
    virtualWs.put("ws/valid_10a.stvn_d", Files.readString(valid10a, StandardCharsets.UTF_8));
    virtualWs.put("ws/broken_10b.stvn_di", """
        {
          :meta { #name "broken_10b" #kind #DEFS_INCLUDE }
          :defs {
            :HealthyExport :Int
            :BrokenFacet { #exact } :Int
          }
        }
        """);
    var parentVirtualSrc = """
        {
          :meta { #name "mission_10c" #kind #DEFS_INCLUDE }
          :defs {
            :include [ "valid_10a.stvn_d" "broken_10b.stvn_di" "missing_virtual.stvn_di" ]
            :use [ :stage10/alpha { #strip } ]
            :use [ :stage10/unloaded_from_broken { #strip } ]
            :MissionAlpha :AlphaId
          }
        }
        """;
    virtualWs.put("ws/mission_10c.stvn_di", parentVirtualSrc);

    var vBag = new DiagnosticBag(32, "ws/mission_10c.stvn_di");
    var vDocCtx = StvnDefsLowerer.parseDocument(parentVirtualSrc, StvnParserConfig.DEFAULT);
    StvnDefsLowerer.lowerForFlattener(vDocCtx, "ws/mission_10c.stvn_di", virtualWs, vBag);

    var vDiags = vBag.toList();
    assertEquals(2, vDiags.size(), () -> "Expected 1 child E008 in broken_10b + 1 literal-pinned E005 on missing_virtual (0 E030 cascade): " + vDiags);
    assertEquals(Optional.of("ws/broken_10b.stvn_di"), vDiags.get(0).sourcePath());
    assertEquals(Optional.of("ws/mission_10c.stvn_di"), vDiags.get(1).sourcePath());
    int vMissingStart = parentVirtualSrc.indexOf("\"missing_virtual.stvn_di\"");
    assertEquals(vMissingStart, vDiags.get(1).startOffset());
    assertEquals(vMissingStart + "\"missing_virtual.stvn_di\"".length(), vDiags.get(1).endOffset());
  }

  @Test
  @DisplayName("TC-B4-03: Golden Quartet #25 enforces LF hygiene, Operation 1 preservation, and Operation 2 [RAW] + 4-Rule Bijection")
  void testGoldenQuartet25DirectInvariants() throws IOException {
    var qName = "25_canonical_string_escape_bijection_and_raw_fence_tags.core_fmt.stvn";
    var root = StvnProjectPaths.resolve("shared-fixtures", "formatting");
    var input = Files.readString(root.resolve("input").resolve(qName), StandardCharsets.UTF_8);
    var sourcePretty = Files.readString(root.resolve("source_pretty").resolve(qName), StandardCharsets.UTF_8);
    var pretty = Files.readString(root.resolve("pretty").resolve(qName), StandardCharsets.UTF_8);
    var compact = Files.readString(root.resolve("compact").resolve(qName), StandardCharsets.UTF_8);

    assertFalse(input.contains("\r") || sourcePretty.contains("\r") || pretty.contains("\r") || compact.contains("\r"));
    assertEquals(sourcePretty, StvnSourceFormatter.format(input) + "\n");
    assertTrue(sourcePretty.contains("\"\"\"[REGEX]") && sourcePretty.contains("\"\"\"[BRIEF]") && sourcePretty.contains("\"\"\"[SQL]"));
    assertFalse(pretty.contains("[REGEX") || pretty.contains("[BRIEF") || pretty.contains("[SQL"));
    assertFalse(compact.contains("[REGEX") || compact.contains("[BRIEF") || compact.contains("[SQL"));

    var doc = StvnCompiler.compileToResult(sourcePretty, qName, StvnParserConfig.STRICT).orElseThrow();
    assertEquals(pretty, AstPrettyPrinter.print(doc) + "\n");
    assertEquals(compact, AstCompactPrinter.print(doc) + "\n");
    assertEquals(pretty, StvnSourceFormatter.format(pretty) + "\n");
  }

  @Test
  @DisplayName("TC-B4-04: .stvn_b binary <-> Pure-IR <-> Pretty / Compact / CAS SHA-256 isomorphism across 4-Rule Bijection and [RAW_k] fencing")
  void testCasPreimageLocksAndBinaryIsomorphism() {
    // 1. Printable USV escapes vs. raw UTF-8 produce identical CAS digests and raw UTF-8 preimages
    var docEscapedUsv = compileSchemaDoc(":UsvPat { #regex \"\\u2713 \\uD83D\\uDEF0\\uFE0F\" } :String");
    var docRawUsv = compileSchemaDoc(":UsvPat { #regex \"✓ 🛰️\" } :String");
    assertCasAndSchemaHashParity(docEscapedUsv, docRawUsv);
    assertTrue(StvnCompiler.toCanonicalString(docEscapedUsv).contains("#regex \"✓ 🛰️\""));

    // 2. Authored fence tags ([BRIEF], [REGEX], [RAW]) vs. escaped simple string produce identical CAS digests
    var docBrief = compileSchemaDoc(":MultiPat { #regex \"\"\"[BRIEF]\n  ^a\n  b$[BRIEF]\"\"\" } :String");
    var docRegex = compileSchemaDoc(":MultiPat { #regex \"\"\"[REGEX]\n  ^a\n  b$[REGEX]\"\"\" } :String");
    var docRaw = compileSchemaDoc(":MultiPat { #regex \"\"\"[RAW]\n  ^a\n  b$[RAW]\"\"\" } :String");
    var docSimple = compileSchemaDoc(":MultiPat { #regex \"^a\\nb$\" } :String");
    assertCasAndSchemaHashParity(docBrief, docRegex);
    assertCasAndSchemaHashParity(docRegex, docRaw);
    assertCasAndSchemaHashParity(docRaw, docSimple);
    assertTrue(StvnCompiler.toCanonicalString(docBrief).contains("#regex \"^a\\nb$\""));

    // 3. CR shorthand, lowercase U+000D escape, and uppercase U+000D escape produce identical CAS digests
    var docCrShort = compileSchemaDoc(":CrBound { #minIncl \"a\\rb\" } :String");
    var docCrLower = compileSchemaDoc(":CrBound { #minIncl \"a\\u000db\" } :String");
    var docCrUpper = compileSchemaDoc(":CrBound { #minIncl \"a\\u000Db\" } :String");
    assertCasAndSchemaHashParity(docCrShort, docCrLower);
    assertCasAndSchemaHashParity(docCrLower, docCrUpper);
    assertTrue(StvnCompiler.toCanonicalString(docCrShort).contains("#minIncl \"a\\u000Db\""));

    // 4. Bidirectional chooseSafeFenceTag guard on opening """[RAW] and closing [RAW]"""
    assertEquals("RAW_1", StvnLiteralParser.chooseSafeFenceTag("prefix\n\"\"\"[RAW]\nsuffix"));
    assertEquals("RAW_2", StvnLiteralParser.chooseSafeFenceTag("\"\"\"[RAW] and [RAW_1]\"\"\""));
    assertEquals("a/b\\u0008c\\u000Cd\\u000De", StvnStringCharacterPolicy.escapeSimpleStringBody("a/b\bc\fd\re"));

    // 5. Full .stvn_b binary encode -> decode -> Pretty / Compact / Canonical / CAS round-trip across all 4 rules
    var fullPayloadSrc = """
        {
          :meta { #name "bijection_rt" #domain "core_test" #kind #BODY }
          :defs {
            :PreservedCode { #preserveIndent #TRUE } :String
            :Envelope :Tuple(:PreservedCode :String :String :String)
          }
          :type :Envelope
          :body (
            \"\"\"[BRIEF]
          keep_indent
        \twith_tab
        \"\"\"[RAW]
        [BRIEF]\"\"\"
            "slash\\/check\\u2713sat\\uD83D\\uDEF0\\uFE0Fzwj👨‍💻"
            "q\\"bs\\\\lf\\ntab\\tcr\\rbs\\bff\\fdel\\u007fbidi\\u202ebom\\ufeff"
            "open \\\"\\\"\\\"[RAW] and close [RAW_1]\\\"\\\"\\\"\\ndone"
          )
        }
        """;
    var origDoc = StvnCompiler.compileToResult(fullPayloadSrc, "bijection_rt.core_test.stvn", StvnParserConfig.STRICT).orElseThrow();
    var origCas = StvnCompiler.computeCasFingerprint(origDoc);
    var origCanonical = new CanonicalStvnWriter().printToString(origDoc);

    // CanonicalStvnWriter emits """[RAW_1] on #preserveIndent StvnString with \n/\t and """[RAW] collision
    assertTrue(origCanonical.contains("\"\"\"[RAW_1]\n  keep_indent\n\twith_tab\n\"\"\"[RAW]\n[RAW_1]\"\"\""), origCanonical);
    assertTrue(origCanonical.contains("\"slash/check✓sat🛰️zwj👨‍💻\""), origCanonical);
    assertTrue(origCanonical.contains("\"q\\\"bs\\\\lf\\ntab\\tcr\\u000Dbs\\u0008ff\\u000Cdel\\u007Fbidi\\u202Ebom\\uFEFF\""), origCanonical);

    // Binary .stvn_b round-trip (SelfDescribingSchema strategy + ExplicitSha256 strategy)
    var rootSchema = origDoc.requireRootType();
    var selfDescStrategy = new SchemaIdentityStrategy.SelfDescribingSchema(
        "{ :defs { :PreservedCode { #preserveIndent #TRUE } :String :Envelope :Tuple(:PreservedCode :String :String :String) } :type :Envelope }"
    );
    var embeddedBuf = new StvnBinaryEncoder(true, selfDescStrategy, true).encode(origDoc);
    var decodedEmbedded = StvnBinaryDecoder.decodeDocument(embeddedBuf.duplicate());
    assertEquals(origCanonical, new CanonicalStvnWriter().printToString(decodedEmbedded));
    assertArrayEquals(origCas, StvnCompiler.computeCasFingerprint(decodedEmbedded));
    assertEquals(AstPrettyPrinter.print(origDoc), AstPrettyPrinter.print(decodedEmbedded));
    assertEquals(AstCompactPrinter.print(origDoc), AstCompactPrinter.print(decodedEmbedded));

    var shaStrategy = new SchemaIdentityStrategy.ExplicitSha256(StvnSchemaHasher.computeSha256(rootSchema));
    var shaBuf = new StvnBinaryEncoder(true, shaStrategy, false).encode(origDoc);
    var decodedSha = StvnBinaryDecoder.decodeDocument(shaBuf.duplicate(), rootSchema);
    assertEquals(
        ((StvnValue.StvnTuple) origDoc.requirePayload()).elements().stream()
            .map(v -> ((StvnValue.StvnString) v).value())
            .toList(),
        ((StvnValue.StvnTuple) decodedSha.requirePayload()).elements().stream()
            .map(v -> ((StvnValue.StvnString) v).value())
            .toList()
    );
  }

  private static StvnDocument compileSchemaDoc(String typeDefLine) {
    var src = "{\n  :meta { #name \"cas_lock\" #domain \"core_test\" #kind #DEFS }\n  :defs {\n    " + typeDefLine + "\n  }\n}\n";
    return StvnCompiler.compileToResult(src, "cas_lock.core_test.stvn_d", StvnParserConfig.STRICT).orElseThrow();
  }

  private static void assertCasAndSchemaHashParity(StvnDocument a, StvnDocument b) {
    assertEquals(StvnCompiler.toCanonicalString(a), StvnCompiler.toCanonicalString(b));
    assertArrayEquals(StvnCompiler.computeCasFingerprint(a), StvnCompiler.computeCasFingerprint(b));
    assertEquals(a.defs().nominalTypes().keySet(), b.defs().nominalTypes().keySet());
    for (var fqni : a.defs().nominalTypes().keySet()) {
      assertArrayEquals(
          StvnSchemaHasher.computeSha256(a.defs().nominalTypes().get(fqni)),
          StvnSchemaHasher.computeSha256(b.defs().nominalTypes().get(fqni))
      );
    }
  }

  private static void assertBracketPinnedE004(StvnDiagnostic diag, int expectedStart, int expectedEnd, String expectedDirectiveToken) {
    assertEquals(Optional.of("E004"), diag.canonicalCode());
    assertEquals(Optional.of(DiagnosticBag.ERR_EMPTY_DIRECTIVE_BLOCK), diag.symbolicId());
    assertEquals(expectedStart, diag.startOffset());
    assertEquals(expectedEnd, diag.endOffset());
    assertTrue(diag.message().contains(expectedDirectiveToken), () -> "Unexpected E004 message: " + diag.message());
  }

  private static void assertSpanAndId(
      String src,
      List<StvnDiagnostic> diags,
      String literalToken,
      int searchFromIndex,
      String expectedCanonical,
      String expectedSymbolic
  ) {
    int expectedStart = src.indexOf(literalToken, searchFromIndex);
    int expectedEnd = expectedStart + literalToken.length();
    var matched = diags.stream()
        .filter(d -> d.startOffset() == expectedStart && d.endOffset() == expectedEnd)
        .findFirst()
        .orElseThrow(() -> new AssertionError(
            "No diagnostic pinned strictly to " + literalToken + " [" + expectedStart + ", " + expectedEnd + ") in: " + diags));
    assertEquals(Optional.of(expectedCanonical), matched.canonicalCode());
    assertTrue(
        Optional.of(expectedSymbolic).equals(matched.symbolicId()) || Optional.of(expectedSymbolic).equals(matched.errorCode()),
        () -> "Expected symbolic ID " + expectedSymbolic + ", got: " + matched
    );
  }
}
