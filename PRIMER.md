# STVN Technology Primer: Foundations of Value-Oriented Notation

## For Engineers Transitioning from JSON, EDN, Protocol Buffers, and YAML to STVN

This document serves as an in-depth technical onboarding guide for software engineers, language implementers, and system architects transitioning to Strongly Typed Value Notation (STVN). It details the theoretical foundations, type system design, lexical grammar, runtime mechanics, and Value-Oriented Programming (VOP) models implemented in `stvnadore-core`.

---

**Table of Contents**

<!-- TOC -->
* [STVN Technology Primer: Foundations of Value-Oriented Notation](#stvn-technology-primer-foundations-of-value-oriented-notation)
  * [For Engineers Transitioning from JSON, EDN, Protocol Buffers, and YAML to STVN](#for-engineers-transitioning-from-json-edn-protocol-buffers-and-yaml-to-stvn)
  * [1. The Dual-Track Lexical Architecture](#1-the-dual-track-lexical-architecture)
    * [1.1 Type Track (`:`) vs. Value Track (`#`)](#11-type-track--vs-value-track-)
    * [1.2 Typed Compile-Time Constants in `:defs`](#12-typed-compile-time-constants-in-defs)
    * [1.3 Hierarchical Path-Delimited Identifiers](#13-hierarchical-path-delimited-identifiers)
    * [1.4 Package Enclosures (`:package`) and Scoped Use (`:use`)](#14-package-enclosures-package-and-scoped-use-use)
    * [1.5 Single-Pass Lexing and Zero-Lookahead Disambiguation](#15-single-pass-lexing-and-zero-lookahead-disambiguation)
    * [1.6 Whitespace Discipline, Zero-Tab Invariant & Canonical AST Printers](#16-whitespace-discipline-zero-tab-invariant--canonical-ast-printers)
  * [2. Algebraic Data Types & The 10 Inference Rules (Rules A–J)](#2-algebraic-data-types--the-10-inference-rules-rules-aj)
    * [2.1 Product Types (`:Tuple`) vs. Bare Value Variant Syntax](#21-product-types-tuple-vs-bare-value-variant-syntax)
    * [2.2 Sum Types (`:Option`, `:Either`, `:Union`, `:Enum`)](#22-sum-types-option-either-union-enum)
    * [2.3 The Type-Directed Unification Engine (`canMatch`)](#23-the-type-directed-unification-engine-canmatch)
    * [2.4 Union Branch Disambiguation & Ambiguity Governance](#24-union-branch-disambiguation--ambiguity-governance)
    * [2.5 Exhaustive Specification of Inference Rules A through J](#25-exhaustive-specification-of-inference-rules-a-through-j)
  * [3. The Tripartite Temporal Model](#3-the-tripartite-temporal-model)
    * [3.1 Eliminating Temporal Conflation](#31-eliminating-temporal-conflation)
    * [3.2 Physical Instant: `{ #offset } :DateTime`](#32-physical-instant--offset--datetime)
    * [3.3 Civil Wall-Clock Schedule: `{ #zoned } :DateTime`](#33-civil-wall-clock-schedule--zoned--datetime)
    * [3.4 Compliance & Audit Record: `{ #audited } :DateTime`](#34-compliance--audit-record--audited--datetime)
    * [3.5 Physical Epoch Counters (`:TimeEpoch`)](#35-physical-epoch-counters-timeepoch)
    * [3.6 Tripartite Invariant Matrix](#36-tripartite-invariant-matrix)
  * [4. Arbitrary Bit-Width Numeric Systems](#4-arbitrary-bit-width-numeric-systems)
    * [4.1 Non-Power-of-Two Integer Semantics (`{ #size n } :Int`, `{ #unsigned #size n } :Int`)](#41-non-power-of-two-integer-semantics--size-n--int--unsigned-size-n--int)
    * [4.2 Mathematical Bounds and High-Bit Mask Validation](#42-mathematical-bounds-and-high-bit-mask-validation)
    * [4.3 Exact Financial Decimals (`{ #exact } :Float`) vs. IEEE 754 (`{ #size 32 } :Float`, `:Float`)](#43-exact-financial-decimals--exact--float-vs-ieee-754--size-32--float-float)
  * [5. Immutability, Collections & Invertible Maps](#5-immutability-collections--invertible-maps)
    * [5.1 Sequenced Collection Semantics (`SequencedSet`, `SequencedMap`)](#51-sequenced-collection-semantics-sequencedset-sequencedmap)
    * [5.2 The Base Collection Types & Boundary Modifiers](#52-the-base-collection-types--boundary-modifiers)
    * [5.3 Dual-Set Invariant in Invertible Maps (`{ #invertible } :Map`)](#53-dual-set-invariant-in-invertible-maps--invertible--map)
    * [5.4 Trait Capability Calculus & Capability Bubbling](#54-trait-capability-calculus--capability-bubbling)
  * [6. Multi-Line Strings & Nested STVN Containment](#6-multi-line-strings--nested-stvn-containment)
    * [6.1 String Presentation Styles](#61-string-presentation-styles)
    * [6.2 Fenced Multi-Line Strings for STVN Containing STVN](#62-fenced-multi-line-strings-for-stvn-containing-stvn)
    * [6.3 Indentation Control with `#preserveIndent`](#63-indentation-control-with-preserveindent)
  * [7. Soundness Boundaries, Monadic Diagnostics & The Null Loophole](#7-soundness-boundaries-monadic-diagnostics--the-null-loophole)
    * [7.1 The 3-Tier Codebase Soundness Model](#71-the-3-tier-codebase-soundness-model)
    * [7.2 Intercepting the Optional Null Loophole](#72-intercepting-the-optional-null-loophole)
    * [7.3 DiagnosticBag Accumulation, Coordinate Spans & Partial AST Recovery](#73-diagnosticbag-accumulation-coordinate-spans--partial-ast-recovery)
  * [8. Standard Library Prelude Reference](#8-standard-library-prelude-reference)
    * [8.1 Built-in Prelude Nominal Types](#81-built-in-prelude-nominal-types)
    * [8.2 Security Considerations: Case-Explicit `:Sha256LowerCase` / `:Sha256MixedCase` Adoption](#82-security-considerations-case-explicit-sha256lowercase--sha256mixedcase-adoption)
<!-- TOC -->

---

## 1. The Dual-Track Lexical Architecture

In traditional formats (JSON, YAML, EDN), type information is either absent, embedded as unstructured string tags, or defined in external schema files disconnected from runtime payloads. STVN solves this by introducing a physical lexical partition between the **Type Track** and the **Value (Variable) Track**.

### 1.1 Type Track (`:`) vs. Value Track (`#`)

```stvn
// response.http.stvn
{
  :meta {
    #name "response"
    #domain "http"
    #kind #BODY
  }
  :defs {
    :RetryCount  { #unsigned #size 8 } :Int
    #MAX_RETRIES :RetryCount 3
    :StatusCode  { #unsigned #size 16 } :Int
    :Response    :Tuple( :StatusCode :Option(:String) )
  }
  :type :Response
  :body ( 200 #Some "Success" )
}
```

* **The Colon Sigil (`:`) — Type Track:** Reserved exclusively for structural type constructors, built-in primitives, user-defined nominal type definitions, and top-level block keywords (`:meta`, `:defs`, `:type`, `:body`, `:include`, `:package`, `:use`). Colons must **always** attach as a leading prefix to an identifier. A bare colon token `:` or an infix JSON-style key-value separator (`key: "value"`) is a fatal lexical error.
* **The Hash Sigil (`#`) — Value Track:** Reserved exclusively for value-level symbols, boolean literals (`#TRUE`, `#FALSE`, `#T`, `#F`), sum type variant constructors (`#Some`, `#None`, `#Left`, `#Right`, `#S`, `#N`, `#L`, `#R`), union branch selectors (`#1`, `#2`), enum domain constants (`#HTTP`, `#HTTPS`), metadata constraint flags (`#minIncl`, `#regex`), and compile-time constants in `:defs`.

### 1.2 Typed Compile-Time Constants in `:defs`

Under VOP Law 2 (`E008` / `ERR_INLINE_CONST_SCHEMA_PROHIBITED`), constants in `:defs` bind the value sigil (`#`) to either a **defined nominal type identifier** or one of the **four unadorned self-grounding scalar primitives** (`:Boolean`, `:Int`, `:Float`, `:String`). Inline metadata blocks (`{ ... }`), inline composite constructors (`:Tuple`, `:Seq`, `:Set`, `:Map`, `:Option`, `:Either`, `:Union`, `:Enum`), and bare temporal primitives (`:TimeEpoch`, `:DateTime`) are prohibited on `#CONST` declarations and must be bound as named `:Type` declarations first:

```stvn
// retry_policy.net.stvn_d
{
  :meta {
    #name "retry_policy"
    #domain "net"
    #kind #DEFS
  }
  :defs {
    :RetryCount { #unsigned #size 8 } :Int
    :Hostname   { #minSize 1 #maxSize 253 #regex "^[a-z.]+$" } :String
    :ByteMask   :Seq( :RetryCount )
    #MAX_RETRY  :RetryCount 3
    #API_HOST   :Hostname "api.internal.net"
    #TIMEOUT_MS :Int 5000
    #EMPTY_MASK :ByteMask [ 0 0 0 0 ]
  }
}
```

* **Payload Substitution:** Referencing `#MAX_RETRY` in `:body` or within another constant expression in `:defs` instructs the compiler to execute deterministic compile-time value substitution.
* **Lexical Soundness:** Nominal type identifiers (`:`) cannot appear in constant declaration position. Value keywords (`#`) cannot appear as nominal type names.
* **Zero-Shadowing:** Redefining a constant or type name within the same scope emits compile-time diagnostic `E006` (`ERR_DUPLICATE_DEF` / `NAMESPACE_COLLISION`).

### 1.3 Hierarchical Path-Delimited Identifiers

STVN natively supports forward-slash (`/`) path-delimited identifiers across definition and value spaces without requiring complex package import hierarchies:

* **Type Path Syntax:** `:net/http/Status`, `:org/example/telemetry/Header` *(Note: `:org/stvnadore/*` is reserved exclusively for bundled runtime schemas — `:org/stvnadore/prelude/*` and `:org/stvnadore/repo/v1` — under `E037` / `ERR_RESERVED_PACKAGE_PROHIBITED`.)*
* **Value Path Syntax:** `#net/http/OK`, `#net/http/NotFound`, `#status/v1/ACTIVE`

The leading sigil attaches only to the first segment (e.g., `:net/http/Status`). Infix colons (e.g., `:net:http:Status`) are strictly prohibited. The compiler treats `:net/http/Status` and `:Status` as distinct, non-interchangeable nominal types.

### 1.4 Package Enclosures (`:package`) and Scoped Use (`:use`)

STVN supports modular namespace organization inside single documents via `:package` enclosures and scoped `:use` directives:

```stvn
// service_config.net.stvn_d
{
  :meta {
    #name "service_config"
    #domain "net"
    #kind #DEFS
  }
  :defs {
    :package :org/example/net {
      :Port { #unsigned #size 16 #minIncl 1 } :Int
      #DEFAULT_PORT :Port 8080
    }
    :package :org/example/service {
      :use [ :org/example/net { #strip } ]
      :Config :Tuple( :Port :Boolean )
    }
  }
}
```

* **LHS FQNI Expansion:** Definitions inside `:package :Prefix { ... }` automatically expand on the LHS to `:Prefix/Name` and `#Prefix/NAME`.
* **Scope Isolation:** Directives in `:use` inside a package enclosure are isolated to that enclosure. Root `:defs` `:use` directives apply document-globally.
* **Hermetic Standalone Document Tier (`.stvn`, `.stvn_d`):** Flat payload and schema documents prohibit `:include` statements to preserve hermetic runtime integrity. Modular `.stvn_di` schema graphs project into human-readable 2-space hermetic `.stvn_d` schemas with verified SHA-256 preimage equivalence via `StvnSchemaFlattener.projectPrettySchema` and `StvnCatalogSchemaValidator.prepareForPublication`.

### 1.5 Single-Pass Lexing and Zero-Lookahead Disambiguation

Because type constructors and value literals are cleanly segregated by their leading prefix sigils (`:` vs `#`), the lexer and parser operate in a single pass without lookahead or backtracking.

### 1.6 Whitespace Discipline, Zero-Tab Invariant & Canonical AST Printers

STVN enforces strict lexical whitespace discipline to ensure consistent formatting across editors, compilers, and build tools:

1. **Permissible Whitespace:** Only standard ASCII spaces (`U+0020`), carriage returns (`\r`), and line feeds (`\n`) are permitted as structural whitespace.
2. **Strict Zero-Tab Invariant:** Raw tab characters (`\t`, `U+0009`) are strictly forbidden in STVN document structure outside closed tagged fenced string bodies (`E001` / `ERR_TAB_CHARACTER_FORBIDDEN`). Tab characters within single-line string literals must be escaped as `\t`.
3. **Canonical AST Printers:** `AstPrettyPrinter` serializes pure-IR documents and value trees with canonical 2-space indentation and long-form keywords (`#TRUE`, `#FALSE`, `#Some`, `#None`). `AstCompactPrinter` emits minimal single-line text with short-form keywords (`#T`, `#F`, `#S`, `#N`).
4. **String Capacity Governance:** Unadorned `:String` schemas default to `#minSize 0` and `StvnVocabulary.DEFAULT_MAX_SIZE` (`16,777,216` Unicode scalar values). Explicit `#minSize` and `#maxSize` facets operate in CPU-bias-free `BigInteger` expression space, while binary and UTF-8 wire decoders enforce `StvnVocabulary.MAX_WIRE_UTF8_FRAME_BYTES` (`67,108,864` bytes).

---

## 2. Algebraic Data Types & The 10 Inference Rules (Rules A–J)

STVN's type system is built on Algebraic Data Types (ADTs), dividing composite data into **Product Types** and **Sum Types**.

### 2.1 Product Types (`:Tuple`) vs. Bare Value Variant Syntax

* **Product Type (`:Tuple`):** Represents heterogeneous fixed-size ordered structural sequences. Enclosed strictly in parentheses: `( "localhost" 8080 #TRUE )`.
* **Bare Value Variant Syntax:** Sum variant constructors (`#Some`, `#None`, `#Left`, `#Right`, `#1`, `#2`) apply directly to trailing payload values **without parentheses**:
  ```stvn
  // variant_demo.adt.stvn
  {
    :meta {
      #name "variant_demo"
      #domain "adt"
      #kind #BODY
    }
    :type :Tuple( :Option(:String) :Either(:String :Int) :Union(:Int :String) )
    :body (
      #Some "text"      // VALID: Bare scalar payload
      #Right 42         // VALID: Bare scalar payload
      #1 1024           // VALID: Bare scalar payload
    )
  }
  ```
* **Strict Product Demarcation:** In STVN, parentheses `( ... )` strictly construct `:Tuple` instances. They are never function-call delimiters:
  ```stvn
  // Given schema: :Option( { #unsigned } :Int )
  #Some ( 42 )      // FATAL: Type mismatch (Expected Integer, got Tuple)
  #Some 42          // VALID: Scalar integer matches { #unsigned } :Int

  // Given schema: :Option( :Tuple( { #unsigned } :Int ) )
  #Some ( 42 )      // VALID: 1-element tuple matches :Tuple( { #unsigned } :Int )
  ```

### 2.2 Sum Types (`:Option`, `:Either`, `:Union`, `:Enum`)

* **`:Option( T )`**: Optional wrapper representing presence (`#Some v` / `#S v`) or absence (`#None` / `#N`).
* **`:Either( L R )`**: Disjoint union with right-side bias (`#Left v` / `#L v` vs. `#Right v` / `#R v`).
* **`:Union( T1 T2 ... Tn )`**: N-way disjoint variant plane using 1-based index selectors (`#1`, `#2`, ... `#n`).
* **`:Enum[ #A #B #C ]`**: Bounded set of nominal keyword constants.

### 2.3 The Type-Directed Unification Engine (`canMatch`)

The type resolver unifies incoming tokens with schemas using recursive structural matching:

Live Link: [The Type-Directed Unification Engine (`canMatch`)](https://mermaid.live/view#pako:eNpdkstOw0AMRX_F8gqkSUVCW0IWVEBBYgFC0A0wLKzEbUZKZipnJlCi_jtKSnktbd1zrhfuMHcFY4bLyr3lJYmHxVyLtgAA5y8ac7K35PNyBgdNXnJNd65gBS1Vi82aFVTGs1B1qPEVougMLjqNNw08hhr6wEzjdq-7gCgCjU_caByyly8aHzgP0piWqw1wS1Ugz2CsZYGWxJD1jcbXf4o792WYdxrvxdTGm5bhsaQ1w-7cX73zHTTsv7uvhm4fxMJCAv_q2MdNU_8hrn-Ia6qaHkGFKzEFZl4CK6xZaupH7HqVRl9yzRoz0ChchPcod5UTjdpuUeGa7LNz9Z4WF1YlZsverTCsC_I8N7QS-omwLVguXbAes8lgwKzDd8zSZDQ-SpN0GseTeHp8MlW4wSyOx6NxkqbxcZwk09PJabxV-DF0Ho3Sk4lCLox3crv7geEVtp_yaKS8)

TinyURL Link: [The Type-Directed Unification Engine (`canMatch`)](https://tinyurl.com/mtdd985n)

```mermaid
flowchart TD
    A["canMatch? (schemaNode, valType, literal)"] --> B{"Is Sum Type?"}
    B -- "Yes" --> C["Recursively evaluate inner variants"]
    B -- "No" --> D{"Primitive Shape Match?"}
    D -- "Matches" --> E["Return True"]
    D -- "Mismatches" --> F["Return False"]
```

### 2.4 Union Branch Disambiguation & Ambiguity Governance

When a `:Union` contains structurally disjoint branches (for example, `:Union( :Int :String :Boolean )`), untagged values infer their unique matching branch automatically (Rule C). When two or more branches overlap in domain (for example, `:Union( :Int { #minIncl 0 #maxExcl 1000 } :Int )`), an untagged value conforming to multiple branches is rejected at compile time with `E024` (`ERR_AMBIGUOUS_SUM_INFERENCE` / `UNION_BRANCH_AMBIGUOUS`), requiring an explicit 1-based `#1` or `#2` branch selector (Rule I).

### 2.5 Exhaustive Specification of Inference Rules A through J

STVN decoders support implicit tagging for sum types when payload values are unambiguous.

```stvn
// -----------------------------------------------------------------------------
// RULE A: Implied Option #Some
// Schema: :Option( { #unsigned } :Int )
42                     // Inferred as: #Some 42

// -----------------------------------------------------------------------------
// RULE B: Implied Either #Right
// Schema: :Either( :String :Int )
100                    // Inferred as: #Right 100

// -----------------------------------------------------------------------------
// RULE C: Implied Union Branch
// Schema: :Union( :Int :String :Boolean )
"text"                 // Inferred as: #2 "text"

// -----------------------------------------------------------------------------
// RULE D: Ambiguity Resolution
// If an untagged literal matches both an explicit tag token and an inner scalar,
// explicit tagging is mandatory.
// Schema: :Option( :String )
"#None"                // FATAL: Ambiguous payload. Must write #Some "#None" or #None.

// -----------------------------------------------------------------------------
// RULE E: Asymmetric Non-Inferability (#Left and #None NEVER inferred)
// Schema: :Either( :String :Int )
"error"                // FATAL: String matches :Left, but #Left is never inferred.
#Left "error"          // VALID: Explicit tag provided.

// -----------------------------------------------------------------------------
// RULE F: Compositional Inference Traversal
// Schema: :Seq( :Option( :Either( :String :Float ) ) )
[ 42.5 ]               // Inferred as: [ #Some #Right 42.5 ]

// -----------------------------------------------------------------------------
// RULE G: Union 1-Based Indexing
// Schema: :Union( :Int :String )
#1 42                  // VALID: Selects branch 1 (:Int)
#0 42                  // FATAL: #0 is illegal
#3 42                  // FATAL: Index exceeds branch count

// -----------------------------------------------------------------------------
// RULE H: Two-Branch Union vs. Either
// :Union( :String :Int ) allows implicit bidirectional matching (Rule C).
// :Either( :String :Int ) is right-biased and requires explicit #Left for string.

// -----------------------------------------------------------------------------
// RULE I: Intersection Cluster Disabling
// If an untagged value matches multiple variants, implicit resolution is disabled.
// Explicit tagging (#1 or #2) is mandatory.

// -----------------------------------------------------------------------------
// RULE J: Semantic Guard Tracking
// If a tag is valid but violates a localized constraint (e.g. #regex), the node
// lowers into an error diagnostic frame (StvnDiagnostic) without crashing the AST.
```

---

## 3. The Tripartite Temporal Model

### 3.1 Eliminating Temporal Conflation

Traditional serialization formats conflate physical timeline instants with civil wall-clock schedule times, causing catastrophic timezone conversion bugs and Daylight Saving Time (DST) data corruption. STVN partitions temporal representations into mathematically orthogonal domains. In STVN 2.0.0, `:DateTime` and `:TimeEpoch` are elevated base primitive types.

* **`:DateTime`** requires exactly one mode facet: `{ #offset }`, `{ #zoned }`, or `{ #audited }`. Omitting the mode emits `E008` (`ERR_MISSING_TEMPORAL_FACET` / `ERR_DATETIME_MODE_INVALID`).
* **`:TimeEpoch`** requires exactly one bare scale flag: `{ #s }`, `{ #ms }`, `{ #us }`, or `{ #ns }`. Omitting the scale emits `E008` (`ERR_MISSING_TEMPORAL_FACET` / `ERR_TEMPORAL_SCALE_MISSING`).

Purged 1.x prelude aliases (such as `:org/stvnadore/prelude/DateTimeOffset`) trigger `E030` (`ERR_PRELUDE_ALIAS_PURGED` / `ERR_UNKNOWN_TYPE`).

### 3.2 Physical Instant: `{ #offset } :DateTime`

* **Domain:** Absolute point on the physical timeline associated with a fixed UTC presentation offset.
* **Syntax:** ISO-8601 string with mandatory UTC offset (`Z` or `±HH:mm`): `"2026-03-15T08:00:00-05:00"`.
* **Invariant:** **Zone brackets `[...]` are prohibited.** Supplying an IANA zone (e.g., `"2026-03-15T08:00:00-05:00[America/Chicago]"`) fails closed with `E028` (`TEMPORAL_ZONE_IN_OFFSET`).
* **Binary Footprint:** 12 bytes `(epoch_utc_nanos: i64, offset_seconds: i32)`.

### 3.3 Civil Wall-Clock Schedule: `{ #zoned } :DateTime`

* **Domain:** Future-scheduled human wall-clock time within a political IANA timezone jurisdiction.
* **Syntax:** Local ISO-8601 timestamp with bracketed IANA zone: `"2026-03-15T08:00:00[America/Chicago]"`.
* **Invariant 1 (No Static Offsets):** Numerical offsets or `Z` are prohibited (`E019` / `TEMPORAL_OFFSET_IN_ZONED`). The physical offset is computed dynamically via IANA `ZoneRules`.
* **Invariant 2 (DST Spring-Forward Rejection):** Timestamps falling into non-existent DST transition gaps (e.g., `"2026-03-08T02:30:00[America/Chicago]"`) are strictly rejected with `E022` (`TEMPORAL_DST_GAP_LITERAL`).
* **Binary Footprint:** 10 bytes `(local_nanos: i64, zone_dict_id: u16)`.

### 3.4 Compliance & Audit Record: `{ #audited } :DateTime`

* **Domain:** Immutable legal/financial audit record proving both the observed UTC instant and the legal jurisdiction of execution.
* **Syntax:** Dual-token string with both UTC offset and bracketed IANA zone: `"2026-03-15T08:00:00-05:00[America/Chicago]"`.
* **Invariant (Compile-Time Consistency Check):** The compiler evaluates $\text{offset} \in \text{ZoneRules}(\text{zoneId}).\text{getValidOffsets}(\text{localTime})$. Contradictory offsets (e.g., specifying `-07:00` for Chicago in CDT) fail compilation immediately with `E021` (`TEMPORAL_AUDITED_MISMATCH`).
* **Binary Footprint:** 14 bytes `(local_nanos: i64, offset_seconds: i32, zone_dict_id: u16)`.

### 3.5 Physical Epoch Counters (`:TimeEpoch`)

* `{ #s } :TimeEpoch`: Signed 64-bit seconds since Unix epoch (`1970-01-01T00:00:00Z`).
* `{ #ms } :TimeEpoch`: Signed 64-bit milliseconds since Unix epoch.
* `{ #us } :TimeEpoch`: Signed 64-bit microseconds since Unix epoch.
* `{ #ns } :TimeEpoch`: Signed 128-bit wire / arbitrary-precision IR nanoseconds since Unix epoch.

### 3.6 Tripartite Invariant Matrix

| Attribute                  | `{ #offset } :DateTime`                 | `{ #zoned } :DateTime`                 | `{ #audited } :DateTime`                 |
|:---------------------------|:----------------------------------------|:---------------------------------------|:-----------------------------------------|
| **Domain**                 | Physical Instant                        | Civil Wall-Clock                       | Regulatory Audit                         |
| **Literal Grammar**        | `"YYYY-MM-DDTHH:mm:ss±HH:mm"`           | `"YYYY-MM-DDTHH:mm:ss[Zone]"`          | `"YYYY-MM-DDTHH:mm:ss±HH:mm[Zone]"`      |
| **UTC Offset**             | **Mandatory**                           | **Prohibited**                         | **Mandatory**                            |
| **Zone Bracket (`[...]`)** | **Prohibited**                          | **Mandatory**                          | **Mandatory**                            |
| **Offset Verification**    | N/A                                     | Derived dynamically                    | **Validated at Compile Time**            |
| **DST Gap Rejection**      | N/A                                     | **Strictly Rejected**                  | **Strictly Rejected**                    |
| **Wire Footprint**         | 12 Bytes                                | 10 Bytes                               | 14 Bytes                                 |

---

## 4. Arbitrary Bit-Width Numeric Systems

### 4.1 Non-Power-of-Two Integer Semantics (`{ #size n } :Int`, `{ #unsigned #size n } :Int`)

STVN supports arbitrary positive bit-widths ($n \ge 1$), eliminating hardware-constrained integer waste:

* **Signed Integers (`{ #size n } :Int`):** Half-open range $[-2^{n-1}, 2^{n-1})$ (inclusive span $[-2^{n-1}, 2^{n-1}-1]$; e.g., `{ #size 8 } :Int`, `{ #size 16 } :Int`, `{ #size 64 } :Int`).
* **Unsigned Integers (`{ #unsigned #size n } :Int`):** Half-open range $[0, 2^n)$ (inclusive span $[0, 2^n-1]$; e.g., `{ #unsigned #size 8 } :Int`, `{ #unsigned #size 16 } :Int`, `{ #unsigned #size 49 } :Int`).
* **Discrete Half-Open Intervals $[minIncl, maxExcl)$:** Discrete types (`:Int`, `{ #exact } :Float`, `:TimeEpoch`, and `:DateTime`) mandate half-open intervals. The compiler prohibits `#maxIncl` and `#minExcl` on discrete types with `E011` (`ERR_DISCRETE_BOUND_KIND_PROHIBITED`), and rejects empty or inverted intervals where $minIncl \ge maxExcl$ with `E009` (`ERR_EMPTY_INTERVAL_DOMAIN` / `INVALID_NUMERIC_RANGE`).
* **Overflow & Bound Validation:** Integer literals exceeding declared bit-width capacity emit `E009` (`ERR_INTEGER_OVERFLOW`), whereas values violating `#minIncl` / `#maxExcl` interval bounds emit `E012` (`ERR_CONSTRAINT_VIOLATION`) during lowering (and throw `StvnIntegerOverflowException` / `MalformedPayloadException` at direct mapper boundaries). Negative literals assigned to unsigned integers fail immediately.
* **Universal Unsigned Zero (`0`):** Negative-signed zero literals across all four radices (`-0`, `-0x0`, `-0b0`, `-0o0`) are prohibited on both signed and unsigned `:Int`, `:TimeEpoch`, and all integer metadata facets (`E009` `ERR_INVALID_NUMERIC_LITERAL`).

### 4.2 Mathematical Bounds and High-Bit Mask Validation

In binary encoding (`.stvn_b`), $n$-bit integers occupy $B = \lceil n/8 \rceil$ bytes:

$$\text{Containment Bytes } B = \lfloor (n + 7) / 8 \rfloor$$

To prevent malicious payload tampering and undefined state attacks, binary decoders execute high-bit mask verification:

$$\text{Valid Mask} = (1 \ll (n \bmod 8)) - 1 \quad (\text{for } n \bmod 8 \ne 0)$$

If any unused upper bit in the most significant byte is non-zero, decoders reject the payload with `StvnCorruptedBitPatternException`.

### 4.3 Exact Financial Decimals (`{ #exact } :Float`) vs. IEEE 754 (`{ #size 32 } :Float`, `:Float`)

* `{ #size 32 } :Float` / `:Float`: Finite IEEE-754 floating-point numbers (`NaN`, `±Infinity`, signed `-0.0`, and subnormal magnitudes rounding to `±0.0` are strictly prohibited with `E009` `ERR_INVALID_NUMERIC_LITERAL` at compile time and `StvnCorruptedBitPatternException` / `MalformedPayloadException` at wire and host boundaries). Continuous `:Float` intrinsically defaults to 64-bit double precision and defaults to `#equatable #FALSE` due to binary floating-point approximation hazards.
* `{ #exact } :Float`: Arbitrary-precision finite decimal arithmetic (mapped to Java `BigDecimal` with unsigned `0.0`), guaranteeing exact representations for currency and ledger systems.
* **IEEE-754 & RFC 8259 JSON Interchange Bridge (`:org/stvnadore/prelude/ieee754` & `:org/stvnadore/prelude/ieee754/bits`):** When an external boundary requires RFC 8259 JSON `-0.0` preservation (`#NEGATIVE_ZERO` without `NaN` or `±Infinity`), collapsed IEEE-754 sentinels (`#NEGATIVE_INFINITY`, `#NEGATIVE_ZERO`, `#POSITIVE_INFINITY`, `#NAN`), or lossless $2^{32}$ / $2^{64}$ FPU/WASM NaN payload round-trips (`:QuietNan32` / `:SignalingNan32` / `:QuietNan64` / `:SignalingNan64`), import the two Standard Library Prelude IEEE-754 sub-packages (§ 8.1) rather than weakening core `:Float`.

---

## 5. Immutability, Collections & Invertible Maps

### 5.1 Sequenced Collection Semantics (`SequencedSet`, `SequencedMap`)

In JSON and traditional serialization formats, map entry and set ordering is undefined. In STVN:
1. **Positional Determinism:** Encounter order is preserved across lexing, pure-IR construction, binary serialization, and JVM heap mapping.
2. **Absolute Immutability:** Collection values in the Canonical IR ([StvnSet](https://github.com/chaotic3quilibrium/stvnadore-core/blob/main/src/main/java/org/stvnadore/core/ir/StvnValue.java) and [StvnMap](https://github.com/chaotic3quilibrium/stvnadore-core/blob/main/src/main/java/org/stvnadore/core/ir/StvnValue.java)) preserve deterministic insertion order inside deeply immutable unmodifiable lists, mapping cleanly to Java 21 `SequencedSet` and `SequencedMap`.

### 5.2 The Base Collection Types & Boundary Modifiers

In STVN 2.0.0, collection types compose orthogonally from base constructors and metadata facets, replacing obsolete compound collection keywords:

| Collection Construct | Canonical 2.0.0 Syntax | Enclosure Syntax | Constraints & Invariants |
|:---|:---|:---|:---|
| **Sequence** | `:Seq( T )` | `[ v1 v2 ... ]` | Ordered sequence of elements of type `T`. |
| **Non-Empty Sequence** | `{ #minSize 1 } :Seq( T )` | `[ v1 v2 ... ]` | Ordered sequence requiring size $\ge 1$. |
| **Set** | `:Set( T )` | `[ v1 v2 ... ]` | Insertion-ordered set. Elements must be unique and `#equatable`. |
| **Non-Empty Set** | `{ #minSize 1 } :Set( T )` | `[ v1 v2 ... ]` | Unique ordered set requiring size $\ge 1$. |
| **Map** | `:Map( K V )` | `{ [ k1 v1 ] [ k2 v2 ] }` | Associative map. Keys must be unique and `#equatable`. |
| **Non-Empty Map** | `{ #minSize 1 } :Map( K V )` | `{ [ k1 v1 ] [ k2 v2 ] }` | Associative map requiring size $\ge 1$. |
| **Invertible Map** | `{ #invertible } :Map( K V )` | `{ [ k1 v1 ] [ k2 v2 ] }` | Invertible map. **Dual-Set Invariant:** Keys AND Values must be unique. |
| **Non-Empty Invertible Map** | `{ #invertible #minSize 1 } :Map( K V )` | `{ [ k1 v1 ] [ k2 v2 ] }` | Invertible map requiring size $\ge 1$. |

### 5.3 Dual-Set Invariant in Invertible Maps (`{ #invertible } :Map`)

`{ #invertible } :Map` establishes a 1-to-1 bidirectional bijection. The compiler enforces that every key is unique and every value is unique. Inserting duplicate values (e.g., `{ [ "a" 10 ] [ "b" 10 ] }`) triggers `E018` (`DUPLICATE_INVERTED_MAP_VALUE`).

### 5.4 Trait Capability Calculus & Capability Bubbling

Traits govern capability states:
* `#equatable`: Type supports deterministic equality and hashing.
* `#comparable`: Type supports total ordinal comparison.

**Capability Bubbling:** Container types (`:Tuple`, `:Seq`, `:Set`, `:Map`, `:Option`, `:Either`, `:Union`) possess `#equatable` or `#comparable` **if and only if all enclosed member types possess that capability**. If any inner element is `#equatable #FALSE`, the entire container loses `#equatable`.

---

## 6. Multi-Line Strings & Nested STVN Containment

### 6.1 String Presentation Styles

STVN 2.0.0 enforces a strict two-tier string literal architecture:
1. **Simple Escaped String:** Single-line double-quoted text (`"Single-line quoted text with escapes \n"`) governed by the 4-Rule Simple-String Escape Bijection (`\"`, `\\`, `\/`, `\b`, `\f`, `\n`, `\r`, `\t`, and `\uXXXX`).
2. **Tagged Fenced Verbatim String (Rule `STR-04`):** Multi-line verbatim string delimited by balanced tags `"""[TAG]` (followed by optional horizontal ASCII spaces and a mandatory newline) and `[TAG]"""`, where `TAG` matches `^[a-zA-Z0-9_-]{1,256}$` (dots `.` are prohibited). Unfenced triple-quoted strings and mismatched fence tags fail closed with `E025` (`FENCE_DELIMITER_MISMATCH`), and legacy directional arrow fences are rejected with `E026` (`ERR_PROHIBITED_FENCE_ARROW`).

### 6.2 Fenced Multi-Line Strings for STVN Containing STVN

When storing an STVN document or schema inside another STVN document (such as in a Content-Addressable Storage `.stvn_cas.stvn` repository envelope), standard escape characters cause severe syntax corruption. Fenced strings solve this with matching boundary tags:

```stvn
// envelope_demo.storage.stvn
{
  :meta {
    #name "envelope_demo"
    #domain "storage"
    #kind #BODY
  }
  :defs {
    :SchemaName :String
    :Payload    { #preserveIndent #TRUE } :String
  }
  :type :Tuple( :SchemaName :Payload )
  :body (
    "network_config.net.stvn_d"
    """[STVN_DOC]
{
  :meta {
    #name "network_config"
    #domain "net"
    #kind #DEFS
  }
  :defs {
    :Port { #unsigned #size 16 #minIncl 1 } :Int
    :Host :String
  }
}[STVN_DOC]"""
  )
}
```

### 6.3 Indentation Control with `#preserveIndent`

* `#preserveIndent #FALSE` (Default — omitted on root `:String` to avoid `W003`): Automatically strips common leading ASCII space (`0x20`) indentation across non-empty lines of tagged fenced strings while preserving horizontal tabs (`0x09`) verbatim.
* `#preserveIndent #TRUE`: Preserves all whitespace, indentation, and newlines (normalized to `\n`) exactly as authored.

---

## 7. Soundness Boundaries, Monadic Diagnostics & The Null Loophole

### 7.1 The 3-Tier Codebase Soundness Model

To guarantee null-soundness without performance degradation, `stvnadore-core` organizes its codebase into three strict architectural tiers:

Live Link: [The 3-Tier Codebase Soundness Model](https://mermaid.live/view#pako:eNpVks1u20AMhF-F4CkFJCOSf6LsoWjjJkEAOzUMpYd0eyC0jC1E2jW4u60dx-9eSK3t9kiAM98MwT1WzjAqfGncr2pNEqC80aItAEA5_K6xrFlgqOB2G1gsNUDWwD1bFgpsYOoMw8Wnx9g0T7YleWUDKXx-LGfLf7YWJJ7Ff9D442SeH81zBTcuWkOyg1LI-oZC7SzMaMfi4eLWBtlBR4DpmqtXn8Ad1U16Rz4kMHeWTF3B1NmfLL529j9KdqRkChZStx1k5la9QI7J58fczyyuJ_kEFlEYHpaw5MqJ8Ql83XSxqDnVON8J0vTju8YnGyT6rvDpWg92E4PGdyjzc_O_6_eRhGxgNvDobNo3_EZNZN8f-cTr5RkmuJLaoAoSOcGWpaVuxH1nqzGsuWWNCjQKm7hNK9c40ajtARPckH12rj2qxcXVGtULNZ4TjBtDgb_UtBI6r7A1LFMXbUA17h1Q7XGLqsgHo8siLyZZNs4mw6tJgjtUWTYajPKiyIZZnk-ux9fZIcG3nnk5KK7GCbKpg5P5n4fr_-7wG5wyzw0)

TinyURL Link: [The 3-Tier Codebase Soundness Model](https://tinyurl.com/7zfa3kka)

```mermaid
flowchart TB
    T3["Tier 3: External and Generated Code (@NullUnmarked - ANTLR Generated Parsers)"]
    T2["Tier 2: Boundary Translation Layers (Entry Null Checks, Fail-Fast, Monadic Conversion)"]
    T1["Tier 1: Primary Logic Core (@NullMarked - Zero Nulls, Pure IR Records, Optionals)"]

    T3 -->|"Untrusted External Input"| T2
    T2 -->|"Guaranteed Non-Null Values and Optionals"| T1
```

* **Tier 1 (Core):** All core logic packages (`org.stvnadore.core.ir`, `validation`, `printer`, `io`). Enforces `@NullMarked`, records, total immutability, and zero `null` usage.
* **Tier 2 (Boundary):** Translation perimeters (`org.stvnadore.core.lowering`, `binary`, `mapper`) that convert untrusted external inputs into verified Tier 1 pure-IR records or monadic diagnostic frames.
* **Tier 3 (Generated):** Isolated ANTLR-generated code (`org.stvnadore.core.parser`) tagged with `@NullUnmarked`.

### 7.2 Intercepting the Optional Null Loophole

Java records allow developers to construct illegal instances where an `Optional` field holds a literal `null` reference (`new UserProfile("dev", 30, null)`). In VOP, `null` references do not exist—an optional value is either `#Some value` or `#None`.

[StvnMapper](https://github.com/chaotic3quilibrium/stvnadore-core/blob/main/src/main/java/org/stvnadore/core/mapper/StvnMapper.java) intercepts this at the serialization boundary, throwing a `MalformedPayloadException` if any record component of type `Optional` holds a `null` reference.

### 7.3 DiagnosticBag Accumulation, Coordinate Spans & Partial AST Recovery

In compiler tooling and IDEs, stopping at the first syntax error degrades developer ergonomics. `stvnadore-core` provides an error-tolerant diagnostic pipeline:

```java
// Bounded diagnostic accumulation
var config = new StvnParserConfig(false, 100); // non-strict, max 100 diagnostics
StvnCompilationResult<StvnDocument> result = StvnCompiler.compileToResult(source, "file.stvn", config);

if (result.hasErrors()) {
    List<StvnDiagnostic> diags = result.diagnostics();
    for (StvnDiagnostic diag : diags) {
        System.err.printf("Error at [%d:%d] (span %d..%d): %s (Code: %s)%n",
            diag.line(), diag.column(), diag.startOffset(), diag.endOffset(),
            diag.message(), diag.errorCode().orElse("GENERAL_ERROR"));
    }
}

// Access recovered partial IR document
if (result.isRecoveredPartialAst()) {
    StvnDocument partialDoc = result.document().orElseThrow();
    // Partial IR document isolates invalid leaves as StvnValue.StvnErrorValue sentinels
}
```

* **Memory Bounding:** `DiagnosticBag` caps accumulated diagnostics at `maxDiagnostics` (default 100). Once reached, it appends a single `STVN_DIAG_LIMIT_EXCEEDED` (`W003`) warning and suppresses further allocation to prevent heap exhaustion.
* **Coordinate Span Normalization:** Syntax errors and semantic diagnostics report standard 0-based half-open Unicode scalar intervals `[startOffset, endOffset)` where length is $endOffset - startOffset$, ensuring IDE squiggly lines cover complete tokens without character truncation.
* **Tolerant Semantic Audits:** Tolerant grammar productions allow empty blocks (`{}`) in `:use`, `:include`, and metadata maps to parse cleanly, delegating validation to semantic passes that emit dedicated diagnostics (`E003` / `ERR_EMPTY_METADATA_BLOCK`, `E004` / `ERR_EMPTY_DIRECTIVE_BLOCK`, and `E008` / `ERR_INVALID_METADATA_FACET`).
* **Error Leaves (`StvnValue.StvnErrorValue` & `StvnSchema.PoisonedSchema`):** Invalid elements within sequences, sets, tuples, or maps lower into `StvnErrorValue` sentinels preserving $M == N$ container cardinality so valid sibling nodes validate cleanly.

---

## 8. Standard Library Prelude Reference

### 8.1 Built-in Prelude Nominal Types

The standard library prelude ([StvnPrelude.java](https://github.com/chaotic3quilibrium/stvnadore-core/blob/main/src/main/java/org/stvnadore/core/stdlib/StvnPrelude.java), `prelude.stvn_core.stvn_d`) defines `47` canonical nominal types and `8` regex constants across four packages: domain primitives under `:org/stvnadore/prelude`, meta-circular identity types under `:org/stvnadore/prelude/meta`, algebraic IEEE-754 & RFC 8259 JSON interchange profiles under `:org/stvnadore/prelude/ieee754`, and bit-exact $2^{32}$ / $2^{64}$ NaN payload profiles under `:org/stvnadore/prelude/ieee754/bits`:

| Nominal Type | Underlying Type | Applied Constraints / Canonical Definition |
|:-------------|:----------------|:-------------------------------------------|
| **`:org/stvnadore/prelude/UuidLowerCase`** | `:String` | `{ #minSize 36 #maxSize 36 #regex #UUID_LOWER_CASE_REGEX }` (`^[0-9a-f]{8}-...$`) |
| **`:org/stvnadore/prelude/UuidMixedCase`** | `:String` | `{ #minSize 36 #maxSize 36 #regex #UUID_MIXED_CASE_REGEX }` (`^[0-9a-fA-F]{8}-...$`) |
| **`:org/stvnadore/prelude/Ulid`** | `:String` | `{ #minSize 26 #maxSize 26 #regex "^[0-7][0-9A-HJKMNP-TV-Z]{25}$" }` |
| **`:org/stvnadore/prelude/Sha256LowerCase`** | `:String` | `{ #minSize 64 #maxSize 64 #regex #SHA256_LOWER_CASE_REGEX }` (`^[0-9a-f]{64}$`) |
| **`:org/stvnadore/prelude/Sha256MixedCase`** | `:String` | `{ #minSize 64 #maxSize 64 #regex #SHA256_MIXED_CASE_REGEX }` (`^[0-9a-fA-F]{64}$`) |
| **`:org/stvnadore/prelude/SemVer`** | `:String` | `{ #minSize 5 #maxSize 128 #regex """[REGEX]...[REGEX]""" }` (Semantic Versioning 2.0.0) |
| **`:org/stvnadore/prelude/EmailLowerCase`** | `:String` | `{ #minSize 3 #maxSize 254 #regex #EMAIL_LOWER_CASE_REGEX }` |
| **`:org/stvnadore/prelude/EmailMixedCase`** | `:String` | `{ #minSize 3 #maxSize 254 #regex #EMAIL_MIXED_CASE_REGEX }` |
| **`:org/stvnadore/prelude/IPv4`** | `:String` | `{ #minSize 7 #maxSize 15 #regex """[REGEX]...[REGEX]""" }` |
| **`:org/stvnadore/prelude/Port`** | `:Int` | `{ #unsigned #size 16 #minIncl 1 }` *(omits tautological `#maxExcl 65536`)* |
| **`:org/stvnadore/prelude/Percentage`** | `:Float` | `{ #minIncl 0.0 #maxIncl 100.0 }` |
| **`:org/stvnadore/prelude/Probability`** | `:Float` | `{ #minIncl 0.0 #maxIncl 1.0 }` |
| **`:org/stvnadore/prelude/Currency`** | `:Float` | `{ #exact }` |
| **`:org/stvnadore/prelude/Latitude`** | `:Float` | `{ #minIncl -90.0 #maxIncl 90.0 }` |
| **`:org/stvnadore/prelude/Longitude`** | `:Float` | `{ #minIncl -180.0 #maxIncl 180.0 }` |
| **`:org/stvnadore/prelude/PosixId`** | `:String` | `{ #minSize 1 #maxSize 255 #regex #POSIX_ID_REGEX }` (`^[a-zA-Z0-9_-]+$`) |
| **`:org/stvnadore/prelude/PolyglotCodeId`** | `:String` | `{ #minSize 1 #maxSize 128 #regex #POLYGLOT_CODE_ID_REGEX }` (`^[a-zA-Z_][a-zA-Z0-9_]*$`) |
| **`:org/stvnadore/prelude/meta/StvnPosixId64`** | `:String` | `{ #minSize 1 #maxSize 64 #regex #POSIX_ID_REGEX }` |
| **`:org/stvnadore/prelude/meta/StvnDocumentKind`** | `:Enum` | `:Enum[#BODY #DEFS #BODY_INCLUDE #DEFS_INCLUDE]` |
| **`:org/stvnadore/prelude/meta/StvnDocumentMeta`** | `:Tuple` | `:Tuple(:Option(:StvnPosixId64) :Option(:StvnPosixId64) :StvnDocumentKind)` |
| **`:org/stvnadore/prelude/meta/StvnCatalogMeta`** | `:Tuple` | `:Tuple(:StvnPosixId64 :StvnPosixId64 :StvnDocumentKind)` |
| **`:org/stvnadore/prelude/ieee754/FiniteFloat32`** | `:Float` | `{ #size 32 } :Float` |
| **`:org/stvnadore/prelude/ieee754/FiniteFloat64`** | `:Float` | `:Float` *(64-bit IEEE-754 finite scalar)* |
| **`:org/stvnadore/prelude/ieee754/Ieee754Alt`** | `:Enum` | `:Enum[#NEGATIVE_INFINITY #NEGATIVE_ZERO #POSITIVE_INFINITY #NAN]` |
| **`:org/stvnadore/prelude/ieee754/Ieee754NonFiniteAlt`** | `:Ieee754Alt` | `{ #filterExcl [#NEGATIVE_ZERO] } :Ieee754Alt` |
| **`:org/stvnadore/prelude/ieee754/JsonRfc8259Alt`** | `:Ieee754Alt` | `{ #filterIncl [#NEGATIVE_ZERO] } :Ieee754Alt` |
| **`:org/stvnadore/prelude/ieee754/Ieee754Float32`** | `:Union` | `{ #comparable #FALSE } :Union(:FiniteFloat32 :Ieee754Alt)` |
| **`:org/stvnadore/prelude/ieee754/Ieee754Float64`** | `:Union` | `{ #comparable #FALSE } :Union(:FiniteFloat64 :Ieee754Alt)` |
| **`:org/stvnadore/prelude/ieee754/Ieee754NonFiniteFloat32`** | `:Union` | `{ #comparable #FALSE } :Union(:FiniteFloat32 :Ieee754NonFiniteAlt)` |
| **`:org/stvnadore/prelude/ieee754/Ieee754NonFiniteFloat64`** | `:Union` | `{ #comparable #FALSE } :Union(:FiniteFloat64 :Ieee754NonFiniteAlt)` |
| **`:org/stvnadore/prelude/ieee754/JsonRfc8259Float32`** | `:Union` | `{ #comparable #FALSE } :Union(:FiniteFloat32 :JsonRfc8259Alt)` |
| **`:org/stvnadore/prelude/ieee754/JsonRfc8259Float64`** | `:Union` | `{ #comparable #FALSE } :Union(:FiniteFloat64 :JsonRfc8259Alt)` |
| **`:org/stvnadore/prelude/ieee754/bits/Ieee754Sign`** | `:Enum` | `:Enum[#POSITIVE #NEGATIVE]` |
| **`:org/stvnadore/prelude/ieee754/bits/Ieee754NanKind`** | `:Enum` | `:Enum[#QUIET_NAN #SIGNALING_NAN]` |
| **`:org/stvnadore/prelude/ieee754/bits/QuietNanTag`** | `:Ieee754NanKind` | `{ #filterIncl [#QUIET_NAN] } :Ieee754NanKind` |
| **`:org/stvnadore/prelude/ieee754/bits/SignalingNanTag`** | `:Ieee754NanKind` | `{ #filterIncl [#SIGNALING_NAN] } :Ieee754NanKind` |
| **`:org/stvnadore/prelude/ieee754/bits/Ieee754NonNanAlt`** | `:Ieee754Alt` | `{ #filterExcl [#NAN] } :Ieee754Alt` |
| **`:org/stvnadore/prelude/ieee754/bits/QuietNanPayload32`** | `:Int` | `{ #unsigned #size 22 } :Int` |
| **`:org/stvnadore/prelude/ieee754/bits/SignalingNanPayload32`** | `:Int` | `{ #unsigned #size 22 #minIncl 1 } :Int` *(prevents `±Infinity` zero-mantissa collision)* |
| **`:org/stvnadore/prelude/ieee754/bits/QuietNan32`** | `:Tuple` | `:Tuple(:QuietNanTag :Ieee754Sign :QuietNanPayload32)` |
| **`:org/stvnadore/prelude/ieee754/bits/SignalingNan32`** | `:Tuple` | `:Tuple(:SignalingNanTag :Ieee754Sign :SignalingNanPayload32)` |
| **`:org/stvnadore/prelude/ieee754/bits/Ieee754BitExact32`** | `:Union` | `{ #comparable #FALSE } :Union(:FiniteFloat32 :Ieee754NonNanAlt :QuietNan32 :SignalingNan32)` |
| **`:org/stvnadore/prelude/ieee754/bits/QuietNanPayload64`** | `:Int` | `{ #unsigned #size 51 } :Int` |
| **`:org/stvnadore/prelude/ieee754/bits/SignalingNanPayload64`** | `:Int` | `{ #unsigned #size 51 #minIncl 1 } :Int` *(prevents `±Infinity` zero-mantissa collision)* |
| **`:org/stvnadore/prelude/ieee754/bits/QuietNan64`** | `:Tuple` | `:Tuple(:QuietNanTag :Ieee754Sign :QuietNanPayload64)` |
| **`:org/stvnadore/prelude/ieee754/bits/SignalingNan64`** | `:Tuple` | `:Tuple(:SignalingNanTag :Ieee754Sign :SignalingNanPayload64)` |
| **`:org/stvnadore/prelude/ieee754/bits/Ieee754BitExact64`** | `:Union` | `{ #comparable #FALSE } :Union(:FiniteFloat64 :Ieee754NonNanAlt :QuietNan64 :SignalingNan64)` |

Bare unqualified references (such as `:Port` or `:JsonRfc8259Float64`) without an import trigger `E030` (`ERR_UNKNOWN_TYPE`). To use short lexical names without creating a new nominal brand, import prelude symbols via `:use [ :org/stvnadore/prelude { #strip } ]` (or selective `:use [ :org/stvnadore/prelude/ieee754 { :Ieee754Float64 :YamlFloat } ]`), and import Pure-STVN repository control-plane types (`repo_api_v1.stvn_repo.stvn_d`, [StvnRepoApi.java](https://github.com/chaotic3quilibrium/stvnadore-core/blob/main/src/main/java/org/stvnadore/core/stdlib/StvnRepoApi.java)) via `:use [ :org/stvnadore/repo/v1 { #strip } ]`; direct-package `:use` isolation ensures parent package imports never leak nested child sub-packages or transitive Prelude imports, and all five bundled system packages (`83` nominal types total) have pairwise disjoint short names so simultaneous `{ #strip }` imports never collide. Declaring `:ServicePort :org/stvnadore/prelude/Port` inside `:defs` instead creates a distinct opaque nominal brand (`E027` / `ERR_INCOMPATIBLE_NOMINAL_TYPE` if mixed without explicit re-projection).

### 8.2 Security Considerations: Case-Explicit `:Sha256LowerCase` / `:Sha256MixedCase` Adoption

In accordance with modern cryptographic standards, STVN excises SHA-1 from all compiler registries, schema flatteners, and binary codecs, and splits case-ambiguous string identifiers into explicit lowercase and mixed-case prelude types. Canonical CAS addresses and repository envelopes mandate 64-character lowercase hexadecimal `:org/stvnadore/prelude/Sha256LowerCase`.
