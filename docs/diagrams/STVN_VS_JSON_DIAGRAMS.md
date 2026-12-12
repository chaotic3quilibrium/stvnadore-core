# STVN 2.0.0 GA vs. JSON & JSON Schema — Visual Mental Models

Companion visual diagrams for the **`STVN (2.0.0) vs. JSON & JSON Schema`** Study Notebook. All syntax, extensions, diagnostic codes, and wire strategies conform strictly to STVN `2.0.0` GA.

---

## 1. The 3-Stage JSON Boundary Tax vs. Single-Pass STVN Pure-IR

Live Link: [The 3-Stage JSON Boundary Tax vs. Single-Pass STVN Pure-IR](https://mermaid.live/view#pako:eNqdle1u2zYUhm_lgBlaB7UcifJXtDVYbEtrgiUxLDc_WnUBLR3LXChSo6jYXhBgF7Er3JUMkhzH6zqgK_9Q0jl6z8vDh9IjiVWCxCNLodbximkDP88iCQAQC1YUE1zCr4WSsORCeEdB4I98v10Yre7ROxr36ZAOd7fWmidm5dF8046VUNo7suvx_Wdya6Zf5ALXt_dyftAf2_b_lCvMg5y7z4Ku3wt6e8HByAnO6bcI0heHp-PuXjDoDQJn8C2Czk7QHwY9_3QvSP3BxP0Kh41kUS5SzfIVXIY313dTZlYfIzILxjCkvdP6IbxppjBeYcaA2tS2HAot1woNSxGmqjDWOxXDlOcouMTjiHxqxKuRcI2x4UruKajGpV2VYWt4Pw-sYVNgtDVYROST53kVHwfJzseINMUcr8mdMl2g_mGhT86W_S7ECnVc1chZYYD-0nPBAqcOT8pc8JgZhHvcFlDKBJdcYlIHKwcLnnB4BVFUTvzzSaWwM1FRdWCC7k1Q7x8d8WXKJdZ6NzlKa620SCDBJSuFqR8riTdLuGldH8NCMxmvINdqwWVaR18vlc6YeQ1MSmVY1StLSbH9ogt378L1YIZLsWvuFcvzXUO-S3BZQIIx24JRoNkaQqOfq8lSCHgoQGXcGEyAZQueltxsdwuo1JhoVWnHIJTKV0rgF3fFBss6g0unmWgzuU0CyuRfhIXz2z1h1TXQjt2x4adzaIVcpgIhYFxYY6EKTGCKmmdoUMNff_wJrjXnqCFUpUwkFsXXMBZWjM1xY6DVqQ4MnEA93_HjZlc0jLhkeruL3y2qPjGD6RbsjT04blbdfA0OZCsaazcuWGdQX9EXu7X0lBVFxer78BZewQfUypqzBbR823aa4k1lD8azseXSMbwBl44gfHdu0V6_znhggifM4LkQKq6pGFWrL1qHvuiBL_rsy4Gx0gitH69LIa6YvsekKXqRZaVhC4EwLTVaFzMIzYOcqLjMUJqdr_RCGkxRwwmMeDrBmGdMQJizuGH8Ct6-hev6TV9rpW-ZKBEuCiVqkwfmnANzFbeX7IEBdWCiMsYlzDBWOil23LHfSoRrlXHJBIw0k0lR9YsOGuu7SHPkrniRMROv_E2MNbB1StVmqPE-gc84HgkV32PyH94akMMG5LABOXwBmbRJqnlCPKNLbJMMdcaqW_JYpUTErDDDiHgQEY1JubHqL21EIvlE2iRn8oNS2fPbWpXpinhLJgpskzKvdnjCWarZSwrKBPVYldIQr1crEO-RbIhHHdrpnnbdrt3vOdQeum2yJV7X7XT79sB2u_ZwaPfswVOb_F6XtDvDQa9NMOFG6avmr1z_nJ_-BkKYYwI)

TinyURL Link: [The 3-Stage JSON Boundary Tax vs. Single-Pass STVN Pure-IR](https://tinyurl.com/33knfy97)

```mermaid
flowchart LR
    classDef json fill:#FFEBEE,stroke:#C62828,stroke-width:2px,color:#000000;
    classDef warn fill:#FFF3E0,stroke:#EF6C00,stroke-width:2px,color:#000000;
    classDef stvnT3 fill:#F3E5F5,stroke:#7B1FA2,stroke-width:2px,color:#000000;
    classDef stvnT2 fill:#FFF9C4,stroke:#F57F17,stroke-width:2px,color:#000000;
    classDef stvnT1 fill:#E8F5E9,stroke:#2E7D32,stroke-width:2px,color:#000000;

    subgraph JSON_Path["RFC 8259 JSON + JSON Schema 2020-12 (3-Stage Post-Hoc Pipeline)"]
        direction LR
        J0["Raw UTF-8 JSON Bytes"]:::json
        J1["Stage 1: JSON Parser<br/>f64 coercion past 2^53 - 1<br/>Duplicate keys undefined<br/>Raw bidi & \uDEAD pass"]:::warn
        J2["Stage 2: JSON Schema Engine<br/>Open-world default<br/>oneOf O(N) branch probing<br/>'format' annotation-only"]:::warn
        J3["Stage 3: Reflection Mapper<br/>$defs decay to raw String<br/>null vs omitted ambiguity<br/>Optional(null) loophole"]:::json
        J0 --> J1 --> J2 --> J3
    end

    subgraph STVN_Path["STVN 2.0.0 GA (Single Fail-Closed Perimeter — 3-Tier Soundness)"]
        direction LR
        S0["Text (.stvn / .stvn_i)<br/>or Binary (.stvn_b Strategy 0x07)"]:::stvnT3
        S1["Tier 3 -> Tier 2 Perimeter<br/>Pass 1: USV & Zero-Tab (E001)<br/>Binary: CRC-32C + 32B SHA-256<br/>validateAllocationBounds()"]:::stvnT2
        S2["Tier 1 Core (@NullMarked)<br/>Immutable Pure-IR StvnDocument<br/>BigInteger / BigDecimal Space<br/>M == N StvnErrorValue Isolation"]:::stvnT1
        S3["Java 21 Domain Records<br/>Opaque Nominal Brands (E027)<br/>NominalSchemaMismatchException<br/>Zero null / Optional(null) Blocked"]:::stvnT1
        S0 --> S1 --> S2 --> S3
    end

```

---

## 2. Format Adoption & STVN 2.0.0 File-Extension Decision Tree

Live LInk: [Format Adoption & STVN 2.0.0 File-Extension Decision Tree](https://mermaid.live/view#pako:eNqVVttu2zgQ_ZUB8-KgcqLIl7jsoovElraXNO3G6UNbLQpKHNncSqQypBK7Qf59oYsdZ5MWrZ8oc-bMOTOHlG5ZaiQyzrLc3KRLQQ4uZzHFGgAgzYW1M8zgCjKV53wvHERBNPOsI_MN-d7RaDya-t1j_0ZJt-RBufJSkxvie37ze_EI7V9rdAcYRdEg9LeAYTSe-r8P6HDlNgwn0Sh8vgUMwuPZIPhtwERtCQ7CUTTa4h2fHkUnv4_nSJRbxeFpGG4Bp-NgEkx-BXADOneC3G3MpkY7Mjkkxi2hJCOrFOmPhA5fCi0hNdpWBRL0DIG50c2G0g5Jizqn0lLQev_PmN1xzq8eFYB-H2J2bjh8qJJcpZCQubFIcBHOLxswQzAg2S8FuTXcYLI05lvMoN9_CW8RyzfW6C8xq5dwEU1hEoyew5v5-3MQDsoWE-UCG6ze-9Ipo0XOIRWlqwjhWgnghhaHCl12SFlaAxzW1tlqtEIrp75jjXipkCCAk-nZfsz-4ZzXkT9Q9Qkth9ebXlika5Wi18C-Fdk34UFeMyMPDNWNzNRiI0xp-fdtzObpEgsBEjNVUzDagtH5Gnp7szCa72_6I4UTUIp1boSE3t7p-9mnJzvewLbcGgAOXYEzlZCgdVd9hpl9Z-RtzC7wqlKEFrjSaV7JtosiJWNt7TO0u2XqEl3utgHQe2dklQva78DDlZu9_hKzA-uu9VepOi1fX59Pzz7OwlbTJa5cJXIo2lywDc1mK8qFc6jBGeggIMHMEML0ZN4O3C7b0dTH9Ule5wZ6r5AKdCqFwybxo1Zuf0d_VNTe3_AwBKdKC1o_JTcqunl30TtC73U-GNlUaKNVKvKmdKWVg15wOB6CXQqSSi_aMF6gE0DtDKS3HUJ9CpcqUQ7l00K3jFrS94RO7xklDynNHQmHizX4K38CFvOsL9GmpBKlF_U9JWjdBJ6uHcLoGbTkiso6KIRLl6C0Rmr_blklSv_IfLVDOXzoHDszaVWgdh3PUyPXP7MfrjYnqnHFIwt2-T-14L0DVXdgfm7A7nA9OZasynPglUWwqSnx8UgeENr13v6O4l80XBf6A8PN3bXeKNtcBP9z3HLj-11JQd86LIAwNUWBWqJ88Wtue0DnkdvuzfaAzGck009NuYbSWNc3JJFgdvIX3ChCyEgU-MiTxzB_ddIPRmN4BtOLaX8QTJ902YeKFii_xCxcpcqihKODVc0FtW2uz150cnlyBqE_GO7zpkrLMPM218l2VevfXWfeTnyi9GYv2WYkdXIiCLvnVNiuZSRK5rEFKcm4owo9ViAVon5ktzXzmLklFhgzDjEjlNWq37yaYxbrO-axUujPxhSbbDLVYsl4JnKLHqtKKRzOlFiQuA-p50hTU2nH-KhBYPyWrRgPjoKD4fPhYOiPR0eBPxl4bM34cHAwHPvH_mDoTyb-yD--89j3pqR_MDkeeQylcobetZ9xzdfc3X-nCi75)

TinyURL Link: [Format Adoption & STVN 2.0.0 File-Extension Decision Tree](https://tinyurl.com/33a879pa)

```mermaid
flowchart TD
    classDef q fill:#E3F2FD,stroke:#1565C0,stroke-width:2px,color:#000000;
    classDef json fill:#FFF3E0,stroke:#EF6C00,stroke-width:2px,color:#000000;
    classDef text fill:#E8F5E9,stroke:#2E7D32,stroke-width:2px,color:#000000;
    classDef bin fill:#F3E5F5,stroke:#7B1FA2,stroke-width:2px,color:#000000;
    classDef trap fill:#FFEBEE,stroke:#C62828,stroke-width:2px,color:#000000;

    Start{"Control both producer<br/>and consumer (or own<br/>internal boundary)?"}:::q

    Start -- "No: Public browser REST<br/>or 3rd-party webhook" --> KeepJson["Keep RFC 8259 JSON at public edge<br/>(Optional: capture via :org/ietf/rfc8259/json<br/>and sanitize at Tier 2 ACL)"]:::json

    Start -- "Yes: Internal service,<br/>Kafka, ledger, or config" --> KindQ{"Schema definitions only (#DEFS)<br/>or data payload (#BODY)?"}:::q

    KindQ -- "#DEFS: Schema Library" --> DefsMod{"Requires :include<br/>across files?"}:::q
    DefsMod -- "Yes (Modular)" --> ExtDI[".stvn_di (#DEFS_INCLUDE)<br/>Textual modular schema<br/>Flatten to .stvn_d before CAS publish"]:::text
    DefsMod -- "No (Hermetic / CAS Unit)" --> DefsFmt{"Textual or Binary?"}:::q
    DefsFmt -- "Textual" --> ExtD[".stvn_d (#DEFS)<br/>Canonical CAS unit (2/64 sharding)<br/>:meta required, :include prohibited"]:::text
    DefsFmt -- "Binary" --> ExtBD[".stvn_bd (#DEFS)<br/>Strategy 0x08 self-describing binary<br/>Byte 5+ :meta must match inner :meta"]:::bin

    KindQ -- "#BODY: Payload Document" --> BodyMod{"Requires :include<br/>external schemas?"}:::q
    BodyMod -- "Yes (Modular)" --> ExtI[".stvn_i (#BODY_INCLUDE)<br/>Textual modular payload<br/>:meta required, full :use scope"]:::text
    BodyMod -- "No (Hermetic)" --> BodyFmt{"Textual or Binary?"}:::q
    BodyFmt -- "Textual" --> ExtStvn[".stvn (#BODY)<br/>Canonical hermetic payload<br/>2-stem recommended; :include prohibited"]:::text
    BodyFmt -- "Binary" --> ExtB[".stvn_b (#BODY)<br/>Zero-copy post-order DAG wire frame<br/>Strategy 0x07 SHA-256 + CRC-32C"]:::bin

    Purged["Excised 1.x Extensions (FATAL E034):<br/>.stvn_f, .stvn_df, .stvn_incl, .stvn_inclf,<br/>.stvn_bin, .stvn_bf, .stvn_bdf, bare .stvn_cas"]:::trap

```

---

## 3. Brownfield Coexistence: Approach A to Approach B Pipeline

Live Link: [Brownfield Coexistence: Approach A to Approach B Pipeline](https://mermaid.live/view#pako:eNqVVWtv2zYU_SsXDJA0iO3IsmVb3FAsUWysgdOmcdoBjbrgWrqy2VCkSlJ-NMl_HyQ5j20YsPqTL3l47uMcUvcs0SkxzjKp18kSjYPpVWxiBQCQSLT2jDKgjYNMSMn3JpNJb-y1rDP6jvjeeDKIvKewvRapW3K_2LQSLbXhe179--VffAbXO75xb-JPzp75usEgiH6eDxP5Ul8Y9Z_5JsFw0h3-NF-q86f6RpNgHD7z-ePhWc__eT75_bm-8el4_MwXDfyRP_o_fE-c4427idkn5UxpHaXQM2n7Eo3bwvnsw3v4g-ZLre9-nZvjtxmhKw1ZDjcHeNCCg_lBC7qe97XeTakwlKCjlIMqpawXDTqhFhz6nTCAB6BCJ8vbXEgpLIfucNgLev6oLipmXznntHGvi7vC9U3MZg4XBF1ehRBhURUB17oQCbw5KQqjMVnCyWGTMEtGfhDefrNa3dpybp1BR50mTJaUY8e6lbpNa_QlJne4IA5cm8WxIJcd7wiOqxM15h72rPhBEPThEfg75SDRKzIWslJKODpu-38GPbCYEQjlbH3mCxnddriAq1ISRJAKW6BLlqAV8HOr1WeUJTUtG1y_bvkkmt7E7FqQAR9OlBPtSBtTFk5oBVPckqkznOMKwe_CqS5VimYLl2gsGdiHzyhFik43uCv6RomzlUwgFMycEWoBlhy8GXv-6HAHKiQmZGHv_afpFNbCLYF_qFPW-2OVaVPt38NebqsxXIucxpWYsF8t0gYTV61PpEbX9IWJfN3Xmc6fpfR5FaJQOxX3YUZmJaoML4KeNrVZVMKJH5TeGpKElm7XjSU7u9jWgtbYWS32YgveZjSERug5vJn9ftL2gwEcQXQVtXt-1DBHUltKgV-XhSQ4gt_el1JeoLmjFJ7Ge0WJNmkj6jvlaGGE28J8C2eUYSldNdNEG4J5aYUia0HqhUiaCaQ6_9sEph9vYvaxRIPKCUVwDPXgt80Udko4FMpCM9AXc9cvXNJYvwYewYVWmIoEZm6lzgQulLZOJJAZzKkp2GvPserw0-wz2AKVhRvr0LgPWWbJtYBU2vw93NUrv__jZYB2--1DzKbaWlk1hyZZihXKmD1Ul_HVNd0hL8mInBwZKCo_VriTaPrK2ztcbdLqWaxMsGouw0Nliv-AYm3_DIUsTQOdfmQttjAiZdyZklosJ5NjFbL7iiJmbkk5xYxDzAyl5aZdP4Ixi9Uja7EC1Ret86fTRpeLJeMZSkstVhYpOqqmavAFQiolE-lSOcaDmoHxe7ZhfOR3uqMgHPWHYdDv9wZhi20Z7w79jtcdDvr-wO-Ffd9_bLEfdUqvMxr2wzAMh2HQ9ULPG7UYpcJpc9F8POtv6ONfTAhf-w)

TinyURL Link: [Brownfield Coexistence: Approach A to Approach B Pipeline](https://tinyurl.com/59bbk8aw)

```mermaid
flowchart LR
    classDef ext fill:#FFF3E0,stroke:#EF6C00,stroke-width:2px,color:#000000;
    classDef raw fill:#E3F2FD,stroke:#1565C0,stroke-width:2px,color:#000000;
    classDef acl fill:#FFF9C4,stroke:#F57F17,stroke-width:2px,color:#000000;
    classDef dom fill:#E8F5E9,stroke:#2E7D32,stroke-width:2px,color:#000000;
    classDef dlq fill:#FFEBEE,stroke:#C62828,stroke-width:2px,color:#000000;

    Ext["Untrusted 3rd-Party JSON Webhook<br/>features: ['a', 'b', 100]<br/>deprecated: null<br/>rating: 4.95 | epoch_millis: 1773532800000"]:::ext

    Raw["Stage 1: Raw Capture Topic (Approach A)<br/>rfc8259_json_substrate.json_schema.stvn_d<br/>Package: :org/ietf/rfc8259/json<br/>{ #size 54 } :Int covers full +/-2^53 safe ints<br/>Zero-tag Rule C dispatch on :JsonValue"]:::raw

    ACL["Tier 2 Anti-Corruption Layer<br/>Java 21 Boundary Parser & Validator<br/>Rejects 100 in String set (E028)<br/>Replaces #NULL with :Option<br/>Enforces { #ms } :TimeEpoch & { #exact } :Float"]:::acl

    Dom["Stage 2: Domain Topic & Services (Approach B)<br/>sanitized_release_webhook.releases.stvn<br/>Strategy 0x87 .stvn_b (SHA-256 + CRC-32C)<br/>Closed :Tuple + @NullMarked Java 21 Records<br/>Integrity by Default in core business logic"]:::dom

    DLQ["Quarantine / Replay Topic<br/>Retains exact Approach A raw capture<br/>+ Monadic StvnDiagnostic frames<br/>0-based USV spans [startOffset, endOffset)"]:::dlq

    Ext -->|"Lossless archival"| Raw
    Raw -->|"Perimeter parse"| ACL
    ACL -->|"Valid domain value"| Dom
    ACL -->|"Validation failure"| DLQ

```

---

## 4. Modularity vs. Opaque Nominal Branding vs. CAS Hash Impact

Live Link: [Modularity vs. Opaque Nominal Branding vs. CAS Hash Impact](https://mermaid.live/view#pako:eNqVlv9y4jYQx19lK2buSIeAbXAIvuZmCD-mzBCgIb2bHtzcKPJi1NiST5KT0DQzfYg-YZ-kIwtI0kuud_4HexHf_a702TV3hMkYSURWqbxha6oMjM-XaikAAFhKte7jCrhgsOJpGlUGzWEw7Ne0UfIKo4ofHoU9b_t4eMNjs46C_LbGZCpVVPHK680XevlVstUbNgfhMNzrtU_9YTf4br1C405vOOz0Wnu9Ydge-u3v1rtUVMS7io-H4aCzVwwG7X7z-x0yKbR58NgceHvFwfCo533THu5UdXGZKJqvoWdVVcGMXizJUBYKpsqsZSIFTWF-8W4CQd2re3CGbE0F15leko87FXvFXCEzXAq4OH0c7_mLJfHrMCsUwmy90ZzRFEYiQW1X_3SpGm8jLlhaxAgLeH3J05SLpL7iggqGdW2uxaf4NXwsV86oWWuQIt1A9Q7q9TrcA9cw8LzgDfi3kKOCnJq1jYQHS_Ixiqz4E0PBYkmCOkxohjqnDKFbmLVU3GycmZyyK5ogRJRl2Nj6gTuIuozJQphR7BKXq88KbSBGllKF8PYEfIguNjmCVFDpTSfzC6hiqrF0eOD0pUoatioaS4WNH0GhRnWNMVQHXrO9NZ1fJU9MNxdL0qzDnMkcYxjjbbmN5yhoZt1VP6CSh6PGdJvDYrz4WgXRqYt2GYP77eZKBXdQ0UbxHO7hn7_-BlRUYwxcwIxqDS0YnTt7hcYn9lqLJWnVYZrTzwXCRGZclPZK_LlInKtuEXPzvIcqFxDFuNKugIkEh2OhaGopNZuci-QNcC1TajB2jeXMuNutHXS3XwA-LQyTGZZ4_zIZ1eC07MxRqWexfQW97hxO-e8W42tuNjDKcsrMN3I-tZyPJY01ZDIuUgS9yS5lqoELI0Hbg9uVJvBmOxj-hIkE68cCY_Pb7krwWXCnFtyBNvQy5XqNGhgVUpQcWIXI7fHjI2_s97r8ro8rLlAD3fJODb_GMmuukGd0l_c_7E0tewOVSCEzziCVNiNNOdUwnYx_c2kfHeXJyQl8zcacZrgvfxSjMGUN85-7h0F4VPpZU71-FrSpBe2MC6NhMngP0vEmtryVos-i9sOLlmzXBW1HXZ9fo0pQmC_MQNWPfBjTm4P_R67nw-HhW5j6-0DgAsE-0HSB5j7QcoHWy7N5TG8su--ms91g6XPNeJ5ygS8i-vACttfYAjSmNxBAtV-OLEe-7fSB5x27TdiqG6oSNO6IoSiHlcDYTbfdtHgUPpUyRSqgAdFIGPsxTCUtb-ZG7SbARAIX1jHshrdUwGSWS80Nuleb7XqptNvnMvKkBn9bgw_VX7Ud08797gjnmyxDozjb9vfgc0FTbjauO8pYdf6plD2AkxPYRVy5TuM0lexKQ-W8-95VU3ZwNJPKwCuozKbnF9vQSJiXfLozH_uPICE1kigek8ioAmskQ5VR-0ju7JIlMWvMcEkiWBKFcXF7WL63l2Qp7kmN5FR8kDLb_VrJIlmTaEVTjTVS5DE12Oc0UfRhCYoYVc9yTqKwVCDRHbklUeg36367EzT9dqvlHTePamRDolZYb_vNo5YX-q2gFXaO7mvkjzKlVz9utzqdTqfdCX2v43ntGsGYG6nO3H--8q_f_b8uVC38)

TinyURL Link: [Modularity vs. Opaque Nominal Branding vs. CAS Hash Impact](https://tinyurl.com/yk7bm6d6)

```mermaid
flowchart LR
    classDef inc fill:#E3F2FD,stroke:#1565C0,stroke-width:2px,color:#000000;
    classDef pkg fill:#F3E5F5,stroke:#7B1FA2,stroke-width:2px,color:#000000;
    classDef use fill:#FFF9C4,stroke:#F57F17,stroke-width:2px,color:#000000;
    classDef brand fill:#E8F5E9,stroke:#2E7D32,stroke-width:2px,color:#000000;
    classDef const fill:#FFF3E0,stroke:#EF6C00,stroke-width:2px,color:#000000;

    subgraph Constructs["Four Orthogonal STVN 2.0.0 Mechanisms"]
        direction TB
        C1["1. Pure Physical Ingestion<br/>:include [ 'billing.finance.stvn_d' ]<br/>Paths only ({ ... } is E002; 1x per path E005)"]:::inc
        C2["2. Namespace Authority<br/>:package :acme/billing { :AccountId ... }<br/>Must declare >= 1 :Type or #CONST (else E002)<br/>:org/stvnadore/* reserved (E037)"]:::pkg
        C3["3. Scoped Lexical Renaming (Zero-I/O)<br/>:use [ :acme/billing { :AccountId :BillingAcc } ]<br/>or { #strip } — erased in Pass 4 IR"]:::use
        C4["4. Opaque Nominal Rebranding<br/>:AuditAccountId :BillingAcc (in :defs)<br/>No structural subtyping; isolated brand"]:::brand
    end

    subgraph Outcomes["FQNI, Brand Isolation & CAS Bijectivity Impact"]
        direction TB
        O1["Loads module symbols into scope<br/>No new brand | No FQNI or CAS change"]:::inc
        O2["Establishes canonical FQNI:<br/>:acme/billing/AccountId<br/>Defines authoritative CAS preimage"]:::pkg
        O3["Ergonomic local alias ONLY<br/>:BillingAcc === :acme/billing/AccountId<br/>Same brand | Identical SHA-256 CAS hash"]:::use
        O4["Mints NEW opaque nominal brand<br/>:AuditAccountId != :acme/billing/AccountId (E027)<br/>Divergent SHA-256 CAS hash (1:1 Law)"]:::brand
    end

    C1 --> O1
    C2 --> O2
    C3 --> O3
    C4 --> O4

    subgraph ConstLaws["VOP #CONST Discipline"]
        direction LR
        L2["Law 2 (Declaration — E008)<br/>#CONST targets ONLY unadorned :Type<br/>or unadorned :Boolean / :Int / :Float / :String<br/>No inline { ... } or composite constructors"]:::const
        L1["Law 1 (Usage — E027)<br/>Symmetric Brand Equality:<br/>Brand(S_const) == Brand(S_target)<br/>Blocks #RAW :Int into :Port & #PORT into :Int"]:::const
        L2 --> L1
    end

```

---

## 5. The 5-Tier Metadata Facet Rail & Discrete Interval Law

Live Link: [The 5-Tier Metadata Facet Rail & Discrete Interval Law](https://mermaid.live/view#pako:eNqVVtuO2zYQ_ZUB9eIFZK-oq80UARxbQp1uLlg7CNq4D1xpbBORSC9FbZxdL9CP6Bf2S1pJljZXoPaDbVKHZ86ZGY30QFKVIWFkk6tP6Y5rA1fXa72WAABpzstyjhswFDYiz5mVJPGLOLZLo9VHZNYsdMfu-LQcfhKZ2TF3f7BTlSvNLKf5PPuezu3pEi92ero4CWeOcz6d90Q3mfk9XRJECY3Op_NPdPE4CeJJT-fG0dxzz6cLOjovcZN5T0eDMJidb1YqXXR2vThIgp4wekGT6f_S15Gu6Ic1WQnUQBnMcSOkMEJJGNARHVEYAh0FI_filxt9-fzqzey3eA5Kwhy1uMMMprngJZYwiB3faUFWJUuxlZjZYOGBp8YGS8g71Ebc5NhCZHm0qvJoFeXRKm2w1GZTojla90pidrR4lQmDWYstxT3CgC2kuWRJrrgBJfPP8M9ff0PsOONaDVsaLeT2FL8Qcinu0Qar4IdlczrDDa9yAzS0oyiyXRperMmfjDFD-zy4XR5cBivNhYGB2yTA7ey_uUOtRcZ7G3hbcVMvwVpdv4uPVjK9WsbttVQVe65_fHEQH_a5SIWBG6Vy5BI03lZCY9bb6vS5vT6v0-cxeKEqmZUw8BqB3sj_icBCyIVM8zoVQsaH9h8_dHv8UO810PliObuOVzFcTd_X1aT0gkGddBseTnWER2gLYDcn2EoUGO9VurOBzbnBeg08z9UnePP66nf48GX4NlTnyutd-Z0rn8FMydJoLqSBgd8483_qbCNyg_rE3i7qAI10_zJ2aFB_haeW2GssUd_hQmYozQ-qpXGLBxjEs1fTy5f8jsOeG4NadoL9XnDQCQ4YzIXG1Ig7hEEwOrX_ayWH36ktjRb7tvSsKhFucpV-LJs0PWu2Y8dxQchSZAhMyDSvMuxiB1_frjAcPj-uSd3yqYFpmaLMhNw2NNdcfqxT0PTPEVbuOWDvHLB_DvgrB-8dp27l-gdWvDIqV9vP8FrpgufintfDpy15IQxopQyc7t6SQTsMPLedBxdtX9dNAA4M-sFzYX8xOUIfBm3bnuDNRHDg8mk80DCKIpeG9d63ndL0CAy-mjBvK73FDISEt5XG4eIahs9hUeNFynNItSrLYc7ltuJbhOWv06EbhDCbLmGvURR8i2Vb2nqOf1vcUZPWLh3_TYQb3CiNzfEdL3d1QuvcPc2F7sw7KW4rhB3PN0O1RwmL6w5MbLLVIiPM6AptUqAueL0kDzXJmpgdFrgmDNZEY1Ydhs3zYk3W8pHYZM_lH0oV3Wmtqu2OsA3PS7RJtc-4wbngW82fICgz1DNVSUNY0DAQ9kAOhI3dke-M3XFIaUBDLwpt8pkwSv2R747H1KOuG06CCX20yX0T0xmNI38ymUyiSUCdieOMbYKZMEq_al9amneXx38B5TS7kA)

TinyURL Link: [The 5-Tier Metadata Facet Rail & Discrete Interval Law](https://tinyurl.com/kp7pawbw)

```mermaid
flowchart LR
    classDef t1 fill:#FFEBEE,stroke:#C62828,stroke-width:2px,color:#000000;
    classDef t2 fill:#FFF3E0,stroke:#EF6C00,stroke-width:2px,color:#000000;
    classDef t3 fill:#FFF9C4,stroke:#F57F17,stroke-width:2px,color:#000000;
    classDef t4 fill:#E8F5E9,stroke:#2E7D32,stroke-width:2px,color:#000000;
    classDef t5 fill:#E3F2FD,stroke:#1565C0,stroke-width:2px,color:#000000;
    classDef norm fill:#F3E5F5,stroke:#7B1FA2,stroke-width:2px,color:#000000;

    T1["Tier 1: Definition (1.1.1 - 1.5.2)<br/>LOCKED on Derived Aliases (E040)<br/>#unsigned, #exact, #invertible<br/>#ns|#us|#ms|#s, #offset|#zoned|#audited<br/>#size (:Int/:Float only — E008 on :String)<br/>#minSize, #maxSize (default 16,777,216)"]:::t1
    T2["Tier 2: Trait (2.1 - 2.2)<br/>Overridable<br/>#equatable #TRUE|#FALSE<br/>#comparable #TRUE|#FALSE<br/>(Explicit boolean required — E008)"]:::t2
    T3["Tier 3: Bounds (3.1 - 3.4)<br/>Overridable<br/>#minIncl, #minExcl, #maxIncl, #maxExcl<br/>DISCRETE LAW (E011): :Int, { #exact } :Float,<br/>:TimeEpoch, :DateTime allow ONLY [#minIncl, #maxExcl)"]:::t3
    T4["Tier 4: Constraint (4.1 - 4.4)<br/>Overridable<br/>#filterIncl, #filterExcl (E014/E015/E016)<br/>#preserveIndent #TRUE|#FALSE<br/>#regex (ECMA/Java pattern)"]:::t4
    T5["Tier 5: Directive (5.0)<br/>Non-Overridable<br/>#strip<br/>(:use blocks ONLY;<br/>E002 inside :include)"]:::t5

    T1 -->|"Strict Ascending<br/>Rank (E008)"| T2 -->|"Strict Ascending<br/>Rank (E008)"| T3 -->|"Strict Ascending<br/>Rank (E008)"| T4 -->|"Strict Ascending<br/>Rank (E008)"| T5

    W003["W003 Tautology Normalization<br/>Omit root defaults: #size 32 (:Int), #minIncl 0 (#unsigned),<br/>#size 64 (:Float), #minSize 0 / #maxSize 16777216 / #preserveIndent #FALSE (:String)<br/>Purged in Pure-IR -> Identical cross-language SHA-256 CAS preimages"]:::norm

    T1 -.->|"Normalized before CAS hash"| W003
    T3 -.->|"Unique half-open IR"| W003

```
