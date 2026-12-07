# STVN Architectural Specification 02: Content-Addressable Storage (CAS) & Schema Registry

- **Document ID**: `STVN-SPEC-02`
- **Status**: Canonical Specification
- **Version**: 2.0.0
- **Compliance**: Mandatory across all STVN repository servers, storage backends, and deployment topologies.

---

**Table of Contents**

<!-- TOC -->
* [STVN Architectural Specification 02: Content-Addressable Storage (CAS) & Schema Registry](#stvn-architectural-specification-02-content-addressable-storage-cas--schema-registry)
  * [1. 2/64 Physical Storage Topology](#1-264-physical-storage-topology)
    * [Directory Layout](#directory-layout)
  * [2. CAS Envelope Format & Storage Immutability](#2-cas-envelope-format--storage-immutability)
  * [3. Relational Schema Catalog (PostgreSQL & H2 DDL)](#3-relational-schema-catalog-postgresql--h2-ddl)
  * [4. REST API & Protocol Boundaries](#4-rest-api--protocol-boundaries)
    * [Media Type Standard](#media-type-standard)
    * [Endpoint Contract](#endpoint-contract)
  * [5. Background Relational Projection Sweeper](#5-background-relational-projection-sweeper)
<!-- TOC -->

---

## 1. 2/64 Physical Storage Topology

To eliminate filesystem inode saturation and directory search degradation while keeping every file self-verifying by stem identity, physical Content-Addressable Storage (CAS) envelope files use the `.stvn` extension paired with the reserved `"stvn_cas"` system domain (`<full_hash_64>.stvn_cas.stvn`) under a 2-character directory prefix derived from the 64-character lowercase hexadecimal SHA-256 digest:

$$\text{File Path} = \langle\text{CAS\_ROOT}\rangle \,/\, \text{hash}[0..1] \,/\, \text{hash}[0..63] \text{".stvn\_cas.stvn"}$$

### Directory Layout
```
<CAS_ROOT>/
├── 0a/
│   └── 0a1b2c3d4e5f00112233445566778899aabbccddeeff00112233445566778899.stvn_cas.stvn
├── e3/
│   └── e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855.stvn_cas.stvn
└── .quarantine/
    └── e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855.stvn_cas.stvn.1772398400000.HASH_MISMATCH.quarantine
```

---

## 2. CAS Envelope Format & Storage Immutability

Once written, a physical CAS envelope file is immutable. Produced by `StvnCasPackager` and unpacked exclusively under `StvnParserConfig.SYSTEM_DEFAULT`, the `<full_hash_64>.stvn_cas.stvn` document encloses the canonical hermetic `.stvn_d` schema source text inside a root-enclosed 2-element `:Tuple( :SchemaName :StvnDef )`:

```stvn
// e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855.stvn_cas.stvn
{
  :meta {
    #name "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
    #domain "stvn_cas"
    #kind #BODY
  }
  :defs {
    :SchemaName :String
    :StvnDef { #preserveIndent #TRUE } :String
  }
  :type :Tuple( :SchemaName :StvnDef )
  :body (
    "user_profile.crm.stvn_d"
    """[SHA256-e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855]
{
  :meta {
    #name "user_profile"
    #domain "crm"
    #kind #DEFS
  }
  :defs {
    :UserProfile :Tuple( { #size 64 } :Int { #minSize 1 } :String )
  }
}
[SHA256-e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855]"""
  )
}
```

1. **Outer `:meta` Identity**: Binds `#name` to the 64-character lowercase SHA-256 digest, `#domain` to `"stvn_cas"`, and `#kind` to `#BODY`.
2. **Element 0 (`:SchemaName`)**: Canonical `.stvn_d` filename identifier (e.g., `"user_profile.crm.stvn_d"`; `.stvn_bd` binary uploads normalize to `.stvn_d` inside the envelope).
3. **Element 1 (`:StvnDef`)**: Hermetic `.stvn_d` STVN source text enclosed in `"""[SHA256-<hash_64>]\n...\n[SHA256-<hash_64>]"""` with `#preserveIndent #TRUE` (`#T` in compact wire form).

---

## 3. Relational Schema Catalog (PostgreSQL & H2 DDL)

Relational indexing maps nominal schema names, domains, flattened shape signatures, and pure-IR symbol projections to physical CAS hashes:

```sql
CREATE TABLE IF NOT EXISTS version_catalog (
    schema_name      VARCHAR(255) NOT NULL,
    domain           VARCHAR(255) NOT NULL DEFAULT 'default',
    shape_signature  TEXT         NOT NULL,
    cas_hash         VARCHAR(64)  NOT NULL,
    created_at       TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_version_catalog PRIMARY KEY (schema_name),
    CONSTRAINT uq_version_catalog_cas_hash UNIQUE (cas_hash)
);

CREATE INDEX IF NOT EXISTS idx_version_catalog_domain_name ON version_catalog (domain, schema_name);
CREATE INDEX IF NOT EXISTS idx_version_catalog_cas_hash ON version_catalog (cas_hash);
CREATE INDEX IF NOT EXISTS idx_version_catalog_shape ON version_catalog (shape_signature);

CREATE TABLE IF NOT EXISTS schema_source_audit (
    audit_id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    schema_name      VARCHAR(255) NOT NULL,
    cas_hash         VARCHAR(64)  NOT NULL,
    source_text      TEXT         NOT NULL,
    created_at       TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_schema_source_audit_schema FOREIGN KEY (schema_name)
        REFERENCES version_catalog (schema_name) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_schema_source_audit_hash ON schema_source_audit (cas_hash);

CREATE TABLE IF NOT EXISTS schema_symbol_catalog (
    schema_name              VARCHAR(255) NOT NULL,
    symbol_fqni              VARCHAR(512) NOT NULL,
    symbol_category          VARCHAR(16)  NOT NULL,
    root_kind                VARCHAR(64)  NOT NULL,
    is_unsigned              BOOLEAN      NOT NULL DEFAULT FALSE,
    is_exact_decimal         BOOLEAN      NOT NULL DEFAULT FALSE,
    numeric_capacity_text    TEXT,
    temporal_qualifier       VARCHAR(32),
    iana_zone                VARCHAR(128),
    exact_numeric_text       TEXT,
    canonical_value_text     TEXT,
    CONSTRAINT pk_schema_symbol_catalog PRIMARY KEY (schema_name, symbol_fqni),
    CONSTRAINT fk_schema_symbol_catalog_schema FOREIGN KEY (schema_name)
        REFERENCES version_catalog (schema_name) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_schema_symbol_catalog_fqni ON schema_symbol_catalog (symbol_fqni);
```

---

## 4. REST API & Protocol Boundaries

### Media Type Standard
Textual `.stvn_d` schema uploads use `Content-Type: application/stvn`; self-describing Strategy `0x08` `.stvn_bd` binary schema uploads use `Content-Type: application/stvn-bin` (or `application/octet-stream`).

### Endpoint Contract
1. **`POST /api/v1/schemas/{name}`** (and binary ingress alias **`POST /api/v1/artifacts/binary/{name}`**):
   * Publishes and indexes a canonical hermetic `.stvn_d` or Strategy `0x08` `.stvn_bd` schema.
   * `201 Created`: Schema verified, persisted to `2/64` CAS, and indexed across `version_catalog`, `schema_source_audit`, and `schema_symbol_catalog`.
   * `200 OK`: Idempotent publication (exact schema name and hash already exist).
   * `202 Accepted`: CAS write succeeded; relational indexing deferred to background sweeper.
   * `409 Conflict`: `SchemaConflict` (name registered to a different hash) or `AliasConflict` (hash registered to a different name, violating the $1:1$ Nominal Bijectivity Law).
   * `415 Unsupported Media Type`: Request `Content-Type` is not an authorized STVN media type.
   * `422 Unprocessable Entity`: Gate 1/Gate 2 failure, >16 MiB capacity overflow, CRC-32C mismatch, non-`0x08` binary strategy (`E028`), or STVN compilation errors.

2. **`GET /api/v1/schemas/{name}/shapes/{signature}`**:
   * Queries metadata for a schema matching a nominal name and structural shape signature.
   * `200 OK`: Match found. Returns JSON metadata.
   * `404 Not Found`: No matching record.

3. **`GET /api/v1/schemas/cas/{hash}`**:
   * Fetches immutable schema definitions by 64-character lowercase SHA-256 CAS hash with content negotiation.
   * `200 OK`: Returns unwrapped `.stvn_d` source (`Content-Type: application/stvn`) by default, or encodes a Strategy `0x08` `.stvn_bd` binary definitions frame (`Content-Type: application/stvn-bin`) when `Accept: application/stvn-bin` is requested.
   * `400 Bad Request`: Hash parameter is not a 64-character hex string.
   * `404 Not Found`: Hash does not exist in CAS storage.

---

## 5. Background Relational Projection Sweeper

The `RelationalProjectionSweeper` executes on a background Virtual Thread on a configurable interval (default 60 seconds):
1. Iterates all physical `<prefix_2>/<full_hash_64>.stvn_cas.stvn` files under `<CAS_ROOT>`.
2. Checks if `cas_hash` exists in `version_catalog`.
3. If absent, unpacks the 2-element `:Tuple` envelope via `StvnCasPackager.unpackSourceText` (`StvnParserConfig.SYSTEM_DEFAULT`), compiles the inner `.stvn_d` schema via `StvnCompiler.compile(..., StvnParserConfig.DEFAULT)`, flattens it via `StvnSchemaFlattener.flatten`, and recomputes the UTF-8 SHA-256 preimage digest.
4. If computed hash $\ne$ filename hash, the file is atomically relocated to `.quarantine/` with a timestamped reason suffix:
   `<CAS_ROOT>/.quarantine/<full_hash_64>.stvn_cas.stvn.<timestamp>.<REASON>.quarantine`
5. If valid, projects the schema into `version_catalog`, `schema_source_audit`, and `schema_symbol_catalog`.
