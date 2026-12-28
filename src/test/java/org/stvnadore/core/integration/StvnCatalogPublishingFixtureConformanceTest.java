package org.stvnadore.core.integration;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.stvnadore.core.StvnCompiler;
import org.stvnadore.core.StvnDiagnostic;
import org.stvnadore.core.StvnParserConfig;
import org.stvnadore.core.StvnSchemaFlattener;
import org.stvnadore.core.StvnSourceOffsets;
import org.stvnadore.core.binary.SchemaIdentityStrategy;
import org.stvnadore.core.binary.StvnBinaryDecoder;
import org.stvnadore.core.binary.StvnBinaryEncoder;
import org.stvnadore.core.binary.StvnSchemaHasher;
import org.stvnadore.core.ir.StvnDocument;
import org.stvnadore.core.ir.StvnSchema;
import org.stvnadore.core.ir.StvnValue;
import org.stvnadore.core.ir.StvnValue.StvnInt;
import org.stvnadore.core.ir.StvnValue.StvnOption;
import org.stvnadore.core.ir.StvnValue.StvnSeq;
import org.stvnadore.core.ir.StvnValue.StvnString;
import org.stvnadore.core.ir.StvnValue.StvnTuple;
import org.stvnadore.core.stdlib.StvnRepoApi;
import org.stvnadore.core.stdlib.StvnRepoApi.SymbolRootKind;
import org.stvnadore.core.utils.StvnProjectPaths;
import org.stvnadore.core.validation.CatalogValidationOutcome;
import org.stvnadore.core.validation.StvnCatalogSchemaValidator;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Polyglot conformance runner executing 100% of {@code shared-fixtures/repository/**}
 * (Gate 1/2 USV coordinate contracts, {@code .stvn_di -> .stvn_d} pretty-vs-compact CAS equivalence,
 * {@code repo_api_v1} Strategy {@code 0x07} {@code 0x87} binary/hermetic-text wire frames, and
 * {@link StvnSchemaHasher} SHA-256 / UUIDv8 digest vectors).
 */
@NullMarked
public class StvnCatalogPublishingFixtureConformanceTest {

  private static final Path REPOSITORY_FIXTURES_ROOT =
      StvnProjectPaths.sharedFixturesRoot().resolve("repository");
  private static final Path CONFORMANCE_CONTRACT_SCHEMA =
      REPOSITORY_FIXTURES_ROOT.resolve("repository_conformance_contract.record.stvn_d");
  private static final boolean UPDATE_MODE = Boolean.getBoolean("updateSnapshots");

  @Test
  @DisplayName("Repository Conformance Schema & Valid Flat Catalog Schemas (shared-fixtures/repository/valid/**)")
  void testValidRepositoryCatalogFixtures() throws IOException {
    String contractSchemaSrc = Files.readString(CONFORMANCE_CONTRACT_SCHEMA, StandardCharsets.UTF_8);
    assertFalse(contractSchemaSrc.contains("\r"));
    var contractSchemaRes = StvnCompiler.compile(
        contractSchemaSrc,
        CONFORMANCE_CONTRACT_SCHEMA.toString(),
        StvnParserConfig.DEFAULT
    );
    assertTrue(
        contractSchemaRes.diagnostics().isEmpty(),
        "repository_conformance_contract.record.stvn_d emitted diagnostics: " + contractSchemaRes.diagnostics()
    );

    Path validDir = REPOSITORY_FIXTURES_ROOT.resolve("valid");
    List<Path> schemaFiles;
    try (Stream<Path> walk = Files.list(validDir)) {
      schemaFiles = walk.filter(Files::isRegularFile)
          .filter(p -> p.getFileName().toString().endsWith(".stvn_d"))
          .sorted(Comparator.comparing(Path::toString))
          .toList();
    }
    assertFalse(schemaFiles.isEmpty(), "Expected valid repository fixtures in " + validDir);

    for (Path schemaFile : schemaFiles) {
      String rawSource = Files.readString(schemaFile, StandardCharsets.UTF_8);
      assertFalse(rawSource.contains("\r"), "Fixture must use LF line endings: " + schemaFile);
      CatalogValidationOutcome outcome =
          StvnCatalogSchemaValidator.validateForRepository(rawSource, schemaFile.toString());
      CatalogValidationOutcome.Valid valid =
          assertInstanceOf(CatalogValidationOutcome.Valid.class, outcome, "Expected Valid outcome for " + schemaFile);

      String stem0 = deriveStemSlot0(schemaFile.getFileName().toString());
      Path sidecarPath = validDir.resolve(stem0 + ".valid_contract.stvn_i");
      String expectedSidecarText = formatValidContractSidecar(stem0, "../repository_conformance_contract.record.stvn_d", valid);

      if (UPDATE_MODE) {
        Files.writeString(sidecarPath, expectedSidecarText, StandardCharsets.UTF_8);
      }

      assertTrue(Files.exists(sidecarPath), "Missing .valid_contract.stvn_i sidecar: " + sidecarPath);
      String onDiskSidecar = Files.readString(sidecarPath, StandardCharsets.UTF_8);
      assertFalse(onDiskSidecar.contains("\r"));
      var sidecarCompiled = StvnCompiler.compile(onDiskSidecar, sidecarPath.toString(), StvnParserConfig.DEFAULT);
      assertTrue(sidecarCompiled.diagnostics().isEmpty(), () -> "Invalid contract sidecar " + sidecarPath + ": " + sidecarCompiled.diagnostics());
      assertGateValidContractMatches(sidecarCompiled.document().orElseThrow().requirePayload(), valid, schemaFile);
    }
  }

  @Test
  @DisplayName("Modular .stvn_di -> Pretty .stvn_d Projection & SHA-256 CAS Equivalence (shared-fixtures/repository/projection/**)")
  void testModularProjectionFixtures() throws IOException {
    Path projDir = REPOSITORY_FIXTURES_ROOT.resolve("projection");
    Path rootModular = projDir.resolve("checkout_root.commerce.stvn_di");
    Path goldenPretty = projDir.resolve("checkout_root.commerce.stvn_d");
    Path validSidecar = projDir.resolve("checkout_root.valid_contract.stvn_i");

    CatalogValidationOutcome outcome = StvnCatalogSchemaValidator.prepareForPublication(rootModular);
    CatalogValidationOutcome.Valid valid = assertInstanceOf(CatalogValidationOutcome.Valid.class, outcome);
    assertEquals("checkout_root.commerce.stvn_d", valid.canonicalSchemaName());
    assertTrue(valid.warnings().isEmpty(), () -> "Unexpected warnings on projection fixture: " + valid.warnings());

    if (UPDATE_MODE) {
      Files.writeString(goldenPretty, valid.publishableSource(), StandardCharsets.UTF_8);
      String contractText = formatValidContractSidecar(
          "checkout_root",
          "../repository_conformance_contract.record.stvn_d",
          valid
      );
      Files.writeString(validSidecar, contractText, StandardCharsets.UTF_8);
    }

    assertTrue(Files.exists(goldenPretty), "Missing golden pretty-projected .stvn_d: " + goldenPretty);
    assertTrue(Files.exists(validSidecar), "Missing projection .valid_contract.stvn_i: " + validSidecar);

    String onDiskGoldenPretty = Files.readString(goldenPretty, StandardCharsets.UTF_8);
    assertFalse(onDiskGoldenPretty.contains("\r"));
    assertEquals(onDiskGoldenPretty, valid.publishableSource(), "Pretty-projected .stvn_d drifted from golden fixture");

    // Verify validating the golden pretty .stvn_d directly produces the identical 64-hex Document CAS Hash
    CatalogValidationOutcome.Valid flatValid = assertInstanceOf(
        CatalogValidationOutcome.Valid.class,
        StvnCatalogSchemaValidator.validateForRepository(onDiskGoldenPretty, goldenPretty.toString())
    );
    assertEquals(valid.casHash(), flatValid.casHash(), "Pretty .stvn_d CAS hash diverged from modular .stvn_di CAS hash");
    assertEquals(valid.canonicalFlattened(), flatValid.canonicalFlattened());

    String sidecarSrc = Files.readString(validSidecar, StandardCharsets.UTF_8);
    var sidecarCompiled = StvnCompiler.compile(sidecarSrc, validSidecar.toString(), StvnParserConfig.DEFAULT);
    assertTrue(sidecarCompiled.diagnostics().isEmpty(), () -> "Projection sidecar diagnostics: " + sidecarCompiled.diagnostics());
    assertGateValidContractMatches(sidecarCompiled.document().orElseThrow().requirePayload(), valid, rootModular);
  }

  @Test
  @DisplayName("Gate 1 & Gate 2 Coordinate-Pinned Rejections (shared-fixtures/repository/rejected/**)")
  void testRejectedRepositoryCatalogFixtures() throws IOException {
    Path rejectedDir = REPOSITORY_FIXTURES_ROOT.resolve("rejected");
    List<Path> rejectedFixtures;
    try (Stream<Path> walk = Files.list(rejectedDir)) {
      rejectedFixtures = walk.filter(Files::isRegularFile)
          .filter(p -> !p.getFileName().toString().endsWith(".rejected_contract.stvn_i"))
          .sorted(Comparator.comparing(Path::toString))
          .toList();
    }
    assertEquals(7, rejectedFixtures.size(), "Expected all 7 Gate 1/2 rejected conformance vectors");

    for (Path fixture : rejectedFixtures) {
      String rawSource = Files.readString(fixture, StandardCharsets.UTF_8);
      assertFalse(rawSource.contains("\r"));
      CatalogValidationOutcome outcome =
          StvnCatalogSchemaValidator.validateForRepository(rawSource, fixture.toString());
      CatalogValidationOutcome.Rejected rejected = assertInstanceOf(
          CatalogValidationOutcome.Rejected.class,
          outcome,
          "Expected Rejected outcome for " + fixture
      );

      String stem0 = deriveStemSlot0(fixture.getFileName().toString());
      Path contractPath = rejectedDir.resolve(stem0 + ".rejected_contract.stvn_i");
      String expectedContractText = formatRejectedContractSidecar(
          stem0,
          "../repository_conformance_contract.record.stvn_d",
          rejected.errors()
      );

      if (UPDATE_MODE) {
        Files.writeString(contractPath, expectedContractText, StandardCharsets.UTF_8);
      }

      assertTrue(Files.exists(contractPath), "Missing .rejected_contract.stvn_i sidecar: " + contractPath);
      String onDiskContract = Files.readString(contractPath, StandardCharsets.UTF_8);
      assertFalse(onDiskContract.contains("\r"));
      var contractCompiled = StvnCompiler.compile(onDiskContract, contractPath.toString(), StvnParserConfig.DEFAULT);
      assertTrue(
          contractCompiled.diagnostics().isEmpty(),
          () -> "Rejected contract sidecar failed compilation (" + contractPath + "): " + contractCompiled.diagnostics()
      );
      assertDiagnosticListMatches(contractCompiled.document().orElseThrow().requirePayload(), rejected.errors(), fixture);

      if (fixture.getFileName().toString().equals("gate2_missing_domain_astral_usv.stvn_d")) {
        StvnDiagnostic astralDiag = rejected.errors().getFirst();
        StvnSourceOffsets astralOffsets = StvnSourceOffsets.fromSource(rawSource);
        int u16Start = astralOffsets.codePointToUtf16Offset(astralDiag.startOffset());
        int u16End = astralOffsets.codePointToUtf16Offset(astralDiag.endOffset());
        assertEquals(":meta", rawSource.substring(u16Start, u16End));
      }
    }
  }

  @Test
  @DisplayName("Polyglot Wire Digests & Strategy 0x07 + CRC-32C (0x87) Control-Plane Vectors (shared-fixtures/repository/wire/**)")
  void testRepoApiWireDigestsAnd0x87ControlPlaneFixtures() throws IOException {
    Path wireDir = REPOSITORY_FIXTURES_ROOT.resolve("wire");
    Files.createDirectories(wireDir);

    Path manifestPath = wireDir.resolve("repo_api_v1_digests.manifest.stvn_i");
    String liveManifestText = buildLiveRepoApiDigestManifest();

    Path healthTextPath = wireDir.resolve("control_plane_health_0x87.stvn");
    Path healthBinPath = wireDir.resolve("control_plane_health_0x87.stvn_b");
    Path errorTextPath = wireDir.resolve("control_plane_error_envelope_0x87.stvn");
    Path errorBinPath = wireDir.resolve("control_plane_error_envelope_0x87.stvn_b");

    String sampleHealthSource = Files.readString(
        StvnProjectPaths.resolve("shared-fixtures", "syntax", "valid", "repo_api_v1_server_health.stvn"),
        StandardCharsets.UTF_8
    );
    StvnValue healthVal = StvnCompiler.compile(sampleHealthSource, "repo_api_v1_server_health.stvn", StvnParserConfig.DEFAULT)
        .document().orElseThrow().requirePayload();
    StvnSchema healthSchema = StvnRepoApi.findControlPlaneType(":ServerHealth").orElseThrow();
    String liveHealthHermeticText = StvnRepoApi.formatHermeticControlPlaneBody(":ServerHealth", healthVal);
    byte[] liveHealth0x87Bytes = encodeStrategy0x87(healthVal, healthSchema);

    String sampleErrorBatchSource = Files.readString(
        StvnProjectPaths.resolve("shared-fixtures", "syntax", "valid", "repo_api_v1_error_envelopes.stvn"),
        StandardCharsets.UTF_8
    );
    StvnSeq errorBatch = assertInstanceOf(
        StvnSeq.class,
        StvnCompiler.compile(sampleErrorBatchSource, "repo_api_v1_error_envelopes.stvn", StvnParserConfig.DEFAULT)
            .document().orElseThrow().requirePayload()
    );
    StvnValue firstEnvelope = errorBatch.elements().getFirst();
    StvnSchema errorSchema = StvnRepoApi.findControlPlaneType(":RepoErrorEnvelope").orElseThrow();
    String liveErrorHermeticText = StvnRepoApi.formatHermeticControlPlaneBody(":RepoErrorEnvelope", firstEnvelope);
    byte[] liveError0x87Bytes = encodeStrategy0x87(firstEnvelope, errorSchema);

    if (UPDATE_MODE) {
      Files.writeString(manifestPath, liveManifestText, StandardCharsets.UTF_8);
      Files.writeString(healthTextPath, liveHealthHermeticText, StandardCharsets.UTF_8);
      Files.write(healthBinPath, liveHealth0x87Bytes);
      Files.writeString(errorTextPath, liveErrorHermeticText, StandardCharsets.UTF_8);
      Files.write(errorBinPath, liveError0x87Bytes);
    }

    assertTrue(Files.exists(manifestPath), "Missing wire digest manifest: " + manifestPath);
    String onDiskManifest = Files.readString(manifestPath, StandardCharsets.UTF_8);
    assertFalse(onDiskManifest.contains("\r"));
    assertEquals(liveManifestText, onDiskManifest, "Wire digest manifest drifted from live StvnRepoApi hashes");

    var manifestCompiled = StvnCompiler.compile(onDiskManifest, manifestPath.toString(), StvnParserConfig.DEFAULT);
    assertTrue(manifestCompiled.diagnostics().isEmpty(), () -> "Manifest diagnostics: " + manifestCompiled.diagnostics());

    verifyWirePair(healthTextPath, healthBinPath, liveHealthHermeticText, liveHealth0x87Bytes, healthSchema);
    verifyWirePair(errorTextPath, errorBinPath, liveErrorHermeticText, liveError0x87Bytes, errorSchema);
  }

  private static void verifyWirePair(
      Path textPath,
      Path binPath,
      String expectedText,
      byte[] expectedBin,
      StvnSchema expectedSchema
  ) throws IOException {
    assertTrue(Files.exists(textPath), "Missing hermetic control-plane text fixture: " + textPath);
    assertTrue(Files.exists(binPath), "Missing 0x87 binary control-plane fixture: " + binPath);

    String onDiskText = Files.readString(textPath, StandardCharsets.UTF_8);
    byte[] onDiskBin = Files.readAllBytes(binPath);
    assertFalse(onDiskText.contains("\r"));
    assertEquals(expectedText, onDiskText);
    assertArrayEquals(expectedBin, onDiskBin);
    assertEquals((byte) 0x87, onDiskBin[4], "Binary fixture Byte 4 must be 0x87");

    StvnValue textValue = StvnCompiler.compile(onDiskText, textPath.toString(), StvnParserConfig.DEFAULT)
        .document().orElseThrow().requirePayload();
    StvnBinaryDecoder.RootPointer root = StvnBinaryDecoder.open(
        ByteBuffer.wrap(onDiskBin),
        StvnRepoApi.repoApiWireRegistry()
    );
    StvnValue binValue = StvnBinaryDecoder.unpack(root, Optional.of(expectedSchema));
    assertEquals(textValue, binValue, "0x87 binary payload diverged from hermetic text companion: " + binPath);
  }

  private static byte[] encodeStrategy0x87(StvnValue value, StvnSchema schema) {
    StvnBinaryEncoder encoder = new StvnBinaryEncoder(
        true,
        new SchemaIdentityStrategy.ExplicitSha256(StvnSchemaHasher.computeSha256(schema)),
        true
    );
    ByteBuffer buf = encoder.encode(value);
    byte[] bytes = new byte[buf.remaining()];
    buf.get(bytes);
    return bytes;
  }

  private static String buildLiveRepoApiDigestManifest() {
    StringBuilder sb = new StringBuilder();
    sb.append("{\n");
    sb.append("  :meta {\n");
    sb.append("    #name \"repo_api_v1_digests\"\n");
    sb.append("    #domain \"manifest\"\n");
    sb.append("    #kind #BODY_INCLUDE\n");
    sb.append("  }\n");
    sb.append("  :defs {\n");
    sb.append("    :include [ \"../repository_conformance_contract.record.stvn_d\" ]\n");
    sb.append("  }\n");
    sb.append("  :type :WireDigestManifest\n");
    sb.append("  :body (\n");
    sb.append("    \"").append(StvnRepoApi.repoApiCasHash()).append("\"\n");
    sb.append("    [\n");

    List<Map.Entry<String, StvnSchema>> sortedTypes = new ArrayList<>(
        StvnRepoApi.repoApiCatalog().nominalTypes().entrySet()
    );
    sortedTypes.sort(Map.Entry.comparingByKey());
    for (var entry : sortedTypes) {
      String fqni = entry.getKey();
      StvnSchema schema = entry.getValue();
      SymbolRootKind rootKind = SymbolRootKind.fromSchema(schema);
      String shaHex = HexFormat.of().formatHex(StvnSchemaHasher.computeSha256(schema));
      UUID uuid = StvnSchemaHasher.hashSchema(schema);
      sb.append("      ( \"")
          .append(escapeSimpleString(fqni))
          .append("\" #TYPE ")
          .append(rootKind.variantTag())
          .append(" #Some \"")
          .append(shaHex)
          .append("\" #Some \"")
          .append(uuid.toString().toLowerCase(java.util.Locale.ROOT))
          .append("\" )\n");
    }
    sb.append("    ]\n");
    sb.append("  )\n");
    sb.append("}\n");
    return sb.toString();
  }

  private static void assertGateValidContractMatches(
      StvnValue contractPayload,
      CatalogValidationOutcome.Valid actual,
      Path sourceFixture
  ) {
    StvnTuple rootTuple = assertInstanceOf(StvnTuple.class, contractPayload);
    assertEquals(4, rootTuple.elements().size());
    String expectedCanonicalName = ((StvnString) rootTuple.elements().get(0)).value();
    String expectedDomain = ((StvnString) rootTuple.elements().get(1)).value();
    String expectedCasHash = ((StvnString) rootTuple.elements().get(2)).value();

    assertEquals(expectedCanonicalName, actual.canonicalSchemaName(), "canonicalSchemaName mismatch for " + sourceFixture);
    assertEquals(expectedDomain, actual.domain(), "domain mismatch for " + sourceFixture);
    assertEquals(expectedCasHash, actual.casHash(), "casHash mismatch for " + sourceFixture);
    assertDiagnosticListMatches(rootTuple.elements().get(3), actual.warnings(), sourceFixture);
  }

  private static void assertDiagnosticListMatches(
      StvnValue seqVal,
      List<StvnDiagnostic> actualDiagnostics,
      Path sourceFixture
  ) {
    StvnSeq seq = assertInstanceOf(StvnSeq.class, seqVal);
    assertEquals(
        seq.elements().size(),
        actualDiagnostics.size(),
        () -> "Diagnostic count mismatch for " + sourceFixture + ": " + actualDiagnostics
    );
    for (int i = 0; i < seq.elements().size(); i++) {
      StvnTuple diagTuple = assertInstanceOf(StvnTuple.class, seq.elements().get(i));
      StvnDiagnostic act = actualDiagnostics.get(i);

      String expMsg = ((StvnString) diagTuple.elements().get(0)).value();
      StvnOption spanOpt = assertInstanceOf(StvnOption.class, diagTuple.elements().get(1));
      StvnOption canonOpt = assertInstanceOf(StvnOption.class, diagTuple.elements().get(2));
      StvnOption symOpt = assertInstanceOf(StvnOption.class, diagTuple.elements().get(3));

      assertEquals(expMsg, act.message(), "Diagnostic message mismatch at [" + i + "] in " + sourceFixture);
      assertEquals(
          canonOpt.value().map(v -> ((StvnString) v).value()),
          act.canonicalCode(),
          "canonicalCode mismatch at [" + i + "] in " + sourceFixture
      );
      assertEquals(
          symOpt.value().map(v -> ((StvnString) v).value()),
          act.symbolicId(),
          "symbolicId mismatch at [" + i + "] in " + sourceFixture
      );
      if (spanOpt.value().isPresent()) {
        StvnTuple spanTuple = assertInstanceOf(StvnTuple.class, spanOpt.value().get());
        int expLine = ((StvnInt) spanTuple.elements().get(0)).value().intValueExact();
        int expCol = ((StvnInt) spanTuple.elements().get(1)).value().intValueExact();
        int expStart = ((StvnInt) spanTuple.elements().get(2)).value().intValueExact();
        int expEnd = ((StvnInt) spanTuple.elements().get(3)).value().intValueExact();
        assertEquals(expLine, act.line(), "1-based line mismatch at [" + i + "] in " + sourceFixture);
        assertEquals(expCol, act.column(), "0-based USV column mismatch at [" + i + "] in " + sourceFixture);
        assertEquals(expStart, act.startOffset(), "0-based USV startOffset mismatch at [" + i + "] in " + sourceFixture);
        assertEquals(expEnd, act.endOffset(), "0-based USV endOffset mismatch at [" + i + "] in " + sourceFixture);
      } else {
        assertTrue(act.line() < 1, "Expected unlocated diagnostic at [" + i + "] in " + sourceFixture);
      }
      assertTrue(act.sourcePath().isPresent());
      assertEquals(StvnSchemaFlattener.normalizePath(act.sourcePath().get()), act.sourcePath().get());
    }
  }

  private static String formatValidContractSidecar(
      String metaName,
      String relContractSchemaPath,
      CatalogValidationOutcome.Valid valid
  ) {
    StringBuilder sb = new StringBuilder();
    sb.append("{\n");
    sb.append("  :meta {\n");
    sb.append("    #name \"").append(escapeSimpleString(metaName)).append("\"\n");
    sb.append("    #domain \"valid_contract\"\n");
    sb.append("    #kind #BODY_INCLUDE\n");
    sb.append("  }\n");
    sb.append("  :defs {\n");
    sb.append("    :include [ \"").append(escapeSimpleString(relContractSchemaPath)).append("\" ]\n");
    sb.append("  }\n");
    sb.append("  :type :GateValidContract\n");
    sb.append("  :body (\n");
    sb.append("    \"").append(escapeSimpleString(valid.canonicalSchemaName())).append("\"\n");
    sb.append("    \"").append(escapeSimpleString(valid.domain())).append("\"\n");
    sb.append("    \"").append(valid.casHash()).append("\"\n");
    appendCompileDiagnosticsSeq(valid.warnings(), "    ", sb);
    sb.append("  )\n");
    sb.append("}\n");
    return sb.toString();
  }

  private static String formatRejectedContractSidecar(
      String metaName,
      String relContractSchemaPath,
      List<StvnDiagnostic> errors
  ) {
    StringBuilder sb = new StringBuilder();
    sb.append("{\n");
    sb.append("  :meta {\n");
    sb.append("    #name \"").append(escapeSimpleString(metaName)).append("\"\n");
    sb.append("    #domain \"rejected_contract\"\n");
    sb.append("    #kind #BODY_INCLUDE\n");
    sb.append("  }\n");
    sb.append("  :defs {\n");
    sb.append("    :include [ \"").append(escapeSimpleString(relContractSchemaPath)).append("\" ]\n");
    sb.append("  }\n");
    sb.append("  :type :GateRejectionContract\n");
    sb.append("  :body ");
    appendCompileDiagnosticsSeq(errors, "  ", sb);
    sb.append("}\n");
    return sb.toString();
  }

  private static void appendCompileDiagnosticsSeq(
      List<StvnDiagnostic> diagnostics,
      String indent,
      StringBuilder sb
  ) {
    if (diagnostics.isEmpty()) {
      sb.append("[]\n");
      return;
    }
    sb.append("[\n");
    for (StvnDiagnostic d : diagnostics) {
      sb.append(indent).append("  (\n");
      sb.append(indent).append("    \"").append(escapeSimpleString(d.message())).append("\"\n");
      if (d.line() >= 1 && d.column() >= 0 && d.startOffset() >= 0 && d.endOffset() >= d.startOffset()) {
        sb.append(indent).append("    #Some ( ")
            .append(d.line()).append(' ')
            .append(d.column()).append(' ')
            .append(d.startOffset()).append(' ')
            .append(d.endOffset()).append(" )\n");
      } else {
        sb.append(indent).append("    #None\n");
      }
      sb.append(indent).append("    ")
          .append(d.canonicalCode().map(c -> "#Some \"" + escapeSimpleString(c) + "\"").orElse("#None"))
          .append('\n');
      sb.append(indent).append("    ")
          .append(d.symbolicId().map(s -> "#Some \"" + escapeSimpleString(s) + "\"").orElse("#None"))
          .append('\n');
      sb.append(indent).append("  )\n");
    }
    sb.append(indent).append("]\n");
  }

  private static String deriveStemSlot0(String fileName) {
    int dot = fileName.indexOf('.');
    return dot > 0 ? fileName.substring(0, dot) : fileName;
  }

  private static String escapeSimpleString(String s) {
    return s.replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
        .replace("\t", "\\t");
  }
}
