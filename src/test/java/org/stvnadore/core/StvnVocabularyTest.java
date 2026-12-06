package org.stvnadore.core;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.stvnadore.core.utils.StvnProjectPaths;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.math.BigInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verification unit tests for {@link StvnVocabulary}.
 */
class StvnVocabularyTest {

  @Test
  @DisplayName("TC-VOCAB-01: Assert all 6 base scalar type constants match grammar tokens")
  void testBaseScalarTypeConstants() {
    assertEquals(":Boolean", StvnVocabulary.TYPE_BOOLEAN);
    assertEquals(":Int", StvnVocabulary.TYPE_INT);
    assertEquals(":Float", StvnVocabulary.TYPE_FLOAT);
    assertEquals(":String", StvnVocabulary.TYPE_STRING);
    assertEquals(":TimeEpoch", StvnVocabulary.TYPE_TIME_EPOCH);
    assertEquals(":DateTime", StvnVocabulary.TYPE_DATE_TIME);
  }

  @Test
  @SuppressWarnings("removal")
  @DisplayName("TC-VOCAB-02: Assert all collection and composite type constants match grammar tokens")
  void testCompositeTypeConstants() {
    assertEquals(":Seq", StvnVocabulary.TYPE_SEQ);
    assertEquals(":Set", StvnVocabulary.TYPE_SET);
    assertEquals(":Map", StvnVocabulary.TYPE_MAP);
    assertEquals(":Tuple", StvnVocabulary.TYPE_TUPLE);
    assertEquals(":Option", StvnVocabulary.TYPE_OPTION);
    assertEquals(":Either", StvnVocabulary.TYPE_EITHER);
    assertEquals(":Union", StvnVocabulary.TYPE_UNION);
    assertEquals(":Enum", StvnVocabulary.TYPE_ENUM);
    assertEquals(":MapEntry", StvnVocabulary.TYPE_MAP_ENTRY);
  }

  @Test
  @DisplayName("TC-VOCAB-03: Assert all 7 tiers of facet keywords and bare facet names match grammar tokens")
  void testFacetKeywordsAndNames() {
    // Tier 1: Flags & Modes
    assertEquals("#unsigned", StvnVocabulary.FACET_KW_UNSIGNED);
    assertEquals("unsigned", StvnVocabulary.FACET_NAME_UNSIGNED);
    assertEquals("#exact", StvnVocabulary.FACET_KW_EXACT);
    assertEquals("exact", StvnVocabulary.FACET_NAME_EXACT);
    assertEquals("#invertible", StvnVocabulary.FACET_KW_INVERTIBLE);
    assertEquals("invertible", StvnVocabulary.FACET_NAME_INVERTIBLE);
    assertEquals("#preserveIndent", StvnVocabulary.FACET_KW_PRESERVE_INDENT);
    assertEquals("preserveIndent", StvnVocabulary.FACET_NAME_PRESERVE_INDENT);
    assertEquals("#offset", StvnVocabulary.FACET_KW_OFFSET);
    assertEquals("offset", StvnVocabulary.FACET_NAME_OFFSET);
    assertEquals("#zoned", StvnVocabulary.FACET_KW_ZONED);
    assertEquals("zoned", StvnVocabulary.FACET_NAME_ZONED);
    assertEquals("#audited", StvnVocabulary.FACET_KW_AUDITED);
    assertEquals("audited", StvnVocabulary.FACET_NAME_AUDITED);
    assertEquals("#equatable", StvnVocabulary.FACET_KW_EQUATABLE);
    assertEquals("equatable", StvnVocabulary.FACET_NAME_EQUATABLE);
    assertEquals("#comparable", StvnVocabulary.FACET_KW_COMPARABLE);
    assertEquals("comparable", StvnVocabulary.FACET_NAME_COMPARABLE);

    // Tier 2: Temporal Scales
    assertEquals("#s", StvnVocabulary.FACET_KW_SCALE_S);
    assertEquals("#ms", StvnVocabulary.FACET_KW_SCALE_MS);
    assertEquals("#us", StvnVocabulary.FACET_KW_SCALE_US);
    assertEquals("#ns", StvnVocabulary.FACET_KW_SCALE_NS);
    assertEquals("s", StvnVocabulary.SCALE_S);
    assertEquals("ms", StvnVocabulary.SCALE_MS);
    assertEquals("us", StvnVocabulary.SCALE_US);
    assertEquals("ns", StvnVocabulary.SCALE_NS);
    assertEquals("scale", StvnVocabulary.FACET_NAME_SCALE);

    // Tier 3: Dimensions & Capacity
    assertEquals("#size", StvnVocabulary.FACET_KW_SIZE);
    assertEquals("size", StvnVocabulary.FACET_NAME_SIZE);
    assertEquals("#minSize", StvnVocabulary.FACET_KW_MIN_SIZE);
    assertEquals("minSize", StvnVocabulary.FACET_NAME_MIN_SIZE);
    assertEquals("#maxSize", StvnVocabulary.FACET_KW_MAX_SIZE);
    assertEquals("maxSize", StvnVocabulary.FACET_NAME_MAX_SIZE);

    // Tier 4: Value Intervals
    assertEquals("#minIncl", StvnVocabulary.FACET_KW_MIN_INCL);
    assertEquals("minIncl", StvnVocabulary.FACET_NAME_MIN_INCL);
    assertEquals("#minExcl", StvnVocabulary.FACET_KW_MIN_EXCL);
    assertEquals("minExcl", StvnVocabulary.FACET_NAME_MIN_EXCL);
    assertEquals("#maxExcl", StvnVocabulary.FACET_KW_MAX_EXCL);
    assertEquals("maxExcl", StvnVocabulary.FACET_NAME_MAX_EXCL);
    assertEquals("#maxIncl", StvnVocabulary.FACET_KW_MAX_INCL);
    assertEquals("maxIncl", StvnVocabulary.FACET_NAME_MAX_INCL);

    // Tier 5: Validation Patterns
    assertEquals("#regex", StvnVocabulary.FACET_KW_REGEX);
    assertEquals("regex", StvnVocabulary.FACET_NAME_REGEX);

    // Tier 6: Domain Subsets
    assertEquals("#filterIncl", StvnVocabulary.FACET_KW_FILTER_INCL);
    assertEquals("filterIncl", StvnVocabulary.FACET_NAME_FILTER_INCL);
    assertEquals("#filterExcl", StvnVocabulary.FACET_KW_FILTER_EXCL);
    assertEquals("filterExcl", StvnVocabulary.FACET_NAME_FILTER_EXCL);

    // Tier 7: Directives
    assertEquals("#strip", StvnVocabulary.FACET_KW_STRIP);
    assertEquals("strip", StvnVocabulary.FACET_NAME_STRIP);
  }

  @Test
  @DisplayName("TC-VOCAB-04: Assert all structural keywords and sum/bool value tokens match grammar tokens")
  void testStructuralKeywordsAndValueTokens() {
    assertEquals(":defs", StvnVocabulary.KEYWORD_DEFS);
    assertEquals(":type", StvnVocabulary.KEYWORD_TYPE);
    assertEquals(":body", StvnVocabulary.KEYWORD_BODY);
    assertEquals(":include", StvnVocabulary.KEYWORD_INCLUDE);
    assertEquals(":package", StvnVocabulary.KEYWORD_PACKAGE);
    assertEquals(":use", StvnVocabulary.KEYWORD_USE);

    assertEquals("#TRUE", StvnVocabulary.VAL_TRUE);
    assertEquals("#FALSE", StvnVocabulary.VAL_FALSE);
    assertEquals("#T", StvnVocabulary.VAL_TRUE_SHORT);
    assertEquals("#F", StvnVocabulary.VAL_FALSE_SHORT);

    assertEquals("#Some", StvnVocabulary.VAL_SOME);
    assertEquals("#None", StvnVocabulary.VAL_NONE);
    assertEquals("#S", StvnVocabulary.VAL_SOME_SHORT);
    assertEquals("#N", StvnVocabulary.VAL_NONE_SHORT);

    assertEquals("#Left", StvnVocabulary.VAL_LEFT);
    assertEquals("#Right", StvnVocabulary.VAL_RIGHT);
    assertEquals("#L", StvnVocabulary.VAL_LEFT_SHORT);
    assertEquals("#R", StvnVocabulary.VAL_RIGHT_SHORT);
  }

  @Test
  @DisplayName("TC-VOCAB-05: Verify non-instantiability of StvnVocabulary via reflection")
  void testNonInstantiable() throws NoSuchMethodException {
    Constructor<StvnVocabulary> constructor = StvnVocabulary.class.getDeclaredConstructor();
    assertTrue(Modifier.isPrivate(constructor.getModifiers()), "Constructor must be private");
    constructor.setAccessible(true);
    assertDoesNotThrow(() -> {
      StvnVocabulary instance = constructor.newInstance();
      assertNotNull(instance);
    });
  }

  @Test
  @DisplayName("TC-VOCAB-06: Assert IEEE-754 special floating-point literals")
  void testIeee754SpecialFloatLiterals() {
    assertEquals("NaN", StvnVocabulary.LITERAL_NAN);
    assertEquals("+Infinity", StvnVocabulary.LITERAL_POS_INFINITY);
    assertEquals("-Infinity", StvnVocabulary.LITERAL_NEG_INFINITY);
    assertEquals("-0.0", StvnVocabulary.LITERAL_NEG_ZERO);
  }

  @Test
  @DisplayName("TC-VOCAB-07: Assert exhaustive structural group delimiters")
  void testPunctuationAndGroupDelimiters() {
    assertEquals("{", StvnVocabulary.DELIM_OPEN_BRACE);
    assertEquals("}", StvnVocabulary.DELIM_CLOSE_BRACE);
    assertEquals("[", StvnVocabulary.DELIM_OPEN_BRACKET);
    assertEquals("]", StvnVocabulary.DELIM_CLOSE_BRACKET);
    assertEquals("(", StvnVocabulary.DELIM_OPEN_PAREN);
    assertEquals(")", StvnVocabulary.DELIM_CLOSE_PAREN);
    assertEquals(6, StvnVocabulary.STRUCTURAL_DELIMITERS.size());
    assertTrue(StvnVocabulary.STRUCTURAL_DELIMITERS.contains("{"));
    assertTrue(StvnVocabulary.STRUCTURAL_DELIMITERS.contains("}"));
    assertTrue(StvnVocabulary.STRUCTURAL_DELIMITERS.contains("["));
    assertTrue(StvnVocabulary.STRUCTURAL_DELIMITERS.contains("]"));
    assertTrue(StvnVocabulary.STRUCTURAL_DELIMITERS.contains("("));
    assertTrue(StvnVocabulary.STRUCTURAL_DELIMITERS.contains(")"));
    assertFalse(StvnVocabulary.STRUCTURAL_DELIMITERS.contains(":"), "Colons must never be classified as delimiters");
    assertFalse(StvnVocabulary.STRUCTURAL_DELIMITERS.contains("#"), "Hashes must never be classified as delimiters");
  }

  @Test
  @DisplayName("TC-VOCAB-08: Assert dual-track bound prefix sigils")
  void testDualTrackPrefixSigils() {
    assertEquals(":", StvnVocabulary.SIGIL_TYPIC);
    assertEquals("#", StvnVocabulary.SIGIL_VALUE);
    assertThrows(NoSuchFieldException.class, () -> StvnVocabulary.class.getField("DELIM_COLON"));
  }

  @Test
  @DisplayName("TC-VOCAB-09: Assert pre-baked canonical token sets immutability and membership")
  void testPreBakedCanonicalTokenSets() {
    // Boolean keywords
    assertEquals(4, StvnVocabulary.BOOLEAN_KEYWORDS.size());
    assertTrue(StvnVocabulary.BOOLEAN_KEYWORDS.contains("#TRUE"));
    assertTrue(StvnVocabulary.BOOLEAN_KEYWORDS.contains("#FALSE"));
    assertTrue(StvnVocabulary.BOOLEAN_KEYWORDS.contains("#T"));
    assertTrue(StvnVocabulary.BOOLEAN_KEYWORDS.contains("#F"));
    assertThrows(UnsupportedOperationException.class, () -> StvnVocabulary.BOOLEAN_KEYWORDS.add("#TEST"));

    // Option keywords
    assertEquals(4, StvnVocabulary.OPTION_KEYWORDS.size());
    assertTrue(StvnVocabulary.OPTION_KEYWORDS.contains("#Some"));
    assertTrue(StvnVocabulary.OPTION_KEYWORDS.contains("#None"));
    assertTrue(StvnVocabulary.OPTION_KEYWORDS.contains("#S"));
    assertTrue(StvnVocabulary.OPTION_KEYWORDS.contains("#N"));

    // Either keywords
    assertEquals(4, StvnVocabulary.EITHER_KEYWORDS.size());
    assertTrue(StvnVocabulary.EITHER_KEYWORDS.contains("#Left"));
    assertTrue(StvnVocabulary.EITHER_KEYWORDS.contains("#Right"));
    assertTrue(StvnVocabulary.EITHER_KEYWORDS.contains("#L"));
    assertTrue(StvnVocabulary.EITHER_KEYWORDS.contains("#R"));

    // Control keywords (combined)
    assertEquals(12, StvnVocabulary.CONTROL_KEYWORDS.size());
    assertTrue(StvnVocabulary.CONTROL_KEYWORDS.containsAll(StvnVocabulary.BOOLEAN_KEYWORDS));
    assertTrue(StvnVocabulary.CONTROL_KEYWORDS.containsAll(StvnVocabulary.OPTION_KEYWORDS));
    assertTrue(StvnVocabulary.CONTROL_KEYWORDS.containsAll(StvnVocabulary.EITHER_KEYWORDS));
  }

  @Test
  @DisplayName("TC-VOCAB-10: Automated Grep Sweep Quality Gate asserting zero hardcoded string literals")
  void testZeroHardcodedStringLiteralsQualityGate() throws java.io.IOException {
    java.nio.file.Path mainJava = StvnProjectPaths.resolve("src", "main", "java");
    assertTrue(java.nio.file.Files.isDirectory(mainJava), "src/main/java directory must exist: " + mainJava);

    java.util.regex.Pattern forbiddenLiterals = java.util.regex.Pattern.compile(
        "\"(:Int|:Float|:String|:Boolean|:TimeEpoch|:DateTime|:Seq|:Set|:Map|:Tuple|:Option|:Either|:Union|:Enum|:MapEntry|:meta|:defs|:type|:body|:include|:package|:use)\""
    );

    try (var stream = java.nio.file.Files.walk(mainJava)) {
      var violations = stream
          .filter(p -> p.toString().endsWith(".java"))
          .filter(p -> !p.endsWith("StvnVocabulary.java"))
          .flatMap(p -> {
            try {
              var lines = java.nio.file.Files.readAllLines(p);
              return java.util.stream.IntStream.range(0, lines.size())
                  .filter(idx -> {
                    String line = lines.get(idx).trim();
                    if (line.startsWith("//") || line.startsWith("*") || line.startsWith("/*")) {
                      return false;
                    }
                    return forbiddenLiterals.matcher(line).find();
                  })
                  .mapToObj(idx -> p + ":" + (idx + 1) + ": " + lines.get(idx).trim());
            } catch (Exception e) {
              throw new RuntimeException(e);
            }
          })
          .toList();

      assertTrue(violations.isEmpty(), "Zero-Leak Quality Gate failed! Discovered hardcoded string literals:\n" + String.join("\n", violations));
    }
  }

  @Test
  @DisplayName("TC-VOCAB-11: Assert immutable BASE_SCALAR_TYPES contains exactly 6 foundation scalar types")
  void testBaseScalarTypesSet() {
    assertEquals(6, StvnVocabulary.BASE_SCALAR_TYPES.size());
    assertTrue(StvnVocabulary.BASE_SCALAR_TYPES.contains(StvnVocabulary.TYPE_BOOLEAN));
    assertTrue(StvnVocabulary.BASE_SCALAR_TYPES.contains(StvnVocabulary.TYPE_INT));
    assertTrue(StvnVocabulary.BASE_SCALAR_TYPES.contains(StvnVocabulary.TYPE_FLOAT));
    assertTrue(StvnVocabulary.BASE_SCALAR_TYPES.contains(StvnVocabulary.TYPE_STRING));
    assertTrue(StvnVocabulary.BASE_SCALAR_TYPES.contains(StvnVocabulary.TYPE_TIME_EPOCH));
    assertTrue(StvnVocabulary.BASE_SCALAR_TYPES.contains(StvnVocabulary.TYPE_DATE_TIME));
    assertThrows(UnsupportedOperationException.class, () -> StvnVocabulary.BASE_SCALAR_TYPES.add(":Custom"));
  }

  @Test
  @DisplayName("TC-VOCAB-12: Assert immutable COMPOSITE_CONSTRUCTOR_TYPES contains exactly 8 composite constructor types")
  void testCompositeConstructorTypesSet() {
    assertEquals(8, StvnVocabulary.COMPOSITE_CONSTRUCTOR_TYPES.size());
    assertTrue(StvnVocabulary.COMPOSITE_CONSTRUCTOR_TYPES.contains(StvnVocabulary.TYPE_SEQ));
    assertTrue(StvnVocabulary.COMPOSITE_CONSTRUCTOR_TYPES.contains(StvnVocabulary.TYPE_SET));
    assertTrue(StvnVocabulary.COMPOSITE_CONSTRUCTOR_TYPES.contains(StvnVocabulary.TYPE_MAP));
    assertTrue(StvnVocabulary.COMPOSITE_CONSTRUCTOR_TYPES.contains(StvnVocabulary.TYPE_TUPLE));
    assertTrue(StvnVocabulary.COMPOSITE_CONSTRUCTOR_TYPES.contains(StvnVocabulary.TYPE_OPTION));
    assertTrue(StvnVocabulary.COMPOSITE_CONSTRUCTOR_TYPES.contains(StvnVocabulary.TYPE_EITHER));
    assertTrue(StvnVocabulary.COMPOSITE_CONSTRUCTOR_TYPES.contains(StvnVocabulary.TYPE_UNION));
    assertTrue(StvnVocabulary.COMPOSITE_CONSTRUCTOR_TYPES.contains(StvnVocabulary.TYPE_ENUM));
    assertThrows(UnsupportedOperationException.class, () -> StvnVocabulary.COMPOSITE_CONSTRUCTOR_TYPES.add(":Custom"));
  }

  @Test
  @DisplayName("TC-VOCAB-13: Verify isBaseScalarType and isConstructorMatch contracts")
  void testTypeBoundaryPredicates() {
    // isBaseScalarType
    assertTrue(StvnVocabulary.isBaseScalarType(StvnVocabulary.TYPE_INT));
    assertTrue(StvnVocabulary.isBaseScalarType(StvnVocabulary.TYPE_FLOAT));
    assertTrue(StvnVocabulary.isBaseScalarType(StvnVocabulary.TYPE_STRING));
    assertTrue(StvnVocabulary.isBaseScalarType(StvnVocabulary.TYPE_BOOLEAN));
    assertTrue(StvnVocabulary.isBaseScalarType(StvnVocabulary.TYPE_TIME_EPOCH));
    assertTrue(StvnVocabulary.isBaseScalarType(StvnVocabulary.TYPE_DATE_TIME));

    assertFalse(StvnVocabulary.isBaseScalarType(null));
    assertFalse(StvnVocabulary.isBaseScalarType(""));
    assertFalse(StvnVocabulary.isBaseScalarType(":IntCounter"));
    assertFalse(StvnVocabulary.isBaseScalarType(":StringList"));
    assertFalse(StvnVocabulary.isBaseScalarType(":FloatValue"));
    assertFalse(StvnVocabulary.isBaseScalarType(StvnVocabulary.TYPE_SEQ));
    assertFalse(StvnVocabulary.isBaseScalarType(StvnVocabulary.TYPE_TUPLE));

    // isConstructorMatch
    assertTrue(StvnVocabulary.isConstructorMatch(StvnVocabulary.TYPE_SEQ, StvnVocabulary.TYPE_SEQ));
    assertTrue(StvnVocabulary.isConstructorMatch(":Seq(:Int)", StvnVocabulary.TYPE_SEQ));
    assertTrue(StvnVocabulary.isConstructorMatch(":Seq (:Int)", StvnVocabulary.TYPE_SEQ));
    assertTrue(StvnVocabulary.isConstructorMatch(":Tuple(:Int :String)", StvnVocabulary.TYPE_TUPLE));
    assertTrue(StvnVocabulary.isConstructorMatch(":Enum[:A :B]", StvnVocabulary.TYPE_ENUM));

    assertFalse(StvnVocabulary.isConstructorMatch(null, StvnVocabulary.TYPE_SEQ));
    assertFalse(StvnVocabulary.isConstructorMatch(":SeqRecord", StvnVocabulary.TYPE_SEQ));
    assertFalse(StvnVocabulary.isConstructorMatch(":MapStore", StvnVocabulary.TYPE_MAP));
    assertFalse(StvnVocabulary.isConstructorMatch(":TupleX", StvnVocabulary.TYPE_TUPLE));
    assertFalse(StvnVocabulary.isConstructorMatch(":OptionValue", StvnVocabulary.TYPE_OPTION));
    assertFalse(StvnVocabulary.isConstructorMatch(":EitherOr", StvnVocabulary.TYPE_EITHER));
    assertFalse(StvnVocabulary.isConstructorMatch(":UnionAll", StvnVocabulary.TYPE_UNION));
  }

  @Test
  @DisplayName("TC-VOCAB-14: Assert architectural limits and capacity constants match specifications")
  void testArchitecturalLimitsConstants() {
    assertEquals(BigInteger.valueOf(16_777_216L), StvnVocabulary.DEFAULT_MAX_SIZE);
    assertEquals(16_777_216, StvnVocabulary.DEFAULT_UNBOUNDED_STRING_CAPACITY);
    assertEquals(16_777_216, StvnVocabulary.DEFAULT_EXACT_FLOAT_MAX_SIZE);
    assertEquals(4096, StvnVocabulary.DEFAULT_INSPECTION_THRESHOLD);
    assertEquals(2, StvnVocabulary.DEFAULT_INDENT_WIDTH);
  }

  @Test
  @DisplayName("TC-VOCAB-15: Assert ERR_EMPTY_PACKAGE_BLOCK constant parity with DiagnosticBag E002 mapping")
  void testEmptyPackageBlockDiagnosticConstantParity() {
    assertEquals("ERR_EMPTY_PACKAGE_BLOCK", StvnVocabulary.ERR_EMPTY_PACKAGE_BLOCK);
    assertEquals(
        StvnVocabulary.ERR_EMPTY_PACKAGE_BLOCK,
        org.stvnadore.core.validation.DiagnosticBag.ERR_EMPTY_PACKAGE_BLOCK
    );
    assertEquals(
        java.util.Optional.of("E002"),
        org.stvnadore.core.validation.DiagnosticBag.resolveCanonicalCode(StvnVocabulary.ERR_EMPTY_PACKAGE_BLOCK)
    );
  }
}
