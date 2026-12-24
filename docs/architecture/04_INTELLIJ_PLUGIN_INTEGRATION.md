# STVN Architectural Specification 04: IntelliJ Platform Integration

- **Document ID**: `STVN-SPEC-04`
- **Status**: Canonical Specification
- **Version**: 2.1.0
- **Compliance**: Mandatory across all STVN IDE plugins, language server protocols, and editor integrations.

---

**Table of Contents**

<!-- TOC -->
* [STVN Architectural Specification 04: IntelliJ Platform Integration](#stvn-architectural-specification-04-intellij-platform-integration)
  * [1. PSI & Grammar Architecture](#1-psi--grammar-architecture)
  * [2. Canonical IR & PSI Bridge](#2-canonical-ir--psi-bridge)
  * [3. VOP Hermetic Projection, Canonicalization & Namespace Browser (`2.0.1` GA)](#3-vop-hermetic-projection-canonicalization--namespace-browser-201-ga)
  * [4. Non-Blocking Event Dispatch Thread (EDT) Discipline](#4-non-blocking-event-dispatch-thread-edt-discipline)
  * [5. Sub-Token Diagnostic Precision & Structural Immunity](#5-sub-token-diagnostic-precision--structural-immunity)
  * [6. Interactive Scaffolding & Auto-Healing](#6-interactive-scaffolding--auto-healing)
<!-- TOC -->

---

## 1. PSI & Grammar Architecture

The STVN IntelliJ plugin implements language parsing via Grammar-Kit (`stvn.bnf`) and JFlex (`stvn.flex`), generating a strongly typed Program Structure Interface (PSI) tree rooted at `StvnFile`:

* `StvnPayloadFile` (`.stvn`): Canonical hermetic payload document containing `:type` and `:body` blocks (with optional `:defs`, zero `:include` statements).
* `StvnDefinitionsFile` (`.stvn_d`): Hermetic definitions schema (canonical CAS unit) containing `:defs` (zero `:include` statements).
* `StvnPayloadIncludeFile` (`.stvn_i`): Modular payload document requiring external module loader, containing `:type`, `:body`, optional `:defs`, and `:include` directives.
* `StvnDefsIncludeFile` (`.stvn_di`): Modular definitions schema module containing `:defs` and `:include` directives.
* `StvnBinaryFileType` (`.stvn_b`): Binary hermetic payload document.
* `StvnBinaryDefsFileType` (`.stvn_bd`): Binary hermetic definitions schema.

---

## 2. Canonical IR & PSI Bridge

The plugin bridges IntelliJ PSI elements with core `org.stvnadore.core.ir` immutable Canonical IR records (`StvnDocument`, `StvnDefsCatalog`, `StvnSchema`, and `StvnValue`):
* PSI elements provide source text offsets, file references, and syntax highlighting spans.
* Core Canonical IR records provide ANTLR-decoupled, CPU-bias-free (`BigInteger` / `BigDecimal`) type resolution, algebraic validation, fault-isolated recovery (`PoisonedSchema`, `StvnErrorValue`), and binary serialization logic.
* `StvnCompiledDocumentCache` memoizes compilation outcomes per PSI modification stamp, `StvnPreludeBridge` exposes bundled system schemas (`StvnPrelude` `:org/stvnadore/prelude/*` and `StvnRepoApi` `:org/stvnadore/repo/v1`) for zero-I/O `:use` resolution, and `StvnSourceOffsets` converts Unicode scalar value (USV) diagnostics to UTF-16 editor offsets with zero surrogate drift across **30** local inspections, **15** intention actions, and active editor/project actions.

---

## 3. VOP Hermetic Projection, Canonicalization & Namespace Browser (`2.0.1` GA)

`StvnVopProjectionService` and the `STVN >` editor/project context menu (`StvnEditorPopupMenuGroup`, `16` active `<actions>` registrations in `META-INF/plugin.xml`) provide deterministic workspace projection and module inspection:
1. **Extract Hermetic Schema (`.stvn_d` — `#DEFS` Only):** Traverses transitive `:include` graphs, purges `W003` tautologies, and copies or exports a flattened `#DEFS` schema in **Pretty** or **Compact CAS** format (also bound under **Build | Export Hermetic STVN Schema (`.stvn_d`, Compact CAS)** via `StvnBuildExportSchemaCompactCasAction` for offline and CI/CD repository staging).
2. **Extract Hermetic Payload (`.stvn` — Includes `:body`):** Projects modular `.stvn_i` or `.stvn` units into self-contained `#BODY` documents in **Pretty** or **Compact** format.
3. **Canonicalize Active Buffer In-Place:** Rewrites the active editor buffer into **Pretty IR** or **Compact IR** inside a single undoable `WriteCommandAction` (guarded by confirmation when comments or authoring sugar would be elided).
4. **3-Scope Namespace Dependencies Browser (`Ctrl+Alt+N` / `StvnBrowseNamespaceAction`):** Inspects effective `:defs`, `:type` (full static schema closure or `Alt+D` direct `:type` references only), and instantiated `:body` symbol closures (pruning unchosen sum branches and empty collection element types with saturation short-circuiting and a configurable `500 ms` upper-bound cutoff), 5-tier merged signatures, and unified bottom-up constructive VOP grounding depths (`Use Depth`).

---

## 4. Non-Blocking Event Dispatch Thread (EDT) Discipline

To maintain IDE responsiveness and prevent UI freezes:
* **Background Type Checking**: `StvnExternalAnnotator` runs STVN compilation and Canonical IR lowering off the EDT in a background daemon thread (`doAnnotate()`), applying `AnnotationHolder` visual markers during the EDT pass (`apply()`).
* **Non-Blocking Projections & Popups**: Hermetic file extraction, `ReadAction.nonBlocking` namespace closure computation, and `STVN Available Packages` workspace scanning execute off the EDT (`ActionUpdateThread.BGT`), committing VFS/Document writes strictly on the EDT inside `WriteCommandAction`.
* **Pre-Flight Schema Repository Publishing (`2.1.0`)**: `PublishSchemaAction` and `Settings | Tools | STVN Schema Registries` execute offline Gate 1/2 validation and CAS-invariant `.stvn_di -> .stvn_d` pretty projection off the EDT via `StvnCatalogSchemaValidator.prepareForPublication` before dispatching Pure-STVN `0x87` (`repo_api_v1.stvn_repo.stvn_d`) dry-run and publish requests to `stvnadore-repository`.

---

## 5. Sub-Token Diagnostic Precision & Structural Immunity

The plugin maps `StvnDiagnostic` (`canonicalCode`, `symbolicId`, `startOffset`, `endOffset`) coordinates to exact PSI spans:
* If a payload literal in `:body` is malformed, only that specific leaf token is underlined with an error squiggle, while `StvnErrorValue` preserves $M == N$ container cardinality so sibling values do not trigger false cascade errors.
* Container cardinality underflows ($M < N$) pin strictly to the closing container delimiter (`)`, `]`, `}`), and overflows ($M > N$) pin strictly to the contiguous excess element slice `[elem_N.start, elem_{M-1}.end)`.
* **Structural Immunity Invariant**: Root curly braces `{ ... }`, opening container delimiters, the `:type` header, and the `:defs` block remain immune from error squigglies when errors occur inside `:body` values.

---

## 6. Interactive Scaffolding & Auto-Healing

* **Generate Schema Data Skeleton (`StvnSchemaSkeletonIntentionAction`)**: Triggered by `Alt+Enter` (macOS: `⌥Enter`) on `:type` or an empty `:body` section. Recursively expands the resolved `:type` contract into valid exemplar literals with live template tab-stops.
* **Trap 2 Map Auto-Healer (`StvnMapAutoHealerQuickFix`)**: Detects flat lists authored in `:Map` slots and atomically wraps them into canonical paired bracket syntax (`{ [ key val ] }`).
* **VOP `#CONST` Law 1 & Law 2 Quick-Fixes + `STVN Available Packages` Locator**: Extracts inline `#CONST` metadata/composite schemas into nominal `:Type` declarations (`E008`), rebrands asymmetric `#CONST` slot references (`E027`), and resolves unimported `:use` packages interactively (`E035`).
* **Recursive Sum-Container & Scope-Verified Lexical Type Inlay Hints (`StvnTypeInlayHintsProvider`)**: Renders recursive interior and single closing-delimiter trajectory inlays across explicit, implicit, and mixed `:Union`, `:Option`, and `:Either` containers, displaying in-scope short nominal identifiers by default (preserving two-hop renamed `:use` alias traces) with a synchronized live toggle for full canonical FQNIs.
