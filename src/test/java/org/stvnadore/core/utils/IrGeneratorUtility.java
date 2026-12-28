package org.stvnadore.core.utils;

import org.stvnadore.core.StvnCompiler;
import org.stvnadore.core.StvnParserConfig;
import org.stvnadore.core.StvnVocabulary;
import org.stvnadore.core.binary.SchemaIdentityStrategy;
import org.stvnadore.core.binary.StvnBinaryEncoder;
import org.stvnadore.core.io.CanonicalLayoutWriter;
import org.stvnadore.core.io.CanonicalStvnWriter;
import org.stvnadore.core.ir.StvnDocument;
import org.stvnadore.core.ir.StvnDocumentKind;
import org.stvnadore.core.ir.StvnDocumentMeta;
import org.stvnadore.core.ir.StvnSchema;
import org.stvnadore.core.ir.StvnValue;
import org.stvnadore.core.lowering.StvnReachabilityAndCasVerifier;
import org.stvnadore.core.matrix.MetadataFixtureGenerator;
import org.stvnadore.core.stdlib.StvnRepoApi;

import java.io.IOException;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.zip.CRC32C;
import java.util.stream.Stream;

/**
 * Pure-IR utility to process valid STVN test fixtures and output or verify Option B2 normalized IR snapshots.
 */
public final class IrGeneratorUtility {

  private static final Path SHARED_FIXTURES_SUBPATH = Path.of("shared-fixtures");
  private static final Path VALID_FIXTURES_SUBPATH = Path.of("shared-fixtures", "syntax", "valid");
  private static final Path SUBSTRATE_SCHEMA_SUBPATH =
      Path.of("shared-fixtures", "syntax", "valid", "modules", "stvn_ir_substrate.stvn_ir.stvn_d");
  private static final Path NETWORK_PRIMITIVES_DEFS_SUBPATH =
      Path.of("shared-fixtures", "syntax", "valid", "modules", "network_primitives.stvn_d");
  private static final Path NETWORK_PRIMITIVES_BIN_SUBPATH =
      Path.of("shared-fixtures", "syntax", "valid", "modules", "network_primitives.stvn_bd");
  private static final Path TOPO_CONST_PROVIDER_DEFS_SUBPATH =
      Path.of("shared-fixtures", "syntax", "valid", "modules", "defs_type_before_const_topological_provider.core_test.stvn_d");
  private static final Path TOPO_CONST_PROVIDER_BIN_SUBPATH =
      Path.of("shared-fixtures", "syntax", "valid", "modules", "defs_type_before_const_topological_provider.core_test.stvn_bd");
  private static final Path INVALID_METADATA_SUBPATH =
      Path.of("shared-fixtures", "syntax", "invalid", "metadata");
  private static final String PRELUDE_TYPE_PREFIX = StvnVocabulary.SIGIL_TYPIC + "org/stvnadore/prelude/";

  private IrGeneratorUtility() {
    // Utility class
  }

  public static void main(String[] args) throws Exception {
    Path baseDir = StvnProjectPaths.resolveProjectBasedir();
    Path sharedFixturesRoot = baseDir.resolve(SHARED_FIXTURES_SUBPATH).normalize();
    Path fixturesDir = baseDir.resolve(VALID_FIXTURES_SUBPATH).normalize();
    Path substrateSchemaPath = baseDir.resolve(SUBSTRATE_SCHEMA_SUBPATH).normalize();
    Path networkPrimitivesDefsPath = baseDir.resolve(NETWORK_PRIMITIVES_DEFS_SUBPATH).normalize();
    Path networkPrimitivesBinPath = baseDir.resolve(NETWORK_PRIMITIVES_BIN_SUBPATH).normalize();
    Path topoConstProviderDefsPath = baseDir.resolve(TOPO_CONST_PROVIDER_DEFS_SUBPATH).normalize();
    Path topoConstProviderBinPath = baseDir.resolve(TOPO_CONST_PROVIDER_BIN_SUBPATH).normalize();
    boolean updateMode = Boolean.getBoolean("updateSnapshots");

    System.out.println("Starting Option B2 pure-IR snapshot generation pipeline...");

    if (updateMode) {
      MetadataFixtureGenerator.main(new String[0]);
      normalizeTextualFixturesToLf(sharedFixturesRoot);
      syncBinaryDefsFixture(networkPrimitivesDefsPath, networkPrimitivesBinPath, true);
      syncBinaryDefsFixture(topoConstProviderDefsPath, topoConstProviderBinPath, true);
      syncNegativeBinaryDefsFixtures(true);
    } else {
      syncBinaryDefsFixture(networkPrimitivesDefsPath, networkPrimitivesBinPath, false);
      syncBinaryDefsFixture(topoConstProviderDefsPath, topoConstProviderBinPath, false);
      syncNegativeBinaryDefsFixtures(false);
    }

    int processedCount = 0;

    try (Stream<Path> paths = Files.walk(fixturesDir)) {
      List<Path> files = paths.filter(Files::isRegularFile)
          .filter(p -> (p.toString().endsWith(".stvn") || p.toString().endsWith(".stvn_i"))
              && !p.getFileName().toString().endsWith(".stvn_ir.stvn_i")
              && !p.getFileName().toString().endsWith(".contract.stvn_i"))
          .toList();
      for (Path file : files) {
        processFixture(file, substrateSchemaPath, updateMode);
        processedCount++;
      }
    }

    System.out.printf("Pipeline run completed. Processed %d fixtures successfully.%n", processedCount);
  }

  private static void normalizeTextualFixturesToLf(Path root) throws IOException {
    if (!Files.exists(root)) {
      return;
    }
    try (Stream<Path> walk = Files.walk(root)) {
      List<Path> textualFiles = walk.filter(Files::isRegularFile)
          .filter(IrGeneratorUtility::isTextualStvnFile)
          .toList();
      for (Path file : textualFiles) {
        String raw = Files.readString(file, StandardCharsets.UTF_8);
        if (raw.contains("\r")) {
          String lf = raw.replace("\r\n", "\n").replace("\r", "\n");
          Files.writeString(file, lf, StandardCharsets.UTF_8);
        }
      }
    }
  }

  private static boolean isTextualStvnFile(Path path) {
    String name = path.getFileName().toString();
    return name.endsWith(".stvn")
        || name.endsWith(".stvn_i")
        || name.endsWith(".stvn_d")
        || name.endsWith(".stvn_di");
  }

  private static void syncBinaryDefsFixture(
      Path sourceDefsPath,
      Path targetBinDefsPath,
      boolean writeToDisk
  ) throws IOException {
    String source = Files.readString(sourceDefsPath, StandardCharsets.UTF_8).replace("\r\n", "\n");
    var compilation = StvnCompiler.compile(source, sourceDefsPath.toString(), StvnParserConfig.DEFAULT);
    if (compilation.hasErrors()) {
      throw new IllegalStateException("Failed to compile schema module " + sourceDefsPath + ": " + compilation.diagnostics());
    }
    var doc = compilation.document()
        .orElseThrow(() -> new IllegalStateException("Missing IR document for " + sourceDefsPath));
    var encoder = new StvnBinaryEncoder(true, new SchemaIdentityStrategy.UniversalDefault(), false);
    ByteBuffer buf = encoder.encode(doc);
    byte[] encoded = new byte[buf.remaining()];
    buf.get(encoded);
    if (writeToDisk) {
      Files.write(targetBinDefsPath, encoded);
      System.out.printf("  [UPDATED] %s (%d bytes)%n", targetBinDefsPath.getFileName(), encoded.length);
    } else {
      if (!Files.exists(targetBinDefsPath)) {
        throw new IllegalStateException("Missing positive .stvn_bd fixture: " + targetBinDefsPath);
      }
      byte[] actual = Files.readAllBytes(targetBinDefsPath);
      if (!Arrays.equals(encoded, actual)) {
        throw new IllegalStateException("Binary drift detected in positive .stvn_bd fixture: " + targetBinDefsPath);
      }
    }
  }

  private record NegativeBinaryDefsSpec(
      String fileName,
      StvnDocumentMeta headerMeta,
      String embeddedDefsText,
      Optional<Integer> rawByte5KindBitsOverride
  ) {
    NegativeBinaryDefsSpec(
        String fileName,
        StvnDocumentMeta headerMeta,
        String embeddedDefsText
    ) {
      this(fileName, headerMeta, embeddedDefsText, Optional.empty());
    }
  }

  private static List<NegativeBinaryDefsSpec> negativeBinaryDefsSpecs() {
    return List.of(
        new NegativeBinaryDefsSpec(
            "binary_reserved_domain_prohibited.stvn_bd",
            StvnDocumentMeta.of("binary_reserved_domain_prohibited", "stvn_core", StvnDocumentKind.DEFS),
            """
            {
              :meta {
                #name "binary_reserved_domain_prohibited"
                #domain "stvn_core"
                #kind #DEFS
              }
              :defs {
                :AuditHash :String
              }
            }
            """
        ),
        new NegativeBinaryDefsSpec(
            "binary_bd_header_inner_meta_mismatch.stvn_bd",
            new StvnDocumentMeta(
                Optional.of("binary_bd_header_inner_meta_mismatch"),
                Optional.empty(),
                Optional.of(StvnDocumentKind.DEFS)
            ),
            """
            {
              :meta {
                #name "spoofed_inner_schema"
                #kind #DEFS
              }
              :defs {
                :ValidAuditId { #unsigned #size 64 } :Int
              }
            }
            """
        ),
        new NegativeBinaryDefsSpec(
            "binary_bd_multi_error_accumulation.stvn_bd",
            new StvnDocumentMeta(
                Optional.of("binary_bd_multi_error_accumulation"),
                Optional.empty(),
                Optional.of(StvnDocumentKind.DEFS)
            ),
            """
            {
              :meta {
                #name "binary_bd_multi_error_accumulation"
                #kind #DEFS
              }
              :defs {
                :ValidPort { #unsigned #size 16 } :Int
                :InvalidFixedString { #size 16 } :String
                #DEFAULT_PORT :ValidPort 443
                :BrokenAlias :MissingTargetType
                :ValidTag { #minSize 1 #maxSize 32 } :String
              }
            }
            """
        ),
        new NegativeBinaryDefsSpec(
            "binary_bd_include_directive_prohibited.stvn_bd",
            StvnDocumentMeta.ofNameAndKind("binary_bd_include_directive_prohibited", StvnDocumentKind.DEFS),
            """
            {
              :meta {
                #name "binary_bd_include_directive_prohibited"
                #kind #DEFS
              }
              :defs {
                :include [ "other.stvn_d" ]
                :ValidPort { #unsigned #size 16 } :Int
              }
            }
            """
        ),
        new NegativeBinaryDefsSpec(
            "binary_bd_defs_include_kind_prohibited.stvn_bd",
            StvnDocumentMeta.ofNameAndKind("binary_bd_defs_include_kind_prohibited", StvnDocumentKind.DEFS),
            """
            {
              :meta {
                #name "binary_bd_defs_include_kind_prohibited"
                #kind #DEFS
              }
              :defs {
                :ValidPort { #unsigned #size 16 } :Int
              }
            }
            """,
            Optional.of(0b11)
        ),
        new NegativeBinaryDefsSpec(
            "binary_reserved_domain_two_stem_isolation.cryo_biobank.stvn_bd",
            StvnDocumentMeta.of("other_binary_defs", "stvn_cryo_vault", StvnDocumentKind.DEFS),
            """
            {
              :meta {
                #name "other_binary_defs"
                #domain "stvn_cryo_vault"
                #kind #DEFS
              }
              :defs {
                :CustodyTempKelvin { #minIncl 1 #maxExcl 300 } :Int
              }
            }
            """
        )
    );
  }

  public static void syncNegativeBinaryDefsFixtures(boolean writeToDisk) throws IOException {
    Path baseDir = StvnProjectPaths.resolveProjectBasedir();
    Path invalidMetadataDir = baseDir.resolve(INVALID_METADATA_SUBPATH).normalize();
    if (writeToDisk) {
      Files.createDirectories(invalidMetadataDir);
    }
    for (NegativeBinaryDefsSpec spec : negativeBinaryDefsSpecs()) {
      String lfText = spec.embeddedDefsText().replace("\r\n", "\n");
      var encoder = new StvnBinaryEncoder(
          true,
          new SchemaIdentityStrategy.SelfDescribingSchema(lfText),
          true
      );
      ByteBuffer buf = encoder.encodeDefinitionsText(lfText, spec.headerMeta());
      byte[] expectedBytes = new byte[buf.remaining()];
      buf.get(expectedBytes);
      if (spec.rawByte5KindBitsOverride().isPresent()) {
        patchByte5KindAndRecomputeCrc32c(expectedBytes, spec.rawByte5KindBitsOverride().get());
      }
      Path targetPath = invalidMetadataDir.resolve(spec.fileName());
      if (writeToDisk) {
        Files.write(targetPath, expectedBytes);
        System.out.printf("  [UPDATED] %s (%d bytes)%n", spec.fileName(), expectedBytes.length);
      } else {
        if (!Files.exists(targetPath)) {
          throw new IllegalStateException("Missing negative .stvn_bd fixture: " + targetPath);
        }
        byte[] actualBytes = Files.readAllBytes(targetPath);
        if (!Arrays.equals(expectedBytes, actualBytes)) {
          throw new IllegalStateException("Binary drift detected in negative .stvn_bd fixture: " + targetPath);
        }
      }
    }
  }

  public static void patchByte5KindAndRecomputeCrc32c(byte[] frame, int rawKindBits) {
    frame[5] = (byte) ((frame[5] & ~0x03) | (rawKindBits & 0x03));
    boolean hasTrailerCrc32c = (frame[4] & 0x80) != 0;
    if (hasTrailerCrc32c) {
      int payloadLimit = frame.length - 4;
      CRC32C crc = new CRC32C();
      crc.update(frame, 0, payloadLimit);
      ByteBuffer.wrap(frame, payloadLimit, 4)
          .order(ByteOrder.LITTLE_ENDIAN)
          .putInt((int) crc.getValue());
    }
  }

  private static void processFixture(Path stvnFile, Path substrateSchemaPath, boolean updateMode) throws Exception {
    String stvnContent = Files.readString(stvnFile, StandardCharsets.UTF_8).replace("\r\n", "\n");

    var compilation = StvnCompiler.compile(stvnContent, stvnFile.toString(), StvnParserConfig.DEFAULT);
    if (compilation.hasErrors()) {
      throw new IllegalStateException("Valid fixture failed compilation " + stvnFile + ": " + compilation.diagnostics());
    }
    var liveDoc = compilation.document()
        .orElseThrow(() -> new IllegalStateException("Failed to compile valid fixture: " + stvnFile));
    var irNode = liveDoc.payload()
        .orElseThrow(() -> new IllegalStateException("Failed to extract payload from fixture: " + stvnFile));
    var meta = liveDoc.meta().orElse(null);

    String rawBaseName = stvnFile.getFileName().toString().replaceAll("\\.stvn(_i)?$", "");
    String irSnapshotStem = rawBaseName.replace(".", "__");
    Path irSnapshotPath = stvnFile.resolveSibling(irSnapshotStem + ".stvn_ir.stvn_i");
    Path binSnapshotPath = stvnFile.resolveSibling(rawBaseName + ".stvn_b");

    String relativeSubstratePath = stvnFile.getParent().relativize(substrateSchemaPath).toString().replace('\\', '/');
    String generatedSnapshot = serializeSnapshotDocument(irSnapshotStem, relativeSubstratePath, liveDoc);

    if (updateMode) {
      Files.writeString(irSnapshotPath, generatedSnapshot, StandardCharsets.UTF_8);

      var snapVerify = StvnCompiler.compile(generatedSnapshot, irSnapshotPath.toString(), StvnParserConfig.SYSTEM);
      if (!snapVerify.diagnostics().isEmpty()) {
        throw new IllegalStateException(
            "Generated Option B2 IR snapshot failed substrate verification for "
                + irSnapshotPath + ": " + snapVerify.diagnostics()
        );
      }

      boolean isCrc = stvnFile.getFileName().toString().contains("crc32c");
      var encoder = new StvnBinaryEncoder(true, new SchemaIdentityStrategy.UniversalDefault(), isCrc);
      StvnDocumentMeta binaryMeta = (meta != null && meta.kind().orElse(null) == StvnDocumentKind.BODY_INCLUDE)
          ? new StvnDocumentMeta(meta.name(), meta.domain(), Optional.of(StvnDocumentKind.BODY))
          : meta;
      ByteBuffer buf = encoder.encode(irNode, binaryMeta);
      byte[] encoded = new byte[buf.remaining()];
      buf.get(encoded);
      Files.write(binSnapshotPath, encoded);

      System.out.printf("  [UPDATED] %s and %s%n", irSnapshotPath.getFileName(), binSnapshotPath.getFileName());
    } else {
      if (!Files.exists(irSnapshotPath)) {
        throw new RuntimeException(
            "Snapshot file " + irSnapshotPath + " does not exist. Run with -DupdateSnapshots=true to generate it."
        );
      }
      String existingSnapshot = Files.readString(irSnapshotPath, StandardCharsets.UTF_8);

      String cleanGenerated = generatedSnapshot.replace("\r\n", "\n").trim();
      String cleanExisting = existingSnapshot.replace("\r\n", "\n").trim();

      if (!cleanGenerated.equals(cleanExisting)) {
        throw new RuntimeException(
            "Snapshot mismatch for " + stvnFile + ". Difference detected in IR snapshot representation."
        );
      }
    }
  }

  /**
   * Pure-IR convenience serialization entry point.
   *
   * @param value the pure-IR value to serialize
   * @return the formatted STVN IR snapshot document
   */
  public static String serializeIr(StvnValue value) {
    return serializeSnapshotDocument("snapshot", "stvn_ir_substrate.stvn_ir.stvn_d", value);
  }

  /**
   * Translates a standalone pure-IR {@link StvnValue} graph into a valid Option B2 STVN snapshot document.
   *
   * @param baseName              the snapshot base name
   * @param relativeSubstratePath the relative path to {@code stvn_ir_substrate.stvn_ir.stvn_d}
   * @param rootValue             the pure-IR root value
   * @return the formatted STVN IR snapshot document
   */
  public static String serializeSnapshotDocument(
      String baseName,
      String relativeSubstratePath,
      StvnValue rootValue
  ) {
    StvnDocument synthesized = StvnReachabilityAndCasVerifier.synthesizeDocumentFromValue(rootValue);
    return serializeSnapshotDocument(baseName, relativeSubstratePath, synthesized);
  }

  /**
   * Translates a pure-IR {@link StvnDocument} into a valid Option B2 STVN snapshot document adhering to
   * {@code stvn_ir_substrate.stvn_ir.stvn_d}.
   *
   * @param baseName              the snapshot base name
   * @param relativeSubstratePath the relative path to {@code stvn_ir_substrate.stvn_ir.stvn_d}
   * @param doc                   the pure-IR document containing definitions and root payload
   * @return the formatted STVN IR snapshot document with LF line endings
   */
  public static String serializeSnapshotDocument(
      String baseName,
      String relativeSubstratePath,
      StvnDocument doc
  ) {
    StvnValue rootValue = doc.requirePayload();
    StringBuilder sb = new StringBuilder();
    sb.append("{\n");
    sb.append("  :meta {\n");
    sb.append("    #name \"").append(escapeString(baseName)).append("\"\n");
    sb.append("    #domain \"stvn_ir\"\n");
    sb.append("    #kind #BODY_INCLUDE\n");
    sb.append("  }\n");
    sb.append("  :defs {\n");
    sb.append("    :include [ \"").append(escapeString(relativeSubstratePath)).append("\" ]\n");
    sb.append("    :use [ :org/stvnadore/ir { #strip } ]\n");
    sb.append("  }\n");
    sb.append("  :type :IrSnapshotDocument\n");
    sb.append("  :body (\n");

    sb.append("    {\n");
    serializeTypeRegistry(doc, rootValue, sb);
    sb.append("    }\n");

    serializeIrValue(rootValue, 4, sb);
    sb.append("\n  )\n");
    sb.append("}\n");
    return sb.toString();
  }

  private static void serializeTypeRegistry(StvnDocument doc, StvnValue rootValue, StringBuilder sb) {
    Set<String> seenKeys = new LinkedHashSet<>();
    for (var entry : doc.defs().nominalTypes().entrySet()) {
      String fqni = entry.getKey();
      if (StvnRepoApi.isBundledSystemSymbolFqni(fqni)) {
        continue;
      }
      if (seenKeys.add(fqni)) {
        emitRegistryEntry(fqni, entry.getValue(), sb);
      }
    }
    StvnSchema rootSchema = doc.rootType().orElse(rootValue.schema());
    if (seenKeys.add("<:type>")) {
      emitRegistryEntry("<:type>", rootSchema, sb);
    }
  }

  private static void emitRegistryEntry(String key, StvnSchema schema, StringBuilder sb) {
    String nodeText = formatCanonicalSchemaBody(schema);
    String aliasText = schema.aliasName().orElse("");
    boolean equatable = schema.traits().equatable();
    boolean comparable = schema.traits().comparable();
    sb.append("      [ \"").append(escapeString(key)).append("\" ( \"")
        .append(escapeString(nodeText)).append("\" \"")
        .append(escapeString(aliasText)).append("\" ( ")
        .append(equatable ? "#TRUE" : "#FALSE").append(" ")
        .append(comparable ? "#TRUE" : "#FALSE").append(" ) ) ]\n");
  }

  private static String formatCanonicalSchemaBody(StvnSchema schema) {
    try {
      StringWriter sw = new StringWriter();
      CanonicalLayoutWriter layout = new CanonicalLayoutWriter(sw);
      CanonicalStvnWriter.writeSchemaDefinitionBody(schema, layout);
      layout.flush();
      return sw.toString();
    } catch (IOException e) {
      throw new RuntimeException("Unreachable IOException in StringWriter", e);
    }
  }

  private static void serializeIrValue(StvnValue value, int indent, StringBuilder sb) {
    String spaces = " ".repeat(indent);
    switch (value) {
      case StvnValue.StvnBoolean b ->
          sb.append(spaces).append("#1 ").append(b.value() ? "#TRUE" : "#FALSE");
      case StvnValue.StvnInt i -> {
        BigInteger bitWidth = i.schema() instanceof StvnSchema.IntSchema is
            ? is.bitWidth()
            : StvnVocabulary.DEFAULT_INT_BIT_WIDTH;
        boolean unsigned = i.schema() instanceof StvnSchema.IntSchema is && is.unsigned();
        sb.append(spaces).append("#2 ( ").append(i.value()).append(" ")
            .append(bitWidth).append(" ")
            .append(unsigned ? "#TRUE" : "#FALSE").append(" )");
      }
      case StvnValue.StvnFloat f -> {
        String decText = formatFloatDecimal(f);
        if (f.schema() instanceof StvnSchema.FloatSchema fs
            && fs.representation() == StvnSchema.FloatRepresentation.EXACT_DECIMAL) {
          sb.append(spaces).append("#4 ( ").append(decText).append(" ")
              .append(fs.exactMaxDigits()).append(" )");
        } else {
          sb.append(spaces).append("#3 ").append(decText);
        }
      }
      case StvnValue.StvnString s ->
          sb.append(spaces).append("#5 \"").append(escapeString(s.value())).append("\"");
      case StvnValue.StvnTimeEpoch te -> {
        int scaleBranch = switch (te.scale()) {
          case NS -> 1;
          case US -> 2;
          case MS -> 3;
          case S -> 4;
        };
        sb.append(spaces).append("#6 #").append(scaleBranch).append(" ").append(te.epochTicks());
      }
      case StvnValue.StvnDateTime dt -> {
        int modeBranch = switch (dt.mode()) {
          case OFFSET -> 1;
          case ZONED -> 2;
          case AUDITED -> 3;
        };
        sb.append(spaces).append("#7 #").append(modeBranch)
            .append(" \"").append(escapeString(dt.canonicalIsoText())).append("\"");
      }
      case StvnValue.StvnEnum e ->
          sb.append(spaces).append("#8 ( \"").append(escapeString(e.variantTag())).append("\" ")
              .append(e.rootOrdinal()).append(" )");
      case StvnValue.StvnOption opt -> {
        if (opt.value().isEmpty()) {
          sb.append(spaces).append("#10 #NONE");
        } else {
          sb.append(spaces).append("#9 ( #SOME\n");
          serializeIrValue(opt.value().get(), indent + 2, sb);
          sb.append("\n").append(spaces).append(")");
        }
      }
      case StvnValue.StvnEither either -> {
        if (either.branch() == StvnValue.EitherBranch.RIGHT) {
          sb.append(spaces).append("#12 ( #RIGHT\n");
          serializeIrValue(either.value(), indent + 2, sb);
          sb.append("\n").append(spaces).append(")");
        } else {
          sb.append(spaces).append("#11 ( #LEFT\n");
          serializeIrValue(either.value(), indent + 2, sb);
          sb.append("\n").append(spaces).append(")");
        }
      }
      case StvnValue.StvnUnion union -> {
        sb.append(spaces).append("#13 ( ").append(union.oneBasedBranchIndex()).append("\n");
        serializeIrValue(union.value(), indent + 2, sb);
        sb.append("\n").append(spaces).append(")");
      }
      case StvnValue.StvnTuple tuple -> {
        sb.append(spaces).append("#14 [");
        for (StvnValue elem : tuple.elements()) {
          sb.append("\n");
          serializeIrValue(elem, indent + 2, sb);
        }
        if (!tuple.elements().isEmpty()) {
          sb.append("\n").append(spaces);
        }
        sb.append("]");
      }
      case StvnValue.StvnSeq seq -> {
        sb.append(spaces).append("#15 [");
        for (StvnValue elem : seq.elements()) {
          sb.append("\n");
          serializeIrValue(elem, indent + 2, sb);
        }
        if (!seq.elements().isEmpty()) {
          sb.append("\n").append(spaces);
        }
        sb.append("]");
      }
      case StvnValue.StvnSet set -> {
        sb.append(spaces).append("#16 [");
        for (StvnValue elem : set.elements()) {
          sb.append("\n");
          serializeIrValue(elem, indent + 2, sb);
        }
        if (!set.elements().isEmpty()) {
          sb.append("\n").append(spaces);
        }
        sb.append("]");
      }
      case StvnValue.StvnMap map -> {
        boolean invertible = map.schema() instanceof StvnSchema.MapSchema ms && ms.invertible();
        sb.append(spaces).append("#17 ( ").append(invertible ? "#TRUE" : "#FALSE").append(" [");
        for (var entry : map.entries()) {
          sb.append("\n").append(spaces).append("  (\n");
          serializeIrValue(entry.key(), indent + 4, sb);
          sb.append("\n");
          serializeIrValue(entry.value(), indent + 4, sb);
          sb.append("\n").append(spaces).append("  )");
        }
        if (!map.entries().isEmpty()) {
          sb.append("\n").append(spaces);
        }
        sb.append("] )");
      }
      case StvnValue.StvnErrorValue err ->
          sb.append(spaces).append("#5 \"").append(escapeString(err.diagnostic().message())).append("\"");
    }
  }

  private static String formatFloatDecimal(StvnValue.StvnFloat f) {
    boolean isExact = f.schema() instanceof StvnSchema.FloatSchema fs
        && fs.representation() == StvnSchema.FloatRepresentation.EXACT_DECIMAL;
    return switch (f.specialKind()) {
      case NAN, POSITIVE_INFINITY, NEGATIVE_INFINITY ->
          throw new IllegalStateException("Non-finite IEEE-754 sentinel cannot be serialized in STVN text IR: " + f.specialKind());
      case FINITE -> {
        if (f.negativeZero()) {
          throw new IllegalStateException("Signed negative zero (-0.0) is prohibited in STVN text IR");
        }
        BigDecimal dec = isExact
            ? f.decimalValue()
            : (f.decimalValue().signum() == 0 ? BigDecimal.ZERO : f.decimalValue().stripTrailingZeros());
        String s = dec.toPlainString();
        if (!s.contains(".")) {
          s += ".0";
        }
        yield s;
      }
    };
  }

  private static String escapeString(String s) {
    return MetadataFixtureGenerator.escapeStvnString(s);
  }
}
