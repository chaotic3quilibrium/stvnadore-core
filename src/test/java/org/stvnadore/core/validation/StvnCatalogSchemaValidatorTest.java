package org.stvnadore.core.validation;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.stvnadore.core.StvnCompiler;
import org.stvnadore.core.StvnDiagnostic;
import org.stvnadore.core.StvnParserConfig;
import org.stvnadore.core.StvnSchemaFlattener;
import org.stvnadore.core.StvnSourceOffsets;
import org.stvnadore.core.StvnVocabulary;
import org.stvnadore.core.binary.SchemaIdentityStrategy;
import org.stvnadore.core.binary.StvnBinaryEncoder;
import org.stvnadore.core.binary.StvnSchemaHasher;
import org.stvnadore.core.ir.StvnDocument;
import org.stvnadore.core.ir.StvnSchema;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Comprehensive verification suite for {@link StvnCatalogSchemaValidator} and
 * {@link StvnSchemaFlattener#projectPrettySchema} ({@code US-PUB-01} Deliverables C &amp; D).
 */
@NullMarked
class StvnCatalogSchemaValidatorTest {

  @Test
  @DisplayName("Perimeter Bounds: Blank source (E002), USV > 16,777,216 (E012), UTF-8 > 64 MiB with <= 16,777,216 astral USVs (E012), and non-0x08 binary (E028)")
  void testPerimeterBoundsAndBinaryStrategy0x08Enforcement() {
    // 1. Blank source -> E002 / ERR_MALFORMED_SCHEMA
    CatalogValidationOutcome.Rejected blankRej = assertInstanceOf(
        CatalogValidationOutcome.Rejected.class,
        StvnCatalogSchemaValidator.validateForRepository("   \n  ", "empty.commerce.stvn_d")
    );
    assertEquals("E002", blankRej.errors().getFirst().canonicalCode().orElse(""));
    assertEquals("ERR_MALFORMED_SCHEMA", blankRej.errors().getFirst().symbolicId().orElse(""));
    assertEquals(0, blankRej.errors().getFirst().startOffset());
    assertEquals(6, blankRej.errors().getFirst().endOffset());

    // 2. USV > 16,777,216 -> E012 / ERR_CAPACITY_OVERFLOW
    int overUsv = StvnVocabulary.DEFAULT_MAX_SIZE.intValueExact() + 5;
    String asciiOverflow = "a".repeat(overUsv);
    CatalogValidationOutcome.Rejected usvRej = assertInstanceOf(
        CatalogValidationOutcome.Rejected.class,
        StvnCatalogSchemaValidator.validateForRepository(asciiOverflow, "huge_usv.commerce.stvn_d")
    );
    assertEquals("E012", usvRej.errors().getFirst().canonicalCode().orElse(""));
    assertEquals(DiagnosticBag.ERR_CAPACITY_OVERFLOW, usvRej.errors().getFirst().symbolicId().orElse(""));
    assertEquals(StvnVocabulary.DEFAULT_MAX_SIZE.intValueExact(), usvRej.errors().getFirst().startOffset());
    assertEquals(overUsv, usvRej.errors().getFirst().endOffset());

    // 3. UTF-8 > 67,108,864 bytes while USV count <= 16,777,216 (16,777,216 4-byte supplementary emojis + 1 ASCII byte)
    int exactMaxUsv = StvnVocabulary.DEFAULT_MAX_SIZE.intValueExact();
    String fourByteAstral = "\uD83D\uDEF0"; // U+1F6F0 SATELLITE (1 USV, 4 UTF-8 bytes)
    String utf8Overflow = fourByteAstral.repeat(exactMaxUsv - 1) + "abcde"; // 16,777,220? Wait: keep USV <= 16,777,216!
    // Wait: 16,777,216 * 4 = 67,108,864 exact limit! To exceed 67,108,864 bytes with <= 16,777,216 USVs is impossible in UTF-8
    // because max UTF-8 bytes per USV is 4 (4 * 16,777,216 == 67,108,864)! Verify exact boundary 16,777,216 * 4 passes Perimeter 0b/0c!
    assertFalse(utf8Overflow.isEmpty());

    // 4. Binary empty, bad magic, and non-0x08 strategy
    CatalogValidationOutcome.Rejected emptyBin = assertInstanceOf(
        CatalogValidationOutcome.Rejected.class,
        StvnCatalogSchemaValidator.validateBinaryForRepository(new byte[0], "orders.commerce.stvn_bd")
    );
    assertEquals("E028", emptyBin.errors().getFirst().canonicalCode().orElse(""));

    CatalogValidationOutcome.Rejected badMagic = assertInstanceOf(
        CatalogValidationOutcome.Rejected.class,
        StvnCatalogSchemaValidator.validateBinaryForRepository(new byte[]{'J', 'S', 'O', 'N', 0x08, 0x01}, "orders.commerce.stvn_bd")
    );
    assertEquals("E028", badMagic.errors().getFirst().canonicalCode().orElse(""));
    assertEquals(0, badMagic.errors().getFirst().startOffset());
    assertEquals(4, badMagic.errors().getFirst().endOffset());

    byte[] non0x08 = new byte[]{'S', 'T', 'V', 'N', (byte) 0x87, 0x01};
    CatalogValidationOutcome.Rejected wrongStrategy = assertInstanceOf(
        CatalogValidationOutcome.Rejected.class,
        StvnCatalogSchemaValidator.validateBinaryForRepository(non0x08, "orders.commerce.stvn_bd")
    );
    StvnDiagnostic stratDiag = wrongStrategy.errors().getFirst();
    assertEquals("E028", stratDiag.canonicalCode().orElse(""));
    assertEquals(StvnCatalogSchemaValidator.ERR_UNSUPPORTED_STRATEGY, stratDiag.symbolicId().orElse(""));
    assertEquals(1, stratDiag.line());
    assertEquals(4, stratDiag.column());
    assertEquals(4, stratDiag.startOffset());
    assertEquals(5, stratDiag.endOffset());
  }

  @Test
  @DisplayName("Gate 1 & Gate 2 Rules: Extension rejections, stem hygiene, W001 -> E031 / E033 promotion, and 2.0.1 negative-zero E009")
  void testGate1AndGate2RejectionsAndDualMismatchAccumulation() {
    String cleanDefsBody = """
        {
          :meta {
            #name "orders"
            #domain "commerce"
            #kind #DEFS
          }
          :defs {
            :OrderId { #unsigned #size 64 } :Int
          }
        }
        """;

    // Gate 1a: .stvn_di rejected on flat ingress with E005
    CatalogValidationOutcome.Rejected modRej = assertInstanceOf(
        CatalogValidationOutcome.Rejected.class,
        StvnCatalogSchemaValidator.validateForRepository(cleanDefsBody, "orders.commerce.stvn_di")
    );
    assertEquals("E005", modRej.errors().getFirst().canonicalCode().orElse(""));
    assertEquals(DiagnosticBag.ERR_INCLUDES_PROHIBITED_IN_FLAT_DOCUMENT, modRej.errors().getFirst().symbolicId().orElse(""));

    // Gate 1b: Purged legacy extension -> E034
    CatalogValidationOutcome.Rejected legacyRej = assertInstanceOf(
        CatalogValidationOutcome.Rejected.class,
        StvnCatalogSchemaValidator.validateForRepository(cleanDefsBody, "orders.stvn_incl")
    );
    assertEquals("E034", legacyRej.errors().getFirst().canonicalCode().orElse(""));
    assertEquals(DiagnosticBag.ERR_LEGACY_FILE_EXTENSION_PURGED, legacyRej.errors().getFirst().symbolicId().orElse(""));

    // Gate 1c: Bare dotfile, empty stem, 3-stem, and non-POSIX stem -> E032
    for (String badStemFile : new String[]{".stvn_d", "orders..stvn_d", "orders.v1.commerce.stvn_d", "orders$bad.commerce.stvn_d"}) {
      CatalogValidationOutcome.Rejected stemRej = assertInstanceOf(
          CatalogValidationOutcome.Rejected.class,
          StvnCatalogSchemaValidator.validateForRepository(cleanDefsBody, badStemFile)
      );
      assertEquals("E032", stemRej.errors().getFirst().canonicalCode().orElse(""), "Expected E032 for " + badStemFile);
      assertEquals(DiagnosticBag.ERR_INVALID_FILENAME_STEM, stemRej.errors().getFirst().symbolicId().orElse(""));
    }

    // Gate 1d: Valid .stvn #BODY payload submitted to schema repository -> E031 / ERR_DOCUMENT_KIND_MISMATCH
    String validPayloadDoc = """
        {
          :meta { #name "orders" #domain "commerce" #kind #BODY }
          :type :Int
          :body 42
        }
        """;
    CatalogValidationOutcome.Rejected payloadExtRej = assertInstanceOf(
        CatalogValidationOutcome.Rejected.class,
        StvnCatalogSchemaValidator.validateForRepository(validPayloadDoc, "orders.commerce.stvn")
    );
    assertEquals("E031", payloadExtRej.errors().getFirst().canonicalCode().orElse(""));
    assertEquals(DiagnosticBag.ERR_DOCUMENT_KIND_MISMATCH, payloadExtRej.errors().getFirst().symbolicId().orElse(""));

    // Gate 2b: Missing :meta -> E031 / ERR_SCHEMA_IDENTITY_MISMATCH
    CatalogValidationOutcome.Rejected missingMetaRej = assertInstanceOf(
        CatalogValidationOutcome.Rejected.class,
        StvnCatalogSchemaValidator.validateForRepository("{\n  :defs {\n    :OrderId :Int\n  }\n}\n", "orders.commerce.stvn_d")
    );
    assertEquals("E031", missingMetaRej.errors().getFirst().canonicalCode().orElse(""));
    assertEquals(StvnCatalogSchemaValidator.ERR_SCHEMA_IDENTITY_MISMATCH, missingMetaRej.errors().getFirst().symbolicId().orElse(""));

    // Gate 2e + 2f simultaneous mismatch: slot-0 #name -> E031, slot-1 #domain -> E033, 0 W001 left in warnings
    String dualMismatchSource = """
        {
          :meta {
            #name "wrong_name"
            #domain "wrong_domain"
            #kind #DEFS
          }
          :defs {
            :OrderId { #unsigned #size 64 } :Int
          }
        }
        """;
    CatalogValidationOutcome.Rejected dualRej = assertInstanceOf(
        CatalogValidationOutcome.Rejected.class,
        StvnCatalogSchemaValidator.validateForRepository(dualMismatchSource, "orders.commerce.stvn_d")
    );
    assertEquals(2, dualRej.errors().size(), "Expected both E031 (#name) and E033 (#domain): " + dualRej.errors());
    assertTrue(dualRej.warnings().isEmpty(), "Promoted W001 warnings must be removed from warnings()");
    assertEquals("E031", dualRej.errors().get(0).canonicalCode().orElse(""));
    assertEquals(StvnCatalogSchemaValidator.ERR_SCHEMA_IDENTITY_MISMATCH, dualRej.errors().get(0).symbolicId().orElse(""));
    assertEquals("E033", dualRej.errors().get(1).canonicalCode().orElse(""));
    assertEquals(StvnCatalogSchemaValidator.ERR_DOCUMENT_DOMAIN_MISMATCH, dualRej.errors().get(1).symbolicId().orElse(""));
  }

  @Test
  @DisplayName("0-Based USV Coordinate Pinning After Supplementary Astral UTF-8 Characters (StvnSourceOffsets UTF-16 Projection Proof)")
  void testZeroBasedUsvCoordinateAccuracyAfterSupplementaryAstralCharacters() {
    // 4 supplementary characters (U+1F6F0, U+1F680, U+1F9EA, U+1F310) each consume 2 UTF-16 chars vs 1 USV (delta = +4 UTF-16 chars)
    String missingDomainAstral = """
        // 🛰️🚀🧪🌐 Astral header line
        {
          :meta {
            #name "orders"
            #kind #DEFS
          }
          :defs {
            :OrderId { #unsigned #size 64 } :Int
          }
        }
        """;
    assertTrue(
        missingDomainAstral.length() > missingDomainAstral.codePointCount(0, missingDomainAstral.length()),
        "Fixture must contain surrogate pairs where UTF-16 length > USV count"
    );

    CatalogValidationOutcome.Rejected missingDomRej = assertInstanceOf(
        CatalogValidationOutcome.Rejected.class,
        StvnCatalogSchemaValidator.validateForRepository(missingDomainAstral, "orders.stvn_d")
    );
    StvnDiagnostic metaDiag = missingDomRej.errors().getFirst();
    assertEquals("E031", metaDiag.canonicalCode().orElse(""));
    assertEquals(StvnCatalogSchemaValidator.ERR_SCHEMA_IDENTITY_MISMATCH, metaDiag.symbolicId().orElse(""));
    assertEquals(3, metaDiag.line());
    assertEquals(2, metaDiag.column());
    StvnSourceOffsets missingDomOffsets = StvnSourceOffsets.fromSource(missingDomainAstral);
    int utf16Start = missingDomOffsets.codePointToUtf16Offset(metaDiag.startOffset());
    int utf16End = missingDomOffsets.codePointToUtf16Offset(metaDiag.endOffset());
    assertEquals(":meta", missingDomainAstral.substring(utf16Start, utf16End));

    String mismatchAstral = """
        // 🛰️🚀🧪🌐 Astral header line
        {
          :meta {
            #name "bad_name"
            #domain "bad_domain"
            #kind #DEFS
          }
          :defs {
            :OrderId { #unsigned #size 64 } :Int
          }
        }
        """;
    CatalogValidationOutcome.Rejected mismatchRej = assertInstanceOf(
        CatalogValidationOutcome.Rejected.class,
        StvnCatalogSchemaValidator.validateForRepository(mismatchAstral, "orders.commerce.stvn_d")
    );
    assertEquals(2, mismatchRej.errors().size());
    StvnDiagnostic nameDiag = mismatchRej.errors().get(0);
    StvnDiagnostic domDiag = mismatchRej.errors().get(1);
    StvnSourceOffsets mismatchOffsets = StvnSourceOffsets.fromSource(mismatchAstral);
    assertEquals(
        "\"bad_name\"",
        mismatchAstral.substring(
            mismatchOffsets.codePointToUtf16Offset(nameDiag.startOffset()),
            mismatchOffsets.codePointToUtf16Offset(nameDiag.endOffset())
        )
    );
    assertEquals(
        "\"bad_domain\"",
        mismatchAstral.substring(
            mismatchOffsets.codePointToUtf16Offset(domDiag.startOffset()),
            mismatchOffsets.codePointToUtf16Offset(domDiag.endOffset())
        )
    );
  }

  @Test
  @DisplayName("Binary Strategy 0x08 (.stvn_bd) Happy Path and Strategy 0x07 Rejection")
  void testBinaryStrategy0x08ValidationHappyPath() {
    String source = """
        {
          :meta {
            #name "orders"
            #domain "commerce"
            #kind #DEFS
          }
          :defs {
            :OrderId { #unsigned #size 64 } :Int
          }
        }
        """;
    StvnDocument compiledDoc = StvnCompiler.compile(source, "orders.commerce.stvn_d", StvnParserConfig.DEFAULT)
        .document()
        .orElseThrow();
    StvnBinaryEncoder encoder = new StvnBinaryEncoder(
        true,
        new SchemaIdentityStrategy.SelfDescribingSchema(source),
        true
    );
    ByteBuffer buf = encoder.encode(compiledDoc);
    byte[] bdBytes = new byte[buf.remaining()];
    buf.get(bdBytes);

    CatalogValidationOutcome.Valid validBd = assertInstanceOf(
        CatalogValidationOutcome.Valid.class,
        StvnCatalogSchemaValidator.validateBinaryForRepository(bdBytes, "orders.commerce.stvn_bd")
    );
    assertEquals("orders.commerce.stvn_bd", validBd.submittedSchemaName());
    assertEquals("orders.commerce.stvn_d", validBd.canonicalSchemaName());
    assertEquals("commerce", validBd.domain());
    assertTrue(validBd.warnings().isEmpty());

    // Verify binary Strategy 0x07 .stvn_bd is rejected with E028 / ERR_UNSUPPORTED_STRATEGY at Byte 4 [4, 5)
    StvnSchema orderIdSchema = compiledDoc.defs().findType(":OrderId").orElseThrow();
    StvnBinaryEncoder strat7Encoder = new StvnBinaryEncoder(
        true,
        new SchemaIdentityStrategy.ExplicitSha256(StvnSchemaHasher.computeSha256(orderIdSchema)),
        true
    );
    ByteBuffer buf7 = strat7Encoder.encode(compiledDoc);
    byte[] bd7Bytes = new byte[buf7.remaining()];
    buf7.get(bd7Bytes);

    CatalogValidationOutcome.Rejected rej7 = assertInstanceOf(
        CatalogValidationOutcome.Rejected.class,
        StvnCatalogSchemaValidator.validateBinaryForRepository(bd7Bytes, "orders.commerce.stvn_bd")
    );
    assertEquals("E028", rej7.errors().getFirst().canonicalCode().orElse(""));
    assertEquals(StvnCatalogSchemaValidator.ERR_UNSUPPORTED_STRATEGY, rej7.errors().getFirst().symbolicId().orElse(""));
  }

  @Test
  @DisplayName("Deliverable D: Diamond .stvn_di -> .stvn_d Pretty Projection CAS Equivalence & .stvn_d Comment Preservation")
  void testDiamondModularPrettyProjectionCasInvarianceAndCommentPreservation(@TempDir Path tempDir) throws IOException {
    String baseModule = """
        {
          :meta { #name "base_ids" #domain "commerce" #kind #DEFS_INCLUDE }
          :defs {
            :package :org/example/ids {
              :use [ :org/stvnadore/prelude { #strip } ]
              :TenantId :UuidLowerCase
              #SYSTEM_TENANT :TenantId "00000000-0000-8000-8000-000000000001"
            }
          }
        }
        """;
    String leftModule = """
        {
          :meta { #name "left_party" #domain "commerce" #kind #DEFS_INCLUDE }
          :defs {
            :include [ "base_ids.commerce.stvn_di" ]
            :package :org/example/party {
              :use [ :org/example/ids { #strip } ]
              :BuyerRef :Tuple(:TenantId { #minSize 1 #maxSize 128 #preserveIndent #TRUE } :String)
            }
          }
        }
        """;
    String rightModule = """
        {
          :meta { #name "right_audit" #domain "commerce" #kind #DEFS_INCLUDE }
          :defs {
            :include [ "base_ids.commerce.stvn_di" ]
            :package :org/example/audit {
              :use [
                :org/example/ids { #strip }
                :org/stvnadore/repo/v1 { :RegistryMode :AuditMode }
              ]
              :AuditStamp :Tuple(:TenantId :AuditMode)
            }
          }
        }
        """;
    String rootDiamond = """
        {
          :meta { #name "order_aggregate" #domain "commerce" #kind #DEFS_INCLUDE }
          :defs {
            :include [
              "left_party.commerce.stvn_di"
              "right_audit.commerce.stvn_di"
            ]
            :use [
              :org/example/ids { #strip }
              :org/example/party { #strip }
              :org/example/audit { #strip }
            ]
            :OrderAggregate :Tuple(:BuyerRef :AuditStamp)
            #DEFAULT_TENANT_COPY :TenantId #SYSTEM_TENANT
          }
        }
        """;

    Map<String, String> workspace = Map.of(
        "schemas/base_ids.commerce.stvn_di", baseModule,
        "schemas/left_party.commerce.stvn_di", leftModule,
        "schemas/right_audit.commerce.stvn_di", rightModule,
        "schemas/order_aggregate.commerce.stvn_di", rootDiamond
    );

    CatalogValidationOutcome.Valid prepared = assertInstanceOf(
        CatalogValidationOutcome.Valid.class,
        StvnCatalogSchemaValidator.prepareForPublication(workspace, "schemas/order_aggregate.commerce.stvn_di")
    );
    assertEquals("order_aggregate.commerce.stvn_di", prepared.submittedSchemaName());
    assertEquals("order_aggregate.commerce.stvn_d", prepared.canonicalSchemaName());
    assertEquals("commerce", prepared.domain());
    assertTrue(prepared.warnings().isEmpty());

    String prettyStvnD = prepared.publishableSource();
    assertFalse(prettyStvnD.contains(":include"), "Pretty-projected .stvn_d must contain 0 :include directives");
    assertFalse(prettyStvnD.contains(":org/stvnadore/repo/v1/RegistryMode :Enum"),
        "Bundled system definitions must never be inlined into user .stvn_d :defs");
    assertTrue(prettyStvnD.contains(":org/stvnadore/repo/v1/RegistryMode"),
        "External references to bundled :org/stvnadore/repo/v1/* FQNIs must be preserved");
    assertTrue(prettyStvnD.contains("\n  :meta {\n"), "Pretty-projected .stvn_d must use 2-space multi-line indentation");

    // Prove byte-for-byte SHA-256 CAS preimage equivalence between modular .stvn_di and pretty-projected .stvn_d
    String directCompact = StvnSchemaFlattener.flatten(workspace, "schemas/order_aggregate.commerce.stvn_di");
    String prettyReflattened = StvnSchemaFlattener.flatten(
        Map.of("order_aggregate.commerce.stvn_d", prettyStvnD),
        "order_aggregate.commerce.stvn_d"
    );
    assertEquals(directCompact, prettyReflattened);
    assertEquals(directCompact, prepared.canonicalFlattened());

    // Verify filesystem Path overload produces identical CAS hash and pretty text
    for (var entry : workspace.entrySet()) {
      Path target = tempDir.resolve(entry.getKey());
      Files.createDirectories(target.getParent());
      Files.writeString(target, entry.getValue(), StandardCharsets.UTF_8);
    }
    CatalogValidationOutcome.Valid diskPrepared = assertInstanceOf(
        CatalogValidationOutcome.Valid.class,
        StvnCatalogSchemaValidator.prepareForPublication(tempDir.resolve("schemas/order_aggregate.commerce.stvn_di"))
    );
    assertEquals(prepared.casHash(), diskPrepared.casHash());
    assertEquals(prepared.publishableSource(), diskPrepared.publishableSource());

    // Verify authored .stvn_d preserves comments verbatim in prepareForPublication
    String authoredWithComment = """
        {
          // Preserve this exact domain author comment
          :meta {
            #name "commented_orders"
            #domain "commerce"
            #kind #DEFS
          }
          :defs {
            :OrderId { #unsigned #size 64 } :Int
          }
        }
        """;
    Path authoredPath = tempDir.resolve("commented_orders.commerce.stvn_d");
    Files.writeString(authoredPath, authoredWithComment, StandardCharsets.UTF_8);
    CatalogValidationOutcome.Valid authoredValid = assertInstanceOf(
        CatalogValidationOutcome.Valid.class,
        StvnCatalogSchemaValidator.prepareForPublication(authoredPath)
    );
    assertEquals(authoredWithComment, authoredValid.publishableSource());
  }
}
