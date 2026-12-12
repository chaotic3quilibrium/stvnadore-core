# Architectural Specification: Null Isolation and Codebase Soundness

This document defines the rules for null safety and optional data in the codebase. Every package in this project belongs to one of three tiers.

---

**Table of Contents**

<!-- TOC -->
* [Architectural Specification: Null Isolation and Codebase Soundness](#architectural-specification-null-isolation-and-codebase-soundness)
  * [Global Default Rule](#global-default-rule)
  * [Tier Matrix](#tier-matrix)
    * [Tier 1: Primary Logic Core](#tier-1-primary-logic-core)
    * [Tier 2: Boundary Translation Layers](#tier-2-boundary-translation-layers)
    * [Tier 3: External and Generated Code](#tier-3-external-and-generated-code)
    * [Diagram](#diagram)
  * [Enforcement and Compliance](#enforcement-and-compliance)
<!-- TOC -->

---

## Global Default Rule
Any package not explicitly listed under Tier 2 or Tier 3 belongs to Tier 1 (Null-Prohibited Zone). All packages in the codebase belong to a defined tier.

---

## Tier Matrix

### Tier 1: Primary Logic Core
* **Scope**: All packages by default (for example: `org.stvnadore.core.ir`, `org.stvnadore.core.validation`, `org.stvnadore.core.printer`, `org.stvnadore.core.io`).
* **Null Safety Rules**:
    - Do not use `null`. Set the global compilation environment to `@NullMarked`.
    - All record components, class fields, method arguments, and method return values must be non-null.
    - Represent missing data with `java.util.Optional<T>` or domain algebraic data types.
    - Do not assign `null` to local variables.
    - Do not convert `Optional` objects to raw references with `.orElse(null)`. Do not assign `Optional` values to variables that accept `null`.
    - Process `Optional` chains with functional methods (`.map()`, `.flatMap()`) or end them with explicit exception handling (`.orElseThrow()`).
    - Do not write defensive null checks (such as `if (param != null)` or `Objects.requireNonNull(param)`) for Tier 1 parameters. Compile-time guarantees eliminate null references in Tier 1.
* **Rules for AI Tools and Developers**: Human developers and AI coding tools must not add `@Nullable` to Tier 1 constructors or record components to resolve compilation or analysis warnings.

### Tier 2: Boundary Translation Layers
* **Scope**: Specific boundary packages that interface with external or generated structures (`org.stvnadore.core.lowering`, `org.stvnadore.core.binary`, `org.stvnadore.core.mapper`).
* **Null Safety Rules**:
    - You can use `null` checks only at the entry boundary where external types enter the engine.
    - Handle all `null` or uninitialized states at the boundary method immediately. Convert missing values to monadic error types (returned result values) or domain types. Fail fast.
    - Data that moves from Tier 2 into Tier 1 must not contain `null` references.

### Tier 3: External and Generated Code
* **Scope**: Package directories with tool-generated code (for example: `org.stvnadore.core.parser`).
* **Null Safety Rules**:
    - Isolate generated code by injecting `@NullUnmarked` during the build lifecycle.
    - Treat Tier 3 code as untrusted code with unknown nullability.

---

### Diagram

Live Link: [Tier Matrix](https://mermaid.live/view#pako:eNqVVm1u2zgQvcqARYEWkFNL8kesAIsmjhMEyBcSpbtotAjG0sjmmiYFkkrspgX2EHvCPcmCsuU4rhZI9cOwhpw3b94Mh3pmqcqIRSwX6imdorYQHyU6kQAAphxPNBZTiMP7hMWcNIQRjBaWtEQBKDM4JUkaLWUwVBkl7M_a1z0Z15RaruQWpnvi8GF0-eU-YZ8vSyHu5Bz1jDL4cCb_otRhoYWjkovs4w5gHD7cDq-uR_cJu01VQRHESonWZEPCJQMflJ7sGfsoMVOa9lL3U6A2pJvw4sP47tYBWrSlieBOWl0aB_YJ7uRMqicJjiaOueB2uYVAMnN_f1YrqNUKIjhSpcxQLyHWKI3ASo5zXJI2b1Ur2E16g1lgOsMJmcaUhXoizeXEg4bFMZeol41LcyyKBqmCh6trp9NIWr18oXBYUTYRrOyyFALSKaUzA0qKpQc5ctHK0ViYosxERWiOBVgFF0pixlO4IVMKa0BpuC41tc5uIF4WZN6itV9r7UdwrfnccTpXE57CUGmCD6dCjVHAMeVYCvvxrZr72x16UfXnriD-blkOXeou6KYs4yVkq8CNFeK6sQCPKHhWNUrjcqG5tNTsytXHn2ne3J2PXOVuSkEmgq-k1apOpcEJeTDnxnA5gQwtAhq4KlxsFK4eh8ex8UAqlwdJwx9pu8TVyufV6RAESoKmVOnsLZU7ujs7P75P2FDNCy5IV-NkJHOlU5qTtHCBVvPFTjqjy5Orm-Fo2-9E4MRE0PpDcGkjFAJav5PWSsO_f_8DJ3wB47pZ7dYZ5BJWZ_QAJD2ShifCGa2NPmgn1v-n8f49HDu5ToR6MrUxDqHV-u17wl5myGZYrhv6O8TBZnuw3n5aokZpiTK4VLLl9IQvKEoy8GlTjZWzv0NiWzDB5WzDpZIXWntVgNVgNfBq3lZ4YeP-Nap5Ua4-u68zaHaSSraqJuHyETVHaZu5DwUaA8YundJrc-psx5SDDW_dAuRciOhdThRQ4Bmr1Yyid5R3Op3O-rX1xDM7jYJi4aVKKB298_NgEPYPfsYMXmPmYdrfYObdAbXHv47pb2NmaZ7SC2YQpN0u_TLm2N19r6j6eTcfbGB7nX5nf4eqXyxqQ4ZmilrjMoIOdBqCvQoIceitLmSvvl69zb1Yl-FgxyXw6lvJW10Mtba7G31vNUq9elx69UCqldvxqFrKWx_zLSUOmMcmmmcssrokj81Jz9G9smfnnjA7pTklLIKEacrKRavKO2GJ_ME8VqD8qtS89taqnExZlKMw5LGyyNDSMceJxpctJDPSQ1VKy6JuhcCiZ7Zgkd_u7XX93n4_DNrtTrfb63ps6cx7g363H_bbg3439Ae94IfHvlVB_b1wv9ffH_SCdt_vtdudjsco41bpi9XXV_UR9uM_tZwhKg)

TinyURL Link: [Tier Matrix](https://tinyurl.com/ym873phb)

```mermaid
flowchart TB
    subgraph T3["Tier 3: External and Generated Code"]
        direction TB
        T3_ENV["@NullUnmarked (Injected at Build)"]
        T3_SCOPE["Scope: Tool-generated code (org.stvnadore.core.parser)"]
        T3_STATUS["Status: Untrusted / Unknown Nullability"]
    end

    subgraph T2["Tier 2: Boundary Translation Layers"]
        direction TB
        T2_SCOPE["Scope: Boundary packages (org.stvnadore.core.lowering, org.stvnadore.core.binary, org.stvnadore.core.mapper)"]
        T2_OPS["Entry Boundary Actions: Entry null checks only, fail-fast handling, map to Monadic Results or Pure-IR Types"]
    end

    subgraph T1["Tier 1: Primary Logic Core (Global Default)"]
        direction TB
        T1_ENV["@NullMarked"]
        T1_SCOPE["Scope: All core packages by default (org.stvnadore.core.ir, org.stvnadore.core.validation, org.stvnadore.core.printer, org.stvnadore.core.io)"]
        T1_RULES["Rules: Zero null usage, missing data as Optional or ADTs, no defensive null checks, no @Nullable on records"]
    end

    subgraph BUILD["Compiler and Enforcement Matrix"]
        ENFORCE["Compiler Flags: -Xlint:all -Werror — Fix boundary translation in Tier 2; never weaken Tier 1 rules"]
    end

    %% Data Flows
    T3 -->|"Untrusted External Types"| T2
    T2 -->|"Guaranteed Non-Null Values / Optionals"| T1

    %% Enforcement links
    BUILD -.->|"Injects @NullUnmarked"| T3
    BUILD -.->|"Enforces boundary handling"| T2
    BUILD -.->|"Enforces non-null invariants"| T1

    %% Class styles
    classDef t3Style fill:#fee2e2,stroke:#ef4444,stroke-width:2px,color:#1f2937;
    classDef t2Style fill:#fef3c7,stroke:#f59e0b,stroke-width:2px,color:#1f2937;
    classDef t1Style fill:#dcfce7,stroke:#22c55e,stroke-width:2px,color:#1f2937;
    classDef buildStyle fill:#f1f5f9,stroke:#64748b,stroke-width:1px,stroke-dasharray: 4 4,color:#1f2937;

    class T3,T3_ENV,T3_SCOPE,T3_STATUS t3Style;
    class T2,T2_SCOPE,T2_OPS t2Style;
    class T1,T1_ENV,T1_SCOPE,T1_RULES t1Style;
    class BUILD,ENFORCE buildStyle;
```

---

## Enforcement and Compliance
1. Compile all packages with the `-Xlint:all` and `-Werror` flags.
2. Resolve static analysis and IDE warnings by changing structural boundaries in Tier 2. Do not weaken Tier 1 type rules to resolve warnings.
