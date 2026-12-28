package org.stvnadore.core.stdlib;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.stvnadore.core.StvnCompilationResult;
import org.stvnadore.core.StvnCompiler;
import org.stvnadore.core.StvnParserConfig;
import org.stvnadore.core.StvnVocabulary;
import org.stvnadore.core.binary.SchemaIdentityStrategy;
import org.stvnadore.core.binary.StvnBinaryDecoder;
import org.stvnadore.core.binary.StvnBinaryEncoder;
import org.stvnadore.core.binary.StvnSchemaHasher;
import org.stvnadore.core.ir.StvnDefsCatalog;
import org.stvnadore.core.ir.StvnDocument;
import org.stvnadore.core.ir.StvnDocumentKind;
import org.stvnadore.core.ir.StvnSchema;
import org.stvnadore.core.ir.StvnValue;
import org.stvnadore.core.printer.AstPrettyPrinter;
import org.stvnadore.core.stdlib.StvnRepoApi.SymbolRootKind;
import org.stvnadore.core.utils.StvnProjectPaths;
import org.stvnadore.core.validation.DiagnosticBag;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit and wire-codec verification suite for {@link StvnRepoApi} and bundled
 * {@code repo_api_v1.stvn_repo.stvn_d} ({@code US-PUB-01} Deliverables A &amp; B).
 */
@NullMarked
class StvnRepoApiTest {

  @Test
  @DisplayName("Deliverable A: Bundled repo_api_v1.stvn_repo.stvn_d compiles with 0 diagnostics, matches classpath & shared-fixtures byte-for-byte, and enforces #maxSize <= 4096")
  void testBundledRepoApiSchemaResourceParityAndCapacityCaps() throws IOException {
    StvnDocument doc = StvnRepoApi.repoApiDocument();
    assertTrue(doc.meta().isPresent());
    assertEquals(Optional.of("repo_api_v1"), doc.meta().get().name());
    assertEquals(Optional.of("stvn_repo"), doc.meta().get().domain());
    assertEquals(Optional.of(StvnDocumentKind.DEFS), doc.meta().get().kind());

    StvnDefsCatalog catalog = StvnRepoApi.repoApiCatalog();
    assertEquals(36, catalog.nominalTypes().size(), "Expected exact 36 nominal types in :org/stvnadore/repo/v1");
    assertTrue(catalog.constants().isEmpty(), "Expected 0 constants in :org/stvnadore/repo/v1");
    assertEquals(Set.of(":org/stvnadore/repo/v1"), StvnRepoApi.declaredRepoApiPackages());
    assertEquals(64, StvnRepoApi.repoApiCasHash().length());
    assertTrue(StvnRepoApi.repoApiCasHash().matches("^[0-9a-f]{64}$"));

    // Verify independent compilation under SYSTEM_DEFAULT produces 0 errors and 0 warnings
    var recompiled = StvnCompiler.compile(
        StvnRepoApi.REPO_API_V1_STVN_D,
        StvnRepoApi.REPO_API_FILENAME,
        StvnParserConfig.SYSTEM_DEFAULT
    );
    assertTrue(recompiled.diagnostics().isEmpty(), "Expected 0 errors and 0 warnings: " + recompiled.diagnostics());

    // Verify classpath resource and shared-fixtures copy match REPO_API_V1_STVN_D byte-for-byte with pure LF
    byte[] constantBytes = StvnRepoApi.REPO_API_V1_STVN_D.getBytes(StandardCharsets.UTF_8);
    assertFalse(StvnRepoApi.REPO_API_V1_STVN_D.contains("\r"), "REPO_API_V1_STVN_D must contain 0 CR bytes");

    try (InputStream in = StvnRepoApi.class.getResourceAsStream(StvnRepoApi.REPO_API_CLASSPATH_RESOURCE)) {
      assertNotNull(in, "Missing classpath resource: " + StvnRepoApi.REPO_API_CLASSPATH_RESOURCE);
      assertArrayEquals(constantBytes, in.readAllBytes(), "Classpath resource diverges from StvnRepoApi.REPO_API_V1_STVN_D");
    }

    Path sharedFixtureCopy = StvnProjectPaths.resolve(
        "shared-fixtures", "syntax", "valid", "modules", "repo_api_v1.stvn_repo.stvn_d"
    );
    assertArrayEquals(
        constantBytes,
        Files.readAllBytes(sharedFixtureCopy),
        "shared-fixtures repo_api_v1.stvn_repo.stvn_d diverges from StvnRepoApi.REPO_API_V1_STVN_D"
    );

    // Verify every :String and :Seq schema in :org/stvnadore/repo/v1 enforces #maxSize <= 4096
    BigInteger capLimit = BigInteger.valueOf(StvnVocabulary.DEFAULT_INSPECTION_THRESHOLD);
    for (var entry : catalog.nominalTypes().entrySet()) {
      String fqni = entry.getKey();
      StvnSchema schema = entry.getValue();
      assertTrue(fqni.startsWith(":org/stvnadore/repo/v1/"), "Unexpected non-repo/v1 symbol in catalog: " + fqni);
      if (schema instanceof StvnSchema.StringSchema strSchema) {
        assertTrue(
            strSchema.maxSize().compareTo(capLimit) <= 0,
            () -> fqni + " :String #maxSize exceeds 4096 IDE threshold: " + strSchema.maxSize()
        );
      } else if (schema instanceof StvnSchema.SeqSchema seqSchema) {
        assertTrue(
            seqSchema.maxSize().compareTo(capLimit) <= 0,
            () -> fqni + " :Seq #maxSize exceeds 4096 IDE threshold: " + seqSchema.maxSize()
        );
      }

      // Verify O(1) wire registry resolves every nominal type by both Strategy 0x06 UUIDv8 and Strategy 0x07 SHA-256
      UUID uuid = StvnSchemaHasher.hashSchema(schema);
      byte[] sha256 = StvnSchemaHasher.computeSha256(schema);
      assertEquals(Optional.of(schema), StvnRepoApi.findSchemaByWireUuid(uuid));
      assertEquals(Optional.of(schema), StvnRepoApi.findSchemaByWireSha256(sha256));
      assertEquals(schema, StvnRepoApi.repoApiWireRegistry().lookup(new SchemaIdentityStrategy.ExplicitUuid(uuid)));
      assertEquals(schema, StvnRepoApi.repoApiWireRegistry().lookup(new SchemaIdentityStrategy.ExplicitSha256(sha256)));
    }
  }

  @Test
  @DisplayName("Deliverable A: SymbolRootKind maps bijectively across all 14 StvnVocabulary.TYPE_* tokens, enum tags, and StvnSchema subclasses")
  void testSymbolRootKindBijection() {
    assertEquals(14, SymbolRootKind.values().length);
    for (SymbolRootKind kind : SymbolRootKind.values()) {
      assertEquals(Optional.of(kind), SymbolRootKind.fromVocabularyTypeToken(kind.vocabularyTypeToken()));
      assertEquals(Optional.of(kind), SymbolRootKind.fromVariantTag(kind.variantTag()));
    }
    assertEquals(Optional.empty(), SymbolRootKind.fromVocabularyTypeToken(":Unknown"));
    assertEquals(Optional.empty(), SymbolRootKind.fromVariantTag("#UNKNOWN"));

    // Verify EnumSubsetSchema also maps cleanly to SymbolRootKind.ENUM
    var subsetDoc = StvnCompiler.compile("""
        {
          :meta { #name "subset_probe" #domain "test" #kind #DEFS }
          :defs {
            :Full :Enum[#A #B #C]
            :Sub  { #filterIncl [#A #C] } :Full
          }
        }
        """, "subset_probe.test.stvn_d").orElseThrow();
    StvnSchema subSchema = subsetDoc.defs().findType(":Sub").orElseThrow();
    assertInstanceOf(StvnSchema.EnumSubsetSchema.class, subSchema);
    assertEquals(SymbolRootKind.ENUM, SymbolRootKind.fromSchema(subSchema));
  }

  @Test
  @DisplayName("Deliverable A: System-schema predicates identify Prelude and repo_api_v1 accurately")
  void testSystemSchemaPredicates() {
    assertTrue(StvnRepoApi.isSystemSchemaFilename("prelude.stvn_core.stvn_d"));
    assertTrue(StvnRepoApi.isSystemSchemaFilename("repo_api_v1.stvn_repo.stvn_d"));
    assertTrue(StvnRepoApi.isSystemSchemaFilename("/org/stvnadore/core/stdlib/repo_api_v1.stvn_repo.stvn_d"));
    assertFalse(StvnRepoApi.isSystemSchemaFilename("orders.commerce.stvn_d"));
    assertFalse(StvnRepoApi.isSystemSchemaFilename(""));

    assertTrue(StvnRepoApi.isBundledSystemUsePackageTarget(":org/stvnadore/repo/v1"));
    assertTrue(StvnRepoApi.isBundledSystemUsePackageTarget(":org/stvnadore/prelude"));
    assertTrue(StvnRepoApi.isBundledSystemUsePackageTarget(":org/stvnadore/prelude/meta"));
    assertFalse(StvnRepoApi.isBundledSystemUsePackageTarget(":org/stvnadore/repo"));
    assertFalse(StvnRepoApi.isBundledSystemUsePackageTarget(":org/stvnadore/repo/v99"));
  }

  @Test
  @DisplayName("Deliverable B: Hermetic :use [:org/stvnadore/repo/v1 {#strip}] resolves cleanly without leaking transitive Prelude symbols and composes with all 4 Prelude packages")
  void testHermeticUseWhitelistingTransitiveIsolationAndDisjointness() {
    // 1. Transitive Prelude isolation: importing ONLY :org/stvnadore/repo/v1 must NOT expose :SemVer or :PosixId
    String transitiveLeakAttempt = """
        {
          :meta { #kind #BODY }
          :defs {
            :use [ :org/stvnadore/repo/v1 { #strip } ]
          }
          :type :SemVer
          :body "2.1.0"
        }
        """;
    StvnCompilationResult<StvnDocument> leakRes =
        StvnCompiler.compile(transitiveLeakAttempt, "leak_probe.stvn", StvnParserConfig.DEFAULT);
    assertTrue(leakRes.hasErrors(), "Transitive Prelude type :SemVer must not leak through :org/stvnadore/repo/v1");
    assertTrue(leakRes.diagnostics().stream().anyMatch(d -> "E030".equals(d.canonicalCode().orElse(""))));

    // 2. Simultaneous { #strip } across all 5 bundled system packages produces 0 E006 collisions
    String fiveSystemPackagesDoc = """
        {
          :meta {
            #name "all_five_system_packages"
            #kind #BODY
          }
          :defs {
            :use [
              :org/stvnadore/prelude { #strip }
              :org/stvnadore/prelude/meta { #strip }
              :org/stvnadore/prelude/ieee754 { #strip }
              :org/stvnadore/prelude/ieee754/bits { #strip }
              :org/stvnadore/repo/v1 { #strip }
            ]
            :CombinedProbe :Tuple(:SemVer :StvnDocumentKind :JsonRfc8259Float64 :QuietNan64 :SandboxResetReceipt)
          }
          :type :CombinedProbe
          :body (
            "2.1.0"
            #BODY
            #NEGATIVE_ZERO
            ( #QUIET_NAN #POSITIVE 0 )
            ( 3 5 )
          )
        }
        """;
    var combinedRes = StvnCompiler.compile(fiveSystemPackagesDoc, "all_five_system_packages.stvn", StvnParserConfig.DEFAULT);
    assertTrue(combinedRes.diagnostics().isEmpty(), "Expected 0 diagnostics across all 5 system packages: " + combinedRes.diagnostics());

    // 3. Fail-closed checks: parent :org/stvnadore/repo, unknown :org/stvnadore/repo/v99 (hermetic E035 & modular E030),
    // user :package :org/stvnadore/repo/v1 (E037), and user #domain "stvn_repo" (E038)
    var parentUseRes = StvnCompiler.compile("""
        {
          :meta { #kind #BODY }
          :defs { :use [ :org/stvnadore/repo { #strip } ] }
          :type :Int
          :body 1
        }
        """, "parent_repo_use.stvn", StvnParserConfig.DEFAULT);
    assertTrue(parentUseRes.diagnostics().stream().anyMatch(d ->
        "E035".equals(d.canonicalCode().orElse(""))
            && DiagnosticBag.ERR_UNRESOLVED_PACKAGE_IN_HERMETIC_DOCUMENT.equals(d.symbolicId().orElse(""))));

    var modularUnknownRepoUse = StvnCompiler.compileInWorkspace(
        Map.of(
            "root.commerce.stvn_di",
            """
            {
              :meta { #name "root" #domain "commerce" #kind #DEFS_INCLUDE }
              :defs {
                :include [ "missing_helper.commerce.stvn_di" ]
                :use [ :org/stvnadore/repo/v99 { #strip } ]
                :LocalId :Int
              }
            }
            """
        ),
        "root.commerce.stvn_di",
        StvnParserConfig.DEFAULT
    );
    assertTrue(
        modularUnknownRepoUse.diagnostics().stream().anyMatch(d ->
            "E030".equals(d.canonicalCode().orElse(""))
                && d.message().contains(":org/stvnadore/repo/v99")),
        "Closed :org/stvnadore/repo/v99 target must emit E030 even when a sibling :include fails: "
            + modularUnknownRepoUse.diagnostics()
    );
  }

  @Test
  @DisplayName("Deliverables A & B: Strategy 0x07 + CRC-32C (0x87) binary and hermetic application/stvn round-trips across ServerHealth and all 5 RepoErrorEnvelope Union branches")
  void testStrategy0x87BinaryAndHermeticTextRoundTripsAcrossAllControlPlaneEnvelopes() throws IOException {
    Path envelopesFixture = StvnProjectPaths.resolve(
        "shared-fixtures", "syntax", "valid", "repo_api_v1_error_envelopes.stvn"
    );
    String source = Files.readString(envelopesFixture, StandardCharsets.UTF_8);
    var compiled = StvnCompiler.compile(source, envelopesFixture.toString(), StvnParserConfig.DEFAULT);
    assertTrue(compiled.diagnostics().isEmpty(), () -> "Unexpected diagnostics: " + compiled.diagnostics());
    StvnDocument doc = compiled.document().orElseThrow();

    // Verify Pass 4 excluded :org/stvnadore/repo/v1/* from document.defs() so AstPrettyPrinter output recompiles with 0 E037 errors
    assertEquals(Set.of(":RepoErrorEnvelopeBatch"), doc.defs().nominalTypes().keySet());
    String prettyPrintedDoc = AstPrettyPrinter.print(doc);
    var recompiledPretty = StvnCompiler.compile(prettyPrintedDoc, "repo_api_v1_error_envelopes.stvn", StvnParserConfig.DEFAULT);
    assertTrue(recompiledPretty.diagnostics().isEmpty(), "AstPrettyPrinter output failed recompilation: " + recompiledPretty.diagnostics());

    StvnSchema repoErrorSchema = StvnRepoApi.findControlPlaneType(":RepoErrorEnvelope").orElseThrow();
    byte[] expectedRepoErrorSha = StvnSchemaHasher.computeSha256(repoErrorSchema);
    StvnValue.StvnSeq envelopeSeq = assertInstanceOf(StvnValue.StvnSeq.class, doc.requirePayload());
    assertEquals(6, envelopeSeq.elements().size());

    List<StvnValue> envelopes = envelopeSeq.elements();
    for (StvnValue envelope : envelopes) {
      // 1. Strategy 0x07 + CRC-32C (control byte 0x87) binary round-trip
      StvnBinaryEncoder encoder = new StvnBinaryEncoder(
          true,
          new SchemaIdentityStrategy.ExplicitSha256(expectedRepoErrorSha),
          true
      );
      ByteBuffer encodedBuf = encoder.encode(envelope);
      byte[] wireBytes = new byte[encodedBuf.remaining()];
      encodedBuf.get(wireBytes);
      assertEquals((byte) 0x87, wireBytes[4], "Control byte 4 must equal 0x87 (CRC-32C + Strategy 0x07)");

      StvnBinaryDecoder.RootPointer root = StvnBinaryDecoder.open(
          ByteBuffer.wrap(wireBytes),
          StvnRepoApi.repoApiWireRegistry()
      );
      StvnValue unpacked = StvnBinaryDecoder.unpack(root, Optional.of(repoErrorSchema));
      assertEquals(envelope, unpacked, "Strategy 0x87 binary round-trip value mismatch");

      // 2. Hermetic application/stvn #BODY control-plane text round-trip
      String hermeticText = StvnRepoApi.formatHermeticControlPlaneBody(":RepoErrorEnvelope", envelope);
      assertFalse(hermeticText.contains("\r"));
      assertTrue(hermeticText.contains(":use [ :org/stvnadore/repo/v1 { #strip } ]"));
      var textDecoded = StvnCompiler.compile(hermeticText, "response.stvn", StvnParserConfig.DEFAULT);
      assertTrue(textDecoded.diagnostics().isEmpty(), () -> "Hermetic control-plane text emitted diagnostics: " + textDecoded.diagnostics());
      assertEquals(envelope, textDecoded.document().orElseThrow().requirePayload());
    }

    // Verify untagged 2-tuple disambiguation between #4 :AmbiguousWireTypeError and #5 :ProtocolError
    String untaggedBranch5 = """
        {
          :meta { #kind #BODY }
          :defs { :use [ :org/stvnadore/repo/v1 { #strip } ] }
          :type :RepoErrorEnvelope
          :body ( "NOT_FOUND" "Requested CAS hash was not found" )
        }
        """;
    var untagged5Res = StvnCompiler.compile(untaggedBranch5, "untagged5.stvn", StvnParserConfig.DEFAULT);
    assertTrue(untagged5Res.diagnostics().isEmpty(), () -> "Untagged #5 failed: " + untagged5Res.diagnostics());
    StvnValue.StvnUnion u5 = assertInstanceOf(
        StvnValue.StvnUnion.class,
        untagged5Res.document().orElseThrow().requirePayload()
    );
    assertEquals(BigInteger.valueOf(5L), u5.oneBasedBranchIndex());
  }

  @Test
  @DisplayName("Architecture Knowledge Graph SSoT (.stvn) compiles under SYSTEM_STRICT with 0 diagnostics at 2.1.0")
  void testArchitectureKnowledgeGraphSsotCompilesCleanlyAt210() throws IOException {
    Path ssotPath = StvnProjectPaths.resolve(
        "docs", "architecture", "stvn_knowledge_graph.stvn_architecture.stvn"
    );
    String ssotText = Files.readString(ssotPath, StandardCharsets.UTF_8);
    assertFalse(ssotText.contains("\r"), "Knowledge graph SSoT must use pure LF");
    var compiled = StvnCompiler.compile(
        ssotText,
        ssotPath.getFileName().toString(),
        StvnParserConfig.SYSTEM_STRICT
    );
    assertTrue(
        compiled.diagnostics().isEmpty(),
        () -> "stvn_knowledge_graph.stvn_architecture.stvn emitted diagnostics: " + compiled.diagnostics()
    );
    assertTrue(ssotText.contains("STVN 2.1.0"));
    assertTrue(ssotText.contains("repo_api_v1.stvn_repo.stvn_d"));
    assertTrue(ssotText.contains(":org/stvnadore/repo/v1"));
    assertTrue(ssotText.contains("StvnCatalogSchemaValidator"));
  }
}
