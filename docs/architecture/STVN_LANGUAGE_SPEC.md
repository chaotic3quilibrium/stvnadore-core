# STVN Language Specification

- **Version:** 2.1.0
- **Document ID:** `STVN-SPEC-LANG-02`
- **Status:** Canonical Architecture Specification (2.1.0 General Availability)
- **Governing Standard:** Simplified Technical English (STE-01 through STE-07)
- **Foundational Baseline:** `STVN-VOP-MANIFESTO.md` (Canonical Foundation v1.0.0)
- **Companion Specifications:**
  - `docs/architecture/STVN_REPOSITORY_SPEC.md` (`STVN-SPEC-REPO-03`)
  - `docs/architecture/STVN_CHESS_SHOWCASE_SPEC.md` (`STVN-SPEC-CHESS-01`)
  - `docs/architecture/STVN_PLUGIN_SPEC.md` (`STVN-SPEC-PLUGIN-01`)
- **Target Audience:** Lexer, Parser, AST Analyzer, IDE Plugin, and Codec Implementers (Java, Kotlin, Scala, Rust, TypeScript, C++, Go)

---

**Table of Contents**

<!-- TOC -->
* [STVN Language Specification](#stvn-language-specification)
  * [1. Document Boundaries and File Types](#1-document-boundaries-and-file-types)
    * [1.1 Root Enclosure Rule](#11-root-enclosure-rule)
    * [1.2 File Extension Matrix](#12-file-extension-matrix)
    * [1.3 Source Encoding, Unicode Scalar Domain & Strict Zero-Tab Invariant](#13-source-encoding-unicode-scalar-domain--strict-zero-tab-invariant)
      * [Normative Raw Source Code-Point Policy](#normative-raw-source-code-point-policy)
  * [2. Concrete Syntax Examples](#2-concrete-syntax-examples)
    * [2.1 Canonical Hermetic Payload Document (`.stvn`)](#21-canonical-hermetic-payload-document-stvn)
    * [2.2 Hermetic Definitions Schema (`.stvn_d`)](#22-hermetic-definitions-schema-stvn_d)
    * [2.3 Modular Definitions Module (`.stvn_di`)](#23-modular-definitions-module-stvn_di)
    * [2.4 Standard Modular Payload Document (`.stvn_i`)](#24-standard-modular-payload-document-stvn_i)
  * [3. Lexical and Syntactic Enclosure Rules](#3-lexical-and-syntactic-enclosure-rules)
    * [3.1 Dual-Track Sigils: Hash Symbol (`#`) Bound Value Sigil](#31-dual-track-sigils-hash-symbol--bound-value-sigil)
    * [3.2 Dual-Track Sigils: Colon Symbol (`:`) Bound Typic Sigil](#32-dual-track-sigils-colon-symbol--bound-typic-sigil)
    * [3.3 Whitespace Discipline & Canonical Formatting Rules](#33-whitespace-discipline--canonical-formatting-rules)
      * [3.3.1 Tabular Target-Column Anchoring & Bidirectional Trailing Comment Alignment](#331-tabular-target-column-anchoring--bidirectional-trailing-comment-alignment)
    * [3.4 Comment Tokens](#34-comment-tokens)
    * [3.5 Metadata Annotation Placement Rules](#35-metadata-annotation-placement-rules)
      * [3.5.1 Empty Metadata Block Prohibition](#351-empty-metadata-block-prohibition)
      * [3.5.2 Explicit Boolean Trait Facet Requirements & Reserved Facet Keyword Boundary](#352-explicit-boolean-trait-facet-requirements--reserved-facet-keyword-boundary)
      * [3.5.3 Unrecognized Metadata Facet Recovery](#353-unrecognized-metadata-facet-recovery)
    * [3.6 Module Include Directive Syntax](#36-module-include-directive-syntax)
      * [3.6.1 Empty Directive & Prohibited Block Rules](#361-empty-directive--prohibited-block-rules)
    * [3.7 Namespaced and Path-Delimited Identifiers](#37-namespaced-and-path-delimited-identifiers)
      * [3.7.1 Lexical and Syntactic Grammar Rules](#371-lexical-and-syntactic-grammar-rules)
      * [3.7.2 Semantics & Scoping Invariants](#372-semantics--scoping-invariants)
    * [3.8 Typed Constant Definitions](#38-typed-constant-definitions)
      * [3.8.1 Syntax Grammar](#381-syntax-grammar)
      * [3.8.0 Empty Definition Block Invariant](#380-empty-definition-block-invariant)
      * [3.8.2 Semantics, Law 2 Nominal Schema Discipline & Substitution Rules](#382-semantics-law-2-nominal-schema-discipline--substitution-rules)
    * [3.9 Package Enclosures (`:package`) and Scoped Imports (`:use`)](#39-package-enclosures-package-and-scoped-imports-use)
      * [Scoping Invariants](#scoping-invariants)
    * [3.10 Document Identity & `:meta` Enclosure](#310-document-identity--meta-enclosure)
      * [3.10.1 Syntactic & Structural Rules](#3101-syntactic--structural-rules)
      * [3.10.2 Filename Decomposition & Binding](#3102-filename-decomposition--binding)
  * [4. Module Ingestion and Namespace Isolation](#4-module-ingestion-and-namespace-isolation)
    * [4.1 Single-Import Constraint](#41-single-import-constraint)
    * [4.2 Namespace Eviction Cascade](#42-namespace-eviction-cascade)
    * [4.3 Cross-Module Diagnostic Provenance Attribution](#43-cross-module-diagnostic-provenance-attribution)
    * [4.8 Enum Subset Filtering & Transitive Chaining](#48-enum-subset-filtering--transitive-chaining)
      * [4.8.1 Grammar & Facet Syntax](#481-grammar--facet-syntax)
      * [4.8.2 Target Attachment Constraints](#482-target-attachment-constraints)
      * [4.8.3 Transitive Monotonic Narrowing Invariant](#483-transitive-monotonic-narrowing-invariant)
      * [4.8.4 Root Declaration Ordering Invariant](#484-root-declaration-ordering-invariant)
      * [4.8.5 Non-Empty Subset Invariants](#485-non-empty-subset-invariants)
      * [4.8.6 Payload Validation, STE Diagnostics & Degraded Fallback](#486-payload-validation-ste-diagnostics--degraded-fallback)
  * [5. Complete Type Taxonomy](#5-complete-type-taxonomy)
    * [5.1 Scalar Primitives & Arbitrary Bit-Widths (Orthogonal Scalar Kernel)](#51-scalar-primitives--arbitrary-bit-widths-orthogonal-scalar-kernel)
      * [5.1.1 Integer Storage & Signedness Architecture (`:Int`)](#511-integer-storage--signedness-architecture-int)
      * [5.1.2 Discrete Half-Open Interval Governance](#512-discrete-half-open-interval-governance)
        * [Discrete Interval Rules:](#discrete-interval-rules)
      * [5.1.3 Floating-Point & Precision Architecture (`:Float`)](#513-floating-point--precision-architecture-float)
      * [5.1.4 Metadata Facet Uniqueness Invariant](#514-metadata-facet-uniqueness-invariant)
      * [5.1.5 Simple Quoted Strings, USV Surrogate Soundness & String Cardinality Governance](#515-simple-quoted-strings-usv-surrogate-soundness--string-cardinality-governance)
      * [5.1.6 Boolean Domain (`:Boolean`)](#516-boolean-domain-boolean)
    * [5.2 Algebraic Sum Types](#52-algebraic-sum-types)
      * [5.2.1 Variant Syntax & Strict Product Demarcation](#521-variant-syntax--strict-product-demarcation)
    * [5.3 Polyglot Multi-Language Fenced Strings (Rule STR-04)](#53-polyglot-multi-language-fenced-strings-rule-str-04)
      * [Lexical Presentation vs. Pure-IR String Value Identity Invariant](#lexical-presentation-vs-pure-ir-string-value-identity-invariant)
      * [5.3.1 Simple Escaped String Lexical Escapes & Multi-Escape Recovery](#531-simple-escaped-string-lexical-escapes--multi-escape-recovery)
      * [Verbatim Tab Character Exemption](#verbatim-tab-character-exemption)
      * [Delimiter Invariant](#delimiter-invariant)
      * [3-Case Line-Ending Normalization (`CRLF`, `CR`, `LF`)](#3-case-line-ending-normalization-crlf-cr-lf)
      * [Verbatim Representability Domain vs. Simple Quoted Totality](#verbatim-representability-domain-vs-simple-quoted-totality)
      * [Engineering Guidance on `\r` / `CRLF` Payloads](#engineering-guidance-on-r--crlf-payloads)
      * [Examples](#examples)
    * [5.4 Algebraic Product Types](#54-algebraic-product-types)
    * [5.5 Collection Types (Full Bounding Reduction)](#55-collection-types-full-bounding-reduction)
      * [5.5.1 Base Collection Constructors](#551-base-collection-constructors)
      * [5.5.2 Elimination of Compound Collection Constructors](#552-elimination-of-compound-collection-constructors)
      * [5.5.3 Container Cardinality Bounding (`#minSize`, `#maxSize`)](#553-container-cardinality-bounding-minsize-maxsize)
      * [5.5.4 Bijective Invertible Maps (`#invertible`)](#554-bijective-invertible-maps-invertible)
    * [5.6 Temporal Kernel Primitives (`:TimeEpoch` & `:DateTime`)](#56-temporal-kernel-primitives-timeepoch--datetime)
      * [5.6.1 Physical Epoch Timestamps: `:TimeEpoch`](#561-physical-epoch-timestamps-timeepoch)
      * [5.6.2 Calendar Date-Time: `:DateTime`](#562-calendar-date-time-datetime)
      * [5.6.3 Mutually Exclusive Mode Enforcement](#563-mutually-exclusive-mode-enforcement)
      * [5.6.4 Tripartite Invariant Comparison Matrix](#564-tripartite-invariant-comparison-matrix)
  * [6. Trait Capability Calculus & Metadata Constraints](#6-trait-capability-calculus--metadata-constraints)
    * [6.1 Metadata Target Constraints & Facet Governance](#61-metadata-target-constraints--facet-governance)
      * [Facet Target Governance Matrix](#facet-target-governance-matrix)
      * [Canonical Metadata Facet Matrix (Authoritative 10-Column Specification)](#canonical-metadata-facet-matrix-authoritative-10-column-specification)
      * [Structural Invariants & Ordering Rules](#structural-invariants--ordering-rules)
    * [6.2 Trait Capability Matrix](#62-trait-capability-matrix)
    * [6.3 Trait Derivation and Override Rules](#63-trait-derivation-and-override-rules)
      * [6.3.1 Inductive Derivation Calculus](#631-inductive-derivation-calculus)
      * [6.3.2 Explicit Nominal Overrides](#632-explicit-nominal-overrides)
        * [Override Precedence Invariants:](#override-precedence-invariants)
  * [7. Value-Oriented Protocol (VOP) & Fault Isolation Invariants](#7-value-oriented-protocol-vop--fault-isolation-invariants)
    * [7.1 Core VOP Invariants](#71-core-vop-invariants)
    * [7.2 Container Cardinality Fault Isolation ($M == N$)](#72-container-cardinality-fault-isolation-m--n)
    * [7.3 Diagnostic Coordinate Pinning Discipline](#73-diagnostic-coordinate-pinning-discipline)
      * [7.3.0 Normative Coordinate Units (Unicode Scalar Value Offsets vs. Binary Byte Offsets)](#730-normative-coordinate-units-unicode-scalar-value-offsets-vs-binary-byte-offsets)
      * [7.3.1 Document Bootstrap Clause Blame Pinning](#731-document-bootstrap-clause-blame-pinning)
      * [7.3.2 Cross-File Include Provenance & Pass 1 Syntax-Truncation Anti-Cascade](#732-cross-file-include-provenance--pass-1-syntax-truncation-anti-cascade)
      * [7.3.5 Grounded vs. Ungrounded `PoisonedSchema` Contract & Per-Slot `:body` Fault Isolation](#735-grounded-vs-ungrounded-poisonedschema-contract--per-slot-body-fault-isolation)
    * [7.4 Interactive DX Guards & Caret Resolution Boundaries](#74-interactive-dx-guards--caret-resolution-boundaries)
  * [8. Payload Inference & AST Lowering Rules](#8-payload-inference--ast-lowering-rules)
    * [8.1 Inference Rules (Rule A through Rule J)](#81-inference-rules-rule-a-through-rule-j)
      * [8.1.1 Canonical Pretty & Compact Sum-Tag Elision Soundness Invariant](#811-canonical-pretty--compact-sum-tag-elision-soundness-invariant)
    * [8.2 Canonical Intermediate Representation (IR) Algebra](#82-canonical-intermediate-representation-ir-algebra)
    * [8.3 CPU-Bias-Free Expression Space Invariant](#83-cpu-bias-free-expression-space-invariant)
  * [9. Opaque Nominal Type Branding & CAS Bijectivity Invariant](#9-opaque-nominal-type-branding--cas-bijectivity-invariant)
    * [9.1 Opaque Nominal Branding Principle](#91-opaque-nominal-branding-principle)
    * [9.1.1 The Anti-Subtyping & Total Nominal Override Principle](#911-the-anti-subtyping--total-nominal-override-principle)
    * [9.1.2 Lexical Renaming (`:use`) vs. Opaque Nominal Rebranding (`:defs`)](#912-lexical-renaming-use-vs-opaque-nominal-rebranding-defs)
    * [9.2 The Nominal Bijectivity Invariant ($1:1$ Law)](#92-the-nominal-bijectivity-invariant-11-law)
      * [CAS Stability Under Pass 2 Execution](#cas-stability-under-pass-2-execution)
    * [9.3 CAS Digesting & Schema Hashing Integration](#93-cas-digesting--schema-hashing-integration)
  * [10. Binary Format (`.stvn_b`) Wire Framing & Schema Governance](#10-binary-format-stvn_b-wire-framing--schema-governance)
    * [10.1a Document Metadata Frame Architecture (Byte 5+)](#101a-document-metadata-frame-architecture-byte-5)
      * [Identifier Length and Wire Encoding](#identifier-length-and-wire-encoding)
      * [Binary Header Coordinate Spans & `.stvn_bd` Metadata Consistency Invariant](#binary-header-coordinate-spans--stvn_bd-metadata-consistency-invariant)
    * [10.1 Control Byte Bitwise Architecture (Byte 4)](#101-control-byte-bitwise-architecture-byte-4)
      * [Bitwise Operations](#bitwise-operations)
    * [10.2 Bits 6..4: `BinaryEncodingStrategy` Taxonomy](#102-bits-64-binaryencodingstrategy-taxonomy)
    * [10.3 Lower Nibble: `SchemaIdentityStrategy` Taxonomy (Bits 3..0)](#103-lower-nibble-schemaidentitystrategy-taxonomy-bits-30)
    * [10.4 Header Decoding & Strategy Dispatch Pipeline](#104-header-decoding--strategy-dispatch-pipeline)
    * [10.5 Tripartite Temporal Wire Encoding & Memory Layouts](#105-tripartite-temporal-wire-encoding--memory-layouts)
      * [Header IANA Zone Dictionary Pool](#header-iana-zone-dictionary-pool)
    * [10.6 Finite & Unsigned-Zero Floating-Point Wire Verification](#106-finite--unsigned-zero-floating-point-wire-verification)
  * [11. Standard Library Prelude](#11-standard-library-prelude)
    * [11.1 Canonical Prelude Definitions](#111-canonical-prelude-definitions)
    * [11.2 Prelude Ingestion & Alias Discipline](#112-prelude-ingestion--alias-discipline)
    * [11.3 Two-Tier IEEE-754 & RFC 8259 JSON Interchange Profiles](#113-two-tier-ieee-754--rfc-8259-json-interchange-profiles)
    * [11.4 Bundled Repository Control-Plane Schema (`repo_api_v1.stvn_repo.stvn_d`)](#114-bundled-repository-control-plane-schema-repo_api_v1stvn_repostvn_d)
  * [12. Code Generation & Implementation Directives](#12-code-generation--implementation-directives)
  * [Appendix A: Arbitrary Bit-Width Integer Semantics and Codec Layout](#appendix-a-arbitrary-bit-width-integer-semantics-and-codec-layout)
    * [A.1 Lexer and Grammar Rules](#a1-lexer-and-grammar-rules)
    * [A.2 Mathematical Range & Value Invariants](#a2-mathematical-range--value-invariants)
    * [A.3 Codec Containment and Memory Layout](#a3-codec-containment-and-memory-layout)
    * [A.4 High-Bit Masking and Verification](#a4-high-bit-masking-and-verification)
    * [A.5 Negative Test Cases](#a5-negative-test-cases)
  * [Appendix B: Exhaustive Grammar & AST Feature Catalogue](#appendix-b-exhaustive-grammar--ast-feature-catalogue)
    * [B.1 Canonical (Long-Form) Primitive & Scalar Types](#b1-canonical-long-form-primitive--scalar-types)
    * [B.2 Compressed (Short-Form) Primitive & Literal Showcase](#b2-compressed-short-form-primitive--literal-showcase)
    * [B.3 Algebraic Sum and Product Types (Long vs. Short & Happy Path)](#b3-algebraic-sum-and-product-types-long-vs-short--happy-path)
    * [B.4 Collection Types (Sequences, Sets, Maps, Invertible Maps)](#b4-collection-types-sequences-sets-maps-invertible-maps)
    * [B.5 Temporal Domain and Standard Library Prelude](#b5-temporal-domain-and-standard-library-prelude)
    * [B.6 Metadata Constraints and Trait Overrides](#b6-metadata-constraints-and-trait-overrides)
    * [B.7 STVN containing STVN Using `FENCED_STRING`](#b7-stvn-containing-stvn-using-fenced_string)
  * [Appendix C: Negative Syntax Catalogue (Anti-Hallucination Traps)](#appendix-c-negative-syntax-catalogue-anti-hallucination-traps)
    * [C.1 Anti-Hallucination Traps 1–14](#c1-anti-hallucination-traps-114)
      * [TRAP 1: Key-Value Record Structuring & Suffix Metadata (`E008` / `E030`)](#trap-1-key-value-record-structuring--suffix-metadata-e008--e030)
      * [TRAP 2: Flat Bracketed Map Syntax (`E008` / `E024`)](#trap-2-flat-bracketed-map-syntax-e008--e024)
      * [TRAP 3: Trailing Metadata & Non-Monotonic Facet Tier Ordering (`E003` / `E008`)](#trap-3-trailing-metadata--non-monotonic-facet-tier-ordering-e003--e008)
      * [TRAP 4: Unbracketed `:include` Directives (`E004`)](#trap-4-unbracketed-include-directives-e004)
      * [TRAP 5: Tuple Payloads Using Square Brackets (`E008` / `E024`)](#trap-5-tuple-payloads-using-square-brackets-e008--e024)
      * [TRAP 6: Using Hash (`#`) as a Comment Delimiter (`E001` / `E030`)](#trap-6-using-hash--as-a-comment-delimiter-e001--e030)
      * [TRAP 7: Colon (`:`) as an Infix Key-Value Separator (`E030`)](#trap-7-colon--as-an-infix-key-value-separator-e030)
      * [TRAP 8: Function-Call Parentheses on Scalar Variant Constructors (`E008`)](#trap-8-function-call-parentheses-on-scalar-variant-constructors-e008)
      * [TRAP 9: Unbracketed `:use` Directives (`E004`)](#trap-9-unbracketed-use-directives-e004)
      * [TRAP 10: Applying Numeric Bounds or Bit-Width `#size` to `:String` (`E008`)](#trap-10-applying-numeric-bounds-or-bit-width-size-to-string-e008)
      * [TRAP 11: Free-Floating or Empty Metadata Blocks (`E003` / `E008`)](#trap-11-free-floating-or-empty-metadata-blocks-e003--e008)
      * [TRAP 12: Prohibited Closed/Left-Open Bounds on Discrete Exact Decimal (`E010` / `E011`)](#trap-12-prohibited-closedleft-open-bounds-on-discrete-exact-decimal-e010--e011)
      * [TRAP 13: Non-Monotonic Enum Subset Filtering & Root Order Violations (`E014` / `E015`)](#trap-13-non-monotonic-enum-subset-filtering--root-order-violations-e014--e015)
      * [TRAP 14: Direct Unambiguous Payload Inference Violations (`E023` / `E024`)](#trap-14-direct-unambiguous-payload-inference-violations-e023--e024)
    * [C.2 Standard Compiler Diagnostic Codes](#c2-standard-compiler-diagnostic-codes)
    * [C.3 Normative STVN 2.0.1 Diagnostic Codes](#c3-normative-stvn-201-diagnostic-codes)
    * [C.4 Discrete Half-Open Interval Semantics ($[minIncl, maxExcl)$)](#c4-discrete-half-open-interval-semantics-minincl-maxexcl)
  * [Appendix D: Reference Java-Target ANTLR4 Grammars](#appendix-d-reference-java-target-antlr4-grammars)
    * [D.1 Implementation & Portability Notice](#d1-implementation--portability-notice)
    * [D.2 Lexer Grammar (`StvnLexer.g4`)](#d2-lexer-grammar-stvnlexerg4)
    * [D.3 Parser Grammar (`StvnParser.g4`)](#d3-parser-grammar-stvnparserg4)
  * [Appendix E: Tripartite Temporal VOP Design Rationale & Mathematical Semantics](#appendix-e-tripartite-temporal-vop-design-rationale--mathematical-semantics)
    * [E.1 The Fatal Flaw of Temporal Conflation](#e1-the-fatal-flaw-of-temporal-conflation)
    * [E.2 Making Invalid States Unrepresentable](#e2-making-invalid-states-unrepresentable)
    * [E.3 100% Isomorphic Round-Trip Fidelity Proof](#e3-100-isomorphic-round-trip-fidelity-proof)
    * [E.4 Audit & Legal Compliance in Regulated Domains](#e4-audit--legal-compliance-in-regulated-domains)
    * [E.5 DST Spring-Forward Gap & Ambiguity Calculus](#e5-dst-spring-forward-gap--ambiguity-calculus)
  * [Appendix F: Module Ingestion, Import Aliasing, and Collision Resolution Catalogue](#appendix-f-module-ingestion-import-aliasing-and-collision-resolution-catalogue)
    * [F.1 Scenario 1: Local Priority Eviction](#f1-scenario-1-local-priority-eviction)
    * [F.2 Scenario 2: Asymmetric Ingestion (Alias vs. Raw)](#f2-scenario-2-asymmetric-ingestion-alias-vs-raw)
    * [F.3 Scenario 3: Dual Ingestion (Alias vs. Alias)](#f3-scenario-3-dual-ingestion-alias-vs-alias)
    * [F.4 Scenario 4: Unmitigated Raw vs. Raw Collision (Compiler Rejection)](#f4-scenario-4-unmitigated-raw-vs-raw-collision-compiler-rejection)
    * [F.5 Scenario 5: Single-Import Violation (Compiler Rejection)](#f5-scenario-5-single-import-violation-compiler-rejection)
    * [F.6 Scenario 6: Namespaced and Path-Delimited Identifier Ingestion](#f6-scenario-6-namespaced-and-path-delimited-identifier-ingestion)
  * [Appendix G: Canonical Transitive Reachability & Hermetic Self-Containment](#appendix-g-canonical-transitive-reachability--hermetic-self-containment)
    * [G.1 Transitive Reachability Invariant](#g1-transitive-reachability-invariant)
    * [G.2 Universal Alias Desugaring](#g2-universal-alias-desugaring)
    * [G.3 Dead-Code Pruning & Topological Order](#g3-dead-code-pruning--topological-order)
<!-- TOC -->

---

## 1. Document Boundaries and File Types

### 1.1 Root Enclosure Rule

Every text-based STVN document **must** enclose its entire content within a single root curly brace pair `{ ... }`. Compilers **must reject** any file missing this outer boundary. Zero tokens, directives, or trivia—except whitespace and single-line comments—may appear outside this outer enclosure.

Within this root enclosure, top-level sections must strictly adhere to the following sequence:

$$\text{documentRoot} \longrightarrow \texttt{:meta}^{?} \longrightarrow \texttt{:defs}^{?} \longrightarrow (\texttt{:type} \;\; \texttt{:body})^{?}$$

Always refer to `:meta`, `:defs`, `:type`, and `:body` as **sections** (`':meta' section`, `':defs' section`, `':type' section`, `':body' section`). Reserve `metadata constraint block` strictly for `{ ... }` facet maps prefixing schemas and constants.

Each top-level section (`:meta`, `:defs`, `:type`, `:body`) may appear at most once per document:

1. **Duplicate Root Sections (Cascade Suppression):** Declaring a secondary `:meta` section emits fatal diagnostic `E033` (`ERR_META_POSITION_INVALID`) pinned to the offending `:meta` keyword token. Declaring a secondary `:defs`, `:type`, or `:body` section emits fatal diagnostic `E002` (`ERR_DUPLICATE_ROOT_SECTION`) pinned to the offending section keyword token. Only primary (first-occurrence) root sections are lowered; secondary duplicate sections suppress all inner empty-section, incomplete-section, and facet diagnostic cascades.
2. **Out-of-Order Unique Root Sections (Non-Poisoning Section Order Invariant):** Placing a unique `:meta` section after `:defs`, `:type`, or `:body` emits fatal diagnostic `E033` (`ERR_META_POSITION_INVALID`) pinned to `:meta`. Placing a unique `:defs` or `:type` section out of canonical `:meta -> :defs -> :type -> :body` order emits fatal diagnostic `E002` (`ERR_SECTION_ORDER_VIOLATION`) pinned to the offending section keyword token. Pure section-order violations on unique, structurally complete sections are **non-poisoning**: Pass 2 (`:defs` and `:type`) and Pass 3 (`:body`) validation execute normally.

The `:meta` section is optional strictly on 1-stem canonical hermetic payload documents (`<name>.stvn`), and mandatory across all other file types (`.stvn_i`, `.stvn_d`, `.stvn_di`, `.stvn_b`, `.stvn_bd`) as well as 2-stem user payload documents (`<name>.<domain>.stvn`).

Definitions schema units—any document whose declared `#kind` or physical file extension resolves to `#DEFS` (`.stvn_d`, `.stvn_bd`) or `#DEFS_INCLUDE` (`.stvn_di`)—**must** declare a `:defs` section and **must not** declare `:type` or `:body` sections. Omitting the mandatory `:defs` section from a `#DEFS` or `#DEFS_INCLUDE` document is a fatal structural error (`ERR_DOCUMENT_KIND_MISMATCH`, diagnostic code `E031`) pinned strictly to the root opening brace `{`.

### 1.2 File Extension Matrix

| Physical Extension | Semantic Kind (`#kind`) | Encoding | `:meta` Block | `:defs` Block | `:include` Directive |         `:use` Scope Domain          | `:type` & `:body` | Primary Purpose                                               |
|:------------------:|:-----------------------:|:--------:|:-------------:|:-------------:|:--------------------:|:------------------------------------:|:-----------------:|:--------------------------------------------------------------|
|    **`.stvn`**     |         `#BODY`         | Textual  |   Optional    |   Optional    |    **Prohibited**    |   **Restricted (Prelude & Local)**   |   **Required**    | Canonical hermetic payload document.                          |
|   **`.stvn_i`**    |     `#BODY_INCLUDE`     | Textual  | **Required**  |   Optional    |     **Optional**     | **Full (Prelude, Local & Included)** |   **Required**    | Modular payload document requiring external module loader.    |
|   **`.stvn_d`**    |         `#DEFS`         | Textual  | **Required**  | **Required**  |    **Prohibited**    |   **Restricted (Prelude & Local)**   |  **Prohibited**   | Hermetic definitions schema (canonical CAS unit).             |
|   **`.stvn_di`**   |     `#DEFS_INCLUDE`     | Textual  | **Required**  | **Required**  |     **Optional**     | **Full (Prelude, Local & Included)** |  **Prohibited**   | Modular definitions schema module with `:include` directives. |
|   **`.stvn_b`**    |         `#BODY`         |  Binary  | **Required**  |   Optional    |    **Prohibited**    |   **Restricted (Prelude & Local)**   |   **Required**    | Binary hermetic payload document.                             |
|   **`.stvn_bd`**   |         `#DEFS`         |  Binary  | **Required**  | **Required**  |    **Prohibited**    |   **Restricted (Prelude & Local)**   |  **Prohibited**   | Binary hermetic definitions schema.                           |

While local `.stvn` payload documents may omit the `:meta` block for local processing, any document submitted to the schema repository or published to a registry must declare an explicit `:meta` header conforming to `STVN_REPOSITORY_SPEC.md` (§ 2.1 Ingress Gate Invariants). Ingress validation rejects schemas and payloads lacking explicit document identity with fatal error `ERR_SCHEMA_IDENTITY_MISMATCH`.

CAS envelopes are formalized as dot-separated `<name>.stvn_cas.stvn` (`#domain "stvn_cas"`, `#kind #BODY`). Compiler IR snapshots are formalized as dot-separated `<name>.stvn_ir.stvn_i` (`#domain "stvn_ir"`, `#kind #BODY_INCLUDE`).

Legacy extensions (`.stvn_incl`, `.stvn_inclf`, `.stvn_cas`, `.stvn_bin`, `.stvn_f`, `.stvn_df`, `.stvn_bf`, `.stvn_bdf`) are permanently excised. Encountering them emits fatal diagnostic `ERR_LEGACY_FILE_EXTENSION_PURGED`.

### 1.3 Source Encoding, Unicode Scalar Domain & Strict Zero-Tab Invariant

Every STVN source stream MUST be encoded in valid UTF-8 **without** a leading byte-order mark (`U+FEFF`) and MUST consist exclusively of well-formed Unicode Scalar Values (`U+0000`–`U+D7FF` and `U+E000`–`U+10FFFF`). Any raw unpaired UTF-16 surrogate code unit (`U+D800`–`U+DFFF`) encountered in an in-memory host character stream is a fatal Pass 1 error (`E001` / `ERR_UNPAIRED_SURROGATE`).

#### Normative Raw Source Code-Point Policy

Compilers MUST enforce the following character-hygiene taxonomy across the entire raw STVN source stream (structural whitespace, tokens, `//` comments, `"..."` simple strings, and `"""[TAG]...[TAG]"""` fenced string tags and verbatim bodies):

| Code-Point Class                                       | Hexadecimal Range(s)                                                                                                                                                           | Raw Source Policy                                                                                                                                                                                                                | Governing Diagnostic                        |
|:-------------------------------------------------------|:-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|:---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|:--------------------------------------------|
| Horizontal Tab (`\t`)                                  | `U+0009`                                                                                                                                                                       | **Forbidden** outside closed Rule `STR-04` fenced string bodies; **permitted** raw strictly inside closed fenced string bodies (§ 5.3).                                                                                          | `E001` (`ERR_TAB_CHARACTER_FORBIDDEN`)      |
| Line Breaks (`\n`, `\r`)                               | `U+000A`, `U+000D`                                                                                                                                                             | **Permitted** as line breaks in structural whitespace, terminating `//` comments, and inside fenced strings (normalized to `U+000A`); **forbidden** raw inside `"..."` simple strings.                                           | `E002` (`STVN_SYNTAX_ERROR`) inside `"..."` |
| C0 Control Characters                                  | `U+0000`–`U+0008`, `U+000B`–`U+000C`, `U+000E`–`U+001F`                                                                                                                        | **Forbidden raw everywhere** in source text. Encode inside `"..."` using `\b`, `\f`, or `\uXXXX`.                                                                                                                                | `E001` (`ERR_FORBIDDEN_RAW_CHARACTER`)      |
| `DEL` & C1 Control Characters                          | `U+007F`, `U+0080`–`U+009F`                                                                                                                                                    | **Forbidden raw everywhere** in source text. Encode inside `"..."` using `\uXXXX`.                                                                                                                                               | `E001` (`ERR_FORBIDDEN_RAW_CHARACTER`)      |
| Bidirectional Text-Direction Controls (CVE-2021-42574) | `U+061C` (`ALM`), `U+200E`–`U+200F` (`LRM`, `RLM`), `U+202A`–`U+202E` (`LRE`, `RLE`, `PDF`, `LRO`, `RLO`), `U+2066`–`U+2069` (`LRI`, `RLI`, `FSI`, `PDI`)                      | **Forbidden raw everywhere** in source text to prevent Trojan Source visual reordering attacks. Encode inside `"..."` using `\uXXXX` when intentional.                                                                           | `E001` (`ERR_FORBIDDEN_RAW_CHARACTER`)      |
| Invisible Format & Ambiguous Line Separators           | `U+200B` (`ZWSP`), `U+2060` (`WORD JOINER`), `U+2028` (`LINE SEPARATOR`), `U+2029` (`PARAGRAPH SEPARATOR`), `U+FEFF` (`ZERO WIDTH NO-BREAK SPACE` / BOM, including offset `0`) | **Forbidden raw everywhere** in source text. Encode inside `"..."` using `\uXXXX` when intentional.                                                                                                                              | `E001` (`ERR_FORBIDDEN_RAW_CHARACTER`)      |
| Emoji Joiners (`ZWNJ`, `ZWJ`)                          | `U+200C`, `U+200D`                                                                                                                                                             | **Explicitly permitted raw** inside string literals (`"..."` and `"""[TAG]...[TAG]"""`) and `//` comments so multi-codepoint emoji grapheme clusters (such as `"👨‍💻"`, `U+1F468 U+200D U+1F4BB`) work naturally without escaping. | Permitted (`0` errors, `0` warnings)        |
| Printable & Assigned Unicode Scalars                   | All other scalars in `U+0020`–`U+D7FF`, `U+E000`–`U+10FFFF`                                                                                                                    | Permitted in string literals and `//` comments; structural identifiers and keywords remain restricted to ASCII grammar rules.                                                                                                    | Standard Pass 1 lexical rules               |

```text
Invariant: Every horizontal indentation character outside fenced string bodies must be a standard ASCII space (0x20), and every raw control, bidirectional override/isolate, BOM, or invisible format scalar outside U+200C/U+200D is rejected in Pass 1 with E001 pinned to the 0-based Unicode code-point span [codePointOffset, codePointOffset + 1).
```

When Pass 1 encounters a forbidden raw code point, the compiler emits `E001` (`ERR_FORBIDDEN_RAW_CHARACTER`) pinned to the exact 0-based Unicode code-point span `[codePointOffset, codePointOffset + 1)` naming `U+XXXX` and its uppercase Unicode character name. When Pass 1 encounters a horizontal tab outside the verbatim body of a closed fenced string, the compiler emits `E001` (`ERR_TAB_CHARACTER_FORBIDDEN`) with exact line and 0-based Unicode code-point column coordinates.

---

## 2. Concrete Syntax Examples

### 2.1 Canonical Hermetic Payload Document (`.stvn`)

```stvn
{
  // canonical_telemetry.telemetry.stvn
  :meta {
    #name "canonical_telemetry"
    #domain "telemetry"
    #kind #BODY
  }
  :defs {
    :Port { #unsigned #size 16 #minIncl 1 } :Int
    :NodeStatus :Enum[#HEALTHY #DEGRADED #UNREACHABLE]
    :Endpoint :Tuple(:String :Port)
    :NodeReport :Tuple(:Endpoint :NodeStatus)
  }
  :type :NodeReport
  :body (
    ("gateway.internal" 8443)
    #HEALTHY
  )
}
```

### 2.2 Hermetic Definitions Schema (`.stvn_d`)

```stvn
{
  // network_primitives.network.stvn_d
  :meta {
    #name "network_primitives"
    #domain "network"
    #kind #DEFS
  }
  :defs {
    :BitFlag { #unsigned #size 1 } :Int
    :UnixPermission { #unsigned #size 3 } :Int
    :Port { #unsigned #size 16 #minIncl 1 } :Int
    :HostName { #minSize 1 #maxSize 64 #regex "^[a-zA-Z0-9.-]+$" } :String
    :IPv4 { #minSize 7 #maxSize 15 } :String
    :IPv6 { #minSize 15 #maxSize 39 } :String
    :IpAddress { #minSize 7 #maxSize 39 #regex "^[0-9a-fA-F.:]+$" } :String
    :Protocol :Enum[#HTTP #HTTPS #TCP #UDP]
  }
}
```

### 2.3 Modular Definitions Module (`.stvn_di`)

```stvn
{
  // telemetry_models.telemetry.stvn_di
  :meta {
    #name "telemetry_models"
    #domain "telemetry"
    #kind #DEFS_INCLUDE
  }
  :defs {
    :include [ "network_primitives.network.stvn_d" ]

    :RemoteHost :HostName
    :NodeStatus :Enum[#HEALTHY #DEGRADED #UNREACHABLE]
    :AudioSample24 { #size 24 } :Int
    :PacketCounter { #unsigned #size 49 } :Int

    :Endpoint :Tuple(:RemoteHost :Port :Protocol)

    :LatencyHistory { #minSize 1 } :Seq({ #unsigned } :Int)

    :RouteTable { #invertible } :Map(:RemoteHost :IpAddress)
  }
}
```

### 2.4 Standard Modular Payload Document (`.stvn_i`)

```stvn
{
  // telemetry_report.telemetry.stvn_i
  :meta {
    #name "telemetry_report"
    #domain "telemetry"
    #kind #BODY_INCLUDE
  }
  :defs {
    :include [ "telemetry_models.telemetry.stvn_di" ]

    :NodeReport :Tuple(
      :Endpoint
      :NodeStatus
      :AudioSample24
      :PacketCounter
      :LatencyHistory
      :RouteTable
      :Option({ #unsigned } :Int)
    )
  }

  :type :NodeReport

  :body (
    ("gateway.internal" 8443 #HTTPS)
    #HEALTHY
    -8388600
    500000000000000
    [12 15 11 14]
    {
      ["auth.internal" "10.0.0.1"]
      ["db.internal" "10.0.0.2"]
    }
    1420  // Inferred as #Some 1420 via Rule A
  )
}
```

---

## 3. Lexical and Syntactic Enclosure Rules

```
                      ┌──────────────────────────────────────────────┐
                      │             STVN ENCLOSURE MATRIX            │
┌─────────────────────┼──────────────────────────────┬───────────────┴──────────────┐
│ Delimiter           │ Definition-Space Context     │ Value / Payload Context      │
├─────────────────────┼──────────────────────────────┼──────────────────────────────┤
│ Curly Braces { }    │ • File root { ... }          │ • Metadata blocks            │
│                     │ • Document identity :meta {} │   { #minIncl 1 #unsigned }   │
│                     │ • Definition block :defs { } │   { #minIncl 1 #unsigned }   │
│                     │ • Package & :use blocks { }  │ • Map literal values:        │
│                     │                              │   :Map -> { [ "k1" "v1" ] }  │
├─────────────────────┼──────────────────────────────┼──────────────────────────────┤
│ Parentheses ( )     │ • Type constructors:         │ • Product / Tuple values:    │
│                     │   :Tuple( ... ), :Seq( ... ) │   ( "host" 8080 #DEV )       │
│                     │   :Union( ... ), :Option( ...│ • Top-level tuple payload:   │
│                     │                              │   :body ( ... )              │
├─────────────────────┼──────────────────────────────┼──────────────────────────────┤
│ Brackets [ ]        │ • :Enum domain constants:    │ • Collection values:         │
│                     │   :Enum [ #A #B #C ]         │   :Seq -> [ 1 2 3 ]          │
│                     │ • Include & :use directives: │   :Set -> [ 1 2 3 ]          │
│                     │   :include [ "path.stvn_d" ] │ • Map entries: [ "k" "v" ]   │
└─────────────────────┴──────────────────────────────┴──────────────────────────────┘
```

---

### 3.1 Dual-Track Sigils: Hash Symbol (`#`) Bound Value Sigil

The hash character (`#`) is the canonical prefix sigil for the Value / Variable Track in STVN. It is **never** a comment delimiter or standalone operator. It must always attach directly to an identifier, keyword, or branch index without intervening whitespace. A standalone hash (`#`) is a fatal syntax error (`ERR_BARE_HASH_PROHIBITED`, `trap6_hash_comment.stvn`). Python/Shell-style hash comments are strictly prohibited; comments are exclusively C-style (`//`).

The only structural grouping delimiters in STVN are `{`, `}`, `[`, `]`, `(`, and `)`. Delimitation between sibling values is exclusively whitespace (`[ \r\n]+`). Namespace hierarchy is delimited exclusively by the forward slash (`/`).

The lexer categorizes `#` tokens into five mutually exclusive semantic roles based on context:

| Category                             | Token Pattern                                               | Canonical Form                                                                                                                                                                                                                   | Compressed Form              | Context / Purpose                                              |
|:-------------------------------------|:------------------------------------------------------------|:---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|:-----------------------------|:---------------------------------------------------------------|
| **Boolean Literals**                 | `#TRUE`, `#FALSE`, `#T`, `#F`                               | `#TRUE`, `#FALSE`                                                                                                                                                                                                                | `#T`, `#F`                   | Value payload for `:Boolean`                                   |
| **Sum Variant Constructors**         | `#Some`, `#None`, `#Left`, `#Right`, `#S`, `#N`, `#L`, `#R` | `#Some v`, `#None`, `#Left v`, `#Right v`                                                                                                                                                                                        | `#S v`, `#N`, `#L v`, `#R v` | Tagged sum type values (`:Option`, `:Either`)                  |
| **Union Branch Index Selectors**     | `#` `[1-9][0-9]*`                                           | `#1`, `#2`, `#12`                                                                                                                                                                                                                | N/A                          | 1-based index selecting target branch in `:Union( ... )`       |
| **Enum Domain Constants**            | `#` `[A-Z0-9_]+`                                            | `#DEV`, `#PROD`, `#HTTP`                                                                                                                                                                                                         | N/A                          | Nominal constant values declared in `:Enum [ ... ]`            |
| **Metadata Constraint Keys & Flags** | `#` `[a-zA-Z0-9_]+`                                         | `#size`, `#unsigned`, `#exact`, `#minSize`, `#maxSize`, `#minIncl`, `#maxExcl`, `#regex`, `#invertible`, `#offset`, `#zoned`, `#audited`, `#preserveIndent`, `#strip`, `#equatable`, `#comparable`, `#filterIncl`, `#filterExcl` | N/A                          | Keys and flags inside metadata blocks `{ ... }` and directives |

---

### 3.2 Dual-Track Sigils: Colon Symbol (`:`) Bound Typic Sigil

The colon character (`:`) is the canonical prefix sigil for the Typic Track in STVN.

* **The Leading Prefix Rule:** The colon **must always** be attached directly as a prefix to an identifier (e.g., `:type`, `:Int`, `:UserAccount`) without intervening whitespace.
* **The No-Infix Rule:** The colon is **never** a structural delimiter, infix punctuation mark, key-value separator (JSON/YAML style), or statement terminator. A standalone colon token `:` is a fatal lexical error (`ERR_BARE_COLON_PROHIBITED`, `trap7_infix_colon.stvn`). Sibling elements delimit strictly with whitespace; grouping delimits strictly with braces, brackets, and parentheses.

| Category                                     | Token Pattern                                                             | Examples                                                                                                                           | Context / Purpose                                                                                                                                                             |
|:---------------------------------------------|:--------------------------------------------------------------------------|:-----------------------------------------------------------------------------------------------------------------------------------|:------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **Root Block Keywords**                      | `:meta`, `:defs`, `:type`, `:body`                                        | `:meta { ... }`<br>`:defs { ... }`<br>`:type :AppPayload`<br>`:body ( ... )`                                                       | Declares mandatory and optional top-level document sections                                                                                                                   |
| **Module Include Directive**                 | `:include`                                                                | `:include [ "lib.stvn_d" ]`                                                                                                        | File-system ingestion directive. Physically loads external definition files (`.stvn_d`, `.stvn_di`) into the compilation unit. Prohibited in flat hermetic files.             |
| **Package Enclosure Directive**              | `:package`                                                                | `:package :org/example { ... }`                                                                                                    | Lexical namespace boundary. Scopes contained definitions under a common path prefix within the document AST.                                                                  |
| **Scoped Import Directive**                  | `:use`                                                                    | `:use [ :org/example { #strip } ]`                                                                                                 | In-memory namespace projection and symbol alias directive. Projects or aliases symbols from already-ingested packages into lexical scope. Never executes file or network I/O. |
| **Orthogonal Base Type Tokens**              | `:Boolean`, `:Int`, `:Float`, `:String`                                   | `:Boolean`, `:Int`, `:Float`, `:String`                                                                                            | Pure atomic base scalar type identifiers                                                                                                                                      |
| **Algebraic & Collection Type Constructors** | `:Tuple`, `:Enum`, `:Option`, `:Either`, `:Union`, `:Seq`, `:Set`, `:Map` | `:Tuple( ... )`, `:Enum [ ... ]`, `:Option( ... )`, `:Either( ... )`, `:Union( ... )`, `:Seq( ... )`, `:Set( ... )`, `:Map( ... )` | Parameterized sum, product, and collection type constructors                                                                                                                  |
| **Standard Library Prelude Types**           | `:org/stvnadore/prelude/` `[A-Za-z0-9_]+`                                 | `:org/stvnadore/prelude/UuidLowerCase`, `:org/stvnadore/prelude/Sha256LowerCase`, `:org/stvnadore/prelude/Port`                    | Standard library domain types located under `:org/stvnadore/prelude/*`                                                                                                        |
| **Nominal User-Defined Type Identifiers**    | `:` `[A-Z][a-zA-Z0-9_]*`                                                  | `:HostName`, `:ServerConfig`, `:RouteTable`                                                                                        | User-defined type names declared inside `:defs` and referenced across schemas                                                                                                 |

```stvn
// VALID: Colon as prefix sigil
  :defs {
  :PortNumber { #unsigned #size 16 } :Int
  :ServerConfig :Tuple(:String :PortNumber)
  }
  :type :ServerConfig
  :body ("localhost" 8080)

  // INVALID: Colon as JSON-style key-value separator
  "host": "localhost"
// FATAL: Lexical/Parse error (bare colon infix separator prohibited: ERR_BARE_COLON_PROHIBITED)
  port: 8080
// FATAL: Lexical/Parse error (bare colon infix separator prohibited: ERR_BARE_COLON_PROHIBITED)
```

---

### 3.3 Whitespace Discipline & Canonical Formatting Rules

`ij_stvnadore_core` is the **Single Formatting Authority and Reference Implementation Standard** for the STVN 2.0.0 ecosystem across all language implementations (Java, IDE plugins, Rust, and TypeScript).

STVN enforces strict lexical whitespace discipline and defines two distinct formatting operations (**Operation 1: Non-Destructive Authoring Source Formatting** and **Operation 2: Canonical IR Projections**) alongside the frozen Content-Addressable Storage (CAS) normalizer:

1. **Permissible Whitespace:** The only valid structural and indentation whitespace characters are standard ASCII spaces (`U+0020`), carriage returns (`\r`, `U+000D`), and line feeds (`\n`, `U+000A`).
2. **Strict Zero-Tab Invariant:** Tab characters (`\t`, `U+0009`) are **completely prohibited** as structural or indentation whitespace throughout STVN documents, in comments, and unescaped in single-line strings. The presence of a raw tab character outside the verbatim body of a fenced string is a fatal syntax violation (`ERR_TAB_CHARACTER_FORBIDDEN`). Tab characters inside single-line strings must be escaped (`\t`). Raw, unescaped tab characters are permitted exclusively within the verbatim body content of fenced multi-line strings governed by Rule STR-04 (§ 5.3).
3. **Canonical Indentation Standard:** Canonical STVN formatting dictates a strict 2-space indentation standard (`indentWidth = 2`). All nested blocks (inside `{ ... }`, `( ... )`, `[ ... ]`) indent by 2 spaces per hierarchy level.
4. **Zero Bracket & Empty-Delimiter Padding:** Both source formatting and canonical IR projections emit zero (`0`) spaces between constructor keywords and opening delimiters (`:Tuple(`, `:Enum[`), immediately inside `(` ... `)` and `[` ... `]`, inside single-line map literals (`{["k" "v"]}`), and inside empty delimiters (`{}`, `[]`, `()`). Canonical IR projections separate non-delimiter sibling tokens by a single ASCII space (`[1 2 3]`, `("host" 8080)`), whereas Operation 1 source formatting preserves tabular target-column alignment across alignable same-line gaps with `authoredSpaces >= 2` (§ 3.3.1).
5. **Operation 1 — Non-Destructive Authoring Source Formatting (`StvnSourceFormatter` & `StvnSourceFormatterOptions` -> `shared-fixtures/formatting/source_pretty/`):**

- **Input Domain:** Operates directly on the Pass 1 Concrete Syntax Tree (`StvnParser.stvnDocument()`) and hidden-channel `//` line comment tokens (`CommonTokenStream`), succeeding on any Pass 1 syntactically valid STVN 2.0.0 document even when Pass 2–4 semantic errors exist in `:defs`, `:type`, or `:body`.
- **Public Configuration (`StvnSourceFormatterOptions` & `NestedContainerWrapPolicy`):** Exposes independent section-scoped container wrapping policies `(schemaNestedWrapPolicy, payloadNestedWrapPolicy)` in `org.stvnadore.core.printer`, where each policy is `NestedContainerWrapPolicy.PRESERVE_AUTHORED` or `NestedContainerWrapPolicy.EXPAND_NESTED`. `StvnSourceFormatterOptions.DEFAULT` sets both policies to `PRESERVE_AUTHORED`, and `StvnSourceFormatter.format(String)` delegates to `format(source, StvnSourceFormatterOptions.DEFAULT)`.
- **Non-Destructive Preservation Invariant:** Preserves 100% of authoring constructs:
    - Standalone and trailing end-of-line `//` comments (`COMMENT` tokens routed to ANTLR `channel(HIDDEN)`), including bidirectional target-column anchoring (`>= 1` spaces) and widest-row `1`-space peer anchoring before trailing same-line `//` comments (§ 3.3.1).
    - Authored blank lines inside blocks (collapsing 2 or more consecutive blank lines to at most 1 blank line).
    - `:package` blocks, `:use` directives, and `:include` directives.
    - `#CONST` constant definitions and references, plus unreferenced `:defs` entries.
    - User-authored short vs. long keywords (`#T` vs. `#TRUE`, `#F` vs. `#FALSE`, `#S` vs. `#Some`, `#N` vs. `#None`, `#L` vs. `#Left`, `#R` vs. `#Right`), authored simple (`"..."`) vs. fenced (`"""[TAG]\n...[TAG]"""`) string framing, valid `[TAG]` spellings (`[BRIEF]`, `[SQL]`, `[REGEX]`, `[SHA256-...]`), valid `"..."` escape spellings (`\/`, `\r`, `\b`, `\f`, `\uXXXX`, UTF-16 surrogate pairs vs. raw UTF-8), and explicit vs. inferred sum tags.
- **Normalizations Performed by `StvnSourceFormatter`:**
    - *Automatic Root-Section Canonical Reordering:* When a document declares at most one of each root section (`:meta`, `:defs`, `:type`, `:body`) and every declared root section is structurally complete, `StvnSourceFormatter` losslessly reorders out-of-order root sections into canonical `:meta -> :defs -> :type -> :body` order, migrating each section's contiguous leading `//` comments and same-line trailing `//` comment with that section. Duplicate or incomplete root sections fail fast with `StvnSyntaxCancellationException`.
    - *2-Space Indentation Hierarchy (`indentWidth = 2`):* Document root `{` and `}` sit at column 0; top-level sections (`:meta`, `:defs`, `:type`, `:body`) sit at column 2; `:meta` entries and `:defs` top-level elements sit at column 4; elements inside `:package :path { ... }` sit at column 6.
    - *Multi-Line `:use` and `:include` Indentation Layouts (at `:defs` base column 4; add `+2` when nested inside `:package`):*
      - **Layout 1 (`:use` Same-Line Target and `{` / Single-Element `:include`):** `:use [ :pkg {` (or `:use [ :pkg { #strip } {`) starts at column 4, alias pairs (`:Type :Alias` or `#CONST #ALIAS`) and interior standalone comments indent to **column 8**, closing `}` indents to **column 6**, and closing `]` indents to **column 4** (or `} ]` at column 6 when authored on the same line without comments). Single-element multi-line `:include [ "a.stvn_d"` places closing `]` at **column 4**.
      - **Layout 2 (`:use` New-Line Target / Multi-Line `:include` Path List):** `:use [` starts at column 4, `:pkg {` (or `:pkg { #strip } {`) sits on a new line at **column 6**, alias pairs and interior standalone comments indent to **column 8**, closing `}` indents to **column 6**, and closing `]` indents to **column 4**. Multi-line `:include [` starts at column 4, each module path string literal (`"mod.stvn_d"`) and standalone `//` comment indents to **column 6**, and closing `]` indents to **column 4**.
    - *Delimiter & Single-Line `{ ... }` Spacing + Target-Column Anchoring:* Emits single (`1`) interior space inside non-empty **single-line** `metadataMap` blocks (`{ #facet1 v1 #facet2 v2 }`), single-line `useOptionsBlock` / `useAliasBlock` blocks, and single-line `:use` / `:include` brackets (`:use [ :pkg { #strip } ]`, `:include [ "a.stvn_d" "b.stvn_di" ]`); single (`1`) space on structural block openers (`:meta {`, `:defs {`, `:package :path {`, `:include [`, `:use [`, `{ #strip } { ... }`); single (`1`) space between variants inside `:Enum[#A #B]` and `#filterIncl [#A #B]`; zero (`0`) interior padding inside `()`, `[]`, single-line `mapLiteral` `{[k v]}`, and empty `{}` / `[]` / `()` (including comment-free empty `:package :path {}`, while preserving multi-line `{ ... }` layout when interior `//` comments exist); and target-column anchoring (`max(1, origTargetCol - currentLineCol)` when `authoredSpaces >= 2` on line-anchored rows) across all eight alignable tabular same-line gaps (§ 3.3.1).
    - *Automatic `:meta` Facet Sorting & § 6.1 5-Tier Decimal Metadata Facet Sorting:* Sorts `:meta` facets into `#name` -> `#domain` -> `#kind` order and sorts `metadataEntry` facets inside every `{ ... }` `metadataMap` constraint block into canonical § 6.1 5-tier decimal order (`1.1.1` through `5.0`) while losslessly migrating each entry's comment and blank-line slice and preserving per-entry target argument and trailing `//` comment columns (§ 3.3.1). Single-line `metadataMap` constraint blocks without interior comments (`openBrace.line == closeBrace.line`) format inline (`{ #facet1 ... #facetN }`), whereas multi-line `metadataMap` constraint blocks (`openBrace.line < closeBrace.line` or containing interior `//` comments) preserve multi-line layout by emitting `{` on the declaration line, each sorted `metadataEntry` on its own `+2`-space indented line (`baseIndent + 2`), and closing `} :TargetType` at the declaration's `baseIndent`.
    - *Section-Scoped Container Wrap Policies (`schemaNestedWrapPolicy` vs. `payloadNestedWrapPolicy`):*
      - **`schemaNestedWrapPolicy = PRESERVE_AUTHORED` (Default):** Single-line schema constructors (`:Tuple(...)`, `:Union(...)`, `:Either(...)`, `:Option(...)`, `:Seq(...)`, `:Set(...)`, `:Map(...)`, `:Enum[...]`) and single-line `metadataMap` `{ ... }` blocks without interior `//` comments remain single-line. Multi-line schema constructors (authored with a line break or `//` comment after `(`, between child schemas, or before `)`) and multi-line `metadataMap` blocks remain multi-line with 2-space indentation, keeping single-line outer wrappers inline around multi-line inner constructors (e.g., `:Seq(:Tuple(\n  ...\n))`).
      - **`schemaNestedWrapPolicy = EXPAND_NESTED`:** Single-line `:Tuple(...)`, `:Union(...)`, `:Either(...)`, and `:Map(...)` constructors that contain at least one nested non-atomic `schemaConstructor` argument (`:Seq`, `:Set`, `:Map`, `:Tuple`, `:Enum`, `:Option`, `:Either`, `:Union`) or an inline/multi-line `metadataMap` slot expand onto multiple lines recursively (one argument per indented line). Leaf 1-argument wrappers whose inner argument is atomic or nominal (`:Option(:Flag)`, `:Seq(:RawGain)`, `:Set(:QubitIndex)`), `:Enum[...]`, and single-line `metadataMap` `{ ... }` blocks remain single-line.
      - **`payloadNestedWrapPolicy = PRESERVE_AUTHORED` (Default):** Any single-line payload container (`tupleLiteral` `(...)`, `listLiteral` `[...]`, or `mapLiteral` `{[k v]}`) with `openDelim.line == closeDelim.line`, zero interior `//` comments, and zero Rule STR-04 fenced strings remains on one single line even when containing nested single-line containers. Multi-line payload containers (`openDelim.line < closeDelim.line`, or containing interior `//` comments or Rule STR-04 fenced strings) remain multi-line while preserving single-line child rows as single-line.
      - **`payloadNestedWrapPolicy = EXPAND_NESTED`:** Single-line `tupleLiteral` `(...)` and `listLiteral` `[...]` containers containing nested composite or fenced values and non-empty single-line `mapLiteral` `{[k v]}` containers expand onto multiple lines (matching `AstPrettyPrinter`), while leaf scalar/enum/constant tuples and lists (`[0.5 0.75]`, `(0 1)`) remain single-line when authored single-line; empty containers without interior comments always emit `{}`, `()`, and `[]`.
      - **Symmetric `mapEntry` Bracket Wrapping (`[ key value ]`):** Inside a multi-line `mapLiteral`, a `mapEntry` emits on a single line (`[key value]` or target-column aligned `[key   value]`, zero interior bracket spaces) strictly when zero `//` comments and zero authored line breaks exist between `[` and `]` and neither the formatted `key` nor the formatted `value` contains `\n`. Whenever an authored line break or `//` comment appears inside `[ ... ]` or either the formatted `key` or formatted `value` contains `\n` (such as a Rule STR-04 fenced string or multi-line nested container), the formatter enforces strict 4-slot bracket symmetry: `[` on its own line at `entryIndent` (plus any same-line `//` comment on `[`), `key` on its own line at `entryIndent + 2`, `value` on its own line at `entryIndent + 2`, and `]` on its own line at `entryIndent`—never emitting asymmetric `["key"\n  value\n]` or `["key" (\n  ...\n)]` forms.

6. **Operation 2 — Canonical IR Projections (`AstPrettyPrinter` -> `shared-fixtures/formatting/pretty/` & `AstCompactPrinter` -> `shared-fixtures/formatting/compact/`):**

- Operates on the lowered Pass 4 `StvnDocument` Intermediate Representation (IR), desugaring `:package` and `:use` into FQNIs, inlining `#CONST` definitions into `:type` and `:body`, pruning unreferenced `:defs`, purging redundant metadata facets (`W003`), normalizing boolean and sum forms (`#T` -> `#TRUE`), serializing all `"..."` literals via the **4-Rule Canonical Simple-String Escape Bijection** (§ 5.1.5), synthesizing universal collision-safe **`[RAW]`** (`RAW`, `RAW_1`, `RAW_2`, ...) tags across all Operation 2 fenced strings without `#regex` or `*_REGEX` special-casing, and stripping `//` comments:
- **`CanonicalStvnWriter` & `StvnSchemaFlattener` (Frozen CAS Normalizer):** Emits immutable, deterministic preimages strictly for SHA-256 Content-Addressable Storage (CAS) hashing ($f: \text{Schema} \longleftrightarrow \text{CAS Hash}$). The CAS normalizer is architecturally decoupled from presentation printers and cannot be reconfigured at runtime. Its profile is permanently frozen:
    - *Coverage:* `ALL_SECTIONS`.
    - *SymbolStyle:* `SHORT_FORM` (`#T`, `#F`, `#S`, `#N`, `#L`, `#R`).
    - *SumTypePolicy:* `FORCE_EXPLICIT` (context-free; every sum variant constructor explicitly emitted without elision).
    - *Delimiter Whitespace:* Zero bracket padding and collapsed outer `:meta` enclosure (`{:meta{#name "x"#domain "y"#kind #DEFS}:defs{...}}`).
    - *String Framing & Escape Bijection:* `:meta` strings and all schema string facets (`#regex`, `#minIncl`, `#minExcl`, `#maxIncl`, `#maxExcl`) always emit single-line `"..."` literals via the 4-Rule Canonical Simple-String Escape Bijection (§ 5.1.5). `#CONST :String` constants and `:body` `:String` payloads emit `"""[TAG]\n<s>[TAG]"""` (where `TAG` is the first candidate in `RAW`, `RAW_1`, `RAW_2`, ... such that neither `[TAG]"""` nor `"""[TAG]` occurs in `s`) if and only if `preserveIndent == true && (s.contains("\n") || s.contains("\t")) && canRepresentVerbatimInFencedString(s, true)`; otherwise they emit single-line `"..."` literals via the 4-Rule Bijection.
- **`AstCompactPrinter` & `PrinterOptions` (Configurable Presentation Serializer -> `shared-fixtures/formatting/compact/`):** Serializes documents and payloads for network transfer, caching, and IDE buffer actions across three orthogonal dimensions:
    - *Coverage:* `ALL_SECTIONS` vs. `BODY_ONLY`.
    - *SymbolStyle:* `LONG_FORM` vs. `SHORT_FORM` (defaulting to `SHORT_FORM`: `#T`, `#F`, `#S`, `#N`, `#L`, `#R`).
    - *SumTypePolicy:* `FORCE_EXPLICIT` vs. `HAPPY_PATH_INFERRED`. Under `HAPPY_PATH_INFERRED`, Option C Smart Schema Sourcing resolves schema metadata from an explicit argument, `document.defs()`, or `value.schema()`, failing closed with `IllegalStateException` on unannotated values lacking schema context.
    - *Delimiter Whitespace & String Framing:* Zero bracket padding across all delimiters (`{}`, `[]`, `()`), including prefix metadata facet blocks (`{#offset}:DateTime`, `{#unsigned #size 16 #minIncl 1}:Int`). Schema string facets always emit single-line `"..."` literals via the 4-Rule Bijection; `#CONST :String` constants and `:body` `:String` payloads emit `"""[TAG]\n<s>[TAG]"""` (`TAG` in `RAW`, `RAW_1`, `RAW_2`, ... avoiding both `[TAG]"""` and `"""[TAG]`) if and only if `(s.contains("\n") || (preserveIndent && s.contains("\t"))) && canRepresentVerbatimInFencedString(s, preserveIndent)`, and otherwise emit single-line `"..."` literals via the 4-Rule Bijection.
- **`AstPrettyPrinter` (Normative Cross-Language Pretty IR Projection -> `shared-fixtures/formatting/pretty/`):** Emits long-form keywords (`#TRUE`, `#FALSE`, `#Some`, `#None`, `#Left`, `#Right`) with `HAPPY_PATH_INFERRED` sum tag elision and deterministic `2`-space structural indentation (`indentWidth = 2`). Every `AstPrettyPrinter` output is a strict fixed point of `StvnSourceFormatter` under `schemaNestedWrapPolicy = PRESERVE_AUTHORED` (`StvnSourceFormatter.format(pretty, opts).equals(pretty)` across both `payloadNestedWrapPolicy` modes, and across all four option combinations whenever `pretty` contains no facet-free single-line nested schema constructors):
    - *Root, `:meta`, and `:defs` Enclosures:* Always format multi-line (`{\n  ...\n}`), indenting direct children by `+2` spaces. In `:meta`, each declared entry (`#name`, `#domain`, `#kind`) occupies its own `+2`-space indented line.
    - *Fenced-String Bias & Lossless Round-Trip Soundness Guard:* Whenever `AstPrettyPrinter` serializes any string — including `#regex` metadata facets, `:String` interval bounds (`#minIncl`, `#minExcl`, `#maxIncl`, `#maxExcl`), `#CONST :String` constants, and `:body` `:String` payloads (including `:Map` keys/values, `:Tuple`/`:Seq`/`:Set` elements, and sum branches) — it MUST emit a Rule STR-04 fenced verbatim string (`"""[TAG]\n...[TAG]"""`) instead of an escaped `"..."` literal if and only if: (a) the decoded string `s` contains at least one simple-string escape trigger (`\`, `"`, `\n`, or `\t`), and (b) `StvnStringCharacterPolicy.canRepresentVerbatimInFencedString(s, preserveIndent)` is `true` (meaning `s` contains zero `\r` or § 1.3 forbidden raw scalars, and either effective `preserveIndent == true` or `!isAsciiSpacesOnly(s) && !hasNonEmptyAsciiSpaceOnlyLine(s) && trimCommonIndent(s).equals(s)`). Escape-free strings and strings rejected by (b) MUST emit single-line `"..."` literals via the 4-Rule Canonical Simple-String Escape Bijection (§ 5.1.5) so `decode(print(s)) == s` holds 100% losslessly. Under `preserveIndent == false` (which always governs string metadata facets), `AstPrettyPrinter` indents non-empty body lines by `currentIndent + indentStep`, emits empty interior lines as `""`, places `[TAG]"""` inline when `!s.endsWith("\n")`, and places `[TAG]"""` on the next line at `currentIndent` when `s.endsWith("\n")`. Under `preserveIndent == true`, `AstPrettyPrinter` emits `s` verbatim at column 0 between `"""[TAG]\n` and `[TAG]"""`. Collision-safe tag selection universally selects the first candidate in `RAW`, `RAW_1`, `RAW_2`, ... where neither `[TAG]"""` nor `"""[TAG]` occurs in `s` (never special-casing `#regex` facets or `*_REGEX` `#CONST` names).
    - *Prefix Metadata Facet Blocks:* Format inline on a single line in 5-tier canonical order with single interior space padding after `{` and before `}` (`{ #offset } :DateTime`, `{ #unsigned #size 16 #minIncl 1 } :Int`, `{ #minSize 64 #maxSize 64 #regex "^[0-9a-f]{64}$" } :String`) when all emitted facets are single-line; expand to multi-line (`{` on the declaration line, each facet on its own `+2`-space indented line, and closing `} :TargetType` at the declaration's base indentation) when any facet emits a Rule STR-04 fenced string.
    - *Zero Bracket & Paren Padding:* Type constructors (`:Tuple(...)`, `:Seq(...)`, `:Set(...)`, `:Map(...)`, `:Option(...)`, `:Either(...)`, `:Union(...)`), enumerations (`:Enum[#A #B]`, `#filterIncl [#A #B]`), and inline payload collections (`[1 2 3]`, `("host" 8080)`, `["k" 1]`) emit zero whitespace before `(` / `[` and zero interior padding adjacent to `(`, `)`, `[`, `]`.
    - *Structural Multi-Line Schema Wrapping (`:Tuple(...)` & `:Union(...)`):* Emit multi-line (newline after `(`, each child schema on its own `+2`-space indented line, newline before `)`) if and only if at least one direct child is an inline anonymous schema carrying non-empty prefix metadata facets (`{ ... }`) or recursively contains a multi-line `:Tuple(...)` or `:Union(...)` schema or a multi-line prefix metadata facet block through any chain of intermediate constructors (`:Tuple`, `:Union`, `:Option`, `:Either`, `:Seq`, `:Set`, `:Map`); otherwise emit inline (`:Tuple(:Host :Port :Boolean)`).
    - *Structural Multi-Line Payload Container Wrapping:* Empty containers emit `{}`, `[]`, `()`. Non-empty `:Map` payloads always emit multi-line (`{\n  [k v]\n}`), where each `mapEntry` emits inline (`[key value]`) when both `key` and `value` format on a single line, and wraps symmetrically across four slots (`[` at `entryIndent`, `key` at `entryIndent + 2`, `value` at `entryIndent + 2`, `]` at `entryIndent`) whenever either `key` or `value` emits `\n` (such as a Rule STR-04 fenced string or multi-line nested container). Non-empty `:Seq`, `:Set`, and `:Tuple` payloads emit multi-line if and only if at least one element (unwrapping `:Option`, `:Either`, and `:Union` variant wrappers) is a structured container (`:Map`, `:Tuple`, `:Seq`, `:Set`) or a multi-line Rule STR-04 fenced string; scalar-only collections and tuples emit inline.
    - *Golden Conformance Quartets:* All language toolchains and IDE formatters verify Operation 1 (`StvnSourceFormatter`) and Operation 2 (`AstPrettyPrinter` and `AstCompactPrinter`) compliance, idempotency, fixed-point convergence, and semantic IR equivalence against the authoritative golden quartets in `shared-fixtures/formatting/{input,source_pretty,pretty,compact}/`.
- **Transitive Reachability Invariant:** IR serializers compute the reachability closure of nominal type and constant definitions reachable from the root `:type` and `:body`. All reachable definitions are emitted in `:defs`.
- **Universal Alias Desugaring:** Scoped aliases declared via `:use` desugar directly into Fully Qualified Nominal Identifiers (FQNIs). Canonical IR output contains zero `:package` or `:use` wrappers.
- **Dead-Code Elimination:** Definitions unreferenced by the root `:type` or `:body` payload are strictly pruned in Pass 4 IR projections.
- **Topological Ordering:** Retained definitions in `:defs` emit in topological dependency order (dependencies precede dependents) in Pass 4 IR projections.

7. **String Capacity Governance (§ 5.1.5 & § 6.1):**

- **Concrete Default Allocation Limit:** Unadorned `:String` instances default to character bounds `{ #minSize 0 #maxSize 16777216 }` (16 MiB allocation ceiling). Explicit `{ #minSize 0 }` is a redundant tautology triggering warning `W003` (`WARN_REDUNDANT_METADATA_FACET`) and purged during IR normalization.
- **Default Inspection Threshold:** 4,096 characters.
- **Logical Character Cardinality:** Bounded strings declare `{ #maxSize N } :String` or `{ #minSize 1 #maxSize N } :String`. The `#maxSize` facet itself accepts unbounded integer values ($N \in \mathbb{N}^+$, e.g. `#maxSize 16777216000000`). Machine bit-width facet `#size` is prohibited on `:String`.

#### 3.3.1 Tabular Target-Column Anchoring & Bidirectional Trailing Comment Alignment

Operation 1 source formatters (`StvnSourceFormatter` and IDE PSI formatters) enforce **1-based target-column anchoring** (computed using equivalent `0`-based line character offsets) across both alignable horizontal token gaps and trailing same-line `//` comments:

1. **Universal Same-Line Target-Column Anchoring (`authoredSpaces >= 2`):**
   Whenever two adjacent AST constructs separated by an alignable horizontal gap sit on the same input line (`leftStop.line == rightStart.line`, with zero intervening comments) and the output line starts at an authored line-start token (`firstTokOnOutputLine` was the first `DEFAULT_CHANNEL` token on its input line):

   $$\text{authoredSpaces} = \text{rightStart.startIndex} - \text{leftStop.stopIndex} - 1$$

   $$\text{emittedSpaces} = \begin{cases} \max(1,\; \text{origTargetCol} - \text{currentLineCol}) & \text{if } \text{authoredSpaces} \ge 2 \text{ and line is anchored} \\ 1 & \text{otherwise} \end{cases}$$

   where `origTargetCol = rightStart.charPositionInLine` and `currentLineCol` is the `0`-based character index immediately after emitting the left construct. Repairing under-indented prefixes (`2 -> 4` spaces), over-indented prefixes (`6 -> 4` spaces), or interior single-line metadata maps (`{#unsigned  #size 8}` -> `{ #unsigned #size 8 }`) holds `rightStart` locked at `origTargetCol`. The eight normative alignable gap categories are:
   - **`:meta` Entries:** `#name` / `#domain` / `#kind` -> value, captured per entry before 3-tier reordering.
   - **`TypeDefinition` (`:defs` & `:package`):** `:TypeName` -> `{` (or `schemaType` when `metadataMap` is absent), and closing `}` of `metadataMap` -> `schemaConstructor` / `typeKeyword` on the same line.
   - **`ConstantDefinition` (`:defs` & `:package`):** `#CONST_NAME` -> `{` (or `schemaType`), closing `}` of `metadataMap` -> `schemaConstructor` / `typeKeyword`, and `schemaType` -> right-hand-side `value` on the same line.
   - **`:use` Directives:** `:pkg/path` -> `{` (options or alias map block on the same line), plus alias pairs `:OrigType` -> `:LocalAlias` and `#ORIG_CONST` -> `#LOCAL_ALIAS`.
   - **Multi-Line `metadataMap` Entries:** `#facetKeyword` -> `metadataValue` / `variantList` on the same line inside any multi-line `metadataMap`, captured per entry before 5-tier sorting.
   - **Composite / Sum Schema Arguments:** Closing `}` of an inline single-line `metadataMap` -> `:TargetSchema` inside multi-line constructors, and adjacent sibling `schemaType` arguments on a single line (`:Map(:Id    :Int)`).
   - **Root `:type` & `:body` Headers:** `:type` -> `schemaType` and `:body` -> `value` on the same line.
   - **Payload Values (`:body` & `#CONST` RHS):** Map entry `key` -> `val` inside `[key          val]`, adjacent elements inside single-line `tupleLiteral` `(...)`, `listLiteral` `[...]`, and `mapLiteral` `{[...] [...]}`, and explicit sum variant tags (`#Some`/`#S`, `#Left`/`#L`, `#Right`/`#R`, `#<k>`) -> operand `value` on the same line.

2. **Bidirectional Trailing `//` Comment Column Anchoring & Widest-Row Peer Detection:**
   When a single-line comment (`//`) appears on the same line after a syntax token (`prevDefaultToken.line == commentToken.line`):

   $$\text{authoredCommentSpaces} = \text{commentToken.startIndex} - \text{prevDefaultToken.stopIndex} - 1$$

   $$\text{emittedSpacesBeforeComment} = \begin{cases} \max(1,\; \text{origCommentCol} - \text{currentLineCol}) & \text{if line is anchored and } \text{isColumnAnchored}(\text{commentToken}) \\ 1 & \text{otherwise} \end{cases}$$

   where `origCommentCol = commentToken.charPositionInLine`, and `isColumnAnchored(commentToken)` holds if and only if `authoredCommentSpaces >= 2` **or** an adjacent code+comment line ($L - 1$ or $L + 1$) or peer entry in the same reordered `:meta` / multi-line `metadataMap` block has a trailing `//` comment at the exact same `origCommentCol`:
   - **Zero-Space Normalization (`0` -> `1`):** `8080// port` normalizes to `8080 // port`.
   - **Isolated Single-Space Stability (`1` -> `1`):** `8080 // port` without a peer `//` at `origCommentCol` retains `1` space.
   - **Bidirectional & Widest-Row Peer Preservation:** Multi-space comments (`N >= 2`) and widest-row `1`-space peer comments hold `origCommentCol` across both prefix shrinkage and prefix growth (`2 -> 4` spaces) without drifting rightward.

```stvn
{
  // tabular_column_anchoring.spec.stvn
  :meta {
    #name    "tabular_column_anchoring"
    #domain  "spec"
    #kind    #BODY
  }
  :defs {
    :PacketTag {
      #minSize  4                  // lower length bound
      #maxSize  24                 // upper length bound
      #regex    "^PKT-[A-Z0-9-]+$" // identifier grammar (1-space peer anchor)
    } :String
    :RackSlot   { #unsigned #size 8 #maxExcl 64 }  :Int
    :RackRow    :Tuple(:PacketTag :RackSlot)
  }
  :type :Seq(:RackRow)
  :body [
    ("PKT-A1"       7)
    ("PKT-NORTH-02" 32)
  ]
}
```

```stvn
{
  // aligned_trailing_comments.spec.stvn_i
  :meta {
    #name "aligned_trailing_comments"
    #domain "spec"
    #kind #BODY_INCLUDE
  }
  :defs {
    :use [ :org/stvnadore/prelude {                   // <-- Aligned trailing comment
        :Port :Port                                   // <-- Aligned trailing comment
        #SHA256_LOWER_CASE_REGEX #SHA256_LOWER_CASE_REGEX // <-- Aligned trailing comment
      }                                               // <-- Aligned trailing comment
    ]
    :CheckmarkedPort :Tuple(:Port { #maxSize 128 #regex #SHA256_LOWER_CASE_REGEX } :String)
  }
  :type :CheckmarkedPort
  :body (8080 "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef")
}
```

When Operation 1 source formatters (`StvnSourceFormatter` and IDE PSI formatters) permute facets inside a `:meta` section or a multi-line `{ ... }` `metadataMap` constraint block into canonical order, interior `//` comments and single blank lines partition deterministically as follows:

1. **Opening-Brace Header Comment:** Any `//` comment on the same line as the opening `{` (`:meta { // header`, `{ // constraints`) remains anchored to `{` using the horizontal padding formula above.
2. **Comment-Slice Ownership (`0 .. N - 1`):** Each entry at authored index $k$ owns all standalone `//` comment lines after the preceding entry's line (or after the opening `{` line when $k = 0$) up to entry $k$, any single blank lines inside that leading `//` comment group, any single blank line between the last leading `//` comment and entry $k$, and any same-line trailing `//` comment on entry $k$'s stopping line.
3. **Inter-Entry Blank-Line Migration & Index-`0` Suppression:** An entry at authored index $k > 0$ preceded by at least one blank line (`firstSliceLine - prevEntryStopLine >= 2`) carries `hadBlankLineBefore = true` to its sorted position when emitted at sorted index $i > 0$. Any blank line at sorted index $i = 0$ (immediately after `{`) is suppressed, and blank lines immediately after `{` before authored index $k = 0$ do not fabricate inter-entry blank lines when entry $0$ moves to sorted index $i > 0$.
4. **Standalone Footer Comments:** Standalone `//` comments appearing after the final authored entry's stopping line and before closing `}` remain anchored at the bottom of the block before `}`, preserving at most one blank line after the last sorted entry (`footerHadBlankLineBefore`) and at most one blank line between footer comment paragraphs.

---

### 3.4 Comment Tokens

1. **Single-Line Comments (`//`)**: The lexer routes all characters from the double-slash token (`//`) through the end-of-line boundary to the `HIDDEN` token channel (`channel(HIDDEN)`), hiding comments from `StvnParser` during AST and IR construction while retaining them in `CommonTokenStream` for non-destructive preservation by `StvnSourceFormatter`.
2. **Block Comments Prohibited**: STVN does not support multi-line block comments (`/* ... */`). Documentation spanning multiple lines **must** use contiguous single-line `//` tokens.
3. **Comment Token Isolation**: The hash character (`#`) **must not** be used for documentation or prose. Using `#` for freeform text causes a fatal lexical error.

```stvn
// VALID: Single-line documentation
// Contiguous single-line documentation comment block

  #INVALID_COMMENT
// FATAL: Parse error (unexpected symbol token '#INVALID_COMMENT')
  /* INVALID_BLOCK */
// FATAL: Parse error (unexpected token '/*')
```

---

### 3.5 Metadata Annotation Placement Rules

Metadata constraint blocks `{ ... }` **must immediately precede** the target type identifier they configure:

```stvn
// VALID: Metadata block prefixes the target type
  :Port     { #unsigned #size 16 #minIncl 1 } :Int
  :Username { #minSize 3 #maxSize 16 #regex "^[a-z0-9_]{3,16}$" } :String
  :Flag     { #equatable #TRUE } :Float

  // INVALID: Suffix or wrapped metadata placement
  :BadPort1 :Int { #minIncl 1 }         // FATAL: Syntax error
  :BadPort2(:Int { #minIncl 1 })       // FATAL: Syntax error

  // INVALID: Ungrounded empty metadata block (Section 3.5.1)
  :BadPort3 {} :Int                     // FATAL: ERR_EMPTY_METADATA_BLOCK
  #BAD_CONST {} :Int 80
// FATAL: ERR_EMPTY_METADATA_BLOCK
```

#### 3.5.1 Empty Metadata Block Prohibition

Empty metadata blocks (`{}`) are prohibited on type definitions and constant definitions. An author must omit the `{}` tokens or specify valid metadata facets. Violations emit diagnostic `ERR_EMPTY_METADATA_BLOCK`.

#### 3.5.2 Explicit Boolean Trait Facet Requirements & Reserved Facet Keyword Boundary

Boolean trait facets (`#preserveIndent`, `#equatable`, and `#comparable`) require an explicit boolean argument (`#TRUE`, `#FALSE`, `#T`, `#F`, or a `#CONST` reference resolving to `:Boolean`):

1. **Incomplete Boolean Trait Facets (`E008` / `ERR_INCOMPLETE_TRAIT_FACET`):** Omitting the boolean argument (e.g., `{ #preserveIndent }`, `{ #preserveIndent #maxSize 64 }`, `{ #equatable #minIncl 0 }`, or `{ #comparable }`) emits `E008` (`ERR_INCOMPLETE_TRAIT_FACET`: `"Metadata facet '<#facet>' requires an explicit boolean value (#TRUE or #FALSE)"`) pinned strictly to the incomplete trait facet token without consuming any subsequent facet keyword.
2. **Non-Boolean Argument Rejection (`E008` / `ERR_INVALID_METADATA_FACET`):** Supplying a non-boolean literal or bare-word identifier (e.g., `{ #preserveIndent 10 }` or `{ #preserveIndent true }`) emits `E008` (`ERR_INVALID_METADATA_FACET`) with the identical single-quoted STE guidance.
3. **Reserved Facet Keyword `#CONST` Boundary:** Across all value-bearing metadata facets (`metadataValue` and `metadataUnknownArg`), the 27 reserved facet keywords (`reservedFacetKeyword`: `#size`, `#unsigned`, `#minIncl`, `#maxIncl`, `#minExcl`, `#maxExcl`, `#minSize`, `#maxSize`, `#exact`, `#equatable`, `#comparable`, `#invertible`, `#strip`, `#preserveIndent`, `#regex`, `#filterIncl`, `#filterExcl`, `#ns`, `#us`, `#ms`, `#s`, `#offset`, `#zoned`, `#audited`, `#name`, `#domain`, `#kind`) are strictly excluded from `facetConstRef` and are never consumed as `#CONST` value arguments to a preceding metadata facet.

#### 3.5.3 Unrecognized Metadata Facet Recovery

Metadata facet maps on declarations (`metadataMap`) accept unrecognized facet entries without triggering parser panic mode recovery.

1. The parser consumes unknown facet entries into a dedicated parse tree node (`metadataUnknownEntry : unknownFacetKeyword (schemaType | metadataUnknownArg)?`), excluding all 27 reserved facet keywords from `metadataUnknownArg` so trailing canonical facets remain intact.
2. Semantic validation emits diagnostic `ERR_UNRECOGNIZED_METADATA_FACET` pinned strictly to the unrecognized facet identifier token coordinate interval `[startOffset, endOffset)`.
3. The containing declaration registers as a poisoned sentinel in local nominal scope. Sibling declarations in the same enclosure remain valid and export cleanly to including documents.

---

### 3.6 Module Include Directive Syntax

`:include` is a **pure physical module ingestion directive**. Every `:include` directive inside a `:defs` block **must** be enclosed within square brackets `[ ... ]` and accept **only** one or more module path string literals (`includeElement : stringLiteral ;`):

```stvn
:defs {
// Single-module physical ingestion
:include [ "network_primitives.network.stvn_d" ]

// Multi-module physical ingestion paired with scoped lexical renaming (:use)
:include [
"types/network.types.stvn_di"
"networking.net.stvn_di"
]
:use [ :org/example { #strip } ]
}
```

```stvn
{
  // INVALID: Option blocks ({ #strip }) and alias blocks ({ :Old :New }) are prohibited inside :include (E002)
  :defs {
    :include [ "types/network.types.stvn_di" { #strip } ]
  }
}
```

`:include` loads external `.stvn_d` and `.stvn_di` modules into the compilation unit without mutating canonical Fully Qualified Nominal Identifiers (FQNIs) or SHA-256 CAS hashes. Prefix stripping (`{ #strip }`) and local symbol aliasing (`{ :Orig :Local #ORIG #LOCAL }`) are supported exclusively on `:use` (§ 3.9, § 9.1.2). The `#strip` facet in `:use` is an atomic unary flag without arguments; supplying arguments fails at the parser/lowering gate. Unary `#strip` executes deterministic terminal segment slicing across slash-delimited nominal types (`:org/example/Port` -> `:Port`) and value constants (`#org/example/TIMEOUT` -> `#TIMEOUT`) within the active lexical scope.

#### 3.6.1 Empty Directive & Prohibited Block Rules

Empty bracket lists (`:include []` and `:use []`, whether inline, whitespace-padded, or multi-line) and empty option or alias blocks (`{}`) inside `:use` directives are prohibited and emit diagnostic `ERR_EMPTY_DIRECTIVE_BLOCK` (`E004`) pinned strictly to the empty delimiter pair (`[openBracket.startOffset, closeBracket.endOffset)` for `[]` and `[openBrace.startOffset, closeBrace.endOffset)` for `{}`), preserving sibling `:use` directives, sibling `:defs` declarations, and Pass 3 `:body` lowering. Any `{ ... }` block written inside `:include [ ... ]` is rejected in Pass 1 with `E002` (`STVN_SYNTAX_ERROR`) without stacking `E004`.

---

### 3.7 Namespaced and Path-Delimited Identifiers

STVN supports hierarchical, slash-delimited path identifiers in definition and value spaces. This capability allows domain modularization, namespace scoping, and structured cataloging without requiring complex package import hierarchies.

#### 3.7.1 Lexical and Syntactic Grammar Rules

A path-delimited identifier consists of a base keyword start token followed by one or more forward-slash (`/`) delimited alphanumeric segments:

* **Type Identifier Syntax:** `typeKeywordStart ( '/' IDENTIFIER )*`
  * Examples: `:net/http/Status`, `:org/stvnadore/telemetry/Header`, `:math/geo/Coordinate3D`
* **Value Identifier Syntax:** `valueKeywordStart ( '/' IDENTIFIER )*`
  * Examples: `#net/http/OK`, `#net/http/NotFound`, `#status/v1/ACTIVE`

#### 3.7.2 Semantics & Scoping Invariants

1. **Atomic Token Identity:** The complete slash-delimited token acts as a single, indivisible nominal identifier. The compiler treats `:net/http/Status` and `:Status` as distinct, non-interchangeable nominal types.
2. **Leading Prefix Rule:** The leading colon (`:`) or hash (`#`) sigil attaches only to the first segment. Subsequent segments are separated solely by forward slashes (`/`). Colons must not appear in infix positions (e.g. `:net:http:Status` is a fatal syntax error).
3. **Scoped Lexical Alias Compatibility:** Namespaced identifiers exported by an included module can be projected into flat local aliases via `:use` inside `:defs` or `:package`:
   ```stvn
   :defs {
     :include [ "networking.net.stvn_di" ]
     :use [ :net/http { :Status :HttpStatus } ]
   }
   ```

---

### 3.8 Typed Constant Definitions

A `:defs` block **MAY** bind immutable compile-time constant values to identifiers. Constant identifiers **MUST** reside in the value namespace and start with a value sigil (`#`). Type identifiers (`:`) in constant definition position are **PROHIBITED**.

#### 3.8.1 Syntax Grammar

```antlr4
defsEntry          : KW_DEFS LBRACE defsElement* RBRACE ;
defsElement        : includeStmt | packageEnclosure | useStmt | typeDefinition | constantDefinition ;
typeDefinition     : typeDefTarget schemaType ;
constantDefinition : valueKeyword schemaType value ;
```

#### 3.8.0 Empty Definition Block Invariant

Definitions schemas (`.stvn_d`, `.stvn_di`, `.stvn_bd`, or any compilation unit declaring `#kind #DEFS` or `#kind #DEFS_INCLUDE`) must include a non-empty `:defs { ... }` section. Omitting the `:defs` section entirely emits fatal diagnostic `ERR_DOCUMENT_KIND_MISMATCH` (`E031`) pinned strictly to the root opening brace `{`. Empty definition blocks (`:defs {}`) are prohibited and emit diagnostic `ERR_EMPTY_DEFS_BLOCK` (`E002`) pinned strictly to the `{}` tokens with a non-zero text span. In payload documents (`.stvn`, `.stvn_i`), `:defs` is optional, and empty `:defs {}` is rejected with `ERR_EMPTY_DEFS_BLOCK` (`E002`) without short-circuiting Pass 3 `:body` lowering when `:type` and `:body` are present and `:type` resolves to a valid schema.

#### 3.8.2 Semantics, Law 2 Nominal Schema Discipline & Substitution Rules

1. **Declaration & Law 2 Nominal `#CONST` Schema Discipline (`E008` / `ERR_INLINE_CONST_SCHEMA_PROHIBITED`):** A constant definition **MUST** declare a value keyword (`#`), a target `schemaType`, and a trailing `value` payload. Under **Law 2**, the `schemaType` of a `constantDefinition` **MUST** be **either** (a) an unadorned named nominal `:Type` reference (`typeKeyword` — local `:Port`, packaged `:net/Port`, `:use` alias, or Standard Prelude type) with zero inline `{ ... }` metadata block, **or** (b) one of the four unadorned literal-backed scalar primitives (`:Boolean`, `:Int`, `:Float`, or `:String`) with zero inline `{ ... }` metadata block:
   ```stvn
   :defs {
     :RetryCount { #unsigned #size 8 } :Int
     :ApiHost    { #regex "^[a-z.]+$" } :String
     :ByteElem   { #unsigned #size 8 } :Int
     :ByteMask   :Seq( :ByteElem )

     #MAX_RETRY   :RetryCount 3
     #API_HOST    :ApiHost "api.internal.net"
     #EMPTY_MASK  :ByteMask [ 0 0 0 0 ]
     #RAW_TIMEOUT :Int 30
   }
   ```
   Attaching any non-empty `{ ... }` metadata block directly to a `#CONST` declaration (`#X { ... } :Int 0` or `#X { ... } :Port 80`) or specifying an inline `:TimeEpoch`, `:DateTime`, `:Enum`, product (`:Tuple`), collection (`:Seq`, `:Set`, `:Map`), or sum (`:Option`, `:Either`, `:Union`) constructor directly on `#CONST` is **PROHIBITED** and emits strictly one `ERR_INLINE_CONST_SCHEMA_PROHIBITED` (`E008`) diagnostic pinned to `[schemaType.startOffset, schemaType.endOffset)`, poisoning the constant sentinel so downstream `#CONST`, metadata facet, and `:body` references emit zero secondary cascades. Empty `{}` metadata blocks (`#BAD {} :Int 0`) retain `ERR_EMPTY_METADATA_BLOCK` (`E003`) precedence, and constant cycles retain `ERR_CIRCULAR_TYPE` (`E007`) precedence.
   ```stvn
   {
     // INVALID: Inline metadata and non-nominal constructors on #CONST emit E008 (ERR_INLINE_CONST_SCHEMA_PROHIBITED)
     :defs {
       #BAD_COIL { #unsigned #size 16 } :Int 500
       #BAD_PAIR :Tuple( :Int :Int ) ( 1 2 )
     }
     :type :Int
     :body 0
   }
   ```
2. **Payload Substitution & Law 1 Brand Equality:** Referencing a constant keyword (e.g., `#MAX_RETRY`) within `:body` or within another constant expression in `:defs` performs deterministic compile-time value substitution subject to symmetric nominal brand equality ($\text{Brand}(S_C) == \text{Brand}(S_{\text{target}})$, § 9.1):
   ```stvn
   :defs {
     :RetryCount { #unsigned #size 8 } :Int
     :ApiHost    { #regex "^[a-z.]+$" } :String

     #MAX_RETRY  :RetryCount 3
     #API_HOST   :ApiHost "api.internal.net"
     #RAW_TAG    :String "v2"
   }
   :type :Tuple( :RetryCount :ApiHost :String )
   :body ( #MAX_RETRY #API_HOST #RAW_TAG )
   // Lowers to: ( 3 "api.internal.net" "v2" )
   ```
3. **Lexical Isolation:** Nominal type identifiers (`:`) **MUST NOT** appear in value positions. Value keywords (`#`) **MUST NOT** appear as nominal type declarations.
4. **Bit-Width Range Validation:** Integer literals assigned to sized integer types `{ #unsigned #size n } :Int` or `{ #size n } :Int` must not exceed declared capacity bounds ($0 \le V \le 2^n - 1$ for unsigned, $-2^{n-1} \le V \le 2^{n-1} - 1$ for signed). Out-of-bounds assignments trigger `ERR_INTEGER_OVERFLOW` before IR lowering.
5. **Type Soundness & Nominal Schema Attribution:** The assigned `value` payload **MUST** conform to the specified `schemaType` and all associated metadata constraints during `:defs` validation. When a `#CONST` declaration references a nominal `:TypeName` (`#TRAP_EXCLUDED_CONST :FinalizableState #CREATED`), Pass 2 preserves `:TypeName` (`schema.aliasName()`) on the governing schema so constraint and type-mismatch diagnostics attribute the violation to the governed nominal `:TypeName` (`':FinalizableState'`), falling back to the `#CONST` identifier only when the constant declares an unadorned literal primitive (`#BAD_STR :String 80`).
6. **Symmetric Constant Cycle & Stem Rejection (`E007`):** Constant definitions MUST form a strict Directed Acyclic Graph (DAG) across both assigned `value` expressions and `#CONST`-referenced `metadataMap` facets. Whenever a direct, mutual (`#CONST_PING <-> #CONST_PONG`), or multi-hop (`#A -> #B -> #C -> #A`) constant dependency cycle occurs, Pass 2 **MUST** emit `ERR_CIRCULAR_TYPE` (`E007`) symmetrically once on **every** participating `#CONST` declaration (pinned to its `constantDefinition` span with its rotated cycle trace) and on any direct `#STEM_CONST` constant alias referencing a circular constant, registering each as a poisoned constant sentinel so downstream `#CONST` and `:body` sites emit zero secondary `E028` (`ERR_TYPE_MISMATCH`) cascades.

---

### 3.9 Package Enclosures (`:package`) and Scoped Imports (`:use`)

Authors can organize definitions into explicit namespace packages and import symbols locally:

```stvn
:defs {
:package :org/example/network {
:Port { #unsigned #size 16 } :Int
#DEFAULT_PORT :Port 8080
}
:package :org/example/service {
:use [ :org/example/network { #strip } ]
:ServiceConfig :Tuple(:Port)
}
}
```

Like `:include [ includeElement+ ]`, a single `:use [ useElement+ ]` directive accepts one or more package import elements in left-to-right declaration order:

```stvn
{
  :defs {
    :package :propulsion/thruster {
      :Thrust { #unsigned } :Int
    }
    :package :propulsion/attitude {
      :Thrust { #unsigned #size 64 } :Int
    }
    :use [
      :propulsion/thruster { #strip }
      :propulsion/attitude { :Thrust :AttitudeThrust }
    ]
    :CombinedEnvelope :Tuple(:Thrust :AttitudeThrust)
  }
  :type :CombinedEnvelope
  :body (10 20)
}
```

#### Scoping Invariants

1. **LHS FQNI Expansion:** Relative type identifiers (`:Name`) and constant identifiers (`#NAME`) declared inside `:package :Prefix { ... }` expand immediately to `:Prefix/Name` and `#Prefix/NAME`.
2. **Scope Isolation:** `:use` directives declared inside a `:package` enclosure are isolated strictly to that enclosure. Sibling packages and the document root cannot see package-local `:use` mappings.
3. **Root Visibility:** `:use` directives declared directly under `:defs` are visible across all sibling packages and the document root `:type` section.
4. **No Package Nesting:** Enclosing `:package` within another `:package` is prohibited and emits `ERR_NESTED_PACKAGE_PROHIBITED`.
5. **No Trailing Slashes:** Specifying a trailing slash in `:package` declaration paths or `:use` target paths emits `ERR_TRAILING_SLASH_PROHIBITED` (`E002`). A trailing-slash `:package` enclosure isolates its inner declarations cleanly in Pass 2 without corrupting brace balance or suppressing Pass 3 `:body` validation on the document.
6. **Section 4.2 Eviction Integration & Multi-Element Order:** Symbols imported via `:use` undergo Section 4.2 eviction in strict left-to-right `useElement` order: multi-element `:use [ elem1 elem2 ]` is semantically identical to sequential `:use [ elem1 ]` followed by `:use [ elem2 ]`. Local definitions take precedence, explicit aliases resolve collisions, and unmitigated collisions emit `ERR_NAMESPACE_COLLISION`.
7. **Zero-I/O & Closed Resolution Domain Invariant:**
   The `:use` directive is strictly an in-memory lexical projection and symbol-aliasing mechanism. A `:use` directive **MUST NOT** perform filesystem I/O, external file resolution, or network loading.

- **Hermetic Documents (`.stvn`, `.stvn_d`, `.stvn_b`, `.stvn_bd`):** The target package specified by `useTarget` **MUST** resolve exclusively to:
    1. A zero-I/O bundled system package declared in the standard library prelude (`:org/stvnadore/prelude`, `:org/stvnadore/prelude/meta`, `:org/stvnadore/prelude/ieee754`, or `:org/stvnadore/prelude/ieee754/bits`) or the bundled repository control-plane schema (`:org/stvnadore/repo/v1`).
    2. A non-reserved co-located `:package` enclosure that declares at least one `:Type` or `#CONST` symbol (Invariant 11), or a qualified `:defs` symbol prefix declared within the *same* `:defs` block (matching exact or parent hierarchical package prefixes). Targeting any package absent from the bundled system catalogs and non-empty local `:defs` declarations (including targeting an empty or `:use`-only `:package`, or an unpopulated parent prefix such as `:org/stvnadore/repo`) emits `ERR_UNRESOLVED_PACKAGE_IN_HERMETIC_DOCUMENT` (`E035`) pinned strictly to `useTarget`.
- **Modular Documents (`.stvn_i`, `.stvn_di`):** In addition to the bundled system catalogs and non-reserved non-empty co-located `:defs` packages, `useTarget` may resolve to packages exported into the compilation unit by an explicit `:include` statement. When all `:include` directives succeed, targeting any package absent from the bundled system catalogs, non-empty local `:defs` declarations, and all `:include` modules (including targeting an empty or `:use`-only `:package`) **MUST** emit `ERR_UNDEFINED_TYPE` (`E030`) pinned strictly to `useTarget`. When one or more `:include` directives fail (`E005` or `E007`), Pass 2 suppresses cascading `E030` diagnostics on non-reserved external package targets (which a failed module might legitimately export), but **MUST ALWAYS** emit `ERR_UNDEFINED_TYPE` (`E030`) on syntactically valid `useTarget` paths inside the closed reserved runtime namespace (`:org/stvnadore` or `:org/stvnadore/*`, under non-system authority) that do not match an authoritative bundled system package (`:org/stvnadore/prelude`, `:org/stvnadore/prelude/meta`, `:org/stvnadore/prelude/ieee754`, `:org/stvnadore/prelude/ieee754/bits`, or `:org/stvnadore/repo/v1`), because no user `:include` module can ever legally export `:org/stvnadore/*` (Invariant 8).
- **Direct-Package Symbol Projection Isolation:** While `useTarget` package-existence validation accepts exact or parent hierarchical package prefixes, `:use` symbol projection (`{ #strip }` and explicit `{ :Orig :Local #ORIG #LOCAL }` alias bindings) binds **strictly direct members** of `useTarget` (whose canonical FQNI carries zero additional `'/'` path separators after `useTarget + "/"`). Importing a parent package (such as `:org/stvnadore/prelude` or `:org/stvnadore/prelude/ieee754`) never leaks symbols declared in nested sub-packages (`:org/stvnadore/prelude/meta` or `:org/stvnadore/prelude/ieee754/bits`).


8. **Reserved Package Namespace Invariant:**
   User-authored documents MUST NOT declare a `:package` enclosure, qualified type definition, or qualified constant definition targeting the reserved runtime namespace `:org/stvnadore/*` (e.g., `:org/stvnadore/prelude`, `:org/stvnadore/prelude/meta`, `:org/stvnadore/prelude/ieee754`, `:org/stvnadore/prelude/ieee754/bits`, or any path with prefix `:org/stvnadore/`). The `:org/stvnadore/*` namespace hierarchy is strictly reserved for intrinsic runtime substrates and the standard library prelude (§ 11.1). Declaring a reserved package prefix in a user document is an unrecoverable semantic error (`ERR_RESERVED_PACKAGE_PROHIBITED`, diagnostic code `E037`).
9. **Single-Target & Non-Redundant Alias Mapping Invariant (`E005`):**
   Within any single lexical scope (`root :defs` of one compilation unit, or one `:package` enclosure block), each target package path MUST appear in at most one structurally valid `useElement` (across both multi-element `:use [ ... ]` lists and sequential `:use` statements in that scope). Repeating a `:use` package target in the same scope emits `ERR_DUPLICATE_MODULE_IMPORT` (`E005`) pinned strictly to the duplicate later `useElement` span, while cross-file diamond `:include` convergence (§ 4.1) and independent `:use` directives in distinct `:package` scopes remain valid. Within a single `useAliasBlock` (`{ ... }`), repeating an identical `(LHS, RHS)` mapping pair (including relative vs. package-qualified LHS forms) emits `ERR_DUPLICATE_MODULE_IMPORT` (`E005`) pinned strictly to the duplicate later `useMapAlias` span.
10. **1-to-Many VOP Nominal Rebranding & Coordinate-Pinned `:use` Collisions (`E006`):**
    A single `useAliasBlock` MAY bind one upstream `:Type` or `#CONST` symbol to multiple **distinct** local RHS alias names (`:LaserDriveMa :PrimaryDriveMa` and `:LaserDriveMa :BackupDriveMa`), projecting and rebranding each local alias while evicting the bare symbol from `{ #strip }` if `#strip` is also active. Conversely, binding two symbols to the same local RHS name or colliding across `{ #strip }` projections emits `ERR_NAMESPACE_COLLISION` (`E006`) with `:use`-specific remediation guidance, pinned strictly to the offending later `useElement` span (`{ #strip }` collision) or offending later `useMapAlias` RHS token span (`[rhs.startOffset, rhs.endOffset)`)—never across `[0, EOF)`.
11. **Non-Empty Package Enclosure Invariant (`E002` / `ERR_EMPTY_PACKAGE_BLOCK`):**
    Every `:package` enclosure exists strictly to establish canonical FQNI namespace authority over exported `:Type` and `#CONST` declarations (§ 9.1.2) and MUST declare at least one `:Type` or `#CONST` definition:
- **Case A — Physically Empty `:package :pkg {}` (`packageElement*` empty, including whitespace-only or `//`-comment-only `{ ... }` blocks):** Emits `E002` (`ERR_EMPTY_PACKAGE_BLOCK`) pinned strictly across `[LBRACE.startOffset, RBRACE.endOffset)` (`"Empty ':package' block '{}' is prohibited; declare at least one ':Type' or '#CONST' definition or remove the ':package' enclosure"`), including alongside disjoint `ERR_TRAILING_SLASH_PROHIBITED` (`E002`) or `ERR_RESERVED_PACKAGE_PROHIBITED` (`E037`) diagnostics on `packagePath`, while suppressing secondary emission when Pass 1 recorded a syntax error inside `{ ... }` or inside `nestedPackageIllegal`.
- **Case B — Declaration-Free `:use`-Only `:package` (`packageElement*` non-empty, `0` `typeDefinition`s, `0` `constantDefinition`s, and `0` `nestedPackageIllegal`s on a valid non-reserved `packagePath`):** Because package-local `:use` bindings are strictly private (Invariant 2) and export zero symbols under `:<pkg>/*`, Pass 2 emits `E002` (`ERR_EMPTY_PACKAGE_BLOCK`) pinned strictly to `[KW_PACKAGE.startOffset, packagePath.endOffset)` (`"Package enclosure ':<pkg>' declares zero ':Type' or '#CONST' definitions; declare at least one symbol or move ':use' to ':defs'"`), while continuing to validate all inner `:use` directives (`E002`, `E004`, `E005`, `E006`, `E008`, `E030`, `E035`).
- **Fault Containment:** An empty or `:use`-only `:package` inside `:defs` MUST NOT poison sibling `:package` blocks, sibling `:defs` declarations, `StvnCompiler.compileDefsCatalog` recovery, or Pass 3 `:body` payload validation (`canValidateBody` remains `true` when `:type` and `:body` are valid).

---

### 3.10 Document Identity & `:meta` Enclosure

Every STVN document may declare an identity block using the `:meta` root enclosure:

```stvn
{
  // telemetry_schema.telemetry.stvn_d
  :meta {
    #name "telemetry_schema"
    #domain "telemetry"
    #kind #DEFS
  }
  :defs {
    :NodeId { #unsigned } :Int
  }
}
```

#### 3.10.1 Syntactic & Structural Rules

1. **Closed Enclosure:** `:meta { ... }` accepts strictly three facet keys: `#name`, `#domain`, and `#kind`. Unknown facets emit `ERR_INVALID_METADATA_FACET`.
2. **3-Tier Monotonic Order:** Facets must appear in monotonic sequence: `#name` $\longrightarrow$ `#domain` $\longrightarrow$ `#kind`. Reversals on the primary declaration of a facet emit `ERR_FACET_ORDER_VIOLATION` (diagnostic code `E008`), pinned strictly to the offending `:meta` facet keyword token (`#name`, `#domain`, or `#kind`, `[kw.startOffset, kw.endOffset)`) so ordering errors remain strictly disjoint (`kw.endOffset <= val.startOffset`) from value-literal diagnostics (`W001`, `W002`, invalid-POSIX `E008`, `E038`, `E002`, `E025`/`E026`). Duplicate `:meta` facet declarations emit strictly `ERR_DUPLICATE_METADATA_FACET` (`E008`) across `[facet.startOffset, facet.endOffset)` without stacking `ERR_FACET_ORDER_VIOLATION`.
3. **Empty Section Prohibition:** Empty `':meta {}'` sections are prohibited and emit `ERR_EMPTY_META_BLOCK` (diagnostic code `E039`), pinned strictly to `{}` (`[LBRACE.start, RBRACE.stop + 1)`).
4. **POSIX Identifier Validation:** Values for `#name` and `#domain` must be string literals matching `^[a-zA-Z0-9_-]{1,64}$`. Path slashes and dots are prohibited.
5. **Kind Enumeration:** The `#kind` facet must be one of `#BODY`, `#DEFS`, `#BODY_INCLUDE`, or `#DEFS_INCLUDE`.
6. **Reserved System Domains:** User-authored documents (both textual `.stvn`/`.stvn_i`/`.stvn_d`/`.stvn_di` and binary `.stvn_b`/`.stvn_bd` frames compiled without system authority) MUST NOT declare any system domain beginning with the reserved prefix `"stvn_"`. The `"stvn_*"` domain hierarchy is strictly reserved for compiler internals, runtime substrates, Intermediate Representation snapshots (`stvn_ir`), and Content-Addressable Storage envelopes (`stvn_cas`) (§ 1.2). Declaring a domain starting with prefix `"stvn_"` without system parser authority (`StvnParserConfig.systemAuthority() == false`) is an unrecoverable semantic error (`ERR_RESERVED_DOMAIN_PROHIBITED`, diagnostic code `E038`), pinned strictly to the `#domain` string literal token `[val.start, val.stop + 1)` in textual documents and to the exact UTF-8 `#domain` byte slice `[domainStart, domainEnd)` in binary headers. When `E038` fires on `#domain`, secondary stem-comparison warnings (`W001` and `W002`) MUST be suppressed on that `#domain` facet across textual and binary compilation units, while `#name` validates independently per-facet.
7. **Pass 3 `:body` Fault Containment on `:meta` & Filename-Stem Diagnostics:** In payload documents (`.stvn` and `.stvn_i`), diagnostics confined to the `':meta'` section (`E008`, `E009`, `E010`, omitted-`#kind` `E031`, `E038`, `E039`, `W001`, `W002`) and textual filename-stem cardinality or bare-dotfile errors (`E032` `ERR_INVALID_FILENAME_STEM`) MUST NOT short-circuit Pass 2 (`:meta` internal facet validation, `:defs`, `:type`) or Pass 3 (`:body` payload lowering) when `:type` and `:body` are present and `:type` resolves to a valid schema.

#### 3.10.2 Filename Decomposition & Binding

1. **Stem Cardinality Invariant ($1 \le |\text{stems}| \le 2$):** An STVN filename decomposes by dot (`.`) into either exactly one non-empty stem segment (`<name>.<ext>`) or exactly two non-empty stem segments (`<name>.<domain>.<ext>`). The trailing segment is the physical extension. Multi-stem filenames with three or more dot-separated stem segments (explicitly reporting the invalid stem count found before `.<ext>`) or empty interior stem segments (`foo..stvn`) are malformed and emit fatal diagnostic `ERR_INVALID_FILENAME_STEM` (`E032`). In textual documents, `E032` pins strictly to the 5-character `':meta'` keyword (`KW_META`, `[kw.startOffset, kw.endOffset)`) when a primary `metaEntry` is present, or to the root opening `'{'` delimiter (`[lbrace.startOffset, lbrace.endOffset)`) when `':meta'` is absent (preserving Byte 5 `[5, 6)` pinning in binary frames, § 10.1a). When `E032` fires, secondary stem-comparison warnings (`W001` and `W002`) MUST be suppressed while `:meta` internal facet validation, `:defs`, `:type`, and `:body` lowering continue normally (§ 3.10.1 Rule 7).
2. Single stem segments before the extension (e.g., `billing.stvn_d`) bind strictly to `name` (slot 0). If a primary `#name` declaration is lexically valid and matches `^[a-zA-Z0-9_-]{1,64}$` yet differs from `stem[0]`, the compiler emits non-fatal warning `WARN_DOCUMENT_NAME_MISMATCH` (`W001`) pinned strictly to the `#name` string literal token `[val.start, val.stop + 1)` (or `[7, 7 + name_len)` in binary frames). If a primary `#domain` declaration is lexically valid, matches `^[a-zA-Z0-9_-]{1,64}$`, and is non-reserved (or compiled with `systemAuthority == true`), the compiler emits non-fatal warning `WARN_DOCUMENT_DOMAIN_OMITTED_IN_FILENAME` (`W002`) pinned strictly to the `#domain` string literal token `[val.start, val.stop + 1)` (or `[domainStart, domainEnd)` in binary frames).
3. Two stem segments before the extension (e.g., `billing.finance.stvn_d`) bind `stem[0] = #name` and `stem[1] = #domain`. Stem-comparison warnings (`W001` `WARN_DOCUMENT_NAME_MISMATCH`, pinned strictly to the value string literal `[val.start, val.stop + 1)` in textual documents and to `[7, 7 + name_len)` / `[domainStart, domainEnd)` in binary frames) execute per-facet strictly when the primary `#name` or `#domain` declaration is lexically valid, matches `^[a-zA-Z0-9_-]{1,64}$`, and (for `#domain`) does not trigger `E038` (`ERR_RESERVED_DOMAIN_PROHIBITED`); any lexical, non-string, POSIX, duplicate-facet, or reserved-domain error on `#name` or `#domain` suppresses `W001` and `W002` on that facet without affecting the sibling identity facet. If `stem[1]` declares a non-reserved user domain (not beginning with reserved system prefix `"stvn_"`) and a non-empty `':meta'` section omits any `#domain` facet tag (or binary Byte 5 header sets `HAS_DOMAIN == 0`), the compiler emits non-fatal warning `WARN_DOCUMENT_DOMAIN_OMITTED_IN_META` (`W002`), pinned strictly to the 5-character `':meta'` keyword (`KW_META`) in textual documents and to Byte 5 `[5, 6)` (`line = 1`, `column = 5`) in binary frames.
4. Bare dotfiles lacking a non-empty stem segment (e.g., `.stvn`, `.stvn_d`) emit fatal diagnostic `ERR_INVALID_FILENAME_STEM` (`E032`), pinned strictly to `':meta'` (`KW_META`) when present or to the root `'{'` delimiter when `':meta'` is absent (Byte 5 `[5, 6)` in binary frames).
5. Core compiler emits fatal `ERR_DOCUMENT_KIND_MISMATCH` (`E031`) on kind/extension discrepancies (pinned to the `#kind` facet), non-empty `':meta'` sections omitting mandatory `#kind` on `.stvn_d`, `.stvn_di`, `.stvn_i`, `.stvn_b` (textual), and `.stvn_bd` (textual) documents (pinned strictly to the 5-character `':meta'` keyword `KW_META`), missing mandatory `':meta'` sections (pinned to the root `'{'` delimiter), prohibited modular `#kind` bit patterns (`0b10` `#BODY_INCLUDE`, `0b11` `#DEFS_INCLUDE`) in binary Byte 5 headers, missing or prohibited top-level sections (`:defs`, `:type`, `:body`) for the effective document kind, and `.stvn_bd` binary header vs. embedded `:meta` contradictions (§ 10.1a).
6. **Repository Ingress Invariant:** While local `.stvn` payloads may omit the `:meta` header for local processing, any document submitted to the schema repository or published to a registry must declare an explicit `:meta` block conforming to `STVN_REPOSITORY_SPEC.md` (§ 2.1 Ingress Gate Invariants). Repository ingress gates enforce fatal rejection (`ERR_SCHEMA_IDENTITY_MISMATCH`, `ERR_DOCUMENT_KIND_MISMATCH`, or `ERR_INVALID_FILENAME_STEM`) on documents lacking an explicit `:meta` header, exhibiting multi-stem fragmentation, or exhibiting identity divergence.

---

## 4. Module Ingestion and Namespace Isolation

### 4.1 Single-Import Constraint

A file path string literal may appear in an `:include` directive **only once** per `:defs` block. Duplicate declarations of the same file path cause the compiler to immediately throw `DuplicateModuleImportException`. *(See Appendix F.5)*.

### 4.2 Namespace Eviction Cascade

When multiple modules or `:use` projections supply the same local identifier name inside `:defs`, the compiler evaluates claims sequentially and resolves them at the closing curly brace `}` of the `:defs` block:

1. **Local Priority:** Local definitions inside the file's `:defs` block evict clashing imported raw names and `:use { #strip }` terminal projections. *(See [Appendix F.1](#f1-scenario-1-local-priority-eviction))*.
2. **Asymmetric Projection (Scoped `:use` Alias vs. Raw):** If packaged Module A's `:TypeX` is aliased via `:use [ :pkg_a { :TypeX :LocalAlias } ]`, and unpackaged Module B exports `:TypeX` raw (or Package B projects `:TypeX` via `{ #strip }`), the raw slot `:TypeX` binds to Module B while Module A's symbol is accessed through `:LocalAlias`. *(See [Appendix F.2](#f2-scenario-2-asymmetric-ingestion-alias-vs-raw))*.
3. **Dual Projection (Scoped `:use` Alias vs. Scoped `:use` Alias):** If packaged Module A and packaged Module B both export `:TypeX` and the consumer maps them to distinct local identifiers via `:use`, neither occupies the bare `:TypeX` slot and both local alias names resolve cleanly. *(See [Appendix F.3](#f3-scenario-3-dual-ingestion-alias-vs-alias))*.
4. **Unmitigated Collision (Raw vs. Raw or `:use` RHS Collision):** If two included modules export the identical unpackaged raw identifier without local override, the compiler emits `E006` (`NAMESPACE_COLLISION`) pinned strictly to the offending later `:include` module path string literal with remediation guidance recommending `:package` and `:use`. If `:use` projections collide inside a lexical scope (`{ #strip }` vs. `{ #strip }`, `{ #strip }` vs. explicit RHS alias, duplicate explicit RHS aliases, or explicit RHS alias vs. local declaration), the compiler emits `E006` (`NAMESPACE_COLLISION`) pinned strictly to the offending later `useElement` or `useMapAlias` RHS token span with `:use` alias remediation guidance, and throws `NamespaceCollisionException`. *(See [Appendix F.4](#f4-scenario-4-unmitigated-raw-vs-raw-collision-compiler-rejection))*.
5. **Gate Execution:** At the closing brace `}` of `:defs`, if any unmitigated collisions remain, the compiler stops and throws `NamespaceCollisionException`. Downstream `:type` and `:body` sections **must not** be lowered against an ambiguous root scope.

*(See [**Appendix F**](#appendix-f-module-ingestion-import-aliasing-and-collision-resolution-catalogue) for complete, executable code examples demonstrating each resolution scenario.)*

Live Link: [Namespace Eviction Cascade](https://mermaid.live/view#pako:eNpllG1v2jAQx7_K6d70DVQ8LASCtInHwprSirSTNlxVbnKAt8SOHKcPQ3z3yaHQsLxJ8rd9__v5cvYOQxUReriO1Wu45drA_ZhpJgEABiuGgbFjd7km8IQM4zwimMsNZUYoCVxG4OUZwZ1Wvym0YwwfoV7_CsMdw3lE0oi1IA0jFcciszFjMhQair4x3B8zDaFeB4awUPZpw0crhkvaiMyQhpKPkBCEKiWGj_8H_6TsGD22yTNQkiBWIY8LUKtEkiptKAKlITNapOk5yLjqNVkxvCZKwS-cxrQWUtid9mHyIkID85Jn8OEJS_4KC56UOceVTU4_MYsqDmLBMxs8C07E1sifBWXIaRXy6gh5zGsLZb-DWJk-FFOfKYrJWVBMlgCnFcDZjuFAEzwrs4VIZEbI0FRYy2yzKtv8yFa4FME2-cEg68OQazowLynhQmbwIJ9VLqMS2qyC9n3F8EEmwogNNx8Ff8mK16nX-rCkUCUJ2TZNefiHb-jUsyX3UeF4XbQcD7cwilUm5AaGmocEF_uL0trJYe1RXp3L-bn8fi6vC-nvzslPuMV_8UVmygX1qwW9WTGcchHDlGfGg0kiDEwajQ5MlsunxeBmEtwNRpOn0a3vz4P57aJE71fquLCH3J4o-MFjEVkiD3z1Shru39NDuYYqemf4iDXcaBGhZ3RONUxIJ9xK3FlzhmZLtuE9YKgpyt_qoYqVZsjkHmuYcvlLqeQYrVW-2aK35nFGNcxTm3ks-EbzzyUkI9IjlUuDnlM4oLfDN_Sajc6l0-x03Xar0fjiOB2nhu92-LLnOm7bbfRcp93sdVr7Gv4tkjYv292O2-113J7TclvdlltDioRR-uZwARb34P4f8YqIhA)

TinyURL Link: [Namespace Eviction Cascade](https://tinyurl.com/3rkzrt79)

```mermaid
flowchart TD
    A["Start Pure :include Ingestion and :use Projection"] --> B{"Identifier Collision Detected?"}
    B -- " No " --> C["Register Identifier in Scope"]
    B -- " Yes " --> D{"Is one local and one imported or stripped?"}
    D -- " Yes " --> E["Keep Local Definition; Evict Imported or Stripped Raw Name"]
    D -- " No " --> F{"Is one :use Aliased RHS and one Raw LHS?"}
    F -- " Yes " --> G["Keep Raw Name in Raw Slot; Keep :use Alias in RHS Slot"]
    F -- " No " --> H{"Are both distinct :use Aliased RHS?"}
    H -- " Yes " --> I["Keep both :use RHS Aliases; Bare Name Remains Unbound"]
    H -- " No " --> J["Unmitigated Raw vs Raw Collision; Recommend :package and :use"]
    C --> K["Reach Closing Brace '}'"]
    E --> K
    G --> K
    I --> K
    J --> K
    K --> L{"Unmitigated Collisions in List?"}
    L -- " Yes " --> M["Fail Fast: Emit E006 ERR_NAMESPACE_COLLISION"]
    L -- " No " --> N["Scope Validated: Lower Type and Body"]
```

### 4.3 Cross-Module Diagnostic Provenance Attribution

When a modular textual compilation unit (`.stvn_i` or `.stvn_di`) ingests external definitions modules via `:include`, every emitted diagnostic MUST record its authoritative originating compilation unit path (`sourcePath`) normalized to POSIX forward-slash segments:

1. **Child-Unit Provenance Binding:** Every Pass 1 lexical/syntactic diagnostic and Pass 2 metadata/schema/constant diagnostic emitted while parsing or lowering an imported `.stvn_d` or `.stvn_di` module binds `sourcePath` to that imported module's normalized path and retains the imported module's unshifted 0-based character offsets `[startOffset, endOffset)` and `(line, column)` coordinates.
2. **Parent-Directive Provenance Binding:** Diagnostics that reject the `:include` or `:use` directive in the importing unit — including prohibited `{ ... }` blocks in `:include` (`E002`), hermetic include prohibition (`E005`), empty directive blocks (`E004`), excised legacy file extensions (`E034`), duplicate module imports (`E005`), missing or unreadable target files (`E005`), payload-kind or binary-container import targets (`E005`), and unpackaged or `:use` `#strip` namespace collisions (`E006`) — bind `sourcePath` to the importing parent unit's normalized path and pin to the offending directive or element span in the parent buffer.
3. **Transitive Cycle Provenance (`E007`):** When module `B` closes an include cycle (`A -> B -> A`), `CYCLIC_MODULE_INCLUDE` (`E007`) pins to the cycle-closing `:include` element inside `B` and binds `B`'s normalized `sourcePath`.
4. **Cross-Unit Fault Containment:** Child-unit diagnostics carrying a `sourcePath` distinct from the root document's `sourcePath` MUST NOT disable Pass 3 `:body` lowering of the root document when the root document's `:type` schema resolves validly.

---

### 4.8 Enum Subset Filtering & Transitive Chaining

STVN provides enum subset filtering to restrict an existing enumeration to a subset of its variants without defining a new, disconnected type. An enum subset derives from a parent enum or from another enum subset. It creates a formal nominal subtype that preserves the binary wire layout of the root enum.

#### 4.8.1 Grammar & Facet Syntax

Enum subset filtering uses two metadata facet keywords defined in `StvnLexer.g4`:

* `#filterIncl`: Declares an inclusive allowlist. Only variants in the bracketed list are valid members.
* `#filterExcl`: Declares an exclusive denylist. Variants in the bracketed list are removed from the parent variant set.

The grammar production in `StvnParser.g4` integrates filter facets into metadata entries:

```antlr
metadataEntry  : metadataBool | metadataNum | metadataString | metadataFilter | metadataDirective
               | metadataSize | metadataFlag | metadataUnit ;
metadataFilter : (KW_FILTER_INCL | KW_FILTER_EXCL) variantList ;
variantList    : LBRACK valueKeyword* RBRACK ;
```

Filter facets attach to nominal type definitions inside a `:defs` block:

```stvn
:defs {
// Root enumeration definition
:Status :Enum [ #Pending #Active #Suspended #Deleted ]

// Inclusive subset derived from root enum
:ActiveStatus { #filterIncl [ #Active #Suspended ] } :Status

// Exclusive subset derived from root enum
:NonDeletedStatus { #filterExcl [ #Deleted ] } :Status

// Transitive subset derived from a parent subset (Chain Depth = 2)
:ReadyStatus { #filterIncl [ #Active ] } :ActiveStatus
}
```

#### 4.8.2 Target Attachment Constraints

The compiler strictly enforces the following attachment rules during schema resolution:

1. **Nominal Aliases Only:** Filter facets must attach only to nominal aliases of `:Enum` or to existing enum subsets.
2. **Inline Enum Constructor Prohibition:** Filter facets must not attach directly to an inline enum constructor.
   ```stvn
   // INVALID: Filter applied directly to inline enum constructor
   :BadSubset { #filterIncl [ #A ] } :Enum [ #A #B ] // Compile Error
   ```
3. **Constant Definition Prohibition:** Filter facets (like all non-empty inline `{ ... }` metadata blocks under § 3.8.2 Law 2) must not attach to constant definitions and emit `ERR_INLINE_CONST_SCHEMA_PROHIBITED` (`E008`) pinned to the constant's `schemaType`.
   ```stvn
   // INVALID: Filter applied to constant definition emits E008 (ERR_INLINE_CONST_SCHEMA_PROHIBITED)
   #BAD_CONST { #filterIncl [ #Active ] } :Status #Active // Compile Error
   ```
4. **Non-Enum Prohibition:** Filter facets must not attach to scalar types, collections, or composite product types.
   ```stvn
   // INVALID: Filter applied to integer scalar
   :BadInt { #filterIncl [ #A ] } :Int // Compile Error
   ```
5. **Mutual Exclusivity:** A single metadata block must not contain both `#filterIncl` and `#filterExcl`.
   ```stvn
   // INVALID: Mutually exclusive facets declared simultaneously
   :Conflict { #filterIncl [ #Active ] #filterExcl [ #Suspended ] } :Status // Compile Error
   ```

#### 4.8.3 Transitive Monotonic Narrowing Invariant

Enum subset derivation enforces monotonic narrowing across arbitrary chain depths. Every child subset must strictly narrow or maintain its immediate parent variant domain:

$$\text{AllowedVariants} (\text{Child}) \subseteq \text{AllowedVariants} (\text{Parent}) \subset \text{Variants} (\text{Root})$$

```
        ┌─────────────────────────────────────────────────────────┐
        │               :Status (Root Enumeration)                │
        │         [ #Pending #Active #Suspended #Deleted ]        │
        └────────────────────────────┬────────────────────────────┘
                                     │
                  #filterExcl [ #Deleted ] (Narrowing)
                                     ▼
        ┌─────────────────────────────────────────────────────────┐
        │           :WorkingStatus (Parent Enum Subset)           │
        │              [ #Pending #Active #Suspended ]            │
        └────────────────────────────┬────────────────────────────┘
                                     │
                  #filterIncl [ #Pending #Active ] (Narrowing)
                                     ▼
        ┌─────────────────────────────────────────────────────────┐
        │           :ImmediateStatus (Child Enum Subset)          │
        │                    [ #Pending #Active ]                 │
        └─────────────────────────────────────────────────────────┘
```

**Monotonic Narrowing Rules:**

* Every variant listed in a `#filterIncl` or `#filterExcl` facet must exist in the immediate parent type's allowed variant set.
* A child subset must not re-introduce variants excluded by any ancestor in the chain.
* If a child subset references an unknown or previously excluded variant, the compiler rejects the schema with diagnostic `ERR_MALFORMED_SCHEMA`.

```stvn
// INVALID: #Deleted was excluded by :WorkingStatus; cannot re-introduce in child
  :WorkingStatus { #filterExcl [ #Deleted ] } :Status
  :IllegalExpansion { #filterIncl [ #Deleted ] } :WorkingStatus
// Compile Error: Monotonic narrowing violation
```

#### 4.8.4 Root Declaration Ordering Invariant

Variants specified inside `#filterIncl` or `#filterExcl` bracketed lists must follow the relative declaration order of the root `:Enum`.

* Let the root enum declare variants in order $\langle v_1, v_2, \dots, v_n \rangle$.
* For any filter facet listing $\langle u_1, u_2, \dots, u_k \rangle$, the root index of $u_i$ must be strictly less than the root index of $u_{i+1}$:
  $$\text{Index}_{\text{Root}} (u_i) < \text{Index}_{\text{Root}} (u_{i+1}) \quad \forall \; 1 \le i < k$$
* If variants appear out of root declaration order, the compiler rejects the definition with diagnostic `ERR_ENUM_SUBSET_ORDER_VIOLATION` (diagnostic code `E015` / `ERR_ORDER_MISMATCH`).

```stvn
:defs {
:Status :Enum [ #Pending #Active #Suspended #Deleted ]

// VALID: Relative order matches root (#Active precedes #Suspended)
:ValidOrder { #filterIncl [ #Active #Suspended ] } :Status

// INVALID: Relative order reversed (#Suspended before #Active)
:BadOrder { #filterIncl [ #Suspended #Active ] } :Status // Compile Error: Root ordering violation
}
```

#### 4.8.5 Non-Empty Subset Invariants

An enum subset must represent a non-empty domain of valid values:

1. **Non-Empty Filter List:** A filter facet list must contain at least one value keyword token. Specifying `{ #filterIncl [ ] }` or `{ #filterExcl [ ] }` causes immediate compilation rejection (`ERR_MALFORMED_SCHEMA`).
2. **Complete Exclusion Rejection:** An exclusive filter `#filterExcl` must not exclude all remaining variants of the parent type. If the subtraction produces an empty allowed variant set, the compiler rejects the definition with `ERR_MALFORMED_SCHEMA`.
3. **No Duplicate Variants:** A filter list must not repeat a variant token (e.g., `[ #Active #Active ]`). Duplicates trigger `ERR_MALFORMED_SCHEMA`.

#### 4.8.6 Payload Validation, STE Diagnostics & Degraded Fallback

When a payload value or `#CONST` definition targets an `:Enum` or `:EnumSubset` type:

* The parser constructs a standard `StvnValue.StvnEnum` node carrying the variant keyword and the 0-based root sequential index.
* If the variant exists in the root `:Enum` but is excluded from the active subset, Pass 3 emits `E012` (`ERR_CONSTRAINT_VIOLATION`):
  `"Invalid enum value: variant '<#TAG>' is not permitted in enum subset '<:SubsetName>'; allowed variants: [...]"`
* If the variant is not declared in the root `:Enum` (or active subset and root), Pass 3 emits `E028` (`ERR_TYPE_MISMATCH`):
  `"Invalid enum value for '<:EnumOrSubsetName>': variant '<#TAG>' is not declared; allowed variants: [...]"`
* When an `:EnumSubset` declaration fails Pass 2 filter validation (co-occurring `#filterIncl` + `#filterExcl`, duplicate filter variant, non-monotonic widening, root declaration order mismatch, empty filter list, or complete variant exclusion), Pass 2 wraps the uncorrupted immediate `parentEnum` (all active parent variants) inside a Case B Grounded `PoisonedSchema` (`PoisonedSchema.bestEffortFallback`), preserving full parent variant metadata for IDE introspection while suspending secondary `:body` errors on that poisoned slot (§ 7.3.5).

---

## 5. Complete Type Taxonomy

### 5.1 Scalar Primitives & Arbitrary Bit-Widths (Orthogonal Scalar Kernel)

STVN Version 2.0.0 eliminates all compound scalar keywords (`:Int32`, `:Uint16`, `:FloatExact`, `:StringFixed36`, `:StringNonEmpty64`). The core type system provides six orthogonal base kernel types:

1. `:Boolean` (Truth values)
2. `:Int` (Arbitrary-precision signed and unsigned integers)
3. `:Float` (Machine floating-point and arbitrary-precision decimal numbers)
4. `:String` (UTF-8 character sequences)
5. `:TimeEpoch` (Physical discrete epoch tick duration timestamps)
6. `:DateTime` (Civil calendar and wall-clock timestamps)

Physical machine bit-width, signedness, arithmetic precision, temporal scale, temporal modes, and length bounds attach strictly as orthogonal metadata facets inside `{ ... }`.

| Base Token       | Compiled Base Type | Governing Facets                                        | Semantic Invariant                                                                                                                                                                                                 |
|:-----------------|:-------------------|:--------------------------------------------------------|:-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **`:Int`**       | `:Int`             | `#size <bits>`, `#unsigned`, `#minIncl`, `#maxExcl`     | Arbitrary bit-width signed/unsigned integer. Enforces discrete half-open intervals $[minIncl, maxExcl)$.                                                                                                           |
| **`:Float`**     | `:Float`           | `#size 32\|64`, `#exact`, continuous boundary facets    | IEEE-754 machine float (32 or 64-bit) or exact decimal (`#exact`). Continuous domains permit all four bound facets; `{ #exact }` enforces discrete half-open intervals $[minIncl, maxExcl)$.                       |
| **`:String`**    | `:String`          | `#minSize`, `#maxSize`, `#regex`, `#preserveIndent`     | Variable-length UTF-8 character string. Character cardinality governed strictly via `#minSize` and `#maxSize`. `#size` is prohibited.                                                                              |
| **`:Boolean`**   | `:Boolean`         | `#equatable`                                            | Two-element boolean algebra (`#TRUE`/`#T`, `#FALSE`/`#F`).                                                                                                                                                         |
| **`:TimeEpoch`** | `:TimeEpoch`       | `#s`, `#ms`, `#us`, `#ns`, `#minIncl`, `#maxExcl`       | Discrete physical elapsed ticks since Unix Epoch (`1970-01-01T00:00:00Z`). Requires exactly one mutually exclusive scale flag. Enforces discrete half-open intervals $[minIncl, maxExcl)$ on physical tick values. |
| **`:DateTime`**  | `:DateTime`        | `#offset`, `#zoned`, `#audited`, `#minIncl`, `#maxExcl` | Civil calendar and wall-clock instant. Requires exactly one mutually exclusive mode flag. Enforces discrete half-open intervals $[minIncl, maxExcl)$ on ISO-8601 timestamps.                                       |

#### 5.1.1 Integer Storage & Signedness Architecture (`:Int`)

The `:Int` keyword represents the universal integer type. All integer constraints are governed by metadata facets:

```
{ [ #unsigned ] [ #size <bits> ] } :Int
```

| Facet       | Argument                  | Default                            | Invariant                                                                                                                                                                                                                                                                                                                                                                                             |
|:------------|:--------------------------|:-----------------------------------|:------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `#size`     | Integer Literal ($\ge 1$) | 32 (Signed & Unsigned) / Unbounded | Declares exact physical storage width in bits ($n \in \mathbb{N}^+$, open upper bound in CPU-bias-free expression space). Range is $[-2^{n-1}, 2^{n-1})$ when signed, or $[0, 2^n)$ when unsigned. Explicit `{ #size 32 }` on signed `:Int` or unsigned `{ #unsigned } :Int` is a redundant tautology triggering warning `W003` (`WARN_REDUNDANT_METADATA_FACET`) and purged during IR normalization. |
| `#unsigned` | Standalone (0 arguments)  | Absent (Signed)                    | Prohibits negative sign prefixes and shifts domain from $[-2^{n-1}, 2^{n-1})$ to $[0, 2^n)$. Rejects boolean or scalar arguments. Replaces legacy `:Uint*`.                                                                                                                                                                                                                                           |

**Universal Unsigned Zero Invariant on `:Int`:** Zero (`0`, `0x0`, `0b0`, `0o0`) is the unique unsigned additive identity across $\mathbb{Z}$. Negative-signed zero integer literals across all four radices and arbitrary zero-digit runs (`-0`, `-0x0`, `-0X0000`, `-0b0`, `-0B0000`, `-0o0`, `-0O0000`) are strictly prohibited on **both signed `:Int` and unsigned `{ #unsigned } :Int`**, as well as on all integer metadata facets (`#size`, `#minSize`, `#maxSize`, `#minIncl`, `#maxExcl`), failing closed with `E009` (`ERR_INVALID_NUMERIC_LITERAL`) pinned strictly to the offending numeric literal token.

Canonical integer formulations:

- Standard signed 32-bit integer: `:Int` (Unadorned)
- Signed 64-bit integer: `{ #size 64 } :Int`
- Signed 16-bit integer: `{ #size 16 } :Int`
- Unsigned 32-bit integer: `{ #unsigned } :Int`
- Unsigned 16-bit integer: `{ #unsigned #size 16 } :Int`
- Arbitrary 7-bit unsigned integer: `{ #unsigned #size 7 } :Int`
- Bare unadorned `:Int`: Concretizes to signed 32-bit integer storage ($[-2^{31}, 2^{31} - 1]$).

#### 5.1.2 Discrete Half-Open Interval Governance

Under Value-Oriented Programming (VOP), all discrete mathematical domains reject closed upper bounds (`#maxIncl`) and open lower bounds (`#minExcl`):

```
Discrete Domain Invariant:
Intervals on discrete types MUST use half-open intervals: [minIncl, maxExcl)
```

The discrete domain rule governs four distinct type families:

1. **`:Int`**: Signed and unsigned integer domains.
2. **`{ #exact } :Float`**: Decimal currency and fixed-point domains.
3. **`:TimeEpoch`**: Physical epoch tick domains.
4. **`:DateTime`**: Calendar timestamp domains.

##### Discrete Interval Rules:

1. **Mandatory Lower Bound:** Inclusive lower endpoint `#minIncl`.
2. **Mandatory Upper Bound:** Exclusive upper endpoint `#maxExcl`.
3. **Prohibited Discrete Facets:** `#maxIncl` and `#minExcl` are strictly prohibited across all discrete types.
4. **Diagnostic Enforcement:** When a schema declares `#maxIncl` or `#minExcl` on any discrete type, the compiler halts and emits `ERR_DISCRETE_BOUND_KIND_PROHIBITED` pinned to the offending bound token.

```stvn
// VALID: Half-open interval [1, 65536) on :Int via storage bit-width
  :Port { #unsigned #size 16 #minIncl 1 } :Int

  // VALID: Half-open interval [1704067200, 1735689600) on :TimeEpoch
  :Year2024Epoch { #s #minIncl 1704067200 #maxExcl 1735689600 } :TimeEpoch

  // VALID: Half-open interval on :DateTime
  :FiscalYear2026 { #offset #minIncl "2026-01-01T00:00:00Z" #maxExcl "2027-01-01T00:00:00Z" } :DateTime

  // INVALID: Closed upper bound on :TimeEpoch triggers ERR_DISCRETE_BOUND_KIND_PROHIBITED
  :BadEpoch { #ms #minIncl 0 #maxIncl 1000 } :TimeEpoch

  // INVALID: Closed upper bound on :DateTime triggers ERR_DISCRETE_BOUND_KIND_PROHIBITED
  :BadDate { #offset #minIncl "2026-01-01T00:00:00Z" #maxIncl "2026-12-31T23:59:59Z" } :DateTime
```

When an author declares `#maxIncl` or `#minExcl` on a discrete type, the compiler halts and emits `ERR_DISCRETE_BOUND_KIND_PROHIBITED`.

#### 5.1.3 Floating-Point & Precision Architecture (`:Float`)

The `:Float` keyword represents numeric values with fractional components:

| Facet      | Argument                     | Default                  | Invariant                                                                                                                                                                                                                                                                                                                                                                                                                                                                             |
|:-----------|:-----------------------------|:-------------------------|:--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `#size`    | `32` or `64`                 | `64`                     | Configures IEEE-754 single-precision (32-bit) or double-precision (64-bit) floating-point storage. Continuous `:Float` intrinsically defaults to 64-bit double precision; explicit `{ #size 64 }` is a redundant tautology triggering warning `W003` (`WARN_REDUNDANT_METADATA_FACET`) and purged during IR normalization.                                                                                                                                                            |
| `#exact`   | Standalone (0 arguments)     | Absent (IEEE-754 binary) | Selects discrete arbitrary-precision decimal arithmetic mirroring Java `BigDecimal` (unscaled integer + 32-bit scale, variable-length wire encoding). Mutually exclusive with `#size`. Rejects boolean or scalar arguments.                                                                                                                                                                                                                                                           |
| `#maxSize` | `<N>` ($N \in \mathbb{N}^+$) | `16777216`               | Defines maximum allowable significant decimal digits (precision) of the unscaled mantissa on `{ #exact } :Float`. Unadorned `{ #exact } :Float` carries an intrinsic concrete default ceiling of `16,777,216` significant decimal digits. Explicit `{ #exact #maxSize 16777216 }` is a redundant tautology triggering warning `W003` (`WARN_REDUNDANT_METADATA_FACET`) and purged during IR normalization. `#maxSize` is prohibited on continuous `:Float` without `#exact` (`E008`). |

Continuous domains (standard `:Float` without `#exact`) represent continuous real numbers and accept all four boundary facets: `#minIncl`, `#maxIncl`, `#minExcl`, and `#maxExcl`.

**Finite Numeric Totality & Universal Unsigned Zero Invariant on `:Float`:**

1. **Finite Non-Sentinel Domain:** Every `:Float` schema (`{ #size 32 } :Float`, default 64-bit `:Float`, and `{ #exact } :Float`) represents strictly finite real or rational quantities. Non-finite IEEE-754 sentinels (`NaN`, `+Infinity`, `-Infinity`) are unrepresentable in STVN surface syntax, Canonical IR, `StvnMapper`, and `.stvn_b` wire payloads.
2. **Lexical Negative Zero Prohibition:** Every negative-signed zero floating-point literal (`-0.0`, `-0.00`, `-0.000000`, `-0.0e0`, `-0.0e+10`, `-0.0E-9`—any literal with leading `'-'` whose numeric magnitude is zero) is strictly prohibited across `{ #size 32 } :Float`, default 64-bit `:Float`, `{ #exact } :Float`, `#CONST` bindings, and all `:Float` boundary facets (`#minIncl`, `#minExcl`, `#maxIncl`, `#maxExcl`), failing closed with `E009` (`ERR_INVALID_NUMERIC_LITERAL`) pinned strictly to the numeric literal token.
3. **CPU-Bias-Free Subnormal Zero-Tie Underflow Prohibition (`roundTiesToEven`):** On continuous IEEE-754 `:Float`, any non-zero decimal literal whose magnitude rounds to `-0.0` or `+0.0` under IEEE-754 `roundTiesToEven`—specifically $0 < |v| \le 2^{-150}$ ($2^{-150} = 5^{150} \times 10^{-150}$) on `{ #size 32 } :Float` and $0 < |v| \le 2^{-1075}$ ($2^{-1075} = 5^{1075} \times 10^{-1075}$) on default 64-bit `:Float`—is rejected in pure `BigDecimal` expression space with `E009` (`ERR_INVALID_NUMERIC_LITERAL`). Smallest representable non-zero IEEE-754 subnormals ($\pm 2^{-149} \approx \pm 1.401298464324817 \times 10^{-45}$ on `#size 32` and $\pm 2^{-1074} \approx \pm 4.9406564584124654 \times 10^{-324}$ on 64-bit `:Float`) remain valid, and `{ #exact } :Float` preserves arbitrary non-zero decimal exponents within `#maxSize`.
4. **Standard Library Prelude Interchange Bridge (§ 11.1–§ 11.3):** Systems interchanging external RFC 8259 JSON payloads (`-0.0` allowed; `NaN` and `±Infinity` prohibited), IEEE-754 / YAML / SQL floating-point streams, or bit-exact FPU / WASM diagnostic frames model those out-of-band states explicitly via the Standard Library Prelude packages `:org/stvnadore/prelude/ieee754` and `:org/stvnadore/prelude/ieee754/bits` without relaxing core `:Float` totality.

```stvn
// Continuous real numbers: all four facets permitted
  :Probability { #minIncl 0.0 #maxIncl 1.0 } :Float

  // Discrete decimal currency: half-open interval required
  :Price { #exact #minIncl 0.00 #maxExcl 1000000.00 } :Float
```

```stvn
// INVALID: Signed negative zero (-0.0) and subnormal underflow (-1.0e-400) trigger E009 (ERR_INVALID_NUMERIC_LITERAL)
{
  :type :Tuple(:Float :Float)
  :body (-0.0 -1.0e-400)
}
```

#### 5.1.4 Metadata Facet Uniqueness Invariant

Under Value-Oriented Programming (VOP), metadata constraint blocks `{ ... }` represent ordered mappings of unique facet entries.

1. **Facet Uniqueness:** A facet tag identifier may appear at most once within any metadata block. Duplicate occurrences of the same facet tag are strictly prohibited.
2. **Strict Monotonic Progression:** Facet ordering requires strict monotonicity ($\text{rank}_{i+1} > \text{rank}_i$). Equal tier and sub-tier ranks are prohibited, precluding duplicate facet declarations from passing canonical ordering checks.
3. **Fail-Closed Diagnostic:** Compilers must reject duplicate facet declarations immediately and emit diagnostic code `ERR_DUPLICATE_METADATA_FACET`.
4. **Fault Isolation:** Diagnostic coordinates pin strictly to the second and subsequent duplicate facet entries. The initial valid facet entry and parent enclosure braces `{` and `}` retain zero error diagnostics.

#### 5.1.5 Simple Quoted Strings, USV Surrogate Soundness & String Cardinality Governance

Every lowered STVN `:String` value is a finite sequence of **Unicode Scalar Values (`USV`)** (`U+0000`–`U+D7FF` and `U+E000`–`U+10FFFF`), ensuring 1:1 portable totality across Java (`String`), Rust (`String`), TypeScript (`string`), and STVN Binary UTF-8:

1. **Simple Quoted Totality (`"..."`):** Double-quoted escaped strings cover 100% of the Unicode Scalar Value domain. Basic Multilingual Plane (`BMP`) scalars outside the raw source character domain are represented via `\"`, `\\`, `\/`, `\b`, `\f`, `\n`, `\r`, `\t`, or `\uXXXX` (`[0-9a-fA-F]{4}`). Supplementary scalars (`U+10000`–`U+10FFFF`) may appear either as raw UTF-8 characters (for example, `"🚀"` or `"👨‍💻"`) or as an adjacent UTF-16 surrogate-pair escape (`\uD800`–`\uDBFF` immediately followed by `\uDC00`–`\uDFFF`, such as `"\uD83D\uDE80"` $\longrightarrow$ `U+1F680`).
2. **Mandatory Surrogate-Pair Validation (`E001`):** Any unpaired high surrogate escape (`\uD800`–`\uDBFF` not immediately followed by a `\uDC00`–`\uDFFF` escape) or unpaired low surrogate escape (`\uDC00`–`\uDFFF` not preceded by a `\uD800`–`\uDBFF` escape) MUST be rejected with fatal diagnostic `E001` (`ERR_UNPAIRED_SURROGATE`) pinned strictly to the 6-character `\uXXXX` escape span.
3. **IDE & Linter Escape Scrutiny Advisory:** Although escaped control, bidirectional, and invisible format scalars inside `"..."` are syntactically valid when required by wire protocols or test vectors, language servers and IDE linters (`org.stvnadore.core.StvnStringCharacterPolicy.isHazardousEscapedCodePoint`) SHOULD surface non-blocking `WARNING` diagnostics on escaped C0 controls (excluding `\t`, `\n`, and `\r`), `DEL` (`U+007F`), C1 controls (`U+0080`–`U+009F`), bidirectional controls (`U+061C`, `U+200E`–`U+200F`, `U+202A`–`U+202E`, `U+2066`–`U+2069`), and invisible/line-separator format scalars (`U+200B`, `U+2060`, `U+2028`, `U+2029`, `U+FEFF`). Tooling SHOULD additionally provide an enabled-by-default option warning on shorthand `\r` escapes in favor of explicit `\u000D` when a literal carriage return is intentional.
4. **4-Rule Canonical Simple-String (`"..."`) Output Escape Bijection (Operation 2 & CAS):** While Pass 1 accepts all 9 escape forms above and Operation 1 (`StvnSourceFormatter`) preserves authored escapes verbatim, every Operation 2 and CAS serializer (`AstPrettyPrinter`, `AstCompactPrinter`, `CanonicalStvnWriter`, `StvnSchemaFlattener`, via `StvnStringCharacterPolicy.escapeSimpleStringBody`) MUST serialize each Unicode Scalar Value inside a `"..."` literal according to this exact 4-rule bijection:
   - **Rule 1 (Strictly 4 Two-Character Escapes):** `U+0022` (`"`) $\longrightarrow$ `\"`, `U+005C` (`\`) $\longrightarrow$ `\\`, `U+000A` (`LF`) $\longrightarrow$ `\n`, and `U+0009` (`TAB`) $\longrightarrow$ `\t` (never emitting `\r`, `\b`, `\f`, or `\/`).
   - **Rule 2 (Mandatory Unescaped Forward Slash):** `U+002F` (`/`) $\longrightarrow$ `/` (never `\/`).
   - **Rule 3 (Mandatory Uppercase `\uXXXX` `[0-9A-F]{4}` for `\r`, `\b`, `\f` & All § 1.3 Forbidden Raw Scalars):** `U+000D` (`CR`) $\longrightarrow$ `\u000D`, `U+0008` (`BS`) $\longrightarrow$ `\u0008`, `U+000C` (`FF`) $\longrightarrow$ `\u000C`, and every § 1.3 forbidden raw scalar (`U+0000`–`U+0007`, `U+000B`, `U+000E`–`U+001F`, `U+007F`, `U+0080`–`U+009F`, `U+061C`, `U+200E`–`U+200F`, `U+202A`–`U+202E`, `U+2066`–`U+2069`, `U+200B`, `U+2060`, `U+2028`, `U+2029`, `U+FEFF`) $\longrightarrow$ uppercase 4-hex-digit `\uXXXX`, maintaining zero-warning parity with Item 3 linter scrutiny and never emitting UTF-16 surrogate-pair escapes.
   - **Rule 4 (Mandatory Raw UTF-8 for All Remaining § 1.3 Raw-Permitted Printable USVs):** Every other scalar in `U+0020`–`U+D7FF` and `U+E000`–`U+10FFFF`—including `U+200C` (`ZWNJ`), `U+200D` (`ZWJ`), BMP symbols (`✓` `U+2713`), variation selectors (`U+FE0F`), and astral scalars (`🛰` `U+1F6F0`, `🚀` `U+1F680`)—MUST be emitted as raw UTF-8.
5. **`#size` Target Prohibition (§ 5.1.5 & § 6.1):** The `#size` facet represents memory bit-width and applies strictly to `:Int` and `:Float`. Applying `#size` to `:String` emits fatal diagnostic `E008` (`ERR_STRING_CARDINALITY_PROHIBITED` / `ERR_INVALID_METADATA_FACET`).
6. **Logical Unicode Scalar Cardinality (`#minSize`, `#maxSize`):** `:String` cardinality bounds count **Unicode Scalar Values** (`codePointCount`, where `"🚀"` has length `1` and `"👨‍💻"` has length `3`), while `#minIncl`, `#minExcl`, `#maxIncl`, and `#maxExcl` compare canonical UTF-8 byte sequences lexicographically.
7. **Exact Fixed-Length & Bounded Strings:**
   ```stvn
   :Sha256Digest { #minSize 64 #maxSize 64 #regex "^[0-9a-fA-F]{64}$" } :String
   ```

- Max-bounded string (replaces `:String<n>`): `{ #maxSize 128 } :String`
- Non-empty string (replaces `:StringNonEmpty`): `{ #minSize 1 } :String`
- Bounded non-empty string: `{ #minSize 1 #maxSize 64 } :String`

#### 5.1.6 Boolean Domain (`:Boolean`)

`:Boolean` defines the two-element boolean algebra. It accepts literal values `#TRUE` (short-form `#T`) and `#FALSE` (short-form `#F`). It accepts trait override `#equatable`, but rejects sizing and numeric bounds facets.

---

### 5.2 Algebraic Sum Types

* **`:Option( T )`**: Optional wrapper. Recognizes `#Some v` (or `#S v`) and `#None` (or `#N`).
* **`:Either( L R )`**: Disjoint union with fundamental right bias. Recognizes `#Left v` (or `#L v`) and `#Right v` (or `#R v`). Candidate branch evaluation, diagnostic enumeration, and tooling intention actions are strictly **right-first** ($R$ precedes $L$).
* **`:Union( T1 T2 ... Tn )`**: N-way disjoint variant plane. Variants use 1-based indexing (`#1`, `#2`, ... `#n`).
* **`:Enum [ #VAL1 #VAL2 ... #VALn ]`**: Bounded set of nominal keyword constants. Stored internally as 0-based sequential integers.

#### 5.2.1 Variant Syntax & Strict Product Demarcation

Sum variant tags (`#Some`, `#None`, `#Left`, `#Right`, `#S`, `#N`, `#L`, `#R`, and Union index tags `#1`, `#2`, ... `#n`) operate directly on a trailing `value`:

1. **Bare Value Syntax (Normative):**
   The variant tag directly precedes the payload value without enclosing parentheses:

- `#Some "text"`
- `#Right 42`
- `#1 1024`

2. **Strict Product Demarcation:**
   Parentheses `( ... )` in STVN are strictly and exclusively product constructors (`:Tuple`). They are **never** function-call delimiters.

- If the target schema is a scalar (e.g., `:Option( { #unsigned } :Int )`), supplying a parenthesized expression (`#Some ( 42 )`) is a fatal type mismatch (`MalformedPayloadException`).
- If the target schema is explicitly a product (e.g., `:Option( :Tuple( { #unsigned } :Int ) )`), parentheses are mandatory: `#Some ( 42 )`.
- Multi-element product variants require parentheses matching the product schema arity: `:Option( :Tuple( :Int :Int ) )` with `#Some ( 1 2 )`.

---

### 5.3 Polyglot Multi-Language Fenced Strings (Rule STR-04)

STVN Version 2.0.0 enforces a strict, orthogonal 2-tier string literal architecture:

1. **Simple Escaped Strings (`"..."`):** Single-line, backslash-escaped UTF-8 string literals (`LITERAL_STRING_SIMPLE`).
2. **Fenced Verbatim Strings (`"""[TAG]\n...[TAG]"""`):** Multi-line verbatim UTF-8 string literals governed strictly by Rule STR-04 (`fencedString`).

Legacy unfenced multi-line block strings (`"""..."""` / `LITERAL_STRING_BLOCK`) are permanently excised from the language specification and grammar. All multi-line string content must declare explicit opening and closing discriminator tags (`"""[TAG] ... [TAG]"""`). Bare triple-quotes without an opening bracket `[` are rejected at compile time.

Fenced multi-line strings encapsulate embedded host language source code, structured documentation, and nested data formats without requiring character escaping.

#### Lexical Presentation vs. Pure-IR String Value Identity Invariant

In STVN 2.0.0, simple-vs-fenced framing (`"..."` vs. `"""[TAG]\n...[TAG]"""`), fence delimiter tag names (`[BRIEF]`, `[SQL]`, `[REGEX]`, `[RAW]`), and simple-string escape spellings (`"\u2713"` vs. `"✓"`, `"\/"` vs. `"/"`, `"\r"` vs. `"\u000D"`) are strictly **Pass 1 lexical presentation constructs** used to defeat escaping friction in source text. Semantic domain identity belongs exclusively to `:Typic` nominal brands (§ 9.1). Upon lowering in Passes 2 and 3, all string framing, `[TAG]` identifiers, and character escape spellings are erased: `StringSchema` constraints and `StvnValue.StvnString` hold pure decoded `USV*` sequences, `.stvn_b` wire frames encode raw UTF-8 bytes, `#equatable` (`:Set` / `:Map`) compares `USV*` values directly, and Operation 2 / CAS serializers deterministically re-project `USV*` values using universal collision-safe `[RAW]` (`RAW`, `RAW_1`, `RAW_2`, ...) and the 4-Rule Canonical Simple-String Escape Bijection (§ 5.1.5 Item 4).

#### 5.3.1 Simple Escaped String Lexical Escapes & Multi-Escape Recovery

Every simple double-quoted string literal (`LITERAL_STRING_SIMPLE`) is restricted to a single source line (`'"' (~["\\\r\n\t] | '\\' ~[\r\n])* '"'`). Raw horizontal tab (`0x09`), carriage return (`0x0D`), and line feed (`0x0A`) bytes are prohibited inside simple string literals; raw horizontal tabs are rejected with `E001` (`ERR_TAB_CHARACTER_FORBIDDEN`), including when preceded by a backslash.

1. **Nine Permitted Escape Sequences:**
   Inside `"..."`, a backslash `\` may introduce exclusively the nine canonical escape sequences: `\"` (`U+0022`), `\\` (`U+005C`), `\/` (`U+002F`), `\b` (`U+0008`), `\f` (`U+000C`), `\n` (`U+000A`), `\r` (`U+000D`), `\t` (`U+0009`), and `\uXXXX` (four ASCII hexadecimal digits `[0-9a-fA-F]{4}` encoding a 16-bit UTF-16 code unit).

2. **Non-Aborting Left-to-Right Escape Recovery (`E002`):**
   Compilers MUST scan each `LITERAL_STRING_SIMPLE` token from left to right across its full interior using **0-based Unicode code-point (USV) sub-spans** relative to the opening `"` token offset and emit one fatal `E002` (`STVN_SYNTAX_ERROR`) diagnostic per invalid escape sequence in source order without aborting after the first error:
   - **Illegal 2-Code-Point Escape (`\x`):** When `\` is followed by any permitted BMP or supplementary astral scalar outside `{"\\/bfnrtu}` (including supplementary scalars `> U+FFFF`, such as `\🔬`), the compiler emits `Illegal escape sequence '\x' in simple string literal` pinned strictly to the 2-code-point sub-span `[cpIdx, cpIdx + 2)` and resumes scanning at `cpIdx + 2`.
   - **Delimiter-Bounded Unicode Escape (`\u`):** Starting at `cpIdx` (`\u`), the scanner inspects up to `4` Unicode code points strictly before `\`, `"`, `\r`, `\n`, `\t`, unpaired surrogates, or forbidden raw code points (`hexCpCount` code points):
     - If `hexCpCount < 4`, the compiler emits `Incomplete Unicode escape sequence in string literal; expected '\uXXXX'` pinned strictly to `[cpIdx, cpIdx + 2 + hexCpCount)` (for example, `4` code points on `\u12` in `"\u12\z"` and `"END_\u12"`, halting before the closing `"` or subsequent `\` so `\z` is still reported at `[cpIdx + 4, cpIdx + 6)`).
     - If `4` non-delimiter code points are present and at least one is not in `[0-9a-fA-F]` (for example, `\u12G4`, `\uG123`, or `\u12🔬4`), the compiler emits `Invalid hexadecimal digits in Unicode escape '\uXXXX'` pinned strictly to the 6-code-point sub-span `[cpIdx, cpIdx + 6)` and resumes scanning at `cpIdx + 6`.

3. **Cross-Pass Cascade Suppression & Slot Isolation:**
   Any `LITERAL_STRING_SIMPLE` or `fencedString` containing one or more `E001` (`ERR_FORBIDDEN_RAW_CHARACTER`, `ERR_UNPAIRED_SURROGATE`, `ERR_TAB_CHARACTER_FORBIDDEN`) or `E002` escape errors across `:meta`, `:include`, `:defs`, `:type`, or `:body` suppresses secondary semantic cascades (`E005`, `E008`, `E009`, `E012`, `E013`, `E017`, `E018`, `E019`–`E024`, `E028`, `E030`, `E035`, `E038`, and warnings `W001`–`W003`). Pass 2 lowers affected schemas and constants to poisoned sentinels; Pass 3 (including `:DateTime` string literals and untagged or nested tagged `:Either`/`:Union` branches) lowers damaged value slots to `StvnErrorValue` while preserving container cardinality ($M == N$, § 7.2). When Pass 3 semantic validation is suspended due to header or `:type` errors on an eligible document, the primary `:body` section still reports lexical `E001` and `E002` string diagnostics, whereas duplicate secondary root sections suppress inner diagnostics (§ 1.1).

#### Verbatim Tab Character Exemption

Fenced multi-line strings encapsulate embedded foreign source code, build scripts (such as Makefiles with tab-delimited recipes), tabular data (such as Tab-Separated Values / TSV), and structured documentation without requiring character escaping.

Raw horizontal tab characters (`0x09`, `\t`) are permitted exclusively within the verbatim body payload between opening delimiter `"""[TAG]\n` and closing delimiter `[TAG]"""`. The opening delimiter line and closing delimiter line themselves remain strictly governed by the Zero-Tab Invariant: leading or trailing tab characters on delimiter boundaries are prohibited.

#### Delimiter Invariant

Every fenced string literal must adhere to **Rule STR-04**:

1. **Opening Delimiter:**
   `"""[TAG]` followed by optional ASCII spaces (`0x20`) and a single mandatory line break (`\r\n`, standalone `\r`, or `\n`).  
   The legacy directional arrow `->` is permanently removed in Version 2.0.0. Any characters after that first mandatory opening line break (including an immediate second `\r` or `\n`) belong to the verbatim fenced body.

2. **Closing Delimiter:**
   `[TAG]"""`  
   The closing tag must match the opening tag identically ($\text{TAG}_{\text{close}} == \text{TAG}_{\text{open}}$).

3. **Valid Character Set:**
   `TAG` must match the positive character class: `^[a-zA-Z0-9_-]{1,256}$`

4. **Length Bounds:**
   $1 \le \text{length} (\text{TAG}) \le 256$. Tags exceeding 256 characters are rejected at parse time to prevent memory exhaustion.

5. **Prohibited Patterns & Slot-Preserving Error Recovery:**
   Empty tags (`"""[]`), prohibited legacy arrows (`"""->[TAG]`), single-line triple-quoted strings (`"""inline"""`), whitespace (`0x20`, `\t`), quotation marks (`"`, `'`, `` ` ``), brackets (`[`, `]`), and punctuation (`:`, `;`, `,`, `.`, `/`, `\`) are strictly prohibited. Furthermore, when an opening fence `"""[TAG_A]\n` has **no** matching closing delimiter `[TAG_A]"""` anywhere later in the input stream, if a depth-0 candidate closing delimiter `[TAG_B]"""` (`'[' ~[\r\n[\]]* ']"""'` after balancing any nested well-formed `"""[INNER]\n ... [INNER]"""` blocks) exists ahead, the lexer reclassifies the block into `malformedFencedString` (`MALFORMED_FENCE_OPEN` .. `MALFORMED_FENCE_END`) terminating cleanly at `[TAG_B]"""` without consuming subsequent slots or enclosing delimiters; whenever a matching `[TAG_A]"""` **does** exist later in the input stream, nested polyglot fences (`"""[OUTER]\n ... [INNER]""" ... [OUTER]"""`) remain 100% verbatim. When a malformed fenced string appears in a value or container slot (`malformedFencedString`), Pass 1 emits `E025` (`FENCE_DELIMITER_MISMATCH`) or `E026` (`ERR_PROHIBITED_FENCE_ARROW`) pinned strictly to the opening fence delimiter line while retaining the slot node in the CST so Pass 3 lowers the damaged slot to `StvnErrorValue` and preserves container cardinality ($M == N$, § 7.2).

6. **ASCII-Space Indentation Stripping & Inline Closing Fence Semantics:**
   Unless the governing `:String` schema declares `#preserveIndent #TRUE`, decoding strips the common leading ASCII space (`0x20`) margin across all non-blank lines (`1`-line and multi-line fenced bodies alike). Blank lines containing exclusively ASCII spaces (`0x20`) normalize to empty lines (`""`) and do not cap the common indentation margin. Raw horizontal tab characters (`0x09`, `\t`) inside the fenced body are verbatim payload bytes and **MUST NOT** be treated as structural margin whitespace. Inline string metadata facets (`#regex`, `#minIncl`, `#minExcl`, `#maxIncl`, `#maxExcl`) **MUST** always strip common leading ASCII-space indentation (`preserveIndent = false`), even when the owning `:String` declaration specifies `#preserveIndent #TRUE`. Placing `[TAG]"""` inline at the end of a pattern line (`"""[REGEX]\n  ^pattern$[REGEX]"""`) omits a trailing `\n`, whereas placing `[TAG]"""` on the subsequent line (`"""[REGEX]\n  ^pattern$\n[REGEX]"""`) retains the preceding `\n`.

#### 3-Case Line-Ending Normalization (`CRLF`, `CR`, `LF`)

Across **both** (1) the mandatory opening line break immediately following `"""[TAG]` (and any optional ASCII spaces `0x20`) and (2) every line break inside the verbatim fenced body up to `[TAG]"""`, compilers MUST normalize all three line-ending sequences identically to a single `LF` (`\n`, `U+000A`) prior to Rule `STR-04` indentation stripping:

| Raw Source Line-Ending Sequence             | Code-Point Sequence | Normalized IR Scalar         | Preceding Tab (`\t`, `U+0009`) Preservation     |
|:--------------------------------------------|:--------------------|:-----------------------------|:------------------------------------------------|
| Windows / Network `CRLF` (`\r\n`)           | `U+000D U+000A`     | Single `LF` (`\n`, `U+000A`) | `\t\r\n` normalizes to `\t\n` (`U+0009 U+000A`) |
| Standalone `CR` (`\r` not followed by `\n`) | `U+000D`            | Single `LF` (`\n`, `U+000A`) | `\t\r` normalizes to `\t\n` (`U+0009 U+000A`)   |
| Standalone `LF` (`\n` not preceded by `\r`) | `U+000A`            | Single `LF` (`\n`, `U+000A`) | `\t\n` remains `\t\n` (`U+0009 U+000A`)         |

#### Verbatim Representability Domain vs. Simple Quoted Totality

While `"..."` simple quoted strings are **total** over all Unicode Scalar Values, `"""[TAG]...[TAG]"""` fenced verbatim strings intentionally cover the **human-readable verbatim subset** (`StvnStringCharacterPolicy.canRepresentVerbatimInFencedString(value, preserveIndent)`). A `:String` value **cannot** be represented verbatim in a fenced string and MUST be serialized by pretty-printers, compact printers, and canonical writers as a `"..."` simple quoted string via the 4-Rule Canonical Simple-String Escape Bijection (`\u000D`, `\u0008`, `\u000C`, uppercase `\uXXXX`) whenever it contains:

1. Any carriage return (`\r`, `U+000D`), because Rule `STR-04` normalizes all fenced line breaks to `\n` (`U+000A`);
2. Any forbidden raw source code point (§ 1.3: C0 controls excluding `\t` and `\n`, `DEL` `U+007F`, C1 controls `U+0080`–`U+009F`, bidirectional controls, `U+200B`, `U+2060`, `U+2028`, `U+2029`, or `U+FEFF`);
3. Any unpaired UTF-16 surrogate (prohibited across all STVN `:String` values); or
4. Pure ASCII spaces, non-empty space-only blank lines, or positive common leading ASCII spaces across all non-blank lines when `#preserveIndent` is `#FALSE`.

#### Engineering Guidance on `\r` / `CRLF` Payloads

Protocol and application engineers handling `CRLF` (`\r\n`, `U+000D U+000A`) text payloads MUST choose explicitly between two architectural patterns:

1. **Schema-Validated `CRLF` Wire Frames (Use `"..."` Simple Strings):** When a wire-level specification (such as HTTP/1.1 headers, SMTP/MIME framing, or cryptographic signing vectors) requires exact `\r\n` scalars *inside* the schema-validated IR value, STVN Binary payload, and SHA-256 Content-Addressable Storage (CAS) preimage, authors MUST write double-quoted escaped strings (`"line1\r\nline2\r\n"` or `"line1\u000D\nline2\u000D\n"`). All `#minSize`, `#maxSize`, lexical bound, and `#regex` constraints validate the exact `\r\n` scalars.
2. **Human-Readable Fenced Payloads + Downstream Consumer Projection (`toUnvalidatedCrLfString()`):** When authors prefer clean, multi-line `"""[TAG]...[TAG]"""` blocks normalized canonically to `LF` (`\n`) inside the STVN document, schema constraints (`#maxSize`, `#regex`) and SHA-256 CAS fingerprints govern the canonical `LF` representation. Downstream Java consumers that emit text to a `CRLF`-requiring sink may call `StvnValue.StvnString.toUnvalidatedCrLfString()`, which converts `\r\n`, standalone `\r`, and standalone `\n` uniformly to `\r\n` in $O(n)$ time without doubling existing `\r\n` sequences. Because expanding `\n` (`1` scalar) to `\r\n` (`2` scalars) is an **unvalidated consumer projection**, the projected `String` can exceed `#maxSize`, violate `#minIncl`/`#maxIncl` or `#regex`, and diverges from the canonical STVN Binary payload and SHA-256 CAS preimage.

#### Examples

```stvn
{
  // Canonical SQL query (modern standard)
  :defs {
    :Query :String
  }
  :type :Query
  :body """[SQL]
SELECT id, username, email
FROM users
WHERE active = TRUE;
[SQL]"""
}
```

```stvn
{
  // CAS Content-Addressable Storage envelope with canonical SHA-256 digest tag (.stvn_cas.stvn)
  :type :Tuple(:String :String)
  :body (
    "payload.stvn"
    """[SHA256-26734e3fc7c04d784b38ea699f8ad8aec5baa86c724a4bf46e015ad46b030b4f]
{
  :type :Int
  :body 42
}
[SHA256-26734e3fc7c04d784b38ea699f8ad8aec5baa86c724a4bf46e015ad46b030b4f]"""
  )
}
```

---

### 5.4 Algebraic Product Types

* **`:Tuple( T1 T2 ... Tn )`**: Heterogeneous fixed-size ordered structural sequence. Encoded as `( v1 v2 ... vn )`.
  - Supplying fewer than $n$ or more than $n$ elements triggers `ERR_PRODUCT_ARITY_MISMATCH`.
  - Parentheses are strictly product constructors and are never function call delimiters.

---

### 5.5 Collection Types (Full Bounding Reduction)

All collection types preserve **insertion order**. Value equality is order-dependent: `{ [ "a" 1 ] [ "b" 2 ] }` does not equal `{ [ "b" 2 ] [ "a" 1 ] }`.

#### 5.5.1 Base Collection Constructors

STVN Version 2.0.0 defines exactly three universal collection constructors:

* **`:Seq( T )`**: Ordered dynamic array of elements of type `T`. Encoded as `[ v1 v2 ... vn ]`.
* **`:Set( T )`**: Insertion-ordered set of unique elements of type `T`. Type `T` **must** resolve to `#equatable`. Encoded as `[ v1 v2 ... vn ]`. Duplicate values trigger `ERR_DUPLICATE_SET_ELEMENT`.
* **`:Map( K V )`**: Associative key-value map. Keys **must** resolve to `#equatable`. Encoded in text as outer curly braces enclosing ordered bracketed two-element key-value pairs: `{ [ k1 v1 ] [ k2 v2 ] ... [ kn vn ] }`. Wrong-arity map entries (`[]`, `[ k ]`, `[ k v extra ... ]`) emit `E002` (`STVN_SYNTAX_ERROR`) pinned across `[]` ($0$ elements), strictly to closing `]` ($1$ element, after lowering `k` against `K`), or across the excess slice `[values(2).startOffset, values(M - 1).endOffset)` ($M \ge 3$ elements, after lowering `k` against `K` and `v` against `V`), while retaining one `StvnErrorValue`-backed map entry slot per parsed `mapEntry` ($M == N$, § 7.2) with zero `:Enum[]` misclassification and zero false `E017`/`E018` cascades. Encoded in binary format using Structure-of-Arrays (SoA) layout. Duplicate keys trigger `ERR_DUPLICATE_MAP_KEY`.

#### 5.5.2 Elimination of Compound Collection Constructors

STVN 2.0.0 permanently eliminates all compound collection keywords:

- `:SeqNonEmpty` $\longrightarrow$ `{ #minSize 1 } :Seq( T )`
- `:SetNonEmpty` $\longrightarrow$ `{ #minSize 1 } :Set( T )`
- `:MapNonEmpty` $\longrightarrow$ `{ #minSize 1 } :Map( K V )`
- `:MapInv` $\longrightarrow$ `{ #invertible } :Map( K V )`
- `:MapInvNonEmpty` $\longrightarrow$ `{ #invertible #minSize 1 } :Map( K V )`

#### 5.5.3 Container Cardinality Bounding (`#minSize`, `#maxSize`)

Metadata facets `#minSize` and `#maxSize` apply to all collection types:

```stvn
:Task :String
:BoundedQueue { #minSize 1 #maxSize 256 } :Seq(:Task)
```

When lowering payloads, if a collection contains fewer elements than `#minSize`, the compiler emits `ERR_CONTAINER_CARDINALITY_UNDERFLOW`. If it contains more elements than `#maxSize`, the compiler emits `ERR_CONTAINER_CARDINALITY_OVERFLOW`.

#### 5.5.4 Bijective Invertible Maps (`#invertible`)

The `#invertible` facet attaches to `:Map( K V )`. It enforces a **dual-set invariant**:

1. All keys in the map must be unique.
2. All values in the map must be unique.

Both key type `K` and value type `V` **must** resolve to `#equatable`. If a payload contains duplicate values in an invertible map, the compiler emits `ERR_DUPLICATE_INVERTED_MAP_VALUE`.

---

### 5.6 Temporal Kernel Primitives (`:TimeEpoch` & `:DateTime`)

STVN Version 2.0.0 elevates `:TimeEpoch` and `:DateTime` to orthogonal base kernel primitives. They sit directly alongside `:Boolean`, `:Int`, `:Float`, and `:String`. Standard library decoy aliases under `:org/stvnadore/prelude/*` are permanently purged.

Live Link: [Temporal Kernel Primitives (`:TimeEpoch` & `:DateTime`)](https://mermaid.live/view#pako:eNqVlN9q2zAUh1_loN6k4BTbqRJHg0Frx7CNpGNJOmg9irCOa1FFCpLcvxT2EHvCPcmws7RhLWW9PAd9n875XZwHUhqBhJFKmZuy5tbDIitsoQEASsWdy7ACa4yHSirFYG8S5TSfBOC8NVfIYC-MkySLto3-jRS-ZhCvbz-88ODalPWTKMmTnO6IoqPjdJz-l6jkaqvJ83wwCXc0OR2lYfiWZoGrtbFcnRdkvjidwTF3-NSEL2g1qoL8YIy1i_9LQb__ESbtJucFYQu5wq6A3z9_wdf6zsl2uInia4cCFrK8chtXt_yrsrQbhWXcY6vrTClXqAW38Ek7z7UHrgWk8loq-M6VglSZ8mojLrnaajeTtM7lxfy8IHsOenMsjRYuADk83H9llF1m2kErB72pVEq6d6DLDm06tLTmPeisQ7WD3ozrHTKKk9fQ9G9s04uTPG9JU1UOPfSe0l8u0m1u-y8yesbPTmaTlr83GgX0NunOyxpFoxA-N1Y6IUsvjebqLc_RMms1vBHSt6Ks4ap_ilZWEgUctW34hqWx4tlCAnJppSDM2wYDskK74m1JHlp7QXyNKywIg4JYFM1tvzTK2IIU-pEEZM31mTGrLW1Nc1kTVnHlMCDNWnCPmeSXlj8_QS3QpqbRnjDaGQh7ILeEJdEBHQ0Ok9HhaBzGMR0E5I6wOKQHdERpHNExHdOIDh8Dct_9GR4kIxqGYRgPEzocjgfDgKCQ3tjp5pZ0J-XxD5W2X3c)

TinyURL Link: [Temporal Kernel Primitives (`:TimeEpoch` & `:DateTime`)](https://tinyurl.com/4w7wresb)

```mermaid
flowchart TD
    classDef root fill: #E1F5FE, stroke: #0288D1, stroke-width: 2px;
    classDef epoch fill: #E8F8F5, stroke: #1ABC9C, stroke-width: 2px;
    classDef cal fill: #FFF3E0, stroke: #F57C00, stroke-width: 2px;
    Temporal["STVN Base Temporal Kernel"]:::root
    Temporal --> Epoch[":TimeEpoch — Physical Elapsed Ticks"]:::epoch
    Temporal --> Cal[":DateTime — Calendar Instant and Civil Wall Clock"]:::cal
    Epoch --> U_S["#s (Seconds, i64)"]:::epoch
    Epoch --> U_MS["#ms (Milliseconds, i64)"]:::epoch
    Epoch --> U_US["#us (Microseconds, i64)"]:::epoch
    Epoch --> U_NS["#ns (Nanoseconds, i128)"]:::epoch
    Cal --> M_OFF["#offset (Physical UTC Instant)"]:::cal
    Cal --> M_ZONE["#zoned (Civil Schedule Jurisdictional)"]:::cal
    Cal --> M_AUD["#audited (Dual-Verified Audit Record)"]:::cal
```

#### 5.6.1 Physical Epoch Timestamps: `:TimeEpoch`

`:TimeEpoch` represents physical elapsed duration since Unix Epoch (`1970-01-01T00:00:00Z`).

- Requires exactly one mutually exclusive bare scale flag:
  - `{ #s } :TimeEpoch` (Seconds resolution, 64-bit integer tick storage)
  - `{ #ms } :TimeEpoch` (Milliseconds resolution, 64-bit integer tick storage)
  - `{ #us } :TimeEpoch` (Microseconds resolution, 64-bit integer tick storage)
  - `{ #ns } :TimeEpoch` (Nanoseconds resolution, 128-bit integer tick storage)
- Omitting the scale flag triggers `ERR_MISSING_TEMPORAL_FACET` (`E008`: `"Temporal primitive ':TimeEpoch' requires exactly one scale facet ('#ns', '#us', '#ms', or '#s')"`), pinned strictly to the `:TimeEpoch` token.
- Declaring multiple scale flags triggers `ERR_MUTUALLY_EXCLUSIVE` (`E008`: `"Temporal scale facets ('#ns', '#us', '#ms', '#s') are mutually exclusive"`), pinned to each 2nd+ conflicting scale facet without emitting secondary `ERR_FACET_ORDER_VIOLATION` diagnostics.
- The redundant `#unit` keyword is eliminated from the language grammar.
- **Universal Unsigned Zero Invariant on `:TimeEpoch`:** Physical epoch tick literals and `#minIncl` / `#maxExcl` epoch bounds strictly prohibit negative-signed zero literals across all four radices (`-0`, `-0x0`, `-0b0`, `-0o0`, and multi-zero runs), failing closed with `E009` (`ERR_INVALID_NUMERIC_LITERAL`) pinned strictly to the numeric literal token. Unsigned `0` (`0`, `0x0`, `0b0`, `0o0`) uniquely represents the Unix Epoch origin (`1970-01-01T00:00:00Z`).

#### 5.6.2 Calendar Date-Time: `:DateTime`

`:DateTime` represents human calendar civil time and wall-clock timestamps. It accepts single-line double-quoted ISO-8601 strings only (Rule STR-04 fenced multi-line strings are prohibited with `DATETIME_FENCED_STRING_PROHIBITED`) and requires exactly one mutually exclusive mode facet:

1. **`#offset` (Physical Instant):** ISO-8601 string with mandatory UTC offset (`Z` or `±HH:mm`) and optional fractional seconds (`"YYYY-MM-DDTHH:mm:ss[.fraction](Z|±HH:mm)"`, e.g., `"2026-03-15T08:00:00-05:00"` or `"2026-03-15T13:00:00.125Z"`). IANA time zone brackets `[...]` are prohibited (`TEMPORAL_ZONE_IN_OFFSET`).
2. **`#zoned` (Civil Schedule):** ISO-8601 civil timestamp with mandatory registered IANA TZDB jurisdiction bracket and optional fractional seconds (`"YYYY-MM-DDTHH:mm:ss[.fraction][Region/City]"`, e.g., `"2026-03-15T08:00:00[America/Chicago]"`). Explicit UTC offsets (`Z` or `±HH:mm`) are prohibited (`E019` / `TEMPORAL_OFFSET_IN_ZONED`), and timestamps falling inside a Daylight Saving Time spring-forward civil gap are rejected (`E022` / `TEMPORAL_DST_GAP_LITERAL`).
3. **`#audited` (Audit & Compliance Record):** ISO-8601 timestamp with both explicit numerical UTC offset and registered IANA TZDB jurisdiction bracket (`"YYYY-MM-DDTHH:mm:ss[.fraction](Z|±HH:mm)[Region/City]"`, e.g., `"2026-03-15T08:00:00-05:00[America/Chicago]"`). Compilers reject DST spring-forward civil gaps (`E022` / `TEMPORAL_DST_GAP_LITERAL`) and verify that the explicit UTC offset matches the valid IANA TZDB rule offset(s) at that local instant (`E021` / `TEMPORAL_AUDITED_MISMATCH`).

Every `:DateTime` string literal format or mode violation **must** emit a deterministic three-part diagnostic message using canonical single-space `{ #<mode> }` facet formatting:

```text
Invalid { #<mode> } :DateTime literal: <exact violation>; expected "<expected format>"
```

Domain-specific symbolic identifiers (`TEMPORAL_OFFSET_IN_ZONED`, `TEMPORAL_ZONE_IN_OFFSET`, `TEMPORAL_AUDITED_MISMATCH`, `TEMPORAL_DST_GAP_LITERAL`, `DATETIME_FENCED_STRING_PROHIBITED`, `DATETIME_MISSING_OFFSET`, `DATETIME_MISSING_ZONE`, `DATETIME_INVALID_FORMAT`, `DATETIME_INVALID_CALENDAR`, and `DATETIME_INVALID_ZONE`) classify every `:DateTime` literal failure without falling back to generic `ERR_TYPE_MISMATCH`.

#### 5.6.3 Mutually Exclusive Mode Enforcement

Declaring multiple mode facets on `:DateTime` (e.g. `{ #offset #zoned } :DateTime` or `{ #audited #offset } :DateTime`) triggers `ERR_MUTUALLY_EXCLUSIVE` (`E008`: `"Temporal mode facets ('#offset', '#zoned', '#audited') are mutually exclusive"`) pinned to each 2nd+ conflicting mode facet without stacking secondary `ERR_FACET_ORDER_VIOLATION` diagnostics. Declaring `:DateTime` without a mode facet triggers `ERR_MISSING_TEMPORAL_FACET` (`E008`: `"Temporal primitive ':DateTime' requires exactly one mode facet ('#offset', '#zoned', or '#audited')"`) pinned strictly to the `:DateTime` token.

#### 5.6.4 Tripartite Invariant Comparison Matrix

| Temporal Model       | Type Identifier | Mandatory Facets                          | Underlying Wire Storage                             | Round-Trip Invariant                                       |
|:---------------------|:----------------|:------------------------------------------|:----------------------------------------------------|:-----------------------------------------------------------|
| **Epoch Timestamp**  | `:TimeEpoch`    | Mandatory `#s` \| `#ms` \| `#us` \| `#ns` | 64-bit / 128-bit Integer                            | Isomorphic integer ticks.                                  |
| **Physical Instant** | `:DateTime`     | Mandatory `#offset`                       | 64-bit Epoch Nanos + 32-bit Offset Seconds          | Instant preservation; local wall clock shifts with offset. |
| **Civil Schedule**   | `:DateTime`     | Mandatory `#zoned`                        | 64-bit Local Nanos + 16-bit Zone Dict ID            | Civil wall-clock preservation across DST transitions.      |
| **Audit Record**     | `:DateTime`     | Mandatory `#audited`                      | 64-bit Local Nanos + 32-bit Offset + 16-bit Zone ID | Strict consistency verification between offset and zone.   |

---

## 6. Trait Capability Calculus & Metadata Constraints

### 6.1 Metadata Target Constraints & Facet Governance

Metadata constraint blocks `{ ... }` configure nominal type definitions and compile-time constants. The compiler enforces strict target type governance across all metadata facets.

#### Facet Target Governance Matrix

| Facet Group                             | Permitted Facets                               | Permitted Target Domains                                                 | Prohibited Targets                                                                                                                                                                                                                                                                                                                  | Diagnostic Code                                                                   |
|:----------------------------------------|:-----------------------------------------------|:-------------------------------------------------------------------------|:------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|:----------------------------------------------------------------------------------|
| **Storage Sizing**                      | `#size`                                        | Strictly Numeric (`:Int`, continuous `:Float`)                           | `:String` (cardinality), `{ #exact } :Float`, `:Boolean`, `:Enum`, `:Tuple`, collections, temporal                                                                                                                                                                                                                                  | `ERR_STRING_CARDINALITY_PROHIBITED` (for `:String`), `ERR_INVALID_METADATA_FACET` |
| **Numeric Signedness**                  | `#unsigned`                                    | `:Int`                                                                   | `:Float`, `:String`, `:Boolean`, collections, temporal                                                                                                                                                                                                                                                                              | `ERR_INVALID_METADATA_FACET`                                                      |
| **Numeric Precision**                   | `#exact`                                       | `:Float`                                                                 | `:Int`, `:String`, `:Boolean`, collections, temporal                                                                                                                                                                                                                                                                                | `ERR_INVALID_METADATA_FACET`                                                      |
| **Character & Container Size**          | `#minSize`, `#maxSize`                         | `:String`, `:Seq`, `:Set`, `:Map`, `{ #exact } :Float` (`#maxSize` only) | Continuous `:Float`, `:Int`, `:Boolean`, `:Enum`, `:Tuple`, temporal                                                                                                                                                                                                                                                                | `ERR_INVALID_METADATA_FACET`                                                      |
| **Universal Discrete Bounds**           | `#minIncl`, `#maxExcl`                         | `:Int`, `{ #exact } :Float`, `:TimeEpoch`, `:DateTime`                   | Prohibits `#maxIncl` and `#minExcl` on discrete domains                                                                                                                                                                                                                                                                             | `ERR_DISCRETE_BOUND_KIND_PROHIBITED`                                              |
| **Empty Domain Bounds**                 | `#minIncl`, `#maxExcl`                         | Discrete types where `minIncl == maxExcl`                                | Discrete types defining empty domain $[k, k)$                                                                                                                                                                                                                                                                                       | `ERR_EMPTY_INTERVAL_DOMAIN`                                                       |
| **Continuous Numeric & Lexical Bounds** | `#minIncl`, `#maxIncl`, `#minExcl`, `#maxExcl` | Continuous `:Float`, `:String` (Ordinal UTF-8)                           | Discrete types (`:Int`, `{ #exact } :Float`, `:TimeEpoch`, `:DateTime`), collections                                                                                                                                                                                                                                                | `ERR_DISCRETE_BOUND_KIND_PROHIBITED`, `ERR_INVALID_METADATA_FACET`                |
| **String Constraints**                  | `#regex`, `#preserveIndent`                    | `:String`                                                                | Numeric types, `:Boolean`, `:Enum`, `:Tuple`, collections, temporal                                                                                                                                                                                                                                                                 | `ERR_INVALID_METADATA_FACET`                                                      |
| **Map Invertibility**                   | `#invertible`                                  | `:Map`                                                                   | Non-map types, scalars, sequences, sets, temporal                                                                                                                                                                                                                                                                                   | `ERR_INVALID_METADATA_FACET`                                                      |
| **Temporal Scale Flags**                | `#ns`, `#us`, `#ms`, `#s`                      | `:TimeEpoch` (exactly one scale mandatory)                               | All non-epoch types; omitting scale emits `ERR_TEMPORAL_SCALE_MISSING`                                                                                                                                                                                                                                                              | `ERR_INVALID_METADATA_FACET`                                                      |
| **Temporal Mode Flags**                 | `#offset`, `#zoned`, `#audited`                | `:DateTime` (exactly one mode mandatory)                                 | All non-datetime types; omitting mode emits `ERR_DATETIME_MODE_INVALID`                                                                                                                                                                                                                                                             | `ERR_INVALID_METADATA_FACET`                                                      |
| **Enum Subsetting**                     | `#filterIncl`, `#filterExcl`                   | Nominal aliases of `:Enum` and subsets                                   | Inline enums, scalar primitives, constants, temporal                                                                                                                                                                                                                                                                                | `ERR_INVALID_METADATA_FACET`                                                      |
| **Directive Options**                   | `#strip`                                       | Directive blocks in `:use`                                               | Type definitions, constant definitions, `:include` directives                                                                                                                                                                                                                                                                       | `ERR_INVALID_METADATA_FACET` (`E008`), `STVN_SYNTAX_ERROR` (`E002` in `:include`) |
| **Trait Overrides**                     | `#equatable`, `#comparable`                    | Nominal type definitions                                                 | Constant definitions, collection instances                                                                                                                                                                                                                                                                                          | `ERR_INVALID_METADATA_FACET`                                                      |
| **5-Tier Facet Sequence**               | All canonical facets                           | Metadata blocks `{ ... }`                                                | Facets declared out of 5-tier decimal hierarchy order (suppressed on 2nd+ conflicting members of mutual-exclusivity groups `{#ns, #us, #ms, #s}`, `{#offset, #zoned, #audited}`, `{#size, #exact}`, `{#minIncl, #minExcl}`, `{#maxIncl, #maxExcl}`, and `{#filterIncl, #filterExcl}`, which emit strictly `ERR_MUTUALLY_EXCLUSIVE`) | `ERR_FACET_ORDER_VIOLATION`                                                       |

#### Canonical Metadata Facet Matrix (Authoritative 10-Column Specification)

All compliant STVN compilers, schema analyzers, IDE plugins, and serializers must adhere to the authoritative 10-column Canonical Metadata Facet Matrix.

Overridability across nominal type derivations (`:Child { ... } :Parent`) is strictly determined by Category:

* **Tier 1 `Definition` facets are strictly NOT overridable (`Overridable: No`):** Resolved—either from an explicit facet entry or from the root type's intrinsic default—and permanently locked the moment a nominal brand is defined over a root built-in type. Downstream derivations, constants, or inline slots cannot declare, override, widen, narrow, or re-specify these facets, even when the parent nominal type omitted the facet in surface syntax and relied on its intrinsic default. Attempted declaration or re-declaration on a derived nominal type emits `ERR_NON_OVERRIDABLE_FACET` (`E040`) or `ERR_MUTUALLY_EXCLUSIVE` (`E008`).
* **Tier 2 `Trait` facets ARE overridable (`Overridable: Yes`):** Nominal types may override inductively derived or default capability traits.
* **Tier 3 `Bounds` facets ARE overridable (`Overridable: Yes`):** Nominal types may narrow or replace value boundaries.
* **Tier 4 `Constraint` facets ARE overridable (`Overridable: Yes`):** Nominal types may apply regex, indentation, or enum subset filters.
* **Tier 5 `Directive` facets are NOT overridable (`Overridable: No`):** Module ingestion options are strictly non-overridable.

$$\text{Tier 1: Definition} \longrightarrow \text{Tier 2: Trait} \longrightarrow \text{Tier 3: Bounds} \longrightarrow \text{Tier 4: Constraint} \longrightarrow \text{Tier 5: Directive}$$

| Position | Category   | Modifying             | Tag Name         | Parameter Kind   | Parameter Range                                                             |          Default           | Overridable | Mutually Exclusive to | Description                                                                                                                                                                                                                                    |
|:--------:|:-----------|:----------------------|:-----------------|:-----------------|:----------------------------------------------------------------------------|:--------------------------:|:-----------:|:----------------------|:-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
|  `2.1`   | Trait      | `:Boolean`            | `equatable`      | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          `#TRUE`           |     Yes     | N/A                   | Enables structural value equality comparison                                                                                                                                                                                                   |
|  `2.2`   | Trait      | `:Boolean`            | `comparable`     | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          `#TRUE`           |     Yes     | N/A                   | Enables total order comparison                                                                                                                                                                                                                 |
| `1.1.1`  | Definition | `:Int`                | `unsigned`       | Standalone       | N/A                                                                         |           Absent           |     No      | N/A                   | When present, indicates sign prefix prohibited                                                                                                                                                                                                 |
| `1.3.1`  | Definition | `:Int`                | `size`           | `:Int`           | $s \ge 1$, open upper bound                                                 |            `32`            |     No      | N/A                   | Storage width in bits ($s \ge 1$); determines integer capacity range; explicit declaration of default 32 on signed `:Int` or unsigned `{ #unsigned } :Int` is a redundant tautology triggering warning W003 and purged during IR normalization |
|  `2.1`   | Trait      | `:Int`                | `equatable`      | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          `#TRUE`           |     Yes     | N/A                   | Enables structural value equality comparison                                                                                                                                                                                                   |
|  `2.2`   | Trait      | `:Int`                | `comparable`     | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          `#TRUE`           |     Yes     | N/A                   | Enables total order comparison                                                                                                                                                                                                                 |
|  `3.1`   | Bounds     | `:Int`                | `minIncl`        | `:Int`           | $\ge -2^{s-1}, < maxExcl$                                                   |         $-2^{s-1}$         |     Yes     | N/A                   | Half-open interval; start                                                                                                                                                                                                                      |
|  `3.4`   | Bounds     | `:Int`                | `maxExcl`        | `:Int`           | $\le 2^{s-1}, > minIncl$                                                    |         $2^{s-1}$          |     Yes     | N/A                   | Half-open interval; end                                                                                                                                                                                                                        |
|  `3.1`   | Bounds     | `:Int (unsigned)`     | `minIncl`        | `:Int`           | $\ge 0, < maxExcl$                                                          |            `0`             |     Yes     | N/A                   | Half-open interval; start; explicit declaration of default 0 is a redundant tautology triggering warning W003 and purged during IR normalization                                                                                               |
|  `3.4`   | Bounds     | `:Int (unsigned)`     | `maxExcl`        | `:Int`           | $\le 2^s, > minIncl$                                                        |           $2^s$            |     Yes     | N/A                   | Half-open interval; end                                                                                                                                                                                                                        |
| `1.1.2`  | Definition | `:Float (exact)`      | `exact`          | Standalone       | N/A                                                                         |          `<None>`          |     No      | `size 32`, `size 64`  | BigDecimal Equivalent                                                                                                                                                                                                                          |
| `1.5.2`  | Definition | `:Float (exact)`      | `maxSize`        | `:Int`           | $n \ge 1$, open upper bound                                                 |         `16777216`         |     No      | N/A                   | Defines maximum allowable significant decimal digits (precision) of the unscaled mantissa. Explicit `{ #exact #maxSize 16777216 }` is a redundant tautology triggering warning W003 and purged during IR normalization.                        |
|  `2.1`   | Trait      | `:Float (exact)`      | `equatable`      | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          `#TRUE`           |     Yes     | N/A                   | Enables structural value equality comparison                                                                                                                                                                                                   |
|  `2.2`   | Trait      | `:Float (exact)`      | `comparable`     | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          `#TRUE`           |     Yes     | N/A                   | Enables total order comparison                                                                                                                                                                                                                 |
|  `3.1`   | Bounds     | `:Float (exact)`      | `minIncl`        | `:Float (exact)` | $< maxExcl$                                                                 |          `<None>`          |     Yes     | N/A                   | Half-open interval; start                                                                                                                                                                                                                      |
|  `3.4`   | Bounds     | `:Float (exact)`      | `maxExcl`        | `:Float (exact)` | $> minIncl$                                                                 |          `<None>`          |     Yes     | N/A                   | Half-open interval; end                                                                                                                                                                                                                        |
| `1.3.1`  | Definition | `:Float (32)`         | `size`           | `:Int`           | $n = 32$                                                                    |          `<None>`          |     No      | `exact`, `size 64`    | Specifies IEEE-754 single-precision 32-bit floating point storage; explicit narrowing from 64-bit default                                                                                                                                      |
|  `2.1`   | Trait      | `:Float (32)`         | `equatable`      | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          `#FALSE`          |     Yes     | N/A                   | Opt-in bitwise IEEE-754 pattern equality override (disabled by default due to binary floating-point approximation hazards)                                                                                                                                                     |
|  `2.2`   | Trait      | `:Float (32)`         | `comparable`     | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          `#TRUE`           |     Yes     | N/A                   | Enables total ordering over floating-point values                                                                                                                                                                                              |
|  `3.1`   | Bounds     | `:Float (32)`         | `minIncl`        | `:Float (exact)` | $\ge -3.4028235\times 10^{38}, < \text{upper}$                              |      `-3.4028235e+38`      |     Yes     | `minExcl`             | Continuous interval; inclusive lower bound                                                                                                                                                                                                     |
|  `3.2`   | Bounds     | `:Float (32)`         | `minExcl`        | `:Float (exact)` | $> -3.4028235\times 10^{38}, < \text{upper}$                                |          `<None>`          |     Yes     | `minIncl`             | Continuous interval; exclusive lower bound                                                                                                                                                                                                     |
|  `3.3`   | Bounds     | `:Float (32)`         | `maxIncl`        | `:Float (exact)` | $\le 3.4028235\times 10^{38}, > \text{lower}$                               |      `3.4028235e+38`       |     Yes     | `maxExcl`             | Continuous interval; inclusive upper bound                                                                                                                                                                                                     |
|  `3.4`   | Bounds     | `:Float (32)`         | `maxExcl`        | `:Float (exact)` | $< 3.4028235\times 10^{38}, > \text{lower}$                                 |          `<None>`          |     Yes     | `maxIncl`             | Continuous interval; exclusive upper bound                                                                                                                                                                                                     |
| `1.3.1`  | Definition | `:Float (64)`         | `size`           | `:Int`           | $n = 64$                                                                    |            `64`            |     No      | `exact`, `size 32`    | Specifies IEEE-754 double-precision 64-bit floating point storage; intrinsic concrete default for unadorned `:Float`; explicit declaration is a redundant tautology triggering warning W003 and purged during IR normalization                 |
|  `2.1`   | Trait      | `:Float (64)`         | `equatable`      | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          `#FALSE`          |     Yes     | N/A                   | Opt-in bitwise IEEE-754 pattern equality override (disabled by default due to binary floating-point approximation hazards)                                                                                                                                                     |
|  `2.2`   | Trait      | `:Float (64)`         | `comparable`     | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          `#TRUE`           |     Yes     | N/A                   | Enables total ordering over floating-point values                                                                                                                                                                                              |
|  `3.1`   | Bounds     | `:Float (64)`         | `minIncl`        | `:Float (exact)` | $\ge -1.7976931348623157\times 10^{308}, < \text{upper}$                    | `-1.7976931348623157e+308` |     Yes     | `minExcl`             | Continuous interval; inclusive lower bound                                                                                                                                                                                                     |
|  `3.2`   | Bounds     | `:Float (64)`         | `minExcl`        | `:Float (exact)` | $> -1.7976931348623157\times 10^{308}, < \text{upper}$                      |          `<None>`          |     Yes     | `minIncl`             | Continuous interval; exclusive lower bound                                                                                                                                                                                                     |
|  `3.3`   | Bounds     | `:Float (64)`         | `maxIncl`        | `:Float (exact)` | $\le 1.7976931348623157\times 10^{308}, > \text{lower}$                     | `1.7976931348623157e+308`  |     Yes     | `maxExcl`             | Continuous interval; inclusive upper bound                                                                                                                                                                                                     |
|  `3.4`   | Bounds     | `:Float (64)`         | `maxExcl`        | `:Float (exact)` | $< 1.7976931348623157\times 10^{308}, > \text{lower}$                       |          `<None>`          |     Yes     | `maxIncl`             | Continuous interval; exclusive upper bound                                                                                                                                                                                                     |
| `1.2.1`  | Definition | `:TimeEpoch`          | `ns`             | Standalone       | N/A                                                                         |          `<None>`          |     No      | `s`, `ms`, `us`       | Specifies 128-bit nanosecond resolution duration ticks since Unix Epoch                                                                                                                                                                        |
| `1.2.2`  | Definition | `:TimeEpoch`          | `us`             | Standalone       | N/A                                                                         |          `<None>`          |     No      | `s`, `ms`, `ns`       | Specifies 64-bit microsecond resolution duration ticks since Unix Epoch                                                                                                                                                                        |
| `1.2.3`  | Definition | `:TimeEpoch`          | `ms`             | Standalone       | N/A                                                                         |          `<None>`          |     No      | `s`, `us`, `ns`       | Specifies 64-bit millisecond resolution duration ticks since Unix Epoch                                                                                                                                                                        |
| `1.2.4`  | Definition | `:TimeEpoch`          | `s`              | Standalone       | N/A                                                                         |          `<None>`          |     No      | `ms`, `us`, `ns`      | Specifies 64-bit second resolution duration ticks since Unix Epoch                                                                                                                                                                             |
|  `2.1`   | Trait      | `:TimeEpoch`          | `equatable`      | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          `#TRUE`           |     Yes     | N/A                   | Enables structural value equality comparison                                                                                                                                                                                                   |
|  `2.2`   | Trait      | `:TimeEpoch`          | `comparable`     | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          `#TRUE`           |     Yes     | N/A                   | Enables total order comparison                                                                                                                                                                                                                 |
|  `3.1`   | Bounds     | `:TimeEpoch (ns)`     | `minIncl`        | `:TimeEpoch`     | $\ge -2^{127}, < maxExcl$                                                   |          `<None>`          |     Yes     | N/A                   | Half-open interval; start                                                                                                                                                                                                                      |
|  `3.4`   | Bounds     | `:TimeEpoch (ns)`     | `maxExcl`        | `:TimeEpoch`     | $\le 2^{127}, > minIncl$                                                    |          `<None>`          |     Yes     | N/A                   | Half-open interval; end                                                                                                                                                                                                                        |
|  `3.1`   | Bounds     | `:TimeEpoch (us)`     | `minIncl`        | `:TimeEpoch`     | $\ge -2^{63}, < maxExcl$                                                    |          `<None>`          |     Yes     | N/A                   | Half-open interval; start                                                                                                                                                                                                                      |
|  `3.4`   | Bounds     | `:TimeEpoch (us)`     | `maxExcl`        | `:TimeEpoch`     | $\le 2^{63}, > minIncl$                                                     |          `<None>`          |     Yes     | N/A                   | Half-open interval; end                                                                                                                                                                                                                        |
|  `3.1`   | Bounds     | `:TimeEpoch (ms)`     | `minIncl`        | `:TimeEpoch`     | $\ge -2^{63}, < maxExcl$                                                    |          `<None>`          |     Yes     | N/A                   | Half-open interval; start                                                                                                                                                                                                                      |
|  `3.4`   | Bounds     | `:TimeEpoch (ms)`     | `maxExcl`        | `:TimeEpoch`     | $\le 2^{63}, > minIncl$                                                     |          `<None>`          |     Yes     | N/A                   | Half-open interval; end                                                                                                                                                                                                                        |
|  `3.1`   | Bounds     | `:TimeEpoch (s)`      | `minIncl`        | `:TimeEpoch`     | $\ge -2^{63}, < maxExcl$                                                    |          `<None>`          |     Yes     | N/A                   | Half-open interval; start                                                                                                                                                                                                                      |
|  `3.4`   | Bounds     | `:TimeEpoch (s)`      | `maxExcl`        | `:TimeEpoch`     | $\le 2^{63}, > minIncl$                                                     |          `<None>`          |     Yes     | N/A                   | Half-open interval; end                                                                                                                                                                                                                        |
| `1.2.5`  | Definition | `:DateTime`           | `offset`         | Standalone       | N/A                                                                         |          `<None>`          |     No      | `zoned`, `audited`    | Physical instant with explicit numerical UTC offset; rejects zone brackets                                                                                                                                                                     |
| `1.2.6`  | Definition | `:DateTime`           | `zoned`          | Standalone       | N/A                                                                         |          `<None>`          |     No      | `offset`, `audited`   | Civil schedule instant with IANA jurisdiction name; rejects numerical offset                                                                                                                                                                   |
| `1.2.7`  | Definition | `:DateTime`           | `audited`        | Standalone       | N/A                                                                         |          `<None>`          |     No      | `offset`, `zoned`     | Dual-verified audit record preserving both explicit offset and IANA jurisdiction name                                                                                                                                                          |
|  `2.1`   | Trait      | `:DateTime`           | `equatable`      | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          `#TRUE`           |     Yes     | N/A                   | Enables structural value equality comparison                                                                                                                                                                                                   |
|  `2.2`   | Trait      | `:DateTime`           | `comparable`     | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          `#TRUE`           |     Yes     | N/A                   | Enables total order comparison                                                                                                                                                                                                                 |
|  `3.1`   | Bounds     | `:DateTime (offset)`  | `minIncl`        | `:DateTime`      | Valid ISO-8601 string, $< maxExcl$                                          |          `<None>`          |     Yes     | N/A                   | Half-open interval; start                                                                                                                                                                                                                      |
|  `3.4`   | Bounds     | `:DateTime (offset)`  | `maxExcl`        | `:DateTime`      | Valid ISO-8601 string, $> minIncl$                                          |          `<None>`          |     Yes     | N/A                   | Half-open interval; end                                                                                                                                                                                                                        |
|  `3.1`   | Bounds     | `:DateTime (zoned)`   | `minIncl`        | `:DateTime`      | Valid ISO-8601 string, $< maxExcl$                                          |          `<None>`          |     Yes     | N/A                   | Half-open interval; start                                                                                                                                                                                                                      |
|  `3.4`   | Bounds     | `:DateTime (zoned)`   | `maxExcl`        | `:DateTime`      | Valid ISO-8601 string, $> minIncl$                                          |          `<None>`          |     Yes     | N/A                   | Half-open interval; end                                                                                                                                                                                                                        |
|  `3.1`   | Bounds     | `:DateTime (audited)` | `minIncl`        | `:DateTime`      | Valid ISO-8601 string, $< maxExcl$                                          |          `<None>`          |     Yes     | N/A                   | Half-open interval; start                                                                                                                                                                                                                      |
|  `3.4`   | Bounds     | `:DateTime (audited)` | `maxExcl`        | `:DateTime`      | Valid ISO-8601 string, $> minIncl$                                          |          `<None>`          |     Yes     | N/A                   | Half-open interval; end                                                                                                                                                                                                                        |
| `1.5.1`  | Definition | `:String`             | `minSize`        | `:Int`           | $n \ge 0 \land n \le maxSize$                                               |            `0`             |     No      | N/A                   | Minimum character length constraint ($n \ge 0$); explicit declaration of default 0 is a redundant tautology triggering warning W003 and purged during IR normalization                                                                         |
| `1.5.2`  | Definition | `:String`             | `maxSize`        | `:Int`           | $n \ge 1 \land n \ge minSize$, open upper bound                             |         `16777216`         |     No      | N/A                   | Maximum character length allocation cap ($n \ge minSize$); explicit declaration of default 16777216 is a redundant tautology triggering warning W003 and purged during IR normalization                                                        |
|  `2.1`   | Trait      | `:String`             | `equatable`      | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          `#TRUE`           |     Yes     | N/A                   | Enables structural value equality comparison                                                                                                                                                                                                   |
|  `2.2`   | Trait      | `:String`             | `comparable`     | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          `#TRUE`           |     Yes     | N/A                   | Enables total order comparison                                                                                                                                                                                                                 |
|  `3.1`   | Bounds     | `:String`             | `minIncl`        | `:String`        | UTF-8 string literal, $< \text{upper}$ (ordinal UTF-8)                      |          `<None>`          |     Yes     | `minExcl`             | Lexicographical interval; inclusive lower bound                                                                                                                                                                                                |
|  `3.2`   | Bounds     | `:String`             | `minExcl`        | `:String`        | UTF-8 string literal, $< \text{upper}$ (ordinal UTF-8)                      |          `<None>`          |     Yes     | `minIncl`             | Lexicographical interval; exclusive lower bound                                                                                                                                                                                                |
|  `3.3`   | Bounds     | `:String`             | `maxIncl`        | `:String`        | UTF-8 string literal, $> \text{lower}$ (ordinal UTF-8)                      |          `<None>`          |     Yes     | `maxExcl`             | Lexicographical interval; inclusive upper bound                                                                                                                                                                                                |
|  `3.4`   | Bounds     | `:String`             | `maxExcl`        | `:String`        | UTF-8 string literal, $> \text{lower}$ (ordinal UTF-8)                      |          `<None>`          |     Yes     | `maxIncl`             | Lexicographical interval; exclusive upper bound                                                                                                                                                                                                |
|  `4.3`   | Constraint | `:String`             | `preserveIndent` | `:Boolean`       | $b \in \{ \texttt{\#F}, \texttt{\#T}, \texttt{\#FALSE}, \texttt{\#TRUE} \}$ |          `#FALSE`          |     Yes     | N/A                   | Controls baseline indentation stripping on fenced string literals                                                                                                                                                                              |
|  `4.4`   | Constraint | `:String`             | `regex`          | `:String`        | Valid regular expression                                                    |          `<None>`          |     Yes     | N/A                   | Validates string value against compiled regular expression pattern                                                                                                                                                                             |
|  `2.1`   | Trait      | `:Enum`               | `equatable`      | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          `#TRUE`           |     Yes     | N/A                   | Enables structural value equality comparison                                                                                                                                                                                                   |
|  `2.2`   | Trait      | `:Enum`               | `comparable`     | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          `#TRUE`           |     Yes     | N/A                   | Enables total order comparison                                                                                                                                                                                                                 |
|  `4.1`   | Constraint | `:Enum`               | `filterIncl`     | `:EnumValues`    | Must appear within parent `:Enum`                                           |          `<None>`          |     Yes     | `filterExcl`          | Whitelist filter; restricts enum variants strictly to the listed tags                                                                                                                                                                          |
|  `4.2`   | Constraint | `:Enum`               | `filterExcl`     | `:EnumValues`    | Must appear within parent `:Enum`                                           |          `<None>`          |     Yes     | `filterIncl`          | Blacklist filter; excludes listed tags from the allowed enum variants                                                                                                                                                                          |
|  `2.1`   | Trait      | `:Tuple`              | `equatable`      | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          Derived           |     Yes     | N/A                   | Enables structural field-by-field equality comparison (derived inductively from all constituent fields)                                                                                                                                        |
|  `2.2`   | Trait      | `:Tuple`              | `comparable`     | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          Derived           |     Yes     | N/A                   | Enables lexicographical total ordering comparison across fields (derived inductively from all constituent fields)                                                                                                                              |
|  `2.1`   | Trait      | `:Option`             | `equatable`      | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          Derived           |     Yes     | N/A                   | Enables structural option equality comparison (derived inductively from inner payload schema $T$)                                                                                                                                              |
|  `2.2`   | Trait      | `:Option`             | `comparable`     | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          Derived           |     Yes     | N/A                   | Enables total ordering (`#None` < `#Some x`, derived inductively from inner payload schema $T$)                                                                                                                                                |
|  `2.1`   | Trait      | `:Either`             | `equatable`      | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          Derived           |     Yes     | N/A                   | Enables structural coproduct equality comparison ($\text{equatable}(L) \land \text{equatable}(R)$)                                                                                                                                             |
|  `2.2`   | Trait      | `:Either`             | `comparable`     | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          Derived           |     Yes     | N/A                   | Enables total ordering (`#Left` < `#Right`, derived inductively from $L$ and $R$)                                                                                                                                                              |
|  `2.1`   | Trait      | `:Union`              | `equatable`      | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          Derived           |     Yes     | N/A                   | Enables structural coproduct equality comparison ($\bigwedge_{i=1}^n \text{equatable}(T_i)$)                                                                                                                                                   |
|  `2.2`   | Trait      | `:Union`              | `comparable`     | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          Derived           |     Yes     | N/A                   | Enables branch-ordinal then payload total ordering ($\bigwedge_{i=1}^n \text{comparable}(T_i)$)                                                                                                                                                |
| `1.5.1`  | Definition | `:Seq`                | `minSize`        | `:Int`           | $n \ge 0 \land n \le maxSize$                                               |            `0`             |     No      | N/A                   | Minimum element count constraint ($n \ge 0$); explicit declaration of default 0 is a redundant tautology triggering warning W003 and purged during IR normalization                                                                            |
| `1.5.2`  | Definition | `:Seq`                | `maxSize`        | `:Int`           | $n \ge 1 \land n \ge minSize$, open upper bound                             |         `16777216`         |     No      | N/A                   | Maximum element count capacity cap ($n \ge minSize$); explicit declaration of default 16777216 is a redundant tautology triggering warning W003 and purged during IR normalization                                                             |
|  `2.1`   | Trait      | `:Seq`                | `equatable`      | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          Derived           |     Yes     | N/A                   | Enables element-by-element sequential equality comparison                                                                                                                                                                                      |
|  `2.2`   | Trait      | `:Seq`                | `comparable`     | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          Derived           |     Yes     | N/A                   | Enables lexicographical ordering comparison across sequence elements                                                                                                                                                                           |
| `1.5.1`  | Definition | `:Set`                | `minSize`        | `:Int`           | $n \ge 0 \land n \le maxSize$                                               |            `0`             |     No      | N/A                   | Minimum unique element count constraint ($n \ge 0$); explicit declaration of default 0 is a redundant tautology triggering warning W003 and purged during IR normalization                                                                     |
| `1.5.2`  | Definition | `:Set`                | `maxSize`        | `:Int`           | $n \ge 1 \land n \ge minSize$, open upper bound                             |         `16777216`         |     No      | N/A                   | Maximum unique element count capacity cap ($n \ge minSize$); explicit declaration of default 16777216 is a redundant tautology triggering warning W003 and purged during IR normalization                                                      |
|  `2.1`   | Trait      | `:Set`                | `equatable`      | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          Derived           |     Yes     | N/A                   | Enables content-based unique set equality comparison                                                                                                                                                                                           |
|  `2.2`   | Trait      | `:Set`                | `comparable`     | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          `#FALSE`          |     Yes     | N/A                   | Opt-in comparison (disabled by default; unordered sets lack natural total ordering)                                                                                                                                                            |
| `1.1.3`  | Definition | `:Map`                | `invertible`     | Standalone       | N/A                                                                         |          `<None>`          |     No      | N/A                   | Ensures uniqueness within each of the set of keys and separately, the set of values                                                                                                                                                            |
| `1.5.1`  | Definition | `:Map`                | `minSize`        | `:Int`           | $n \ge 0 \land n \le maxSize$                                               |            `0`             |     No      | N/A                   | Minimum entry count constraint ($n \ge 0$); explicit declaration of default 0 is a redundant tautology triggering warning W003 and purged during IR normalization                                                                              |
| `1.5.2`  | Definition | `:Map`                | `maxSize`        | `:Int`           | $n \ge 1 \land n \ge minSize$, open upper bound                             |         `16777216`         |     No      | N/A                   | Maximum entry count capacity cap ($n \ge minSize$); explicit declaration of default 16777216 is a redundant tautology triggering warning W003 and purged during IR normalization                                                               |
|  `2.1`   | Trait      | `:Map`                | `equatable`      | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          Derived           |     Yes     | N/A                   | Enables key equality comparison (for keys only; values are unconstrained)                                                                                                                                                                      |
|  `2.2`   | Trait      | `:Map`                | `comparable`     | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          `#FALSE`          |     Yes     | N/A                   | Opt-in comparison (disabled by default; unordered maps lack natural total ordering)                                                                                                                                                            |
|  `2.1`   | Trait      | `:Map (invertible)`   | `equatable`      | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          Derived           |     Yes     | N/A                   | Enables dual-set bijection equality comparison (both keys and values must resolve to #equatable #TRUE)                                                                                                                                         |
|  `2.2`   | Trait      | `:Map (invertible)`   | `comparable`     | `:Boolean`       | `#F\|#T\|#FALSE\|#TRUE`                                                     |          `#FALSE`          |     Yes     | N/A                   | Opt-in comparison (disabled by default; unordered invertible maps lack natural total ordering)                                                                                                                                                 |
|   `5`    | Directive  | `:use`                | `strip`          | Standalone       | N/A                                                                         |          `<None>`          |     No      | N/A                   | Terminal segment slicing; strips package prefix for local unqualified access within scope                                                                                                                                                      |

#### Structural Invariants & Ordering Rules

1. **Strict Monotonic Tier Progression:** Metadata blocks `{ ... }` must emit facets in strictly ascending numeric tier order ($1.1.1 \rightarrow 5$). Declaring facets out of order causes immediate compilation rejection (`ERR_FACET_ORDER_VIOLATION`, diagnostic code `E008`), pinned strictly to the offending facet keyword token (`[kw.startOffset, kw.endOffset)`) so ordering errors remain strictly disjoint (`kw.endOffset <= val.startOffset`) from trailing facet value-literal or variant-list arguments.
2. **Discrete Half-Open Invariant (§ 5.1.2):** Discrete domains (`:Int`, `{ #exact } :Float`, `:TimeEpoch`, `:DateTime`) require half-open intervals $[minIncl, maxExcl)$. Facets `#minExcl` and `#maxIncl` are prohibited and emit `ERR_DISCRETE_BOUND_KIND_PROHIBITED`.
3. **Lexicographical String Bounds:** String boundaries evaluate using binary/ordinal UTF-8 code point comparison (`memcmp`). Continuous interval facets (`#minIncl`, `#minExcl`, `#maxIncl`, `#maxExcl`) compose orthogonally alongside `#regex` and `#preserveIndent`.
4. **Mutually Exclusive Facet Groups & Duplicate Same-Keyword Precedence:**

* `#exact` conflicts with `#size` on `:Float`.
* Scale flags `#ns`, `#us`, `#ms`, `#s` are mutually exclusive on `:TimeEpoch` (exactly one required).
* Mode flags `#offset`, `#zoned`, `#audited` are mutually exclusive on `:DateTime` (exactly one required).
* `#filterIncl` conflicts with `#filterExcl` on `:Enum`.
* Continuous lower bounds `#minIncl` and `#minExcl` are mutually exclusive.
* Continuous upper bounds `#maxIncl` and `#maxExcl` are mutually exclusive.
* **Duplicate Same-Keyword Precedence Invariant (`E008`):** Mutual exclusivity (`ERR_MUTUALLY_EXCLUSIVE` / `MUTUALLY_EXCLUSIVE_BOUNDS`) applies strictly to **distinct** conflicting facet keywords. Repeating the **identical** facet keyword within a single `{ ... }` metadata constraint block—including across any of the 6 mutually exclusive groups (`#minIncl/#minIncl`, `#minExcl/#minExcl`, `#maxExcl/#maxExcl`, `#maxIncl/#maxIncl`, `#size/#size`, `#exact/#exact`, `#ns/#ns`, `#us/#us`, `#ms/#ms`, `#s/#s`, `#offset/#offset`, `#zoned/#zoned`, `#audited/#audited`, `#filterIncl/#filterIncl`, `#filterExcl/#filterExcl`)—MUST emit **strictly one `E008` (`ERR_DUPLICATE_METADATA_FACET`)** pinned to each duplicate `MetadataEntry` and MUST NOT stack secondary `MUTUALLY_EXCLUSIVE_BOUNDS` or `ERR_MISSING_TEMPORAL_FACET` diagnostics.

5. **Tautological Default & Nominal-Parent Override Purging (`W003`):** Re-declaring an intrinsic root default (`#size 32` on `:Int`, `#size 64` on continuous `:Float`, `#minSize 0`, `#maxSize 16777216`, `#preserveIndent #FALSE` on root `:String`, natural integer bit-width bounds, or default `#equatable` / `#comparable` traits) or re-declaring an overridable Tier 2–Tier 4 facet (`#equatable`, `#comparable`, `#minIncl`, `#minExcl`, `#maxIncl`, `#maxExcl`, `#preserveIndent`, `#regex`, or `#filterIncl` matching all parent active variants) identical to the effective constraint of a nominal ancestor emits non-blocking warning `W003` (`WARN_REDUNDANT_METADATA_FACET`) pinned to the offending `MetadataEntry` and purges the redundant override from the lowered IR (§ 9.2).
6. **Constant-Referenced Metadata Facet Bootstrap & Derived Nominal Lineage Rule:** When a metadata facet entry references a `#CONST` (`facetConstRef`):
   * **Unadorned Primitive Bootstrap:** Unadorned `:Boolean`, `:Int`, `:Float`, and `:String` `#CONST`s are permitted on any structurally compatible metadata facet (`#size`, `#minSize`, `#maxSize`, `#minIncl`, `#minExcl`, `#maxIncl`, `#maxExcl`, `#regex`, `#equatable`, `#comparable`, `#preserveIndent`), enabling zero-brand bootstrapping (such as `#UUID_LOWER_CASE_REGEX :String` in `prelude.stvn_core.stvn_d`).
   * **Root Schema & Non-Interval Facet Compatibility:** On root `{ ... } :Base` schema constructors and non-interval facets (`#size`, `#minSize`, `#maxSize`, `#regex`, `#equatable`, `#comparable`, `#preserveIndent`), nominal scalar or temporal `#CONST`s whose underlying value domain (and `:TimeEpoch` scale or `:DateTime` mode) conforms to the facet parameter kind are permitted so arbitrary-precision bounds (`:Ticks64`, `:EpochMs`, `:ExactDec`) can bootstrap root nominal types.
   * **Derived Nominal Interval Lineage Guard (`E027`):** On derived nominal interval bounds (`:Child { #minIncl #X #maxExcl #Y } :Parent`), any branded `#CONST` (`schema.aliasName().isPresent()`) MUST belong to the canonical FQNI ancestor lineage of `:Parent` (resolving transparently across `:package` namespaces, `:use` lexical aliases, and `:include` modules); referencing a `#CONST` from a disjoint nominal brand (such as `#PORT :Port` in `:SafeTimeout { #minIncl #PORT } :TimeoutMs`) emits `ERR_INCOMPATIBLE_NOMINAL_TYPE` (`E027`) pinned strictly to the `#CONST` token.

### 6.2 Trait Capability Matrix

| Type Domain                |  `#equatable` Default   | `#comparable` Default | Derivation & Semantic Invariant                                                                                     |
|:---------------------------|:-----------------------:|:---------------------:|:--------------------------------------------------------------------------------------------------------------------|
| **`:Boolean`**             |         `#TRUE`         |        `#TRUE`        | Atomic scalar; two-element boolean algebra                                                                          |
| **`:Int`**                 |         `#TRUE`         |        `#TRUE`        | Atomic scalar; signed and unsigned integers                                                                         |
| **`:Float (exact)`**       |         `#TRUE`         |        `#TRUE`        | Discrete arbitrary-precision decimal representation (`#exact`)                                                      |
| **`:Float (32 / 64)`**     |        `#FALSE`         |        `#TRUE`        | IEEE-754 continuous machine float; `#equatable` is opt-in                                                           |
| **`:TimeEpoch`**           |         `#TRUE`         |        `#TRUE`        | Physical elapsed duration ticks                                                                                     |
| **`:DateTime`**            |         `#TRUE`         |        `#TRUE`        | Calendar civil instant and wall-clock instant                                                                       |
| **`:String`**              |         `#TRUE`         |        `#TRUE`        | UTF-8 character sequence; lexicographical ordinal comparison                                                        |
| **`:Enum`**                |         `#TRUE`         |        `#TRUE`        | Nominal variant keyword constants; sequential ordinal indices                                                       |
| **`:Tuple`**               |       **Derived**       |      **Derived**      | Inductively equatable and comparable if all constituent field types conform                                         |
| **`:Option`**              |       **Derived**       |      **Derived**      | Inductively equatable and comparable if inner payload type $T$ conforms (`#None` < `#Some x`)                       |
| **`:Either`**              |       **Derived**       |      **Derived**      | Inductively equatable and comparable if both $L$ and $R$ conform (`#Left` < `#Right`)                               |
| **`:Union`**               |       **Derived**       |      **Derived**      | Inductively equatable and comparable if all branch types $T_1 \dots T_n$ conform (ordered by branch index)          |
| **`:Seq`**                 |       **Derived**       |      **Derived**      | Inductively equatable and comparable if element type conforms                                                       |
| **`:Set`**                 |       **Derived**       |       `#FALSE`        | Equatable if element type conforms; unordered sets lack natural total ordering                                      |
| **`:Map` (Standard)**      |   **Derived (Keys)**    |       `#FALSE`        | Derived strictly from key type $K$; values are unconstrained; unordered maps lack natural total ordering            |
| **`:Map` (`#invertible`)** | **Derived (Bijective)** |       `#FALSE`        | Requires both $K$ and $V$ to be `#equatable #TRUE` (dual-set bijection); unordered maps lack natural total ordering |

### 6.3 Trait Derivation and Override Rules

Trait capabilities determine how types participate in set membership, map key hashing, and sort ordering. Composite schemas derive their default capabilities inductively from constituent member types.

#### 6.3.1 Inductive Derivation Calculus

Composite schemas calculate `#equatable` and `#comparable` capabilities using inductive conjunction rules:

1. **Product Types (`:Tuple`):**
   A product type is equatable if and only if every constituent field schema is equatable:
   $$\text{equatable} (\text{Tuple} (T_1, \dots, T_n)) = \bigwedge_{i=1}^n \text{equatable} (T_i)$$
   A product type is comparable if and only if every constituent field schema is comparable:
   $$\text{comparable} (\text{Tuple} (T_1, \dots, T_n)) = \bigwedge_{i=1}^n \text{comparable} (T_i)$$
   If any field schema resolves $\text{equatable} (T_i) = \text{false}$ (e.g., continuous IEEE-754 `:Float`), the enclosing tuple resolves to non-equatable.

2. **Sequential Collections (`:Seq`):**
   A sequence derives capabilities directly from its element type $T$:
   $$\text{equatable} (\text{Seq} (T)) = \text{equatable} (T)$$
   $$\text{comparable} (\text{Seq} (T)) = \text{comparable} (T)$$

3. **Unordered Collections (`:Set` and `:Map`):**

* Sets require equatable elements ($\text{equatable} (T) = \text{true}$). They derive equatability from element $T$, but default to non-comparable:
  $$\text{equatable} (\text{Set} (T)) = \text{equatable} (T), \quad \text{comparable} (\text{Set} (T)) = \text{false}$$
* Standard Maps require equatable keys ($\text{equatable} (K) = \text{true}$). Values $V$ are unconstrained. Equatability derives strictly from the key domain:
  $$\text{equatable} (\text{Map} (K, V)) = \text{equatable} (K), \quad \text{comparable} (\text{Map} (K, V)) = \text{false}$$
* Invertible Maps (`#invertible`) enforce a dual-set bijection. Both keys $K$ and values $V$ must resolve to equatable:
  $$\text{equatable} (\text{Map}_{\text{inv}} (K, V)) = \text{equatable} (K) \land \text{equatable} (V), \quad \text{comparable} (\text{Map}_{\text{inv}} (K, V)) = \text{false}$$
  If value type $V$ resolves to $\text{equatable} (V) = \text{false}$ (e.g. continuous `:Float`), the compiler rejects the schema with `ERR_TRAIT_VIOLATION`.

4. **Algebraic Sum Types (`:Option`, `:Either`, `:Union`):**

* Optional wrappers (`:Option`) derive equatability and total ordering (`#None` < `#Some x`) directly from inner payload type $T$:
  $$\text{equatable} (\text{Option} (T)) = \text{equatable} (T), \quad \text{comparable} (\text{Option} (T)) = \text{comparable} (T)$$
* Disjoint binary coproducts (`:Either`) derive equatability and total ordering (`#Left` < `#Right`) by conjunction across left branch $L$ and right branch $R$:
  $$\text{equatable} (\text{Either} (L, R)) = \text{equatable} (L) \land \text{equatable} (R), \quad \text{comparable} (\text{Either} (L, R)) = \text{comparable} (L) \land \text{comparable} (R)$$
* $N$-way disjoint coproducts (`:Union`) derive equatability and total ordering (ordered by 1-based branch index `#1` < $\dots$ < `#n`, then inner branch payload) by conjunction across all constituent branch types $T_1, \dots, T_n$:
  $$\text{equatable} (\text{Union} (T_1, \dots, T_n)) = \bigwedge_{i=1}^n \text{equatable} (T_i), \quad \text{comparable} (\text{Union} (T_1, \dots, T_n)) = \bigwedge_{i=1}^n \text{comparable} (T_i)$$

#### 6.3.2 Explicit Nominal Overrides

Nominal type definitions in a `:defs` block may explicitly declare capability trait overrides using Tier 2 metadata facets:

* `#equatable <Boolean>` (`#TRUE`, `#FALSE`, `#T`, `#F`)
* `#comparable <Boolean>` (`#TRUE`, `#FALSE`, `#T`, `#F`)

##### Override Precedence Invariants:

1. **Explicit Precedence:** Explicit trait declarations strictly override inductive trait derivations and primitive defaults.
2. **Registration:** Declared traits register in the schema's `explicitOverrides` set.
3. **Capability Restoration:** When a product contains a continuous `:Float`, an explicit `{ #equatable #TRUE }` override restores the capability, permitting the nominal tuple to serve as a valid `:Set` element or `:Map` key.

---

## 7. Value-Oriented Protocol (VOP) & Fault Isolation Invariants

### 7.1 Core VOP Invariants

1. **Absence of Null and Uninitialized States:** High-level `null` references, `nil` pointers, and uninitialized fields are unrepresentable in STVN. Missing or optional data must be declared as `:Option( T )`.
2. **Total Immutability:** Values never mutate after construction. Operations that transform values produce new values.
3. **Parse at System Boundaries:** External inputs are converted to strongly typed values at system boundaries. Unparsed text or numbers must not penetrate domain logic.
4. **Zero-Shadowing:** A nominal type definition in a `:defs` block must not redefine or shadow another type identifier in the same file context.
5. **Nominal Type Isolation:** Types with identical structural layouts remain incompatible if their names differ. Compatibility requires matching nominal type identifiers.
6. **Nominal Bounding:** Recursive or cyclical type structures must not be defined anonymously at the raw payload tier. Recursive types must be anchored through a named definition in a `:defs` block.
7. **Sum Type Variant Soundness (Coproduct Invariant):** Sum types (`:Either`, `:Union`) are mathematically valid coproducts even when candidate branches share identical nominal types or intersecting value domains. When candidate branches share identical nominal types or intersecting domains, implicit payload inference (Rules B, C) is disabled for those branches. Payloads matching intersecting or duplicate branches must provide explicit variant tags (`#Left`, `#Right`, `#1`, `#2`, etc.).
8. **Bounded Scalar Precision (Allocation Ceiling Invariant):** Under Value-Oriented Programming (VOP), no primitive scalar type is unbounded. `{ #exact } :Float` represents arbitrary-precision decimal arithmetic, but carries an intrinsic concrete allocation ceiling of `16,777,216` significant decimal digits. Mantissa precision exceeding declared or default `#maxSize` triggers compile-time rejection under `ERR_CAPACITY_OVERFLOW`.
9. **Universal Unsigned Zero & Finite Numeric Totality:** Zero (`0` and `0.0`) is the unique unsigned additive identity across `:Int`, `:TimeEpoch`, and `:Float` (`#size 32`, default 64-bit, and `#exact`). Hardware register sentinels (`NaN`, `+Infinity`, `-Infinity`, `-0.0`, and signed integer `-0` / `-0x0` / `-0b0` / `-0o0`, as well as continuous `:Float` subnormal values rounding to `±0.0`) are unrepresentable across surface syntax, Canonical IR, `StvnMapper`, and `.stvn_b` wire codecs, preserving Leibniz's Law of Substitution of Equals across interval bounds, `#equatable`, and `#comparable`. Out-of-band domain events such as sensor saturation, division-by-zero faults, directional approach limits, RFC 8259 JSON `-0.0` preservation, or bit-exact FPU NaN payload diagnostics must be modeled explicitly via algebraic coproducts (`:Union` / `:Either` / `:Option`) or products (`:Tuple`), including the canonical Standard Library Prelude bridge packages `:org/stvnadore/prelude/ieee754` and `:org/stvnadore/prelude/ieee754/bits` (§ 11.1–§ 11.3).

### 7.2 Container Cardinality Fault Isolation ($M == N$)

When lowering a container with $N$ expected elements and $M$ parsed elements:

1. If element $K$ fails lowering—including semantic value mismatches, pre-recorded Pass 1 syntax errors inside `:body`, or malformed Rule STR-04 fenced string slots (`malformedFencedString`, `E025` / `E026`)—the lowering visitor creates a `StvnErrorValue` placeholder node containing the diagnostic record.
2. The visitor inserts `StvnErrorValue` into the container IR without shifting subsequent elements across slots.
3. Container cardinality is preserved ($M == N$). Valid sibling elements validate against their true slot schemas, and delimiter tokens (`[`, `]`, `{`, `}`, `(`, `)`) receive zero secondary diagnostics.
4. Spatial Pass 1 errors strictly enclosed inside balanced `:meta { ... }` or `:defs { ... }` blocks poison only the affected `:defs` declarations and never abort Pass 3 `:body` lowering when `:type` and `:body` parse cleanly.
5. If $M == 0$ ($N \ge 1$), the underflow error pins across the full empty delimiter pair (`[openDelim.startOffset, closeDelim.endOffset)` for `[]`, `{}`, and `()`). If $1 \le M < N$, the underflow error pins strictly to the closing delimiter token (`[closeDelim.startOffset, closeDelim.endOffset)` for `]`, `}`, and `)`) so valid parsed interior elements carry zero error diagnostics. When the closing delimiter is missing or synthetic at `<EOF>`, the lowerer falls back to `[openDelim.startOffset, openDelim.endOffset)` for $M == 0$ and to the container context span for $1 \le M < N$, preserving `startOffset <= endOffset`.
6. If $M > N$, the overflow error pins across the excess element slice ($N \dots M-1$).

### 7.3 Diagnostic Coordinate Pinning Discipline

#### 7.3.0 Normative Coordinate Units (Unicode Scalar Value Offsets vs. Binary Byte Offsets)

1. **Textual Compilation Units (`.stvn`, `.stvn_i`, `.stvn_d`, `.stvn_di`):** Every compiler diagnostic (`StvnDiagnostic`) and metadata header span (`StvnDocumentMeta.SourceSpan`) emitted over textual source text MUST report `1-based` `line` indices alongside **0-based Unicode Scalar Value (code-point) `column`, `startOffset`, and `endOffset` coordinates** across Pass 1, Pass 2, and Pass 3. Every well-formed scalar in `U+0000`–`U+10FFFF`—including supplementary astral scalars `> U+FFFF` (such as `🔬` `U+1F52C` = `1` USV, `2` UTF-16 code units, `4` UTF-8 bytes)—advances `startOffset`, `endOffset`, and `column` by `1` (`\r\n` advances `startOffset` by `2` before resetting `column` to `0`). Polyglot `.contract.stvn_i` `:DiagnosticExpectation` tuples serialize `(canonicalCode, symbolicId, severity, 1-based line, 1-based USV column, 0-based USV startOffset, 0-based USV endOffset, message)`. Host runtimes and IDEs backed by UTF-16 `char` buffers (JVM `CharSequence`, IntelliJ `Document` / `PsiFile`, JavaScript) MUST convert between 0-based USV spans and 0-based UTF-16 code-unit spans at the UI/host boundary (via `StvnSourceOffsets` on the JVM) without leaking UTF-16 surrogate offsets into wire DTOs or conformance contracts.
2. **Binary Compilation Units (`.stvn_b`, `.stvn_bd`):** Diagnostics and header spans emitted directly over binary wire frames report `0-based` byte offsets (`line = 1`, `column = startOffset`).

All compiler and PSI diagnostics must pin their text spans strictly to the exact offending token span `[startOffset, endOffset)`:

- Both root `:meta` 3-tier monotonic ordering violations (`#name`, `#domain`, `#kind`) and schema `{ ... }` metadata constraint block 5-tier ordering violations (`#unsigned` through `#strip`) emit `E008` (`ERR_FACET_ORDER_VIOLATION`) pinned strictly to the offending facet keyword token (`[kw.startOffset, kw.endOffset)`), remaining strictly disjoint (`kw.endOffset <= val.startOffset`) from `:meta` and schema value-literal or variant-list diagnostics while preserving full-entry (`MetadataEntry`) spans on non-ordering metadata diagnostics (`ERR_DUPLICATE_METADATA_FACET`, `ERR_NON_OVERRIDABLE_FACET`, `ERR_INVALID_METADATA_FACET`, `ERR_STRING_CARDINALITY_PROHIBITED`, `ERR_MUTUALLY_EXCLUSIVE`, `WARN_REDUNDANT_METADATA_FACET`).
- Discrete bound kind violations (`E011` / `ERR_DISCRETE_BOUND_KIND_PROHIBITED`) pin strictly to the offending `#maxIncl` or `#minExcl` facet keyword token (`[kw.startOffset, kw.endOffset)`), remaining disjoint from the bound's value literal or `#CONST` argument.
- Bare un-sigiled boolean words (`true` or `false`, case-insensitive, lacking `#`) emit `E002` (`ERR_BARE_BOOLEAN_PROHIBITED`) pinned strictly to the offending bare identifier token (`[tok.startOffset, tok.endOffset)`), remaining disjoint from any preceding boolean trait or capability facet keyword (`#preserveIndent`, `#equatable`, `#comparable`).
- Two-bound interval and cardinality inversion or empty-domain violations (`E009` `INVALID_NUMERIC_RANGE` / `ERR_EMPTY_INTERVAL_DOMAIN` across `#minIncl`/`#minExcl` vs. `#maxIncl`/`#maxExcl` and `#minSize` vs. `#maxSize`) pin from `[earlierEntry.startOffset, laterEntry.endOffset)` when both bounds are declared locally at adjacent indices (`|minIdx - maxIdx| == 1`) in the same metadata constraint block, pin strictly to `laterEntry` when an unrelated facet sits between them (`|minIdx - maxIdx| > 1`), and pin strictly to the local bound entry on cross-hop nominal overrides—never underlining enclosing `{` / `}` braces or sibling facets.
- Container cardinality and product arity underflow (`E017` `COLLECTION_EMPTY_VIOLATION`, `E012` `ERR_CONSTRAINT_VIOLATION`, and `E028` `TUPLE_ARITY_MISMATCH`) distinguish empty containers from partial non-empty containers (§ 7.2 Rule 5): when $M == 0$ ($N \ge 1$), the diagnostic pins across the full empty delimiter pair (`[openDelim.startOffset, closeDelim.endOffset)` covering `[]`, `{}`, or `()`, including interior whitespace or comments); when $1 \le M < N$, the diagnostic pins strictly to the closing delimiter token (`[closeDelim.startOffset, closeDelim.endOffset)` covering `]`, `}`, or `)`) so valid interior elements and the opening delimiter carry zero error diagnostics. Malformed `:Map` entries (`mapEntry : LBRACK value* RBRACK ;`) enforce the same coordinate discipline (`E002` `STVN_SYNTAX_ERROR` across `[]` for $0$ elements, on closing `]` for $1$ element, and across `[values(2).startOffset, values(M - 1).endOffset)` for $M \ge 3$ elements) while preserving $1$ entry slot per `mapEntry`.
- Textual filename-stem violations (`E032` `ERR_INVALID_FILENAME_STEM`: $\ge 3$ dot-separated stems, empty interior stem segments, or bare dotfiles) pin strictly to the 5-character `':meta'` keyword (`KW_META`, `[kw.startOffset, kw.endOffset)`) when a primary `metaEntry` is present, or to the root `'{'` delimiter (`[lbrace.startOffset, lbrace.endOffset)`) when `':meta'` is absent, suppressing `W001`/`W002` while continuing Pass 2 and Pass 3 lowering (§ 3.10.1 Rule 7).
- Empty `:use []` and `:include []` directives (`E004` `ERR_EMPTY_DIRECTIVE_BLOCK`) pin strictly across the empty bracket pair (`[openBracket.startOffset, closeBracket.endOffset)`), matching empty `{}` pinning on `:meta {}` (`E039`), `:defs {}` (`E002` `ERR_EMPTY_DEFS_BLOCK`), `:package :pkg {}` (`E002` `ERR_EMPTY_PACKAGE_BLOCK` across `[LBRACE.startOffset, RBRACE.endOffset)`), `{}` metadata blocks (`E003`), and `:use [ :pkg {} ]` (`E004`), while declaration-free `:use`-only `:package` enclosures pin `E002` (`ERR_EMPTY_PACKAGE_BLOCK`) strictly across `[KW_PACKAGE.startOffset, packagePath.endOffset)` (§ 3.9 Invariant 11)—all without poisoning sibling `:package` enclosures, sibling `:use` statements, sibling `:defs` definitions, or Pass 3 `:body` validation.
- Module `:include` per-element failure diagnostics (`E005` `MODULE_IMPORT_FAILED`, `E005` `DUPLICATE_MODULE_IMPORT`, `E006` `NAMESPACE_COLLISION`, `E007` `CYCLIC_MODULE_INCLUDE`, and `E034` `ERR_LEGACY_FILE_EXTENSION_PURGED`) pin strictly to the offending `includeElement` path string literal (`[includeElement.startOffset, includeElement.endOffset)`), leaving `:include`, `[`, `]`, and valid sibling path literals with zero diagnostics (while keeping `ERR_INCLUDES_PROHIBITED_IN_FLAT_DOCUMENT` pinned to `includeStmt` in hermetic documents). Scoped `:use` import/collision diagnostics pin strictly to the offending later `useElement`, `useMapAlias`, or `useMapAlias` RHS token—never underlining `[0, EOF)`.
- Prohibited string `#size` pins strictly to `#size <val>`.
- Missing temporal facet pins strictly to the type keyword token.
- Prohibited inline `#CONST` schema or metadata block (`E008` / `ERR_INLINE_CONST_SCHEMA_PROHIBITED`, § 3.8.2 Law 2) pins strictly to the offending `constantDefinition.schemaType()` slice (`[schemaType.startOffset, schemaType.endOffset)`).
- Symmetric nominal brand mismatch on a `#CONST` reference (`E027` / `ERR_INCOMPATIBLE_NOMINAL_TYPE`, § 9.1 Law 1 and § 6.1 Rule 6) pins strictly to the offending `#CONST` `valueKeyword` or `facetConstRef` token (`[tok.startOffset, tok.endOffset)`).
- Valid sibling elements and parent delimiters maintain zero error diagnostics.

#### 7.3.1 Document Bootstrap Clause Blame Pinning

During document scaffolding, incomplete top-level sections (`:meta`, `:defs`, `:type`, `:body`) emit `E002` (`ERR_MALFORMED_SECTION_STRUCTURE`) pinned strictly to the section keyword that broke the structural contract. Compilers must never shift blame onto subsequent valid root sections: when `:type {}` or `:type { ... }` omits its target schema type before `:body`, the standalone `{ ... }` metadata block is contained within `typeEntry`, validated independently (`E003` on `{}`), and `ERR_MALFORMED_SECTION_STRUCTURE` pins strictly to `:type` while `:body` receives zero spurious diagnostics. Secondary cascade diagnostics at enclosing boundary tokens (`}`, `<EOF>`) caused by unclosed interior sections must be suppressed.

#### 7.3.2 Cross-File Include Provenance & Pass 1 Syntax-Truncation Anti-Cascade

1. **Zero Cross-File Coordinate Clamping:** Compilers and IDE integrations MUST NOT clamp, shift, or reinterpret an imported module's `[startOffset, endOffset)` span against the importing parent document's text buffer. Consumers disambiguate diagnostic ownership strictly via `StvnDiagnostic.sourcePath()`.
2. **Pass 1 Syntax-Truncation Anti-Cascade Guard:** When Pass 1 lexical or syntactic analysis records one or more syntax errors (`E001`, `E002`, `E004`, `E025`, `E026`, `E033`) on a compilation unit, error recovery may truncate `documentBody` before trailing mandatory sections (`:defs`, `:type`, or `:body`) attach to the Concrete Syntax Tree. Under this condition:
   * Pass 2 MUST suppress secondary **missing-mandatory-section** `E031` (`ERR_DOCUMENT_KIND_MISMATCH`) cascades on that truncated unit.
   * Pass 2 MUST continue to emit `E031` (`ERR_DOCUMENT_KIND_MISMATCH`) for **explicitly present prohibited sections** (such as `:type` or `:body` authored inside a `#DEFS` or `#DEFS_INCLUDE` definitions schema) and explicit `:meta` `#kind`-versus-extension contradictions.

#### 7.3.5 Grounded vs. Ungrounded `PoisonedSchema` Contract & Per-Slot `:body` Fault Isolation

When a nominal type definition in `:defs` or an inline schema in `:type` fails Pass 2 validation, the compiler lowers the declaration into a `PoisonedSchema` sentinel categorized into one of two lineage states:

1. **Case A — Ungrounded `PoisonedSchema` (`isUngrounded() == true`, `bestEffortFallback == Optional.empty()`):**
   Produced when a schema has no valid terminal STVN type constructor:
   - Circular or uninhabited recursive type definitions (`E007` `ERR_CIRCULAR_TYPE`), including direct and mutual alias cycles (`:CycleAlpha :CycleBeta` / `:CycleBeta :CycleAlpha`), nominal stem aliases referencing a circular type (`:DerivedFromCycle :CycleAlpha`), non-cyclic coproduct stems (`:Either(L R)` or `:Union(B1 ... Bn)` with $n \ge 2$) where **every** branch is uninhabited strictly due to `E007` circularity (`:AllBranchesCyclicUnion :Union(:CycleAlpha :UnguardedTupleCycle)`), non-cyclic required-cardinality collection stems (`{ #minSize k } :Seq(T)`, `{ #minSize k } :Set(T)`, or `{ #minSize k } :Map(K V)` with $k \ge 1$) whose required element, key, or value schema is uninhabited strictly due to `E007` circularity, and unguarded structural recursion with zero finite inhabitants under the Kleene least-fixed-point inhabitation rules. Guarded recursive and stem schemas remain valid and finitely inhabited (`0` `E007` diagnostics) when inhabited via `:Option(X)` (`#None`), `:Seq(X)` / `:Set(X)` / `:Map(K V)` with `minSize == 0` (`[]` / `{}`), or `:Either(L R)` / `:Union(B1 ... Bn)` with at least one finitely inhabited branch (or a branch failing a non-circular diagnostic such as `E030` / `E008`). Acyclic `:Tuple(...)` declarations (`:Stage11Matrix :Tuple(:CycleAlpha :MetricWeight)` or `:Pair :Tuple(:CycleAlpha :UnguardedTupleCycle)`) MUST NOT emit `E007` and MUST remain `TupleSchema` instances whose individual circular slots hold `PoisonedSchema` so Pass 3 per-slot fault isolation (Item 3) continues to validate healthy sibling slots.
   - Unresolved or unimported nominal type references (`E005` `ERR_UNKNOWN_TYPE` / `ERR_UNDEFINED_TYPE`) or purged 1.x aliases (`E030` `ERR_PRELUDE_ALIAS_PURGED`).
   - Reserved keywords bound on the LHS of `:defs` (`E027` `ERR_RESERVED_KEYWORD_ON_LHS`) or unauthorized `:org/stvnadore/prelude` package declarations (`E035` `ERR_RESERVED_PACKAGE_PROHIBITED`).
   - Malformed or wrong-arity structural and collection constructors: zero-argument variadic constructors (`:Enum[]`, `:Tuple()`, `:Union()`, `E010` `ERR_MALFORMED_SCHEMA`), single-branch `:Union(T)` (`E010` `ERR_MALFORMED_SCHEMA`), and empty, under-arity, or over-arity fixed-arity constructors (`:Option(...)`, `:Seq(...)`, `:Set(...)` with `!= 1` schema argument; `:Either(...)`, `:Map(...)` with `!= 2` schema arguments, `E002` `STVN_SYNTAX_ERROR`). Balanced `(...)` and `[...]` constructors close deterministically at their matching delimiter without deleting `)` or `]` or swallowing subsequent `:defs` declarations.
   - `:Set` element or `:Map` key/value algebraic trait violations (`E011` `ERR_TRAIT_VIOLATION`).
   - `:TimeEpoch` or `:DateTime` declarations omitting mandatory temporal scale or mode facets (`E033` `ERR_MISSING_TEMPORAL_FACET`).
   - Any child nominal alias `:Child :Parent` derived from an ungrounded `:Parent`. Because no terminal STVN type constructor exists, Pass 2 cannot evaluate child metadata facets on derived aliases, and IDE tooling MUST NOT fabricate a synthetic base type name (such as `":Value"` or `":Any"`).

2. **Case B — Grounded `PoisonedSchema` (`isGrounded() == true`, `bestEffortFallback == Optional.of(fallbackSchema)`):**
   Produced when a schema resolves to a concrete STVN base constructor (`:Int`, `:Float`, `:String`, `:Boolean`, `:TimeEpoch`, `:DateTime`, `:Enum`, `:Seq`, `:Set`, `:Map`, `:Tuple`, `:Option`, `:Either`, `:Union`) or a grounded nominal parent, but fails one or more metadata facet validations (`E003` empty `{}` metadata block, `E008` inapplicable facet, `E009` inverted range / capacity overflow / discrete bound kind / mutual exclusion, `E011` scalar/composite trait violation, `E012` bound constraint violation, `E013` invalid `#regex`, `E014`–`E016` invalid `:Enum` subset, `E031` duplicate facet, `E036` unknown facet, or `E040` illegal nominal override):
   - **Pass 2 Multi-Hop `:defs` Derivation Recovery:** When a child nominal alias `:Child { ... } :Parent` derives from a grounded `PoisonedSchema` `:Parent`, Pass 2 unwraps `:Parent`'s `bestEffortFallback` to validate `:Child`'s own metadata facets against the underlying base type so independent `:defs` errors in `:Child` are reported accurately, and wraps the resulting fallback in a grounded `PoisonedSchema`.
   - **IDE Introspection Recovery:** IDE quick documentation and type resolvers MAY inspect `bestEffortFallback` on a grounded `PoisonedSchema` to display the underlying structural base type alongside a degraded-schema notice.

3. **Pass 3 Per-Slot `:body` Suspension & Sibling Slot Fault Isolation:**
   - During Pass 3 (`:body` and `#CONST` payload lowering), whenever a slot is governed by a `PoisonedSchema` (whether **Case A Ungrounded** or **Case B Grounded**), the lowerer MUST suspend value validation for that specific slot (`silentPoisonErrorValue`) and emit **zero** secondary `:body` diagnostics for that slot.
   - **Sibling Slot Isolation:** Suspending a poisoned slot inside an enclosing `:Tuple`, `:Seq`, `:Set`, or `:Map` MUST NOT suppress validation of healthy sibling slots. Every sibling slot governed by a valid schema (including guarded recursive schemas such as `:TreeNode :Tuple( :TreeLabel :Seq(:TreeNode) )` and constrained scalars) MUST be validated normally in Pass 3.

4. **Non-Poisoning Canonical Facet Ordering Exception (`E008` / `ERR_FACET_ORDER_VIOLATION`):**
   - If a metadata block's only error is a canonical 5-tier facet ordering violation (`E008` / `ERR_FACET_ORDER_VIOLATION`) and all individual facets are otherwise semantically valid for the target domain, Pass 2 emits `E008` pinned strictly to the out-of-order facet keyword token (`[kw.startOffset, kw.endOffset)`) and returns the concrete lowered `StvnSchema` (**not** a `PoisonedSchema`), so downstream `#CONST` definitions and `:body` payloads continue to validate against the declared bounds in the same compilation pass.

### 7.4 Interactive DX Guards & Caret Resolution Boundaries

During interactive editing in IDE plugins:

1. **Strict Upward Traversal Prohibition:** Incomplete tokens (`#`, `:`, `/`, unclosed quotes) must never climb the AST to enclosing container nodes. Caret resolution returns `null` immediately.
2. **Container Documentation Isolation:** Hovering over interior whitespace or commas inside a container returns `null` rather than displaying parent collection documentation.
3. **Degraded Schema Sentinels:** If a nominal type definition contains errors in `:defs`, downstream hover popups in `:body` display a yellow warning banner without throwing null pointer exceptions.

---

## 8. Payload Inference & AST Lowering Rules

STVN decoders support implicit tagging for sum types when the payload value is unambiguous.

### 8.1 Inference Rules (Rule A through Rule J)

* **Rule A (Implied Option `#Some`):** For schema `:Option( T )`, an untagged value matching type `T` is automatically parsed as `#Some value`.
* **Rule B (Implied Either `#Right`):** For schema `:Either( L R )`, an untagged value matching type `R` is automatically parsed as `#Right value` if and only if `L` and `R` have non-intersecting value domains and distinct nominal identities. If `L` and `R` share identical nominal types or intersecting domains, implicit inference is disabled; untagged values trigger `ERR_AMBIGUOUS_SUM_INFERENCE` (`MalformedPayloadException`). When the untagged operand is a `#CONST` reference, branch probing enforces Law 1 symmetric brand equality (§ 9.1); if all branches fail and a structurally compatible branch fails due to Law 1 nominal brand mismatch, the compiler surfaces `ERR_INCOMPATIBLE_NOMINAL_TYPE` (`E027`) pinned to the `#CONST` token rather than generic `E028`.
* **Rule C (Implied Union Branch):** For schema `:Union( T1 T2 ... Tn )`, an untagged value matching the distinct structural or nominal domain of exactly one branch `Tk` is automatically parsed as `#k value` (for example, `#DEF_PORT :Port` uniquely selects `:Port` in `:Union( :Port :TimeoutMs )`). If the untagged value matches more than one candidate branch, implicit inference is disabled and triggers `ERR_AMBIGUOUS_SUM_INFERENCE` (`StvnCollectionCollisionException`); if an untagged `#CONST` (`#RAW_INT :Int`) matches zero branches because candidate nominal branches reject its brand under Law 1 (§ 9.1), the compiler emits `ERR_INCOMPATIBLE_NOMINAL_TYPE` (`E027`) pinned strictly to the `#CONST` token.
* **Rule D (Ambiguity Resolution):** If an untagged value is structurally valid as both an explicit variant tag (e.g., enum or constant value token `#None`, `#Right`, etc.) and an inner scalar type `T`, explicit tagging is **mandatory**.
* **Rule E (Asymmetric Non-Inferability):** The tags `#Left` and `#None` **must never be inferred**.
  * Untagged values matching type `L` in an `:Either( L R )` schema trigger a fatal type error (`MalformedPayloadException`).
  * Missing elements never synthesize an implicit `#None`.
* **Rule F (Negative Examples):**

```stvn
// Given schema: :Seq( :Option( :Either( :String :Float ) ) )

// INVALID: Fails Rule E. String matches :Left, but #Left cannot be inferred.
  [ "test" ]
// Parse Failure

// VALID: Explicit #Left wrapper provided.
[ #Left "test" ]

// VALID: Float matches :Right, inferred via Rule B.
//        :Right 42.5 matches :Some, inferred via Rule A.
[ 42.5 ]
// Inferred as #Some #Right 42.5
```

* **Rule G (Union Branch Indexing):** Union variants use 1-based indexing prefixes matching lexer pattern `#` `[1-9][0-9]*` (e.g., `#1 42`, `#2 "text"`). Tag `#0` and negative tags are illegal. Indices exceeding the union branch count throw `StvnMalformedLiteralException`.
* **Rule H (Right-First Precedence & Either vs. Union):** A 2-branch `:Union( A B )` has no structural bias and allows implicit bidirectional matching across distinct token domains via Rule C. In contrast, `:Either( L R )` is fundamentally right-biased ($R$ precedes $L$). Across all compiler validation passes, diagnostic message enumerations, candidate resolutions, and interactive IDE intention actions/quick-fixes, branch $R$ is evaluated and presented prior to branch $L$. In IDE quick-fixes for ambiguous `:Either` payloads, `Wrap with #Right (-> R)` must always be registered as the primary (top) intention action, followed by `Wrap with #Left (-> L)`.
* **Rule I (Intersection Clusters & Duplicate Branches):** If an untagged value matches multiple candidate branches in a sum type (due to intersecting structural domains or duplicate nominal types such as `:Union( :Int :Int )`), implicit resolution is disabled. The payload must provide an explicit branch tag (`#Left`, `#Right`, `#1`, `#2`, etc.), or the parser emits `ERR_AMBIGUOUS_SUM_INFERENCE`.
* **Rule J (Semantic Guard Tracking):** If an explicit branch tag is syntactically valid but the value violates a localized constraint (e.g., a `#regex` mismatch), the AST node is lowered into a monadic diagnostic framework (`StvnAnalysisResult`). The error is tracked in a `StvnDiagnostic` frame with text coordinates for IDE highlighting without crashing the AST pipeline.

#### 8.1.1 Canonical Pretty & Compact Sum-Tag Elision Soundness Invariant

When Operation 2 presentation serializers (`AstPrettyPrinter` and `AstCompactPrinter`) format a lowered `StvnDocument` or `StvnValue` under `HAPPY_PATH_INFERRED`, tag elision MUST evaluate the **bottom-up emitted surface** of each inner sum operand so that re-compiling the formatted output produces zero errors and preserves exact Pure-IR `StvnValue` identity (`origDoc.payload().equals(recompiledDoc.payload())`):

1. **Transitive `:Option` Tag Preservation:** An enclosing `:Option` (`#Some` / `#S`) MUST retain its explicit tag whenever its child's emitted surface begins with `#None` / `#N` or `#Some` / `#S` across any chain of intermediate elided `:Either` or `:Union` constructors (for example, `Some(Right(None))` on `:Option(:Either(:String :Option(:Int)))` emits `#Some #None` in pretty form and `#S #N` in compact form).
2. **Enclosing `:Either` & `:Union` Hijack Prevention:** An enclosing `:Either` (`#Right` / `#R`) MUST retain its explicit tag whenever its child's emitted surface begins with `#Left` / `#L` or `#Right` / `#R`. An enclosing `:Union` (`#<k>`) MUST retain its explicit tag whenever its child's emitted surface begins with any union branch tag `#<m>`.
3. **Unwrapped Leaf, Element-Wise Tuple & Head-Token Disjointness:** Sibling branch capture tests on `:Either` (`leftSchema`) and `:Union` (all branches $j \ne k - 1$) MUST inspect the child's unwrapped terminal `StvnValue` leaf (or retained surface tag chain) and style-specific head token, unfolding guarded recursive nominal back-edges cycle-safely. When comparing a `StvnTuple` value against a sibling `TupleSchema` branch, capture evaluation checks both arity equality and element-wise bottom-up surface capture across all tuple slots—eliding branch tags when disjoint `EnumSubsetSchema` discriminators distinguish same-arity tuples (such as `(#QUIET_NAN #POSITIVE 0)` vs. `(#SIGNALING_NAN #NEGATIVE 1)` on `:Ieee754BitExact64`), while retaining outer branch tags whenever nested sum surfaces (such as `#1 (#None)` on `:Union(:Tuple(:Option(:Int)) :Tuple(:Option(:String)))`) can be captured by multiple branches.

```stvn
{
  // sum_tag_elision_soundness.stvn
  :meta {
    #name "sum_tag_elision_soundness"
    #kind #BODY
  }
  :defs {
    :NestedOptEither :Option(:Either(:String :Option(:Either(:String :Float))))
    :NestedUnion     :Union(:String :Union(:String :String))
    :LeafOverlap     :Either(:Float :Option(:Float))
  }
  :type :Tuple(:Seq(:NestedOptEither) :NestedUnion :LeafOverlap)
  :body (
    [
      #None
      #Left "outer-left"
      #Some #None
      #Right #Left "inner-left"
      3.14159
    ]
    #2 #1 "inner-branch"
    #Right 1.5
  )
}
```

### 8.2 Canonical Intermediate Representation (IR) Algebra

Every compliant STVN 2.0.0 compiler lowers Concrete Syntax Trees (CSTs) into an immutable, parser-decoupled **Canonical Intermediate Representation (IR)** (`org.stvnadore.core.ir`). No parser-generator rule context (such as ANTLR `ParserRuleContext`) may cross the Pass 2/Pass 3 lowering boundary into the IR, printers, schema flatteners, CAS hashers, binary codecs, or host mappers.

1. **Root Document Record (`StvnDocument`):**
   `StvnDocument` encapsulates the normalized compilation unit:
   * `Optional<StvnDocumentMeta> meta`: Validated `:meta` identity (`Optional<String> name`, `Optional<String> domain`, `Optional<StvnDocumentKind> kind`, and `Optional<StvnDocumentMeta.SourceSpan> sourceSpan`). `SourceSpan(int line, int column, int startOffset, int endOffset)` records the 1-based line, 0-based column, and 0-based half-open `[startOffset, endOffset)` span of the `:meta { ... }` enclosure in textual documents or the Byte 5+ metadata header frame in binary documents. Semantic equality (`equals` / `hashCode`) on `StvnDocumentMeta` compares `(name, domain, kind)` exclusively and ignores `sourceSpan`.
   * `StvnDefsCatalog defs`: Immutable catalog of desugared Fully Qualified Nominal Identifiers (FQNIs) mapped to normalized `StvnSchema` types and `StvnConstant` values in topological DFS post-order.
   * `Optional<StvnSchema> rootType`: Resolved root `:type` schema (absent for `#DEFS` / `#DEFS_INCLUDE` modules).
   * `Optional<StvnValue> payload`: Validated root `:body` value tree (absent for `#DEFS` / `#DEFS_INCLUDE` modules).

2. **Sealed Schema Algebra (`StvnSchema`):**
   `StvnSchema` is a closed 16-variant algebraic sum comprising `BooleanSchema`, `IntSchema`, `FloatSchema`, `StringSchema`, `TimeEpochSchema`, `DateTimeSchema`, `EnumSchema`, `EnumSubsetSchema`, `TupleSchema`, `OptionSchema`, `EitherSchema`, `UnionSchema`, `SeqSchema`, `SetSchema`, `MapSchema`, and `PoisonedSchema` (degraded IDE recovery sentinel). Every `StvnSchema` carries:
   * `Optional<String> aliasName`: Opaque nominal FQNI brand (`Optional.empty()` for anonymous structural constructors).
   * `TraitProfile traits`: Effective `equatable` and `comparable` booleans alongside explicit Tier-2 override flags.
   * **Normalized Facet Invariant:** All `W003` tautological facets are purged prior to `StvnSchema` instantiation (§ 9.2).

3. **Sealed Value Algebra (`StvnValue`):**
   `StvnValue` is a closed 15-variant algebraic sum comprising `StvnBoolean`, `StvnInt`, `StvnFloat`, `StvnString`, `StvnTimeEpoch`, `StvnDateTime`, `StvnEnum`, `StvnTuple`, `StvnOption`, `StvnEither`, `StvnUnion`, `StvnSeq`, `StvnSet`, `StvnMap`, and `StvnErrorValue` (container fault-isolation sentinel preserving $M == N$ cardinality per § 7.2). Every `StvnValue` holds a non-null reference to its governing `StvnSchema`.
   * **String Lexical Erasure Invariant:** `StvnValue.StvnString` and `StringSchema` store pure decoded `USV*` strings (`String`). Neither `"..."` vs. `"""[TAG]...[TAG]"""` framing, `[TAG]` delimiter names, nor character escape spellings survive Pass 2/3 lowering into Pure-IR or `.stvn_b` binary UTF-8 payloads.

4. **Diagnostic Envelope & Unit-Origin Provenance (`StvnDiagnostic`):**
   Every syntax or semantic diagnostic emitted across Passes 1–4 is materialized as an immutable `StvnDiagnostic` value carrying `(message, severity, line, column, startOffset, endOffset, cause, errorCode, canonicalCode, symbolicId, sourcePath)`:
   * `Optional<String> sourcePath` holds the POSIX-normalized file or virtual-workspace path of the compilation unit that emitted the diagnostic, or `Optional.empty()` when compiling an anonymous in-memory buffer without a document path.
   * `[startOffset, endOffset)` and `(line, column)` are always local to the buffer identified by `sourcePath`.

### 8.3 CPU-Bias-Free Expression Space Invariant

STVN 2.0.0 separates mathematical value semantics from host CPU register widths:

1. **Arbitrary-Precision Integer Domain (`BigInteger`):**
   All integer values (`StvnInt`), storage bit-widths (`#size`), string/collection/decimal capacities (`#minSize`, `#maxSize`), integer interval bounds (`#minIncl`, `#maxExcl`), 1-based union branch indices (`#1`, `#2`, ...), 0-based enum ordinals, and `:TimeEpoch` duration ticks (`#ns`, `#us`, `#ms`, `#s`) MUST use arbitrary-precision integers (`java.math.BigInteger` or target-language equivalent) across the AST, Canonical IR, and semantic validation pipeline.
2. **Symbolic $2^s$ Capacity Verification (Zero-Allocation Guard):**
   Validators MUST verify $s$-bit integer membership without materializing $2^s$ in memory:
   * Unsigned $[0, 2^s)$: $v \ge 0 \land \text{bitLength}(v) \le s$.
   * Signed $[-2^{s-1}, 2^{s-1})$: $(v \ge 0 \land \text{bitLength}(v) \le s - 1) \lor (v < 0 \land \text{bitLength}(-v - 1) \le s - 1)$.
3. **Arbitrary-Precision Decimal Domain (`BigDecimal`):**
   All decimal literals (`StvnFloat`, both `{ #exact } :Float` and continuous `#size 32` / `#size 64` `:Float`) and floating-point interval bounds (`#minIncl`, `#minExcl`, `#maxIncl`, `#maxExcl`) MUST use arbitrary-precision base-10 decimals (`java.math.BigDecimal` or target-language equivalent) across the AST, Canonical IR, and interval validator.
4. **Strict Hardware Lowering Perimeter:**
   Hardware-sized primitives (`int`, `long`, `float`, `double`) are prohibited for STVN expression-space values and schema capacities across the AST, Canonical IR, and semantic validation passes (32-bit `int` coordinates are permitted strictly for physical source/buffer span metadata such as `StvnDiagnostic` and `StvnDocumentMeta.SourceSpan`). Narrowing of STVN values to hardware primitives is permitted exclusively at two external perimeter adapters:
   * Fixed-width binary wire codecs (`.stvn_b` / `.stvn_bd`, § 10).
   * Host-language POJO / record mappers (`StvnMapper`), which MUST enforce exact range checks (`intValueExact()`, `longValueExact()`) before assignment.

---

## 9. Opaque Nominal Type Branding & CAS Bijectivity Invariant

### 9.1 Opaque Nominal Branding Principle

In STVN Version 2.0.0, nominal type aliases are opaque brands, not transparent syntactic aliases:

```
Nominal Branding Principle:
Two nominal types with identical physical layouts remain distinct, incompatible entities.
```

When comparing schemas or evaluating structural equality (`isSameSchemaNodeRecursive` in `core` and `resolveNominalSchema` in `plugin`):

1. **Recursive Unwrapping Prohibited:** Compilers must not unwrap nominal definitions down to primitive scalars during AST or PSI unification.
2. **FQNI Equality:** Two nominal types match if and only if their Fully Qualified Nominal Identifiers (FQNIs) match identically.
3. **Law 1 — Symmetric Nominal Brand Partition on `#CONST` Value References (`E027` / `ERR_INCOMPATIBLE_NOMINAL_TYPE`):** Whenever a constant `#C` with lowered schema $S_C$ is referenced in any value slot (`:body` payload or another `#CONST` RHS — top-level or nested inside `:Tuple`, `:Seq`, `:Set`, `:Map` keys/values, `:Option`, `:Either`, or `:Union`) governed by target schema $S_{\text{target}}$, Pass 2 and Pass 3 enforce exact symmetric brand equality:
   $$\text{Brand}(S_C) == \text{Brand}(S_{\text{target}})$$
   where $\text{Brand}(S) = S.\text{aliasName}() \in \{\text{Optional.empty}()\} \cup \{\text{Optional.of}(\text{FQNI})\}$. Consequently:
   * **Unbranded `#CONST` $\rightarrow$ Branded Target (`#RAW_KA :Int` into `:FlatTopSolenoidKa`):** Rejected with `ERR_INCOMPATIBLE_NOMINAL_TYPE` (`E027`). Raw literals (`500`) remain valid inhabitants of `:FlatTopSolenoidKa` when satisfying its constraints, whereas unbranded `#CONST` bindings cannot bypass nominal brand boundaries.
   * **Branded `#CONST` $\rightarrow$ Unbranded Target (`#PORT :Port` into `:Int`):** Rejected with `ERR_INCOMPATIBLE_NOMINAL_TYPE` (`E027`).
   * **Distinct Nominal Brands (`#PORT_A :PrimaryPort` into `:FallbackPort`, or parent `:CoilKa` into child `:FlatTopSolenoidKa`):** Rejected with `ERR_INCOMPATIBLE_NOMINAL_TYPE` (`E027`).
   * **Matching Brand or Both Unbranded (`:Port == :Port` including `:use` lexical aliases to the same canonical FQNI, or `:Int == :Int`):** Permitted, followed by domain/capacity constraint verification (`E009` / `E012`).

### 9.1.1 The Anti-Subtyping & Total Nominal Override Principle

In STVN, structural subtyping, refinement subtyping lattices, and Liskov substitutability do not exist. Nominal type definitions in `:defs` blocks create opaque nominal brands, not subtyping relationships:

1. **No Subtyping Lattice:** A nominal definition `:Child :Parent` does not establish an "is-a" subtyping relationship. A value of type `:Child` cannot be supplied where type `:Parent` is expected, and vice versa. Each nominal type forms an isolated, opaque type domain.
2. **Explicit Attribute Override Principle:** Attaching a metadata block to a base type (`:NewType { ... } :BaseType`) constitutes an explicit facet attribute override, not a monotonic narrowing. Overridability is strictly determined by Category (§ 6.1). Tier 1 Definition facets (`#unsigned`, `#exact`, `#invertible`, `#ns`, `#us`, `#ms`, `#s`, `#offset`, `#zoned`, `#audited`, `#size`, `#minSize`, `#maxSize`) establish the foundational physical structure and capacity allocation of a nominal brand; representation, bit-width, unit, mode, and structural identity facets (`#unsigned`, `#exact`, `#invertible`, `#size`, `#ns`, `#us`, `#ms`, `#s`, `#offset`, `#zoned`, `#audited`) resolve at root nominal type definition—either from an explicit facet declaration or from the root type's intrinsic default—and lock permanently (`Overridable: No`). Downstream nominal derivations, constants, or inline slots cannot declare, override, widen, narrow, or re-specify locked Tier 1 facets (`ERR_NON_OVERRIDABLE_FACET` / `E040`, or `ERR_MUTUALLY_EXCLUSIVE` / `E008` when conflicting with the locked representation), even if the parent nominal alias omitted the facet in surface syntax. Overrides are permitted exclusively for Tier 2 Trait (`#equatable`, `#comparable`), Tier 3 Bounds (`#minIncl`, `#minExcl`, `#maxIncl`, `#maxExcl`), and Tier 4 Constraint (`#regex`, `#preserveIndent`, `#filterIncl`, `#filterExcl`) facets.
3. **Scope Distinction for Monotonic Narrowing:** Monotonic narrowing applies strictly and exclusively to closed variant projections in Enum Subset Filtering (§ 4.8.3). It does not govern general nominal type definitions.

### 9.1.2 Lexical Renaming (`:use`) vs. Opaque Nominal Rebranding (`:defs`)

STVN 2.0.0 enforces orthogonal separation between **Module Ingestion**, **Namespace Authority**, **Scoped Lexical Renaming**, and **Opaque Nominal Rebranding**:

1. **Pure Physical Module Ingestion (`:include [ "path.stvn_d"+ ]`):** Loads external `.stvn_d` and `.stvn_di` compilation units into the module symbol table without altering any canonical Fully Qualified Nominal Identifier (FQNI) or SHA-256 CAS hash. Inline `{ #strip }` and `{ :Old :New }` blocks inside `:include` are syntax errors (`E002`).
2. **Namespace Authority (`:package :domain/module { ... }`):** Establishes canonical FQNIs (`:domain/module/Type`, `#domain/module/CONST`) at declaration time.
3. **Scoped Lexical Renaming (`:use [ :domain/module { #strip } ]` and `:use [ :domain/module { :Orig :Local #ORIG #LOCAL } ]`):** Binds ergonomic local identifiers within the enclosing `:defs` or `:package` scope to existing packaged FQNIs without altering canonical FQNIs or SHA-256 CAS fingerprints. In Pass 4 (Appendix G.2), every `:use` alias desugars transparently to its target canonical FQNI. Values typed against `:Local` remain 100% nominally compatible with `:domain/module/Orig`.
4. **Explicit Opaque Nominal Rebranding (`:NewBrand :ExistingType` in `:defs` or `:package`):** Declaring a new LHS type definition in `:defs` (or inside `:package`) is the **sole** construct in STVN that mints a new opaque nominal brand FQNI (`E027` nominal isolation) and generates a distinct SHA-256 CAS fingerprint (§ 9.2–9.3).

| Construct                                   | Enclosure                          | Responsibility              |     Mints New Opaque Brand (`E027`)?     |         Mutates Canonical FQNI?          | Mutates SHA-256 CAS Hash?  | Pass 4 IR Representation                                      |
|:--------------------------------------------|:-----------------------------------|:----------------------------|:----------------------------------------:|:----------------------------------------:|:--------------------------:|:--------------------------------------------------------------|
| `:include [ "mod.stvn_d" ]`                 | `:defs`                            | Physical module ingestion   |                    No                    |                    No                    |             No             | Reachable definitions flattened into `:defs`                  |
| `:package :dom/mod { ... }`                 | `:defs`                            | Namespace authority         |           Defines `:dom/mod/T`           |        Establishes canonical FQNI        | Defines canonical preimage | Desugared to `:dom/mod/T`                                     |
| `:use [ :dom/mod { :T :Local } ]`           | `:defs`, `:package`                | Scoped lexical renaming     |  **No** (compatible with `:dom/mod/T`)   |                  **No**                  |           **No**           | Erased; references rewritten to `:dom/mod/T`                  |
| `:NewBrand :Local`                          | `:defs`, `:package`                | Opaque nominal rebranding   | **Yes** (incompatible with `:dom/mod/T`) | **Yes** (`:NewBrand` or `:pkg/NewBrand`) |          **Yes**           | Retained as distinct nominal entry in `:defs`                 |
| `"..."` vs. `"""[TAG]` & `\uXXXX` vs. UTF-8 | `:meta`, `:defs`, `:type`, `:body` | Lexical string presentation |                  **No**                  |                  **No**                  |           **No**           | Erased; re-projected via universal `[RAW]` & 4-Rule Bijection |

### 9.2 The Nominal Bijectivity Invariant ($1:1$ Law)

Nominal schema identity is an intrinsic component of the schema value. As formalized in `STVN_REPOSITORY_SPEC.md` (`STVN-SPEC-REPO-03`), STVN establishes a mathematical bijection between nominal schemas and CAS hashes:

$$f: \text{NominalSchema} \longleftrightarrow \text{CAS Hash}$$

1. Every distinct nominal schema definition maps to exactly one 32-byte SHA-256 CAS address.
2. Every CAS address maps to exactly one authoritative nominal schema name.
3. Multiple distinct nominal type names cannot share a single CAS address.
4. The schema repository enforces this bijection through `CONSTRAINT uq_version_catalog_cas_hash UNIQUE (cas_hash)`. Submitting an existing CAS hash under a different schema name returns `PublishResult.AliasConflict` (HTTP 409 Conflict).

#### CAS Stability Under Pass 2 Execution

Because the CAS hash preimage is derived directly from the canonical flattened schema text:
$$\text{CAS Hash} = \text{SHA-256} (\text{UTF-8} (\text{CanonicalFlattenedText}))$$

The canonical string emitted by `StvnSchemaFlattener` incorporates the collapsed, zero-padded hermetic `:meta` block as its leading section:
$$\text{Preimage} = \text{UTF-8}\Big (\texttt{"\{:meta\{\#name \"x\"\#domain \"y\"\#kind \#DEFS\}:defs\{...\}\}"}\Big)$$

If `#domain` or `#name` are omitted from the document metadata, they are omitted from the preimage. Preimages strictly enforce zero bracket padding (`{...}`, `(...)`, `[...]`), frozen short-form tags (`#T`, `#F`, `#S`, `#N`, `#L`, `#R`), and `FORCE_EXPLICIT` sum variants.

The Pass 2 architectural changes permanently lock the hashing inputs prior to the 2.0.0 release:

1. **Decoy Alias Purge:** Eliminating `:org/stvnadore/prelude/TimeEpoch` and `:org/stvnadore/prelude/DateTime` ensures these types hash as fundamental kernel constructors rather than nominal prelude aliases pointing to `:Int` or `:String`.
2. **Scale Flag Canonicalization:** Replacing `{ #unit #ms }` with bare `{ #ms }` ensures a compact, permanent canonical syntax for epoch hashes.
3. **Semantic Category Order Freezing:** Freezing the 5-tier Semantic Category Order ensures that all compliant implementations (Java, Rust, Scala, TypeScript, Go) emit the identical facet string representation, guaranteeing bitwise-identical SHA-256 digests across all platforms.
4. **Exact Float Default Sizing Canonicalization:** Unadorned `{ #exact } :Float` intrinsically includes the `16,777,216` digit mantissa ceiling without emitting `#maxSize` in the canonical flattened text or CAS preimage. Explicit `{ #exact #maxSize 16777216 } :Float` triggers warning `W003` (`WARN_REDUNDANT_METADATA_FACET`) and normalizes to the canonical IR.
5. **IR Semantic Normalization & CAS Purity:** Preimage generation derives strictly from normalized semantic IR. Tautological surface facets — both intrinsic root defaults (`#size 32` on `:Int`, `#size 64` on continuous `:Float`, `#minSize 0`, `#maxSize 16777216`, `#preserveIndent #FALSE` on root `:String`, natural bit-width integer bounds, and intrinsic `#equatable` / `#comparable` defaults) and redundant nominal-parent overrides (`:Child { ... } :Parent` restating ancestor traits, numeric/string/temporal bounds, `#preserveIndent`, `#regex`, or identity `#filterIncl [#A #B]`) — emit non-blocking warning `W003` (`WARN_REDUNDANT_METADATA_FACET`) and normalize to the ancestor's canonical IR representation. Nominal schemas with surface tautologies produce bitwise-identical SHA-256 CAS addresses to their clean canonical counterparts.
6. **String Framing, Fence-Tag & Escape-Bijection CAS Preimage Lock:** String literal framing (`"..."` vs. `"""[TAG]...[TAG]"""`), authored fence tags (`[BRIEF]`, `[SQL]`, `[REGEX]`, `[RAW]`), and authored escape spellings (`"\u2713 \uD83D\uDEF0\uFE0F"` vs. `"✓ 🛰️"`, `"a\rb"` vs. `"a\u000db"` vs. `"a\u000Db"`, `"\/"` vs. `"/"`) are erased prior to CAS preimage serialization. `CanonicalStvnWriter` serializes every schema string facet and `:meta` string as a single-line `"..."` literal under the **4-Rule Canonical Simple-String Escape Bijection** (§ 5.1.5 Item 4), and serializes `#CONST` / `:body` `StvnString` values as `"""[RAW]\n<s>[RAW]"""` (escalating `RAW_1`, `RAW_2`, ... if `[TAG]"""` or `"""[TAG]` occurs in `s`) strictly when `preserveIndent && (s.contains("\n") || s.contains("\t")) && canRepresentVerbatimInFencedString(s, true)`, and otherwise as `"..."` under the 4-Rule Bijection.

### 9.3 CAS Digesting & Schema Hashing Integration

When `StvnSchemaHasher` calculates the SHA-256 CAS fingerprint of a schema:

- The hasher ingests nominal type identifiers (`"alias:" + aliasName`) directly into the SHA-256 digest stream.
- Structurally identical schemas with differing nominal names (e.g. `:UserId :Int` vs `:AccountId :Int`) produce completely divergent CAS fingerprints.
- This invariant guarantees that Binary Strategy `0x7` wire decoding unambiguously resolves the correct nominal domain schema.

---

## 10. Binary Format (`.stvn_b`) Wire Framing & Schema Governance

The STVN binary stream (`.stvn_b`, `.stvn_bd`) begins with a mandatory header frame:

* **Bytes 0–3 (4 Bytes):** Magic identifier (`MAGIC_BYTES = 0x5354564E`, ASCII `"STVN"`).
* **Byte 4 (1 Byte):** Codec Control Byte partitioned into a 1:3:4 bitwise layout.
* **Byte 5+ (1 to 131 Bytes):** Document Metadata Frame (`:meta` encoding).

### 10.1a Document Metadata Frame Architecture (Byte 5+)

Byte 5 encodes document structural kind and presence flags for document identity identifiers:

```
 7   6   5   4   3   2   1   0
+---+---+---+---+---+---+---+---+
|   RESERVED    | D | N | KIND  |
+---+---+---+---+---+---+---+---+
  |               |   |   |
  |               |   |   +--> Bits 1..0 (0x03): KIND (0b00=#BODY [.stvn_b], 0b01=#DEFS [.stvn_bd];
  |               |   |                         0b10=#BODY_INCLUDE & 0b11=#DEFS_INCLUDE PROHIBITED -> E031)
  |               |   +------> Bit 2     (0x04): HAS_NAME   (1 = Present, 0 = Absent)
  |               +----------> Bit 3     (0x08): HAS_DOMAIN (1 = Present, 0 = Absent)
  +--------------------------> Bits 7..4 (0xF0): RESERVED   (Must be strictly 0b0000)
```

* **Bits 7..4 (`0xF0`): RESERVED.** Must be strictly `0b0000`. Any non-zero bit pattern triggers `StvnCorruptedBitPatternException`.
* **Bit 3 (`0x08`): HAS_DOMAIN.** If `1`, `#domain` length and UTF-8 string follow `#name`. If `0`, consumes 0 bytes.
* **Bit 2 (`0x04`): HAS_NAME.** If `1`, `#name` length and UTF-8 string follow Byte 5. If `0`, consumes 0 bytes.
* **Bits 1..0 (`0x03`): KIND.** Maps to the 2-bit `StvnDocumentKind` enumeration (`0b00` = `#BODY`, `0b01` = `#DEFS`, `0b10` = `#BODY_INCLUDE`, `0b11` = `#DEFS_INCLUDE`). Under the Hermetic Binary Invariant (§ 1.2), binary wire frames (`.stvn_b` and `.stvn_bd`) are strictly hermetic (`0b00` = `#BODY` for `.stvn_b`, `0b01` = `#DEFS` for `.stvn_bd`). Bit patterns `0b10` (`#BODY_INCLUDE`) and `0b11` (`#DEFS_INCLUDE`) are prohibited in binary headers: encoders MUST reject modular kinds with `StvnSerializationException`, and compilers MUST emit fatal diagnostic `E031` (`ERR_DOCUMENT_KIND_MISMATCH`) pinned strictly to Byte 5 `[5, 6)` (`line = 1`, `column = 5`), even when compiling an in-memory `ByteBuffer` without a file path.

#### Identifier Length and Wire Encoding

* Both `#name` and `#domain` strictly adhere to atomic POSIX identifier pattern `^[a-zA-Z0-9_-]{1,64}$`.
* Length prefixes (`name_len: u8`, `domain_len: u8`) are single-byte unsigned integers ($1 \le \text{len} \le 64$).
* Characters are single-byte ASCII.

#### Binary Header Coordinate Spans & `.stvn_bd` Metadata Consistency Invariant

1. **Exact Binary Header Byte-Slice Pinning:** Diagnostics targeting the binary metadata header frame pin strictly to their governing byte slices (`line = 1`, `column = startOffset`): Byte 5 (`[5, 6)`) for `E031` (prohibited modular kind `0b10`/`0b11` or kind/extension conflict), `E032` (malformed filename stem), `E034` (excised legacy extension), and `W002` (`WARN_DOCUMENT_DOMAIN_OMITTED_IN_META` when a two-stem user filename has `HAS_DOMAIN == 0`); `[7, 7 + name_len)` for POSIX-valid `#name` mismatches (`W001`); and `[domain_start, domain_end)` for `#domain` reserved-prefix violations (`E038`) and POSIX-valid, non-reserved declared-`#domain` filename stem warnings (`W001`, `W002` `WARN_DOCUMENT_DOMAIN_OMITTED_IN_FILENAME`, suppressed whenever `E038` fires).
2. **`.stvn_bd` Dual-Header Structural Equality (`E031`):** Every `.stvn_bd` binary definitions frame (`KIND = 0b01` `#DEFS`) embeds a complete UTF-8 STVN definitions document that MUST declare an explicit `:meta` block whose semantic identity `(#name, #domain, #kind)` equals the outer Byte 5+ `StvnDocumentMeta`. If the embedded definitions payload omits `:meta` or declares an inner `:meta` block that contradicts Byte 5, the compiler emits fatal diagnostic `ERR_DOCUMENT_KIND_MISMATCH` (`E031`) pinned to the inner root `{` (when omitted) or the inner `:meta { ... }` span (when mismatched).
3. **Full Inner `DiagnosticBag` Preservation:** Compiling a `.stvn_bd` frame MUST preserve all accumulated inner syntactic, semantic, and warning diagnostics (`E001`–`E040`, `W001`–`W003`) at their exact inner character coordinates `[startOffset, endOffset)` and `(line, column)`, without collapsing inner schema errors into a coarse `[0, byteLength)` `MALFORMED_PAYLOAD` (`E028`) diagnostic.
4. **Hermetic `.stvn_bd` Embedded Payload Enforcement (`E005` / `E035`):** Every embedded `.stvn_bd` definitions payload is lowered strictly as a flat hermetic `#DEFS` unit regardless of whether a physical `docPath` is supplied. Any `:include` directive inside an embedded `.stvn_bd` definitions payload emits fatal diagnostic `ERR_INCLUDES_PROHIBITED_IN_FLAT_DOCUMENT` (`E005`) pinned strictly to the `:include` directive span without cascading errors onto valid sibling definitions, and any `:use` directive targeting a package outside local `:defs` and the standard prelude emits `ERR_UNRESOLVED_PACKAGE_IN_HERMETIC_DOCUMENT` (`E035`) pinned to the `useTarget` span.

### 10.1 Control Byte Bitwise Architecture (Byte 4)

Byte 4 separates CRC-32C trailer presence (`HAS_TRAILER_CRC32C`), wire layout framing (`BinaryEncodingStrategy`), and schema authentication (`SchemaIdentityStrategy`):

```
 7   6   5   4   3   2   1   0
+---+---+---+---+---+---+---+---+
| T |   STRAT   |    SCHEMA     |
+---+---+---+---+---+---+---+---+
  |       |             |
  |       |             +--> Bits 3..0 (0x0F): SchemaIdentityStrategy (0x0..0xF)
  |       +----------------> Bits 6..4 (0x70): BinaryEncodingStrategy (0x0..0x7)
  +------------------------> Bit 7     (0x80): HAS_TRAILER_CRC32C flag (1 = Present, 0 = Absent)
```

**Specification Governance Note (Optional Flag vs. Ingress Policy):**

- At the binary container specification level, CRC-32C trailer framing is optional (`Bit 7 = 0` indicates trailer absence).
- Individual application profiles or ingestion boundaries (such as `stvnadore-repository` CAS publication or high-assurance zero-trust transport channels) MAY enforce `Bit 7 = 1` as a mandatory ingress requirement, but decoders conforming to STVN 2.0.0 MUST cleanly support both trailer-framed (`Bit 7 = 1`) and trailerless (`Bit 7 = 0`) binary streams.

#### Bitwise Operations

* **Packing Formula:**
  ```java
  int trailerBit = hasTrailerCrc32c ? 0x80 : 0x00;
  int encodingBits = (encodingStrategy.code() & 0x07) << 4;
  int identityBits = identityStrategy.code() & 0x0F;
  byte controlByte = (byte) (trailerBit | encodingBits | identityBits);
  ```

* **Unpacking Formula (Bitwise Extraction):**
  ```java
  boolean hasTrailer = (controlByte & (byte) 0x80) != 0;
  int encodingCode = (controlByte & 0x70) >>> 4;
  int identityCode = controlByte & 0x0F;
  ```

### 10.2 Bits 6..4: `BinaryEncodingStrategy` Taxonomy

| Code            | Strategy Constant      | Description & Framing Invariant                                       | Verification & Exception                                                                                           |
|:----------------|:-----------------------|:----------------------------------------------------------------------|:-------------------------------------------------------------------------------------------------------------------|
| **`0x0`**       | `ZERO_COPY_POST_ORDER` | Canonical indexed post-order DAG binary layout.                       | Supported default.                                                                                                 |
| **`0x1`–`0x6`** | *Reserved*             | Reserved for future framing, dictionary compression, or block codecs. | Decoder immediately throws `UnsupportedEncodingStrategyException`.                                                 |
| **`0x7`**       | *Extension Sentinel*   | Reserved sentinel indicating multi-byte header extension.             | Decoder throws `UnsupportedEncodingStrategyException("Strategy 0x7 is reserved for multi-byte header extension")`. |

### 10.3 Lower Nibble: `SchemaIdentityStrategy` Taxonomy (Bits 3..0)

| Code            | Strategy Identifier    | Payload Structure          | Governance & Verification Semantics                                                                                 |
|:----------------|:-----------------------|:---------------------------|:--------------------------------------------------------------------------------------------------------------------|
| **`0x0`**       | `UniversalDefault`     | None (0 B)                 | Resolves against the universal default schema context.                                                              |
| **`0x1`**       | `UuidV8Hash`           | None (0 B)                 | Out-of-band schema resolution referencing a local 128-bit UUIDv8.                                                   |
| **`0x2`**       | `Sha256Hash`           | None (0 B)                 | Out-of-band schema resolution referencing a local 256-bit SHA-256.                                                  |
| **`0x3`**       | `AsciiStringKey`       | 2B short len + ASCII bytes | Matches schema by repository ASCII key.                                                                             |
| **`0x4`**       | `UnicodeStringKey`     | 2B short len + UTF-8 bytes | Matches schema by repository UTF-8 key.                                                                             |
| **`0x5`**       | `UniversalVersion`     | 4B int version             | Matches schema via global sequential integer version.                                                               |
| **`0x6`**       | `ExplicitUuid`         | 16B UUID value             | Zero-Trust: Decoded UUID must match `hashSchema(schema)`.                                                           |
| **`0x7`**       | `ExplicitSha256`       | 32B SHA-256 digest         | Zero-Trust: Decoded digest must match `computeSha256(schema)`. Tampering throws `PoisonedRegistryPayloadException`. |
| **`0x8`**       | `SelfDescribingSchema` | 4B int len + UTF-8 string  | Ephemeral Sandbox: Compiles inline `.stvn_d` schema in JVM memory.                                                  |
| **`0x9`–`0xF`** | *Unmapped*             | Undefined                  | Decoder immediately throws `StvnSerializationException`.                                                            |

### 10.4 Header Decoding & Strategy Dispatch Pipeline

Live Link: [Header Decoding & Strategy Dispatch Pipeline](https://mermaid.live/view#pako:eNqtWO1u2zgWfZW7KrpwMHIqf8gfAtJFbCtT7zYTI84H2qgIWOra5oYmDZJ27MkU2IfYJ9wnWZCSbNnNeNDZzZ9YMHnuveceHl75xaMyRS_yJlw-0xlRBm4GiUoEAMDYEGUqD4nnPkRwjSSF3nIyQQUjqZlhUkCQeF9OoFp9D5dkymh_hvTpJfG-umWnUzRDYSrBCZydQbAOG2EzbDXjvyXetyLKbptF-S3xfpGJ9xvEa_fFQ-LdzJR8hiHnOCX8XE2XcxQmXlNcuAQqbh183RjUMGd6TgydnSTel98N8Am1jWDL6W0MNh8SLyttYxCaEVApjJLcPZ7BrpJKswy73e6KHy84Mw-JF6-NItRALWpETegxM2HIU_jPv_4NM6L7isIZVMoB_grBuhOcwF_OIPABBR0bRQxON4cL379_D80Ttz5o-8DS0sJDwOCilKhLzSUZCzpgemEJekm8HhNEbWJBZcrEtEA7nSg578sUK6VcTkr9KoHkfAbr2ulpsG5D5Ro1qhWm8A7itUGhmRQnWTdjsevlrdDLxUIqg-lh-G1fSwW8FjGAyuf4-uqxfzX69Di6Gt88Xl0P4ussmKB3hLP0IfHcf7hnCqGItA-cLbDkDFMUpkTP-JnZgJUd0WUW3r61NEdwK9gKlSYcBjghS26KBXtwu7Rtfv1e8JB43-_cJdbvBS6nkV3Y2yyI1vALmmepnuAateTLTPq3GqFHnjCtDgVcS2mgzxkKA2M6wzkpy3WUIxKlcUQ2XJLUHu2RkhQxBSOzryD_zp7qvVprTlj1CPpSGFyb6lD8E6nB9HjBNZDK7svqrtVfEm-o4WppqnJS7RGROqEoQXgBDCOF2tbABNwrsligKtuFBTkwilp9q6wLYgiHkjkUoJdMayamJ3skb5FyRxg5pOIIFwVmlbEJQwWV29vh4CFY177YusYfzqv1sPUQrOtfwJ4biMUKuVzgHvNZmD3q96htOGqbEdyopbYBP0uBMDaKiak-Tm8jo7eZ0dsorOw8grqzM71XbyPzqo8o3MqhMKgWCo3zsnMg2p5MNhW2ZmGgkidrN0zNnqc6CAdmUR97edxefklkG-AnqL2axWPPbb1amEYzEwThXD4PhUa6VJgrvST0q4XVG1xwMoVzatgKy5JwOAeacAVmmojXC84oMzC-jwuk12ymDFMIImdUS75CGOOcCMMonHNGdN4gqGj3_1xTxuAdZE97_c-Zuicq491-YGIawTXTTyAncDm8ucyPLIwk01Ls-1S287iIwgP53KGy7ntcPmGmm3Anm-YrDQsL1YSvi-ajtDT8AzcRLAtTi_Kvf4LagW7Covfh_6f14UHnwz_T-PCg7xYkFhOpaHYQqYGf5cr6lKAIlZHClbUoS8YUFfQl5yy_7HZ9D493rBXBZ1Sy6toG1liON6uVNau1a1at9Uq3Wi7qBRo6s0vdBzjVZiUe00JkF4xjZljXOGXaqE0JItvqUO5aL4k3kKhhIJ-FrQC3GB-InsGly_ADkhSVK6HcnLvWQWta29bcoWITRolrccmua_VO9SszO0LhnbXu72a6LXTRsN8jub1Hcm7Yx3luZzy3dzw3XjPT9o7n9p_nOUO5axc894mQglHC-QbGqBjh7Ncd5xndjXrVTXo57bYRe7S3D2hvb2nPzAXTIpucsdcOxRbljxjuRHC-NFLIuVz-wW3VyZjtHLebTmE3nf_5jurkV1Tnx26oTn5BuZptFn0pVqiyHHp2VroVzL44wUdmUBEOld3QwJnAQgd7duDAHO7PS6LSzsvOYi5xLtXGTkDaKMKEiWCoi6Zn_sM3EC9mOLfhyt3OsLYdh3cwsLfKvWIG4dwYnC9MJgNbSI9L-gRu6NMa3kEmi7H1XmY2r7rjXoBPaHf9_e6ySPlK8M1ReXTtq8GFHZTndpYrpiljq03xuF6yvVn2bsVWyGOzEsXxcCZS8pChWLmhPqdvG882rNyQt29hbDbc3uExR_tSuZUv5UTrAU4At7ATxnn0ZjKhlFJfGyWfMHpDaRAEQf5YfWapmUX1xdqnkksVvQnc33egekkd_Rlk2sQ0JVvIeoe0m-GPQj5nI8U2y0mDplvIyYTWgvaPQBZv3757b_Nz9n07avt2tvLjdejH65Yfr9t-vO7seNqHKauiKHt_RT7a5Pl7vjdVLPUio5boe3NUc2IfvRe7J_GMPQCJF0HiKUyX66orIfES8c3zvQURn6WcF7uVXE5nXjQhXKPvLRcpMThgZKrIbgmKFFVfLoXxotAheNGLt_aieqN52ug2G7Vut9XudsN62_c2XtRsnbZrYb3VaNQanbDbaLa--d6vLmhw2mk3u91ut90Na0E3CDq-hykzUl1mP7G4X1q-_RdJiJ-p)

TinyURL Link: [Header Decoding & Strategy Dispatch Pipeline](https://tinyurl.com/2f6bs7dx)

```mermaid
flowchart TD
    Start(["Start: Read Buffer Position 0"]) --> MagicCheck{"buffer.getInt(0) == 0x5354564E?"}
    MagicCheck -->|"No"| ExMagic["Throw IllegalArgumentException (Magic bytes mismatch)"]
    MagicCheck -->|"Yes"| ReadByte4["Read Byte 4: controlByte = buffer.get(4)"]
    ReadByte4 --> Split["Extract 1:3:4 Bitfield — hasCrc = (controlByte & 0x80) != 0, encStrategy = (controlByte >>> 4) & 0x07, idStrategy = controlByte & 0x0F"]
    Split --> EncDispatch{"BinaryEncodingStrategy.fromCode(encStrategy)"}
    EncDispatch -->|"0x1..0x7 (Reserved / Extension)"| ExEnc["Throw UnsupportedEncodingStrategyException"]
    EncDispatch -->|"0x0 (ZERO_COPY_POST_ORDER)"| EncValid["Valid Wire Encoding"]
    EncValid --> IdentDispatch{"Switch (idStrategy)"}
    %% 0x0: Universal Default
    IdentDispatch -->|"0x0"| CB0["Universal Default"]
    CB0 --> P0["Bypass Network Resolution (Use Baked-In Root Client Schema)"]
    P0 --> ParsePayload(["Proceed to Parse Payload"])
    %% 0x1 & 0x2: Context-Injected
    IdentDispatch -->|"0x1 or 0x2"| CB12{"Is Out-of-Band External Context Present in Wrapper?"}
    CB12 -->|"No"| Ex12["Throw Fatal Exception (Context Missing)"]
    CB12 -->|"Yes"| P12["Extract Injected Identifier (UUID[0x1] or SHA-256[0x2] from Envelope)"]
    P12 --> ParsePayload
    %% 0x3 & 0x4: Trusted Zone Strings
    IdentDispatch -->|"0x3 or 0x4"| CB34["ReadA: 2 Bytes"]
    CB34 --> Len34["Interpret ReadA as Unsigned Int (Payload Length)"]
    Len34 --> CB34_B["ReadB: Read Length + 1 Bytes"]
    CB34_B --> Opt34{"Is allowInsecureNetworkResolution Opt-In Flag Active?"}
    Opt34 -->|"No"| Ex34["Throw Explicit SWE Opt-In Exception"]
    Opt34 -->|"Yes"| P34["Resolve Semantic Alias String (stringAscii / string)"]
    P34 --> Warn34["Warning: Risk of MITM Schema Poisoning"]
    Warn34 --> ParsePayload
    %% 0x5: Trusted Zone Version
    IdentDispatch -->|"0x5"| CB5["ReadA: 4 Bytes"]
    CB5 --> Len5["Interpret ReadA as Long (Key: universal: ReadA + 1)"]
    Len5 --> Opt5{"Is allowInsecureNetworkResolution Opt-In Flag Active?"}
    Opt5 -->|"No"| Ex5["Throw Explicit SWE Opt-In Exception"]
    Opt5 -->|"Yes"| P5["Enforce Strict Governance (Prevent Integer Collision)"]
    P5 --> ParsePayload
    %% 0x6: Zero-Trust UUID
    IdentDispatch -->|"0x6"| CB6["ReadA: 16 Bytes"]
    CB6 --> Fetch6["Fetch .stvn_d Schema File from Registry"]
    Fetch6 --> V6{"Does Downloaded Schema Hash Match Header UUID?"}
    V6 -->|"No"| Ex6["Throw Verification Exception (128-bit Collision / Mismatch)"]
    V6 -->|"Yes"| ParsePayload
    %% 0x7: Zero-Trust SHA-256
    IdentDispatch -->|"0x7"| CB7["ReadA: 32 Bytes"]
    CB7 --> Fetch7["Fetch .stvn_d Schema File from Registry"]
    Fetch7 --> V7{"Does Canonically Serialized Schema Match 32-Byte Header Hash?"}
    V7 -->|"No"| Ex7["Throw PoisonedRegistryPayloadException"]
    V7 -->|"Yes"| ParsePayload
    %% 0x8: Autonomous
    IdentDispatch -->|"0x8"| CB8["ReadA: 4 Bytes"]
    CB8 --> Len8["Interpret ReadA as Unsigned Int (Payload Length)"]
    Len8 --> CB8_B["ReadB: Read Length + 1 Bytes"]
    CB8_B --> Parse8["Convert ReadB to Unicode Literal (Extract Inline .stvn_d)"]
    Parse8 --> Guard8{"Enforce Memory Constraint: Is Schema Strictly Ephemeral?"}
    Guard8 -->|"No / Disk Write Attempt"| Ex8["Block Process / Throw Security Exception"]
    Guard8 -->|"Yes / JVM Memory Only"| ParsePayload
    %% 0x9..0xF: Unmapped Identity Code
    IdentDispatch -->|"0x9..0xF"| ExIdent["Throw StvnSerializationException (Invalid Schema Identity code)"]
    %% Styling Elements
    classDef exception fill:#ffcccc,stroke:#cc0000,stroke-width:2px,color:#000000
    classDef success fill:#d4edda,stroke:#28a745,stroke-width:2px,color:#000000
    classDef warning fill:#fff3cd,stroke:#ffc107,stroke-width:2px,color:#000000
    class ExMagic,ExEnc,ExIdent,Ex12,Ex34,Ex5,Ex6,Ex7,Ex8 exception
    class ParsePayload success
    class Warn34 warning
```

### 10.5 Tripartite Temporal Wire Encoding & Memory Layouts

STVN binary encoding (`.stvn_b`) utilizes deterministic, fixed-width, zero-copy, little-endian memory layouts for temporal primitives:

```
+===================================================================================================+
|                                    BINARY MEMORY LAYOUT SPEC                                      |
+===================================================================================================+

1. { #offset } :DateTime (12 Bytes Total)
   +---------------------------------------+---------------------------------------+
   |   epoch_utc_nanos: i64 (8 Bytes)      |     offset_seconds: i32 (4 Bytes)     |
   +---------------------------------------+---------------------------------------+
   • epoch_utc_nanos: Signed 64-bit int representing nanoseconds since 1970-01-01T00:00:00Z.
   • offset_seconds: Signed 32-bit int representing UTC offset in seconds (e.g., -18000 for -05:00).

2. { #zoned } :DateTime (10 Bytes Total)
   +---------------------------------------+---------------------------------------+
   |     local_nanos: i64 (8 Bytes)        |     zone_dict_id: u16 (2 Bytes)       |
   +---------------------------------------+---------------------------------------+
   • local_nanos: Signed 64-bit int representing local wall-clock time in nanoseconds since epoch.
   • zone_dict_id: Unsigned 16-bit index referencing the Header IANA Zone Dictionary Pool.

3. { #audited } :DateTime (14 Bytes Total)
   +-----------------------------------+-------------------+-------------------+
   |    local_nanos: i64 (8 Bytes)     | offset_s: i32 (4B)| zone_dict_id: u16 |
   +-----------------------------------+-------------------+-------------------+
   • local_nanos: Signed 64-bit int representing local wall-clock time in nanoseconds.
   • offset_seconds: Signed 32-bit int representing recorded historical UTC offset.
   • zone_dict_id: Unsigned 16-bit index referencing the Header IANA Zone Dictionary Pool.

4. { #s | #ms | #us } :TimeEpoch (8 Bytes Total) / { #ns } :TimeEpoch (16 Bytes Total)
   +-------------------------------------------------------------------------------+
   |                             epoch_ticks: i64 / i128                           |
   +-------------------------------------------------------------------------------+
+===================================================================================================+
```

#### Header IANA Zone Dictionary Pool

To prevent redundant string allocation on the wire:

1. All unique IANA zone identifiers (e.g. `"America/Chicago"`, `"Europe/London"`) in a document are deduplicated into a contiguous UTF-8 dictionary table located in the `.stvn_b` header segment.
2. Inlined temporal payloads store an unsigned 16-bit dictionary index (`zone_dict_id: u16`), supporting up to 65,536 distinct time zones per binary document.
3. Decoders unpack `zone_dict_id` via $O (1)$ table lookup into native JSR-310 `ZoneId` instances without string reallocation.

### 10.6 Finite & Unsigned-Zero Floating-Point Wire Verification

All STVN binary encoders (`StvnBinaryEncoder`), full-IR decoders (`StvnBinaryDecoder`), and zero-copy flyweight readers (`StvnTupleReader`, `StvnSeqReader`, `StvnMapReader`) enforce strict fail-closed IEEE-754 bit-pattern verification:

1. **32-Bit Inline `:Float` (`{ #size 32 } :Float`, 4 Bytes Little-Endian):** Encoders and decoders reject IEEE-754 negative zero (`0x8000_0000`) and all non-finite exponent `0xFF` bit patterns (`NaN` `0x7F80_0001`..`0x7FFF_FFFF` / `0xFF80_0001`..`0xFFFF_FFFF`, `+Infinity` `0x7F80_0000`, `-Infinity` `0xFF80_0000`) fail-closed with `StvnCorruptedBitPatternException`. Canonical zero is uniquely `0x0000_0000`.
2. **64-Bit Inline `:Float` (`:Float`, 8 Bytes Little-Endian):** Encoders and decoders reject IEEE-754 negative zero (`0x8000_0000_0000_0000L`) and all non-finite exponent `0x7FF` bit patterns (`NaN`, `+Infinity` `0x7FF0_0000_0000_0000L`, `-Infinity` `0xFFF0_0000_0000_0000L`) fail-closed with `StvnCorruptedBitPatternException`. Canonical zero is uniquely `0x0000_0000_0000_0000L`.
3. **Outlined `{ #exact } :Float` UTF-8 Payloads:** Decoders and `getFloatExact(int)` reject leading-minus zero strings (`"-0.0"`, `"-0.00"`, `"-0"`, `"-0.0e0"`), non-finite strings (`"NaN"`, `"+Infinity"`, `"-Infinity"`), and malformed non-decimal UTF-8 frames fail-closed with `StvnCorruptedBitPatternException` (never coercing `-0.0` to `+0.0` and never leaking raw `NumberFormatException`), and validate decoded values against active `FloatSchema` `#maxSize` and interval bounds (`MalformedPayloadException`).

---

## 11. Standard Library Prelude

### 11.1 Canonical Prelude Definitions

The runtime environment pre-registers the canonical prelude across four reserved packages (`47` nominal types and `8` regex constants total): `:org/stvnadore/prelude`, `:org/stvnadore/prelude/meta`, `:org/stvnadore/prelude/ieee754`, and `:org/stvnadore/prelude/ieee754/bits`:

> **Note on Authored `[REGEX]` Fence Tags in Prelude Source:** The canonical Prelude source file (`prelude.stvn_core.stvn_d`) uses authored `[REGEX]` fence tags on its four backslash-bearing patterns (preserved verbatim by Operation 1 `StvnSourceFormatter`). When Prelude schemas or constants are projected from Pure-IR by Operation 2 (`AstPrettyPrinter`, `AstCompactPrinter`, or `CanonicalStvnWriter`), those fenced patterns emit universal `[RAW]`.

```stvn
{
  :meta {
    #name "prelude"
    #domain "stvn_core"
    #kind #DEFS
  }
  //File:        prelude.stvn_core.stvn_d
  //Description: Made available implicitly in every .stvn* file
  //Version:     2.1.0
  //Date:        2026.12.29
  :defs {
    :package :org/stvnadore/prelude {
      #UUID_LOWER_CASE_REGEX :String "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$"
      #UUID_MIXED_CASE_REGEX :String "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
      :UuidLowerCase { #minSize 36 #maxSize 36 #regex #UUID_LOWER_CASE_REGEX } :String
      :UuidMixedCase { #minSize 36 #maxSize 36 #regex #UUID_MIXED_CASE_REGEX } :String

      :Ulid { #minSize 26 #maxSize 26 #regex "^[0-7][0-9A-HJKMNP-TV-Z]{25}$" } :String

      #SHA256_LOWER_CASE_REGEX :String "^[0-9a-f]{64}$"
      #SHA256_MIXED_CASE_REGEX :String "^[0-9a-fA-F]{64}$"
      :Sha256LowerCase { #minSize 64 #maxSize 64 #regex #SHA256_LOWER_CASE_REGEX } :String
      :Sha256MixedCase { #minSize 64 #maxSize 64 #regex #SHA256_MIXED_CASE_REGEX } :String

      :SemVer {
        #minSize 5
        #maxSize 128
        #regex """[REGEX]
          ^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)(?:-((?:0|[1-9][0-9]*|[0-9]*[a-zA-Z-][0-9a-zA-Z-]*)(?:\.(?:0|[1-9][0-9]*|[0-9]*[a-zA-Z-][0-9a-zA-Z-]*))*))?(?:\+([0-9a-zA-Z-]+(?:\.[0-9a-zA-Z-]+)*))?$[REGEX]"""
      } :String

      #EMAIL_LOWER_CASE_REGEX :String """[REGEX]
        ^[a-z0-9._%+-]+@[a-z0-9.-]+\.[a-z]{2,}$[REGEX]"""
      #EMAIL_MIXED_CASE_REGEX :String """[REGEX]
        ^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$[REGEX]"""
      :EmailLowerCase { #minSize 3 #maxSize 254 #regex #EMAIL_LOWER_CASE_REGEX } :String
      :EmailMixedCase { #minSize 3 #maxSize 254 #regex #EMAIL_MIXED_CASE_REGEX } :String

      :IPv4 {
        #minSize 7
        #maxSize 15
        #regex """[REGEX]
          ^((25[0-5]|(2[0-4]|1[0-9]|[1-9]|)[0-9])\.?\b){4}$[REGEX]"""
      } :String
      :Port { #unsigned #size 16 #minIncl 1 } :Int

      :Percentage { #minIncl 0.0 #maxIncl 100.0 } :Float
      :Probability { #minIncl 0.0 #maxIncl 1.0 } :Float
      :Currency { #exact } :Float
      :Latitude { #minIncl -90.0 #maxIncl 90.0 } :Float
      :Longitude { #minIncl -180.0 #maxIncl 180.0 } :Float

      #POSIX_ID_REGEX :String "^[a-zA-Z0-9_-]+$"
      :PosixId { #minSize 1 #maxSize 255 #regex #POSIX_ID_REGEX } :String
      #POLYGLOT_CODE_ID_REGEX :String "^[a-zA-Z_][a-zA-Z0-9_]*$"
      :PolyglotCodeId { #minSize 1 #maxSize 128 #regex #POLYGLOT_CODE_ID_REGEX } :String
    }

    :package :org/stvnadore/prelude/meta {
      :use [ :org/stvnadore/prelude { #strip } ]

      :StvnPosixId64 { #minSize 1 #maxSize 64 #regex #POSIX_ID_REGEX } :String
      :StvnDocumentKind :Enum[#BODY #DEFS #BODY_INCLUDE #DEFS_INCLUDE]
      :StvnDocumentMeta :Tuple(:Option(:StvnPosixId64) :Option(:StvnPosixId64) :StvnDocumentKind)
      :StvnCatalogMeta :Tuple(:StvnPosixId64 :StvnPosixId64 :StvnDocumentKind)
    }

    :package :org/stvnadore/prelude/ieee754 {
      :FiniteFloat32 { #size 32 } :Float
      :FiniteFloat64 :Float

      :Ieee754Alt          :Enum[#NEGATIVE_INFINITY #NEGATIVE_ZERO #POSITIVE_INFINITY #NAN]
      :Ieee754NonFiniteAlt { #filterExcl [#NEGATIVE_ZERO] } :Ieee754Alt
      :JsonRfc8259Alt      { #filterIncl [#NEGATIVE_ZERO] } :Ieee754Alt

      :Ieee754Float32          { #comparable #FALSE } :Union(:FiniteFloat32 :Ieee754Alt)
      :Ieee754Float64          { #comparable #FALSE } :Union(:FiniteFloat64 :Ieee754Alt)
      :Ieee754NonFiniteFloat32 { #comparable #FALSE } :Union(:FiniteFloat32 :Ieee754NonFiniteAlt)
      :Ieee754NonFiniteFloat64 { #comparable #FALSE } :Union(:FiniteFloat64 :Ieee754NonFiniteAlt)
      :JsonRfc8259Float32      { #comparable #FALSE } :Union(:FiniteFloat32 :JsonRfc8259Alt)
      :JsonRfc8259Float64      { #comparable #FALSE } :Union(:FiniteFloat64 :JsonRfc8259Alt)
    }

    :package :org/stvnadore/prelude/ieee754/bits {
      :use [ :org/stvnadore/prelude/ieee754 { #strip } ]

      :Ieee754Sign      :Enum[#POSITIVE #NEGATIVE]
      :Ieee754NanKind   :Enum[#QUIET_NAN #SIGNALING_NAN]
      :QuietNanTag      { #filterIncl [#QUIET_NAN] } :Ieee754NanKind
      :SignalingNanTag  { #filterIncl [#SIGNALING_NAN] } :Ieee754NanKind
      :Ieee754NonNanAlt { #filterExcl [#NAN] } :Ieee754Alt

      :QuietNanPayload32     { #unsigned #size 22 } :Int
      :SignalingNanPayload32 { #unsigned #size 22 #minIncl 1 } :Int
      :QuietNan32            :Tuple(:QuietNanTag :Ieee754Sign :QuietNanPayload32)
      :SignalingNan32        :Tuple(:SignalingNanTag :Ieee754Sign :SignalingNanPayload32)
      :Ieee754BitExact32     { #comparable #FALSE } :Union(:FiniteFloat32 :Ieee754NonNanAlt :QuietNan32 :SignalingNan32)

      :QuietNanPayload64     { #unsigned #size 51 } :Int
      :SignalingNanPayload64 { #unsigned #size 51 #minIncl 1 } :Int
      :QuietNan64            :Tuple(:QuietNanTag :Ieee754Sign :QuietNanPayload64)
      :SignalingNan64        :Tuple(:SignalingNanTag :Ieee754Sign :SignalingNanPayload64)
      :Ieee754BitExact64     { #comparable #FALSE } :Union(:FiniteFloat64 :Ieee754NonNanAlt :QuietNan64 :SignalingNan64)
    }
  }
}
```

### 11.2 Prelude Ingestion & Alias Discipline

Prelude symbols reside across `:org/stvnadore/prelude`, `:org/stvnadore/prelude/meta`, `:org/stvnadore/prelude/ieee754`, and `:org/stvnadore/prelude/ieee754/bits`, and are implicitly available by fully qualified identifier in every `.stvn*` compilation unit. Bare unqualified type references (such as `:Port` or `:JsonRfc8259Float64`) trigger `ERR_UNKNOWN_TYPE` (`E030`) unless explicitly projected via `:use` (`{ #strip }` or `{ :Orig :Local }`) or rebranded in `:defs`. All `47` Prelude nominal types have pairwise disjoint short names, so importing all four Prelude packages simultaneously with `{ #strip }` produces zero `E006` (`ERR_NAMESPACE_COLLISION`) diagnostics, while direct-package `:use` isolation (§ 3.9 Invariant 7) guarantees that importing a parent Prelude package never leaks symbols from child sub-packages.

### 11.3 Two-Tier IEEE-754 & RFC 8259 JSON Interchange Profiles

While core `:Float` enforces the Universal Unsigned Zero & Finite Numeric Totality Invariant (§ 5.1.3, § 7.1 Item 9), external serialization protocols and hardware telemetry formats require explicit algebraic representations of IEEE-754 special states. The two IEEE-754 Prelude sub-packages partition these requirements into four orthogonal profiles without relaxing lexical `-0.0` rejection (`E009`):

| Profile (`32` / `64`) | Package | Permitted Out-of-Band States | Primary Interchange Target | Default Traits (`#equatable` / `#comparable`) |
|:---|:---|:---|:---|:---|
| `:JsonRfc8259Float32` / `:JsonRfc8259Float64` | `:org/stvnadore/prelude/ieee754` | `#NEGATIVE_ZERO` only (`#NAN`, `#POSITIVE_INFINITY`, `#NEGATIVE_INFINITY` rejected with `E012`) | Strict RFC 8259 JSON number tokens (preserving `-0.0` vs. `0.0`) | `#FALSE` / `#FALSE` |
| `:Ieee754NonFiniteFloat32` / `:Ieee754NonFiniteFloat64` | `:org/stvnadore/prelude/ieee754` | `#NEGATIVE_INFINITY`, `#POSITIVE_INFINITY`, `#NAN` (`#NEGATIVE_ZERO` rejected with `E012`) | Canonical unsigned-zero mathematics with explicit overflow and NaN sentinels (SQL ` double precision`, scientific CSV) | `#FALSE` / `#FALSE` |
| `:Ieee754Float32` / `:Ieee754Float64` | `:org/stvnadore/prelude/ieee754` | `#NEGATIVE_INFINITY`, `#NEGATIVE_ZERO`, `#POSITIVE_INFINITY`, `#NAN` (collapsed quiet/signaling NaN) | YAML 1.2, MessagePack, CBOR, Protocol Buffers, and general IEEE-754 interchange | `#FALSE` / `#FALSE` |
| `:Ieee754BitExact32` / `:Ieee754BitExact64` | `:org/stvnadore/prelude/ieee754/bits` | `#NEGATIVE_INFINITY`, `#NEGATIVE_ZERO`, `#POSITIVE_INFINITY`, plus bit-exact `:QuietNan32`/`64` and `:SignalingNan32`/`64` 3-tuples | Lossless $2^{32}$ / $2^{64}$ IEEE-754 bit-pattern preservation (WASM, FPU fault telemetry, debugger dumps) | `#FALSE` / `#FALSE` *(standalone `:QuietNan*` and `:SignalingNan*` tuples derive `#TRUE` / `#TRUE`)* |

**Exact $2^{32}$ and $2^{64}$ IEEE-754 State-Partition Bijections:**

In IEEE-754 `binary32` ($1$ sign bit, $8$ exponent bits, $23$ trailing significand bits), exponent bit patterns `0..254` ($255$ patterns) encode finite numbers (with `0.0` unique and `-0.0` moved to `:Ieee754NonNanAlt`), while exponent `255` (`0xFF`) encodes $\pm\infty$ (mantissa $0$), quiet NaNs (leading mantissa bit $1$, $22$-bit unsigned payload $\in [0, 2^{22})$), and signaling NaNs (leading mantissa bit $0$, $22$-bit unsigned payload $\in [1, 2^{22})$, where `#minIncl 1` makes the all-zero $\pm\infty$ collision state unrepresentable at compile time):

$$|\text{FiniteFloat32}| + |\text{Ieee754NonNanAlt}| + |\text{QuietNan32}| + |\text{SignalingNan32}| = (2 \times 255 \times 2^{23} - 1) + 3 + (2 \times 2^{22}) + 2 \times (2^{22} - 1) = 4{,}278{,}190{,}079 + 3 + 8{,}388{,}608 + 8{,}388{,}606 = 4{,}294{,}967{,}296 = 2^{32}$$

Analogously, in IEEE-754 `binary64` ($1$ sign bit, $11$ exponent bits with $2047$ finite patterns `0..2046`, $52$ trailing significand bits, and $51$-bit NaN payloads):

$$|\text{FiniteFloat64}| + |\text{Ieee754NonNanAlt}| + |\text{QuietNan64}| + |\text{SignalingNan64}| = (2 \times 2047 \times 2^{52} - 1) + 3 + (2 \times 2^{51}) + 2 \times (2^{51} - 1) = 18{,}437{,}736{,}874{,}454{,}810{,}623 + 3 + 4{,}503{,}599{,}627{,}370{,}496 + 4{,}503{,}599{,}627{,}370{,}494 = 18{,}446{,}744{,}073{,}709{,}551{,}616 = 2^{64}$$

```stvn
//File: ieee754_interchange_showcase.stvn
{
  :meta {
    #name "ieee754_interchange_showcase"
    #kind #BODY
  }
  :defs {
    :use [
      :org/stvnadore/prelude/ieee754 { #strip }
      :org/stvnadore/prelude/ieee754/bits { #strip }
    ]

    #STD_TEMP    :FiniteFloat64 20.0
    #CANON_QNAN  :QuietNan64 ( #QUIET_NAN #POSITIVE 0 )

    :JsonNull    :Enum[#NULL]
    :JsonValue   :Union(
      :JsonNull
      :Boolean
      :JsonRfc8259Float64
      :String
      :Seq(:JsonValue)
      :Map(:String :JsonValue)
    )

    :InterchangeEnvelope :Tuple(
      :JsonValue
      :Seq(:Ieee754BitExact64)
      :Set(:QuietNan64)
    )
  }
  :type :InterchangeEnvelope
  :body (
    {
      [ "nullSlot" #NULL ]
      [ "unsignedZero" 0.0 ]
      [ "negativeZero" #NEGATIVE_ZERO ]
      [ "ambientTemp" #STD_TEMP ]
    }
    [
      #STD_TEMP
      #NEGATIVE_INFINITY
      #CANON_QNAN
      ( #SIGNALING_NAN #NEGATIVE 2251799813685247 )
    ]
    [
      #CANON_QNAN
      ( #QUIET_NAN #NEGATIVE 42 )
    ]
  )
}
```

### 11.4 Bundled Repository Control-Plane Schema (`repo_api_v1.stvn_repo.stvn_d`)

Alongside the four Standard Library Prelude packages (`prelude.stvn_core.stvn_d`), compliant STVN `2.1.0` runtimes bundle the immutable repository control-plane schema `repo_api_v1.stvn_repo.stvn_d` (`#domain "stvn_repo"`, `#kind #DEFS`, package `:org/stvnadore/repo/v1`, exposed in Java via `org.stvnadore.core.stdlib.StvnRepoApi`):

1. **Hermetic Control-Plane `:use` Resolution:** Hermetic `#BODY` control-plane payloads (`application/stvn`) and modular test contracts may import `:use [ :org/stvnadore/repo/v1 { #strip } ]` (or selective `{ :Orig :Local }` aliases) with zero filesystem or network I/O. Direct-package `:use` isolation (§ 3.9 Invariant 7) ensures `:org/stvnadore/repo/v1` never leaks transitive `:org/stvnadore/prelude/*` bindings into unqualified scope, and all `36` nominal types in `:org/stvnadore/repo/v1` are pairwise disjoint from all `47` Prelude nominal types (`83` distinct short names).
2. **Pass 4 & Flattener Bundled-Symbol Exclusion:** Like `:org/stvnadore/prelude/*`, `:org/stvnadore/repo/v1/*` definitions are implicit runtime system types and are never inlined into user `:defs` sections during Pass 4 canonicalization (`StvnReachabilityAndCasVerifier`), presentation printing (`AstPrettyPrinter` / `AstCompactPrinter`), or user schema flattening (`StvnSchemaFlattener`). User documents remain barred from declaring `:package :org/stvnadore/*` (`E037`) or `#domain "stvn_*"` (`E038`).
3. **Strategy `0x06` & `0x07` Pre-Built Wire Registry:** `StvnRepoApi.repoApiWireRegistry()` pre-indexes every `:org/stvnadore/repo/v1/*` nominal type (`:ServerHealth`, `:CatalogPage`, `:SchemaDetail`, `:DryRunVerdict`, `:SandboxRebindReceipt`, `:SandboxResetReceipt`, `:RepoErrorEnvelope`, etc.) by Strategy `0x06` UUIDv8 and Strategy `0x07` SHA-256 digest for `O(1)` zero-trust `0x87` (`application/stvn-bin`) decoding (`STVN-SPEC-02` § 4).

---

## 12. Code Generation & Implementation Directives

* **Null-Safety Boundaries (Java):** All generated Java interfaces, records, and classes **must** carry `@org.jspecify.annotations.NullMarked` at package or type boundaries.
* **Variable Type Inference:** In test suites and codec initialization routines, use local variable type inference (`var`) with explicit type specifications placed exclusively on the Right-Hand Side (RHS).
* **Immutability Invariant:** Generated AST nodes, records, and runtime value instances **must be deeply immutable**. Any modification operations must return new structural copies.

---

## Appendix A: Arbitrary Bit-Width Integer Semantics and Codec Layout

This appendix specifies the formal lexer, range verification, and memory containment rules for arbitrary bit-width integer types (e.g., `{ #size 1 } :Int`, `{ #size 7 } :Int`, `{ #unsigned #size 3 } :Int`, `{ #unsigned #size 49 } :Int`).

### A.1 Lexer and Grammar Rules

In STVN Version 2.0.0, arbitrary bit-width integers declare the pure atomic base token `:Int` accompanied by metadata facets `#size` and `#unsigned`.

* **Grammar Formulation:**
  * Signed: `{ #size <n> } :Int`
  * Unsigned: `{ #unsigned #size <n> } :Int`

* **Bit-Width Parameter Constraints:**
  * $n$ **must** be a positive decimal integer where $n \ge 1$.
  * Suffix values of zero (`#size 0`) are **prohibited**.

* **Default Resolution:**
  * Base unadorned token `:Int` concretizes directly to a signed 32-bit integer ($[-2^{31}, 2^{31} - 1]$). Declaring explicit `{ #size 32 }` on signed `:Int` or unsigned `{ #unsigned } :Int` is a redundant tautology triggering warning `W003` (`WARN_REDUNDANT_METADATA_FACET`) and purged during IR normalization.

### A.2 Mathematical Range & Value Invariants

For any declared bit-width $n \ge 1$:

| Type Token Formulation           | Value Range Lower Bound | Value Range Upper Bound |
|:---------------------------------|:------------------------|:------------------------|
| **`{ #size n } :Int`**           | $-2^{n-1}$              | $2^{n-1} - 1$           |
| **`{ #unsigned #size n } :Int`** | $0$                     | $2^n - 1$               |

* **Overflow Validation:** Any literal value assigned to an $n$-bit integer type that exceeds the specified range records diagnostic code `ERR_INTEGER_OVERFLOW` in `DiagnosticBag` and halts compilation before lowering.
* **Negative Values on Unsigned Types:** Supplying a negative literal (e.g., `-1`) to any `{ #unsigned } :Int` type causes a compile-time type error.
* **Universal Unsigned Zero Across All Radices:** Supplying a negative-signed zero integer literal (`-0`, `-0x0`, `-0b0`, `-0o0`, or multi-zero radix equivalents) to **either** signed `{ #size n } :Int` or unsigned `{ #unsigned #size n } :Int` (or any integer metadata facet) is prohibited and emits `E009` (`ERR_INVALID_NUMERIC_LITERAL`) pinned strictly to the literal token.

### A.3 Codec Containment and Memory Layout

Target runtimes that do not natively support arbitrary hardware bit widths allocate the minimum number of contiguous bytes $B$ required to hold $n$ bits:

$$B = \lceil n / 8 \rceil = \lfloor (n + 7) / 8 \rfloor$$

* `{ #size 1 } :Int` and `{ #size 7 } :Int` $\rightarrow$ stored in $1$ byte ($8$ bits).
* `{ #unsigned #size 24 } :Int` $\rightarrow$ stored in $3$ bytes ($24$ bits).
* `{ #unsigned #size 49 } :Int` $\rightarrow$ stored in $7$ bytes ($56$ bits, using lowest $49$ bits).

### A.4 High-Bit Masking and Verification

1. **Unsigned Types (`{ #unsigned #size n } :Int`):** Unused upper bits in the containing byte boundary **must be zero**. Decoders must perform a high-bit mask check:
   $$\text{Mask} = (1 \ll (n \bmod 8)) - 1 \quad (\text{when } n \bmod 8 \ne 0)$$
   If any unused high bit is non-zero, the decoder **must reject** the payload with `StvnCorruptedBitPatternException`.
2. **Signed Types (`{ #size n } :Int`):** Decoders must sign-extend from bit position $n-1$ to the target platform word container.

### A.5 Negative Test Cases

```stvn
// INVALID: { #unsigned #size 1 } :Int accepts only 0 or 1.
  :BadBit { #unsigned #size 1 } :Int
  // Value: 2 -> Fatal: StvnIntegerOverflowException (Value 2 exceeds max of 1)

  // INVALID: { #size 1 } :Int accepts only -1 or 0.
  :BadSign { #size 1 } :Int
  // Value: 1 -> Fatal: StvnIntegerOverflowException (Value 1 exceeds max of 0)

  // INVALID: Negative literal on Unsigned type.
  :BadUnsigned { #unsigned #size 49 } :Int
// Value: -42 -> Fatal: Type mismatch (Negative literal assigned to unsigned integer)
```

---

## Appendix B: Exhaustive Grammar & AST Feature Catalogue

This appendix provides fully parseable STVN documents demonstrating every keyword, scalar bit-width, algebraic structure, collection variant, temporal type, prelude alias, and short/long form in the language under Version 2.0.0.

---

### B.1 Canonical (Long-Form) Primitive & Scalar Types

```stvn
{
  // canonical_scalars.stvn
  :defs {
    // Arbitrary bit-width signed integers
    :IntBit1 { #size 1 } :Int
    :IntBit7 { #size 7 } :Int
    :IntBit24 { #size 24 } :Int
    :IntBit64 { #size 64 } :Int
    :IntBit128 { #size 128 } :Int
    :DefaultSigned :Int

    // Arbitrary bit-width unsigned integers
    :UintBit1 { #unsigned #size 1 } :Int
    :UintBit3 { #unsigned #size 3 } :Int
    :UintBit49 { #unsigned #size 49 } :Int
    :UintBit64 { #unsigned #size 64 } :Int
    :UintBit128 { #unsigned #size 128 } :Int
    :DefaultUnsigned { #unsigned } :Int

    // Floating-point and exact numbers
    :DefaultFloat :Float
    :SingleFloat { #size 32 } :Float
    :DoubleFloat :Float
    :FinancialValue { #exact } :Float

    // Strings and size bounds
    :UnboundedText :String
    :BoundedText { #maxSize 64 } :String
    :MandatoryText { #minSize 1 #maxSize 128 } :String
    :ExactKeyText { #minSize 16 #maxSize 16 } :String

    // Booleans and Enumerations
    :FlagState :Boolean
    :ServerState :Enum[#INITIALIZING #ACTIVE #DEGRADED #OFFLINE]
  }

  :type :Tuple(
    :IntBit1
    :IntBit7
    :IntBit24
    :IntBit64
    :IntBit128
    :DefaultSigned
    :UintBit1
    :UintBit3
    :UintBit49
    :UintBit64
    :UintBit128
    :DefaultUnsigned
    :DefaultFloat
    :SingleFloat
    :DoubleFloat
    :FinancialValue
    :UnboundedText
    :BoundedText
    :MandatoryText
    :ExactKeyText
    :FlagState
    :FlagState
    :ServerState
  )

  :body (
    // Signed integers
    0
    -64
    -8388600
    -9223372036854775808
    -170141183460469231731687303715884105728
    -2147483648

    // Unsigned integers
    1
    7
    500000000000000
    18446744073709551615
    340282366920938463463374607431768211455
    4294967295

    // Floating-point and exact numbers
    3.141592653589793
    1.5
    -0.00000001
    12450.75

    // Strings
    "Standard text without manual character limits"
    "Text bounded to maximum 64 characters"
    "Text requiring at least 1 character and at most 128"
    "1234567890abcdef"

    // Booleans (Long-Form) and Enum constants
    #TRUE
    #FALSE
    #ACTIVE
  )
}
```

---

### B.2 Compressed (Short-Form) Primitive & Literal Showcase

```stvn
{
  // compressed_scalars.stvn
  :defs {
    :BoolFlag :Boolean
    :OptVal :Option(:String)
    :ChoiceVal :Either(:Int :String)
  }

  :type :Tuple(
    :BoolFlag
    :BoolFlag
    :OptVal
    :OptVal
    :ChoiceVal
    :ChoiceVal
  )

  :body (
    #T                     // Short-form boolean true (#TRUE)
    #F                     // Short-form boolean false (#FALSE)
    #S "Payload"           // Short-form option some (#Some)
    #N                     // Short-form option none (#None)
    #L -100                // Short-form either left (#Left)
    #R "Success"           // Short-form either right (#Right)
  )
}
```

---

### B.3 Algebraic Sum and Product Types (Long vs. Short & Happy Path)

```stvn
{
  // algebraic_full.stvn
  :defs {
    :OptText :Option(:String)
    :EitherResult :Either(:Int :String)
    :DisjointUnion :Union(:Int :Boolean :Float :String)
    :ProductData :Tuple(:Int :String :Boolean)
  }

  :type :Tuple(
    // Option demonstration
    :OptText     // 1. Long-form explicit #Some
    :OptText     // 2. Short-form explicit #S
    :OptText     // 3. Long-form explicit #None
    :OptText     // 4. Short-form explicit #N
    :OptText     // 5. Implicit #Some (Rule A Happy-Path)

    // Either demonstration
    :EitherResult // 6. Long-form explicit #Left
    :EitherResult // 7. Short-form explicit #L
    :EitherResult // 8. Long-form explicit #Right
    :EitherResult // 9. Short-form explicit #R
    :EitherResult // 10. Implicit #Right (Rule B Happy-Path)

    // Union demonstration
    :DisjointUnion // 11. Explicit branch index 1 (:Int)
    :DisjointUnion // 12. Explicit branch index 2 (:Boolean)
    :DisjointUnion // 13. Explicit branch index 3 (:Float)
    :DisjointUnion // 14. Explicit branch index 4 (:String)
    :DisjointUnion // 15. Implicit branch index 1 (:Int)
    :DisjointUnion // 16. Implicit branch index 2 (:Boolean)
    :DisjointUnion // 17. Implicit branch index 3 (:Float)
    :DisjointUnion // 18. Implicit branch index 4 (:String)

    // Tuple demonstration
    :ProductData // 19. Nested product instance
  )

  :body (
    // Option instances
    #Some "Explicit long option"
    #S "Explicit short option"
    #None
    #N
    "Implicitly wrapped option"  // Inferred as `#Some "..."` via Rule A

    // Either instances
    #Left 404                    // #Left mandatory tag (Rule D)
    #L 500                       // #L mandatory tag (Rule D)
    #Right "Explicit long right"
    #R "Explicit short right"
    "Implicitly wrapped right"   // Inferred as `#Right "..."` via Rule B

    // Union instances (1-based index prefixes)
    #1 1024
    #2 #TRUE
    #3 99.95
    #4 "Union payload text"
    1024                         // Inferred as `#1 1024`  via Rule C
    #TRUE                        // Inferred as `#2 #TRUE` via Rule C
    99.95                        // Inferred as `#3 99.95` via Rule C
    "Union payload text"         // Inferred as `#4 "..."` via Rule C

    // Tuple instance (Enclosed in parentheses)
    (200 "OK" #TRUE)
  )
}
```

---

### B.4 Collection Types (Sequences, Sets, Maps, Invertible Maps)

```stvn
{
  // collections_full.stvn
  :defs {
    // Sequences
    :StandardSeq :Seq(:String)
    :NonEmptySeq { #minSize 1 } :Seq(:Int)

    // Sets
    :StandardSet :Set({ #unsigned } :Int)
    :NonEmptySet { #minSize 1 } :Set(:String)

    // Standard Maps
    :StandardMap :Map(:String :Int)
    :NonEmptyMap { #minSize 1 } :Map(:String :String)

    // Invertible Maps (Dual-Set Invariant: Keys unique AND values unique)
    :BijectiveMap { #invertible } :Map(:String { #unsigned } :Int)
    :BijectiveNeMap { #invertible #minSize 1 } :Map({ #unsigned } :Int :String)
  }

  :type :Tuple(
    :StandardSeq
    :NonEmptySeq
    :StandardSet
    :NonEmptySet
    :StandardMap
    :NonEmptyMap
    :BijectiveMap
    :BijectiveNeMap
  )

  :body (
    // Standard sequence (Square brackets)
    ["Alpha" "Beta" "Gamma"]

    // Non-empty sequence (Requires >= 1 element)
    [100 200 400 800]

    // Standard set (Preserves insertion order, duplicate elements forbidden)
    [10 20 30 40]

    // Non-empty set
    ["UUID-1" "UUID-2"]

    // Standard map (Outer curly braces with bracketed key-value pairs)
    {
      ["HTTP_OK" 200]
      ["HTTP_CREATED" 201]
      ["HTTP_ACCEPTED" 202]
    }

    // Non-empty map
    {
      ["root" "/home/root"]
      ["user" "/home/user"]
    }

    // Invertible map (Both keys and values must be strictly unique)
    {
      ["PORT_WEB" 80]
      ["PORT_SSL" 443]
      ["PORT_SSH" 22]
    }

    // Invertible non-empty map
    {
      [1000 "SystemAccount"]
      [1001 "DeveloperAccount"]
    }
  )
}
```

---

### B.5 Temporal Domain and Standard Library Prelude

```stvn
{
  // prelude_and_temporal.stvn
  :defs {
    // Reference canonical prelude types
    :HostUuid :org/stvnadore/prelude/UuidLowerCase
    :HostUlid :org/stvnadore/prelude/Ulid
    :FileHash :org/stvnadore/prelude/Sha256LowerCase
    :ApiVer :org/stvnadore/prelude/SemVer
    :Contact :org/stvnadore/prelude/EmailLowerCase
    :NetworkIp :org/stvnadore/prelude/IPv4
    :BoundPort :org/stvnadore/prelude/Port
    :CpuLoad :org/stvnadore/prelude/Percentage
    :Chance :org/stvnadore/prelude/Probability
    :Price :org/stvnadore/prelude/Currency
    :GeoLat :org/stvnadore/prelude/Latitude
    :GeoLon :org/stvnadore/prelude/Longitude

    // Consolidated temporal domain types
    :EpochSec { #s } :TimeEpoch
    :EpochMs { #ms } :TimeEpoch
    :EpochNs { #ns } :TimeEpoch
    :InstOffset { #offset } :DateTime
    :CivilZone { #zoned } :DateTime
    :AuditTime { #audited } :DateTime
  }

  :type :Tuple(
    :HostUuid
    :HostUlid
    :FileHash
    :ApiVer
    :Contact
    :NetworkIp
    :BoundPort
    :CpuLoad
    :Chance
    :Price
    :GeoLat
    :GeoLon
    :EpochSec
    :EpochMs
    :EpochNs
    :InstOffset
    :CivilZone
    :AuditTime
  )

  :body (
    // Standard Library Prelude values
    "550e8400-e29b-41d4-a716-446655440000"
    "01ARZ3NDEKTSV4RRFFQ69G5FAV"
    "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
    "2.1.0-alpha.1"
    "engineering@stvnadore.org"
    "192.168.1.1"
    8443
    88.5
    0.9999
    199.95
    37.7749
    -122.4194

    // Consolidated Temporal values
    1710500000
    1710500000000
    1710500000000000000
    "2026-03-15T08:00:00-05:00"
    "2026-03-15T08:00:00[America/Chicago]"
    "2026-03-15T08:00:00-05:00[America/Chicago]"
  )
}
```

---

### B.6 Metadata Constraints and Trait Overrides

```stvn
{
  // constraints_and_traits.stvn
  :defs {
    // Discrete half-open interval [minIncl, maxExcl)
    :RestrictedPort { #unsigned #size 16 #minIncl 1024 } :Int

    // Continuous float bounds
    :ScoreRange { #minIncl 0.0 #maxIncl 10.0 } :Float
    :NegativeOffset { #size 32 #minExcl -100.0 #maxExcl 0.0 } :Float

    // String constraints
    :RegexIdentifier { #minSize 8 #maxSize 32 #regex "^[a-z0-9_]{8,32}$" } :String
    :RawScriptBlock { #preserveIndent #TRUE } :String

    // Trait overrides
    :BitwiseFloat { #equatable #TRUE } :Float
    :NonEquatableInt { #equatable #FALSE } :Int
  }

  :type :Tuple(
    :RestrictedPort
    :ScoreRange
    :NegativeOffset
    :RegexIdentifier
    :RawScriptBlock
    :BitwiseFloat
    :NonEquatableInt
  )

  :body (
    8080
    9.5
    -50.0
    "server_node_01"
    """[SCRIPT]
      Line 1 indented
        Line 2 further indented
    [SCRIPT]"""
    3.141592653589793
    42
  )
}
```

---

### B.7 STVN containing STVN Using `FENCED_STRING`

```stvn
{
  // ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad.stvn_cas.stvn
  //   Used by the STVN Schema Repository
  //   cas = Content Addressable Storage
  //   Note how the contained STVN document is intentionally un-indented
  :meta {
    #name "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
    #domain "stvn_cas"
    #kind #BODY
  }
  :defs {
    :SchemaName :String
    :StvnDef { #preserveIndent #TRUE } :String
    // the full .stvn_d as a STVN containing STVN
  }
  :type :Tuple(:SchemaName :StvnDef)
  :body (
    "example-schema.schema.stvn_d"
    """[SHA256-ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad]
{
  // example-schema.schema.stvn_d
  :meta {
    #name "example-schema"
    #domain "schema"
    #kind #DEFS
  }
  :defs {
    :CustomAlias :String
  }
}
[SHA256-ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad]"""
  )
}
```

## Appendix C: Negative Syntax Catalogue (Anti-Hallucination Traps)

This appendix documents invalid syntax constructs from other data formats and historical revisions that STVN compilers reject. STVN compilers MUST emit the specified standard diagnostic code when encountering these anti-patterns.

### C.1 Anti-Hallucination Traps 1–14

#### TRAP 1: Key-Value Record Structuring & Suffix Metadata (`E008` / `E030`)

```stvn
{
  // INVALID: STVN tuples are positional; suffix metadata after :Int is prohibited
  :defs {
    :Port :Int {
    #unsigned #size 16
  }
}
  :type :Tuple( :Port )
  :body ( :port 8080 )
  }
```

```stvn
{
  // VALID: Prefix metadata before :Int and positional tuple elements
  :defs {
    :Port { #unsigned #size 16 } :Int
  }
  :type :Tuple(:Port)
  :body (8080)
}
```

#### TRAP 2: Flat Bracketed Map Syntax (`E008` / `E024`)

```stvn
{
  // INVALID: STVN Map values MUST NOT use flat brackets or nested sequence lists
  :type :Map(:String :Int)
  :body [["key1" 100] ["key2" 200]]
}
```

```stvn
{
  // VALID: Outer curly braces enclosing bracketed key-value pairs
  :type :Map(:String :Int)
  :body {
    ["key1" 100]
    ["key2" 200]
  }
}
```

#### TRAP 3: Trailing Metadata & Non-Monotonic Facet Tier Ordering (`E003` / `E008`)

```stvn
{
  // INVALID: Bounds (Tier 3) declared before Definition facets (Tier 1)
  :defs {
    :Port { #minIncl 1 #unsigned #size 16 } :Int
  }
  :type :Port
  :body 443
}
```

```stvn
{
  // VALID: Strict ascending 5-tier order (1.1.1 #unsigned -> 1.3.1 #size -> 3.1 #minIncl)
  :defs {
    :Port { #unsigned #size 16 #minIncl 1 } :Int
  }
  :type :Port
  :body 443
}
```

#### TRAP 4: Unbracketed `:include` Directives (`E004`)

```stvn
{
  // INVALID: Missing outer square brackets for :include directive
  :meta {
    #kind #BODY_INCLUDE
  }
  :defs {
    :include  "shared_models.shared.stvn_di"
    }
    :type :Port
    :body 8080
  }
```

```stvn
{
  // VALID: Bracketed :include directive list
  :meta {
    #kind #BODY_INCLUDE
  }
  :defs {
    :include [ "shared_models.shared.stvn_di" ]
  }
  :type :Port
  :body 8080
}
```

#### TRAP 5: Tuple Payloads Using Square Brackets (`E008` / `E024`)

```stvn
{
  // INVALID: Using square brackets for :Tuple payloads
  :type :Tuple(:String { #unsigned #size 16 } :Int)
  :body ["localhost" 8080]
}
```

```stvn
{
  // VALID: Tuple instances MUST use parentheses
  :type :Tuple(:String { #unsigned #size 16 } :Int)
  :body ("localhost" 8080)
}
```

#### TRAP 6: Using Hash (`#`) as a Comment Delimiter (`E001` / `E030`)

```stvn
{
  // INVALID: Attempting line comments with '#'
  # This is a shell or Python comment
  :type :Int
  :body 42
}
```

```stvn
{
  // VALID: STVN strictly uses C-style double-slash comments
  :type :Int
  :body 42
}
```

#### TRAP 7: Colon (`:`) as an Infix Key-Value Separator (`E030`)

```stvn
{
  // INVALID: Using colon as an infix delimiter between map keys and values
  :type :Map( :String :String )
  :body { [ "key": "value" ] }
}
```

```stvn
{
  // VALID: Whitespace-separated bracketed key-value pairs in maps
  :type :Map(:String :String)
  :body {["key" "value"]}
}
```

#### TRAP 8: Function-Call Parentheses on Scalar Variant Constructors (`E008`)

```stvn
{
  // INVALID: Parenthesizing scalar sum payloads as if invoking a constructor
  :defs {
    :ScalarOpt :Option(:Int)
    :TupleOpt  :Option(:Tuple(:Int))
  }
  :type :Tuple(:ScalarOpt :TupleOpt)
  :body (#Some (42) #Some 42)
}
```

```stvn
{
  // VALID: Bare values for scalar variants and parentheses exclusively for tuples
  :defs {
    :ScalarOpt :Option(:Int)
    :TupleOpt  :Option(:Tuple(:Int))
  }
  :type :Tuple(:ScalarOpt :TupleOpt)
  :body (#Some 42 #Some (42))
}
```

#### TRAP 9: Unbracketed `:use` Directives (`E004`)

```stvn
{
  // INVALID: Missing outer square brackets for :use directive
  :defs {
    :package :com/example/finance {
      :Transaction :Int
    }
    :use  :com/example/finance { :Transaction :LocalTx }
  }
  :type :LocalTx
  :body 100
}
```

```stvn
{
  // VALID: Scoped imports MUST be enclosed in square brackets
  :defs {
    :package :com/example/finance {
      :Transaction :Int
    }
    :use [ :com/example/finance { :Transaction :LocalTx } ]
  }
  :type :LocalTx
  :body 100
}
```

#### TRAP 10: Applying Numeric Bounds or Bit-Width `#size` to `:String` (`E008`)

```stvn
{
  // INVALID: Numeric bound literals and bit-width #size / #unsigned are illegal on :String
  :defs {
    :BadCode { #size 8 #minIncl 2 #maxIncl 8 } :String
  }
  :type :BadCode
  :body "ABCD"
}
```

```stvn
{
  // VALID: Use #minSize / #maxSize for character count and string literals for UTF-8 lexicographical bounds
  :defs {
    :Code { #minSize 2 #maxSize 8 #minIncl "AA" #maxIncl "ZZ" } :String
  }
  :type :Code
  :body "ABCD"
}
```

#### TRAP 11: Free-Floating or Empty Metadata Blocks (`E003` / `E008`)

```stvn
{
  // INVALID: Empty metadata blocks are prohibited
  :defs {
    :BadEmpty {} :Int
  }
  :type :BadEmpty
  :body 42
}
```

```stvn
{
  // VALID: Non-empty metadata blocks prefixing target type declarations
  :defs {
    :GoodInt { #size 64 } :Int
  }
  :type :GoodInt
  :body 42
}
```

#### TRAP 12: Prohibited Closed/Left-Open Bounds on Discrete Exact Decimal (`E010` / `E011`)

```stvn
{
  // INVALID: Discrete { #exact } :Float requires half-open [#minIncl, #maxExcl); #maxIncl and #minExcl are prohibited
  :defs {
    :Price { #exact #minIncl 0.0 #maxIncl 999.99 } :Float
  }
  :type :Price
  :body 19.99
}
```

```stvn
{
  // VALID: Standalone #exact with discrete half-open [#minIncl, #maxExcl) bounds
  :defs {
    :Price { #exact #minIncl 0.00 #maxExcl 1000.00 } :Float
  }
  :type :Price
  :body 19.99
}
```

#### TRAP 13: Non-Monotonic Enum Subset Filtering & Root Order Violations (`E014` / `E015`)

```stvn
{
  // INVALID: Declaring subset variants not present in parent, or reordering variants
  :defs {
    :BaseColor :Enum[#RED #GREEN #BLUE #YELLOW]
    :InvalidSubset1 { #filterIncl [#RED #PURPLE] } :BaseColor
    :InvalidSubset2 { #filterIncl [#BLUE #GREEN] } :BaseColor
  }
  :type :InvalidSubset1
  :body #RED
}
```

```stvn
{
  // VALID: Monotonic subset narrowing preserving root declaration order
  :defs {
    :BaseColor :Enum[#RED #GREEN #BLUE #YELLOW]
    :ValidSubset { #filterIncl [#GREEN #BLUE] } :BaseColor
  }
  :type :ValidSubset
  :body #GREEN
}
```

#### TRAP 14: Direct Unambiguous Payload Inference Violations (`E023` / `E024`)

```stvn
{
  // INVALID: Passing Either left branch or ambiguous union branch without explicit tags
  :defs {
    :Result :Either(:Int :String)
    :AmbiguousUnion :Union(:Int { #minIncl 0 #maxExcl 1000 } :Int)
  }
  :type :Tuple(:Result :AmbiguousUnion)
  :body (404 100)
}
```

```stvn
{
  // VALID: Explicit tags for Left branch and overlapping union branches
  :defs {
    :Result :Either(:Int :String)
    :AmbiguousUnion :Union(:Int { #minIncl 0 #maxExcl 1000 } :Int)
  }
  :type :Tuple(:Result :AmbiguousUnion)
  :body (#Left 404 #1 100)
}
```

---

### C.2 Standard Compiler Diagnostic Codes

STVN compilers and tooling MUST report diagnostic codes adhering to the standard diagnostic taxonomy defined in the following table:

| Diagnostic Code | Canonical Identifier                                                                  | Category           | Severity | Description                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
|:----------------|:--------------------------------------------------------------------------------------|:-------------------|:---------|:----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `E001`          | `TAB_DISCIPLINE_VIOLATION` / `ERR_FORBIDDEN_RAW_CHARACTER` / `ERR_UNPAIRED_SURROGATE` | Lexical            | Fatal    | Pass 1 source character hygiene or UTF-8 scalar totality violation: literal tab `\t` outside the verbatim body of a closed fenced string (`ERR_TAB_CHARACTER_FORBIDDEN`), forbidden raw C0/DEL/C1/bidi/invisible/BOM code point anywhere in source text (`ERR_FORBIDDEN_RAW_CHARACTER`, § 1.3), or unpaired UTF-16 high/low surrogate code unit or `\uXXXX` escape (`ERR_UNPAIRED_SURROGATE`, § 5.1.5).                                                                                                                                                                                                                                                                                                                                                         |
| `E002`          | `ROOT_ENCLOSURE_MISSING`                                                              | Syntactic          | Fatal    | Syntactic, simple-string escape (`STVN_SYNTAX_ERROR`, § 5.3.1), `:package` enclosure, or root-section structural violation: illegal or incomplete escape sequence inside `"..."` (emitted left-to-right per invalid escape), missing root enclosure `{ ... }`, incomplete root section (`ERR_MALFORMED_SECTION_STRUCTURE`), empty `:defs {}` section (`ERR_EMPTY_DEFS_BLOCK`), empty or declaration-free `:package` enclosure (`ERR_EMPTY_PACKAGE_BLOCK`, § 3.9 Invariant 11), nested `:package` (`ERR_NESTED_PACKAGE_PROHIBITED`), trailing slash in `:package`/`:use` path (`ERR_TRAILING_SLASH_PROHIBITED`), duplicate `:defs`/`:type`/`:body` section (`ERR_DUPLICATE_ROOT_SECTION`), or misplaced `:defs`/`:type` section (`ERR_SECTION_ORDER_VIOLATION`). |
| `E003`          | `EMPTY_METADATA_BLOCK`                                                                | Syntactic          | Fatal    | An empty type or constant metadata annotation block `{}` was encountered (§ 3.5.1).                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             |
| `E004`          | `EMPTY_DIRECTIVE_BLOCK`                                                               | Syntactic          | Fatal    | An empty `:include []` or `:use []` directive, or an empty `{}` block inside `:use`, was encountered (any `{ ... }` block inside `:include` is rejected as `E002`).                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             |
| `E005`          | `DUPLICATE_MODULE_IMPORT`                                                             | Semantic           | Fatal    | A module file path in `:include`, a package target in `:use` within the same lexical scope, or an identical `(LHS, RHS)` alias pair inside a single `useAliasBlock` was declared more than once (pinned strictly to the duplicate element or alias entry).                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                      |
| `E006`          | `NAMESPACE_COLLISION`                                                                 | Semantic           | Fatal    | Unmitigated nominal or constant identifier collision across `:include` modules (pinned to the offending later `includeElement` path literal) or `:use` projections (pinned to the offending later `useElement` or `useMapAlias` RHS token).                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
| `E007`          | `CIRCULAR_DEPENDENCY`                                                                 | Semantic           | Fatal    | Cyclical module inclusion detected in the `:include` transitive graph.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                          |
| `E008`          | `INVALID_FACET_TARGET`                                                                | Semantic           | Fatal    | A metadata facet was attached to an incompatible type constructor.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              |
| `E009`          | `INT_OVERFLOW`                                                                        | Semantic/Codec     | Fatal    | An integer literal exceeds the range permitted by `#size` and `#unsigned`.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                      |
| `E010`          | `FLOAT_INVALID_SIZE`                                                                  | Semantic/Codec     | Fatal    | `:Float` `#size` is not equal to 32 or 64.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                      |
| `E011`          | `FLOAT_EXACT_RANGE_CONFLICT`                                                          | Semantic           | Fatal    | Facet `#exact` was combined with continuous bound `#minExcl` or `#maxIncl` (use discrete half-open `[#minIncl, #maxExcl)`).                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
| `E012`          | `STRING_BOUND_VIOLATION` / `ERR_CONSTRAINT_VIOLATION` / `CAPACITY_OVERFLOW`           | Semantic/Codec     | Fatal    | Scalar or container value violates declared domain or cardinality bounds: `:String` USV length violates `#minSize`/`#maxSize` or UTF-8 ordinal `#minIncl`/`#minExcl`/`#maxIncl`/`#maxExcl` bounds (`ERR_CONSTRAINT_VIOLATION`), `:Int`/`:Float`/`:TimeEpoch`/`:DateTime` value violates interval bounds (`ERR_CONSTRAINT_VIOLATION`), or collection/`:Float #exact` exceeds `#maxSize` capacity (`CAPACITY_OVERFLOW`).                                                                                                                                                                                                                                                                                                                                          |
| `E013`          | `REGEX_MISMATCH`                                                                      | Semantic/Codec     | Fatal    | String literal does not match the compiled `#regex` regular expression.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| `E014`          | `ENUM_SUBSET_NOT_SUBSET`                                                              | Semantic           | Fatal    | Child enum subset specifies variant not declared in parent enum.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                |
| `E015`          | `ENUM_SUBSET_ORDER_VIOLATION`                                                         | Semantic           | Fatal    | Child enum subset reorders variants relative to root enum order.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                |
| `E016`          | `ENUM_SUBSET_EMPTY`                                                                   | Semantic           | Fatal    | Enum subset filter evaluates to an empty variant set.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           |
| `E017`          | `COLLECTION_EMPTY_VIOLATION`                                                          | Semantic/Codec     | Fatal    | Empty collection literal (`[]` or `{}`) provided where `#minSize >= 1` is required (pinned across `[openDelim.startOffset, closeDelim.endOffset)`, § 7.2 Rule 5), or duplicate element/key collision in `:Set` (`DUPLICATE_SET_ELEMENT`) or `:Map` (`DUPLICATE_MAP_KEY`).                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       |
| `E018`          | `INVERTIBLE_MAP_DUPLICATE`                                                            | Semantic/Codec     | Fatal    | Duplicate value detected in map configured with standalone `#invertible`.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       |
| `E019`          | `TEMPORAL_OFFSET_IN_ZONED`                                                            | Semantic           | Fatal    | Numerical UTC offset detected in `:DateTime` literal with IANA zone.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            |
| `E020`          | `TEMPORAL_ZONE_IN_EPOCH`                                                              | Semantic           | Fatal    | Named IANA zone bracket detected in physical `:TimeEpoch` literal.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              |
| `E021`          | `TEMPORAL_AUDITED_MISMATCH`                                                           | Semantic           | Fatal    | Historical offset does not match IANA tzdb rule for date and zone.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              |
| `E022`          | `TEMPORAL_DST_GAP_LITERAL`                                                            | Semantic           | Fatal    | Wall-clock literal falls into daylight saving spring-forward civil gap.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| `E023`          | `EITHER_LEFT_MISSING_TAG`                                                             | Semantic           | Fatal    | Value intended for `:Either` Left branch was emitted without explicit `#L` tag.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| `E024`          | `UNION_BRANCH_AMBIGUOUS`                                                              | Semantic           | Fatal    | Value conforms to multiple union branches without explicit `#index` tag.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        |
| `E025`          | `FENCE_DELIMITER_MISMATCH`                                                            | Lexical            | Fatal    | Closing fenced string tag does not match opening tag.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           |
| `E026`          | `FENCE_PROHIBITED_ARROW`                                                              | Lexical            | Fatal    | Fenced string opening contains prohibited `->` arrow syntax.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| `E027`          | `OPAQUE_TYPE_BRAND_MISMATCH` / `ERR_RESERVED_KEYWORD_ON_LHS`                          | Semantic           | Fatal    | Assignment between nominal types with distinct SHA-256 CAS identities or reserved built-in keyword bound on the LHS of `:defs`.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| `E028`          | `CONSTANT_TYPE_MISMATCH`                                                              | Semantic           | Fatal    | Constant definition value does not conform to its declared type.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                |
| `E029`          | `DEAD_CODE_CANONICAL_FAIL`                                                            | Serialization      | Fatal    | Transitively unreachable definition emitted in canonical serialization.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| `E030`          | `TYPE_RESOLUTION_FAILURE`                                                             | Semantic           | Fatal    | Referenced nominal type or constant symbol is not declared in scope.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            |
| `E031`          | `DOCUMENT_KIND_MISMATCH`                                                              | Semantic           | Fatal    | Document `#kind` conflicts with physical file extension, encodes prohibited modular kind (`0b10` `#BODY_INCLUDE` or `0b11` `#DEFS_INCLUDE`) in binary Byte 5, omits mandatory `:meta` or mandatory `:defs`/`:type`/`:body` sections for its kind, declares prohibited sections, or contradicts Byte 5 header metadata in `.stvn_bd`.                                                                                                                                                                                                                                                                                                                                                                                                                            |
| `E032`          | `INVALID_FILENAME_STEM`                                                               | Syntactic          | Fatal    | Filename lacks visible non-empty stem segment (bare dotfile or empty stem segment) or violates stem cardinality invariant ($1 \le \text{stems} \le 2$, multi-stem fragmentation $\ge 3$), pinned to `':meta'` (`KW_META`) or root `'{'` in textual units and Byte 5 `[5, 6)` in binary frames (§ 3.10.2).                                                                                                                                                                                                                                                                                                                                                                                                                                                       |
| `E033`          | `META_POSITION_INVALID`                                                               | Syntactic          | Fatal    | Duplicate `:meta` section or `:meta` section placed after `:defs`, `:type`, or `:body` (§ 1.1).                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| `E034`          | `LEGACY_FILE_EXTENSION_PURGED`                                                        | Syntactic          | Fatal    | Excised legacy file extension (`.stvn_incl`, `.stvn_inclf`, `.stvn_cas`, `.stvn_bin`, `.stvn_f`, `.stvn_df`, `.stvn_bf`, `.stvn_bdf`) used.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
| `E035`          | `UNRESOLVED_PACKAGE_IN_HERMETIC_DOCUMENT`                                             | Semantic           | Fatal    | Module `:use` in a flat hermetic document (`.stvn`, `.stvn_d`, `.stvn_b`, `.stvn_bd`) targets an external package not declared in local `:defs` or prelude.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
| `E036`          | `UNRECOGNIZED_METADATA_FACET`                                                         | Syntactic/Semantic | Fatal    | An unknown metadata facet identifier was declared inside a `{ ... }` metadata block.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            |
| `E037`          | `ERR_RESERVED_PACKAGE_PROHIBITED`                                                     | Semantic           | Fatal    | User document declares a `:package` enclosure, qualified type, or qualified constant targeting reserved runtime namespace `:org/stvnadore/*` (§ 3.9 Invariant 8).                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| `E038`          | `ERR_RESERVED_DOMAIN_PROHIBITED`                                                      | Semantic           | Fatal    | User document declares a reserved system domain beginning with prefix `"stvn_"` in root `:meta` (§ 3.10.1 Rule 6).                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              |
| `E039`          | `EMPTY_META_BLOCK`                                                                    | Syntactic          | Fatal    | An empty root document `:meta {}` section was encountered (§ 3.10.1).                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           |
| `E040`          | `NON_OVERRIDABLE_FACET`                                                               | Semantic           | Fatal    | A nominal type derivation attempted to override or re-declare an immutable Tier 1 Definition facet (§ 6.1 & § 9.1.1).                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           |
| `W001`          | `DOCUMENT_NAME_MISMATCH`                                                              | Semantic           | Warning  | Lexically valid, POSIX-valid, non-reserved primary `#name` or `#domain` declared in `:meta` (or binary Byte 5+) does not match filename stem slot 0 or slot 1 (pinned to value string slice; suppressed on `E038` or POSIX/lexical errors, § 3.10.2).                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                           |
| `W002`          | `DOCUMENT_DOMAIN_OMITTED`                                                             | Semantic           | Warning  | Domain omission asymmetry between filename stem slot 1 and `:meta`: either a lexically valid, POSIX-valid, non-reserved `#domain` is omitted from a 1-stem filename (`WARN_DOCUMENT_DOMAIN_OMITTED_IN_FILENAME`, suppressed on `E038` or POSIX/lexical errors), or a 2-stem user filename (`<name>.<domain>.<ext>`) omits `#domain` in `:meta` / binary Byte 5 (`WARN_DOCUMENT_DOMAIN_OMITTED_IN_META`).                                                                                                                                                                                                                                                                                                                                                        |
| `W003`          | `WARN_REDUNDANT_METADATA_FACET`                                                       | Semantic           | Warning  | Metadata facet declaration is tautological or redundant across intrinsic root defaults (`#size 32`, `#size 64`, `#minSize 0`, `#maxSize 16777216`, `#preserveIndent #FALSE`, natural integer bit-width bounds, intrinsic `#equatable` / `#comparable` traits) or nominal-parent overrides (`:Child { ... } :Parent` restating ancestor traits, `:Int`/`:Float`/`:String`/`:TimeEpoch`/`:DateTime` bounds, `#preserveIndent`, `#regex`, or identity `#filterIncl [#A #B]`). Purged during semantic IR lowering (§ 6.1, § 9.2).                                                                                                                                                                                                                                   |

### C.3 Normative STVN 2.0.1 Diagnostic Codes

The reference compiler emits canonical symbolic diagnostic strings defined in `DiagnosticBag.java`. Tooling and language servers must handle these normative codes:

| Diagnostic Constant                           | String Literal Value                            | Severity | Governing Invariant & Error Condition                                                                                                                                                                                                                                                                                                                   |
|:----------------------------------------------|:------------------------------------------------|:---------|:--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `ERR_TAB_CHARACTER_FORBIDDEN`                 | `"ERR_TAB_CHARACTER_FORBIDDEN"`                 | Fatal    | Tab character (`\t`, U+0009) encountered in source text outside the verbatim body of a fenced multi-line string (`E001`, § 1.3).                                                                                                                                                                                                                        |
| `ERR_FORBIDDEN_RAW_CHARACTER`                 | `"ERR_FORBIDDEN_RAW_CHARACTER"`                 | Fatal    | Forbidden raw C0 control (excluding `\t`, `\n`, `\r`), `DEL` (`U+007F`), C1 control (`U+0080`–`U+009F`), bidirectional control (`U+061C`, `U+200E`–`U+200F`, `U+202A`–`U+202E`, `U+2066`–`U+2069`), or invisible/line-separator format character (`U+200B`, `U+2060`, `U+2028`, `U+2029`, `U+FEFF` BOM) encountered raw in source text (`E001`, § 1.3). |
| `ERR_UNPAIRED_SURROGATE`                      | `"ERR_UNPAIRED_SURROGATE"`                      | Fatal    | Unpaired UTF-16 high surrogate (`U+D800`–`U+DBFF`) or low surrogate (`U+DC00`–`U+DFFF`) encountered either as a raw code unit or as an unpaired `\uXXXX` escape inside `"..."` (`E001`, § 1.3 & § 5.1.5).                                                                                                                                               |
| `ERR_EMPTY_METADATA_BLOCK`                    | `"ERR_EMPTY_METADATA_BLOCK"`                    | Fatal    | Empty metadata block `{}` declared on type or constant definition (§ 3.5.1).                                                                                                                                                                                                                                                                            |
| `ERR_EMPTY_META_BLOCK`                        | `"ERR_EMPTY_META_BLOCK"`                        | Fatal    | Empty root document `':meta {}'` section declared (`E039`, § 3.10.1).                                                                                                                                                                                                                                                                                   |
| `ERR_EMPTY_DEFS_BLOCK`                        | `"ERR_EMPTY_DEFS_BLOCK"`                        | Fatal    | Empty root document `':defs {}'` section declared (`E002`).                                                                                                                                                                                                                                                                                             |
| `ERR_EMPTY_PACKAGE_BLOCK`                     | `"ERR_EMPTY_PACKAGE_BLOCK"`                     | Fatal    | Empty `:package :pkg {}` block (pinned to `[LBRACE.startOffset, RBRACE.endOffset)`) or declaration-free `:use`-only `:package` enclosure (pinned to `[KW_PACKAGE.startOffset, packagePath.endOffset)`) declared (`E002`, § 3.9 Invariant 11).                                                                                                           |
| `ERR_DUPLICATE_ROOT_SECTION`                  | `"ERR_DUPLICATE_ROOT_SECTION"`                  | Fatal    | Duplicate `:defs`, `:type`, or `:body` root section declared (`E002`). Secondary sections suppress inner diagnostic cascades (§ 1.1).                                                                                                                                                                                                                   |
| `ERR_SECTION_ORDER_VIOLATION`                 | `"ERR_SECTION_ORDER_VIOLATION"`                 | Fatal    | Unique `:defs` or `:type` root section declared out of canonical `:meta -> :defs -> :type -> :body` order (`E002`, non-poisoning for Pass 3 `:body` lowering, § 1.1).                                                                                                                                                                                   |
| `ERR_MALFORMED_SECTION_STRUCTURE`             | `"ERR_MALFORMED_SECTION_STRUCTURE"`             | Fatal    | Incomplete `:meta`, `:defs`, `:type`, or `:body` root section lacking its required block, target schema type, or payload value (`E002`, pinned strictly to section keyword).                                                                                                                                                                            |
| `ERR_EMPTY_DIRECTIVE_BLOCK`                   | `"ERR_EMPTY_DIRECTIVE_BLOCK"`                   | Fatal    | Empty directive list `[]` in `:use` or `:include`, or empty directive block `{}` declared in `:use`.                                                                                                                                                                                                                                                    |
| `ERR_MODULE_IMPORT`                           | `"MODULE_IMPORT_FAILED"`                        | Fatal    | Declared module include file cannot be located or read.                                                                                                                                                                                                                                                                                                 |
| `ERR_DUPLICATE_MODULE_IMPORT`                 | `"DUPLICATE_MODULE_IMPORT"`                     | Fatal    | Duplicate `:include` module path, same-scope duplicate `:use` package target, or duplicate `(LHS, RHS)` alias mapping inside a single `:use` block (`E005`, § 3.9 & § 4.1).                                                                                                                                                                             |
| `ERR_CYCLIC_MODULE`                           | `"CYCLIC_MODULE_INCLUDE"`                       | Fatal    | Cyclic module include dependencies detected.                                                                                                                                                                                                                                                                                                            |
| `ERR_NAMESPACE_COLLISION`                     | `"NAMESPACE_COLLISION"`                         | Fatal    | Unmitigated identifier collision across `:include` modules or scoped `:use` `#strip` / explicit RHS alias projections (`E006`, § 3.9 & § 4.2).                                                                                                                                                                                                          |
| `ERR_UNDEFINED_TYPE`                          | `"UNDEFINED_TYPE"`                              | Fatal    | Referenced nominal type identifier has not been defined.                                                                                                                                                                                                                                                                                                |
| `ERR_UNKNOWN_TYPE`                            | `"ERR_UNKNOWN_TYPE"`                            | Fatal    | Unqualified type reference is not found in document scope or prelude.                                                                                                                                                                                                                                                                                   |
| `ERR_RESERVED_KEYWORD_ON_LHS`                 | `"ERR_RESERVED_KEYWORD_ON_LHS"`                 | Fatal    | Reserved type keyword declared on left-hand side of type definition.                                                                                                                                                                                                                                                                                    |
| `ERR_INTEGER_OVERFLOW`                        | `"ERR_INTEGER_OVERFLOW"`                        | Fatal    | Integer literal exceeds capacity bounds of declared bit-width.                                                                                                                                                                                                                                                                                          |
| `ERR_INCLUDES_PROHIBITED_IN_FLAT_DOCUMENT`    | `"ERR_INCLUDES_PROHIBITED_IN_FLAT_DOCUMENT"`    | Fatal    | Include statement declared inside hermetic document or schema (`.stvn`, `.stvn_d`, `.stvn_b`, or `.stvn_bd`).                                                                                                                                                                                                                                           |
| `ERR_UNRESOLVED_PACKAGE_IN_HERMETIC_DOCUMENT` | `"ERR_UNRESOLVED_PACKAGE_IN_HERMETIC_DOCUMENT"` | Fatal    | Scoped import `:use` in hermetic document (`.stvn`, `.stvn_d`, `.stvn_b`, or `.stvn_bd`) targets package not declared in local `:defs` or prelude.                                                                                                                                                                                                      |
| `ERR_NESTED_PACKAGE_PROHIBITED`               | `"ERR_NESTED_PACKAGE_PROHIBITED"`               | Fatal    | Package enclosure is illegally nested inside another package enclosure.                                                                                                                                                                                                                                                                                 |
| `ERR_TRAILING_SLASH_PROHIBITED`               | `"ERR_TRAILING_SLASH_PROHIBITED"`               | Fatal    | Package `:package` path or module `:use` target path contains trailing slash characters.                                                                                                                                                                                                                                                                |
| `ERR_SUM_TYPE_COLLISION`                      | `"SUM_TYPE_TAG_COLLISION"`                      | Fatal    | Algebraic sum type branches share duplicate tag identifiers.                                                                                                                                                                                                                                                                                            |
| `ERR_AMBIGUOUS_SUM_INFERENCE`                 | `"ERR_AMBIGUOUS_SUM_INFERENCE"`                 | Fatal    | Implicit sum payload inference is ambiguous across branches.                                                                                                                                                                                                                                                                                            |
| `ERR_TRAIT_VIOLATION`                         | `"TRAIT_VIOLATION"`                             | Fatal    | Structural trait constraints violated (e.g. non-equatable element in set).                                                                                                                                                                                                                                                                              |
| `ERR_MALFORMED_SCHEMA`                        | `"MALFORMED_SCHEMA"`                            | Fatal    | Schema definition contains malformed syntax or illegal nesting.                                                                                                                                                                                                                                                                                         |
| `ERR_INVALID_REGEX`                           | `"INVALID_REGEX_PATTERN"`                       | Fatal    | Regular expression pattern syntax is invalid.                                                                                                                                                                                                                                                                                                           |
| `ERR_INVERTED_RANGE`                          | `"INVALID_NUMERIC_RANGE"`                       | Fatal    | Range lower bound is strictly greater than upper bound.                                                                                                                                                                                                                                                                                                 |
| `ERR_CONSTRAINT_VIOLATION`                    | `"ERR_CONSTRAINT_VIOLATION"`                    | Fatal    | Payload or constant value violates declared `:String` USV `#minSize`/`#maxSize` or UTF-8 `#minIncl`/`#minExcl`/`#maxIncl`/`#maxExcl` bounds, scalar interval bounds, or non-empty collection `#minSize` underflow (`E012`).                                                                                                                             |
| `ERR_CAPACITY_OVERFLOW`                       | `"CAPACITY_OVERFLOW"`                           | Fatal    | Collection element count, Pass 2 `#maxSize < 1` schema bound, or exact float mantissa significant decimal digits exceeds declared or default capacity bounds (`E009` / `E012`).                                                                                                                                                                         |
| `ERR_INCOMPATIBLE_TYPE`                       | `"INCOMPATIBLE_METADATA_TYPE"`                  | Fatal    | Metadata trait values are incompatible with target type.                                                                                                                                                                                                                                                                                                |
| `ERR_MUTUALLY_EXCLUSIVE`                      | `"MUTUALLY_EXCLUSIVE_BOUNDS"`                   | Fatal    | Mutually exclusive boundary constraints or modes simultaneously declared.                                                                                                                                                                                                                                                                               |
| `ERR_CIRCULAR_TYPE`                           | `"CIRCULAR_TYPE_DEFINITION"`                    | Fatal    | Recursive type aliases form non-disjunctive circular self-reference.                                                                                                                                                                                                                                                                                    |
| `ERR_DUPLICATE_DEF`                           | `"DUPLICATE_TYPE_DEFINITION"`                   | Fatal    | Duplicate type or constant identifiers declared in the same scope.                                                                                                                                                                                                                                                                                      |
| `ERR_INVALID_METADATA_FACET`                  | `"ERR_INVALID_METADATA_FACET"`                  | Fatal    | Metadata facet applied to incompatible target entity kind or supplied with non-conforming argument type (`E008`).                                                                                                                                                                                                                                       |
| `ERR_INCOMPLETE_TRAIT_FACET`                  | `"ERR_INCOMPLETE_TRAIT_FACET"`                  | Fatal    | Boolean trait facet (`#preserveIndent`, `#equatable`, or `#comparable`) omits its required explicit boolean argument (`#TRUE`, `#FALSE`, `#T`, `#F`, or boolean `#CONST`) (`E008`, § 3.5.2).                                                                                                                                                            |
| `ERR_DISCRETE_BOUND_KIND_PROHIBITED`          | `"ERR_DISCRETE_BOUND_KIND_PROHIBITED"`          | Fatal    | Discrete type (`:Int`, `{ #exact } :Float`, `:TimeEpoch`, `:DateTime`) declares `#maxIncl` or `#minExcl` (pinned strictly to the `#maxIncl` or `#minExcl` keyword token, `E011`, § 5.1.2 & § 7.3).                                                                                                                                                      |
| `ERR_BARE_BOOLEAN_PROHIBITED`                 | `"ERR_BARE_BOOLEAN_PROHIBITED"`                 | Fatal    | Bare un-sigiled boolean word (`true` or `false`, case-insensitive) used instead of `#TRUE`, `#FALSE`, `#T`, or `#F` (`E002`, § 4.1 & § 7.3).                                                                                                                                                                                                            |
| `ERR_EMPTY_INTERVAL_DOMAIN`                   | `"ERR_EMPTY_INTERVAL_DOMAIN"`                   | Fatal    | Discrete interval defines empty domain $[k, k)$ with zero points.                                                                                                                                                                                                                                                                                       |
| `ERR_INCOMPATIBLE_NOMINAL_TYPE`               | `"ERR_INCOMPATIBLE_NOMINAL_TYPE"`               | Fatal    | Two incompatible nominal types are unified or assigned.                                                                                                                                                                                                                                                                                                 |
| `ERR_MISSING_TEMPORAL_FACET`                  | `"ERR_MISSING_TEMPORAL_FACET"`                  | Fatal    | Temporal type lacks required mode or scale facets.                                                                                                                                                                                                                                                                                                      |
| `ERR_TEMPORAL_SCALE_MISSING`                  | `"ERR_TEMPORAL_SCALE_MISSING"`                  | Fatal    | `:TimeEpoch` type declaration lacks mandatory scale facet (`#s`, `#ms`, `#us`, `#ns`).                                                                                                                                                                                                                                                                  |
| `ERR_LEGACY_UNIT_FACET_PURGED`                | `"ERR_LEGACY_UNIT_FACET_PURGED"`                | Fatal    | Legacy `#unit` facet used instead of bare scale flags.                                                                                                                                                                                                                                                                                                  |
| `ERR_DATETIME_MODE_INVALID`                   | `"ERR_DATETIME_MODE_INVALID"`                   | Fatal    | `:DateTime` declaration lacks or specifies invalid mode facet.                                                                                                                                                                                                                                                                                          |
| `ERR_TEMPORAL_OFFSET_IN_ZONED`                | `"TEMPORAL_OFFSET_IN_ZONED"`                    | Fatal    | `{ #zoned } :DateTime` literal contains prohibited explicit UTC offset (`Z` or `±HH:mm`) (`E019`).                                                                                                                                                                                                                                                      |
| `ERR_TEMPORAL_ZONE_IN_EPOCH`                  | `"TEMPORAL_ZONE_IN_EPOCH"`                      | Fatal    | `:TimeEpoch` payload contains prohibited quoted IANA time zone bracket `[...]` (`E020`).                                                                                                                                                                                                                                                                |
| `ERR_TEMPORAL_AUDITED_MISMATCH`               | `"TEMPORAL_AUDITED_MISMATCH"`                   | Fatal    | `{ #audited } :DateTime` explicit UTC offset contradicts valid IANA TZDB rule offset(s) at the local timestamp (`E021`).                                                                                                                                                                                                                                |
| `ERR_TEMPORAL_DST_GAP_LITERAL`                | `"TEMPORAL_DST_GAP_LITERAL"`                    | Fatal    | `{ #zoned }` or `{ #audited }` `:DateTime` local timestamp falls inside a Daylight Saving Time spring-forward civil gap (`E022`).                                                                                                                                                                                                                       |
| `ERR_TEMPORAL_ZONE_IN_OFFSET`                 | `"TEMPORAL_ZONE_IN_OFFSET"`                     | Fatal    | `{ #offset } :DateTime` literal contains prohibited IANA time zone brackets `[...]` (`E028`).                                                                                                                                                                                                                                                           |
| `ERR_DATETIME_FENCED_STRING_PROHIBITED`       | `"DATETIME_FENCED_STRING_PROHIBITED"`           | Fatal    | `:DateTime` literal uses a prohibited Rule STR-04 fenced multi-line string (`E028`).                                                                                                                                                                                                                                                                    |
| `ERR_DATETIME_MISSING_OFFSET`                 | `"DATETIME_MISSING_OFFSET"`                     | Fatal    | `{ #offset }` or `{ #audited }` `:DateTime` literal omits required UTC offset (`Z` or `±HH:mm`) (`E028`).                                                                                                                                                                                                                                               |
| `ERR_DATETIME_MISSING_ZONE`                   | `"DATETIME_MISSING_ZONE"`                       | Fatal    | `{ #zoned }` or `{ #audited }` `:DateTime` literal omits required IANA time zone bracket `[Region/City]` (`E028`).                                                                                                                                                                                                                                      |
| `ERR_DATETIME_INVALID_FORMAT`                 | `"DATETIME_INVALID_FORMAT"`                     | Fatal    | `:DateTime` literal fails ISO-8601 lexical format syntax (`E028`).                                                                                                                                                                                                                                                                                      |
| `ERR_DATETIME_INVALID_CALENDAR`               | `"DATETIME_INVALID_CALENDAR"`                   | Fatal    | `:DateTime` literal specifies an out-of-range calendar date, clock field, or UTC offset (`E028`).                                                                                                                                                                                                                                                       |
| `ERR_DATETIME_INVALID_ZONE`                   | `"DATETIME_INVALID_ZONE"`                       | Fatal    | `:DateTime` literal specifies a malformed or unregistered IANA time zone identifier (`E028`).                                                                                                                                                                                                                                                           |
| `ERR_PRELUDE_ALIAS_PURGED`                    | `"ERR_PRELUDE_ALIAS_PURGED"`                    | Fatal    | Purged prelude nominal aliases referenced (e.g. `:DateTimeOffset`).                                                                                                                                                                                                                                                                                     |
| `ERR_STRING_CARDINALITY_PROHIBITED`           | `"ERR_STRING_CARDINALITY_PROHIBITED"`           | Fatal    | Storage sizing `#size` declared on `:String` (use `#minSize` / `#maxSize`).                                                                                                                                                                                                                                                                             |
| `ERR_FACET_ORDER_VIOLATION`                   | `"ERR_FACET_ORDER_VIOLATION"`                   | Fatal    | Root `:meta` facets violate the 3-tier `#name -> #domain -> #kind` monotonic sequence (§ 3.10.1 Rule 2) or schema `{ ... }` metadata constraint block facets violate the 5-tier canonical sequence (§ 6.1), both pinned strictly to the offending facet keyword token (`[kw.startOffset, kw.endOffset)`).                                               |
| `ERR_DUPLICATE_METADATA_FACET`                | `"ERR_DUPLICATE_METADATA_FACET"`                | Fatal    | Duplicate facet tag declared within the same metadata block.                                                                                                                                                                                                                                                                                            |
| `ERR_CAS_PREIMAGE_AMBIGUITY`                  | `"ERR_CAS_PREIMAGE_AMBIGUITY"`                  | Fatal    | Nominal types collide or CAS preimage bijectivity is violated.                                                                                                                                                                                                                                                                                          |
| `ERR_PROHIBITED_FENCE_ARROW`                  | `"ERR_PROHIBITED_FENCE_ARROW"`                  | Fatal    | Prohibited fenced string delimiter arrow `"""->[TAG]` rejected.                                                                                                                                                                                                                                                                                         |
| `ERR_DOCUMENT_KIND_MISMATCH`                  | `"ERR_DOCUMENT_KIND_MISMATCH"`                  | Fatal    | Document `#kind` conflicts with physical file extension, encodes prohibited binary Byte 5 modular kind (`0b10`/`0b11`), omits mandatory `:meta` or sections, declares prohibited sections, or contradicts `.stvn_bd` Byte 5 metadata.                                                                                                                   |
| `ERR_INVALID_FILENAME_STEM`                   | `"ERR_INVALID_FILENAME_STEM"`                   | Fatal    | Filename lacks visible non-empty stem segment (bare dotfile or empty interior stem segment) or violates stem cardinality invariant ($1 \le \text{stems} \le 2$, multi-stem fragmentation $\ge 3$), pinned to `':meta'` (`KW_META`) or root `'{'` without aborting Pass 2/Pass 3 lowering (§ 3.10.1 Rule 7 & § 3.10.2).                                  |
| `ERR_META_POSITION_INVALID`                   | `"ERR_META_POSITION_INVALID"`                   | Fatal    | Duplicate `:meta` section or `:meta` section placed out of order after `:defs`, `:type`, or `:body` (`E033`, § 1.1).                                                                                                                                                                                                                                    |
| `WARN_DOCUMENT_NAME_MISMATCH`                 | `"WARN_DOCUMENT_NAME_MISMATCH"`                 | Warning  | Lexically valid, POSIX-valid, non-reserved primary `#name` or `#domain` declared in `:meta` (or binary Byte 5+) does not match filename stem slot 0 or slot 1 (§ 3.10.2).                                                                                                                                                                               |
| `WARN_DOCUMENT_DOMAIN_OMITTED_IN_FILENAME`    | `"WARN_DOCUMENT_DOMAIN_OMITTED_IN_FILENAME"`    | Warning  | Lexically valid, POSIX-valid, non-reserved primary `#domain` declared in `:meta` (or binary Byte 5+) is omitted from filename stem slot 1 (§ 3.10.2).                                                                                                                                                                                                   |
| `WARN_DOCUMENT_DOMAIN_OMITTED_IN_META`        | `"WARN_DOCUMENT_DOMAIN_OMITTED_IN_META"`        | Warning  | Non-reserved domain declared in filename stem slot 1 (`<name>.<domain>.<ext>`) is omitted from `:meta` (or binary Byte 5 `HAS_DOMAIN == 0`) (§ 3.10.2 Rule 3).                                                                                                                                                                                          |
| `ERR_LEGACY_FILE_EXTENSION_PURGED`            | `"ERR_LEGACY_FILE_EXTENSION_PURGED"`            | Fatal    | Legacy excised file extension passed to compiler or include.                                                                                                                                                                                                                                                                                            |
| `WARN_REDUNDANT_METADATA_FACET`               | `"WARN_REDUNDANT_METADATA_FACET"`               | Warning  | Metadata facet declaration is tautological against intrinsic root defaults or redundant against a nominal ancestor's effective constraint. Purged during semantic IR lowering without halting compilation (§ 6.1, § 9.2).                                                                                                                               |
| `ERR_RESERVED_PACKAGE_PROHIBITED`             | `"ERR_RESERVED_PACKAGE_PROHIBITED"`             | Fatal    | User document declares `:package` enclosure, qualified type, or qualified constant targeting reserved runtime namespace `:org/stvnadore/*` (§ 3.9 Invariant 8).                                                                                                                                                                                         |
| `ERR_RESERVED_DOMAIN_PROHIBITED`              | `"ERR_RESERVED_DOMAIN_PROHIBITED"`              | Fatal    | User document declares reserved system domain beginning with prefix `"stvn_"` in `:meta` (§ 3.10.1 Rule 6).                                                                                                                                                                                                                                             |
| `ERR_UNRECOGNIZED_METADATA_FACET`             | `"ERR_UNRECOGNIZED_METADATA_FACET"`             | Fatal    | Unrecognized metadata facet tag encountered in `{ ... }` metadata block (`E036`).                                                                                                                                                                                                                                                                       |
| `ERR_NON_OVERRIDABLE_FACET`                   | `"ERR_NON_OVERRIDABLE_FACET"`                   | Fatal    | Nominal alias derivation attempted to override or re-specify an immutable Tier 1 Definition facet (`E040`, § 6.1 & § 9.1.1).                                                                                                                                                                                                                            |
| `WARN_DIAG_LIMIT_EXCEEDED`                    | `"STVN_DIAG_LIMIT_EXCEEDED"`                    | Warning  | Diagnostic accumulator reached its configured maximum threshold capacity (`W003`); further diagnostics are suppressed.                                                                                                                                                                                                                                  |

### C.4 Discrete Half-Open Interval Semantics ($[minIncl, maxExcl)$)

STVN 2.0.0 enforces half-open interval semantics $[minIncl, maxExcl)$ across all discrete types (`:Int`, `{ #exact } :Float`, `:TimeEpoch`, `:DateTime`):

1. **Upper Bound Exclusivity:** Discrete domains permit `#minIncl` (inclusive lower bound) and `#maxExcl` (exclusive upper bound). The compiler strictly prohibits `#maxIncl` and `#minExcl` on discrete types, emitting `ERR_DISCRETE_BOUND_KIND_PROHIBITED`.
2. **Domain Invariant:** The interval $[minIncl, maxExcl)$ contains all discrete values $x$ satisfying:
   $$minIncl \le x < maxExcl$$
   The total number of admissible points is:
   $$\Delta = maxExcl - minIncl$$
3. **Empty Domain Prohibition:** When $minIncl == maxExcl$, $\Delta = 0$ and the interval contains zero points. The compiler rejects empty interval declarations and emits `ERR_EMPTY_INTERVAL_DOMAIN`.
4. **Continuous Domain Distinctions:** Continuous `:Float` (without `#exact`) represents real numbers and permits all four bound facets: `#minIncl`, `#maxIncl`, `#minExcl`, and `#maxExcl`.

---

## Appendix D: Reference Java-Target ANTLR4 Grammars

This appendix contains the formal reference grammar specifications for STVN: the lexical grammar (`StvnLexer.g4`) and the syntactic grammar (`StvnParser.g4`).

### D.1 Implementation & Portability Notice

These grammar files are explicitly designated as the **Reference Java-Target ANTLR4 Grammars**.

Implementers porting STVN to alternative environments should note the following constraints:

* **Embedded Host-Language Actions & Predicates:** `StvnLexer.g4` incorporates native Java target actions (within `@members` and `FENCE_START`) and a semantic predicate (`{ ... }?` on `FENCE_END`) to maintain an isolated lexical state (`currentFenceTag`) for fenced multi-line string blocks.
* **Non-Java ANTLR Targets:** Targets such as Rust, C++, Go, Python, or TypeScript require adapting the embedded action blocks and semantic predicate expressions to their respective target language APIs.
* **Alternative Parsers:** Implementations utilizing alternative parser engines (e.g., Tree-sitter external scanners) or handwritten recursive descent/Pratt parsers must replicate this dynamic boundary tag validation logic within their custom lexer/scanner state machines.

---

### D.2 Lexer Grammar (`StvnLexer.g4`)

```antlr4
lexer grammar StvnLexer;

@members {
    // Isolated Lexer state to track exact fencing boundaries during Mode transitions
    private String currentFenceTag = "";
    private final java.util.Deque<String> mismatchedNestedTags = new java.util.ArrayDeque<>();

    public String getCurrentFenceTag() {
        return currentFenceTag;
    }

    private static boolean isValidFenceTagChar(int ch) {
        return (ch >= 'a' && ch <= 'z')
            || (ch >= 'A' && ch <= 'Z')
            || (ch >= '0' && ch <= '9')
            || ch == '_'
            || ch == '-';
    }

    private boolean hasMatchingCloseAhead(String tag) {
        int start = _input.index();
        int size = _input.size();
        if (start >= size) {
            return false;
        }
        String rem = _input.getText(org.antlr.v4.runtime.misc.Interval.of(start, size - 1));
        return rem.contains("[" + tag + "]\"\"\"");
    }

    private boolean hasDepthZeroCandidateCloseAhead() {
        int start = _input.index();
        int size = _input.size();
        if (start >= size) {
            return false;
        }
        String rem = _input.getText(org.antlr.v4.runtime.misc.Interval.of(start, size - 1));
        int len = rem.length();
        java.util.Deque<String> nestedStack = new java.util.ArrayDeque<>();
        int i = 0;
        while (i < len) {
            if (rem.startsWith("\"\"\"[", i)) {
                int p = i + 4;
                while (p < len && isValidFenceTagChar(rem.charAt(p))) {
                    p++;
                }
                int tagLen = p - (i + 4);
                if (tagLen >= 1 && tagLen <= 256 && p < len && rem.charAt(p) == ']') {
                    int scan = p + 1;
                    while (scan < len && rem.charAt(scan) == ' ') {
                        scan++;
                    }
                    if (scan < len && (rem.charAt(scan) == '\r' || rem.charAt(scan) == '\n')) {
                        int afterBreak = (rem.charAt(scan) == '\r' && scan + 1 < len && rem.charAt(scan + 1) == '\n')
                            ? scan + 2
                            : scan + 1;
                        String innerTag = rem.substring(i + 4, p);
                        if (rem.indexOf("[" + innerTag + "]\"\"\"", afterBreak) >= 0) {
                            nestedStack.push(innerTag);
                            i = afterBreak;
                            continue;
                        }
                    }
                }
            }
            if (rem.charAt(i) == '[') {
                int closeBracket = rem.indexOf(']', i + 1);
                if (closeBracket > i) {
                    boolean validCloseSpan = true;
                    for (int k = i + 1; k < closeBracket; k++) {
                        char c = rem.charAt(k);
                        if (c == '\r' || c == '\n' || c == '[') {
                            validCloseSpan = false;
                            break;
                        }
                    }
                    if (validCloseSpan && rem.startsWith("\"\"\"", closeBracket + 1)) {
                        String closeTag = rem.substring(i + 1, closeBracket);
                        if (!nestedStack.isEmpty()) {
                            if (closeTag.equals(nestedStack.peek())) {
                                nestedStack.pop();
                            }
                            i = closeBracket + 4;
                            continue;
                        }
                        return true;
                    }
                }
            }
            i++;
        }
        return false;
    }

    private static String stripTrailingSingleLineBreak(String text) {
        if (text.endsWith("\r\n")) {
            return text.substring(0, text.length() - 2);
        }
        if (text.endsWith("\n") || text.endsWith("\r")) {
            return text.substring(0, text.length() - 1);
        }
        return text;
    }
}

// ============================================================================
// 1. STANDARD LEXER RULES
// ============================================================================

SPACE         : [ \r\n]+ -> skip ;
TAB_CHARACTER : '\t'+ -> channel(HIDDEN) ;
COMMENT       : '//' ~[\r\n]* -> channel(HIDDEN) ;

LBRACK : '[' ;
RBRACK : ']' ;
LPAREN : '(' ;
RPAREN : ')' ;
LBRACE : '{' ;
RBRACE : '}' ;
FSLASH : '/' ;

KW_META    : ':meta' ;
KW_DEFS    : ':defs' ;
KW_TYPE    : ':type' ;
KW_BODY    : ':body' ;
KW_INCLUDE : ':include' ;
KW_PACKAGE : ':package' ;
KW_USE     : ':use' ;
KW_STRIP   : '#strip' ;

KW_META_NAME   : '#name' ;
KW_META_DOMAIN : '#domain' ;
KW_META_KIND   : '#kind' ;

KW_KIND_BODY         : '#BODY' ;
KW_KIND_DEFS         : '#DEFS' ;
KW_KIND_BODY_INCLUDE : '#BODY_INCLUDE' ;
KW_KIND_DEFS_INCLUDE : '#DEFS_INCLUDE' ;

KW_EQUATABLE       : '#equatable' ;
KW_COMPARABLE      : '#comparable' ;
KW_PRESERVE_INDENT : '#preserveIndent' ;
KW_MIN_INCL        : '#minIncl' ;
KW_MIN_EXCL        : '#minExcl' ;
KW_MAX_INCL        : '#maxIncl' ;
KW_MAX_EXCL        : '#maxExcl' ;
KW_REGEX           : '#regex' ;
KW_FILTER_INCL     : '#filterIncl' ;
KW_FILTER_EXCL     : '#filterExcl' ;
KW_SIZE            : '#size' ;
KW_UNSIGNED        : '#unsigned' ;
KW_EXACT           : '#exact' ;
KW_MIN_SIZE        : '#minSize' ;
KW_MAX_SIZE        : '#maxSize' ;
KW_INVERTIBLE      : '#invertible' ;
KW_OFFSET          : '#offset' ;
KW_ZONED           : '#zoned' ;
KW_AUDITED         : '#audited' ;

KW_SCALE_S         : '#s' ;
KW_SCALE_MS        : '#ms' ;
KW_SCALE_US        : '#us' ;
KW_SCALE_NS        : '#ns' ;

KW_TUPLE     : ':Tuple' ;
KW_ENUM      : ':Enum' ;
KW_OPTION    : ':Option' ;
KW_EITHER    : ':Either' ;
KW_UNION     : ':Union' ;

KW_TRUE        : '#TRUE' ;
KW_FALSE       : '#FALSE' ;
KW_TRUE_SHORT  : '#T' ;
KW_FALSE_SHORT : '#F' ;

KW_NONE        : '#None' ;
KW_SOME        : '#Some' ;
KW_NONE_SHORT  : '#N' ;
KW_SOME_SHORT  : '#S' ;

KW_LEFT        : '#Left' ;
KW_RIGHT       : '#Right' ;
KW_LEFT_SHORT  : '#L' ;
KW_RIGHT_SHORT : '#R' ;

ATOM_BOOLEAN          : ':Boolean' ;
ATOM_INT              : ':Int' ;
ATOM_FLOAT            : ':Float' ;
ATOM_STRING           : ':String' ;
ATOM_TIME_EPOCH       : ':TimeEpoch' ;
ATOM_DATE_TIME        : ':DateTime' ;

COLL_SEQ               : ':Seq' ;
COLL_SET               : ':Set' ;
COLL_MAP               : ':Map' ;

UNION_TAG_PREFIX : '#' [1-9] [0-9]* ;

TYPE_KEYWORD_BASE  : ':' [a-zA-Z_][a-zA-Z0-9_]* ;
VALUE_KEYWORD_BASE : '#' [a-zA-Z_][a-zA-Z0-9_]* ;
IDENTIFIER   : [a-zA-Z_][a-zA-Z0-9_]* ;

// Base-10, Hexadecimal (0x), Binary (0b), and Octal (0o) match rules
LITERAL_INTEGER : '-'? ('0' [xX] [0-9a-fA-F]+ | '0' [bB] [01]+ | '0' [oO] [0-7]+ | [1-9][0-9]* | '0') ;
LITERAL_FLOAT : '-'? [0-9]+ '.' [0-9]+ ([eE] [-+]? [0-9]+)? ;
LITERAL_STRING_SIMPLE : '"' (~["\\\r\n\t] | '\\' ~[\r\n])* '"' ;

fragment FENCE_TAG_CHAR : [a-zA-Z0-9_-] ;
fragment FENCE_NEWLINE  : '\r\n' | '\r' | '\n' ;

FENCE_START : '"""[' FENCE_TAG_CHAR+ ']' ' '* FENCE_NEWLINE {
    String text = getText();
    int start = text.indexOf('[') + 1;
    int end = text.indexOf(']', start);
    String tag = text.substring(start, end);
    if (tag.length() > 256) {
        setType(MALFORMED_FENCE_OPEN);
        pushMode(MALFORMED_FENCED_STRING);
    } else if (!hasMatchingCloseAhead(tag) && hasDepthZeroCandidateCloseAhead()) {
        setType(MALFORMED_FENCE_OPEN);
        mismatchedNestedTags.clear();
        pushMode(MISMATCHED_FENCED_STRING);
    } else {
        currentFenceTag = tag;
        pushMode(FENCED_STRING);
    }
} ;

PROHIBITED_FENCE_START : '"""->[' ( ~[\r\n"] | '"' ~[\r\n"] | '""' ~[\r\n"] )* FENCE_NEWLINE {
    setType(MALFORMED_FENCE_OPEN);
    pushMode(MALFORMED_FENCED_STRING);
} ;

MALFORMED_FENCE_INLINE : '"""' ~[\r\n]*? '"""' {
    setType(MALFORMED_FENCE_OPEN);
} ;

MALFORMED_FENCE_OPEN : '"""' ( ~[\r\n"] | '"' ~[\r\n"] | '""' ~[\r\n"] )* (FENCE_NEWLINE | EOF) {
    if (!stripTrailingSingleLineBreak(getText()).equals(getText())) {
        pushMode(MALFORMED_FENCED_STRING);
    }
} ;

MALFORMED_FENCE_CLOSE : '[' ~[\r\n\]]* ']"""' ;

// ============================================================================
// 2. ISOLATED LEXER MODES
// ============================================================================

mode FENCED_STRING;

// Semantic Predicate ensures that we only pop the lexer mode if the matching tag is mathematically identical!
FENCE_END : '[' FENCE_TAG_CHAR+ ']"""' { getText().substring(1, getText().length() - 4).equals(currentFenceTag) }? -> popMode ;

FENCE_CONTENT : . ;

mode MALFORMED_FENCED_STRING;

// Consume the closing delimiter on the default channel to return cleanly to DEFAULT_MODE while preserving AST slot arity
MALFORMED_FENCE_END : ('[' ~[\r\n\]]* ']"""' | '"""[' ~[\r\n\]]* ']') -> popMode ;
MALFORMED_BLOCK_END : '"""' -> popMode ;

// Retain body characters for malformedFencedString without cascading syntax errors in DEFAULT_MODE
MALFORMED_FENCE_CONTENT : . ;

mode MISMATCHED_FENCED_STRING;

MISMATCHED_NESTED_OPEN : '"""[' FENCE_TAG_CHAR+ ']' ' '* FENCE_NEWLINE {
    String text = getText();
    int closeBracket = text.indexOf(']');
    String innerTag = text.substring(4, closeBracket);
    if (innerTag.length() <= 256 && hasMatchingCloseAhead(innerTag)) {
        mismatchedNestedTags.push(innerTag);
    }
    setType(MALFORMED_FENCE_CONTENT);
} ;

MISMATCHED_CANDIDATE_END : '[' ~[\r\n[\]]* ']"""' {
    String text = getText();
    String closeTag = text.substring(1, text.length() - 4);
    if (!mismatchedNestedTags.isEmpty()) {
        if (closeTag.equals(mismatchedNestedTags.peek())) {
            mismatchedNestedTags.pop();
        }
        setType(MALFORMED_FENCE_CONTENT);
    } else {
        setType(MALFORMED_FENCE_END);
        popMode();
    }
} ;

MISMATCHED_FENCE_CHAR : . -> type(MALFORMED_FENCE_CONTENT) ;
```

---

### D.3 Parser Grammar (`StvnParser.g4`)

```antlr4
parser grammar StvnParser;

options {
    tokenVocab = StvnLexer;
}

// ============================================================================
// 1. PARSER RULES
// ============================================================================

stvnDocument : LBRACE documentBody RBRACE EOF ;

documentBody : (metaEntry | defsEntry | typeEntry | bodyEntry)* ;

metaEntry : KW_META metaBlock ;
metaBlock : LBRACE metaElement* RBRACE ;
metaElement : metaNameFacet
            | metaDomainFacet
            | metaKindFacet
            | metaUnknownFacet
            ;
metaNameFacet   : KW_META_NAME stringLiteral ;
metaDomainFacet : KW_META_DOMAIN stringLiteral ;
metaKindFacet   : KW_META_KIND metaKindValue ;
metaKindValue   : KW_KIND_BODY | KW_KIND_DEFS | KW_KIND_BODY_INCLUDE | KW_KIND_DEFS_INCLUDE ;
metaUnknownFacet : valueKeyword (value | schemaType)? ;

// Inclusion definitions integrated alongside type structures
defsEntry : KW_DEFS LBRACE defsElement* RBRACE ;

defsElement : includeStmt
            | packageEnclosure
            | useStmt
            | typeDefinition
            | constantDefinition
            ;

packageEnclosure : KW_PACKAGE packagePath LBRACE packageElement* RBRACE ;
packagePath      : typeKeyword | packagePathIllegal ;
packagePathIllegal : typeKeyword FSLASH+ ;
packageElement   : nestedPackageIllegal
                 | useStmt
                 | typeDefinition
                 | constantDefinition
                 ;
nestedPackageIllegal : KW_PACKAGE packagePath LBRACE packageElement* RBRACE ;

useStmt : KW_USE LBRACK useElement* RBRACK ;
useElement : useTarget useOptionsBlock? useAliasBlock? ;
useTarget : typeKeyword | useTargetIllegal ;
useTargetIllegal : typeKeyword FSLASH+ ;
useOptionsBlock : LBRACE useOption* RBRACE ;
useOption       : KW_STRIP standaloneFacetIllegalArg? ;
useAliasBlock   : LBRACE useMapAlias* RBRACE ;
useMapAlias     : typeKeyword typeKeyword | valueKeyword valueKeyword ;

includeStmt       : KW_INCLUDE LBRACK includeElement* RBRACK ;

includeElement    : stringLiteral ;

typeEntry : KW_TYPE (schemaType | metadataMap)? ;
bodyEntry : KW_BODY value? ;

typeDefinition     : typeDefTarget schemaType ;
typeDefTarget      : typeKeyword | reservedKeyword ;
constantDefinition : valueKeyword schemaType value ;

metadataMap    : LBRACE metadataEntry* RBRACE ;

// Enforced structural type verification branches
metadataEntry     : metadataBool | metadataTrait | metadataRange | metadataString | metadataFilter | facetDirective
                  | metadataSize | facetUnsigned | facetExact | facetInvertible | facetTemporalScale | facetTemporalMode
                  | metadataUnknownEntry ;
facetDirective     : KW_STRIP standaloneFacetIllegalArg? ;
metadataBool       : (KW_EQUATABLE | KW_COMPARABLE) metadataValue? ;
metadataTrait      : KW_PRESERVE_INDENT metadataValue? ;
metadataRange      : (KW_MIN_INCL | KW_MAX_INCL | KW_MIN_EXCL | KW_MAX_EXCL) metadataValue ;
metadataString     : KW_REGEX metadataValue ;
metadataFilter     : (KW_FILTER_INCL | KW_FILTER_EXCL) variantList ;
metadataSize       : (KW_SIZE | KW_MIN_SIZE | KW_MAX_SIZE) metadataValue ;
facetUnsigned      : KW_UNSIGNED standaloneFacetIllegalArg? ;
facetExact         : KW_EXACT standaloneFacetIllegalArg? ;
facetInvertible    : KW_INVERTIBLE standaloneFacetIllegalArg? ;
facetTemporalScale : (KW_SCALE_NS | KW_SCALE_US | KW_SCALE_MS | KW_SCALE_S) standaloneFacetIllegalArg? ;
facetTemporalMode  : (KW_OFFSET | KW_ZONED | KW_AUDITED) standaloneFacetIllegalArg? ;
standaloneFacetIllegalArg : booleanLiteral
                          | integerLiteral
                          | floatLiteral
                          | stringLiteral
                          | collectionValue
                          | UNION_TAG_PREFIX
                          | KW_NONE | KW_NONE_SHORT
                          | KW_SOME | KW_SOME_SHORT
                          | KW_LEFT | KW_LEFT_SHORT
                          | KW_RIGHT | KW_RIGHT_SHORT
                          | KW_KIND_BODY | KW_KIND_DEFS | KW_KIND_BODY_INCLUDE | KW_KIND_DEFS_INCLUDE
                          | typeKeyword
                          | reservedKeyword
                          ;
metadataUnknownEntry : unknownFacetKeyword (schemaType | metadataUnknownArg)? ;

metadataUnknownArg : explicitOptionValue
                   | explicitEitherValue
                   | explicitUnionValue
                   | booleanLiteral
                   | integerLiteral
                   | floatLiteral
                   | stringLiteral
                   | facetConstRef
                   | collectionValue
                   ;

unknownFacetKeyword : unknownFacetKeywordStart ( FSLASH IDENTIFIER )* ;

unknownFacetKeywordStart : VALUE_KEYWORD_BASE
                         | UNION_TAG_PREFIX
                         | KW_FALSE | KW_FALSE_SHORT
                         | KW_TRUE  | KW_TRUE_SHORT
                         | KW_NONE  | KW_NONE_SHORT
                         | KW_SOME  | KW_SOME_SHORT
                         | KW_LEFT  | KW_LEFT_SHORT
                         | KW_RIGHT | KW_RIGHT_SHORT
                         | KW_META_NAME | KW_META_DOMAIN | KW_META_KIND
                         | KW_KIND_BODY | KW_KIND_DEFS | KW_KIND_BODY_INCLUDE | KW_KIND_DEFS_INCLUDE
                         ;

variantList    : LBRACK valueKeyword* RBRACK ;

metadataValue  : booleanLiteral
               | integerLiteral
               | floatLiteral
               | stringLiteral
               | facetConstRef
               ;

schemaType : metadataMap? (schemaConstructor | typeKeyword) ;

schemaConstructor : atomicType | collectionType | productType | sumType ;

atomicType : ATOM_BOOLEAN
           | ATOM_INT
           | ATOM_FLOAT
           | ATOM_STRING
           | ATOM_TIME_EPOCH
           | ATOM_DATE_TIME
           ;

collectionType
    : COLL_SEQ LPAREN schemaType* RPAREN
    | COLL_SET LPAREN schemaType* RPAREN
    | COLL_MAP LPAREN schemaType* RPAREN
    ;

productType
    : KW_TUPLE LPAREN schemaType* RPAREN               # TupleType
    ;

sumType : KW_OPTION LPAREN schemaType* RPAREN
        | KW_ENUM enumDef
        | KW_EITHER LPAREN schemaType* RPAREN
        | KW_UNION LPAREN schemaType* RPAREN
        ;

enumDef : LBRACK valueKeyword* RBRACK ;

value : explicitOptionValue
      | explicitEitherValue
      | explicitUnionValue
      | booleanLiteral
      | integerLiteral
      | floatLiteral
      | stringLiteral
      | valueKeyword
      | collectionValue
      ;

collectionValue : listLiteral | mapLiteral | tupleLiteral ;
listLiteral     : LBRACK value* RBRACK ;
mapLiteral      : LBRACE mapEntry* RBRACE ;
mapEntry        : LBRACK value* RBRACK ;
tupleLiteral    : LPAREN value* RPAREN ;

booleanLiteral : KW_TRUE | KW_FALSE | KW_TRUE_SHORT | KW_FALSE_SHORT ;
integerLiteral : LITERAL_INTEGER ;
floatLiteral   : LITERAL_FLOAT ;

explicitOptionValue : KW_NONE | KW_NONE_SHORT | (KW_SOME | KW_SOME_SHORT) value ;
explicitEitherValue : (KW_RIGHT | KW_RIGHT_SHORT) value | (KW_LEFT | KW_LEFT_SHORT) value ;
explicitUnionValue  : UNION_TAG_PREFIX value ;

stringLiteral
    : LITERAL_STRING_SIMPLE  # StringSimple
    | fencedString           # StringFenced
    | malformedFencedString  # StringMalformedFenced
    ;

fencedString : FENCE_START FENCE_CONTENT* FENCE_END ;

malformedFencedString
    : MALFORMED_FENCE_OPEN MALFORMED_FENCE_CONTENT* (MALFORMED_FENCE_END | MALFORMED_BLOCK_END)?
    ;

// Support for slash-delimited pathways
typeKeyword : typeKeywordStart ( FSLASH IDENTIFIER )* ;

typeKeywordStart : TYPE_KEYWORD_BASE ;

reservedKeyword : ATOM_BOOLEAN
                | ATOM_INT
                | ATOM_FLOAT
                | ATOM_STRING
                | ATOM_TIME_EPOCH
                | ATOM_DATE_TIME
                | COLL_SEQ
                | COLL_SET
                | COLL_MAP
                | KW_META
                | KW_DEFS
                | KW_TYPE
                | KW_BODY
                | KW_INCLUDE
                | KW_PACKAGE
                | KW_USE
                | KW_TUPLE
                | KW_ENUM
                | KW_OPTION
                | KW_EITHER
                | KW_UNION
                ;

reservedConstraintOrMetaKeyword
    : KW_SIZE | KW_UNSIGNED | KW_MIN_INCL | KW_MAX_INCL | KW_MIN_EXCL | KW_MAX_EXCL
    | KW_MIN_SIZE | KW_MAX_SIZE | KW_EXACT | KW_EQUATABLE | KW_COMPARABLE | KW_INVERTIBLE
    | KW_PRESERVE_INDENT | KW_REGEX | KW_FILTER_INCL | KW_FILTER_EXCL
    | KW_SCALE_NS | KW_SCALE_US | KW_SCALE_MS | KW_SCALE_S
    | KW_OFFSET | KW_ZONED | KW_AUDITED
    | KW_META_NAME | KW_META_DOMAIN | KW_META_KIND
    ;

reservedFacetKeyword
    : reservedConstraintOrMetaKeyword
    | KW_STRIP
    ;

facetConstRef
    : facetConstRefStart ( FSLASH IDENTIFIER )*
    | booleanLiteral ( FSLASH IDENTIFIER )+
    ;

facetConstRefStart
    : VALUE_KEYWORD_BASE
    | UNION_TAG_PREFIX
    | KW_NONE  | KW_NONE_SHORT
    | KW_SOME  | KW_SOME_SHORT
    | KW_LEFT  | KW_LEFT_SHORT
    | KW_RIGHT | KW_RIGHT_SHORT
    | KW_KIND_BODY | KW_KIND_DEFS | KW_KIND_BODY_INCLUDE | KW_KIND_DEFS_INCLUDE
    ;

valueKeyword : valueKeywordStart ( FSLASH IDENTIFIER )* ;

valueKeywordStart : facetConstRefStart
                  | KW_FALSE | KW_FALSE_SHORT
                  | KW_TRUE  | KW_TRUE_SHORT
                  | reservedConstraintOrMetaKeyword
                  ;
```

## Appendix E: Tripartite Temporal VOP Design Rationale & Mathematical Semantics

This appendix provides the formal design rationale, mathematical models, and Value-Oriented Programming (VOP) proofs underpinning STVN's consolidated tripartite temporal architecture.

---

### E.1 The Fatal Flaw of Temporal Conflation

In distributed systems, data serialization formats that collapse temporal representations into a single string format or epoch integer invariably cause silent data corruption:

1. **The Physical Instant vs. Civil Schedule Paradox:**

* A physical instant $\tau \in \mathbb{R}$ represents an absolute event in the spacetime continuum (for example, "Server CPU tripped at 18:32:01.104Z").
* A civil schedule $(L, Z)$ represents an agreed human appointment in a legal jurisdiction (for example, "Weekly board meeting at 09:00 AM America/New_York on November 15").
* **Conflation Hazard:** If the civil schedule is prematurely converted to UTC epoch time (`14:00 UTC`), any intervening statutory change to daylight saving time rules (or standard time boundaries) permanently desynchronizes the meeting from wall-clock time. Conversely, if a physical log is stored with a time zone name, future changes to that jurisdiction's historical tzdb rules retroactively alter observed physics.

2. **The Ambient Reconciliation Anti-Pattern:**

* Formats lacking schema constraints permit ambiguous ISO strings (for example, `"2026-03-15T08:00:00"` without offset, or `"2026-03-15T08:00:00Z"` when local wall-clock was intended).
* Runtimes compensate with "ambient reconciliation heuristics" (defaulting to machine local timezone, guessing UTC, or silently shifting hours).
* In multi-region microservice meshes, ambient reconciliation produces non-deterministic state drift and silent corruption.

---

### E.2 Making Invalid States Unrepresentable

STVN eliminates temporal ambiguity at compile time by strictly partitioning temporal degrees of freedom into `:TimeEpoch` and `:DateTime`:

$$\mathcal{D}_{\text{temporal}} = \mathcal{D}_{\text{epoch}} \uplus \mathcal{D}_{\text{offset}} \uplus \mathcal{D}_{\text{zoned}} \uplus \mathcal{D}_{\text{audited}}$$

```
┌─────────────────┬─────────────────────────────┬────────────────────────────┬──────────────────────────────────────────────┐
│ Temporal Type   │ Permitted Components        │ Prohibited Components      │ Example Literal Payload                      │
├─────────────────┼─────────────────────────────┼────────────────────────────┼──────────────────────────────────────────────┤
│ :TimeEpoch      │ Unix epoch nanoseconds      │ Zone brackets, ISO strings │ 1773561600000000000                          │
│ :DateTime (Off) │ ISO DateTime + Offset (±/Z) │ Zone Brackets [...]        │ "2026-03-15T08:00:00-05:00"                  │
│ :DateTime (Zon) │ ISO DateTime + Zone [...]   │ Numerical Offset (±/Z)     │ "2026-03-15T08:00:00[America/Chicago]"       │
│ :DateTime (Aud) │ ISO DateTime + Offset +Zone │ None (Consistency Checked) │ "2026-03-15T08:00:00-05:00[America/Chicago]" │
└─────────────────┴─────────────────────────────┴────────────────────────────┴──────────────────────────────────────────────┘
```

1. **Eliminating Redundant Degrees of Freedom in Zoned DateTime:**
   By strictly prohibiting static offsets in zoned `:DateTime`, the developer cannot author a conflicting offset. The physical instant is solely a pure function of $(L, Z, \text{tzdb})$.

2. **Eliminating Jurisdiction Leakage in Offset DateTime & Epoch:**
   By prohibiting zone brackets in offset `:DateTime` and raw `:TimeEpoch`, physical telemetry timestamps remain immutable constants of nature, immune to legal tzdb shifts.

3. **Compiler-Enforced Invariant Assertion in Audited DateTime:**
   For compliance records where both historical offset and jurisdiction must be preserved, the compiler verifies:
   $$\delta \equiv \text{ZoneRules} (Z).\text{getOffset} (L)$$
   If an auditor receives `"2026-03-15T08:00:00-07:00[America/Chicago]"`, the compiler rejects the payload immediately because Chicago observed `-05:00` CDT on that date. The record is mathematically impossible and thus unrepresentable.

---

### E.3 100% Isomorphic Round-Trip Fidelity Proof

Let $\mathcal{T}$ be the set of valid STVN textual expressions, $\mathcal{A}$ be the set of typed STVN AST nodes, $\mathcal{B}$ be the set of zero-copy binary encodings, and $\mathcal{P}$ be the canonical pretty-printer.

**Theorem (Tripartite Isomorphism):**
For every temporal domain type $T \in \{ \text{Epoch}, \text{Offset}, \text{Zoned}, \text{Audited} \}$ and every valid source text $t \in \mathcal{T}_T$:
$$\mathcal{P} (\mathcal{D} (\mathcal{E} (\text{Parse} (t)))) \equiv t$$
where $\text{Parse}: \mathcal{T} \to \mathcal{A}$, $\mathcal{E}: \mathcal{A} \to \mathcal{B}$, and $\mathcal{D}: \mathcal{B} \to \mathcal{A}$.

**Proof:**

1. **Injectivity of $\text{Parse}$ ($\text{Parse}: \mathcal{T} \to \mathcal{A}$):**

- *Epoch:* For scale width $w \in \{64, 128\}$ ($w = 128$ for `#ns`; $w = 64$ for `#us`, `#ms`, `#s`), $t \in \mathcal{T}_{\text{Epoch}(w)}$ is an arbitrary-precision integer scalar $n \in [-2^{w-1}, 2^{w-1})$. The mapping $n \mapsto \text{StvnTimeEpoch}(n, \text{scale})$ is a bijection between lexical integers and Canonical IR nodes.
- *Offset:* $t \in \mathcal{T}_{\text{Offset}}$ conforms to $L \cdot \delta$ where $L$ is a local ISO datetime and $\delta \in [-18:00, +18:00]$. Since zone brackets are rejected, $\text{Parse}$ extracts $(L, \delta)$ bijectively.
- *Zoned:* $t \in \mathcal{T}_{\text{Zoned}}$ conforms to $L \cdot [Z]$ where $Z$ is a validated IANA identifier. Because numeric offsets are syntactically prohibited, $\text{Parse}$ extracts $(L, Z)$ bijectively.
- *Audited:* $t \in \mathcal{T}_{\text{Audited}}$ conforms to $L \cdot \delta \cdot [Z]$ with $\delta = \text{ZoneRules} (Z).\text{getOffset} (L)$. $\text{Parse}$ preserves $(L, \delta, Z)$ verbatim after consistency verification.
- Thus, no temporal component is dropped or synthesized. $\text{Parse}$ is strictly injective across all four domains.

2. **Injectivity of Binary Codec ($\mathcal{E}: \mathcal{A} \to \mathcal{B}$ and $\mathcal{D}: \mathcal{B} \to \mathcal{A}$):**

- *Epoch:* $\mathcal{E} (\text{StvnTimeEpoch} (n, \text{scale})) = \text{int}W\text{\_to\_be} (n)$ ($W \in \{64, 128\}$). $\mathcal{D} (\text{be\_to\_int}W (b)) = n$. By two's-complement bijection, $\mathcal{D} (\mathcal{E} (a)) = a$.
- *Offset:* $\mathcal{E} (\text{StvnOffsetNode} (L, \delta)) = (\text{i64} (L_{\text{nanos}}), \text{i32} (\delta_{\text{seconds}}))$. $\mathcal{D}$ reconstructs $(L, \delta)$ exactly without rounding or timezone transformation.
- *Zoned:* $\mathcal{E} (\text{StvnZonedNode} (L, Z)) = (\text{i64} (L_{\text{nanos}}), \text{u16} (Z_{\text{id}}))$ where $Z_{\text{id}}$ is the dictionary pool index. $\mathcal{D}$ resolves $\text{Dictionary}[Z_{\text{id}}] = Z$ and reconstructs $(L, Z)$.
- *Audited:* $\mathcal{E} (\text{StvnAuditedNode} (L, \delta, Z)) = (\text{i64} (L_{\text{nanos}}), \text{i32} (\delta_{\text{seconds}}), \text{u16} (Z_{\text{id}}))$. $\mathcal{D}$ reconstructs $(L, \delta, Z)$ identically.
- Thus, $\mathcal{D} \circ \mathcal{E} = \text{id}_{\mathcal{A}}$.

3. **Canonical Printing $\mathcal{P}$ ($\mathcal{P}: \mathcal{A} \to \mathcal{T}$):**

- For every AST node $a \in \mathcal{A}_T$, $\mathcal{P} (a)$ emits the normalized ISO-8601 string or numeric literal according to the canonical STVN formatting invariants (§ 10.5).
- Because $t \in \mathcal{T}$ is already canonical, $\mathcal{P} (a) \equiv t$.

Combining (1), (2), and (3):
$$\mathcal{P} (\mathcal{D} (\mathcal{E} (\text{Parse} (t)))) \equiv \mathcal{P} (\mathcal{D} (\mathcal{E} (a))) \equiv \mathcal{P} (a) \equiv t$$
The round-trip pipeline preserves all temporal coordinates with zero data loss and 100% isomorphic round-trip fidelity. $\blacksquare$

---

### E.4 Audit & Legal Compliance in Regulated Domains

In high-assurance industries (financial trade execution under SEC Rule 613 / MiFID II RTS 25, pharmaceutical clinical trials under FDA 21 CFR Part 11, and cross-border tax compliance):

1. **The Non-Repudiation Requirement:** An organization must prove not only *what UTC time* an order was matched, but *what local wall-clock and statutory jurisdiction* governed the trading desk at that instant.
2. **Historical Immunity:** If an international body alters the timezone definition for a region retroactively 10 years later, an audited financial record stored as audited `:DateTime` retains both the observed offset ($-05:00$) and the recorded jurisdiction (`America/Chicago`). Discrepancies between historical rules and new definitions can be audited explicitly without corrupting the historical ledger.

---

### E.5 DST Spring-Forward Gap & Ambiguity Calculus

During daylight saving time transitions:

1. **Spring-Forward Gap (Non-Existent Civil Time):**
   Clocks jump forward (for example, from `02:00:00` to `03:00:00`). The interval $[02:00:00, 03:00:00)$ does not exist on the local civil timeline.

* **STVN Rule:** Any zoned or audited `:DateTime` literal specifying a time within this gap is rejected at compile time:
  $$\text{ZoneRules} (Z).\text{getValidOffsets} (L) = \emptyset \implies \text{Fatal Diagnostic } (E022)$$

2. **Fall-Back Overlap (Ambiguous Civil Time):**
   Clocks repeat an hour (for example, from `02:00:00` back to `01:00:00`).

* In zoned `:DateTime`, the local time resolves unambiguously to the earlier offset by default under standard JSR-310 transition rules.
* In audited `:DateTime`, the explicit offset ($\delta = -05:00$ vs $\delta = -06:00$) completely eliminates ambiguity, recording the exact historical occurrence.

---

## Appendix F: Module Ingestion, Import Aliasing, and Collision Resolution Catalogue

This appendix provides concrete, unambiguous STVN source documents demonstrating each namespace ingestion and collision resolution pathway defined in Section 4.

---

### F.1 Scenario 1: Local Priority Eviction

A local definition in `:defs` takes precedence over an imported raw identifier. The imported raw name is evicted, and downstream types bind to the local definition.

```stvn
{
  // Module A: network_base.network.stvn_d
  :meta {
    #name "network_base"
    #domain "network"
    #kind #DEFS
  }
  :defs {
    :Port { #unsigned #size 16 #minIncl 1 #maxExcl 1025 } :Int
  }
}
```

```stvn
{
  // Main Document: local_override.network.stvn_i
  :meta {
    #name "local_override"
    #domain "network"
    #kind #BODY_INCLUDE
  }
  :defs {
    :include [ "network_base.network.stvn_d" ]

    // LOCAL DEFINITION: Evicts imported :Port from network_base.stvn_d
    :Port { #unsigned #size 16 #minIncl 1025 } :Int

    :ServerConfig :Tuple(:Port)
  }

  :type :ServerConfig
  :body (8080)
  // Binds to local :Port (1025..65535). network_base :Port is evicted.
}
```

---

### F.2 Scenario 2: Asymmetric Ingestion (Alias vs. Raw)

Module A exports `:HostName` inside `:package :net/dns`, which the importing document aliases to `:RemoteHost` via `:use`. Module B exports unpackaged `:HostName` raw. The raw slot `:HostName` binds to Module B, while Module A's type is accessed through `:RemoteHost`.

```stvn
{
  // Module A: dns_types.network.stvn_d
  :meta {
    #name "dns_types"
    #domain "network"
    #kind #DEFS
  }
  :defs {
    :package :net/dns {
      :HostName { #maxSize 64 #regex "^[a-z.]+$" } :String
    }
  }
}
```

```stvn
{
  // Module B: system_types.system.stvn_d
  :meta {
    #name "system_types"
    #domain "system"
    #kind #DEFS
  }
  :defs {
    :HostName { #minSize 16 #maxSize 16 #regex "^[A-Z0-9_-]+$" } :String
  }
}
```

```stvn
{
  // Main Document: asymmetric_mapping.network.stvn_i
  :meta {
    #name "asymmetric_mapping"
    #domain "network"
    #kind #BODY_INCLUDE
  }
  :defs {
    // Pure physical ingestion of both definition modules
    :include [
      "dns_types.network.stvn_d"
      "system_types.system.stvn_d"
    ]

    // Scoped lexical alias maps :net/dns/HostName -> :RemoteHost while raw :HostName binds to system_types
    :use [ :net/dns { :HostName :RemoteHost } ]

    :NetworkRoute :Tuple(:RemoteHost :HostName)
  }

  :type :NetworkRoute
  :body (
    "api.service.internal" // :RemoteHost (:net/dns/HostName)
    "HOST-NODE-01-SEC"     // :HostName   (system_types)
  )
}
```

---

### F.3 Scenario 3: Dual Ingestion (Alias vs. Alias)

Module A and Module B both export `:Status` inside their respective `:package` namespaces. The importing document ingests both modules via pure `:include` and binds distinct local aliases via `:use`. Bare `:Status` remains unbound in root scope.

```stvn
{
  // Module A: network_status.network.stvn_d
  :meta {
    #name "network_status"
    #domain "network"
    #kind #DEFS
  }
  :defs {
    :package :net/conn {
      :Status :Enum[#CONNECTED #DISCONNECTED #CONNECTING]
    }
  }
}
```

```stvn
{
  // Module B: database_status.database.stvn_d
  :meta {
    #name "database_status"
    #domain "database"
    #kind #DEFS
  }
  :defs {
    :package :db/engine {
      :Status :Enum[#ONLINE #OFFLINE #READ_ONLY #FAILOVER]
    }
  }
}
```

```stvn
{
  // Main Document: dual_alias.database.stvn_i
  :meta {
    #name "dual_alias"
    #domain "database"
    #kind #BODY_INCLUDE
  }
  :defs {
    :include [
      "network_status.network.stvn_d"
      "database_status.database.stvn_d"
    ]

    // Both packaged :Status types map to distinct local identifiers via :use
    :use [
      :net/conn  { :Status :NetworkStatus }
      :db/engine { :Status :DbStatus }
    ]

    :SystemState :Tuple(:NetworkStatus :DbStatus)
  }

  :type :SystemState
  :body (
    #CONNECTED // Bound to :NetworkStatus (:net/conn/Status)
    #ONLINE    // Bound to :DbStatus      (:db/engine/Status)
  )

  // NOTE: A bare reference to ':Status' anywhere in this file is a fatal
  // compile error (E030) because neither package stripped ':Status' into root scope.
}
```

---

### F.4 Scenario 4: Unmitigated Raw vs. Raw Collision (Compiler Rejection)

Two modules export the identical raw identifier `:Config` without alias mapping. The conflict cannot be resolved automatically, so the compiler rejects the file at the closing brace of `:defs` with diagnostic `E006` (`NAMESPACE_COLLISION`).

```stvn
{
  // Module A: app_config.config.stvn_d
  :meta {
    #name "app_config"
    #domain "config"
    #kind #DEFS
  }
  :defs {
    :Config :Tuple({ #maxSize 128 } :String { #unsigned #size 16 } :Int)
  }
}
```

```stvn
{
  // Module B: db_config.config.stvn_d
  :meta {
    #name "db_config"
    #domain "config"
    #kind #DEFS
  }
  :defs {
    :Config :Tuple({ #maxSize 256 } :String { #maxSize 64 } :String { #unsigned } :Int)
  }
}
```

```stvn
{
  // Main Document: unmitigated_collision.config.stvn_i (FATAL REJECTION)
  :meta {
    #name "unmitigated_collision"
    #domain "config"
    #kind #BODY_INCLUDE
  }
  :defs {
    :include [ "app_config.config.stvn_d" ]
    :include [ "db_config.config.stvn_d" ]
    // FATAL: Raw ':Config' collides with app_config ':Config'

    :App :Tuple(:Config)
  }
  // <-- Gate Execution fails here: Throws E006 (NAMESPACE_COLLISION)

  :type :App
  :body (("localhost" 8080))
}
```

---

### F.5 Scenario 5: Single-Import Violation (Compiler Rejection)

A file path string literal may appear in `:include` only once per `:defs` block. Duplicate inclusions of the identical path fail immediately with diagnostic `E005` (`DUPLICATE_MODULE_IMPORT`).

```stvn
{
  // Main Document: duplicate_import.network.stvn_i (FATAL REJECTION)
  :meta {
    #name "duplicate_import"
    #domain "network"
    #kind #BODY_INCLUDE
  }
  :defs {
    :include [ "network_base.network.stvn_d" ]
    // FATAL: "network_base.network.stvn_d" is already imported in this :defs block.
    // Every module path string literal may appear at most once per :defs section.
    :include [ "network_base.network.stvn_d" ]
  }
  // <-- Gate Execution fails: Throws E005 (DUPLICATE_MODULE_IMPORT)

  :type { #unsigned #size 16 } :Int
  :body 8080
}
```

---

### F.6 Scenario 6: Namespaced and Path-Delimited Identifier Ingestion

Hierarchical, slash-delimited type identifiers (for example, `:aws/s3/BucketName`) ingested via pure `:include` can be consumed raw by full FQNI or bound to flat local aliases via `:use` (§ 9.1.2).

```stvn
{
  // Module: cloud_services.cloud.stvn_d
  :meta {
    #name "cloud_services"
    #domain "cloud"
    #kind #DEFS
  }
  :defs {
    :aws/s3/BucketName { #minSize 3 #maxSize 63 #regex "^[a-z0-9.-]{3,63}$" } :String
    :azure/blob/Container { #minSize 3 #maxSize 63 #regex "^[a-z0-9-]{3,63}$" }  :String
  }
}
```

```stvn
{
  // Main Document: path_aliasing.cloud.stvn_i
  :meta {
    #name "path_aliasing"
    #domain "cloud"
    #kind #BODY_INCLUDE
  }
  :defs {
    // Ingest module via pure :include, consume AWS FQNI directly, and bind Azure alias via :use
    :include [ "cloud_services.cloud.stvn_d" ]
    :use [ :azure/blob { :Container :AzureContainer } ]

    :StorageTargets :Tuple(:aws/s3/BucketName :AzureContainer)
  }

  :type :StorageTargets
  :body (
    "prod-telemetry-archive-2026" // :aws/s3/BucketName (Raw FQNI path token)
    "backup-container-east"       // :AzureContainer (Lexically aliased from :azure/blob/Container)
  )
}
```

---

## Appendix G: Canonical Transitive Reachability & Hermetic Self-Containment

### G.1 Transitive Reachability Invariant

Canonical STVN output MUST be hermetically self-contained. Any nominal type or constant symbol referenced directly or transitively from the document root `:type` or `:body` MUST be retained in the `:defs` block.

Serializers execute a worklist reachability algorithm:

1. **Seed:** Initialize the worklist $W$ with nominal symbols appearing in root `:type` and constant values referenced in root `:body`.
2. **Expand:** Dequeue each symbol $s \in W$, resolve its definition AST, and inspect all nested nominal references in its schema constructor or default payload. For every unvisited referenced symbol $s'$, mark $s'$ visited and enqueue $s'$ into $W$.
3. **Cycle Guard:** Maintain a visited set $V$ to guarantee termination on mutually recursive nominal types.
4. **Prune:** Discard all declarations from the module whose identifiers do not belong to $V$.

### G.2 Universal Alias Desugaring

Local aliases established by `:use` directives (`{ #strip }` and `{ :Orig :Local #ORIG #LOCAL }`) are scoped lexical sugar (§ 9.1.2). Canonical serializers MUST desugar local `:use` aliases into their Fully Qualified Nominal Identifiers (FQNIs).

Canonical documents MUST NOT emit `:package` or `:use` wrappers in `:defs`. Every retained type definition MUST be emitted under its canonical FQNI.

### G.3 Dead-Code Pruning & Topological Order

Definitions not present in the transitive reachability set are dead code. Serializers MUST eliminate dead code from canonical output.

Retained definitions MUST be ordered topologically using depth-first search post-order traversal. Each dependency MUST precede its dependents in the output `:defs` block. In lowered canonical output (`.stvn_d`, `.stvn_bd`, `AstPrettyPrinter`, `AstCompactPrinter`, and `StvnSchemaFlattener`), retained nominal `:Type` definitions are emitted first in deterministic topological order (with lexicographical FQNI tie-breaking across independent components), followed by retained `#CONST` definitions in lexicographical FQNI order, ensuring every `:Type` precedes every `#CONST` that depends on it.

```stvn
{
  // Source Document (with local aliases, packages, and dead code):
  :defs {
    :package :com/example/finance {
      :Transaction :Tuple({ #size 64 } :Int :Float)
      :CreationTime { #size 64 } :Int
    }
    :use [ :com/example/finance { :Transaction :LocalTx } ]
    :A :String
    :T :Tuple(:LocalTx :A)
  }
  :type :T
  :body (
    (1001 49.99)
    "a"
  )
}
```

```stvn
{
  // Canonical Output (desugared, pruned, topologically ordered):
  :defs {
    :com/example/finance/Transaction :Tuple({ #size 64 } :Int :Float)
    :A :String
    :T :Tuple(:com/example/finance/Transaction :A)
  }
  :type :T
  :body (
    (1001 49.99)
    "a"
  )
}
```
