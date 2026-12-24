# STVN Architectural Specification 02: Content-Addressable Storage (CAS) & Schema Registry

- **Document ID**: `STVN-SPEC-02`
- **Status**: Canonical Specification
- **Version**: 2.1.0
- **Compliance**: Mandatory across all STVN repository servers, storage backends, CLI clients, and IDE publishing integrations.

---

**Table of Contents**

<!-- TOC -->
* [STVN Architectural Specification 02: Content-Addressable Storage (CAS) & Schema Registry](#stvn-architectural-specification-02-content-addressable-storage-cas--schema-registry)
  * [1. 2/64 Physical Storage Topology](#1-264-physical-storage-topology)
    * [Directory Layout](#directory-layout)
  * [2. CAS Envelope Format & Storage Immutability](#2-cas-envelope-format--storage-immutability)
  * [3. Relational Schema Catalog (PostgreSQL & H2 DDL)](#3-relational-schema-catalog-postgresql--h2-ddl)
  * [4. Pure-STVN REST API & Protocol Boundaries](#4-pure-stvn-rest-api--protocol-boundaries)
    * [Media Type & Wire Governance Standard](#media-type--wire-governance-standard)
    * [Endpoint Contract](#endpoint-contract)
  * [5. Background Relational Projection Sweeper](#5-background-relational-projection-sweeper)
  * [6. Pre-Flight Validation & CAS-Invariant Pretty Projection](#6-pre-flight-validation--cas-invariant-pretty-projection)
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
├── .quarantine/
│   └── e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855.stvn_cas.stvn.1772398400000.HASH_MISMATCH.quarantine
└── .sandbox_superseded/
    └── 0a1b2c3d4e5f00112233445566778899aabbccddeeff00112233445566778899.stvn_cas.stvn.1772399100000.SANDBOX_REBIND
```

Dot-prefixed isolation directories (`.quarantine/` for corrupted shards and `.sandbox_superseded/` for prior envelopes archived during `LOCAL_SANDBOX` rebinds or resets) reside outside active 2-character hex shard prefixes (`00`–`ff`) and are skipped by `RelationalProjectionSweeper`.

---

## 2. CAS Envelope Format & Storage Immutability

Once written to an active `2/64` shard, a physical CAS envelope file is immutable. Produced by `StvnCasPackager` and unpacked exclusively under `StvnParserConfig.SYSTEM_DEFAULT`, the `<full_hash_64>.stvn_cas.stvn` document encloses the hermetic `.stvn_d` schema source text inside a root-enclosed 2-element `:Tuple( :SchemaName :StvnDef )`:

```stvn
// e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855.stvn_cas.stvn
{
  :meta {
    #name "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
    #domain "stvn_cas"
    #kind #BODY
  }
  :defs {
    :SchemaName { #minSize 1 #maxSize 255 } :String
    :StvnDef    { #maxSize 4096 #preserveIndent #TRUE } :String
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
    :UserProfile :Tuple( { #size 64 } :Int { #minSize 1 #maxSize 128 } :String )
  }
}
[SHA256-e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855]"""
  )
}
```

1. **Outer `:meta` Identity**: Binds `#name` to the 64-character lowercase SHA-256 digest, `#domain` to `"stvn_cas"`, and `#kind` to `#BODY`.
2. **Element 0 (`:SchemaName`)**: Canonical `.stvn_d` filename identifier (`<name>.<domain>.stvn_d`; `.stvn_bd` binary uploads normalize to `.stvn_d` inside the envelope).
3. **Element 1 (`:StvnDef`)**: Hermetic `.stvn_d` STVN source text enclosed in `"""[SHA256-<hash_64>]\n...\n[SHA256-<hash_64>]"""` with `#preserveIndent #TRUE` (`#T` in compact wire form).

---

## 3. Relational Schema Catalog (PostgreSQL & H2 DDL)

Relational indexing maps nominal schema names, domains, supersession lineage, flattened shape signatures, Pure-IR symbol projections, and per-`:Type` Strategy `0x06` / Strategy `0x07` wire hashes to physical Document CAS hashes using portable ANSI SQL compatible across PostgreSQL 15+ and H2 (`MODE=PostgreSQL`):

```sql
CREATE TABLE IF NOT EXISTS version_catalog (
    schema_name          VARCHAR(255) NOT NULL,
    domain               VARCHAR(255) NOT NULL DEFAULT 'default',
    shape_signature      TEXT         NOT NULL,
    cas_hash             VARCHAR(64)  NOT NULL,
    supersedes_cas_hash  VARCHAR(64)  NULL,
    created_at           TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_version_catalog PRIMARY KEY (schema_name),
    CONSTRAINT uq_version_catalog_cas_hash UNIQUE (cas_hash),
    CONSTRAINT fk_version_catalog_supersedes FOREIGN KEY (supersedes_cas_hash)
        REFERENCES version_catalog (cas_hash) ON DELETE RESTRICT,
    CONSTRAINT ck_version_catalog_no_self_supersede CHECK (
        supersedes_cas_hash IS NULL OR supersedes_cas_hash <> cas_hash
    )
);

CREATE INDEX IF NOT EXISTS idx_version_catalog_domain_name ON version_catalog (domain, schema_name);
CREATE INDEX IF NOT EXISTS idx_version_catalog_cas_hash ON version_catalog (cas_hash);
CREATE INDEX IF NOT EXISTS idx_version_catalog_shape ON version_catalog (shape_signature);
CREATE INDEX IF NOT EXISTS idx_version_catalog_supersedes ON version_catalog (supersedes_cas_hash);

CREATE TABLE IF NOT EXISTS schema_source_audit (
    audit_id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    schema_name        VARCHAR(255) NOT NULL,
    cas_hash           VARCHAR(64)  NOT NULL,
    source_text        TEXT         NOT NULL,
    event_type         VARCHAR(32)  NOT NULL DEFAULT 'PUBLISHED',
    previous_cas_hash  VARCHAR(64)  NULL,
    principal_id       VARCHAR(128) NOT NULL DEFAULT 'anonymous',
    created_at         TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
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
    type_sha256              VARCHAR(64)  NULL,
    type_uuid_v8             VARCHAR(36)  NULL,
    CONSTRAINT pk_schema_symbol_catalog PRIMARY KEY (schema_name, symbol_fqni),
    CONSTRAINT fk_schema_symbol_catalog_schema FOREIGN KEY (schema_name)
        REFERENCES version_catalog (schema_name) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_schema_symbol_catalog_fqni ON schema_symbol_catalog (symbol_fqni);
CREATE INDEX IF NOT EXISTS idx_schema_symbol_catalog_type_sha256 ON schema_symbol_catalog (type_sha256);
CREATE INDEX IF NOT EXISTS idx_schema_symbol_catalog_type_uuid_v8 ON schema_symbol_catalog (type_uuid_v8);
```

---

## 4. Pure-STVN REST API & Protocol Boundaries

### Media Type & Wire Governance Standard
The STVN Schema Registry enforces a **Pure-STVN wire contract** across both the data plane and the control plane (zero `application/json` payloads):

1. **Data-Plane Schema Uploads & Downloads**:
   * Textual `.stvn_d` schema payloads use `Content-Type: application/stvn` (`charset=utf-8`).
   * Self-describing Strategy `0x08` `.stvn_bd` binary schema frames use `Content-Type: application/stvn-bin` (or `application/octet-stream` on binary upload ingress).
2. **Control-Plane Metadata & Error Responses**:
   * Governed exclusively by bundled system schema `repo_api_v1.stvn_repo.stvn_d` (`:package :org/stvnadore/repo/v1`, exposed in `stvnadore-core` via `org.stvnadore.core.stdlib.StvnRepoApi`).
   * **Default Wire Format (`application/stvn-bin`)**: Encodes control-plane responses and `:RepoErrorEnvelope` errors as Strategy `0x07` (`ExplicitSha256`) + Bit 7 CRC-32C trailer (`controlByte = 0x87`) frames verified in `O(1)` memory via `StvnRepoApi.repoApiWireRegistry()`.
   * **Opt-In Hermetic Text Format (`Accept: application/stvn`)**: Formats control-plane responses and `:RepoErrorEnvelope` errors as 2-space hermetic `#BODY` documents declaring `:meta { #kind #BODY }` and `:defs { :use [ :org/stvnadore/repo/v1 { #strip } ] }`.
   * Requests specifying an unsupported `Accept` media type (such as `Accept: application/json`) receive `406 Not Acceptable` encoded as `application/stvn-bin` `:RepoErrorEnvelope` (`#5 :ProtocolError`).

```stvn
// health_response.stvn
{
  :meta {
    #kind #BODY
  }
  :defs {
    :use [ :org/stvnadore/repo/v1 { #strip } ]
  }
  :type :ServerHealth
  :body (
    "2.1.0"
    "2.1.0"
    #IMMUTABLE
    #API_TOKEN
    #FALSE
    #TRUE
    #TRUE
    #Some "ci_publisher"
    [ "commerce" "observability" ]
  )
}
```

### Endpoint Contract

1. **`GET /api/v1/health`**:
   * Returns `200 OK` (or `503 Service Unavailable` when storage or database health checks fail) with `:ServerHealth`.

2. **`POST /api/v1/schemas/{name}`** (and binary ingress alias **`POST /api/v1/artifacts/binary/{name}`**):
   * Validates, persists, and indexes a hermetic `.stvn_d` (`application/stvn`) or Strategy `0x08` `.stvn_bd` (`application/stvn-bin`) schema.
   * **Request Headers**:
     * `Authorization: Bearer <token>` (mandatory when `AuthMode` is `#API_TOKEN`).
     * `X-STVN-Expected-CAS: <64_hex>` (optional pre-flight SHA-256 preimage integrity assertion).
     * `X-STVN-Supersedes-CAS: <prior_64_hex>` (optional evolutionary lineage pointer verified against `version_catalog.cas_hash`).
     * `X-STVN-Dry-Run: true` (executes full auth, domain ACL, Gate 1/2 validation, CAS preimage hashing, and conflict checks without disk or database writes, returning `200 OK` `:DryRunVerdict`).
   * **Responses**:
     * `201 Created`: New schema persisted to `2/64` CAS and indexed; returns `:SchemaCatalogEntry` with `Location` and `X-STVN-Warnings-Count` headers.
     * `200 OK`: Idempotent publication (exact `schema_name` and `cas_hash` already exist returning `:SchemaCatalogEntry` with `X-STVN-Warnings-Count`), or dry-run verdict (`X-STVN-Dry-Run: true` returning `:DryRunVerdict`).
     * `202 Accepted`: CAS envelope persisted; relational projection deferred to background sweeper (`:SchemaCatalogEntry` with `X-STVN-Warnings-Count`).
     * `401 Unauthorized` / `403 Forbidden`: Missing/invalid bearer token (`#5 :ProtocolError`) or unauthorized `#domain` (`#3 :DomainForbiddenError`).
     * `409 Conflict`: `SchemaConflict` or `AliasConflict` (`#2 :ConflictError`).
     * `415 Unsupported Media Type`: Non-STVN `Content-Type` (`#5 :ProtocolError`).
     * `422 Unprocessable Entity`: Gate 1/2 validation failure, `X-STVN-Expected-CAS` preimage mismatch, or unresolved `X-STVN-Supersedes-CAS` lineage (`#1 :NonEmptyDiagnosticList`).

3. **`GET /api/v1/schemas?domain=&q=&limit=100&offset=0`**:
   * Lists cataloged schemas ordered deterministically with pagination (`limit` capped at `1024`), returning `200 OK` `:CatalogPage`.

4. **`GET /api/v1/schemas/{name}`** and **`GET /api/v1/schemas/{name}/source`**:
   * `GET /api/v1/schemas/{name}` returns `200 OK` `:SchemaDetail` (catalog entry, `supersededByCasHashes`, and all `:SymbolSummary` records carrying `:SymbolRootKind` plus Strategy `0x07` `typeSha256` and Strategy `0x06` `typeUuidV8` digests).
   * `GET /api/v1/schemas/{name}/source` returns the unwrapped `.stvn_d` source (`application/stvn`) or Strategy `0x08` `.stvn_bd` binary definitions frame (`Accept: application/stvn-bin`) with `ETag: "<cas_hash>"`.

5. **`GET /api/v1/schemas/cas/{hash}`** (Document CAS Lookup):
   * Fetches an immutable schema definition by its 64-character lowercase SHA-256 Document CAS Hash (`StvnSchemaFlattener.flatten` preimage digest), returning `.stvn_d` (`application/stvn`) or Strategy `0x08` `.stvn_bd` (`Accept: application/stvn-bin`).

6. **`GET /api/v1/schemas/wire-sha256/{typeHash}?domain=<d>&fqni=<f>`** and **`GET /api/v1/schemas/wire-uuid/{uuid}?domain=<d>&fqni=<f>`** (Autonomous Strategy `0x07` & `0x06` Per-`:Type` Wire Resolution):
   * Resolves the owning `.stvn_d` schema document from a 32-byte Strategy `0x07` root `:Type` wire digest (`StvnSchemaHasher.computeSha256(schema)`) or 16-byte Strategy `0x06` UUIDv8 digest (`StvnSchemaHasher.hashSchema(schema)`), which are mathematically distinct from the file-level Document CAS Hash.
   * `200 OK`: Exactly one cataloged schema matches (after optional `domain` and `fqni` narrowing); returns `.stvn_d` or `.stvn_bd` with `X-STVN-Document-CAS` and `X-STVN-Symbol-FQNI` headers.
   * `409 Conflict`: Two or more distinct cataloged schemas export an identical helper `:Type` wire hash without disambiguating `domain`/`fqni` parameters; returns `:RepoErrorEnvelope` (`#4 :AmbiguousWireTypeError`).
   * `404 Not Found`: No cataloged `:Type` matches (`#5 :ProtocolError`).

7. **`PUT /api/v1/sandbox/schemas/{name}`** and **`POST /api/v1/sandbox/reset`** (`LOCAL_SANDBOX` Mode Only):
   * Disabled (`404 Not Found`) when `RegistryMode` is `#IMMUTABLE`.
   * `PUT /api/v1/sandbox/schemas/{name}` requires header `If-Match-CAS: <existing_64_hex>` (`409` `#STALE_SANDBOX_CAS` on mismatch), archives the prior CAS shard to `.sandbox_superseded/`, and returns `200 OK` `:SandboxRebindReceipt`.
   * `POST /api/v1/sandbox/reset` requires header `X-STVN-Confirm-Sandbox-Reset: true`, archives active sandbox shards to `.sandbox_superseded/`, clears catalog projections, and returns `200 OK` `:SandboxResetReceipt`.

---

## 5. Background Relational Projection Sweeper

The `RelationalProjectionSweeper` executes on a background Virtual Thread on a configurable interval (default 60 seconds):
1. Iterates physical `<prefix_2>/<full_hash_64>.stvn_cas.stvn` shards under `<CAS_ROOT>`, skipping dot-prefixed `.quarantine/` and `.sandbox_superseded/` directories.
2. Checks whether `cas_hash` already exists in `version_catalog`.
3. If absent, unpacks the 2-element `:Tuple` envelope via `StvnCasPackager.unpackSourceText` (`StvnParserConfig.SYSTEM_DEFAULT`), validates the inner `.stvn_d` schema via `StvnCatalogSchemaValidator.validateForRepository`, and verifies `casHash == filenameHash`.
4. If verification fails or conflicts with `version_catalog`, atomically relocates the shard to `.quarantine/<full_hash_64>.stvn_cas.stvn.<timestamp>.<REASON>.quarantine`.
5. If valid, projects the schema and all per-`:Type` Strategy `0x06`/`0x07` wire digests into `version_catalog`, `schema_source_audit`, and `schema_symbol_catalog`.

---

## 6. Pre-Flight Validation & CAS-Invariant Pretty Projection

To guarantee zero drift between local authoring tools (`stvn-repo` CLI and IntelliJ IDEA) and server HTTP `422` ingress:
1. **Shared Gate 1/2 Validator (`org.stvnadore.core.validation.StvnCatalogSchemaValidator`)**: Enforces Perimeter bounds (`16,777,216` USV code points and `64 MiB` UTF-8 wire bytes -> `E012`), Gate 1 extension and POSIX stem hygiene (`E005`, `E031`, `E032`, `E034`), and Gate 2 explicit `#name`/`#domain` completeness, `W001` slot-0 (`E031` `ERR_SCHEMA_IDENTITY_MISMATCH`) and slot-1 (`E033` `ERR_DOCUMENT_DOMAIN_MISMATCH`) promotion, and flat `#DEFS` structural purity using `0`-based USV coordinates strictly within `E001`–`E040`.
2. **CAS-Invariant Pretty `.stvn_di -> .stvn_d` Projection (`StvnSchemaFlattener.projectPrettySchema`)**: Authors developing multi-file `.stvn_di` schema graphs project the full non-system `:include` closure into human-readable 2-space multi-line `.stvn_d` source via `AstPrettyPrinter` while verifying byte-for-byte SHA-256 preimage equivalence (`SHA-256(flatten(prettyStvnD)) == SHA-256(flatten(modularStvnDi))`). Authored flat `.stvn_d` files preserve their `//` comments verbatim inside the CAS envelope.
