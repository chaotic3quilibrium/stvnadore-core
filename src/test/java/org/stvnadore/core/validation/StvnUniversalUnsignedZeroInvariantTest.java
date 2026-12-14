package org.stvnadore.core.validation;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.stvnadore.core.StvnCompiler;
import org.stvnadore.core.StvnDiagnostic;
import org.stvnadore.core.StvnParserConfig;
import org.stvnadore.core.StvnSourceOffsets;
import org.stvnadore.core.StvnVocabulary;
import org.stvnadore.core.binary.SchemaIdentityStrategy;
import org.stvnadore.core.binary.StvnBinaryDecoder;
import org.stvnadore.core.binary.StvnBinaryEncoder;
import org.stvnadore.core.binary.exceptions.StvnCorruptedBitPatternException;
import org.stvnadore.core.binary.readers.StvnMapReader;
import org.stvnadore.core.binary.readers.StvnSeqReader;
import org.stvnadore.core.binary.readers.StvnTupleReader;
import org.stvnadore.core.ir.StvnDocument;
import org.stvnadore.core.ir.StvnSchema;
import org.stvnadore.core.ir.StvnValue;
import org.stvnadore.core.mapper.StvnMapper;

import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end verification suite for the Universal Unsigned Zero &amp; Finite Numeric Domain Invariant
 * across {@code :Float} ({@code #size 32}, default 64-bit, {@code #exact}), {@code :Int},
 * {@code :TimeEpoch}, Pass 2 metadata facets, {@code #CONST} definitions, Pass 3 containers and
 * explicit/implicit sums, {@link StvnMapper}, {@link StvnBinaryEncoder}, {@link StvnBinaryDecoder},
 * and zero-copy flyweight readers.
 *
 * @since 2.0.1
 */
@NullMarked
class StvnUniversalUnsignedZeroInvariantTest {

  public record FloatCarrier(double f64, float f32, BigDecimal exact) {}

  @Test
  @DisplayName("TC-UUZ-01: :Float lexical negative zero (-0.0, -0.00, -0.0e5) and Guard 1 integer-token '-0' on float bounds fail closed with E009 and Case B PoisonedSchema isolation")
  void testFloatLexicalNegativeZeroAndGuard1IntegerNegativeZeroOnFloatFacet() {
    String src = """
        {
          :defs {
            :F32 { #size 32 } :Float
            :Exact { #exact } :Float
            :BadFloatIntZero { #minIncl -0 } :Float
            :BadFloatHexZero { #exact #maxExcl -0x0 } :Float
            :BadFloatDecZero { #size 32 #minExcl -0.0e0 } :Float
          }
          :type :Tuple( :BadFloatIntZero :BadFloatHexZero :BadFloatDecZero :F32 :Float :Exact )
          :body ( 1.0 1.0 1.0 -0.0 -0.000000 -0.00 )
        }
        """;
    var res = StvnCompiler.compileToResult(src, "uuz01.stvn", StvnParserConfig.DEFAULT);
    assertTrue(res.hasErrors());
    List<StvnDiagnostic> errors = res.diagnostics();
    assertEquals(6, errors.size(), () -> "Expected 3 Pass 2 facet E009 + 3 Pass 3 body E009 with 0 cascades: " + errors);
    for (StvnDiagnostic d : errors) {
      assertEquals("E009", d.canonicalCode().orElse(""));
      assertEquals(DiagnosticBag.ERR_INVALID_NUMERIC_LITERAL, d.symbolicId().orElse(""));
    }

    // Verify container cardinality M == N (6 elements) preserved via StvnErrorValue
    StvnDocument doc = res.document().orElseThrow();
    StvnValue.StvnTuple rootTuple = (StvnValue.StvnTuple) doc.payload().orElseThrow();
    assertEquals(6, rootTuple.elements().size());
  }

  @Test
  @DisplayName("TC-UUZ-02: Continuous :Float pure-BigDecimal IEEE-754 roundTiesToEven subnormal zero-tie boundaries (2^-150 on 32-bit, 2^-1075 on 64-bit) and #CONST narrowing")
  void testContinuousFloatSubnormalZeroTieBoundariesAndConstAdaptation() {
    // 1. Smallest representable 17-digit IEEE-754 subnormals pass cleanly and encode to non-zero wire bits (0x80000001 / 0x8000000000000001L)
    String validSubnormals = """
        {
          :defs {
            :F32 { #size 32 } :Float
          }
          :type :Tuple( :F32 :F32 :Float :Float )
          :body (
            -1.401298464324817e-45
            1.401298464324817e-45
            -4.9406564584124654e-324
            4.9406564584124654e-324
          )
        }
        """;
    var validRes = StvnCompiler.compileToResult(validSubnormals, "uuz02_valid.stvn", StvnParserConfig.DEFAULT);
    assertFalse(validRes.hasErrors(), () -> "Valid smallest subnormals must compile cleanly: " + validRes.diagnostics());

    StvnDocument validDoc = validRes.document().orElseThrow();
    StvnValue validPayload = validDoc.payload().orElseThrow();
    ByteBuffer wire = new StvnBinaryEncoder(true, new SchemaIdentityStrategy.UniversalDefault(), false).encode(validPayload);
    var root = StvnBinaryDecoder.openStrict(wire, new SchemaIdentityStrategy.UniversalDefault());
    StvnTupleReader reader = StvnBinaryDecoder.readRootTuple(root, Optional.of(validPayload.schema()));
    assertEquals(-Float.MIN_VALUE, reader.getFloat32(0));
    assertEquals(Float.MIN_VALUE, reader.getFloat32(1));
    assertEquals(-Double.MIN_VALUE, reader.getFloat64(2));
    assertEquals(Double.MIN_VALUE, reader.getFloat64(3));

    // 2. Unbranded 64-bit #CONST (-1.0e-50) adapted into unbranded { #size 32 } :Float inside :Option fails closed with E009
    String constNarrowUnderflow = """
        {
          :defs {
            #TINY_64 :Float -1.0e-50
          }
          :type :Option( { #size 32 } :Float )
          :body #TINY_64
        }
        """;
    var narrowRes = StvnCompiler.compileToResult(constNarrowUnderflow, "uuz02_narrow.stvn", StvnParserConfig.DEFAULT);
    assertTrue(narrowRes.hasErrors());
    assertEquals(1, narrowRes.diagnostics().size());
    StvnDiagnostic narrowDiag = narrowRes.diagnostics().get(0);
    assertEquals("E009", narrowDiag.canonicalCode().orElse(""));
    assertEquals(DiagnosticBag.ERR_INVALID_NUMERIC_LITERAL, narrowDiag.symbolicId().orElse(""));
    StvnSourceOffsets offsets = StvnSourceOffsets.fromSource(constNarrowUnderflow);
    assertEquals("#TINY_64", offsets.substringByCodePoints(narrowDiag.startOffset(), narrowDiag.endOffset()));
  }

  @Test
  @DisplayName("TC-UUZ-03: Guard 2 — :Either(:Float :F32) untagged '-1.0e-50' preserves Rule E E023 (Left branch match), whereas untagged '-0.0' emits E009")
  void testGuard2EitherLeftBranchE023PrecedenceVsUniversalNegativeZeroE009() {
    // -1.0e-50 underflows Right (:F32) to -0.0f, but succeeds on Left (64-bit :Float) -> MUST emit E023!
    String eitherLeftMatch = """
        {
          :defs {
            :F32 { #size 32 } :Float
          }
          :type :Either( :Float :F32 )
          :body -1.0e-50
        }
        """;
    var leftRes = StvnCompiler.compileToResult(eitherLeftMatch, "uuz03_e023.stvn", StvnParserConfig.DEFAULT);
    assertTrue(leftRes.hasErrors());
    assertEquals(1, leftRes.diagnostics().size(), () -> "Expected single E023 diagnostic: " + leftRes.diagnostics());
    assertEquals("E023", leftRes.diagnostics().get(0).canonicalCode().orElse(""));
    assertEquals(DiagnosticBag.ERR_EITHER_LEFT_MISSING_TAG, leftRes.diagnostics().get(0).symbolicId().orElse(""));

    // -0.0 fails BOTH Right (:F32) and Left (:Float) -> MUST emit E009 (ERR_INVALID_NUMERIC_LITERAL)!
    String eitherBothInvalid = """
        {
          :defs {
            :F32 { #size 32 } :Float
          }
          :type :Either( :Float :F32 )
          :body -0.0
        }
        """;
    var negZeroRes = StvnCompiler.compileToResult(eitherBothInvalid, "uuz03_e009.stvn", StvnParserConfig.DEFAULT);
    assertTrue(negZeroRes.hasErrors());
    assertEquals(1, negZeroRes.diagnostics().size(), () -> "Expected single E009 diagnostic: " + negZeroRes.diagnostics());
    assertEquals("E009", negZeroRes.diagnostics().get(0).canonicalCode().orElse(""));
    assertEquals(DiagnosticBag.ERR_INVALID_NUMERIC_LITERAL, negZeroRes.diagnostics().get(0).symbolicId().orElse(""));
  }

  @Test
  @DisplayName("TC-UUZ-04: Guard 3 — { #exact } :Float preserves BigDecimal scale on '0.00' vs '0.0' across binary round-trips and normalizes [0.0 0.00] duplicates in :Set/:Map")
  void testGuard3ExactFloatZeroScaleRoundTripAndSetMapDuplicateNormalization() {
    String exactScaleDoc = """
        {
          :defs {
            :Money { #exact #maxSize 10 #minIncl 0.00 #maxExcl 1000.00 } :Float
          }
          :type :Tuple( :Money :Money )
          :body ( 0.0 0.00 )
        }
        """;
    StvnDocument origDoc = StvnCompiler.compile(exactScaleDoc, "uuz04_scale.stvn", StvnParserConfig.DEFAULT).orElseThrow();
    StvnValue origPayload = origDoc.payload().orElseThrow();

    ByteBuffer encoded = new StvnBinaryEncoder(true, new SchemaIdentityStrategy.UniversalDefault(), true).encode(origPayload);
    var root = StvnBinaryDecoder.openStrict(encoded.duplicate(), new SchemaIdentityStrategy.UniversalDefault());
    StvnValue decodedPayload = StvnBinaryDecoder.unpack(root, Optional.of(origPayload.schema()));

    assertEquals(origPayload, decodedPayload, "Exact BigDecimal scale on 0.0 (scale=1) and 0.00 (scale=2) must round-trip 1:1");
    StvnTupleReader tupleReader = StvnBinaryDecoder.readRootTuple(root, Optional.of(origPayload.schema()));
    assertEquals(1, tupleReader.getFloatExact(0).scale());
    assertEquals(2, tupleReader.getFloatExact(1).scale());

    // [ 0.0 0.00 ] in { #equatable #TRUE } :Float :Set emits E017 DUPLICATE_SET_ELEMENT on 0.00
    String dupZeroSet = """
        {
          :defs {
            :EqFloat { #equatable #TRUE } :Float
          }
          :type :Set( :EqFloat )
          :body [ 0.0 0.00 ]
        }
        """;
    var dupRes = StvnCompiler.compileToResult(dupZeroSet, "uuz04_dup.stvn", StvnParserConfig.DEFAULT);
    assertTrue(dupRes.hasErrors());
    assertEquals(1, dupRes.diagnostics().size());
    assertEquals("E017", dupRes.diagnostics().get(0).canonicalCode().orElse(""));

    // [ -0.0 0.0 ] in :Set(:EqFloat) emits 1 E009 on -0.0 and 0 E017 duplicate cascades on 0.0
    String negZeroSet = """
        {
          :defs {
            :EqFloat { #equatable #TRUE } :Float
          }
          :type :Set( :EqFloat )
          :body [ -0.0 0.0 ]
        }
        """;
    var negSetRes = StvnCompiler.compileToResult(negZeroSet, "uuz04_negset.stvn", StvnParserConfig.DEFAULT);
    assertTrue(negSetRes.hasErrors());
    assertEquals(1, negSetRes.diagnostics().size(), () -> "Expected strictly 1 E009 with 0 E017 cascade: " + negSetRes.diagnostics());
    assertEquals("E009", negSetRes.diagnostics().get(0).canonicalCode().orElse(""));
  }

  @Test
  @DisplayName("TC-UUZ-05: Astral UTF-8 USV coordinate pinning on :Int, :TimeEpoch, and :Float negative-zero diagnostics")
  void testAstralUsvCoordinatePinningAcrossNumericDomains() {
    String astralSrc = "{\n  // 🔬🚀\n  :defs {\n    :Ep { #ms } :TimeEpoch\n  }\n  :type :Tuple( :Int :Ep :Float )\n  :body ( -0x0 -0b0 -0.00 )\n}\n";
    var res = StvnCompiler.compileToResult(astralSrc, "uuz05_astral.stvn", StvnParserConfig.DEFAULT);
    assertTrue(res.hasErrors());
    assertEquals(3, res.diagnostics().size());

    StvnSourceOffsets offsets = StvnSourceOffsets.fromSource(astralSrc);
    assertEquals("-0x0", offsets.substringByCodePoints(res.diagnostics().get(0).startOffset(), res.diagnostics().get(0).endOffset()));
    assertEquals("-0b0", offsets.substringByCodePoints(res.diagnostics().get(1).startOffset(), res.diagnostics().get(1).endOffset()));
    assertEquals("-0.00", offsets.substringByCodePoints(res.diagnostics().get(2).startOffset(), res.diagnostics().get(2).endOffset()));
  }

  @Test
  @DisplayName("TC-UUZ-06: StvnMapper fails closed on Java -0.0f, -0.0d, NaN, +/-Infinity, and continuous BigDecimal subnormal zero-ties")
  void testStvnMapperFailClosedOnNegativeZeroNonFiniteAndSubnormalZeroTies() {
    StvnSchema carrierSchema = StvnCompiler.compilePayload("""
        {
          :defs {
            :F32 { #size 32 } :Float
            :Exact { #exact } :Float
            :Carrier :Map( :String :Union( :Float :F32 :Exact ) )
          }
          :type :Tuple( :Float :F32 :Exact )
          :body ( 0.0 0.0 0.0 )
        }
        """).orElseThrow().schema();
    StvnSchema.TupleSchema tup = (StvnSchema.TupleSchema) carrierSchema;
    StvnSchema f64Schema = tup.fieldSchemas().get(0);
    StvnSchema f32Schema = tup.fieldSchemas().get(1);
    StvnSchema exactSchema = tup.fieldSchemas().get(2);

    // Java Double / Float negative zero and non-finite sentinels
    for (double badD : new double[] { -0.0d, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY }) {
      assertThrows(MalformedPayloadException.class, () -> StvnMapper.toValue(badD, f64Schema));
    }
    for (float badF : new float[] { -0.0f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY }) {
      assertThrows(MalformedPayloadException.class, () -> StvnMapper.toValue(badF, f32Schema));
    }

    // Continuous BigDecimal zero-tie underflow rejected on IEEE_32 and IEEE_64, accepted on EXACT_DECIMAL
    assertThrows(MalformedPayloadException.class,
        () -> StvnMapper.toValue(StvnVocabulary.FLOAT32_SUBNORMAL_ZERO_TIE.negate(), f32Schema));
    assertThrows(MalformedPayloadException.class,
        () -> StvnMapper.toValue(StvnVocabulary.FLOAT32_SUBNORMAL_ZERO_TIE, f32Schema));
    assertThrows(MalformedPayloadException.class,
        () -> StvnMapper.toValue(StvnVocabulary.FLOAT64_SUBNORMAL_ZERO_TIE.negate(), f64Schema));
    assertThrows(MalformedPayloadException.class,
        () -> StvnMapper.toValue(StvnVocabulary.FLOAT64_SUBNORMAL_ZERO_TIE, f64Schema));
    assertTrue(StvnMapper.toValue(new BigDecimal("-1.0e-400"), exactSchema).isPresent());

    // Canonical unsigned +0.0d and +0.0f round-trip cleanly
    StvnValue zero64 = StvnMapper.toValue(0.0d, f64Schema).orElseThrow();
    StvnValue zero32 = StvnMapper.toValue(0.0f, f32Schema).orElseThrow();
    double out64 = StvnMapper.fromValue(zero64, Double.class, f64Schema).orElseThrow();
    float out32 = StvnMapper.fromValue(zero32, Float.class, f32Schema).orElseThrow();
    assertEquals(0L, Double.doubleToRawLongBits(out64));
    assertEquals(0, Float.floatToRawIntBits(out32));
  }

  @Test
  @DisplayName("TC-UUZ-07: Zero-copy StvnSeqReader, StvnMapReader, and StvnTupleReader getFloatExact reject forged -0.0f, -0.0d, and outlined '-0.0'")
  void testZeroCopySeqMapAndExactFlyweightReadersRejectNegativeZero() {
    var encoder = new StvnBinaryEncoder(true, new SchemaIdentityStrategy.UniversalDefault(), false);

    // 1. StvnSeqReader getFloat32 with forged 0x8000_0000 (-0.0f)
    StvnValue validSeq = StvnCompiler.compilePayload(
        "{ :defs { :F32 { #size 32 } :Float } :type :Seq( :F32 ) :body [ 0.0 ] }"
    ).orElseThrow();
    ByteBuffer seqBuf = encoder.encode(validSeq);
    byte[] seqRaw = new byte[seqBuf.remaining()];
    seqBuf.get(seqRaw);
    seqRaw[seqRaw.length - 1] = (byte) 0x80; // Little-Endian MSB of 0x80000000
    var seqRoot = StvnBinaryDecoder.openStrict(ByteBuffer.wrap(seqRaw), new SchemaIdentityStrategy.UniversalDefault());
    StvnSeqReader seqReader = StvnBinaryDecoder.readRootSeq(seqRoot, Optional.of(validSeq.schema()));
    assertThrows(StvnCorruptedBitPatternException.class, () -> seqReader.getFloat32(0));

    // 2. StvnMapReader keys & values getFloat64 with forged 0x8000_0000_0000_0000L (-0.0d)
    StvnValue validMap = StvnCompiler.compilePayload(
        "{ :defs { :EqF { #equatable #TRUE } :Float } :type :Map( :EqF :Float ) :body { [ 1.0 0.0 ] } }"
    ).orElseThrow();
    ByteBuffer mapBuf = encoder.encode(validMap);
    byte[] mapRaw = new byte[mapBuf.remaining()];
    mapBuf.get(mapRaw);
    mapRaw[mapRaw.length - 1] = (byte) 0x80; // Little-Endian MSB of value 0.0d -> -0.0d
    var mapRoot = StvnBinaryDecoder.openStrict(ByteBuffer.wrap(mapRaw), new SchemaIdentityStrategy.UniversalDefault());
    StvnMapReader mapReader = StvnBinaryDecoder.readRootMap(mapRoot, Optional.of(validMap.schema()));
    assertEquals(1.0d, mapReader.keys.getFloat64(0));
    assertThrows(StvnCorruptedBitPatternException.class, () -> mapReader.values.getFloat64(0));

    // 3. StvnTupleReader getFloatExact with forged outlined "-0.0" (4 ASCII bytes replacing "1.25")
    StvnValue validExactTuple = StvnCompiler.compilePayload(
        "{ :defs { :Ex { #exact } :Float } :type :Tuple( :Ex ) :body ( 1.25 ) }"
    ).orElseThrow();
    ByteBuffer exactBuf = encoder.encode(validExactTuple);
    byte[] exactRaw = new byte[exactBuf.remaining()];
    exactBuf.get(exactRaw);
    byte[] targetAscii = "1.25".getBytes(StandardCharsets.UTF_8);
    byte[] forgedAscii = "-0.0".getBytes(StandardCharsets.UTF_8);
    int foundIdx = -1;
    for (int i = 0; i <= exactRaw.length - targetAscii.length; i++) {
      if (exactRaw[i] == targetAscii[0]
          && exactRaw[i + 1] == targetAscii[1]
          && exactRaw[i + 2] == targetAscii[2]
          && exactRaw[i + 3] == targetAscii[3]) {
        foundIdx = i;
        break;
      }
    }
    assertTrue(foundIdx >= 0, "Expected outlined '1.25' ASCII payload in binary frame");
    System.arraycopy(forgedAscii, 0, exactRaw, foundIdx, forgedAscii.length);
    var exactRoot = StvnBinaryDecoder.openStrict(ByteBuffer.wrap(exactRaw), new SchemaIdentityStrategy.UniversalDefault());
    assertThrows(StvnCorruptedBitPatternException.class,
        () -> StvnBinaryDecoder.unpack(exactRoot, Optional.of(validExactTuple.schema())));
    StvnTupleReader exactReader = StvnBinaryDecoder.readRootTuple(exactRoot, Optional.of(validExactTuple.schema()));
    assertThrows(StvnCorruptedBitPatternException.class, () -> exactReader.getFloatExact(0));
  }
}
