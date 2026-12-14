package org.stvnadore.core.ir;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.stvnadore.core.StvnVocabulary;
import org.stvnadore.core.ir.StvnSchema.FloatRepresentation;
import org.stvnadore.core.lowering.StvnLiteralParser;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/**
 * Unit tests for {@link StvnLiteralParser} validating tripartite temporal parsing and pattern matching.
 *
 * @since 1.0.0
 */
@NullMarked
class StvnLiteralParserTest {

  @Test
  void testParseDateTimeOffsetValid() {
    var parsed = StvnLiteralParser.parseDateTimeOffset("\"2026-03-15T08:00:00-05:00\"");
    Assertions.assertEquals(OffsetDateTime.parse("2026-03-15T08:00:00-05:00"), parsed.value());
    Assertions.assertEquals("2026-03-15T08:00:00-05:00", parsed.rawText());

    var parsedUtc = StvnLiteralParser.parseDateTimeOffset("\"2026-03-15T13:00:00Z\"");
    Assertions.assertEquals(OffsetDateTime.parse("2026-03-15T13:00:00Z"), parsedUtc.value());
    Assertions.assertEquals("2026-03-15T13:00:00Z", parsedUtc.rawText());
  }

  @Test
  void testParseDateTimeOffsetInvalid() {
    // Rejects bracketed zone
    Assertions.assertThrows(IllegalArgumentException.class, () -> {
      StvnLiteralParser.parseDateTimeOffset("\"2026-03-15T08:00:00-05:00[America/Chicago]\"");
    });

    // Rejects non-ISO format
    Assertions.assertThrows(IllegalArgumentException.class, () -> {
      StvnLiteralParser.parseDateTimeOffset("\"2026/03/15 08:00:00\"");
    });

    // Rejects unquoted
    Assertions.assertThrows(IllegalArgumentException.class, () -> {
      StvnLiteralParser.parseDateTimeOffset("2026-03-15T08:00:00-05:00");
    });
  }

  @Test
  void testParseDateTimeZonedValid() {
    var parsed = StvnLiteralParser.parseDateTimeZoned("\"2026-03-15T08:00:00[America/Chicago]\"");
    Assertions.assertEquals(LocalDateTime.parse("2026-03-15T08:00:00"), parsed.localDateTime());
    Assertions.assertEquals(ZoneId.of("America/Chicago"), parsed.zoneId());
    Assertions.assertEquals("2026-03-15T08:00:00[America/Chicago]", parsed.rawText());

    var parsedLondon = StvnLiteralParser.parseDateTimeZoned("\"2026-08-18T18:30:00[Europe/London]\"");
    Assertions.assertEquals(LocalDateTime.parse("2026-08-18T18:30:00"), parsedLondon.localDateTime());
    Assertions.assertEquals(ZoneId.of("Europe/London"), parsedLondon.zoneId());
  }

  @Test
  void testParseDateTimeZonedInvalid() {
    // Rejects explicit numerical offset before bracketed zone
    Assertions.assertThrows(IllegalArgumentException.class, () -> {
      StvnLiteralParser.parseDateTimeZoned("\"2026-03-15T08:00:00-05:00[America/Chicago]\"");
    });

    // Rejects missing bracketed zone
    Assertions.assertThrows(IllegalArgumentException.class, () -> {
      StvnLiteralParser.parseDateTimeZoned("\"2026-03-15T08:00:00\"");
    });

    // Rejects invalid IANA zone syntax
    Assertions.assertThrows(Exception.class, () -> {
      StvnLiteralParser.parseDateTimeZoned("\"2026-03-15T08:00:00[Invalid/NonExistentZoneXYZ123]\"");
    });
  }

  @Test
  void testParseDateTimeAuditedValid() {
    var parsed = StvnLiteralParser.parseDateTimeAudited("\"2026-03-15T08:00:00-05:00[America/Chicago]\"");
    Assertions.assertEquals(OffsetDateTime.parse("2026-03-15T08:00:00-05:00"), parsed.offsetDateTime());
    Assertions.assertEquals(ZoneId.of("America/Chicago"), parsed.zoneId());
    Assertions.assertEquals("2026-03-15T08:00:00-05:00[America/Chicago]", parsed.rawText());

    var parsedUtc = StvnLiteralParser.parseDateTimeAudited("\"2026-03-15T13:00:00Z[UTC]\"");
    Assertions.assertEquals(OffsetDateTime.parse("2026-03-15T13:00:00Z"), parsedUtc.offsetDateTime());
    Assertions.assertEquals(ZoneId.of("UTC"), parsedUtc.zoneId());
  }

  @Test
  void testParseDateTimeAuditedInvalid() {
    // Rejects missing offset
    Assertions.assertThrows(IllegalArgumentException.class, () -> {
      StvnLiteralParser.parseDateTimeAudited("\"2026-03-15T08:00:00[America/Chicago]\"");
    });

    // Rejects missing zone
    Assertions.assertThrows(IllegalArgumentException.class, () -> {
      StvnLiteralParser.parseDateTimeAudited("\"2026-03-15T08:00:00-05:00\"");
    });
  }

  @Test
  void testFencedStringArrowProhibited() {
    String withArrow = "\"\"\"->[SQL]\nSELECT 1;\n[SQL]\"\"\"";
    var ex = Assertions.assertThrows(IllegalArgumentException.class,
        () -> StvnLiteralParser.parseStringNew(withArrow, true));
    Assertions.assertEquals("Rule STR-04 violation: Fenced string delimiter arrow '->' is prohibited", ex.getMessage());

    String withoutArrow = "\"\"\"[SQL]\nSELECT 1;\n[SQL]\"\"\"";
    var parsedWithout = StvnLiteralParser.parseStringNew(withoutArrow, true);
    Assertions.assertEquals(StvnLiteralParser.StringStyle.FENCED, parsedWithout.style());
    Assertions.assertEquals("SQL", parsedWithout.optionalFenceTag().orElseThrow());
    Assertions.assertEquals("SELECT 1;\n", parsedWithout.text());
  }

  @Test
  void testUnfencedBlockStringProhibited() {
    String untaggedBlock = "\"\"\"\nLine 1\nLine 2\n\"\"\"";
    var ex = Assertions.assertThrows(IllegalArgumentException.class,
        () -> StvnLiteralParser.parseStringNew(untaggedBlock, true));
    Assertions.assertEquals("Rule STR-04 violation: Unfenced block strings are prohibited; multi-line strings must use fenced syntax \"\"\"[TAG]", ex.getMessage());
  }

  @Test
  void testFencedStringTagLengthBoundaries() {
    String tag256 = "A".repeat(256);
    String input256 = "\"\"\"[" + tag256 + "]\ncontent\n[" + tag256 + "]\"\"\"";
    var parsed256 = StvnLiteralParser.parseStringNew(input256, true);
    Assertions.assertEquals(tag256, parsed256.optionalFenceTag().orElseThrow());

    String tag257 = "A".repeat(257);
    String input257 = "\"\"\"[" + tag257 + "]\ncontent\n[" + tag257 + "]\"\"\"";
    Assertions.assertThrows(IllegalArgumentException.class, () -> StvnLiteralParser.parseStringNew(input257, true));

    Assertions.assertThrows(IllegalArgumentException.class, () -> StvnLiteralParser.parseStringNew("\"\"\"[]\ncontent\n[]\"\"\"", true));
    Assertions.assertThrows(IllegalArgumentException.class, () -> StvnLiteralParser.parseStringNew("\"\"\"[ ]\ncontent\n[ ]\"\"\"", true));
    Assertions.assertThrows(IllegalArgumentException.class, () -> StvnLiteralParser.parseStringNew("\"\"\"[C++]\ncontent\n[C++]\"\"\"", true));
  }

  @Test
  void testIsNegativeZeroInteger() {
    // Decimal negative zero (single and multi-digit)
    Assertions.assertTrue(StvnLiteralParser.isNegativeZero("-0"));
    Assertions.assertTrue(StvnLiteralParser.isNegativeZero("-00"));
    Assertions.assertTrue(StvnLiteralParser.isNegativeZero("-0000"));
    Assertions.assertFalse(StvnLiteralParser.isNegativeZero("0"));
    Assertions.assertFalse(StvnLiteralParser.isNegativeZero("-1"));
    Assertions.assertFalse(StvnLiteralParser.isNegativeZero("1"));

    // Hexadecimal negative zero (case-insensitive & multi-digit)
    Assertions.assertTrue(StvnLiteralParser.isNegativeZero("-0x0"));
    Assertions.assertTrue(StvnLiteralParser.isNegativeZero("-0X0"));
    Assertions.assertTrue(StvnLiteralParser.isNegativeZero("-0x00"));
    Assertions.assertFalse(StvnLiteralParser.isNegativeZero("0x0"));
    Assertions.assertFalse(StvnLiteralParser.isNegativeZero("-0x1"));

    // Binary negative zero (case-insensitive & multi-digit)
    Assertions.assertTrue(StvnLiteralParser.isNegativeZero("-0b0"));
    Assertions.assertTrue(StvnLiteralParser.isNegativeZero("-0B0"));
    Assertions.assertTrue(StvnLiteralParser.isNegativeZero("-0b000"));
    Assertions.assertFalse(StvnLiteralParser.isNegativeZero("0b0"));
    Assertions.assertFalse(StvnLiteralParser.isNegativeZero("-0b1"));

    // Octal negative zero (case-insensitive & multi-digit)
    Assertions.assertTrue(StvnLiteralParser.isNegativeZero("-0o0"));
    Assertions.assertTrue(StvnLiteralParser.isNegativeZero("-0O0"));
    Assertions.assertFalse(StvnLiteralParser.isNegativeZero("0o0"));
    Assertions.assertFalse(StvnLiteralParser.isNegativeZero("-0o7"));

    // Floating-point values (not integer negative zero)
    Assertions.assertFalse(StvnLiteralParser.isNegativeZero("-0.0"));
    Assertions.assertFalse(StvnLiteralParser.isNegativeZero("0.0"));
  }

  @Test
  void testIsNegativeZeroFloatAndSubnormalZeroTieBoundaries() {
    Assertions.assertTrue(StvnLiteralParser.isNegativeZeroFloat("-0.0"));
    Assertions.assertTrue(StvnLiteralParser.isNegativeZeroFloat("-0.00"));
    Assertions.assertTrue(StvnLiteralParser.isNegativeZeroFloat("-0.000000"));
    Assertions.assertTrue(StvnLiteralParser.isNegativeZeroFloat("-0.0e0"));
    Assertions.assertTrue(StvnLiteralParser.isNegativeZeroFloat("-0.0e+10"));
    Assertions.assertTrue(StvnLiteralParser.isNegativeZeroFloat("-0.0E-9"));
    Assertions.assertFalse(StvnLiteralParser.isNegativeZeroFloat("0.0"));
    Assertions.assertFalse(StvnLiteralParser.isNegativeZeroFloat("0.00"));
    Assertions.assertFalse(StvnLiteralParser.isNegativeZeroFloat("-0.00000001"));
    Assertions.assertFalse(StvnLiteralParser.isNegativeZeroFloat(null));

    // IEEE-754 binary32 zero-tie threshold: 2^-150 underflows, 2^-149 (~1.401298464324817e-45) survives
    Assertions.assertFalse(StvnLiteralParser.isSubnormalUnderflowToZero(BigDecimal.ZERO, FloatRepresentation.IEEE_32));
    Assertions.assertTrue(StvnLiteralParser.isSubnormalUnderflowToZero(
        StvnVocabulary.FLOAT32_SUBNORMAL_ZERO_TIE.negate(), FloatRepresentation.IEEE_32));
    Assertions.assertTrue(StvnLiteralParser.isSubnormalUnderflowToZero(
        StvnVocabulary.FLOAT32_SUBNORMAL_ZERO_TIE, FloatRepresentation.IEEE_32));
    Assertions.assertFalse(StvnLiteralParser.isSubnormalUnderflowToZero(
        new BigDecimal("-1.401298464324817e-45"), FloatRepresentation.IEEE_32));
    Assertions.assertFalse(StvnLiteralParser.isSubnormalUnderflowToZero(
        new BigDecimal("1.401298464324817e-45"), FloatRepresentation.IEEE_32));

    // IEEE-754 binary64 zero-tie threshold: 2^-1075 underflows, 2^-1074 (~4.9406564584124654e-324) survives
    Assertions.assertFalse(StvnLiteralParser.isSubnormalUnderflowToZero(BigDecimal.ZERO, FloatRepresentation.IEEE_64));
    Assertions.assertTrue(StvnLiteralParser.isSubnormalUnderflowToZero(
        StvnVocabulary.FLOAT64_SUBNORMAL_ZERO_TIE.negate(), FloatRepresentation.IEEE_64));
    Assertions.assertTrue(StvnLiteralParser.isSubnormalUnderflowToZero(
        StvnVocabulary.FLOAT64_SUBNORMAL_ZERO_TIE, FloatRepresentation.IEEE_64));
    Assertions.assertFalse(StvnLiteralParser.isSubnormalUnderflowToZero(
        new BigDecimal("-4.9406564584124654e-324"), FloatRepresentation.IEEE_64));
    Assertions.assertFalse(StvnLiteralParser.isSubnormalUnderflowToZero(
        new BigDecimal("4.9406564584124654e-324"), FloatRepresentation.IEEE_64));

    // EXACT_DECIMAL never underflows
    Assertions.assertFalse(StvnLiteralParser.isSubnormalUnderflowToZero(
        new BigDecimal("-1.0e-5000"), FloatRepresentation.EXACT_DECIMAL));
  }
}
