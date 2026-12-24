# STVN Core SDK (`stvnadore-core`)

[![STVN Core SDK](https://img.shields.io/badge/STVN-2.1.0-blue.svg)](https://github.com/chaotic3quilibrium/stvnadore-core/blob/main/docs/architecture/01_STVN_SPECIFICATION_OVERVIEW.md)
[![Java Version Compatibility](https://img.shields.io/badge/Java-21-orange.svg)](https://openjdk.org/projects/jdk/21/)
[![Build Verification Status](https://img.shields.io/badge/Tests-2,637%20Passed-green.svg)](https://github.com/chaotic3quilibrium/stvnadore-core/blob/main/src/test/java/org/stvnadore/core/)
[![Null Safety](https://img.shields.io/badge/NullMarked-Tier%201%20Soundness-brightgreen.svg)](https://github.com/chaotic3quilibrium/stvnadore-core/blob/main/docs/architecture/SOUNDNESS_BOUNDARIES.md)

`stvnadore-core` is the high-performance, strongly typed value notation (STVN) engine and SDK for Java 21. Tailored for safety-critical environments demanding zero-copy binary serialization, orthogonal scalar foundations, algebraic type safety, deterministic content-addressable storage (CAS) fingerprinting, and value-oriented programming (VOP) models, `stvnadore-core` eliminates reference nulls and uninitialized states at compile-time and serialization boundaries.

The engine is 100% feature-complete, zero-warning compliant (`-Xlint:all -Werror`), and validated against a comprehensive test verification suite spanning 106 test classes and 2,637+ tests covering structural schema hashing, zero-trust binary negotiation, arbitrary bit-width integers, tripartite temporal models, transitive enum subset filtering, canonical pure-IR lowering, and POJO-free record marshalling.

---

- Version: 2.1.0 - 2026.12.24

---

**Table of Contents**

<!-- TOC -->
* [STVN Core SDK (`stvnadore-core`)](#stvn-core-sdk-stvnadore-core)
  * [Installation](#installation)
  * [Canonical Architecture Specifications](#canonical-architecture-specifications)
  * [Quick Start: Record Marshalling & Compilation](#quick-start-record-marshalling--compilation)
    * [1. Define Your Target Record Profile](#1-define-your-target-record-profile)
    * [2. Execute Bidirectional Marshalling](#2-execute-bidirectional-marshalling)
    * [3. Monadic Compilation with Diagnostic Accumulation](#3-monadic-compilation-with-diagnostic-accumulation)
    * [4. Transitive Enum Subset Filtering & Validation](#4-transitive-enum-subset-filtering--validation)
    * [Expected STVN String Output Format](#expected-stvn-string-output-format)
  * [The Seven Core Architectural Pillars](#the-seven-core-architectural-pillars)
    * [1. Dual-Track Syntax & Strict Product Demarcation](#1-dual-track-syntax--strict-product-demarcation)
    * [2. Value-Oriented Immutability & CAS Fingerprinting](#2-value-oriented-immutability--cas-fingerprinting)
    * [3. Arbitrary Bit-Width Numeric Systems](#3-arbitrary-bit-width-numeric-systems)
    * [4. Tripartite Temporal Architecture](#4-tripartite-temporal-architecture)
    * [5. Algebraic Sum Types & Sealed Interface Marshalling](#5-algebraic-sum-types--sealed-interface-marshalling)
    * [6. Monadic Diagnostic Accumulation & Error Recovery](#6-monadic-diagnostic-accumulation--error-recovery)
    * [7. Zero-Copy Protocol Engine & High-Bit Masking](#7-zero-copy-protocol-engine--high-bit-masking)
  * [9-Pathway Binary Wire Specification](#9-pathway-binary-wire-specification)
    * [Control Byte Wire Resolution Matrix](#control-byte-wire-resolution-matrix)
    * [Tripartite Temporal Binary Memory Layouts](#tripartite-temporal-binary-memory-layouts)
  * [Build & Verification](#build--verification)
    * [Execute Test Suite](#execute-test-suite)
    * [Synchronize Shared Fixtures & IR Snapshots](#synchronize-shared-fixtures--ir-snapshots)
    * [Compiler Quality Invariants](#compiler-quality-invariants)
* [Support](#support)
  * [License](#license)
    * [GNU AFFERO GENERAL PUBLIC LICENSE](#gnu-affero-general-public-license)
    * [REALLY HATE the GNU AFFERO GENERAL PUBLIC LICENSE, a.k.a. AGPLv3?](#really-hate-the-gnu-affero-general-public-license-aka-agplv3)
    * [FYI, I'd prefer to move stvnadore-core to an Apache 2.0 license](#fyi-id-prefer-to-move-stvnadore-core-to-an-apache-20-license)
    * [I'm not looking to win the lottery, I just don't want to work for free](#im-not-looking-to-win-the-lottery-i-just-dont-want-to-work-for-free)
* [Version History](#version-history)
  * [v2.1.0](#v210)
  * [v2.0.1](#v201)
  * [v2.0.0](#v200)
<!-- TOC -->

---

## Installation

Add the following Maven dependency to your `pom.xml`:

```xml
<dependency>
    <groupId>io.github.chaotic3quilibrium</groupId>
    <artifactId>stvnadore-core</artifactId>
    <version>2.1.0</version>
</dependency>
```

**Java 21 Prerequisite:** `stvnadore-core` requires OpenJDK 21 or higher and provides a full JPMS module descriptor (`module org.stvnadore.core`).

---

## Canonical Architecture Specifications

The formal specifications governing the STVN grammar, CAS topology, binary protocols, and IDE integration are located in `docs/architecture/`:

1. [01_STVN_SPECIFICATION_OVERVIEW.md](https://github.com/chaotic3quilibrium/stvnadore-core/blob/main/docs/architecture/01_STVN_SPECIFICATION_OVERVIEW.md) — Dual-track grammar, Canonical IR records, algebraic sum/product types, and arbitrary bit-widths.
2. [02_CONTENT_ADDRESSABLE_STORAGE_REGISTRY.md](https://github.com/chaotic3quilibrium/stvnadore-core/blob/main/docs/architecture/02_CONTENT_ADDRESSABLE_STORAGE_REGISTRY.md) — 2/64 filesystem CAS sharding, Pure-STVN `0x87` (`repo_api_v1.stvn_repo.stvn_d`) control-plane REST contracts, PostgreSQL/H2 3-table catalog & wire-hash DDL, `StvnCatalogSchemaValidator`, and `.stvn_di -> .stvn_d` pretty projection.
3. [03_BINARY_ENCODING_AND_ZERO_TRUST.md](https://github.com/chaotic3quilibrium/stvnadore-core/blob/main/docs/architecture/03_BINARY_ENCODING_AND_ZERO_TRUST.md) — Byte 4 1:3:4 control byte architecture, Strategy `0x07` zero-trust verification, and tripartite temporal binary layouts.
4. [04_INTELLIJ_PLUGIN_INTEGRATION.md](https://github.com/chaotic3quilibrium/stvnadore-core/blob/main/docs/architecture/04_INTELLIJ_PLUGIN_INTEGRATION.md) — Grammar-Kit PSI tree, EDT discipline, sub-token diagnostic annotator, VOP hermetic projection actions, and 3-scope Namespace Dependencies Browser.
5. [SOUNDNESS_BOUNDARIES.md](https://github.com/chaotic3quilibrium/stvnadore-core/blob/main/docs/architecture/SOUNDNESS_BOUNDARIES.md) — Nullability invariants, Tier 1 soundness, and JSpecify 1.0.0 boundary definitions.
6. [STVN_LANGUAGE_SPEC.md](https://github.com/chaotic3quilibrium/stvnadore-core/blob/main/docs/architecture/STVN_LANGUAGE_SPEC.md) — The complete data grammar specification.

---

## Quick Start: Record Marshalling & Compilation

`stvnadore-core` provides [StvnMapper](https://github.com/chaotic3quilibrium/stvnadore-core/blob/main/src/main/java/org/stvnadore/core/mapper/StvnMapper.java) to map Java 21 `record` classes to and from STVN representations symmetrically. The following example demonstrates record serialization, deserialization, arbitrary bit-width validation, and canonical string generation.

### 1. Define Your Target Record Profile

Use metadata annotations to declare structural and range constraints directly on your record components:

```java
package org.stvnadore.core.example;

import org.stvnadore.core.annotations.StvnBits;
import org.stvnadore.core.annotations.StvnInt;
import org.stvnadore.core.annotations.StvnString;

import java.math.BigInteger;
import java.util.Optional;

public record UserProfile(
    @StvnString(minSize = 1, maxSize = 64) String username,
    @StvnInt(minIncl = 18, maxIncl = 150) int age,
    @StvnBits(value = 49, unsigned = true) BigInteger accountId,
    Optional<String> bio
) {
}
```

### 2. Execute Bidirectional Marshalling

```java
import org.stvnadore.core.StvnCompiler;
import org.stvnadore.core.ir.StvnDocument;
import org.stvnadore.core.ir.StvnSchema;
import org.stvnadore.core.ir.StvnValue;
import org.stvnadore.core.mapper.StvnMapper;

import java.math.BigInteger;
import java.util.Optional;

public class Demonstration {
  public static void main(String[] args) {
    // 1. Compile nominal positional Tuple schema matching UserProfile components
    var schemaDoc = StvnCompiler.compile("""
        {
          :meta {
            #name "user_profile"
            #domain "identity"
            #kind #BODY
          }
          :defs {
            :Username { #minSize 1 #maxSize 64 } :String
            :Age { #minIncl 18 #maxExcl 151 } :Int
            :AccountId { #unsigned #size 49 } :Int
            :UserProfile :Tuple( :Username :Age :AccountId :Option( :String ) )
          }
          :type :UserProfile
          :body ( "placeholder" 18 0 #None )
        }
        """, "user_profile.identity.stvn").orElseThrow();
    var schema = schemaDoc.requireRootType();

    // 2. Instantiate Java 21 Record
    var profile = new UserProfile(
        "stvn_engineer",
        28,
        BigInteger.valueOf(500_000_000_000L),
        Optional.of("Zero-copy zero-null VOP specialist")
    );

    // 3. Serialize Record to STVN IR
    StvnValue stvnValue = StvnMapper.toValue(profile, schema).orElseThrow();

    // 4. Assemble pure-IR StvnDocument and generate deterministic canonical STVN text
    var outputDoc = new StvnDocument(
        schemaDoc.meta(),
        schemaDoc.defs(),
        Optional.of(schema),
        Optional.of(stvnValue),
        schemaDoc.hasDefsSection(),
        schemaDoc.hasIncludes()
    );
    String canonicalStvn = StvnCompiler.toCanonicalString(outputDoc);
    System.out.println("Canonical STVN Output:");
    System.out.println(canonicalStvn);

    // 5. Compute cryptographic SHA-256 CAS fingerprint
    byte[] casFingerprint = StvnCompiler.computeCasFingerprint(outputDoc);
    System.out.printf("CAS SHA-256: %s%n", java.util.HexFormat.of().formatHex(casFingerprint));

    // 6. Deserialize STVN IR back into a strongly typed Java 21 Record
    StvnDocument parsedDoc = StvnCompiler.compile(canonicalStvn, "user_profile.identity.stvn").orElseThrow();
    UserProfile restored = StvnMapper.fromValue(parsedDoc.requirePayload(), UserProfile.class, schema).orElseThrow();

    assert restored.username().equals("stvn_engineer");
    assert restored.age() == 28;
    assert restored.accountId().equals(BigInteger.valueOf(500_000_000_000L));

    // 7. Compile & Validate Transitive Enum Subsets (#filterIncl / #filterExcl)
    var subsetDoc = StvnCompiler.compile("""
        {
          :defs {
            :Status :Enum [ #Pending #Active #Suspended #Deleted ]
            :ActiveStatus { #filterIncl [ #Active #Suspended ] } :Status
            :ReadyStatus { #filterIncl [ #Active ] } :ActiveStatus
          }
          :type :ReadyStatus
          :body #Active
        }
        """).orElseThrow();
    var subset = (StvnSchema.EnumSubsetSchema) subsetDoc.requireRootType();
    assert subset.activeVariants().contains("#Active");
    assert !subset.activeVariants().contains("#Deleted");
  }
}
```

### 3. Monadic Compilation with Diagnostic Accumulation

For language servers, tooling, and batch pipelines, `StvnCompiler.compileToResult()` accumulates all diagnostics without throwing runtime exceptions:

```java
var result = StvnCompiler.compileToResult(sourceCode);
if (result.isSuccess()) {
  StvnDocument doc = result.orElseThrow();
  // Process verified Canonical IR document...
} else {
  for (var diagnostic : result.diagnostics()) {
      System.err.printf(
          "[%s] Line %d:%d (Offset %d..%d): %s (Code: %s)%n",
          diagnostic.severity(),
          diagnostic.line(),
          diagnostic.column(),
          diagnostic.startOffset(),
          diagnostic.endOffset(),
          diagnostic.message(),
          diagnostic.errorCode().orElse("UNSPECIFIED")
      );
   }
}
```

### 4. Transitive Enum Subset Filtering & Validation

`stvnadore-core` natively supports transitive enum subset derivation via inclusive (`#filterIncl`) and exclusive (`#filterExcl`) facets:

```stvn
// enum_subset.workflow.stvn
{
  :meta {
    #name "enum_subset"
    #domain "workflow"
    #kind #BODY
  }
  :defs {
    :Status :Enum [ #Pending #Active #Suspended #Deleted ]
    :WorkingStatus { #filterExcl [ #Deleted ] } :Status
    :ImmediateStatus { #filterIncl [ #Pending #Active ] } :WorkingStatus
  }
  :type :ImmediateStatus
  :body #Active
}
```

The compiler enforces monotonic narrowing ($Child \subset Parent \subset Root$), relative root declaration ordering, non-empty variant guarantees, and zero-copy root-relative ordinal encoding across the wire format.

### Expected STVN String Output Format

```stvn
// user_profile.identity.stvn
{:meta{#name "user_profile" #domain "identity" #kind #BODY}:defs{:AccountId{#unsigned #size 49}:Int :Age{#minIncl 18 #maxExcl 151}:Int :Username{#minSize 1 #maxSize 64}:String :UserProfile :Tuple(:Username :Age :AccountId :Option(:String))}:type :UserProfile:body("stvn_engineer" 28 500000000000 #S "Zero-copy zero-null VOP specialist")}
```

---

## The Seven Core Architectural Pillars

### 1. Dual-Track Syntax & Strict Product Demarcation

STVN strictly segregates the lexical and semantic namespaces of types and values:

* **Type Constructors (`:`)**: The colon prefix sigil is reserved exclusively for type constructors, annotations, and module keywords (e.g., `:meta`, `:type`, `:defs`, `:Boolean`, `:String`, `:Tuple`, `:Union`).
* **Value Tokens & Constants (`#`)**: The hash prefix sigil is reserved for literal values, sum type algebraic tags, enum constants, and value constants in `:defs` (e.g., `#TRUE`, `#Some`, `#Left`, `#HTTP`, `#MAX_RETRY`).
* **Path-Delimited Identifiers**: Identifiers support forward-slash namespaces in both type space (`:net/http/Status`) and value space (`#net/http/OK`), modularized via `:package` enclosures and lexical `:use` projections (supporting 1-to-many VOP nominal rebranding while enforcing coordinate-pinned `E005` duplicate-import and `E006` collision diagnostics).
* **Symmetric Source & IR Formatting (`StvnSourceFormatter` & `AstPrettyPrinter`)**: Enforces 2-space indentation, comment-preserving canonical `:meta` and 5-tier facet sorting, and strict bracket symmetry across single-line (`[key value]`) and multi-line (`[` / `key` / `value` / `]`) `:Map` entries.
* **Typed Constants in `:defs` (VOP Law 2)**: Immutably binds compile-time constants to nominal types or unadorned bootstrap scalars (`:Port { #unsigned #size 16 #minIncl 1 } :Int` followed by `#PORT :Port 8080`).
* **Bare Variant Syntax vs. Strict Product Demarcation**: Sum variants apply directly to trailing values without function parentheses (`#Some 42`). Parentheses `( ... )` in STVN are strictly and exclusively product constructors (`:Tuple`). Parenthesizing a scalar variant (e.g., `#Some ( 42 )` for `:Option( { #unsigned } :Int )`) triggers a fatal `MalformedPayloadException`.

### 2. Value-Oriented Immutability & CAS Fingerprinting

Data models represent pure, immutable values:

* **Deterministic Sequenced Ordering**: Collections in the Canonical IR (`StvnSeq`, `StvnSet`, and `StvnMap` in `org.stvnadore.core.ir.StvnValue`) preserve deterministic insertion order using deeply immutable unmodifiable lists.
* **Invertible Bidirectional Maps (`{ #invertible } :Map`)**: Enforces dual-set uniqueness: all keys must be unique **and** all values must be unique. Duplicate values trigger `E018` (`INVERTIBLE_MAP_DUPLICATE`).
* **Content-Addressable Storage (CAS) & Pretty Projection**: `StvnCompiler.computeCasFingerprint(StvnDocument)` and `StvnCompiler.computeCasFingerprint(StvnValue)` compute deterministic 32-byte SHA-256 digests over canonical IR serializations, `StvnSchemaFlattener.flatten` produces zero-bracket-padded hermetic `.stvn_d` preimages for `2/64` repository CAS storage, `StvnSchemaFlattener.projectPrettySchema` projects modular `.stvn_di` graphs into CAS-invariant 2-space `.stvn_d` files, and `StvnCatalogSchemaValidator` + `StvnRepoApi` (`:org/stvnadore/repo/v1`) unify offline and server schema registry validation.

### 3. Arbitrary Bit-Width Numeric Systems

STVN natively supports arbitrary bit-width integers ($n \ge 1$) and orthogonal floating-point scalars:

* **Signed & Unsigned Scalability**: `{ #size n } :Int` ($[-2^{n-1}, 2^{n-1})$) and `{ #unsigned #size n } :Int` ($[0, 2^n)$) support arbitrary non-power-of-two bit-widths (e.g., `{ #size 8 } :Int`, `{ #size 16 } :Int`, `{ #unsigned #size 49 } :Int`).
* **High-Bit Binary Masking**: Binary decoders calculate $B = \lceil n/8 \rceil$ bytes and verify that unused upper bits in containment bytes are zero, throwing `StvnCorruptedBitPatternException` on illegal bit patterns.
* **Exact Decimals**: `{ #exact } :Float` preserves arbitrary-precision decimal representations without IEEE 754 floating-point rounding hazards.
* **Universal Unsigned Zero & Finite Numeric Totality**: Zero (`0` and `0.0`) is uniquely unsigned across `:Int`, `:TimeEpoch`, and `:Float` (`#size 32`, 64-bit, and `#exact`); signed negative zero (`-0`, `-0x0`, `-0b0`, `-0o0`, `-0.0`), subnormal float magnitudes rounding to `±0.0`, `NaN`, and `±Infinity` fail closed across the compiler, Canonical IR, `StvnMapper`, and `.stvn_b` wire decoders. External boundary formats requiring RFC 8259 JSON `#NEGATIVE_ZERO`, IEEE-754 non-finite sentinels, or lossless $2^{32}$ / $2^{64}$ quiet/signaling NaN payloads compose cleanly through the Standard Library Prelude packages `:org/stvnadore/prelude/ieee754` and `:org/stvnadore/prelude/ieee754/bits`.

### 4. Tripartite Temporal Architecture

STVN elevates date-time values into base primitive types `:DateTime` and `:TimeEpoch` with mandatory orthogonal metadata facets:

* **Physical Instant (`{ #offset } :DateTime`)**: Absolute timeline point with numerical UTC offset (`"2026-03-15T08:00:00-05:00"`). Zone brackets are strictly prohibited. Binary wire size: 12 bytes.
* **Civil Wall-Clock Schedule (`{ #zoned } :DateTime`)**: Human civil wall-clock time bound to an IANA time zone (`"2026-03-15T08:00:00[America/Chicago]"`). Numerical offsets are prohibited. Rejects invalid timestamps falling into Daylight Saving Time (DST) spring-forward gaps at parse time. Binary wire size: 10 bytes.
* **Regulatory Audit Record (`{ #audited } :DateTime`)**: Compliance record capturing both observed UTC offset and IANA jurisdiction (`"2026-03-15T08:00:00-05:00[America/Chicago]"`). Validates offset consistency against IANA `ZoneRules` at compile time. Binary wire size: 14 bytes.
* **Physical Epoch Timestamps (`{ #s } :TimeEpoch`, `{ #ms } :TimeEpoch`, `{ #us } :TimeEpoch`, `{ #ns } :TimeEpoch`)**: Discrete physical epoch duration ticks since Unix epoch (1970-01-01T00:00:00Z).

### 5. Algebraic Sum Types & Sealed Interface Marshalling

* **Sum Type Families**: `:Option(T)`, `:Either(L R)`, `:Union(T1 ... Tn)`, and `:Enum[ #A #B ]`.
* **Transitive Enum Subset Filtering (`#filterIncl`, `#filterExcl`)**: Restricts enum domains using inclusive or exclusive variant filters on nominal aliases. Enforces monotonic narrowing ($Child \subset Parent \subset Root$), declaration ordering, and non-empty variants. Subsets maintain root-relative ordinals for zero-copy parent slot assignability.
* **Sealed Interfaces as Native Unions**: `SealedInterfaceMapper` dynamically inspects permitted subclasses, sorting them alphabetically by fully qualified class name (`Class::getName`) for platform-agnostic, stable tag indices.
* **Optional Null Loophole Prevention**: Prohibits `null` references inside record components typed as `Optional`, throwing `MalformedPayloadException` at the perimeter.

### 6. Monadic Diagnostic Accumulation & Error Recovery

* **Monadic Results (`StvnCompilationResult` / `StvnAnalysisResult`)**: Returns validated Canonical IR documents alongside accumulated `StvnDiagnostic` frames.
* **Bounded Diagnostic Accumulator (`DiagnosticBag`)**: Memory-bounded accumulation suppresses runaway error floods and appends a sentinel `STVN_DIAG_LIMIT_EXCEEDED` warning.
* **Fault-Isolated IR Sentinels (`PoisonedSchema` & `StvnErrorValue`)**: Isolates semantic and syntax failures into localized `PoisonedSchema` and `StvnErrorValue` nodes while preserving container cardinality so valid sibling elements validate cleanly.

### 7. Zero-Copy Protocol Engine & High-Bit Masking

* **9-Pathway Wire Negotiation**: Decodes payloads dynamically through 9 control-byte pathways using 1-based length prefixes.
* **Header IANA Zone Dictionary Pool**: Deduplicates time zone strings in `.stvn_b` headers into 16-bit indices (`zone_dict_id: u16`), enabling zero-allocation JSR-310 `ZoneId` lookups.
* **Zero-Trust Hash Validation**: Verifies explicit UUID (`0x06`) and SHA-256 (`0x07`) headers against computed schema hashes before decoding payloads.

---

## 9-Pathway Binary Wire Specification

### Control Byte Wire Resolution Matrix

The low-level binary codec negotiating [SchemaIdentityStrategy](https://github.com/chaotic3quilibrium/stvnadore-core/blob/main/src/main/java/org/stvnadore/core/binary/SchemaIdentityStrategy.java) is governed by 9 control-byte pathways (header offset position 4, following `MAGIC_BYTES = 0x5354564E`):

| Control Byte | Schema Strategy        | Header Payload Structure                           | Verification & Action                                                                      |
|:-------------|:-----------------------|:---------------------------------------------------|:-------------------------------------------------------------------------------------------|
| **`0x00`**   | `UniversalDefault`     | None (0 bytes)                                     | Resolves payload against universal default schema context.                                 |
| **`0x01`**   | `UuidV8Hash`           | None (0 bytes)                                     | Out-of-band resolution referencing stable cached UUIDv8 hash.                              |
| **`0x02`**   | `Sha256Hash`           | None (0 bytes)                                     | Out-of-band resolution referencing stable cached SHA-256 fingerprint.                      |
| **`0x03`**   | `AsciiStringKey`       | 2-byte short (1-based length prefix) + ASCII bytes | Matches schema by looking up ASCII repository key.                                         |
| **`0x04`**   | `UnicodeStringKey`     | 2-byte short (1-based length prefix) + UTF-8 bytes | Matches schema by looking up UTF-8 repository key.                                         |
| **`0x05`**   | `UniversalVersion`     | 4-byte int (1-based version prefix)                | Matches schema using sequential 64-bit version integer.                                    |
| **`0x06`**   | `ExplicitUuid`         | 16-byte UUID value                                 | Zero-trust verification: Decoded UUID must match `StvnSchemaHasher.hashSchema(schema)`.    |
| **`0x07`**   | `ExplicitSha256`       | 32-byte SHA-256 hash                               | Zero-trust verification: Decoded hash must match `StvnSchemaHasher.computeSha256(schema)`. |
| **`0x08`**   | `SelfDescribingSchema` | 4-byte int (1-based length prefix) + UTF-8 string  | Ephemeral Sandbox: Compiles inline `.stvn_d` schema in-memory.                             |

### Tripartite Temporal Binary Memory Layouts

```
1. { #offset } :DateTime (12 Bytes Total)
   +---------------------------------------+---------------------------------------+
   |   epoch_utc_nanos: i64 (8 Bytes)      |     offset_seconds: i32 (4 Bytes)     |
   +---------------------------------------+---------------------------------------+

2. { #zoned } :DateTime (10 Bytes Total)
   +---------------------------------------+---------------------------------------+
   |     local_nanos: i64 (8 Bytes)        |     zone_dict_id: u16 (2 Bytes)       |
   +---------------------------------------+---------------------------------------+

3. { #audited } :DateTime (14 Bytes Total)
   +-----------------------------------+-------------------+-------------------+
   |    local_nanos: i64 (8 Bytes)     | offset_s: i32 (4B)| zone_dict_id: u16 |
   +-----------------------------------+-------------------+-------------------+
```

---

## Build & Verification

`stvnadore-core` adheres to strict zero-warning compilation and robust test coverage.

### Execute Test Suite

```bash
# Linux / macOS
./mvnw clean test

# Windows PowerShell
.\mvnw.cmd clean test
```

### Synchronize Shared Fixtures & IR Snapshots

Verify or regenerate metadata fixtures, Option B2 `.stvn_ir.stvn_i` snapshots, and `.stvn_b` / `.stvn_bd` binary fixtures from either the module directory or the parent workspace root:

```bash
# Verify snapshot parity (read-only)
./mvnw -f pom.xml test-compile -Pgenerate-snapshots

# Regenerate metadata fixtures and IR/binary snapshots in place
./mvnw -f pom.xml test-compile -Pgenerate-snapshots "-DupdateSnapshots=true"
```

### Compiler Quality Invariants

* **Java Version:** JDK 21+ (`--release 21`).
* **Compiler Flags:** `-Xlint:all` and `-Werror` enforced on all compilation phases.
* **Null Safety:** Strict `@NullMarked` enforcement across all Tier 1 core packages.

---

# Support

**Website:** <https://github.com/chaotic3quilibrium/stvnadore-core/tree/main>

**Email:** [jim.oflaherty.jr@gmail.com](mailto:jim.oflaherty.jr+scrm@gmail.com)

---

## License

### [GNU AFFERO GENERAL PUBLIC LICENSE](https://github.com/chaotic3quilibrium/stvnadore-core/blob/main/LICENSE.md)

The stvnadore-core files are free software: you can redistribute it and/or modify it under the terms of the GNU Affero General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.

This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Affero General Public License for more details.

You should have received a copy of the [GNU Affero General Public License](https://www.gnu.org/licenses/agpl-3.0.en.html) along with this program. If not, see <https://www.gnu.org/licenses/>.

---

### REALLY HATE the GNU AFFERO GENERAL PUBLIC LICENSE, a.k.a. AGPLv3?

- It was chosen entirely because of Amazon's/AWS's (and many other wealthy corporations) historic abuses and exploitation of FOSS (Free Open Source Software)
- No Worries, I'd Love to Work with You

If the AGPLv3 doesn't work for you, I would LOVE to work with you to generate a **custom/different/commercial/non-profit/government license** for stvnadore-core.

Please email: <jim.oflaherty.jr+scrml@gmail.com>, letting us know what license you would prefer. I am happy to discuss this with you.

---

### FYI, I'd prefer to move stvnadore-core to an Apache 2.0 license

---

### I'm not looking to win the lottery, I just don't want to work for free

---

# Version History

## v2.1.0

- 2026.12.24
- Bundled normative repository control-plane schema `repo_api_v1.stvn_repo.stvn_d` (`:package :org/stvnadore/repo/v1`, `36` nominal types) and exposed Tier 1 `org.stvnadore.core.stdlib.StvnRepoApi` with pre-compiled `StvnDocument`/`StvnDefsCatalog`, 64-hex Document CAS Hash, `O(1)` Strategy `0x06`/`0x07` `StvnSchemaRegistry`, bijective `SymbolRootKind` mapper, and hermetic `#BODY` control-plane text formatting
- Whitelisted zero-I/O `:use [ :org/stvnadore/repo/v1 { #strip } ]` resolution in hermetic and modular compilation units without leaking transitive Prelude symbols, while excluding `:org/stvnadore/repo/v1/*` from user `:defs` during Pass 4 canonicalization, presentation printing, and user schema flattening
- Added shared Tier 1 `org.stvnadore.core.validation.StvnCatalogSchemaValidator` (`CatalogValidationOutcome`) and fine-grained `0`-based USV `StvnDocumentMeta` coordinate spans (`keywordSpan`, `nameValueSpan`, `domainValueSpan`, `kindFacetSpan`) enforcing 1:1 Perimeter, Gate 1, and Gate 2 validation (`E001`–`E040`, including `W001 -> E031` `#name` and `E033` `#domain` promotion) plus `StvnSchemaFlattener.projectPrettySchema` CAS-invariant `.stvn_di -> .stvn_d` projection

## v2.0.1

- 2026.12.18
- Enforced the Universal Unsigned Zero & Finite Numeric Domain Invariant across `:Int`, `:TimeEpoch`, and `:Float` (`0` and `0.0` unique unsigned additive identities; lexical `-0`, `-0.0`, and zero-tie subnormal underflow rejected with `E009`)
- Expanded the Standard Library Prelude (`prelude.stvn_core.stvn_d`) with two orthogonal interchange packages (`:org/stvnadore/prelude/ieee754` and `:org/stvnadore/prelude/ieee754/bits`, `26` new nominal types, `47` Prelude nominal types total) covering RFC 8259 JSON (`:JsonRfc8259Float32` / `:JsonRfc8259Float64`), unsigned-zero non-finite IEEE-754 (`:Ieee754NonFiniteFloat32` / `:Ieee754NonFiniteFloat64`), collapsed IEEE-754 (`:Ieee754Float32` / `:Ieee754Float64`), and lossless $2^{32}$ / $2^{64}$ bit-exact NaN payload tuples (`:Ieee754BitExact32` / `:Ieee754BitExact64`)
- Hardened direct-package `:use` symbol isolation across `#strip` and explicit alias blocks, element-wise `HAPPY_PATH_INFERRED` sum-tag elision on discriminated tuple union branches, and Strategy `0x08` self-describing union distinctness verification

## v2.0.0

- 2026.12.06
- Clean-sheet STVN 2.0.0 architecture with orthogonal prefix metadata facets and CPU-bias-free `BigInteger` / `BigDecimal` Canonical IR (`org.stvnadore.core.ir`)
- Elevated `:TimeEpoch` (with mandatory standalone scale flags `#s`, `#ms`, `#us`, `#ns`) and `:DateTime` (with mandatory standalone mode facets `#offset`, `#zoned`, `#audited`) as base primitives
- Universal Allowlist Gating across the 95-row 5-tier metadata matrix (`§ 6.1`) with `W003` tautological facet normalization and Tier-1 `E040` immutability enforcement
- Enforced discrete half-open intervals $[minIncl, maxExcl)$ with empty domain checks (`ERR_EMPTY_INTERVAL_DOMAIN`) and UTF-8 lexicographical `:String` bounds
- Byte 4 `1:3:4` wire framing (`(controlByte >>> 4) & 0x07`) with CRC-32C trailer support and Strategy `0x07` SHA-256 CAS zero-trust verification
- Zero compiler or Javadoc warnings (`-Xlint:all -Werror`, `doclint:all`) under Java 21 LTS
