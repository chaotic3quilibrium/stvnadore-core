package org.stvnadore.core.validation;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.stvnadore.core.StvnCompiler;
import org.stvnadore.core.StvnDiagnostic;
import org.stvnadore.core.StvnParserConfig;
import org.stvnadore.core.StvnSchemaFlattener;
import org.stvnadore.core.binary.SchemaIdentityStrategy;
import org.stvnadore.core.binary.StvnBinaryEncoder;
import org.stvnadore.core.io.CanonicalStvnWriter;
import org.stvnadore.core.ir.StvnDocument;
import org.stvnadore.core.ir.StvnValue;
import org.stvnadore.core.printer.AstCompactPrinter;
import org.stvnadore.core.printer.AstPrettyPrinter;
import org.stvnadore.core.printer.StvnSourceFormatter;

import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verification suite enforcing Value-Oriented Programming (VOP) nominal constant discipline:
 * <ul>
 *   <li><b>Law 2 ({@code E008} / {@code ERR_INLINE_CONST_SCHEMA_PROHIBITED}):</b> {@code #CONST}
 *       declarations must reference a named nominal {@code :Type} or an unadorned literal primitive
 *       ({@code :Boolean}, {@code :Int}, {@code :Float}, {@code :String}).</li>
 *   <li><b>Law 1 ({@code E027} / {@code ERR_INCOMPATIBLE_NOMINAL_TYPE}):</b> Symmetric nominal brand
 *       equality {@code Brand(S_C) == Brand(S_target)} across all value reference sites and untagged
 *       sum-branch probes.</li>
 *   <li><b>Safeguard 1:</b> Canonical FQNI ancestor lineage checking across {@code :package} and
 *       {@code :use} aliases on derived nominal interval bounds.</li>
 *   <li><b>Safeguard 2:</b> Composite/collection/sum nominal {@code #CONST} revalidation, schema
 *       flattening, and Operation 1/2 + binary round-trip invariance.</li>
 * </ul>
 */
@NullMarked
class StvnVopNominalConstDisciplineTest {

  @Test
  @DisplayName("TC-VOP-01: Gauntlet v12 Stage 2 #BASE_COIL_KA / #CHAINED_COIL_KA -> :FlatTopSolenoidKa loopholes closed under Law 2 and Law 1")
  void testGauntletV12Stage2CoilKaReproductionClosed() {
    // 1. Original Gauntlet v12 Stage 2 inline #CONST schema loophole -> strictly 2 x E008 + 0 :body cascades
    String law2Source = """
        {
          :defs {
            :CoilKa { #unsigned #size 16 } :Int
            :FlatTopSolenoidKa { #minIncl 100 } :CoilKa
            #BASE_COIL_KA { #unsigned #size 16 } :Int 0x01F4
            #CHAINED_COIL_KA { #unsigned #size 16 } :Int #BASE_COIL_KA
          }
          :type :FlatTopSolenoidKa
          :body #CHAINED_COIL_KA
        }
        """.replace("\r\n", "\n");
    var law2Res = StvnCompiler.compileToResult(law2Source, null, StvnParserConfig.STRICT);
    assertTrue(law2Res.hasErrors());
    assertEquals(2, law2Res.diagnostics().size(), () -> "Expected strictly 2 Law-2 E008 diagnostics and 0 cascades: " + law2Res.diagnostics());
    for (StvnDiagnostic d : law2Res.diagnostics()) {
      assertEquals(Optional.of("E008"), d.canonicalCode());
      assertEquals(Optional.of(DiagnosticBag.ERR_INLINE_CONST_SCHEMA_PROHIBITED), d.symbolicId());
      assertEquals("{ #unsigned #size 16 } :Int", law2Source.substring(d.startOffset(), d.endOffset()));
    }

    // 2. Unbranded primitive #CONST skeleton-key loophole -> E027 pinned strictly to #CHAINED_COIL_KA
    String law1Source = """
        {
          :defs {
            :CoilKa { #unsigned #size 16 } :Int
            :FlatTopSolenoidKa { #minIncl 100 } :CoilKa
            #BASE_COIL_KA :Int 0x01F4
            #CHAINED_COIL_KA :Int #BASE_COIL_KA
          }
          :type :FlatTopSolenoidKa
          :body #CHAINED_COIL_KA
        }
        """.replace("\r\n", "\n");
    var law1Res = StvnCompiler.compileToResult(law1Source, null, StvnParserConfig.STRICT);
    assertTrue(law1Res.hasErrors());
    assertEquals(1, law1Res.diagnostics().size(), () -> "Expected strictly 1 Law-1 E027 diagnostic: " + law1Res.diagnostics());
    StvnDiagnostic law1Diag = law1Res.diagnostics().getFirst();
    assertEquals(Optional.of("E027"), law1Diag.canonicalCode());
    assertEquals(Optional.of(DiagnosticBag.ERR_INCOMPATIBLE_NOMINAL_TYPE), law1Diag.symbolicId());
    assertEquals("#CHAINED_COIL_KA", law1Source.substring(law1Diag.startOffset(), law1Diag.endOffset()));
    assertTrue(
        law1Diag.message().contains("unbranded constant '#CHAINED_COIL_KA' of type ':Int' cannot be assigned to target nominal type ':FlatTopSolenoidKa'"),
        () -> "Unexpected Law 1 STE prose: " + law1Diag.message()
    );

    // 3. Proper VOP nominal brand refactoring compiles cleanly with 0 diagnostics
    String validVopSource = """
        {
          :defs {
            :CoilKa { #unsigned #size 16 } :Int
            :FlatTopSolenoidKa { #minIncl 100 } :CoilKa
            #BASE_FLAT_TOP_KA :FlatTopSolenoidKa 0x01F4
            #CHAINED_FLAT_TOP_KA :FlatTopSolenoidKa #BASE_FLAT_TOP_KA
          }
          :type :FlatTopSolenoidKa
          :body #CHAINED_FLAT_TOP_KA
        }
        """.replace("\r\n", "\n");
    var validRes = StvnCompiler.compile(validVopSource, null, StvnParserConfig.STRICT);
    assertFalse(validRes.hasErrors(), () -> "Expected 0 errors on nominal VOP refactoring: " + validRes.diagnostics());
    assertTrue(validRes.diagnostics().isEmpty(), () -> "Expected 0 warnings under STRICT: " + validRes.diagnostics());
    StvnValue payload = validRes.document().orElseThrow().payload().orElseThrow();
    assertEquals(BigInteger.valueOf(500L), ((StvnValue.StvnInt) payload).value());
  }

  @Test
  @DisplayName("TC-VOP-02: Law 2 precedence rules (empty '{}' E003 and facet cycle E007) and TC-03 downstream poison isolation")
  void testLaw2PrecedenceAndDownstreamPoisonIsolation() {
    String emptyMetaSource = """
        {
          :defs {
            #EMPTY_META_CONST {} :Int 42
          }
          :type :Int
          :body #EMPTY_META_CONST
        }
        """.replace("\r\n", "\n");
    var emptyRes = StvnCompiler.compileToResult(emptyMetaSource, null, StvnParserConfig.DEFAULT);
    assertEquals(1, emptyRes.diagnostics().size());
    assertEquals(Optional.of("E003"), emptyRes.diagnostics().getFirst().canonicalCode());
    assertEquals(Optional.of(DiagnosticBag.ERR_EMPTY_METADATA_BLOCK), emptyRes.diagnostics().getFirst().symbolicId());

    String facetCycleSource = """
        {
          :defs {
            #FACET_A { #minIncl #FACET_B } :Int 10
            #FACET_B { #minIncl #FACET_A } :Int 20
          }
          :type :Int
          :body #FACET_A
        }
        """.replace("\r\n", "\n");
    var cycleRes = StvnCompiler.compileToResult(facetCycleSource, null, StvnParserConfig.DEFAULT);
    assertEquals(2, cycleRes.diagnostics().size(), () -> "Expected symmetric E007 on both cycle members: " + cycleRes.diagnostics());
    assertTrue(cycleRes.diagnostics().stream().allMatch(d -> Optional.of("E007").equals(d.canonicalCode())));
  }

  @Test
  @DisplayName("TC-VOP-03: Untagged sum inference disambiguates nominal #CONSTs and surfaces E027 on unbranded #CONST mismatches")
  void testUntaggedSumInferenceNominalDisambiguationAndE027Surfacing() {
    String validSumSource = """
        {
          :defs {
            :Port { #unsigned #size 16 #minIncl 1 } :Int
            :TimeoutMs { #ms } :TimeEpoch
            :Choice :Union(:Port :TimeoutMs)
            :Outcome :Either(:TimeoutMs :Port)
            #DEF_PORT :Port 8080
          }
          :type :Tuple(:Choice :Outcome)
          :body ( #DEF_PORT #DEF_PORT )
        }
        """.replace("\r\n", "\n");
    var validRes = StvnCompiler.compile(validSumSource, null, StvnParserConfig.STRICT);
    assertFalse(validRes.hasErrors(), () -> "Expected #DEF_PORT to disambiguate :Union and :Either cleanly: " + validRes.diagnostics());
    var tup = (StvnValue.StvnTuple) validRes.document().orElseThrow().payload().orElseThrow();
    var unionVal = (StvnValue.StvnUnion) tup.elements().get(0);
    assertEquals(BigInteger.ONE, unionVal.oneBasedBranchIndex());

    String invalidSumSource = """
        {
          :defs {
            :Port { #unsigned #size 16 #minIncl 1 } :Int
            :TimeoutMs { #ms } :TimeEpoch
            :ErrCode :String
            :Choice :Union(:TimeoutMs :Port)
            :Outcome :Either(:ErrCode :Port)
            #RAW_INT :Int 8080
          }
          :type :Tuple(:Choice :Outcome)
          :body ( #RAW_INT #RAW_INT )
        }
        """.replace("\r\n", "\n");
    var invalidRes = StvnCompiler.compileToResult(invalidSumSource, null, StvnParserConfig.STRICT);
    assertEquals(2, invalidRes.diagnostics().size(), () -> "Expected 2 E027 diagnostics on untagged #RAW_INT sum slots: " + invalidRes.diagnostics());
    for (StvnDiagnostic d : invalidRes.diagnostics()) {
      assertEquals(Optional.of("E027"), d.canonicalCode());
      assertEquals(Optional.of(DiagnosticBag.ERR_INCOMPATIBLE_NOMINAL_TYPE), d.symbolicId());
      assertEquals("#RAW_INT", invalidSumSource.substring(d.startOffset(), d.endOffset()));
      assertTrue(d.message().contains("target nominal type ':Port'"), () -> "Expected branch ':Port' attribution: " + d.message());
    }
  }

  @Test
  @DisplayName("TC-VOP-04: Safeguard 1 — Derived nominal interval bounds resolve canonical FQNI lineage across :package and :use UseMapAlias while rejecting cross-brand #CONSTs with E027")
  void testSafeguard1DerivedBoundLineageAcrossPackagesAndUseAliases() {
    String validLineageSource = """
        {
          :defs {
            :package :subsea/optics {
              :TimeoutMs { #ms #minIncl 0 } :TimeEpoch
              #MIN_T :TimeoutMs 100
              #MAX_T :TimeoutMs 5000
            }
            :use [
              :subsea/optics {
                :TimeoutMs :LocalTimeout
                #MIN_T #LOCAL_MIN
                #MAX_T #LOCAL_MAX
              }
            ]
            :SafeTimeout { #minIncl #LOCAL_MIN } :LocalTimeout
            :WindowedTimeout { #maxExcl #LOCAL_MAX } :SafeTimeout
          }
          :type :WindowedTimeout
          :body 500
        }
        """.replace("\r\n", "\n");
    var validRes = StvnCompiler.compile(validLineageSource, null, StvnParserConfig.STRICT);
    assertFalse(validRes.hasErrors(), () -> "Expected canonical FQNI lineage match across :package + :use: " + validRes.diagnostics());
    assertTrue(validRes.diagnostics().isEmpty());

    String crossBrandSource = """
        {
          :defs {
            :package :subsea/optics {
              :TimeoutMs { #ms #minIncl 0 } :TimeEpoch
            }
            :Port { #unsigned #size 16 } :Int
            :OtherRatio { #minIncl 0.0 } :Float
            :BaseRatio { #minIncl 0.0 } :Float
            :OtherTag :String
            :BaseTag :String
            :OtherStamp { #offset } :DateTime
            :BaseStamp { #offset } :DateTime

            #PORT_CONST :Port 8080
            #OTHER_RATIO :OtherRatio 0.5
            #OTHER_TAG :OtherTag "aa"
            #OTHER_STAMP :OtherStamp "2026-01-01T00:00:00Z"

            :use [ :subsea/optics { :TimeoutMs :LocalTimeout } ]

            :BadDerivedEpoch { #minIncl #PORT_CONST } :LocalTimeout
            :BadDerivedInt { #minIncl #PORT_CONST } :CoilInt
            :CoilInt { #unsigned #size 16 } :Int
            :BadDerivedFloat { #minIncl #OTHER_RATIO } :BaseRatio
            :BadDerivedStr { #minIncl #OTHER_TAG } :BaseTag
            :BadDerivedStamp { #minIncl #OTHER_STAMP } :BaseStamp
          }
          :type :Int
          :body 0
        }
        """.replace("\r\n", "\n");
    var badRes = StvnCompiler.compileToResult(crossBrandSource, null, StvnParserConfig.DEFAULT);
    assertEquals(5, badRes.diagnostics().size(), () -> "Expected 5 cross-brand E027 lineage diagnostics: " + badRes.diagnostics());
    for (StvnDiagnostic d : badRes.diagnostics()) {
      assertEquals(Optional.of("E027"), d.canonicalCode());
      assertEquals(Optional.of(DiagnosticBag.ERR_INCOMPATIBLE_NOMINAL_TYPE), d.symbolicId());
      assertTrue(d.message().contains("is not in the nominal lineage of ancestor"));
    }
  }

  @Test
  @DisplayName("TC-VOP-05: Safeguard 2 — Composite/sum nominal #CONSTs with mixed branded and unbranded inner fields flatten and round-trip losslessly")
  void testSafeguard2CompositeAndSumNominalConstantsFlatteningAndRoundTrip() {
    String baseModule = """
        {
          :meta {
            #name "net_base"
            #domain "vop"
            #kind #DEFS
          }
          :defs {
            :package :net {
              :Port { #unsigned #size 16 #minIncl 1 } :Int
              :Endpoint :Tuple(:Port :String :Int)
              :RouteChoice :Union(:Endpoint :Port)
              #DEF_PORT :Port 8443
              #DEF_ENDPOINT :Endpoint ( #DEF_PORT "gateway.local" 3 )
              #DEF_ROUTE :RouteChoice #DEF_ENDPOINT
            }
          }
        }
        """.replace("\r\n", "\n");
    String childModule = """
        {
          :meta {
            #name "net_child"
            #domain "vop"
            #kind #DEFS_INCLUDE
          }
          :defs {
            :include [ "net_base.vop.stvn_d" ]
            :use [ :net { #strip } ]
            :ClusterRoutes :Seq(:RouteChoice)
            #DEF_CLUSTER :ClusterRoutes [ #DEF_ROUTE #DEF_PORT ]
          }
        }
        """.replace("\r\n", "\n");

    String flattened = StvnSchemaFlattener.flatten(
        Map.of(
            "net_base.vop.stvn_d", baseModule,
            "net_child.vop.stvn_di", childModule
        ),
        "net_child.vop.stvn_di"
    );
    var flatCompiled = StvnCompiler.compile(flattened, "net_child.vop.stvn_d", StvnParserConfig.STRICT);
    assertFalse(flatCompiled.hasErrors(), () -> "Flattened #DEFS module must compile with 0 errors:\n" + flattened + "\nDiags: " + flatCompiled.diagnostics());
    assertTrue(flatCompiled.diagnostics().isEmpty(), () -> "Flattened #DEFS module must emit 0 warnings: " + flatCompiled.diagnostics());

    StvnDocument flatDoc = flatCompiled.document().orElseThrow();
    String pretty = AstPrettyPrinter.print(flatDoc);
    String compact = AstCompactPrinter.print(flatDoc);
    String canonical = new CanonicalStvnWriter().printToString(flatDoc);
    assertEquals(pretty, StvnSourceFormatter.format(pretty));

    for (String text : List.of(pretty, compact, canonical)) {
      var rt = StvnCompiler.compile(text, "net_child.vop.stvn_d", StvnParserConfig.STRICT);
      assertFalse(rt.hasErrors(), () -> "Round-trip compilation failed on:\n" + text + "\nDiags: " + rt.diagnostics());
      assertEquals(
          flatDoc.defs().constants().get("#DEF_CLUSTER").value(),
          rt.document().orElseThrow().defs().constants().get("#DEF_CLUSTER").value()
      );
    }

    // Binary .stvn_bd round-trip
    StvnBinaryEncoder bdEncoder = new StvnBinaryEncoder(true, new SchemaIdentityStrategy.UniversalDefault(), false);
    ByteBuffer bdBuf = bdEncoder.encode(flatDoc);
    assertNotNull(bdBuf);
    byte[] bdBytes = new byte[bdBuf.remaining()];
    bdBuf.get(bdBytes);
    var bdDecoded = StvnCompiler.compileToResult(bdBytes, "net_child.vop.stvn_bd", StvnParserConfig.STRICT);
    assertFalse(bdDecoded.hasErrors(), () -> "Binary .stvn_bd decode must succeed with 0 errors: " + bdDecoded.diagnostics());
  }
}
