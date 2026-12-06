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
import org.stvnadore.core.binary.StvnBinaryEncoder;
import org.stvnadore.core.ir.StvnDefsCatalog;
import org.stvnadore.core.ir.StvnDocument;
import org.stvnadore.core.ir.StvnDocumentKind;
import org.stvnadore.core.ir.StvnDocumentMeta;
import org.stvnadore.core.lowering.StvnDefsLowerer;
import org.stvnadore.core.parser.StvnParser;
import org.stvnadore.core.printer.StvnSourceFormatter;

import java.nio.ByteBuffer;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * End-to-end JUnit 5 verification suite for Gauntlet v14 Target {@code v14-C1}
 * (Empty and Declaration-Free {@code :package} Enclosure Prohibition, SPEC § 3.9 Invariant 11).
 * <p>
 * Exercises {@code TC-V14-C1-01} through {@code TC-V14-C1-08}:
 * <ul>
 *   <li><b>TC-V14-C1-01:</b> {@link StvnVocabulary#ERR_EMPTY_PACKAGE_BLOCK} and
 *       {@link DiagnosticBag#ERR_EMPTY_PACKAGE_BLOCK} dual-code totality ({@code "E002"}).</li>
 *   <li><b>TC-V14-C1-02:</b> Case A physically empty and comment-only {@code :package} exact
 *       {@code [LBRACE.startOffset, RBRACE.endOffset)} USV pinning across {@code .stvn},
 *       {@code .stvn_i}, {@code .stvn_d}, and {@code .stvn_di}.</li>
 *   <li><b>TC-V14-C1-03:</b> Whitebox synthetic {@code <missing '}'>} fallback safety, Pass 1
 *       in-flight syntax anti-cascade suppression, and raw tab {@code E001} + {@code E002} co-existence.</li>
 *   <li><b>TC-V14-C1-04:</b> Case B {@code :use}-only {@code :package} exact
 *       {@code [KW_PACKAGE.startOffset, packagePath.endOffset)} USV pinning, single-colon STE prose,
 *       and inner {@code :use} validation ({@code E002}, {@code E004}, {@code E005}, {@code E006},
 *       {@code E008}, {@code E030}, {@code E035}).</li>
 *   <li><b>TC-V14-C1-05:</b> Co-occurrence deconfliction matrix across trailing-slash ({@code E002}),
 *       reserved runtime namespace ({@code E037}), and illegal nested {@code :package} ({@code E002}).</li>
 *   <li><b>TC-V14-C1-06:</b> Downstream {@code :use [ :empty ]} {@code E035} (hermetic) and
 *       {@code E030} (modular) resolution alongside co-named non-empty sibling package isolation.</li>
 *   <li><b>TC-V14-C1-07:</b> Sibling {@code :defs} preservation, Pass 3 {@code :body} continuation,
 *       {@link StvnCompiler#compileDefsCatalog} recovery, {@link StvnSchemaFlattener#flatten} fail-closed
 *       rejection, and {@code .stvn_bd} embedded {@code :defs} binary validation.</li>
 *   <li><b>TC-V14-C1-08:</b> {@link StvnSourceFormatter#format} deterministic idempotency across
 *       comment-free and interior-commented empty {@code :package} blocks.</li>
 * </ul>
 */
@NullMarked
class StvnGauntletV14EmptyPackageProhibitionTest {

  private static final String EXPECTED_CASE_A_MESSAGE =
      "Empty ':package' block '{}' is prohibited; declare at least one ':Type' or '#CONST' definition or remove the ':package' enclosure";

  private static int usvOffset(String source, int utf16Offset) {
    return StvnSourceOffsets.fromSource(source).utf16ToCodePointOffset(utf16Offset);
  }

  // ===========================================================================
  // TC-V14-C1-01 — Vocabulary & DiagnosticBag Dual-Code Totality
  // ===========================================================================

  @Test
  @DisplayName("TC-V14-C1-01: Assert ERR_EMPTY_PACKAGE_BLOCK constant parity and E002 dual-code totality")
  void testVocabularyAndDiagnosticBagDualCodeTotality() {
    Assertions.assertEquals("ERR_EMPTY_PACKAGE_BLOCK", StvnVocabulary.ERR_EMPTY_PACKAGE_BLOCK);
    Assertions.assertEquals(StvnVocabulary.ERR_EMPTY_PACKAGE_BLOCK, DiagnosticBag.ERR_EMPTY_PACKAGE_BLOCK);
    Assertions.assertEquals(
        Optional.of("E002"),
        DiagnosticBag.resolveCanonicalCode(DiagnosticBag.ERR_EMPTY_PACKAGE_BLOCK)
    );

    DiagnosticBag bag = new DiagnosticBag(16, "totality_probe.stvn_d");
    bag.addError(EXPECTED_CASE_A_MESSAGE, 10, 12, 2, 18, null, DiagnosticBag.ERR_EMPTY_PACKAGE_BLOCK);

    List<StvnDiagnostic> diags = bag.toList();
    Assertions.assertEquals(1, diags.size());
    StvnDiagnostic diag = diags.getFirst();
    Assertions.assertEquals(DiagnosticSeverity.ERROR, diag.severity());
    Assertions.assertEquals(Optional.of("E002"), diag.canonicalCode());
    Assertions.assertEquals(Optional.of("ERR_EMPTY_PACKAGE_BLOCK"), diag.symbolicId());
    Assertions.assertEquals(10, diag.startOffset());
    Assertions.assertEquals(12, diag.endOffset());
    Assertions.assertEquals(EXPECTED_CASE_A_MESSAGE, diag.message());
  }

  // ===========================================================================
  // TC-V14-C1-02 — Case A Exact [LBRACE, RBRACE) USV Pinning Across 4 Extensions
  // ===========================================================================

  @Test
  @DisplayName("TC-V14-C1-02: Case A inline, padded, multi-line, and commented empty :package blocks pin strictly across [LBRACE, RBRACE)")
  void testCaseAPhysicallyEmptyAndCommentOnlyPackagesPinStrictlyToBracesAcrossAllTextualExtensions() {
    String bodyDoc = """
        // Astral USV calibration header 🔬🌊
        {
          :meta {
            #name "case_a_body"
            #domain "limnology"
            #kind #BODY
          }
          :defs {
            :package :limno/inline {}
            :package :limno/padded {   }
            :package :limno/multiline {
            }
            :package :limno/commented {
              // Calibration note inside empty package
            }
            :ValidReading { #unsigned #size 16 } :Int
          }
          :type :ValidReading
          :body 42
        }
        """;

    var bodyRes = StvnCompiler.compile(bodyDoc, "case_a_body.limnology.stvn", StvnParserConfig.DEFAULT);
    Assertions.assertTrue(bodyRes.hasErrors());
    List<StvnDiagnostic> bodyDiags = bodyRes.diagnostics();
    Assertions.assertEquals(4, bodyDiags.size(), "Expected 4 Case A E002 diagnostics: " + bodyDiags);

    String[] markers = {
        ":package :limno/inline {}",
        ":package :limno/padded {   }",
        ":package :limno/multiline {\n    }",
        ":package :limno/commented {\n      // Calibration note inside empty package\n    }"
    };

    for (int i = 0; i < markers.length; i++) {
      String marker = markers[i];
      int pkgStart = bodyDoc.indexOf(marker);
      Assertions.assertTrue(pkgStart >= 0, "Marker must exist: " + marker);
      int lbUtf16 = bodyDoc.indexOf('{', pkgStart);
      int rbUtf16 = pkgStart + marker.length() - 1;
      Assertions.assertEquals('}', bodyDoc.charAt(rbUtf16));

      StvnDiagnostic d = bodyDiags.get(i);
      Assertions.assertEquals(Optional.of("E002"), d.canonicalCode());
      Assertions.assertEquals(Optional.of(DiagnosticBag.ERR_EMPTY_PACKAGE_BLOCK), d.symbolicId());
      Assertions.assertEquals(usvOffset(bodyDoc, lbUtf16), d.startOffset());
      Assertions.assertEquals(usvOffset(bodyDoc, rbUtf16 + 1), d.endOffset());
      Assertions.assertEquals(EXPECTED_CASE_A_MESSAGE, d.message());
    }

    // Verify .stvn_i, .stvn_d, and .stvn_di extensions emit identical Case A brace pinning
    String bodyIncludeDoc = """
        {
          :meta { #name "case_a_inc" #domain "limnology" #kind #BODY_INCLUDE }
          :defs {
            :package :limno/empty_inc {}
            :Count { #unsigned } :Int
          }
          :type :Count
          :body 7
        }
        """;
    var incRes = StvnCompiler.compile(bodyIncludeDoc, "case_a_inc.limnology.stvn_i", StvnParserConfig.DEFAULT);
    Assertions.assertEquals(1, incRes.diagnostics().size());
    Assertions.assertEquals(Optional.of(DiagnosticBag.ERR_EMPTY_PACKAGE_BLOCK), incRes.diagnostics().getFirst().symbolicId());

    String defsDoc = """
        {
          :meta { #name "case_a_defs" #domain "limnology" #kind #DEFS }
          :defs {
            :package :limno/empty_defs {}
            :Count { #unsigned } :Int
          }
        }
        """;
    var defsRes = StvnCompiler.compile(defsDoc, "case_a_defs.limnology.stvn_d", StvnParserConfig.DEFAULT);
    Assertions.assertEquals(1, defsRes.diagnostics().size());
    Assertions.assertEquals(Optional.of(DiagnosticBag.ERR_EMPTY_PACKAGE_BLOCK), defsRes.diagnostics().getFirst().symbolicId());

    String defsIncludeDoc = """
        {
          :meta { #name "case_a_di" #domain "limnology" #kind #DEFS_INCLUDE }
          :defs {
            :package :limno/empty_di {}
            :Count { #unsigned } :Int
          }
        }
        """;
    var diRes = StvnCompiler.compile(defsIncludeDoc, "case_a_di.limnology.stvn_di", StvnParserConfig.DEFAULT);
    Assertions.assertEquals(1, diRes.diagnostics().size());
    Assertions.assertEquals(Optional.of(DiagnosticBag.ERR_EMPTY_PACKAGE_BLOCK), diRes.diagnostics().getFirst().symbolicId());
  }

  // ===========================================================================
  // TC-V14-C1-03 — Synthetic RBRACE Fallback, Pass 1 Anti-Cascade & Tab E001+E002
  // ===========================================================================

  @Test
  @DisplayName("TC-V14-C1-03: Synthetic RBRACE falls back to LBRACE in whitebox calls while Pass 1 body syntax errors suppress secondary cascades")
  void testPass1SyntaxRecoveryAntiCascadeTabCoexistenceAndSyntheticRbraceFallback() {
    // 1. Whitebox StvnDefsLowerer call without Pass 1 error bag: synthetic <missing '}'> falls back safely to LBRACE
    String truncated = "{ :meta { #name \"trunc\" #kind #DEFS } :defs { :package :limno/trunc {";
    StvnParser.StvnDocumentContext docCtx = StvnDefsLowerer.parseDocument(truncated, StvnParserConfig.DEFAULT);
    DiagnosticBag whiteboxBag = new DiagnosticBag(16, "trunc.stvn_d");
    StvnDefsLowerer.lowerDocumentHeaderAndDefs(docCtx, "trunc.stvn_d", StvnParserConfig.DEFAULT, whiteboxBag, false);

    List<StvnDiagnostic> whiteboxEmptyDiags = whiteboxBag.toList().stream()
        .filter(d -> Optional.of(DiagnosticBag.ERR_EMPTY_PACKAGE_BLOCK).equals(d.symbolicId()))
        .toList();
    Assertions.assertEquals(1, whiteboxEmptyDiags.size(), "Whitebox call without Pass 1 errors must emit safe LBRACE fallback: " + whiteboxBag.toList());
    StvnDiagnostic fallbackDiag = whiteboxEmptyDiags.getFirst();
    int expectedLb = usvOffset(truncated, truncated.lastIndexOf('{'));
    Assertions.assertEquals(expectedLb, fallbackDiag.startOffset());
    Assertions.assertEquals(expectedLb + 1, fallbackDiag.endOffset());

    // 2. Full StvnCompiler Pass 1 syntax errors inside package body suppress ERR_EMPTY_PACKAGE_BLOCK
    List<String> inFlightBrokenSnippets = List.of(
        "{ :meta { #name \"p\" #kind #DEFS } :defs { :package :limno/p { : } :Ok :Int } }",
        "{ :meta { #name \"p\" #kind #DEFS } :defs { :package :limno/p { # } :Ok :Int } }",
        "{ :meta { #name \"p\" #kind #DEFS } :defs { :package :limno/p { true } :Ok :Int } }",
        "{ :meta { #name \"p\" #kind #DEFS } :defs { :package :limno/p { bare_id } :Ok :Int } }",
        "{ :meta { #name \"p\" #kind #DEFS } :defs { :package :limno/p {"
    );
    for (String snippet : inFlightBrokenSnippets) {
      var res = StvnCompiler.compile(snippet, "p.stvn_d", StvnParserConfig.DEFAULT);
      Assertions.assertTrue(res.hasErrors(), "Snippet must fail Pass 1: " + snippet);
      boolean hasSecondaryEmptyPkg = res.diagnostics().stream()
          .anyMatch(d -> Optional.of(DiagnosticBag.ERR_EMPTY_PACKAGE_BLOCK).equals(d.symbolicId()));
      Assertions.assertFalse(
          hasSecondaryEmptyPkg,
          "Must suppress secondary ERR_EMPTY_PACKAGE_BLOCK on broken in-flight body: " + snippet + " -> " + res.diagnostics()
      );
    }

    // 3. Raw tab character inside empty package emits BOTH E001 (on '\t') and E002 (across '{\t}')
    String tabInEmptyPkg = "{ :meta { #name \"tab_pkg\" #kind #DEFS } :defs { :package :limno/tab {\t} :Ok { #unsigned } :Int } }";
    var tabRes = StvnCompiler.compile(tabInEmptyPkg, "tab_pkg.stvn_d", StvnParserConfig.DEFAULT);
    Assertions.assertEquals(2, tabRes.diagnostics().size(), "Expected E001 + E002: " + tabRes.diagnostics());
    Assertions.assertEquals(Optional.of(DiagnosticBag.ERR_TAB_CHARACTER_FORBIDDEN), tabRes.diagnostics().get(0).symbolicId());
    Assertions.assertEquals(Optional.of(DiagnosticBag.ERR_EMPTY_PACKAGE_BLOCK), tabRes.diagnostics().get(1).symbolicId());

    // 4. Syntax error immediately after '}' does NOT suppress ERR_EMPTY_PACKAGE_BLOCK on preceding '{}'
    String adjacentPostBraceError = "{ :meta { #name \"adj\" #kind #DEFS } :defs { :package :limno/adj {}bare_after :Ok { #unsigned } :Int } }";
    var adjRes = StvnCompiler.compile(adjacentPostBraceError, "adj.stvn_d", StvnParserConfig.DEFAULT);
    Assertions.assertTrue(
        adjRes.diagnostics().stream()
            .anyMatch(d -> Optional.of(DiagnosticBag.ERR_EMPTY_PACKAGE_BLOCK).equals(d.symbolicId())),
        "Syntax error after closing '}' must not suppress preceding empty '{}' diagnostic: " + adjRes.diagnostics()
    );
  }

  // ===========================================================================
  // TC-V14-C1-04 — Case B Header Pinning & Inner :use Validation Preservation
  // ===========================================================================

  @Test
  @DisplayName("TC-V14-C1-04: Case B :use-only :package pins strictly to ':package :<pkg>' and validates all inner :use rules")
  void testCaseBUseOnlyPackagePinsStrictlyToHeaderAndValidatesAllInnerUseDirectives() {
    String hermeticSource = """
        // Astral prefix 🛰️🔭
        {
          :meta {
            #name "case_b_hermetic"
            #domain "limnology"
            #kind #DEFS
          }
          :defs {
            :package :limno/p1 {
              :SharedReading { #unsigned } :Int
            }
            :package :limno/p2 {
              :SharedReading { #minSize 1 #maxSize 8 } :String
            }
            :package :limno/vacuous {
              :use []
              :use [ :limno/slash_target/ ]
              :use [ :org/stvnadore/prelude {} ]
              :use [ :org/stvnadore/prelude { #strip } ]
              :use [ :org/stvnadore/prelude { #strip } ]
              :use [ :org/stvnadore/prelude/meta { #strip #TRUE } ]
              :use [ :limno/unloaded_pkg { #strip } ]
              :use [ :limno/p1 { #strip } :limno/p2 { #strip } ]
            }
          }
        }
        """;

    var hermRes = StvnCompiler.compile(hermeticSource, "case_b_hermetic.limnology.stvn_d", StvnParserConfig.DEFAULT);
    Assertions.assertTrue(hermRes.hasErrors());
    List<StvnDiagnostic> diags = hermRes.diagnostics();

    // First diagnostic on :limno/vacuous is Case B ERR_EMPTY_PACKAGE_BLOCK pinned strictly across ':package :limno/vacuous'
    StvnDiagnostic headerDiag = diags.stream()
        .filter(d -> Optional.of(DiagnosticBag.ERR_EMPTY_PACKAGE_BLOCK).equals(d.symbolicId()))
        .findFirst()
        .orElseThrow(() -> new AssertionError("Missing ERR_EMPTY_PACKAGE_BLOCK: " + diags));

    String expectedHeaderSlice = ":package :limno/vacuous";
    int headerUtf16 = hermeticSource.indexOf(expectedHeaderSlice);
    Assertions.assertEquals(usvOffset(hermeticSource, headerUtf16), headerDiag.startOffset());
    Assertions.assertEquals(usvOffset(hermeticSource, headerUtf16 + expectedHeaderSlice.length()), headerDiag.endOffset());
    Assertions.assertEquals(
        "Package enclosure ':limno/vacuous' declares zero ':Type' or '#CONST' definitions; declare at least one symbol or move ':use' to ':defs'",
        headerDiag.message()
    );
    Assertions.assertFalse(headerDiag.message().contains("::"), "Must never emit double leading colon: " + headerDiag.message());

    // Assert every inner :use category also fired inside :limno/vacuous
    Assertions.assertTrue(diags.stream().anyMatch(d -> Optional.of(DiagnosticBag.ERR_EMPTY_DIRECTIVE_BLOCK).equals(d.symbolicId())), "Expected E004: " + diags);
    Assertions.assertTrue(diags.stream().anyMatch(d -> Optional.of(DiagnosticBag.ERR_TRAILING_SLASH_PROHIBITED).equals(d.symbolicId())), "Expected E002 trailing slash: " + diags);
    Assertions.assertTrue(diags.stream().anyMatch(d -> Optional.of(DiagnosticBag.ERR_DUPLICATE_MODULE_IMPORT).equals(d.symbolicId())), "Expected E005 duplicate :use: " + diags);
    Assertions.assertTrue(diags.stream().anyMatch(d -> Optional.of(DiagnosticBag.ERR_INVALID_METADATA_FACET).equals(d.symbolicId())), "Expected E008 invalid :use option facet: " + diags);
    Assertions.assertTrue(diags.stream().anyMatch(d -> Optional.of(DiagnosticBag.ERR_UNRESOLVED_PACKAGE_IN_HERMETIC_DOCUMENT).equals(d.symbolicId())), "Expected E035 unresolved hermetic :use: " + diags);
    Assertions.assertTrue(diags.stream().anyMatch(d -> Optional.of(DiagnosticBag.ERR_NAMESPACE_COLLISION).equals(d.symbolicId())), "Expected E006 #strip collision: " + diags);

    // Modular Case B also validates E030 on unresolved external package inside :use-only :package
    String modularSource = """
        {
          :meta { #name "case_b_mod" #domain "oceanography" #kind #DEFS_INCLUDE }
          :defs {
            :package :ocean/vacuous_mod {
              :use [ :ocean/missing_ext { #strip } ]
            }
            :Anchor { #unsigned } :Int
          }
        }
        """;
    var modRes = StvnCompiler.compile(modularSource, "case_b_mod.oceanography.stvn_di", StvnParserConfig.DEFAULT);
    Assertions.assertEquals(2, modRes.diagnostics().size(), "Expected Case B E002 + inner E030: " + modRes.diagnostics());
    Assertions.assertEquals(Optional.of(DiagnosticBag.ERR_EMPTY_PACKAGE_BLOCK), modRes.diagnostics().get(0).symbolicId());
    Assertions.assertEquals(Optional.of(DiagnosticBag.ERR_UNDEFINED_TYPE), modRes.diagnostics().get(1).symbolicId());
  }

  // ===========================================================================
  // TC-V14-C1-05 — Co-Occurrence Deconfliction Matrix
  // ===========================================================================

  @Test
  @DisplayName("TC-V14-C1-05: Co-occurrence deconfliction emits disjoint Case A errors and suppresses overlapping Case B / nested cascades")
  void testCoOccurrenceDeconflictionMatrixAcrossTrailingSlashReservedAndNestedPackages() {
    String source = """
        {
          :meta { #name "deconflict_matrix" #domain "oceanography" #kind #DEFS }
          :defs {
            :package :ocean/trailing_empty/ {}
            :package :org/stvnadore/rogue_empty {}
            :package :ocean/trailing_use/ {
              :use [ :org/stvnadore/prelude { #strip } ]
            }
            :package :org/stvnadore/rogue_use {
              :use [ :org/stvnadore/prelude { #strip } ]
            }
            :package :ocean/outer_non_empty_nested {
              :package :ocean/inner_non_empty {
                :T { #unsigned } :Int
              }
            }
            :package :ocean/outer_empty_nested {
              :package :ocean/inner_empty {}
            }
            :ValidDepth { #unsigned } :Int
          }
        }
        """;

    var res = StvnCompiler.compile(source, "deconflict_matrix.oceanography.stvn_d", StvnParserConfig.DEFAULT);
    Assertions.assertTrue(res.hasErrors());
    List<StvnDiagnostic> diags = res.diagnostics();
    // Expected:
    // 0: E002 ERR_TRAILING_SLASH_PROHIBITED on :ocean/trailing_empty/
    // 1: E002 ERR_EMPTY_PACKAGE_BLOCK on {}
    // 2: E037 ERR_RESERVED_PACKAGE_PROHIBITED on :org/stvnadore/rogue_empty
    // 3: E002 ERR_EMPTY_PACKAGE_BLOCK on {}
    // 4: E002 ERR_TRAILING_SLASH_PROHIBITED on :ocean/trailing_use/ (Case B suppressed)
    // 5: E037 ERR_RESERVED_PACKAGE_PROHIBITED on :org/stvnadore/rogue_use (Case B suppressed)
    // 6: E002 ERR_NESTED_PACKAGE_PROHIBITED on :ocean/inner_non_empty (Case B suppressed)
    // 7: E002 ERR_NESTED_PACKAGE_PROHIBITED on :ocean/inner_empty (Case A/B suppressed)
    Assertions.assertEquals(8, diags.size(), "Exact deconfliction diagnostic sequence mismatch: " + diags);

    Assertions.assertEquals(Optional.of(DiagnosticBag.ERR_TRAILING_SLASH_PROHIBITED), diags.get(0).symbolicId());
    Assertions.assertEquals(Optional.of(DiagnosticBag.ERR_EMPTY_PACKAGE_BLOCK), diags.get(1).symbolicId());
    Assertions.assertTrue(diags.get(0).endOffset() < diags.get(1).startOffset(), "Trailing-slash path and '{}' spans must be disjoint");

    Assertions.assertEquals(Optional.of(DiagnosticBag.ERR_RESERVED_PACKAGE_PROHIBITED), diags.get(2).symbolicId());
    Assertions.assertEquals(Optional.of(DiagnosticBag.ERR_EMPTY_PACKAGE_BLOCK), diags.get(3).symbolicId());
    Assertions.assertTrue(diags.get(2).endOffset() < diags.get(3).startOffset(), "Reserved path and '{}' spans must be disjoint");

    Assertions.assertEquals(Optional.of(DiagnosticBag.ERR_TRAILING_SLASH_PROHIBITED), diags.get(4).symbolicId());
    Assertions.assertEquals(Optional.of(DiagnosticBag.ERR_RESERVED_PACKAGE_PROHIBITED), diags.get(5).symbolicId());
    Assertions.assertEquals(Optional.of(DiagnosticBag.ERR_NESTED_PACKAGE_PROHIBITED), diags.get(6).symbolicId());
    Assertions.assertEquals(Optional.of(DiagnosticBag.ERR_NESTED_PACKAGE_PROHIBITED), diags.get(7).symbolicId());
  }

  // ===========================================================================
  // TC-V14-C1-06 — Downstream :use [ :empty ] E035/E030 & Co-Named Sibling Isolation
  // ===========================================================================

  @Test
  @DisplayName("TC-V14-C1-06: Downstream :use targeting empty or :use-only package emits E035/E030 while co-named non-empty sibling resolves cleanly")
  void testDownstreamUseTargetingEmptyOrUseOnlyPackageEmitsE035AndE030WhilePreservingNonEmptySibling() {
    String hermeticDoc = """
        {
          :meta { #name "downstream_herm" #domain "limnology" #kind #BODY }
          :defs {
            :package :limno/empty_a {}
            :package :limno/vacuous_b {
              :use [ :org/stvnadore/prelude { #strip } ]
            }
            :package :limno/shared {}
            :package :limno/shared {
              :RealDepth { #unsigned #minIncl 1 #maxExcl 500 } :Int
            }
            :use [
              :limno/empty_a { #strip }
              :limno/vacuous_b { #strip }
              :limno/shared { #strip }
            ]
          }
          :type :RealDepth
          :body 25
        }
        """;

    var hermRes = StvnCompiler.compile(hermeticDoc, "downstream_herm.limnology.stvn", StvnParserConfig.DEFAULT);
    List<StvnDiagnostic> hermDiags = hermRes.diagnostics();
    // 3x ERR_EMPTY_PACKAGE_BLOCK (:empty_a, :vacuous_b, first :shared) + 2x E035 (:empty_a, :vacuous_b); 0 E035 on :shared!
    Assertions.assertEquals(5, hermDiags.size(), "Unexpected hermetic diagnostics: " + hermDiags);
    long hermE035Count = hermDiags.stream()
        .filter(d -> Optional.of(DiagnosticBag.ERR_UNRESOLVED_PACKAGE_IN_HERMETIC_DOCUMENT).equals(d.symbolicId()))
        .count();
    Assertions.assertEquals(2L, hermE035Count);
    Assertions.assertTrue(hermDiags.stream().noneMatch(d -> d.message().contains("cannot target external package: :limno/shared")));

    String modularDoc = """
        {
          :meta { #name "downstream_mod" #domain "oceanography" #kind #BODY_INCLUDE }
          :defs {
            :package :ocean/empty_a {}
            :package :ocean/vacuous_b {
              :use [ :org/stvnadore/prelude { #strip } ]
            }
            :package :ocean/shared {}
            :package :ocean/shared {
              :RealDepth { #unsigned #minIncl 1 #maxExcl 500 } :Int
            }
            :use [
              :ocean/empty_a { #strip }
              :ocean/vacuous_b { #strip }
              :ocean/shared { #strip }
            ]
          }
          :type :RealDepth
          :body 25
        }
        """;

    var modRes = StvnCompiler.compile(modularDoc, "downstream_mod.oceanography.stvn_i", StvnParserConfig.DEFAULT);
    List<StvnDiagnostic> modDiags = modRes.diagnostics();
    Assertions.assertEquals(5, modDiags.size(), "Unexpected modular diagnostics: " + modDiags);
    long modE030Count = modDiags.stream()
        .filter(d -> Optional.of(DiagnosticBag.ERR_UNDEFINED_TYPE).equals(d.symbolicId()))
        .count();
    Assertions.assertEquals(2L, modE030Count);
    Assertions.assertTrue(modDiags.stream().noneMatch(d -> d.message().contains("':ocean/shared' is not declared")));
  }

  // ===========================================================================
  // TC-V14-C1-07 — Pass 3 Continuation, Catalog Recovery, Flattener & .stvn_bd
  // ===========================================================================

  @Test
  @DisplayName("TC-V14-C1-07: Pass 3 :body validation, compileDefsCatalog recovery, StvnSchemaFlattener rejection, and .stvn_bd embedded :defs")
  void testPass3BodyContinuationCatalogRecoveryFlattenerRejectionAndBinaryBdValidation() {
    String bodyContinuationSource = """
        {
          :meta { #name "fault_iso" #domain "limnology" #kind #BODY }
          :defs {
            :package :limno/empty_pkg {}
            :package :limno/active {
              :SensorPort { #unsigned #size 16 #minIncl 1 #maxExcl 1024 } :Int
              #DEFAULT_SENSOR_PORT :SensorPort 80
            }
            :use [ :limno/active { #strip } ]
          }
          :type :SensorPort
          :body 0
        }
        """;

    // 1. Default mode continues into Pass 3 :body and returns partial StvnDocument with both E002 and E012
    var compileRes = StvnCompiler.compile(bodyContinuationSource, "fault_iso.limnology.stvn", StvnParserConfig.DEFAULT);
    Assertions.assertTrue(compileRes.hasErrors());
    Assertions.assertTrue(compileRes.document().flatMap(StvnDocument::payload).isPresent(), "Must return partial StvnDocument");
    Assertions.assertEquals(2, compileRes.diagnostics().size(), "Expected Case A E002 + Pass 3 E012: " + compileRes.diagnostics());
    Assertions.assertEquals(Optional.of(DiagnosticBag.ERR_EMPTY_PACKAGE_BLOCK), compileRes.diagnostics().get(0).symbolicId());
    Assertions.assertEquals(Optional.of(DiagnosticBag.ERR_CONSTRAINT_VIOLATION), compileRes.diagnostics().get(1).symbolicId());

    // 2. STRICT mode also rejects empty :package with ERR_EMPTY_PACKAGE_BLOCK
    var strictRes = StvnCompiler.compile(bodyContinuationSource, "fault_iso.limnology.stvn", StvnParserConfig.STRICT);
    Assertions.assertTrue(strictRes.hasErrors());
    Assertions.assertTrue(
        strictRes.diagnostics().stream()
            .anyMatch(d -> Optional.of(DiagnosticBag.ERR_EMPTY_PACKAGE_BLOCK).equals(d.symbolicId()))
    );

    // 3. compileDefsCatalog recovers sibling :Type and #CONST symbols alongside ERR_EMPTY_PACKAGE_BLOCK
    StvnCompilationResult<StvnDefsCatalog> catalogRes = StvnCompiler.compileDefsCatalog(
        bodyContinuationSource,
        "fault_iso.limnology.stvn",
        StvnParserConfig.DEFAULT
    );
    Assertions.assertTrue(catalogRes.hasErrors());
    StvnDefsCatalog catalog = catalogRes.document().orElseThrow();
    Assertions.assertTrue(catalog.findType(":limno/active/SensorPort").isPresent(), "Sibling :Type must recover in catalog");
    Assertions.assertTrue(catalog.findConstant("#limno/active/DEFAULT_SENSOR_PORT").isPresent(), "Sibling #CONST must recover in catalog");

    // 4. StvnSchemaFlattener rejects both Case A and Case B schemas fail-closed with MalformedSchemaException
    String caseASchema = """
        {
          :meta { #name "flat_a" #domain "limnology" #kind #DEFS }
          :defs {
            :package :limno/empty {}
            :Port { #unsigned } :Int
          }
        }
        """;
    Assertions.assertThrows(
        MalformedSchemaException.class,
        () -> StvnSchemaFlattener.flatten(Map.of("flat_a.limnology.stvn_d", caseASchema), "flat_a.limnology.stvn_d")
    );

    String caseBSchema = """
        {
          :meta { #name "flat_b" #domain "limnology" #kind #DEFS }
          :defs {
            :package :limno/vacuous {
              :use [ :org/stvnadore/prelude { #strip } ]
            }
            :Port { #unsigned } :Int
          }
        }
        """;
    Assertions.assertThrows(
        MalformedSchemaException.class,
        () -> StvnSchemaFlattener.flatten(Map.of("flat_b.limnology.stvn_d", caseBSchema), "flat_b.limnology.stvn_d")
    );

    // 5. Binary .stvn_bd embedded definitions frame validates Case A E002 and downstream :use E035
    String embeddedBdDefs = """
        {
          :meta {
            #name "bd_empty_probe"
            #domain "limnology"
            #kind #DEFS
          }
          :defs {
            :package :limno/empty_bd {}
            :use [ :limno/empty_bd ]
            :Depth { #unsigned } :Int
          }
        }
        """;
    StvnDocumentMeta bdMeta = new StvnDocumentMeta(
        Optional.of("bd_empty_probe"),
        Optional.of("limnology"),
        Optional.of(StvnDocumentKind.DEFS)
    );
    StvnBinaryEncoder encoder = new StvnBinaryEncoder(true, new SchemaIdentityStrategy.UniversalDefault(), true);
    ByteBuffer bdBuf = encoder.encodeDefinitionsText(embeddedBdDefs, bdMeta);
    byte[] bdBytes = new byte[bdBuf.remaining()];
    bdBuf.get(bdBytes);

    var bdCompileRes = StvnCompiler.compile(bdBytes, "bd_empty_probe.limnology.stvn_bd", StvnParserConfig.DEFAULT);
    Assertions.assertTrue(bdCompileRes.hasErrors());
    Assertions.assertEquals(2, bdCompileRes.diagnostics().size(), "Expected E002 + E035 in .stvn_bd: " + bdCompileRes.diagnostics());
    Assertions.assertEquals(Optional.of(DiagnosticBag.ERR_EMPTY_PACKAGE_BLOCK), bdCompileRes.diagnostics().get(0).symbolicId());
    Assertions.assertEquals(
        Optional.of(DiagnosticBag.ERR_UNRESOLVED_PACKAGE_IN_HERMETIC_DOCUMENT),
        bdCompileRes.diagnostics().get(1).symbolicId()
    );
  }

  // ===========================================================================
  // TC-V14-C1-08 — StvnSourceFormatter Deterministic Idempotency
  // ===========================================================================

  @Test
  @DisplayName("TC-V14-C1-08: StvnSourceFormatter formats comment-free empty :package inline to '{}' and preserves commented multi-line blocks")
  void testSourceFormatterIdempotencyForCommentFreeAndCommentedEmptyPackages() {
    // 1. Comment-free inline, whitespace-padded, and multi-line empty :package normalize to ':package :limno/empty {}'
    List<String> commentFreeVariants = List.of(
        "{\n  :defs {\n    :package :limno/empty {}\n    :Ok :Int\n  }\n}",
        "{\n  :defs {\n    :package :limno/empty {     }\n    :Ok :Int\n  }\n}",
        "{\n  :defs {\n    :package :limno/empty {\n\n    }\n    :Ok :Int\n  }\n}"
    );
    String expectedCanonicalCommentFree = """
        {
          :defs {
            :package :limno/empty {}
            :Ok :Int
          }
        }""";

    for (String variant : commentFreeVariants) {
      String formattedOnce = StvnSourceFormatter.format(variant);
      String formattedTwice = StvnSourceFormatter.format(formattedOnce);
      Assertions.assertEquals(expectedCanonicalCommentFree, formattedOnce);
      Assertions.assertEquals(formattedOnce, formattedTwice, "Formatter must be idempotent");
    }

    // 2. Trailing comment on closing '}' is preserved on the single-line ':package :limno/empty {}' output
    String trailingCommentInput = "{\n  :defs {\n    :package :limno/empty {   } // keep trailing\n    :Ok :Int\n  }\n}";
    String trailingFormattedOnce = StvnSourceFormatter.format(trailingCommentInput);
    String trailingFormattedTwice = StvnSourceFormatter.format(trailingFormattedOnce);
    Assertions.assertTrue(trailingFormattedOnce.contains(":package :limno/empty {} // keep trailing"), trailingFormattedOnce);
    Assertions.assertEquals(trailingFormattedOnce, trailingFormattedTwice);

    // 3. Interior standalone '//' comment preserves multi-line '{ ... }' layout with +2-space indentation
    String interiorCommentInput = """
        {
          :defs {
            :package :limno/commented {
              // keep interior note
            }
            :Ok :Int
          }
        }""";
    String interiorFormattedOnce = StvnSourceFormatter.format(interiorCommentInput);
    String interiorFormattedTwice = StvnSourceFormatter.format(interiorFormattedOnce);
    Assertions.assertEquals(interiorCommentInput, interiorFormattedOnce);
    Assertions.assertEquals(interiorFormattedOnce, interiorFormattedTwice);

    // 4. Opener same-line '//' comment inside '{ ... }' also preserves multi-line layout losslessly
    String openerCommentInput = """
        {
          :defs {
            :package :limno/opener_note { // opener note
            }
            :Ok :Int
          }
        }""";
    String openerFormattedOnce = StvnSourceFormatter.format(openerCommentInput);
    String openerFormattedTwice = StvnSourceFormatter.format(openerFormattedOnce);
    Assertions.assertTrue(openerFormattedOnce.contains("// opener note"), openerFormattedOnce);
    Assertions.assertEquals(openerFormattedOnce, openerFormattedTwice);

    // 5. Comment-free nestedPackageIllegal also normalizes inner '{}' idempotently without throwing
    String nestedEmptyInput = "{\n  :defs {\n    :package :limno/outer {\n      :package :limno/inner {   }\n    }\n  }\n}";
    String nestedFormattedOnce = StvnSourceFormatter.format(nestedEmptyInput);
    String nestedFormattedTwice = StvnSourceFormatter.format(nestedFormattedOnce);
    Assertions.assertTrue(nestedFormattedOnce.contains(":package :limno/inner {}"), nestedFormattedOnce);
    Assertions.assertEquals(nestedFormattedOnce, nestedFormattedTwice);
  }
}
