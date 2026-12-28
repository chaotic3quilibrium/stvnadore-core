package org.stvnadore.core;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NullMarked;

/**
 * Centralized repository of canonical STVN 2.0.0 lexical keywords, type identifiers,
 * facet names, and value tokens.
 * <p>
 * This class provides immutable compile-time constants to eliminate scattered string
 * literals across validation, binary serialization, canonical writing, and AST lowering.
 *
 * @since 2.0.0
 */
@NullMarked
public final class StvnVocabulary {

  private StvnVocabulary() {
    // Non-instantiable utility class
  }

  // ============================================================================
  // 1. BASE SCALAR TYPIC IDENTIFIERS (6 FOUNDATION PRIMITIVES)
  // ============================================================================

  /** Canonical type identifier for boolean primitives ({@code :Boolean}). */
  public static final String TYPE_BOOLEAN = ":Boolean";

  /** Canonical type identifier for integer primitives ({@code :Int}). */
  public static final String TYPE_INT = ":Int";

  /** Canonical type identifier for floating-point primitives ({@code :Float}). */
  public static final String TYPE_FLOAT = ":Float";

  /** Canonical type identifier for UTF-8 string primitives ({@code :String}). */
  public static final String TYPE_STRING = ":String";

  /** Canonical type identifier for temporal epoch offset primitives ({@code :TimeEpoch}). */
  public static final String TYPE_TIME_EPOCH = ":TimeEpoch";

  /** Canonical type identifier for calendar datetime primitives ({@code :DateTime}). */
  public static final String TYPE_DATE_TIME = ":DateTime";

  // ============================================================================
  // 2. COLLECTION AND ALGEBRAIC COMPOSITE TYPIC IDENTIFIERS
  // ============================================================================

  /** Canonical type identifier for ordered sequence collections ({@code :Seq}). */
  public static final String TYPE_SEQ = ":Seq";

  /** Canonical type identifier for unique set collections ({@code :Set}). */
  public static final String TYPE_SET = ":Set";

  /** Canonical type identifier for associative key-value map collections ({@code :Map}). */
  public static final String TYPE_MAP = ":Map";

  /** Canonical type identifier for fixed heterogeneous product types ({@code :Tuple}). */
  public static final String TYPE_TUPLE = ":Tuple";

  /** Canonical type identifier for optional monadic coproducts ({@code :Option}). */
  public static final String TYPE_OPTION = ":Option";

  /** Canonical type identifier for binary disjoint coproducts ({@code :Either}). */
  public static final String TYPE_EITHER = ":Either";

  /** Canonical type identifier for tagged multi-branch union coproducts ({@code :Union}). */
  public static final String TYPE_UNION = ":Union";

  /** Canonical type identifier for symbolic discrete enumerations ({@code :Enum}). */
  public static final String TYPE_ENUM = ":Enum";

  /**
   * Canonical type identifier for isolated key-value map entries ({@code :MapEntry}).
   *
   * @deprecated Not a grammar token in STVN 2.0.0; map entries use {@code [ key value ]} bracket syntax.
   */
  @Deprecated(since = "2.0.0", forRemoval = true)
  public static final String TYPE_MAP_ENTRY = ":MapEntry";

  // ============================================================================
  // 3. STRUCTURAL DOCUMENT KEYWORDS
  // ============================================================================

  /** Structural keyword for document identity metadata blocks ({@code :meta}). */
  public static final String KEYWORD_META = ":meta";

  /** Structural keyword for nominal type definition blocks ({@code :defs}). */
  public static final String KEYWORD_DEFS = ":defs";

  /** Structural keyword for document root schema type declarations ({@code :type}). */
  public static final String KEYWORD_TYPE = ":type";

  /** Structural keyword for document root payload body declarations ({@code :body}). */
  public static final String KEYWORD_BODY = ":body";

  /** Structural keyword for external module include declarations ({@code :include}). */
  public static final String KEYWORD_INCLUDE = ":include";

  /** Structural keyword for module package namespace declarations ({@code :package}). */
  public static final String KEYWORD_PACKAGE = ":package";

  /** Structural keyword for imported namespace scoping declarations ({@code :use}). */
  public static final String KEYWORD_USE = ":use";

  // ============================================================================
  // 4. CANONICAL 7-TIER METADATA FACET KEYWORDS (LEXICAL SYNTAX)
  // ============================================================================

  // Tier 1: Flags & Intrinsic Modes
  /** Lexical keyword for unsigned integer facet ({@code #unsigned}). */
  public static final String FACET_KW_UNSIGNED = "#unsigned";

  /** Lexical keyword for exact decimal arithmetic facet ({@code #exact}). */
  public static final String FACET_KW_EXACT = "#exact";

  /** Lexical keyword for bidirectional invertible map facet ({@code #invertible}). */
  public static final String FACET_KW_INVERTIBLE = "#invertible";

  /** Lexical keyword for multi-line block string indentation preservation ({@code #preserveIndent}). */
  public static final String FACET_KW_PRESERVE_INDENT = "#preserveIndent";

  /** Lexical keyword for datetime numerical UTC offset facet ({@code #offset}). */
  public static final String FACET_KW_OFFSET = "#offset";

  /** Lexical keyword for datetime IANA timezone identifier facet ({@code #zoned}). */
  public static final String FACET_KW_ZONED = "#zoned";

  /** Lexical keyword for datetime full audited representation facet ({@code #audited}). */
  public static final String FACET_KW_AUDITED = "#audited";

  /** Lexical keyword for equatable trait capability override ({@code #equatable}). */
  public static final String FACET_KW_EQUATABLE = "#equatable";

  /** Lexical keyword for comparable trait capability override ({@code #comparable}). */
  public static final String FACET_KW_COMPARABLE = "#comparable";

  // Tier 2: Temporal Scales
  /** Lexical keyword for seconds temporal epoch scale ({@code #s}). */
  public static final String FACET_KW_SCALE_S = "#s";

  /** Lexical keyword for milliseconds temporal epoch scale ({@code #ms}). */
  public static final String FACET_KW_SCALE_MS = "#ms";

  /** Lexical keyword for microseconds temporal epoch scale ({@code #us}). */
  public static final String FACET_KW_SCALE_US = "#us";

  /** Lexical keyword for nanoseconds temporal epoch scale ({@code #ns}). */
  public static final String FACET_KW_SCALE_NS = "#ns";

  // Tier 3: Dimensions & Capacity
  /** Lexical keyword for explicit bit-width or size facet ({@code #size}). */
  public static final String FACET_KW_SIZE = "#size";

  /** Lexical keyword for minimum collection or string cardinality ({@code #minSize}). */
  public static final String FACET_KW_MIN_SIZE = "#minSize";

  /** Lexical keyword for maximum collection or string cardinality ({@code #maxSize}). */
  public static final String FACET_KW_MAX_SIZE = "#maxSize";

  // Tier 4: Value Intervals
  /** Lexical keyword for inclusive lower bound ({@code #minIncl}). */
  public static final String FACET_KW_MIN_INCL = "#minIncl";

  /** Lexical keyword for exclusive lower bound ({@code #minExcl}). */
  public static final String FACET_KW_MIN_EXCL = "#minExcl";

  /** Lexical keyword for exclusive upper bound ({@code #maxExcl}). */
  public static final String FACET_KW_MAX_EXCL = "#maxExcl";

  /** Lexical keyword for inclusive upper bound ({@code #maxIncl}). */
  public static final String FACET_KW_MAX_INCL = "#maxIncl";

  // Tier 5: Validation Patterns
  /** Lexical keyword for regular expression string pattern validation ({@code #regex}). */
  public static final String FACET_KW_REGEX = "#regex";

  // Tier 6: Domain Subsets
  /** Lexical keyword for inclusive enum variant subset filtering ({@code #filterIncl}). */
  public static final String FACET_KW_FILTER_INCL = "#filterIncl";

  /** Lexical keyword for exclusive enum variant subset filtering ({@code #filterExcl}). */
  public static final String FACET_KW_FILTER_EXCL = "#filterExcl";

  // Tier 7: Directives
  /** Lexical keyword for string whitespace stripping directive ({@code #strip}). */
  public static final String FACET_KW_STRIP = "#strip";

  // Document Identity Facets
  /** Lexical keyword for document identity name facet ({@code #name}). */
  public static final String FACET_KW_META_NAME = "#name";

  /** Lexical keyword for document identity domain facet ({@code #domain}). */
  public static final String FACET_KW_META_DOMAIN = "#domain";

  /** Lexical keyword for document identity kind facet ({@code #kind}). */
  public static final String FACET_KW_META_KIND = "#kind";

  // Document Kind Enum Constant Tokens
  /** Document kind enum constant token for hermetic document body ({@code #BODY}). */
  public static final String KIND_KW_BODY = "#BODY";

  /** Document kind enum constant token for hermetic definitions schema ({@code #DEFS}). */
  public static final String KIND_KW_DEFS = "#DEFS";

  /** Document kind enum constant token for modular document body ({@code #BODY_INCLUDE}). */
  public static final String KIND_KW_BODY_INCLUDE = "#BODY_INCLUDE";

  /** Document kind enum constant token for modular definitions module ({@code #DEFS_INCLUDE}). */
  public static final String KIND_KW_DEFS_INCLUDE = "#DEFS_INCLUDE";

  // ============================================================================
  // 5. CANONICAL BARE FACET NAMES (AST & DICTIONARY KEYS)
  // ============================================================================

  // Tier 1 Names
  /** Bare facet name for unsigned integer flag ({@code unsigned}). */
  public static final String FACET_NAME_UNSIGNED = "unsigned";

  /** Bare facet name for exact decimal flag ({@code exact}). */
  public static final String FACET_NAME_EXACT = "exact";

  /** Bare facet name for invertible map flag ({@code invertible}). */
  public static final String FACET_NAME_INVERTIBLE = "invertible";

  /** Bare facet name for preserve indent flag ({@code preserveIndent}). */
  public static final String FACET_NAME_PRESERVE_INDENT = "preserveIndent";

  /** Bare facet name for datetime offset flag ({@code offset}). */
  public static final String FACET_NAME_OFFSET = "offset";

  /** Bare facet name for datetime zoned flag ({@code zoned}). */
  public static final String FACET_NAME_ZONED = "zoned";

  /** Bare facet name for datetime audited flag ({@code audited}). */
  public static final String FACET_NAME_AUDITED = "audited";

  /** Bare facet name for equatable trait override ({@code equatable}). */
  public static final String FACET_NAME_EQUATABLE = "equatable";

  /** Bare facet name for comparable trait override ({@code comparable}). */
  public static final String FACET_NAME_COMPARABLE = "comparable";

  // Tier 2 Names / Scale Identifiers
  /** Scale identifier for seconds ({@code s}). */
  public static final String SCALE_S = "s";

  /** Scale identifier for milliseconds ({@code ms}). */
  public static final String SCALE_MS = "ms";

  /** Scale identifier for microseconds ({@code us}). */
  public static final String SCALE_US = "us";

  /** Scale identifier for nanoseconds ({@code ns}). */
  public static final String SCALE_NS = "ns";

  /** Bare facet name for temporal scale category ({@code scale}). */
  public static final String FACET_NAME_SCALE = "scale";

  // Tier 3 Names
  /** Bare facet name for size dimension ({@code size}). */
  public static final String FACET_NAME_SIZE = "size";

  /** Bare facet name for minimum size dimension ({@code minSize}). */
  public static final String FACET_NAME_MIN_SIZE = "minSize";

  /** Bare facet name for maximum size dimension ({@code maxSize}). */
  public static final String FACET_NAME_MAX_SIZE = "maxSize";

  // Tier 4 Names
  /** Bare facet name for inclusive lower bound ({@code minIncl}). */
  public static final String FACET_NAME_MIN_INCL = "minIncl";

  /** Bare facet name for exclusive lower bound ({@code minExcl}). */
  public static final String FACET_NAME_MIN_EXCL = "minExcl";

  /** Bare facet name for exclusive upper bound ({@code maxExcl}). */
  public static final String FACET_NAME_MAX_EXCL = "maxExcl";

  /** Bare facet name for inclusive upper bound ({@code maxIncl}). */
  public static final String FACET_NAME_MAX_INCL = "maxIncl";

  // Tier 5 Names
  /** Bare facet name for regex pattern ({@code regex}). */
  public static final String FACET_NAME_REGEX = "regex";

  // Tier 6 Names
  /** Bare facet name for inclusive variant filter ({@code filterIncl}). */
  public static final String FACET_NAME_FILTER_INCL = "filterIncl";

  /** Bare facet name for exclusive variant filter ({@code filterExcl}). */
  public static final String FACET_NAME_FILTER_EXCL = "filterExcl";

  // Tier 7 Names
  /** Bare facet name for strip directive ({@code strip}). */
  public static final String FACET_NAME_STRIP = "strip";

  // ============================================================================
  // 6. BOOLEAN AND SUM VALUE TRACK TOKENS
  // ============================================================================

  /** Canonical token for boolean true literal ({@code #TRUE}). */
  public static final String VAL_TRUE = "#TRUE";

  /** Canonical token for boolean false literal ({@code #FALSE}). */
  public static final String VAL_FALSE = "#FALSE";

  /** Abbreviated token for boolean true literal ({@code #T}). */
  public static final String VAL_TRUE_SHORT = "#T";

  /** Abbreviated token for boolean false literal ({@code #F}). */
  public static final String VAL_FALSE_SHORT = "#F";

  /** Canonical token for Option populated variant ({@code #Some}). */
  public static final String VAL_SOME = "#Some";

  /** Canonical token for Option empty variant ({@code #None}). */
  public static final String VAL_NONE = "#None";

  /** Abbreviated token for Option populated variant ({@code #S}). */
  public static final String VAL_SOME_SHORT = "#S";

  /** Abbreviated token for Option empty variant ({@code #N}). */
  public static final String VAL_NONE_SHORT = "#N";

  /** Canonical token for Either left variant ({@code #Left}). */
  public static final String VAL_LEFT = "#Left";

  /** Canonical token for Either right variant ({@code #Right}). */
  public static final String VAL_RIGHT = "#Right";

  /** Abbreviated token for Either left variant ({@code #L}). */
  public static final String VAL_LEFT_SHORT = "#L";

  /** Abbreviated token for Either right variant ({@code #R}). */
  public static final String VAL_RIGHT_SHORT = "#R";

  // ============================================================================
  // 7. PROHIBITED IEEE-754 NON-FINITE & NEGATIVE-ZERO PERIMETER TOKENS
  // ============================================================================

  /** Prohibited IEEE-754 Not-a-Number wire/host rejection token ({@code NaN}). */
  public static final String LITERAL_NAN = "NaN";

  /** Prohibited IEEE-754 positive infinity wire/host rejection token ({@code +Infinity}). */
  public static final String LITERAL_POS_INFINITY = "+Infinity";

  /** Prohibited IEEE-754 negative infinity wire/host rejection token ({@code -Infinity}). */
  public static final String LITERAL_NEG_INFINITY = "-Infinity";

  /** Prohibited IEEE-754 signed negative zero wire/host rejection token ({@code -0.0}). */
  public static final String LITERAL_NEG_ZERO = "-0.0";

  /** Universal canonical Rule STR-04 fence tag emitted by all Operation 2 and CAS serializers ({@code RAW}). */
  public static final String FENCE_TAG_RAW = "RAW";

  /**
   * Conventional authored Rule STR-04 fence tag for Pass 1 / Operation 1 regular-expression source literals
   * ({@code REGEX}); Operation 2 and CAS serializers universally emit {@link #FENCE_TAG_RAW}.
   */
  public static final String FENCE_TAG_REGEX = "REGEX";

  // ============================================================================
  // 8. EXHAUSTIVE STRUCTURAL GROUP DELIMITERS
  // ============================================================================

  /** Canonical token for structural opening brace delimiter (<code>{</code>). */
  public static final String DELIM_OPEN_BRACE = "{";

  /** Canonical token for structural closing brace delimiter (<code>}</code>). */
  public static final String DELIM_CLOSE_BRACE = "}";

  /** Canonical token for structural opening bracket delimiter ({@code [}). */
  public static final String DELIM_OPEN_BRACKET = "[";

  /** Canonical token for structural closing bracket delimiter ({@code ]}). */
  public static final String DELIM_CLOSE_BRACKET = "]";

  /** Canonical token for structural opening parenthesis delimiter ({@code (}). */
  public static final String DELIM_OPEN_PAREN = "(";

  /** Canonical token for structural closing parenthesis delimiter ({@code )}). */
  public static final String DELIM_CLOSE_PAREN = ")";

  /** Pre-baked unmodifiable set containing the exhaustive structural grouping delimiters: {, }, [, ], (, ). */
  public static final Set<String> STRUCTURAL_DELIMITERS = Set.of(
      DELIM_OPEN_BRACE,
      DELIM_CLOSE_BRACE,
      DELIM_OPEN_BRACKET,
      DELIM_CLOSE_BRACKET,
      DELIM_OPEN_PAREN,
      DELIM_CLOSE_PAREN
  );

  // ============================================================================
  // 9. DUAL-TRACK BOUND PREFIX SIGILS
  // ============================================================================

  /** Canonical prefix sigil for the Typic Track (:). */
  public static final String SIGIL_TYPIC = ":";

  /** Canonical prefix sigil for the Value / Variable Track (#). */
  public static final String SIGIL_VALUE = "#";

  // ============================================================================
  // 10. PRE-BAKED CANONICAL TOKEN SETS FOR FAST INTERCEPTION & LOOKUP
  // ============================================================================

  /** Pre-baked unmodifiable set containing all 6 canonical base scalar primitive type keywords. */
  public static final Set<String> BASE_SCALAR_TYPES = Set.of(
      TYPE_BOOLEAN,
      TYPE_INT,
      TYPE_FLOAT,
      TYPE_STRING,
      TYPE_TIME_EPOCH,
      TYPE_DATE_TIME
  );

  /** Pre-baked unmodifiable set containing all 8 composite type constructor keywords. */
  public static final Set<String> COMPOSITE_CONSTRUCTOR_TYPES = Set.of(
      TYPE_SEQ,
      TYPE_SET,
      TYPE_MAP,
      TYPE_TUPLE,
      TYPE_OPTION,
      TYPE_EITHER,
      TYPE_UNION,
      TYPE_ENUM
  );

  /**
   * Tests whether a candidate type string exactly equals one of the 6 canonical base scalar primitives.
   *
   * @param typeStr the candidate type keyword to evaluate
   * @return {@code true} if the type string exactly equals a base scalar type; {@code false} otherwise
   */
  public static boolean isBaseScalarType(@Nullable String typeStr) {
    return typeStr != null && BASE_SCALAR_TYPES.contains(typeStr);
  }

  /**
   * Tests whether a type string matches a composite type constructor name with strict delimiter discipline.
   * <p>
   * Matching succeeds if {@code typeStr} is equal to {@code constructorName}, or begins with
   * {@code constructorName} followed immediately by an opening delimiter ({@code (} or {@code [} for enum)
   * or whitespace. Any alphanumeric continuation (e.g. {@code :SeqRecord} or {@code :MapStore})
   * is strictly rejected.
   *
   * @param typeStr the candidate type string to evaluate
   * @param constructorName the canonical constructor keyword to match (e.g. {@code :Seq}, {@code :Map})
   * @return {@code true} if the candidate matches the constructor boundary; {@code false} otherwise
   */
  public static boolean isConstructorMatch(@Nullable String typeStr, String constructorName) {
    if (typeStr == null || constructorName == null) {
      return false;
    }
    if (typeStr.equals(constructorName)) {
      return true;
    }
    if (typeStr.startsWith(constructorName)) {
      int prefixLen = constructorName.length();
      if (typeStr.length() > prefixLen) {
        char nextChar = typeStr.charAt(prefixLen);
        if (TYPE_ENUM.equals(constructorName)) {
          return nextChar == '[' || Character.isWhitespace(nextChar);
        }
        return nextChar == '(' || Character.isWhitespace(nextChar);
      }
    }
    return false;
  }

  /** Pre-baked unmodifiable set containing all canonical and abbreviated boolean tokens. */
  public static final Set<String> BOOLEAN_KEYWORDS = Set.of(
      VAL_TRUE,
      VAL_FALSE,
      VAL_TRUE_SHORT,
      VAL_FALSE_SHORT
  );

  /** Pre-baked unmodifiable set containing all canonical and abbreviated Option tokens. */
  public static final Set<String> OPTION_KEYWORDS = Set.of(
      VAL_SOME,
      VAL_NONE,
      VAL_SOME_SHORT,
      VAL_NONE_SHORT
  );

  /** Pre-baked unmodifiable set containing all canonical and abbreviated Either tokens. */
  public static final Set<String> EITHER_KEYWORDS = Set.of(
      VAL_LEFT,
      VAL_RIGHT,
      VAL_LEFT_SHORT,
      VAL_RIGHT_SHORT
  );

  /** Pre-baked unmodifiable set containing all canonical and abbreviated control/value keywords. */
  public static final Set<String> CONTROL_KEYWORDS = Set.of(
      VAL_NONE, VAL_NONE_SHORT,
      VAL_SOME, VAL_SOME_SHORT,
      VAL_LEFT, VAL_LEFT_SHORT,
      VAL_RIGHT, VAL_RIGHT_SHORT,
      VAL_TRUE, VAL_TRUE_SHORT,
      VAL_FALSE, VAL_FALSE_SHORT
  );

  // ============================================================================
  // 11. ARCHITECTURAL LIMITS & BUFFER CAPACITIES
  // ============================================================================

  /** Default physical storage bit-width for unadorned {@code :Int} and {@code { #unsigned } :Int} schemas (32 bits). */
  public static final BigInteger DEFAULT_INT_BIT_WIDTH = BigInteger.valueOf(32L);

  /** Default physical storage bit-width for unadorned continuous {@code :Float} schemas (64 bits). */
  public static final BigInteger DEFAULT_FLOAT_BIT_WIDTH = BigInteger.valueOf(64L);

  /** Default maximum cardinality, character count, or significant-digit ceiling in CPU-bias-free expression space (16,777,216). */
  public static final BigInteger DEFAULT_MAX_SIZE = BigInteger.valueOf(16_777_216L);

  /** Maximum UTF-8 byte frame length permitted in binary wire containers (67,108,864 bytes / 64 MiB). */
  public static final int MAX_WIRE_UTF8_FRAME_BYTES = 67_108_864;

  /** Default allocation capacity limit in characters for unadorned {@code :String} instances (16,777,216 characters / 16 MiB). */
  public static final int DEFAULT_UNBOUNDED_STRING_CAPACITY = 16_777_216;

  /** Default precision ceiling in significant decimal digits for unadorned {@code { #exact } :Float} instances (16,777,216 digits). */
  public static final int DEFAULT_EXACT_FLOAT_MAX_SIZE = 16_777_216;

  /** Pre-instantiated lower capacity bound for IEEE-754 single-precision float (32-bit). */
  public static final BigDecimal FLOAT32_MIN = new BigDecimal("-3.4028235e+38");

  /** Pre-instantiated upper capacity bound for IEEE-754 single-precision float (32-bit). */
  public static final BigDecimal FLOAT32_MAX = new BigDecimal("3.4028235e+38");

  /** Pre-instantiated lower capacity bound for IEEE-754 double-precision float (64-bit). */
  public static final BigDecimal FLOAT64_MIN = new BigDecimal("-1.7976931348623157e+308");

  /** Pre-instantiated upper capacity bound for IEEE-754 double-precision float (64-bit). */
  public static final BigDecimal FLOAT64_MAX = new BigDecimal("1.7976931348623157e+308");

  /**
   * Exact CPU-bias-free IEEE-754 {@code binary32} ({@code #size 32}) {@code roundTiesToEven}
   * zero-tie underflow threshold ({@code 2^-150 = 5^150 * 10^-150}). Any non-zero decimal value
   * {@code v} with {@code |v| <= 2^-150} rounds to {@code -0.0f} or {@code +0.0f} in IEEE-754
   * {@code binary32} and is rejected at compile time and host/wire boundaries.
   */
  public static final BigDecimal FLOAT32_SUBNORMAL_ZERO_TIE =
      new BigDecimal(BigInteger.valueOf(5L).pow(150), 150);

  /**
   * Exact CPU-bias-free IEEE-754 {@code binary64} (default 64-bit) {@code roundTiesToEven}
   * zero-tie underflow threshold ({@code 2^-1075 = 5^1075 * 10^-1075}). Any non-zero decimal value
   * {@code v} with {@code |v| <= 2^-1075} rounds to {@code -0.0d} or {@code +0.0d} in IEEE-754
   * {@code binary64} and is rejected at compile time and host/wire boundaries.
   */
  public static final BigDecimal FLOAT64_SUBNORMAL_ZERO_TIE =
      new BigDecimal(BigInteger.valueOf(5L).pow(1075), 1075);

  /** Canonical minimum representable non-zero IEEE-754 {@code binary32} subnormal magnitude ({@code 2^-149}). */
  public static final String FLOAT32_MIN_SUBNORMAL_TEXT = "1.401298464324817e-45";

  /** Canonical minimum representable non-zero IEEE-754 {@code binary64} subnormal magnitude ({@code 2^-1074}). */
  public static final String FLOAT64_MIN_SUBNORMAL_TEXT = "4.9406564584124654e-324";

  /** Default inspection threshold in characters for schema and diagnostic analyzers (4,096 characters). */
  public static final int DEFAULT_INSPECTION_THRESHOLD = 4096;

  /** Default indentation width in spaces for canonical text formatting (2 spaces). */
  public static final int DEFAULT_INDENT_WIDTH = 2;

  // ============================================================================
  // 12. CANONICAL PRELUDE IDENTIFIERS & META-CIRCULAR SUBSTRATE
  // ============================================================================

  /** Canonical FQNI for universal POSIX filesystem identifiers ({@code :org/stvnadore/prelude/PosixId}). */
  public static final String PRELUDE_TYPE_POSIX_ID = ":org/stvnadore/prelude/PosixId";

  /** Canonical FQNI for polyglot code identifiers ({@code :org/stvnadore/prelude/PolyglotCodeId}). */
  public static final String PRELUDE_TYPE_POLYGLOT_CODE_ID = ":org/stvnadore/prelude/PolyglotCodeId";

  // Symmetrically paired explicit casing regex constants
  /** Canonical FQNI for lowercase UUID regex constant ({@code :org/stvnadore/prelude/#UUID_LOWER_CASE_REGEX}). */
  public static final String CONST_UUID_LOWER_CASE_REGEX = ":org/stvnadore/prelude/#UUID_LOWER_CASE_REGEX";

  /** Canonical FQNI for mixed-case UUID regex constant ({@code :org/stvnadore/prelude/#UUID_MIXED_CASE_REGEX}). */
  public static final String CONST_UUID_MIXED_CASE_REGEX = ":org/stvnadore/prelude/#UUID_MIXED_CASE_REGEX";

  /** Canonical FQNI for lowercase SHA-256 regex constant ({@code :org/stvnadore/prelude/#SHA256_LOWER_CASE_REGEX}). */
  public static final String CONST_SHA256_LOWER_CASE_REGEX = ":org/stvnadore/prelude/#SHA256_LOWER_CASE_REGEX";

  /** Canonical FQNI for mixed-case SHA-256 regex constant ({@code :org/stvnadore/prelude/#SHA256_MIXED_CASE_REGEX}). */
  public static final String CONST_SHA256_MIXED_CASE_REGEX = ":org/stvnadore/prelude/#SHA256_MIXED_CASE_REGEX";

  /** Canonical FQNI for lowercase email regex constant ({@code :org/stvnadore/prelude/#EMAIL_LOWER_CASE_REGEX}). */
  public static final String CONST_EMAIL_LOWER_CASE_REGEX = ":org/stvnadore/prelude/#EMAIL_LOWER_CASE_REGEX";

  /** Canonical FQNI for mixed-case email regex constant ({@code :org/stvnadore/prelude/#EMAIL_MIXED_CASE_REGEX}). */
  public static final String CONST_EMAIL_MIXED_CASE_REGEX = ":org/stvnadore/prelude/#EMAIL_MIXED_CASE_REGEX";

  // Symmetrically paired explicit casing nominal type identifiers
  /** Canonical FQNI for lowercase UUID type ({@code :org/stvnadore/prelude/UuidLowerCase}). */
  public static final String TYPE_UUID_LOWER_CASE = ":org/stvnadore/prelude/UuidLowerCase";

  /** Canonical FQNI for mixed-case UUID type ({@code :org/stvnadore/prelude/UuidMixedCase}). */
  public static final String TYPE_UUID_MIXED_CASE = ":org/stvnadore/prelude/UuidMixedCase";

  /** Canonical FQNI for lowercase SHA-256 type ({@code :org/stvnadore/prelude/Sha256LowerCase}). */
  public static final String TYPE_SHA256_LOWER_CASE = ":org/stvnadore/prelude/Sha256LowerCase";

  /** Canonical FQNI for mixed-case SHA-256 type ({@code :org/stvnadore/prelude/Sha256MixedCase}). */
  public static final String TYPE_SHA256_MIXED_CASE = ":org/stvnadore/prelude/Sha256MixedCase";

  /** Canonical FQNI for lowercase email type ({@code :org/stvnadore/prelude/EmailLowerCase}). */
  public static final String TYPE_EMAIL_LOWER_CASE = ":org/stvnadore/prelude/EmailLowerCase";

  /** Canonical FQNI for mixed-case email type ({@code :org/stvnadore/prelude/EmailMixedCase}). */
  public static final String TYPE_EMAIL_MIXED_CASE = ":org/stvnadore/prelude/EmailMixedCase";

  // AST compiler constants starting with '#'
  /** Canonical FQNI for UUID lowercase regex constant ({@code #org/stvnadore/prelude/UUID_LOWER_CASE_REGEX}). */
  public static final String PRELUDE_CONST_UUID_LOWER_CASE_REGEX = "#org/stvnadore/prelude/UUID_LOWER_CASE_REGEX";

  /** Canonical FQNI for UUID mixed-case regex constant ({@code #org/stvnadore/prelude/UUID_MIXED_CASE_REGEX}). */
  public static final String PRELUDE_CONST_UUID_MIXED_CASE_REGEX = "#org/stvnadore/prelude/UUID_MIXED_CASE_REGEX";

  /** Canonical FQNI for SHA-256 lowercase regex constant ({@code #org/stvnadore/prelude/SHA256_LOWER_CASE_REGEX}). */
  public static final String PRELUDE_CONST_SHA256_LOWER_CASE_REGEX = "#org/stvnadore/prelude/SHA256_LOWER_CASE_REGEX";

  /** Canonical FQNI for SHA-256 mixed-case regex constant ({@code #org/stvnadore/prelude/SHA256_MIXED_CASE_REGEX}). */
  public static final String PRELUDE_CONST_SHA256_MIXED_CASE_REGEX = "#org/stvnadore/prelude/SHA256_MIXED_CASE_REGEX";

  /** Canonical FQNI for Email lowercase regex constant ({@code #org/stvnadore/prelude/EMAIL_LOWER_CASE_REGEX}). */
  public static final String PRELUDE_CONST_EMAIL_LOWER_CASE_REGEX = "#org/stvnadore/prelude/EMAIL_LOWER_CASE_REGEX";

  /** Canonical FQNI for Email mixed-case regex constant ({@code #org/stvnadore/prelude/EMAIL_MIXED_CASE_REGEX}). */
  public static final String PRELUDE_CONST_EMAIL_MIXED_CASE_REGEX = "#org/stvnadore/prelude/EMAIL_MIXED_CASE_REGEX";

  /** Prelude alias for {@link #TYPE_UUID_LOWER_CASE}. */
  public static final String PRELUDE_TYPE_UUID_LOWER_CASE = TYPE_UUID_LOWER_CASE;

  /** Prelude alias for {@link #TYPE_UUID_MIXED_CASE}. */
  public static final String PRELUDE_TYPE_UUID_MIXED_CASE = TYPE_UUID_MIXED_CASE;

  /** Prelude alias for {@link #TYPE_SHA256_LOWER_CASE}. */
  public static final String PRELUDE_TYPE_SHA256_LOWER_CASE = TYPE_SHA256_LOWER_CASE;

  /** Prelude alias for {@link #TYPE_SHA256_MIXED_CASE}. */
  public static final String PRELUDE_TYPE_SHA256_MIXED_CASE = TYPE_SHA256_MIXED_CASE;

  /**
   * Deprecated bare email type identifier.
   * @deprecated Replaced by {@link #TYPE_EMAIL_LOWER_CASE} and {@link #TYPE_EMAIL_MIXED_CASE}.
   */
  @Deprecated(since = "2.0.0", forRemoval = true)
  public static final String PRELUDE_TYPE_EMAIL = ":org/stvnadore/prelude/Email";

  /**
   * Deprecated bare email type identifier alias.
   * @deprecated Replaced by {@link #TYPE_EMAIL_LOWER_CASE} and {@link #TYPE_EMAIL_MIXED_CASE}.
   */
  @Deprecated(since = "2.0.0", forRemoval = true)
  public static final String TYPE_EMAIL = PRELUDE_TYPE_EMAIL;

  /**
   * Deprecated bare UUID type identifier alias.
   * @deprecated Replaced by {@link #TYPE_UUID_LOWER_CASE} and {@link #TYPE_UUID_MIXED_CASE}.
   */
  @Deprecated(since = "2.0.0", forRemoval = true)
  public static final String TYPE_UUID = ":org/stvnadore/prelude/Uuid";

  /**
   * Deprecated bare SHA-256 type identifier alias.
   * @deprecated Replaced by {@link #TYPE_SHA256_LOWER_CASE} and {@link #TYPE_SHA256_MIXED_CASE}.
   */
  @Deprecated(since = "2.0.0", forRemoval = true)
  public static final String TYPE_SHA256 = ":org/stvnadore/prelude/Sha256";

  /** Canonical FQNI for mixed-case email address identifiers ({@code :org/stvnadore/prelude/EmailMixedCase}). */
  public static final String PRELUDE_TYPE_EMAIL_MIXED_CASE = TYPE_EMAIL_MIXED_CASE;

  /**
   * Deprecated bare email regex constant.
   * @deprecated Replaced by {@link #CONST_EMAIL_LOWER_CASE_REGEX} and {@link #CONST_EMAIL_MIXED_CASE_REGEX}.
   */
  @Deprecated(since = "2.0.0", forRemoval = true)
  public static final String PRELUDE_CONST_EMAIL_REGEX = "#org/stvnadore/prelude/EMAIL_REGEX";

  /**
   * Deprecated bare email regex constant alias.
   * @deprecated Replaced by {@link #CONST_EMAIL_LOWER_CASE_REGEX} and {@link #CONST_EMAIL_MIXED_CASE_REGEX}.
   */
  @Deprecated(since = "2.0.0", forRemoval = true)
  public static final String CONST_EMAIL_REGEX = ":org/stvnadore/prelude/#EMAIL_REGEX";

  /** Canonical FQNI for POSIX identifier regex constant ({@code #org/stvnadore/prelude/POSIX_ID_REGEX}). */
  public static final String PRELUDE_CONST_POSIX_ID_REGEX = "#org/stvnadore/prelude/POSIX_ID_REGEX";

  /** Canonical FQNI for polyglot code identifier regex constant ({@code #org/stvnadore/prelude/POLYGLOT_CODE_ID_REGEX}). */
  public static final String PRELUDE_CONST_POLYGLOT_CODE_ID_REGEX = "#org/stvnadore/prelude/POLYGLOT_CODE_ID_REGEX";

  /** Canonical package path for the root standard library prelude ({@code :org/stvnadore/prelude}). */
  public static final String PRELUDE_PACKAGE = ":org/stvnadore/prelude";

  /** Canonical package path for the meta-circular document identity prelude ({@code :org/stvnadore/prelude/meta}). */
  public static final String PRELUDE_META_PACKAGE = ":org/stvnadore/prelude/meta";

  /** Canonical package path for the IEEE-754 and RFC 8259 JSON interchange prelude ({@code :org/stvnadore/prelude/ieee754}). */
  public static final String PRELUDE_IEEE754_PACKAGE = ":org/stvnadore/prelude/ieee754";

  /** Canonical package path for the bit-exact IEEE-754 NaN payload prelude ({@code :org/stvnadore/prelude/ieee754/bits}). */
  public static final String PRELUDE_IEEE754_BITS_PACKAGE = ":org/stvnadore/prelude/ieee754/bits";

  /** Canonical FQNI for 64-character document POSIX identifiers ({@code :org/stvnadore/prelude/meta/StvnPosixId64}). */
  public static final String META_TYPE_POSIX_ID_64 = ":org/stvnadore/prelude/meta/StvnPosixId64";

  /** Canonical FQNI for document kind enum ({@code :org/stvnadore/prelude/meta/StvnDocumentKind}). */
  public static final String META_TYPE_DOCUMENT_KIND = ":org/stvnadore/prelude/meta/StvnDocumentKind";

  /** Canonical FQNI for document metadata tuple ({@code :org/stvnadore/prelude/meta/StvnDocumentMeta}). */
  public static final String META_TYPE_DOCUMENT_META = ":org/stvnadore/prelude/meta/StvnDocumentMeta";

  /** Canonical FQNI for authoritative catalog metadata tuple ({@code :org/stvnadore/prelude/meta/StvnCatalogMeta}). */
  public static final String META_TYPE_CATALOG_META = ":org/stvnadore/prelude/meta/StvnCatalogMeta";

  /** Canonical FQNI for 32-bit finite IEEE-754 float brand ({@code :org/stvnadore/prelude/ieee754/FiniteFloat32}). */
  public static final String PRELUDE_TYPE_FINITE_FLOAT32 = ":org/stvnadore/prelude/ieee754/FiniteFloat32";

  /** Canonical FQNI for 64-bit finite IEEE-754 float brand ({@code :org/stvnadore/prelude/ieee754/FiniteFloat64}). */
  public static final String PRELUDE_TYPE_FINITE_FLOAT64 = ":org/stvnadore/prelude/ieee754/FiniteFloat64";

  /** Canonical FQNI for coarse IEEE-754 sentinel enum ({@code :org/stvnadore/prelude/ieee754/Ieee754Alt}). */
  public static final String PRELUDE_TYPE_IEEE754_ALT = ":org/stvnadore/prelude/ieee754/Ieee754Alt";

  /** Canonical FQNI for non-finite IEEE-754 sentinel subset ({@code :org/stvnadore/prelude/ieee754/Ieee754NonFiniteAlt}). */
  public static final String PRELUDE_TYPE_IEEE754_NON_FINITE_ALT = ":org/stvnadore/prelude/ieee754/Ieee754NonFiniteAlt";

  /** Canonical FQNI for RFC 8259 JSON negative-zero sentinel subset ({@code :org/stvnadore/prelude/ieee754/JsonRfc8259Alt}). */
  public static final String PRELUDE_TYPE_JSON_RFC8259_ALT = ":org/stvnadore/prelude/ieee754/JsonRfc8259Alt";

  /** Canonical FQNI for 32-bit coarse IEEE-754 interchange union ({@code :org/stvnadore/prelude/ieee754/Ieee754Float32}). */
  public static final String PRELUDE_TYPE_IEEE754_FLOAT32 = ":org/stvnadore/prelude/ieee754/Ieee754Float32";

  /** Canonical FQNI for 64-bit coarse IEEE-754 interchange union ({@code :org/stvnadore/prelude/ieee754/Ieee754Float64}). */
  public static final String PRELUDE_TYPE_IEEE754_FLOAT64 = ":org/stvnadore/prelude/ieee754/Ieee754Float64";

  /** Canonical FQNI for 32-bit unsigned-zero non-finite IEEE-754 union ({@code :org/stvnadore/prelude/ieee754/Ieee754NonFiniteFloat32}). */
  public static final String PRELUDE_TYPE_IEEE754_NON_FINITE_FLOAT32 = ":org/stvnadore/prelude/ieee754/Ieee754NonFiniteFloat32";

  /** Canonical FQNI for 64-bit unsigned-zero non-finite IEEE-754 union ({@code :org/stvnadore/prelude/ieee754/Ieee754NonFiniteFloat64}). */
  public static final String PRELUDE_TYPE_IEEE754_NON_FINITE_FLOAT64 = ":org/stvnadore/prelude/ieee754/Ieee754NonFiniteFloat64";

  /** Canonical FQNI for 32-bit RFC 8259 JSON float interchange union ({@code :org/stvnadore/prelude/ieee754/JsonRfc8259Float32}). */
  public static final String PRELUDE_TYPE_JSON_RFC8259_FLOAT32 = ":org/stvnadore/prelude/ieee754/JsonRfc8259Float32";

  /** Canonical FQNI for 64-bit RFC 8259 JSON float interchange union ({@code :org/stvnadore/prelude/ieee754/JsonRfc8259Float64}). */
  public static final String PRELUDE_TYPE_JSON_RFC8259_FLOAT64 = ":org/stvnadore/prelude/ieee754/JsonRfc8259Float64";

  /** Canonical FQNI for IEEE-754 sign-bit enum ({@code :org/stvnadore/prelude/ieee754/bits/Ieee754Sign}). */
  public static final String PRELUDE_TYPE_IEEE754_SIGN = ":org/stvnadore/prelude/ieee754/bits/Ieee754Sign";

  /** Canonical FQNI for IEEE-754 NaN quiet/signaling kind enum ({@code :org/stvnadore/prelude/ieee754/bits/Ieee754NanKind}). */
  public static final String PRELUDE_TYPE_IEEE754_NAN_KIND = ":org/stvnadore/prelude/ieee754/bits/Ieee754NanKind";

  /** Canonical FQNI for singleton quiet-NaN discriminator tag subset ({@code :org/stvnadore/prelude/ieee754/bits/QuietNanTag}). */
  public static final String PRELUDE_TYPE_QUIET_NAN_TAG = ":org/stvnadore/prelude/ieee754/bits/QuietNanTag";

  /** Canonical FQNI for singleton signaling-NaN discriminator tag subset ({@code :org/stvnadore/prelude/ieee754/bits/SignalingNanTag}). */
  public static final String PRELUDE_TYPE_SIGNALING_NAN_TAG = ":org/stvnadore/prelude/ieee754/bits/SignalingNanTag";

  /** Canonical FQNI for non-NaN IEEE-754 sentinel subset ({@code :org/stvnadore/prelude/ieee754/bits/Ieee754NonNanAlt}). */
  public static final String PRELUDE_TYPE_IEEE754_NON_NAN_ALT = ":org/stvnadore/prelude/ieee754/bits/Ieee754NonNanAlt";

  /** Canonical FQNI for 22-bit unsigned quiet-NaN payload integer ({@code :org/stvnadore/prelude/ieee754/bits/QuietNanPayload32}). */
  public static final String PRELUDE_TYPE_QUIET_NAN_PAYLOAD32 = ":org/stvnadore/prelude/ieee754/bits/QuietNanPayload32";

  /** Canonical FQNI for non-zero 22-bit unsigned signaling-NaN payload integer ({@code :org/stvnadore/prelude/ieee754/bits/SignalingNanPayload32}). */
  public static final String PRELUDE_TYPE_SIGNALING_NAN_PAYLOAD32 = ":org/stvnadore/prelude/ieee754/bits/SignalingNanPayload32";

  /** Canonical FQNI for 32-bit quiet-NaN product tuple ({@code :org/stvnadore/prelude/ieee754/bits/QuietNan32}). */
  public static final String PRELUDE_TYPE_QUIET_NAN32 = ":org/stvnadore/prelude/ieee754/bits/QuietNan32";

  /** Canonical FQNI for 32-bit signaling-NaN product tuple ({@code :org/stvnadore/prelude/ieee754/bits/SignalingNan32}). */
  public static final String PRELUDE_TYPE_SIGNALING_NAN32 = ":org/stvnadore/prelude/ieee754/bits/SignalingNan32";

  /** Canonical FQNI for 32-bit bit-exact IEEE-754 bijection union ({@code :org/stvnadore/prelude/ieee754/bits/Ieee754BitExact32}). */
  public static final String PRELUDE_TYPE_IEEE754_BIT_EXACT32 = ":org/stvnadore/prelude/ieee754/bits/Ieee754BitExact32";

  /** Canonical FQNI for 51-bit unsigned quiet-NaN payload integer ({@code :org/stvnadore/prelude/ieee754/bits/QuietNanPayload64}). */
  public static final String PRELUDE_TYPE_QUIET_NAN_PAYLOAD64 = ":org/stvnadore/prelude/ieee754/bits/QuietNanPayload64";

  /** Canonical FQNI for non-zero 51-bit unsigned signaling-NaN payload integer ({@code :org/stvnadore/prelude/ieee754/bits/SignalingNanPayload64}). */
  public static final String PRELUDE_TYPE_SIGNALING_NAN_PAYLOAD64 = ":org/stvnadore/prelude/ieee754/bits/SignalingNanPayload64";

  /** Canonical FQNI for 64-bit quiet-NaN product tuple ({@code :org/stvnadore/prelude/ieee754/bits/QuietNan64}). */
  public static final String PRELUDE_TYPE_QUIET_NAN64 = ":org/stvnadore/prelude/ieee754/bits/QuietNan64";

  /** Canonical FQNI for 64-bit signaling-NaN product tuple ({@code :org/stvnadore/prelude/ieee754/bits/SignalingNan64}). */
  public static final String PRELUDE_TYPE_SIGNALING_NAN64 = ":org/stvnadore/prelude/ieee754/bits/SignalingNan64";

  /** Canonical FQNI for 64-bit bit-exact IEEE-754 bijection union ({@code :org/stvnadore/prelude/ieee754/bits/Ieee754BitExact64}). */
  public static final String PRELUDE_TYPE_IEEE754_BIT_EXACT64 = ":org/stvnadore/prelude/ieee754/bits/Ieee754BitExact64";

  // ============================================================================
  // 13. CANONICAL COMPILER IR SUBSTRATE IDENTIFIERS
  // ============================================================================

  /** Canonical FQNI for IR trait constraints tuple ({@code :org/stvnadore/ir/IrTraitConstraints}). */
  public static final String IR_TYPE_TRAIT_CONSTRAINTS = ":org/stvnadore/ir/IrTraitConstraints";

  /** Canonical FQNI for IR registered schema tuple ({@code :org/stvnadore/ir/IrRegisteredSchema}). */
  public static final String IR_TYPE_REGISTERED_SCHEMA = ":org/stvnadore/ir/IrRegisteredSchema";

  /** Canonical FQNI for IR type registry map ({@code :org/stvnadore/ir/IrTypeRegistry}). */
  public static final String IR_TYPE_TYPE_REGISTRY = ":org/stvnadore/ir/IrTypeRegistry";

  /** Canonical FQNI for IR snapshot root document tuple ({@code :org/stvnadore/ir/IrSnapshotDocument}). */
  public static final String IR_TYPE_SNAPSHOT_DOCUMENT = ":org/stvnadore/ir/IrSnapshotDocument";

  /** Canonical FQNI for recursive IR value coproduct union ({@code :org/stvnadore/ir/IrValue}). */
  public static final String IR_TYPE_VALUE = ":org/stvnadore/ir/IrValue";

  // ============================================================================
  // 14. CANONICAL DIAGNOSTIC SYMBOLIC IDENTIFIERS
  // ============================================================================

  /**
   * Symbolic diagnostic identifier emitted when a bare un-sigiled boolean word ({@code true} or
   * {@code false}, case-insensitive) is encountered instead of {@code #TRUE}/{@code #FALSE} or
   * {@code #T}/{@code #F} ({@code E002}).
   *
   * @since 2.0.0
   */
  public static final String ERR_BARE_BOOLEAN_PROHIBITED = "ERR_BARE_BOOLEAN_PROHIBITED";

  /**
   * Symbolic diagnostic identifier emitted when a {@code #CONST} declaration specifies inline
   * {@code { ... }} metadata or a non-nominal schema constructor instead of a named {@code :Type}
   * reference or unadorned {@code :Boolean}, {@code :Int}, {@code :Float}, or {@code :String}
   * ({@code E008}).
   *
   * @since 2.0.0
   */
  public static final String ERR_INLINE_CONST_SCHEMA_PROHIBITED = "ERR_INLINE_CONST_SCHEMA_PROHIBITED";

  /**
   * Symbolic diagnostic identifier emitted when a {@code :package} enclosure block is physically
   * empty ({@code :package :pkg {}}) or contains only private {@code :use} directives with zero
   * {@code :Type} or {@code #CONST} declarations ({@code E002}).
   *
   * @since 2.0.0
   */
  public static final String ERR_EMPTY_PACKAGE_BLOCK = "ERR_EMPTY_PACKAGE_BLOCK";

  // ============================================================================
  // 15. BUNDLED SYSTEM SCHEMAS, EXTENSIONS & REPOSITORY CONTROL-PLANE TOKENS
  // ============================================================================

  /** Canonical document {@code #name} of the standard library prelude ({@code prelude}). */
  public static final String PRELUDE_NAME = "prelude";

  /** Reserved system {@code #domain} of the standard library prelude ({@code stvn_core}). */
  public static final String DOMAIN_STVN_CORE = "stvn_core";

  /** Canonical filename of the standard library prelude ({@code prelude.stvn_core.stvn_d}). */
  public static final String PRELUDE_FILENAME = "prelude.stvn_core.stvn_d";

  /** Canonical document {@code #name} of the bundled repository control-plane schema ({@code repo_api_v1}). */
  public static final String REPO_API_V1_NAME = "repo_api_v1";

  /** Reserved system {@code #domain} of the bundled repository control-plane schema ({@code stvn_repo}). */
  public static final String DOMAIN_STVN_REPO = "stvn_repo";

  /** Canonical filename of the bundled repository control-plane schema ({@code repo_api_v1.stvn_repo.stvn_d}). */
  public static final String REPO_API_V1_FILENAME = "repo_api_v1.stvn_repo.stvn_d";

  /** Canonical package path of the bundled repository control-plane schema ({@code :org/stvnadore/repo/v1}). */
  public static final String REPO_API_V1_PACKAGE = ":org/stvnadore/repo/v1";

  /** Canonical constant FQNI prefix of the bundled repository control-plane schema ({@code #org/stvnadore/repo/v1/}). */
  public static final String CONST_PREFIX_REPO_API_V1 = "#org/stvnadore/repo/v1/";

  /** Canonical file extension for hermetic textual payload documents ({@code .stvn}). */
  public static final String EXT_STVN = ".stvn";

  /** Canonical file extension for modular textual payload documents ({@code .stvn_i}). */
  public static final String EXT_STVN_I = ".stvn_i";

  /** Canonical file extension for hermetic textual definitions schemas ({@code .stvn_d}). */
  public static final String EXT_STVN_D = ".stvn_d";

  /** Canonical file extension for modular textual definitions schemas ({@code .stvn_di}). */
  public static final String EXT_STVN_DI = ".stvn_di";

  /** Canonical file extension for hermetic binary payload frames ({@code .stvn_b}). */
  public static final String EXT_STVN_B = ".stvn_b";

  /** Canonical file extension for hermetic binary definitions frames ({@code .stvn_bd}). */
  public static final String EXT_STVN_BD = ".stvn_bd";

  /** Enum tag for {@code :Boolean} in {@code :org/stvnadore/repo/v1/SymbolRootKind} ({@code #BOOLEAN}). */
  public static final String ROOT_KIND_TAG_BOOLEAN = "#BOOLEAN";

  /** Enum tag for {@code :Int} in {@code :org/stvnadore/repo/v1/SymbolRootKind} ({@code #INT}). */
  public static final String ROOT_KIND_TAG_INT = "#INT";

  /** Enum tag for {@code :Float} in {@code :org/stvnadore/repo/v1/SymbolRootKind} ({@code #FLOAT}). */
  public static final String ROOT_KIND_TAG_FLOAT = "#FLOAT";

  /** Enum tag for {@code :String} in {@code :org/stvnadore/repo/v1/SymbolRootKind} ({@code #STRING}). */
  public static final String ROOT_KIND_TAG_STRING = "#STRING";

  /** Enum tag for {@code :TimeEpoch} in {@code :org/stvnadore/repo/v1/SymbolRootKind} ({@code #TIME_EPOCH}). */
  public static final String ROOT_KIND_TAG_TIME_EPOCH = "#TIME_EPOCH";

  /** Enum tag for {@code :DateTime} in {@code :org/stvnadore/repo/v1/SymbolRootKind} ({@code #DATE_TIME}). */
  public static final String ROOT_KIND_TAG_DATE_TIME = "#DATE_TIME";

  /** Enum tag for {@code :Enum} in {@code :org/stvnadore/repo/v1/SymbolRootKind} ({@code #ENUM}). */
  public static final String ROOT_KIND_TAG_ENUM = "#ENUM";

  /** Enum tag for {@code :Tuple} in {@code :org/stvnadore/repo/v1/SymbolRootKind} ({@code #TUPLE}). */
  public static final String ROOT_KIND_TAG_TUPLE = "#TUPLE";

  /** Enum tag for {@code :Option} in {@code :org/stvnadore/repo/v1/SymbolRootKind} ({@code #OPTION}). */
  public static final String ROOT_KIND_TAG_OPTION = "#OPTION";

  /** Enum tag for {@code :Either} in {@code :org/stvnadore/repo/v1/SymbolRootKind} ({@code #EITHER}). */
  public static final String ROOT_KIND_TAG_EITHER = "#EITHER";

  /** Enum tag for {@code :Union} in {@code :org/stvnadore/repo/v1/SymbolRootKind} ({@code #UNION}). */
  public static final String ROOT_KIND_TAG_UNION = "#UNION";

  /** Enum tag for {@code :Seq} in {@code :org/stvnadore/repo/v1/SymbolRootKind} ({@code #SEQ}). */
  public static final String ROOT_KIND_TAG_SEQ = "#SEQ";

  /** Enum tag for {@code :Set} in {@code :org/stvnadore/repo/v1/SymbolRootKind} ({@code #SET}). */
  public static final String ROOT_KIND_TAG_SET = "#SET";

  /** Enum tag for {@code :Map} in {@code :org/stvnadore/repo/v1/SymbolRootKind} ({@code #MAP}). */
  public static final String ROOT_KIND_TAG_MAP = "#MAP";

  /**
   * Symbolic diagnostic identifier emitted at repository Gate 2 when a schema omits mandatory
   * {@code :meta}, {@code #name}, or {@code #domain} identity or diverges from filename stem slot 0 ({@code E031}).
   *
   * @since 2.1.0
   */
  public static final String ERR_SCHEMA_IDENTITY_MISMATCH = "ERR_SCHEMA_IDENTITY_MISMATCH";

  /**
   * Symbolic diagnostic identifier emitted at repository Gate 2 when declared {@code #domain}
   * diverges from filename stem slot 1 on a two-stem {@code <name>.<domain>.stvn_d} schema ({@code E033}).
   *
   * @since 2.1.0
   */
  public static final String ERR_DOCUMENT_DOMAIN_MISMATCH = "ERR_DOCUMENT_DOMAIN_MISMATCH";

  /**
   * Symbolic diagnostic identifier emitted when a binary schema upload uses an identity strategy
   * other than Strategy {@code 0x08} ({@code SelfDescribingSchema}) ({@code E028}).
   *
   * @since 2.1.0
   */
  public static final String ERR_UNSUPPORTED_STRATEGY = "ERR_UNSUPPORTED_STRATEGY";

  /**
   * Symbolic diagnostic identifier emitted on malformed binary wire payloads ({@code E028}).
   *
   * @since 2.1.0
   */
  public static final String ERR_MALFORMED_PAYLOAD = "MALFORMED_PAYLOAD";

  /**
   * Symbolic diagnostic identifier emitted on empty or structurally invalid schema payloads ({@code E002}).
   *
   * @since 2.1.0
   */
  public static final String ERR_MALFORMED_SCHEMA = "ERR_MALFORMED_SCHEMA";
}
