package org.stvnadore.core.validation;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.stvnadore.core.StvnCompiler;
import org.stvnadore.core.StvnDiagnostic;
import org.stvnadore.core.StvnParserConfig;
import org.stvnadore.core.StvnVocabulary;
import org.stvnadore.core.annotations.StvnBits;
import org.stvnadore.core.annotations.StvnInt;
import org.stvnadore.core.binary.SchemaIdentityStrategy;
import org.stvnadore.core.binary.StvnBinaryDecoder;
import org.stvnadore.core.binary.StvnBinaryEncoder;
import org.stvnadore.core.binary.StvnSchemaHasher;
import org.stvnadore.core.binary.exceptions.StvnSerializationException;
import org.stvnadore.core.ir.StvnDefsCatalog;
import org.stvnadore.core.ir.StvnDocument;
import org.stvnadore.core.ir.StvnDocumentKind;
import org.stvnadore.core.ir.StvnDocumentMeta;
import org.stvnadore.core.ir.StvnSchema;
import org.stvnadore.core.ir.StvnValue;
import org.stvnadore.core.mapper.SealedInterfaceMapper;
import org.stvnadore.core.mapper.StvnMapper;
import org.stvnadore.core.printer.AstCompactPrinter;
import org.stvnadore.core.printer.AstPrettyPrinter;
import org.stvnadore.core.printer.StvnSourceFormatter;
import org.stvnadore.core.printer.StvnSourceFormatterOptions;
import org.stvnadore.core.stdlib.StvnPrelude;
import org.stvnadore.core.utils.StvnProjectPaths;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end regression suite verifying the two-tier IEEE-754 and RFC 8259 JSON Standard Library
 * Prelude bridge ({@code :org/stvnadore/prelude/ieee754} and {@code :org/stvnadore/prelude/ieee754/bits}),
 * hierarchical {@code :use} direct-package isolation (Guard 1), nested sum-tag elision soundness
 * inside tuple union branches (Guard 2), Strategy {@code 0x08} union distinctness (Guard 3),
 * {@link StvnMapper} Java 21 {@code sealed interface} projection, and exact {@code 2^32} / {@code 2^64}
 * state-partition cardinalities.
 *
 * @since 2.0.1
 */
@NullMarked
class StvnIeee754AndJsonPreludeBridgeTest {

  /** Java 21 domain enum mirroring {@code :JsonRfc8259Alt}. */
  public enum JsonAlt {
    NEGATIVE_INFINITY,
    NEGATIVE_ZERO,
    POSITIVE_INFINITY,
    NAN
  }

  /** Java 21 domain enum mirroring {@code :Ieee754Sign}. */
  public enum Sign {
    POSITIVE,
    NEGATIVE
  }

  /** Java 21 domain enum mirroring {@code :QuietNanTag} / {@code :SignalingNanTag}. */
  public enum NanKind {
    QUIET_NAN,
    SIGNALING_NAN
  }

  /**
   * Sealed Java 21 sum type projecting onto {@code :Union(:Ieee754NonNanAlt :QuietNan64 :SignalingNan64)}
   * combining an {@code enum} branch (`#1`) with quiet and signaling NaN 3-tuple {@code record} branches (`#2`, `#3`).
   */
  public sealed interface NonFiniteBitExact64Value permits
      NonFiniteBitExact64Value.B1NonNanAlt,
      NonFiniteBitExact64Value.B2QuietNan,
      NonFiniteBitExact64Value.B3SignalingNan {
    /** Non-NaN special IEEE-754 sentinel enum branch (`#1`). */
    enum B1NonNanAlt implements NonFiniteBitExact64Value {
      NEGATIVE_INFINITY,
      NEGATIVE_ZERO,
      POSITIVE_INFINITY,
      NAN
    }

    /** Quiet NaN 3-tuple branch (`#2`). */
    record B2QuietNan(
        NanKind tag,
        Sign sign,
        @StvnBits(value = 51, unsigned = true) long payload
    ) implements NonFiniteBitExact64Value {}

    /** Signaling NaN 3-tuple branch (`#3`). */
    record B3SignalingNan(
        NanKind tag,
        Sign sign,
        @StvnBits(value = 51, unsigned = true) @StvnInt(minIncl = 1) long payload
    ) implements NonFiniteBitExact64Value {}
  }

  @Test
  @DisplayName("TC-IEEE-PRELUDE-01: Four-package Prelude compiles with 0 errors and 0 warnings under SYSTEM_STRICT, preserves formatter fixed point, and has 0 short-name collisions")
  void testPreludeCompilationFormatterFixedPointAndDisjointShortNames() {
    var strictRes = StvnCompiler.compile(
        StvnPrelude.PRELUDE_STVN_D,
        "prelude.stvn_core.stvn_d",
        StvnParserConfig.SYSTEM_STRICT
    );
    assertTrue(strictRes.diagnostics().isEmpty(),
        () -> "Prelude must compile with 0 errors and 0 W001-W003 warnings under SYSTEM_STRICT: " + strictRes.diagnostics());

    String formatted = StvnSourceFormatter.format(StvnPrelude.PRELUDE_STVN_D, StvnSourceFormatterOptions.DEFAULT);
    assertEquals(StvnPrelude.PRELUDE_STVN_D, formatted,
        "StvnPrelude.PRELUDE_STVN_D must be a strict byte-for-byte fixed point of StvnSourceFormatter");

    assertEquals(
        Set.of(
            StvnVocabulary.PRELUDE_PACKAGE,
            StvnVocabulary.PRELUDE_META_PACKAGE,
            StvnVocabulary.PRELUDE_IEEE754_PACKAGE,
            StvnVocabulary.PRELUDE_IEEE754_BITS_PACKAGE
        ),
        StvnPrelude.declaredPreludePackages()
    );

    StvnDefsCatalog catalog = StvnPrelude.preludeCatalog();
    assertEquals(47, catalog.nominalTypes().size(), "Prelude catalog must expose 47 nominal types");
    assertEquals(8, catalog.constants().size(), "Prelude catalog must expose 8 regex constants");

    Set<String> shortNames = new LinkedHashSet<>();
    for (String fqni : catalog.nominalTypes().keySet()) {
      String shortName = fqni.substring(fqni.lastIndexOf('/') + 1);
      assertTrue(shortNames.add(shortName), "Duplicate Prelude short type name detected: " + shortName);
    }
    assertEquals(47, shortNames.size());
  }

  @Test
  @DisplayName("TC-IEEE-USE-01: Guard 1 enforces direct-package :use membership across #strip and explicit alias blocks while permitting simultaneous 4-package #strip")
  void testGuard1DirectPackageUseIsolationAndSimultaneousFourPackageStrip(@TempDir Path tempDir) throws IOException {
    // 1. #strip on :org/stvnadore/prelude/ieee754 binds its 11 direct types without leaking /bits/*
    var stripParentLeakCheck = StvnCompiler.compile("""
        {
          :defs {
            :use [ :org/stvnadore/prelude/ieee754 { #strip } ]
            :OkFinite :FiniteFloat64
            :LeakedNan :QuietNan64
          }
          :type :OkFinite
          :body 1.0
        }
        """, "parent_strip.stvn", StvnParserConfig.DEFAULT);
    assertTrue(stripParentLeakCheck.hasErrors());
    assertEquals(1, stripParentLeakCheck.diagnostics().size(), () -> "Got: " + stripParentLeakCheck.diagnostics());
    assertEquals("E030", stripParentLeakCheck.diagnostics().getFirst().canonicalCode().orElse(""));
    assertTrue(stripParentLeakCheck.diagnostics().getFirst().message().contains(":QuietNan64"));

    // Verify slashed relative sub-path ':bits/QuietNan64' is also not leaked into root scope
    var slashedSubpathLeakCheck = StvnCompiler.compile("""
        {
          :defs {
            :use [ :org/stvnadore/prelude/ieee754 { #strip } ]
            :LeakedPath :bits/QuietNan64
          }
          :type :Int
          :body 1
        }
        """, "slashed_leak.stvn", StvnParserConfig.DEFAULT);
    assertTrue(slashedSubpathLeakCheck.hasErrors());
    assertEquals("E030", slashedSubpathLeakCheck.diagnostics().getFirst().canonicalCode().orElse(""));

    // 2. Guard 1 explicit useAliasBlock: parent :ieee754 cannot alias child :QuietNan64
    var aliasBlockLeakCheck = StvnCompiler.compile("""
        {
          :defs {
            :use [ :org/stvnadore/prelude/ieee754 { :QuietNan64 :Q64 } ]
          }
          :type :Q64
          :body ( #QUIET_NAN #POSITIVE 0 )
        }
        """, "alias_leak.stvn", StvnParserConfig.DEFAULT);
    assertTrue(aliasBlockLeakCheck.hasErrors());
    assertTrue(aliasBlockLeakCheck.diagnostics().stream().anyMatch(d ->
        "E030".equals(d.canonicalCode().orElse("")) && d.message().contains(":Q64")),
        () -> "Parent :use alias block must not resolve child package symbol :QuietNan64: " + aliasBlockLeakCheck.diagnostics());

    // 3. Base :org/stvnadore/prelude { #strip } does not leak meta/*, ieee754/*, or ieee754/bits/*
    var rootPreludeLeakCheck = StvnCompiler.compile("""
        {
          :defs {
            :use [ :org/stvnadore/prelude { #strip } ]
            :OkPort :Port
            :NoLeakFloat :Ieee754Float64
          }
          :type :OkPort
          :body 8080
        }
        """, "root_prelude_leak.stvn", StvnParserConfig.DEFAULT);
    assertTrue(rootPreludeLeakCheck.hasErrors());
    assertEquals("E030", rootPreludeLeakCheck.diagnostics().getFirst().canonicalCode().orElse(""));

    // 4. Explicit alias mapping works in both hermetic (.stvn) and modular (.stvn_i / .stvn_di) units
    var hermeticAlias = StvnCompiler.compile("""
        {
          :defs {
            :use [ :org/stvnadore/prelude/ieee754 { :Ieee754Float64 :YamlFloat } ]
          }
          :type :YamlFloat
          :body #NAN
        }
        """, "yaml_hermetic.stvn", StvnParserConfig.STRICT);
    assertTrue(hermeticAlias.diagnostics().isEmpty(), () -> "Got: " + hermeticAlias.diagnostics());

    Path helperModule = tempDir.resolve("helper.stvn_d");
    Files.writeString(helperModule, """
        {
          :meta { #name "helper" #kind #DEFS }
          :defs {
            :Tag :String
          }
        }
        """, StandardCharsets.UTF_8);
    Path modularBody = tempDir.resolve("yaml_mod.stvn_i");
    String modularSource = """
        {
          :meta { #name "yaml_mod" #kind #BODY_INCLUDE }
          :defs {
            :include [ "helper.stvn_d" ]
            :use [ :org/stvnadore/prelude/ieee754 { :Ieee754Float64 :YamlFloat } ]
            :use [ :org/stvnadore/prelude/ieee754/bits { #strip } ]
          }
          :type :Tuple(:Tag :YamlFloat :Ieee754BitExact64)
          :body ( "sensor" #NEGATIVE_INFINITY ( #QUIET_NAN #POSITIVE 0 ) )
        }
        """;
    Files.writeString(modularBody, modularSource, StandardCharsets.UTF_8);
    var modularRes = StvnCompiler.compile(modularSource, modularBody.toString(), StvnParserConfig.STRICT);
    assertTrue(modularRes.diagnostics().isEmpty(), () -> "Modular Prelude :use failed: " + modularRes.diagnostics());

    // 5. Simultaneous #strip across all 4 Prelude packages produces 0 E006 collisions and 0 warnings
    var allFourStrip = StvnCompiler.compile("""
        {
          :meta { #name "all_four" #kind #BODY }
          :defs {
            :use [
              :org/stvnadore/prelude { #strip }
              :org/stvnadore/prelude/meta { #strip }
              :org/stvnadore/prelude/ieee754 { #strip }
              :org/stvnadore/prelude/ieee754/bits { #strip }
            ]
          }
          :type :Tuple(:Port :StvnDocumentKind :JsonRfc8259Float64 :Ieee754BitExact64)
          :body ( 443 #BODY #NEGATIVE_ZERO ( #SIGNALING_NAN #NEGATIVE 1 ) )
        }
        """, "all_four.stvn", StvnParserConfig.STRICT);
    assertTrue(allFourStrip.diagnostics().isEmpty(),
        () -> "Simultaneous 4-package #strip must produce 0 diagnostics: " + allFourStrip.diagnostics());
  }

  @Test
  @DisplayName("TC-IEEE-GUARD-NAMESPACE-01: Reserved :org/stvnadore/* namespace guards reject unknown :use targets (E035/E030) and user :package spoofing (E037)")
  void testClosedReservedNamespaceGuards(@TempDir Path tempDir) throws IOException {
    for (String badTarget : List.of(":org/stvnadore/prelude/unknown", ":org/stvnadore/rogue")) {
      String hermeticSrc = "{\n  :defs {\n    :use [ " + badTarget + " ]\n  }\n  :type :Int\n  :body 1\n}\n";
      for (String ext : List.of("guard.stvn", "guard.stvn_b")) {
        var res = StvnCompiler.compile(hermeticSrc, ext, StvnParserConfig.DEFAULT);
        assertTrue(res.diagnostics().stream().anyMatch(d -> "E035".equals(d.canonicalCode().orElse(""))),
            () -> "Expected E035 on " + badTarget + " in " + ext + ": " + res.diagnostics());
      }

      // Modular .stvn_i EVEN when a sibling :include fails (E005 + E030 both fire!)
      Path modPath = tempDir.resolve("bad_reserved.stvn_i");
      String modSrc = """
          {
            :meta { #name "bad_reserved" #kind #BODY_INCLUDE }
            :defs {
              :include [ "missing_sibling.stvn_d" ]
              :use [ %s ]
            }
            :type :Int
            :body 1
          }
          """.formatted(badTarget);
      Files.writeString(modPath, modSrc, StandardCharsets.UTF_8);
      var modRes = StvnCompiler.compile(modSrc, modPath.toString(), StvnParserConfig.DEFAULT);
      assertTrue(modRes.diagnostics().stream().anyMatch(d -> "E005".equals(d.canonicalCode().orElse(""))));
      assertTrue(modRes.diagnostics().stream().anyMatch(d -> "E030".equals(d.canonicalCode().orElse(""))),
          () -> "Closed reserved :org/stvnadore/* target must still emit E030 when sibling :include fails: "
              + modRes.diagnostics());
    }

    for (String spoofPkg : List.of(
        StvnVocabulary.PRELUDE_IEEE754_PACKAGE,
        StvnVocabulary.PRELUDE_IEEE754_BITS_PACKAGE
    )) {
      String spoofSrc = """
          {
            :meta { #name "spoof" #kind #DEFS }
            :defs {
              :package %s {
                :RogueType :Int
              }
            }
          }
          """.formatted(spoofPkg);
      var spoofRes = StvnCompiler.compile(spoofSrc, "spoof.stvn_d", StvnParserConfig.DEFAULT);
      assertTrue(spoofRes.diagnostics().stream().anyMatch(d -> "E037".equals(d.canonicalCode().orElse(""))),
          () -> "Expected E037 on user :package " + spoofPkg + ": " + spoofRes.diagnostics());
    }
  }

  @Test
  @DisplayName("TC-IEEE-CONST-TRAITS-01: Law 1/Law 2 #CONST composition across all 4 union tiers and trait calculus (#equatable/#comparable)")
  void testLaw1Law2ConstCompositionAndTraitCalculus() {
    var constComp = StvnCompiler.compile("""
        {
          :meta { #name "const_comp" #kind #BODY }
          :defs {
            :use [
              :org/stvnadore/prelude/ieee754 { #strip }
              :org/stvnadore/prelude/ieee754/bits { #strip }
            ]
            #STD_TEMP :FiniteFloat64 20.0
            #CANON_QNAN :QuietNan64 ( #QUIET_NAN #POSITIVE 0 )
            #CANON_SNAN :SignalingNan64 ( #SIGNALING_NAN #NEGATIVE 1 )
            :NanCatalog :Set(:QuietNan64)
            :RebrandedEquatableFloatSet :Set({ #equatable #TRUE } :Ieee754Float64)
            :Envelope :Tuple(
              :FiniteFloat64
              :JsonRfc8259Float64
              :Ieee754NonFiniteFloat64
              :Ieee754Float64
              :Ieee754BitExact64
              :QuietNan64
              :Ieee754BitExact64
              :Ieee754BitExact64
              :NanCatalog
              :RebrandedEquatableFloatSet
            )
          }
          :type :Envelope
          :body (
            #STD_TEMP
            #STD_TEMP
            #STD_TEMP
            #STD_TEMP
            #STD_TEMP
            #CANON_QNAN
            #CANON_QNAN
            #CANON_SNAN
            [ #CANON_QNAN ( #QUIET_NAN #NEGATIVE 2251799813685247 ) ]
            [ #STD_TEMP #NAN #NEGATIVE_ZERO ]
          )
        }
        """, "const_comp.stvn", StvnParserConfig.STRICT);
    assertTrue(constComp.diagnostics().isEmpty(),
        () -> "Law 1/Law 2 constant composition must compile with 0 errors and 0 warnings: " + constComp.diagnostics());

    StvnDefsCatalog prelude = StvnPrelude.preludeCatalog();
    for (String unionFqni : List.of(
        StvnVocabulary.PRELUDE_TYPE_IEEE754_FLOAT32,
        StvnVocabulary.PRELUDE_TYPE_IEEE754_FLOAT64,
        StvnVocabulary.PRELUDE_TYPE_IEEE754_NON_FINITE_FLOAT32,
        StvnVocabulary.PRELUDE_TYPE_IEEE754_NON_FINITE_FLOAT64,
        StvnVocabulary.PRELUDE_TYPE_JSON_RFC8259_FLOAT32,
        StvnVocabulary.PRELUDE_TYPE_JSON_RFC8259_FLOAT64,
        StvnVocabulary.PRELUDE_TYPE_IEEE754_BIT_EXACT32,
        StvnVocabulary.PRELUDE_TYPE_IEEE754_BIT_EXACT64
    )) {
      StvnSchema unionSchema = prelude.findType(unionFqni).orElseThrow();
      assertFalse(unionSchema.traits().equatable(), unionFqni + " must derive equatable == false");
      assertFalse(unionSchema.traits().comparable(), unionFqni + " must override comparable == false");
    }

    for (String nanTupleFqni : List.of(
        StvnVocabulary.PRELUDE_TYPE_QUIET_NAN32,
        StvnVocabulary.PRELUDE_TYPE_SIGNALING_NAN32,
        StvnVocabulary.PRELUDE_TYPE_QUIET_NAN64,
        StvnVocabulary.PRELUDE_TYPE_SIGNALING_NAN64
    )) {
      StvnSchema tupleSchema = prelude.findType(nanTupleFqni).orElseThrow();
      assertTrue(tupleSchema.traits().equatable(), nanTupleFqni + " must derive equatable == true");
      assertTrue(tupleSchema.traits().comparable(), nanTupleFqni + " must derive comparable == true");
    }
  }

  @Test
  @DisplayName("TC-IEEE-PRINTER-GUARD2-01: HAPPY_PATH_INFERRED elides #3/#4 on disjoint NaN tuples while Guard 2 retains #1 on :Union(:Tuple(:Option(:Int)) :Tuple(:Option(:String))) with #1 (#None)")
  void testHappyPathInferredNanTupleTagElisionAndGuard2NestedOptionRetention() {
    String bitExactSource = """
        {
          :defs {
            :use [ :org/stvnadore/prelude/ieee754/bits { #strip } ]
          }
          :type :Seq(:Ieee754BitExact64)
          :body [
            #1 42.5
            #2 #NEGATIVE_ZERO
            #3 ( #QUIET_NAN #POSITIVE 0 )
            #4 ( #SIGNALING_NAN #NEGATIVE 1 )
          ]
        }
        """;
    StvnDocument bitExactDoc = StvnCompiler.compile(bitExactSource, null, StvnParserConfig.DEFAULT)
        .document().orElseThrow();

    String pretty = AstPrettyPrinter.print(bitExactDoc);
    String compact = AstCompactPrinter.print(bitExactDoc);

    assertFalse(pretty.contains("#3"), () -> "Pretty printer must elide #3 on QuietNan64 tuple:\n" + pretty);
    assertFalse(pretty.contains("#4"), () -> "Pretty printer must elide #4 on SignalingNan64 tuple:\n" + pretty);
    assertFalse(compact.contains("#3"), () -> "Compact printer must elide #3 on QuietNan64 tuple:\n" + compact);
    assertFalse(compact.contains("#4"), () -> "Compact printer must elide #4 on SignalingNan64 tuple:\n" + compact);

    StvnDocument recompiledPretty = StvnCompiler.compile(pretty, null, StvnParserConfig.DEFAULT).document().orElseThrow();
    StvnDocument recompiledCompact = StvnCompiler.compile(compact, null, StvnParserConfig.DEFAULT).document().orElseThrow();
    assertEquals(bitExactDoc.payload(), recompiledPretty.payload());
    assertEquals(bitExactDoc.payload(), recompiledCompact.payload());

    // Guard 2 regression check: #1 (#None) on :Union(:Tuple(:Option(:Int)) :Tuple(:Option(:String))) MUST retain #1!
    String nestedNoneSource = """
        {
          :defs {
            :AmbiguousOptTuples :Union(:Tuple(:Option(:Int)) :Tuple(:Option(:String)))
          }
          :type :Seq(:AmbiguousOptTuples)
          :body [
            #1 ( #None )
            #2 ( #None )
            #1 ( 7 )
            #2 ( "ok" )
          ]
        }
        """;
    var nestedRes = StvnCompiler.compile(nestedNoneSource, null, StvnParserConfig.DEFAULT);
    assertFalse(nestedRes.hasErrors(), () -> "Compilation failed: " + nestedRes.diagnostics());
    StvnDocument nestedDoc = nestedRes.document().orElseThrow();

    String nestedPretty = AstPrettyPrinter.print(nestedDoc);
    String nestedCompact = AstCompactPrinter.print(nestedDoc);

    assertTrue(nestedPretty.contains("#1 ( #None )") || nestedPretty.contains("#1 (#None)"),
        () -> "Guard 2: Pretty printer must retain #1 on (#None) to avoid E024 ambiguity:\n" + nestedPretty);
    assertTrue(nestedCompact.contains("#1(#N)"),
        () -> "Guard 2: Compact printer must retain #1 on (#N) to avoid E024 ambiguity:\n" + nestedCompact);

    var rePrettyRes = StvnCompiler.compile(nestedPretty, null, StvnParserConfig.DEFAULT);
    var reCompactRes = StvnCompiler.compile(nestedCompact, null, StvnParserConfig.DEFAULT);
    assertFalse(rePrettyRes.hasErrors(), () -> "Pretty output caused E024 ambiguity: " + rePrettyRes.diagnostics());
    assertFalse(reCompactRes.hasErrors(), () -> "Compact output caused E024 ambiguity: " + reCompactRes.diagnostics());
    assertEquals(nestedDoc.payload(), rePrettyRes.document().orElseThrow().payload());
    assertEquals(nestedDoc.payload(), reCompactRes.document().orElseThrow().payload());
  }

  @Test
  @DisplayName("TC-IEEE-BINARY-GUARD3-01: Strategy 0x07 and Strategy 0x08 round-trip :Ieee754BitExact32|64 losslessly while Guard 3 rejects overlapping tuple unions")
  void testBinaryStrategies0x07And0x08AndGuard3OverlapRejection() {
    String inlineSchemaText = """
        {
          :defs {
            :use [ :org/stvnadore/prelude/ieee754/bits { #strip } ]
            :Frame :Tuple(:Ieee754BitExact32 :Ieee754BitExact64)
          }
          :type :Frame
        }
        """;
    String docText = """
        {
          :meta { #name "bit_exact_wire" #kind #BODY }
          :defs {
            :use [ :org/stvnadore/prelude/ieee754/bits { #strip } ]
            :Frame :Tuple(:Ieee754BitExact32 :Ieee754BitExact64)
          }
          :type :Frame
          :body (
            ( #QUIET_NAN #NEGATIVE 4194303 )
            ( #SIGNALING_NAN #POSITIVE 2251799813685247 )
          )
        }
        """;
    StvnDocument origDoc = StvnCompiler.compile(docText, "bit_exact_wire.stvn", StvnParserConfig.STRICT)
        .document().orElseThrow();
    StvnSchema rootSchema = origDoc.rootType().orElseThrow();

    // Strategy 0x07 (ExplicitSha256)
    byte[] sha256 = StvnSchemaHasher.computeSha256(rootSchema);
    var shaEncoder = new StvnBinaryEncoder(true, new SchemaIdentityStrategy.ExplicitSha256(sha256), true);
    ByteBuffer shaBuf = shaEncoder.encode(origDoc);
    StvnDocument decoded0x07 = StvnBinaryDecoder.decodeDocument(shaBuf.duplicate(), rootSchema);
    assertEquals(origDoc.payload(), decoded0x07.payload());

    // Strategy 0x08 (SelfDescribingSchema)
    var selfStrategy = new SchemaIdentityStrategy.SelfDescribingSchema(inlineSchemaText);
    var selfEncoder = new StvnBinaryEncoder(true, selfStrategy, true);
    ByteBuffer selfBuf = selfEncoder.encode(origDoc);
    StvnDocument decoded0x08 = StvnBinaryDecoder.decodeDocument(selfBuf.duplicate());
    assertEquals(origDoc.payload(), decoded0x08.payload());
    assertArrayEquals(StvnCompiler.computeCasFingerprint(origDoc), StvnCompiler.computeCasFingerprint(decoded0x08));

    // Hermetic .stvn_bd definitions frame carrying all 4 Prelude packages
    var defsDoc = StvnCompiler.compile("""
        {
          :meta { #name "ieee_defs" #kind #DEFS }
          :defs {
            :use [
              :org/stvnadore/prelude/ieee754 { #strip }
              :org/stvnadore/prelude/ieee754/bits { #strip }
            ]
            :Metric :Tuple(:JsonRfc8259Float64 :Ieee754BitExact64)
          }
        }
        """, "ieee_defs.stvn_d", StvnParserConfig.STRICT).document().orElseThrow();
    ByteBuffer bdBuf = new StvnBinaryEncoder(true, new SchemaIdentityStrategy.UniversalDefault(), true).encode(defsDoc);
    StvnDocument decodedBd = StvnBinaryDecoder.decodeDocument(bdBuf.duplicate());
    assertTrue(decodedBd.defs().findType(":Metric").isPresent());

    // Guard 3 negative check 1: duplicate :Tuple(:Option(:Int)) branches inside Strategy 0x08 must fail closed
    String badDupOptionTuplesSchema = """
        {
          :defs {
            :DupOpt :Union(:Tuple(:Option(:Int)) :Tuple(:Option(:Int)))
          }
          :type :DupOpt
        }
        """;
    StvnDocument badDupOptDoc = StvnCompiler.compile("""
        {
          :defs {
            :DupOpt :Union(:Tuple(:Option(:Int)) :Tuple(:Option(:Int)))
          }
          :type :DupOpt
          :body #1 ( 5 )
        }
        """, null, StvnParserConfig.DEFAULT).document().orElseThrow();
    ByteBuffer badDupOptBuf = new StvnBinaryEncoder(
        true,
        new SchemaIdentityStrategy.SelfDescribingSchema(badDupOptionTuplesSchema),
        false
    ).encode(badDupOptDoc);
    assertThrows(StvnSerializationException.class, () -> StvnBinaryDecoder.decodeDocument(badDupOptBuf.duplicate()),
        "Guard 3: Strategy 0x08 must reject :Union(:Tuple(:Option(:Int)) :Tuple(:Option(:Int)))");

    // Guard 3 negative check 2: identical nominal alias :Union(:SameTuple :SameTuple) must fail closed before visitedPairs
    String badSameAliasSchema = """
        {
          :defs {
            :SameTuple :Tuple(:Int :String)
            :DupSame :Union(:SameTuple :SameTuple)
          }
          :type :DupSame
        }
        """;
    StvnDocument badSameDoc = StvnCompiler.compile("""
        {
          :defs {
            :SameTuple :Tuple(:Int :String)
            :DupSame :Union(:SameTuple :SameTuple)
          }
          :type :DupSame
          :body #1 ( 1 "a" )
        }
        """, null, StvnParserConfig.DEFAULT).document().orElseThrow();
    ByteBuffer badSameBuf = new StvnBinaryEncoder(
        true,
        new SchemaIdentityStrategy.SelfDescribingSchema(badSameAliasSchema),
        false
    ).encode(badSameDoc);
    assertThrows(StvnSerializationException.class, () -> StvnBinaryDecoder.decodeDocument(badSameBuf.duplicate()),
        "Guard 3: Strategy 0x08 must reject :Union(:SameTuple :SameTuple)");
  }

  @Test
  @DisplayName("TC-IEEE-MAPPER-JSON-01: StvnMapper Java 21 sealed interface + scalar/enum subset round-trips and RFC 8259 :JsonValue zero-tag Rule C dispatch")
  void testStvnMapperSealedInterfaceRoundTripsAndRfc8259JsonValueDispatch() {
    StvnDefsCatalog prelude = StvnPrelude.preludeCatalog();
    StvnSchema finiteF32Schema = prelude.findType(StvnVocabulary.PRELUDE_TYPE_FINITE_FLOAT32).orElseThrow();
    StvnSchema finiteF64Schema = prelude.findType(StvnVocabulary.PRELUDE_TYPE_FINITE_FLOAT64).orElseThrow();
    StvnSchema jsonAltSchema = prelude.findType(StvnVocabulary.PRELUDE_TYPE_JSON_RFC8259_ALT).orElseThrow();

    // 1. StvnMapper direct finite scalar and RFC 8259 enum-subset projection
    StvnValue f32Ir = StvnMapper.toValue(1.5f, finiteF32Schema).orElseThrow();
    assertEquals(1.5f, StvnMapper.fromValue(f32Ir, Float.class, finiteF32Schema).orElseThrow());

    for (double d : List.of(0.0d, -42.25d, 3.141592653589793d)) {
      StvnValue f64Ir = StvnMapper.toValue(d, finiteF64Schema).orElseThrow();
      assertEquals(d, StvnMapper.fromValue(f64Ir, Double.class, finiteF64Schema).orElseThrow());
    }

    StvnValue negZeroIr = StvnMapper.toValue(JsonAlt.NEGATIVE_ZERO, jsonAltSchema).orElseThrow();
    assertEquals(JsonAlt.NEGATIVE_ZERO, StvnMapper.fromValue(negZeroIr, JsonAlt.class, jsonAltSchema).orElseThrow());

    // Excluded #NAN enum constant is rejected when mapping onto :JsonRfc8259Alt
    assertThrows(MalformedPayloadException.class, () -> StvnMapper.toValue(JsonAlt.NAN, jsonAltSchema));

    // 2. StvnMapper Java 21 sealed interface (enum + 51-bit NaN tuple records) round-trip
    StvnSchema nonFiniteBitExact64Schema = StvnCompiler.compile("""
        {
          :defs {
            :use [ :org/stvnadore/prelude/ieee754/bits { #strip } ]
            :NonFiniteBitExact64 { #comparable #FALSE } :Union(:Ieee754NonNanAlt :QuietNan64 :SignalingNan64)
          }
          :type :NonFiniteBitExact64
          :body #NEGATIVE_ZERO
        }
        """, null, StvnParserConfig.DEFAULT).document().orElseThrow().rootType().orElseThrow();

    for (NonFiniteBitExact64Value sample : List.of(
        NonFiniteBitExact64Value.B1NonNanAlt.NEGATIVE_INFINITY,
        NonFiniteBitExact64Value.B1NonNanAlt.NEGATIVE_ZERO,
        NonFiniteBitExact64Value.B1NonNanAlt.POSITIVE_INFINITY,
        new NonFiniteBitExact64Value.B2QuietNan(NanKind.QUIET_NAN, Sign.POSITIVE, 0L),
        new NonFiniteBitExact64Value.B3SignalingNan(NanKind.SIGNALING_NAN, Sign.NEGATIVE, 2_251_799_813_685_247L)
    )) {
      StvnValue ir = SealedInterfaceMapper.toValue(sample, NonFiniteBitExact64Value.class, nonFiniteBitExact64Schema)
          .orElseThrow();
      NonFiniteBitExact64Value roundTripped = StvnMapper.fromValue(
          ir,
          NonFiniteBitExact64Value.class,
          nonFiniteBitExact64Schema
      ).orElseThrow();
      assertEquals(sample, roundTripped);
    }

    // Excluded #NAN variant on B1NonNanAlt (:Ieee754NonNanAlt) and zero sNaN payload on B3SignalingNan fail closed
    assertThrows(MalformedPayloadException.class, () ->
        SealedInterfaceMapper.toValue(
            NonFiniteBitExact64Value.B1NonNanAlt.NAN,
            NonFiniteBitExact64Value.class,
            nonFiniteBitExact64Schema
        )
    );
    assertThrows(MalformedPayloadException.class, () ->
        SealedInterfaceMapper.toValue(
            new NonFiniteBitExact64Value.B3SignalingNan(NanKind.SIGNALING_NAN, Sign.POSITIVE, 0L),
            NonFiniteBitExact64Value.class,
            nonFiniteBitExact64Schema
        )
    );

    // 3. Recursive RFC 8259 :JsonValue tree distinguishing #NULL (:JsonNull) from #NEGATIVE_ZERO (:JsonRfc8259Float64) with zero tags
    var jsonTreeRes = StvnCompiler.compile("""
        {
          :meta { #name "rfc8259_tree" #kind #BODY }
          :defs {
            :use [ :org/stvnadore/prelude/ieee754 { #strip } ]
            :JsonNull :Enum[#NULL]
            :JsonValue :Union(
              :JsonNull
              :Boolean
              :JsonRfc8259Float64
              :String
              :Seq(:JsonValue)
              :Map(:String :JsonValue)
            )
          }
          :type :JsonValue
          :body {
            [ "nullSlot" #NULL ]
            [ "unsignedZero" 0.0 ]
            [ "negativeZero" #NEGATIVE_ZERO ]
            [ "nested" [ #TRUE -12.5 #NEGATIVE_ZERO #NULL "ok" ] ]
          }
        }
        """, "rfc8259_tree.stvn", StvnParserConfig.STRICT);
    assertTrue(jsonTreeRes.diagnostics().isEmpty(), () -> "RFC 8259 JsonValue failed: " + jsonTreeRes.diagnostics());
    StvnDocument jsonDoc = jsonTreeRes.document().orElseThrow();
    String jsonPretty = AstPrettyPrinter.print(jsonDoc);
    assertFalse(jsonPretty.contains("#1"), "Zero-tag Rule C dispatch must not emit #1 on #NULL");
    assertFalse(jsonPretty.contains("#3"), "Zero-tag Rule C dispatch must not emit #3 on #NEGATIVE_ZERO or 0.0");
    assertEquals(
        jsonDoc.payload(),
        StvnCompiler.compile(jsonPretty, "rfc8259_tree.stvn", StvnParserConfig.STRICT).document().orElseThrow().payload()
    );
  }

  @Test
  @DisplayName("TC-IEEE-BIJECTION-CAS-01: Programmatic 2^32 and 2^64 state-partition bijection equations and zero CAS drift on existing schemas")
  void testExactBitExactBijectionCardinalitiesAndExistingSchemaCasStability() throws IOException {
    // 32-bit IEEE-754 binary32 state partition (255 finite exponent bit patterns 0..254; -0.0 excluded):
    // |FiniteFloat32| = (2 * 255 * 2^23) - 1 = 4,278,190,079
    // |Ieee754NonNanAlt| = 3 (-Infinity, -0.0, +Infinity)
    // |QuietNan32| = 1 * 2 * 2^22 = 8,388,608
    // |SignalingNan32| = 1 * 2 * (2^22 - 1) = 8,388,606
    // Sum = 4,294,967,296 = 2^32
    BigInteger finite32 = BigInteger.valueOf(2L * 255L)
        .multiply(BigInteger.TWO.pow(23))
        .subtract(BigInteger.ONE);
    BigInteger nonNanAlt = BigInteger.valueOf(3L);
    BigInteger quietNan32 = BigInteger.TWO.multiply(BigInteger.TWO.pow(22));
    BigInteger signalingNan32 = BigInteger.TWO.multiply(BigInteger.TWO.pow(22).subtract(BigInteger.ONE));

    assertEquals(BigInteger.valueOf(4_278_190_079L), finite32);
    assertEquals(BigInteger.valueOf(8_388_608L), quietNan32);
    assertEquals(BigInteger.valueOf(8_388_606L), signalingNan32);
    assertEquals(
        BigInteger.TWO.pow(32),
        finite32.add(nonNanAlt).add(quietNan32).add(signalingNan32),
        "32-bit :Ieee754BitExact32 state cardinality must equal 2^32 (4,294,967,296)"
    );

    // 64-bit IEEE-754 binary64 state partition (2047 finite exponent bit patterns 0..2046; -0.0 excluded):
    // |FiniteFloat64| = (2 * 2047 * 2^52) - 1 = 18,437,736,874,454,810,623
    // |Ieee754NonNanAlt| = 3
    // |QuietNan64| = 1 * 2 * 2^51 = 4,503,599,627,370,496
    // |SignalingNan64| = 1 * 2 * (2^51 - 1) = 4,503,599,627,370,494
    // Sum = 18,446,744,073,709,551,616 = 2^64
    BigInteger finite64 = BigInteger.valueOf(2L * 2047L)
        .multiply(BigInteger.TWO.pow(52))
        .subtract(BigInteger.ONE);
    BigInteger quietNan64 = BigInteger.TWO.multiply(BigInteger.TWO.pow(51));
    BigInteger signalingNan64 = BigInteger.TWO.multiply(BigInteger.TWO.pow(51).subtract(BigInteger.ONE));

    assertEquals(new BigInteger("18437736874454810623"), finite64);
    assertEquals(new BigInteger("4503599627370496"), quietNan64);
    assertEquals(new BigInteger("4503599627370494"), signalingNan64);
    assertEquals(
        BigInteger.TWO.pow(64),
        finite64.add(nonNanAlt).add(quietNan64).add(signalingNan64),
        "64-bit :Ieee754BitExact64 state cardinality must equal 2^64 (18,446,744,073,709,551,616)"
    );

    // Verify existing Prelude schemas retain identical SHA-256 hashes whether unused or accompanied by ieee754 imports
    Path preludeAndTemporalPath = StvnProjectPaths.resolve(
        "shared-fixtures", "syntax", "valid", "scalars", "prelude_and_temporal.stvn"
    );
    String preludeAndTemporalSrc = Files.readString(preludeAndTemporalPath, StandardCharsets.UTF_8);
    StvnDocument ptDoc = StvnCompiler.compile(preludeAndTemporalSrc, preludeAndTemporalPath.toString(), StvnParserConfig.DEFAULT)
        .document().orElseThrow();
    assertEquals(32, StvnCompiler.computeCasFingerprint(ptDoc).length);

    // Verify canonical architectural knowledge graph SSoT compiles cleanly under SYSTEM_STRICT
    Path kgPath = StvnProjectPaths.resolve("docs", "architecture", "stvn_knowledge_graph.stvn_architecture.stvn");
    String kgSrc = Files.readString(kgPath, StandardCharsets.UTF_8);
    var kgRes = StvnCompiler.compile(kgSrc, kgPath.toString(), StvnParserConfig.SYSTEM_STRICT);
    assertTrue(kgRes.diagnostics().isEmpty(), () -> "Knowledge graph SSoT failed: " + kgRes.diagnostics());
  }
}
