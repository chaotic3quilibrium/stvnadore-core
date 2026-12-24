# STVN Architectural Specification 03: Binary Encoding & Zero-Trust Verification

- **Document ID**: `STVN-SPEC-03`
- **Status**: Canonical Specification
- **Version**: 2.1.0
- **Compliance**: Mandatory across all STVN binary encoders, decoders, zero-copy readers, and wire protocol bindings.

---

**Table of Contents**

<!-- TOC -->
* [STVN Architectural Specification 03: Binary Encoding & Zero-Trust Verification](#stvn-architectural-specification-03-binary-encoding--zero-trust-verification)
  * [1. Binary Wire Framing (`.stvn_b` / `.stvn_bd`)](#1-binary-wire-framing-stvn_b--stvn_bd)
    * [Wire Framing Architecture & Formula](#wire-framing-architecture--formula)
    * [Wire Layout Architecture Diagram](#wire-layout-architecture-diagram)
    * [Byte-by-Byte Wire Framing Breakdown Table](#byte-by-byte-wire-framing-breakdown-table)
    * [Byte 4 Control Byte (1:3:4 Bitwise Partition)](#byte-4-control-byte-134-bitwise-partition)
  * [2. Hardware-Accelerated CRC-32C Trailer Integrity](#2-hardware-accelerated-crc-32c-trailer-integrity)
  * [3. Zero-Trust Security Enforcement (Strategy `0x07`)](#3-zero-trust-security-enforcement-strategy-0x07)
    * [Zero-Trust Verification Pipeline](#zero-trust-verification-pipeline)
  * [4. Tripartite Temporal Wire Memory Layouts](#4-tripartite-temporal-wire-memory-layouts)
    * [Header IANA Zone Dictionary Pool](#header-iana-zone-dictionary-pool)
  * [5. Arbitrary Bit-Width Masking, Zero-Copy Readers & Allocation Defenses](#5-arbitrary-bit-width-masking-zero-copy-readers--allocation-defenses)
    * [5.1 High-Bit Zero Invariant](#51-high-bit-zero-invariant)
    * [5.2 Flyweight Zero-Copy Readers](#52-flyweight-zero-copy-readers)
    * [5.3 Memory Allocation Bomb Defenses (`validateAllocationBounds`)](#53-memory-allocation-bomb-defenses-validateallocationbounds)
    * [5.4 Finite & Unsigned-Zero Floating-Point Wire Verification](#54-finite--unsigned-zero-floating-point-wire-verification)
  * [6. Enum Subset Binary Wire Encoding & Zero-Copy Subtyping](#6-enum-subset-binary-wire-encoding--zero-copy-subtyping)
    * [6.1 Root-Relative Ordinal Indexing](#61-root-relative-ordinal-indexing)
    * [6.2 Parent-Slot Zero-Copy Assignability](#62-parent-slot-zero-copy-assignability)
    * [6.3 Decoder Boundary Validation (`MalformedPayloadException`)](#63-decoder-boundary-validation-malformedpayloadexception)
  * [7. Cryptographic Schema Hashing for Enum Subsets](#7-cryptographic-schema-hashing-for-enum-subsets)
    * [7.1 Digest Ingestion Sequence](#71-digest-ingestion-sequence)
<!-- TOC -->

---

## 1. Binary Wire Framing (`.stvn_b` / `.stvn_bd`)

The STVN binary stream is encoded in Little-Endian byte order with a deterministic, cryptographically verified header and trailer structure. Binary container codecs form one of the two sanctioned perimeter adapters where CPU-bias-free `BigInteger` and `BigDecimal` Canonical IR values lower into fixed-width wire layouts.

### Wire Framing Architecture & Formula

The canonical wire layout satisfies the mathematical framing composition:

$$\underbrace{\text{'S','T','V','N'}}_{\text{4B Magic Preamble}} \;\parallel\; \underbrace{\text{Control Byte}}_{\text{Byte 4}} \;\parallel\; \underbrace{\text{Meta Frame}}_{\text{Byte 5+ (1..131B)}} \;\parallel\; \underbrace{\text{Schema Identity Data}}_{\text{0..Var B (32B Root StvnSchema SHA-256 for 0x07)}} \;\parallel\; \underbrace{\text{Wire Payload}}_{\text{Offset Size + Root Pointer + IR}} \;\parallel\; \underbrace{\text{CRC-32C}}_{\text{4B IEEE 802.3 Trailer}}$$

```
+-------------------+---------------+-----------------------+-----------------------+---------------+--------------------+--------------------+
| Bytes 0-3 (4B)    | Byte 4 (1B)   | Byte 5..M (1..131B)   | Byte M+1..N (0..Var B)| Byte N+1 (1B) | Bytes N+2.. (1..8B)| Trailing (0 or 4B) |
| "STVN" Magic      | Control Byte  | Document Metadata     | Schema Identity Data  | Flags (Offset)| Root Node Pointer  | [CRC-32C Trailer]  |
+-------------------+---------------+-----------------------+-----------------------+---------------+--------------------+--------------------+
```

### Wire Layout Architecture Diagram

Live Link: [Wire Layout Architecture Diagram](https://mermaid.live/view#pako:eNpdkmGLm0AQhv_KMF_OgvFcNcZYKFy0uQa0DUauULcfFl2NoO6xWXtJQ_57cXPHXbrfhn2ed4ZhzliKimOIdSdeyj2TCpKMSjoAAKQFxZQ1bQl3u_zp-x0Y3uoTxd8wm32BqKAYiUFJ0cHqpDgYRH--yZGm0q_5Q0ExFuXY80FByhWrmGKwlqyfHMsi7q04KdrdxAXFXbnnPYNNxQfVqhPEk2zYlvXEJKw-g-usIBNCwU79GV7h3beHmTP3oRYS7KO9-Ji-iXX2OnksKP6o6wNXsO5Yc_h__nXyqMltnhUUdYutaAfFJRjk3rn3buhtnl3ppKC4yeBnKzls2akTrAJDz3qDJ9cdZnqLWTRznQhyydpuir9Go4mNbCsMlRy5iT2XPZtKPE8ZFNWe95xiCBQlr8bjrBSdkBTpcEETn9nwS4j-zZZibPYY1qw7cBPH54opHreskewd4UPFZSTGQWE41wkYnvGIYeBYnh04gU_InPjuwjfxhCEhnuU5QUBc4jj-cr4kFxP_6p62FSy85cdnIq9aJWR6vTZ9dJd_G1O5ew)

TinyURL Link: [Wire Layout Architecture Diagram](https://tinyurl.com/3cydmfue)

```mermaid
flowchart LR
    M["Magic 'STVN' (4B)"] --> C["Control Byte (1B)"]
    C --> META["Document Metadata Frame (1..131B)"]
    META --> ID["Schema Identity Data (0..Var B; 32B Root StvnSchema SHA-256 for 0x07)"]
    ID --> FLG["Offset Flags (1B)"]
    FLG --> PTR["Root Pointer (1/2/4B)"]
    PTR --> PL["IR Wire Payload (Var B)"]
    PL --> CRC["CRC-32C Trailer (4B)"]
```

### Byte-by-Byte Wire Framing Breakdown Table

| Byte Offset | Field Name | Width | Invariant & Boundary Constraint | Exception Contract |
| :--- | :--- | :--- | :--- | :--- |
| `0..3` | Magic Preamble | 4 Bytes | Must equal ASCII `'S','T','V','N'` (`0x5354564E`). | `IllegalArgumentException` |
| `4` | Control Byte | 1 Byte | 1:3:4 bitfield (`hasCrc = (controlByte & 0x80) != 0`, `encStrategy = (controlByte >>> 4) & 0x07`, `idStrategy = controlByte & 0x0F`). | `MalformedPayloadException` |
| `5..M` | Document Metadata Frame | 1..131 Bytes | Byte 5 `MetaControlByte` bitwise layout (`KIND`, `HAS_NAME`, `HAS_DOMAIN`, `RESERVED` bits 7..4 = 0) + optional `#name`, `#domain`. | `StvnCorruptedBitPatternException` / `MalformedPayloadException` |
| `M+1..N` | Schema Identity Data | 0..Var Bytes | Strategy-dependent schema identifier slice (`0` bytes for `0x00`..`0x02`, `2B`+key for `0x03`..`0x04`, `4B` version for `0x05`, `16B` UUID for `0x06`, `32B` root `StvnSchema` SHA-256 wire digest for Strategy `0x07`, or `4B`+UTF-8 `#DEFS` source for Strategy `0x08`). | `PoisonedRegistryPayloadException` |
| `N+1` | Offset Flags | 1 Byte | Encodes pointer offset size: `1 << (flags & 0x03)` (1, 2, or 4 bytes). | `MalformedPayloadException` |
| `N+2..N+1+S` | Root Node Pointer | $S \in \{1, 2, 4\}$ | Points to root element; must satisfy $targetOffset \ge payloadStart \land targetOffset < limit$. | `MalformedPayloadException` |
| `N+2+S..(limit-4)`| Wire Payload Arena | Variable | Post-order serialized Canonical IR records, collections, and scalars. Validated via `validateAllocationBounds()`. | `MalformedPayloadException` |
| `(limit-4)..limit`| CRC-32C Trailer | 4 Bytes | Castagnoli CRC-32C checksum over range `[0, limit - 4)` when Bit 7 is set. | `MalformedPayloadException` |

### Byte 4 Control Byte (1:3:4 Bitwise Partition)
Byte 4 is partitioned into three distinct bitfields:

* **Trailer Flag (Bit 7, Mask `0x80`, `(controlByte & 0x80) != 0`)**: `HAS_TRAILER_CRC32C`
  * `0`: No trailer appended. Payload limit coincides with binary arena boundary.
  * `1`: 4-byte Little-Endian CRC-32C trailer appended at `limit - 4`. Computes checksum over `0..(limit - 4)`.

* **Wire Strategy (Bits 6..4, Mask `0x70`, `(controlByte >>> 4) & 0x07`)**: `BinaryEncodingStrategy`
  * `0x0`: `ZERO_COPY_POST_ORDER` (Standard zero-copy post-order layout).
  * `0x1`–`0x6`: Reserved for future compression and layout models (`UnsupportedEncodingStrategyException`).
  * `0x7`: Extension sentinel reserved for multi-byte header extension (`UnsupportedEncodingStrategyException`).

* **Lower Nibble (Bits 3..0, Mask `0x0F`, `controlByte & 0x0F`)**: `SchemaIdentityStrategy`
  * `0x0`: `UniversalDefault` (0 bytes payload). Resolves payload against universal default schema context.
  * `0x1`: `UuidV8Hash` (0 bytes payload). Out-of-band resolution referencing stable cached UUIDv8 hash.
  * `0x2`: `Sha256Hash` (0 bytes payload). Out-of-band resolution referencing stable cached SHA-256 fingerprint.
  * `0x3`: `AsciiStringKey` (2B length prefix + ASCII bytes). Matches schema by looking up ASCII repository key.
  * `0x4`: `UnicodeStringKey` (2B length prefix + UTF-8 bytes). Matches schema by looking up UTF-8 repository key.
  * `0x5`: `UniversalVersion` (4B version integer). Matches schema using sequential 64-bit version integer.
  * `0x6`: `ExplicitUuid` (16B UUID). Zero-trust verification: Decoded UUID must match `StvnSchemaHasher.hashSchema(schema)`.
  * `0x7`: `ExplicitSha256` (32B SHA-256 hash). Zero-trust verification: Decoded hash must match `StvnSchemaHasher.computeSha256(schema)`.
  * `0x8`: `SelfDescribingSchema(String schemaSourceText)` (4B length prefix + UTF-8 `.stvn_d` schema source string). Ephemeral sandbox: Compiles inline `.stvn_d` schema in JVM memory.

---

## 2. Hardware-Accelerated CRC-32C Trailer Integrity

When Byte 4 Bit 7 (`0x80`) is set:
1. The buffer must contain at least 9 bytes (5-byte minimum header + 4-byte trailer).
2. The decoder reads trailing 4 bytes at `limit - 4` as a 32-bit Little-Endian integer.
3. The decoder computes the streaming CRC-32C (`java.util.zip.CRC32C`) across bytes `0..(limit - 4)`.
4. If computed CRC $\ne$ expected CRC, the decoder throws `MalformedPayloadException("CRC-32C trailer mismatch: payload corrupted or truncated")`.
5. Downstream decoders slice the buffer to `0..(limit - 4)`, ensuring zero-copy readers remain oblivious to trailer presence.

---

## 3. Zero-Trust Security Enforcement (Strategy `0x07`)

When decoding an STVN binary payload marked with Strategy `0x07` (`ExplicitSha256`):
1. `StvnBinaryDecoder.open()` reads the header, enforces mandatory Bit 7 CRC-32C trailer integrity (`controlByte = 0x87`), and extracts the embedded 32-byte SHA-256 digest.
2. The decoder computes the cryptographic SHA-256 digest of the local resolved `StvnSchema` using `StvnSchemaHasher.computeSha256(schema)` (a per-`:Type` wire digest distinct from the file-level `StvnSchemaFlattener.flatten` Document CAS Hash). Remote consumers resolve unknown Strategy `0x07` and Strategy `0x06` digests autonomously via `GET /api/v1/schemas/wire-sha256/{typeHash}` and `GET /api/v1/schemas/wire-uuid/{uuid}`, while Pure-STVN repository control-plane frames (`:org/stvnadore/repo/v1/*`) resolve in `O(1)` memory via `StvnRepoApi.repoApiWireRegistry()`.
3. If the computed digest does not match the embedded header digest byte-for-byte, the decoder immediately aborts and throws `PoisonedRegistryPayloadException`. Payload bytes are never read or deserialized.

### Zero-Trust Verification Pipeline

The following sequence diagram details the full decoding and verification pipeline from client invocation to immutable Canonical IR instantiation:

Live Link: [Zero-Trust Verification Pipeline](https://mermaid.live/view#pako:eNp1lFFvmzAQx7_KyQ9rKkEUCEkpUpESEqmV1qlKuj5svDjmklgFmx1mS1f1u0-GZtA25e1O___vzufDz0zoDFnEKvxVoxK4kHxHvEgpVQAAvDZa1cUG6ZgpORkpZMmVgVlZAq8gZUkusY1zKbiRWqXslGGBojWszW81l4rT0wJtB3Ran6ySVn_NKfvDCW3GHfvJafk1r_Ydfy32WHCb-wx_T4id_oHnNcLNqtUe9bOydON4gSKClOkS1WD-ZHBeb7dIDnR1zrsSCxSd5YHnMuMGIZjDLd9JAXeEvNjkCIOz9f3Dt7PPnMuDIS4MeNE4CiDRypDOwVaHwUC0YRPFcQzBOXyB0WF08YGWrJL3fdwsl0sIR_5wDPfEZY4EP0fDYS4LadygR7DT7hpK9igeq7qAIyuDwfIgDWgFt7IquBH7D-Xt_BuzLsraIORa8BxIa9MbHqyvZ64_mcIfSQiZ3GFlOpBF9Nr42hDG_hwW74RvxjerKiQDy2KDWYZZY3it1vrg6gpa1imOG8ezsrSgFZqaFKy0NndaKtPfpjfbUauSi8dBT_hhGnbjmjPIrYFN8wMAJ1QcjIbk7ru7kbxyt3Yvu5UkFJqyqmNZSq_Bt8vLHLYjmbHIUI0OK5AKbkP2bM0pM3ssMGXWSJjVB1foXNsjqRfmsJKrH1oXRzfperdn0ZbnFTqsLu2tvz4R_yWoMqRE18qwaNIQWPTMDiwK_WEwCv1w6nkTbzq-mDrsiUWeFwwDPwy9sef708vJpffisL9NzdEwvAgu-5_DMJNG0237SjWP1cs_3zZ-iA)

TinyURL Link: [Zero-Trust Verification Pipeline](https://tinyurl.com/ymuxuv2n)

```mermaid
sequenceDiagram
    autonumber
    participant App as "Client Application"
    participant Dec as "StvnBinaryDecoder"
    participant CRC as "Hardware CRC-32C"
    participant Hash as "StvnSchemaHasher"
    participant Tree as "StvnValue IR"

    App->>Dec: "open(ByteBuffer, StvnSchema)"
    Dec->>Dec: "Validate 4B Magic Preamble ('STVN')"
    Dec->>Dec: "Extract 1:3:4 Control Byte ((controlByte >>> 4) & 0x07)"
    Dec->>CRC: "Validate 4B IEEE 802.3 Trailer [0..limit-4)"
    CRC-->>Dec: "Checksum Validated (Exit on Mismatch)"
    Dec->>Hash: "Compute local root StvnSchema SHA-256 wire digest"
    Hash-->>Dec: "Local 32B Digest"
    Dec->>Dec: "Assert Embedded 32B Schema Digest == Local Digest"
    Dec-->>App: "Return RootPointer"
    App->>Dec: "unpack(RootPointer)"
    Dec->>Tree: "Lift binary arena to CPU-bias-free StvnValue records"
    Tree-->>App: "StvnValue IR"
```

---

## 4. Tripartite Temporal Wire Memory Layouts

STVN eliminates string parsing overhead for temporal types by embedding fixed-width binary representations:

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

4. { #s | #ms | #us } :TimeEpoch (8 Bytes Total, i64) / { #ns } :TimeEpoch (16 Bytes Total, i128)
   +-------------------------------------------------------------------------------+
   |                             epoch_ticks: i64 / i128                           |
   +-------------------------------------------------------------------------------+
```

### Header IANA Zone Dictionary Pool
To avoid repeating long time zone identifier strings (e.g. `"America/Argentina/Buenos_Aires"`), `.stvn_b` binary headers contain an indexed zone dictionary table mapping unique `ZoneId` strings to 16-bit unsigned integers (`zone_dict_id: u16`), enabling zero-allocation JSR-310 lookups.

---

## 5. Arbitrary Bit-Width Masking, Zero-Copy Readers & Allocation Defenses

### 5.1 High-Bit Zero Invariant

For any arbitrary integer type `{ #size s } :Int` or `{ #unsigned #size s } :Int` ($s \ge 1$), the wire allocates $B = \lceil s/8 \rceil$ containment bytes in Little-Endian order.

* **High-Bit Zero Invariant**: Unused upper bits in the most significant byte (bits $s \pmod 8$ through 7 when $s \not\equiv 0 \pmod 8$) must be 0.
* **Corrupted Pattern Trap**: If any unused high bit is set to 1, decoders reject the buffer immediately with `StvnCorruptedBitPatternException`.

### 5.2 Flyweight Zero-Copy Readers

Zero-copy readers traverse nested buffers directly using memory offset pointers without intermediate heap allocations:

* **`StvnTupleReader`**: Directly traverses heterogeneous tuple layouts by following memory offset pointers in the header pointer table without allocating intermediate element lists.
* **`StvnSeqReader`**: Traverses homogeneous sequences through indexed element pointer lookups, enabling constant-time random access without deserializing preceding siblings.
* **`StvnMapReader`**: Implements direct key-value traversal and binary key lookup across key-value pairs without constructing map entry objects.

### 5.3 Memory Allocation Bomb Defenses (`validateAllocationBounds`)

To defend against remote Denial-of-Service heap exhaustion attacks (allocation bombs), `StvnBinaryDecoder` enforces strict boundary verification via `validateAllocationBounds(long requestedLength, ByteBuffer buffer, int currentOffset)`:

1. **Negative Length Rejection**: Throws `MalformedPayloadException` if `requestedLength < 0`.
2. **Wire Frame Cap**: Enforces `StvnVocabulary.MAX_WIRE_UTF8_FRAME_BYTES` (`67_108_864`) and `Integer.MAX_VALUE` bounds.
3. **Offset Boundary Verification**: Throws `MalformedPayloadException` if `currentOffset < 0 || currentOffset > buffer.limit()`.
4. **Remaining Capacity Verification**: Computes `remainingBytes = buffer.limit() - currentOffset`. If `requestedLength > remainingBytes`, throws `MalformedPayloadException`:
   ```
   Payload length bomb detected: claimed %d bytes, but only %d bytes remain in buffer
   ```

All variable-length payload decoders (`readStringOutlined`, `readOutlinedNode`, `readDerivedLengthPrefix`) invoke this defense before allocating byte arrays or advancing buffer positions.

### 5.4 Finite & Unsigned-Zero Floating-Point Wire Verification

To uphold the Universal Unsigned Zero & Finite Numeric Domain Invariant (`STVN_LANGUAGE_SPEC.md` § 5.1.3, § 7.1, § 10.6), `StvnBinaryEncoder`, `StvnBinaryDecoder.unpack`, and zero-copy flyweight readers (`StvnTupleReader`, `StvnSeqReader`, `StvnMapReader`) enforce fail-closed floating-point bit-pattern validation:

* **Inline `binary32` (`{ #size 32 } :Float`, 4 Bytes):** Rejects signed negative zero (`0x8000_0000`), `NaN`, `+Infinity` (`0x7F80_0000`), and `-Infinity` (`0xFF80_0000`) with `StvnCorruptedBitPatternException`.
* **Inline `binary64` (`:Float`, 8 Bytes):** Rejects signed negative zero (`0x8000_0000_0000_0000L`), `NaN`, `+Infinity` (`0x7FF0_0000_0000_0000L`), and `-Infinity` (`0xFFF0_0000_0000_0000L`) with `StvnCorruptedBitPatternException`.
* **Outlined `{ #exact } :Float` UTF-8 Frames:** Rejects signed negative-zero text (`"-0.0"`, `"-0.00"`, `"-0.0e0"`), non-finite tokens (`"NaN"`, `"+Infinity"`, `"-Infinity"`), and malformed decimal strings with `StvnCorruptedBitPatternException` without leaking raw `NumberFormatException`.

---

## 6. Enum Subset Binary Wire Encoding & Zero-Copy Subtyping

STVN enum subsets achieve zero-copy polymorphism through root-relative ordinal preservation.

### 6.1 Root-Relative Ordinal Indexing
When serializing a payload value typed as an `EnumSubsetSchema`, the binary encoder emits the variant's sequential index relative to the **root `:Enum` declaration**, not a dense local ordinal.

* **Wire Byte Width:** The containment byte width matches the capacity required by the root enum ($N$ root variants):
  * $1 \le N \le 256$: 1 byte (`u8`).
  * $257 \le N \le 65536$: 2 bytes (`u16` Little-Endian).
  * $N > 65536$: 4 bytes (`u32` Little-Endian).
* **Ordinal Preservation:** An enum subset with 2 allowed variants derived from a root enum of 4 variants uses the root variant indices:

```
Root Enum: :Status :Enum [ #Pending #Active #Suspended #Deleted ]
Root Ordinals:               0        1         2          3

Subset: :ActiveStatus { #filterIncl [ #Active #Suspended ] } :Status
Payload: #Active
Wire Encoding: Byte value 0x01 (Root index 1, NOT local index 0)
```

### 6.2 Parent-Slot Zero-Copy Assignability
Because payloads serialize using root-relative ordinals and identical byte widths:
* Payloads typed with `:ActiveStatus` are byte-identical on the wire to payloads typed with `:Status`.
* Systems read and assign child subset payloads directly into storage slots typed as the parent enum without memory reallocation, trans-coding, or ordinal transformation.
* Transitive chains of arbitrary depth preserve this zero-overhead invariant.

### 6.3 Decoder Boundary Validation (`MalformedPayloadException`)
During payload deserialization, `StvnBinaryDecoder` enforces strict zero-trust boundary verification:

1. The decoder reads the root-relative ordinal index `seqIndex` from the input stream.
2. The decoder retrieves the variant keyword string from the root enum schema definition.
3. If the active target schema is an `EnumSubsetSchema`, the decoder verifies that `seqIndex` lies within $[0, N_{\text{root}})$ and belongs to `activeVariants`.
4. If the decoded ordinal references a variant that exists in the root enum but is excluded from the active subset, the decoder immediately aborts and throws `MalformedPayloadException`.
5. Undefined bytes and invalid ordinals are rejected before memory allocation or object instantiation occurs.

---

## 7. Cryptographic Schema Hashing for Enum Subsets

`StvnSchemaHasher` generates deterministic 32-byte SHA-256 fingerprints to identify normalized `StvnSchema` graphs (`W003` tautological facets already purged) in Strategy `0x07` (`ExplicitSha256`) zero-trust binary headers.

### 7.1 Digest Ingestion Sequence
To prevent hash collisions between distinct subsets or between a subset and its root enum, `StvnSchemaHasher` digests subset metadata in strict sequential order:

1. **Base Primitive Type:** Emits UTF-8 string bytes for `:Enum`.
2. **Root Enum Variants:** For each variant keyword in the root enum definition, emits:
   ```
   "enumVariant:" + keyword
   ```
3. **Subset Identity & Derivation Metadata (if `EnumSubsetSchema` is active):**
   * `"subsetName:" + subset.aliasName()` (e.g., `subsetName::ActiveStatus`)
   * `"subsetParent:" + subset.parentEnum().aliasName()` (e.g., `subsetParent::Status`)
   * `"subsetRoot:" + subset.rootEnum().aliasName()` (e.g., `subsetRoot::Status`)
   * `"subsetFilterType:" + (subset.inclusiveFilter() ? "incl" : "excl")`
4. **Allowed Variant Tokens:** For each variant in `subset.activeVariants()`, in root declaration order, emits:
   ```
   "subsetVariant:" + variant
   ```
5. **Constraints & Traits:** Digests normalized bounds, regex/indent constraints, and `TraitProfile` overrides in deterministic order.

Any modification to the allowed variant list, filter mode, parent link, or root enum changes the schema digest deterministically.
