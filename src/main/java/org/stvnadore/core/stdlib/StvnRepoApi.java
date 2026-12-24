package org.stvnadore.core.stdlib;

import org.antlr.v4.runtime.BailErrorStrategy;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.jspecify.annotations.NullMarked;
import org.stvnadore.core.StvnParserConfig;
import org.stvnadore.core.StvnSchemaFlattener;
import org.stvnadore.core.StvnVocabulary;
import org.stvnadore.core.binary.StvnBinaryDecoder;
import org.stvnadore.core.binary.StvnBinaryDecoder.StvnSchemaRegistry;
import org.stvnadore.core.binary.StvnSchemaHasher;
import org.stvnadore.core.ir.StvnDefsCatalog;
import org.stvnadore.core.ir.StvnDocument;
import org.stvnadore.core.ir.StvnSchema;
import org.stvnadore.core.ir.StvnValue;
import org.stvnadore.core.lowering.StvnDefsLowerer;
import org.stvnadore.core.parser.StvnErrorListener;
import org.stvnadore.core.parser.StvnLexer;
import org.stvnadore.core.parser.StvnParser;
import org.stvnadore.core.printer.AstPrettyPrinter;
import org.stvnadore.core.printer.PrinterOptions;
import org.stvnadore.core.printer.StvnSourceFormatter;
import org.stvnadore.core.validation.DiagnosticBag;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Immutable standard-library registry for the bundled Pure-STVN repository control-plane schema
 * ({@code repo_api_v1.stvn_repo.stvn_d}, package {@code :org/stvnadore/repo/v1}).
 * <p>
 * Exposes the pre-compiled immutable {@link StvnDocument}, {@link StvnDefsCatalog}, canonical
 * flattened preimage, 64-character lowercase SHA-256 Document CAS Hash, {@code O(1)} Strategy
 * {@code 0x06}/{@code 0x07} {@link StvnSchemaRegistry}, system-schema predicates, bijective
 * {@link SymbolRootKind} root-type mapper, and hermetic {@code #BODY} control-plane text formatter.
 *
 * @since 2.1.0
 */
@NullMarked
public final class StvnRepoApi {

  /** Canonical filename of the bundled repository control-plane schema ({@code repo_api_v1.stvn_repo.stvn_d}). */
  public static final String REPO_API_FILENAME = StvnVocabulary.REPO_API_V1_FILENAME;

  /** Reserved system domain of the bundled repository control-plane schema ({@code stvn_repo}). */
  public static final String REPO_API_DOMAIN = StvnVocabulary.DOMAIN_STVN_REPO;

  /** Canonical package path of the bundled repository control-plane schema ({@code :org/stvnadore/repo/v1}). */
  public static final String REPO_API_PACKAGE = StvnVocabulary.REPO_API_V1_PACKAGE;

  /** Classpath resource path containing the normative {@code repo_api_v1.stvn_repo.stvn_d} UTF-8 schema. */
  public static final String REPO_API_CLASSPATH_RESOURCE =
      "/org/stvnadore/core/stdlib/repo_api_v1.stvn_repo.stvn_d";

  /**
   * Normative Pure-STVN source text defining {@code repo_api_v1.stvn_repo.stvn_d}.
   */
  public static final String REPO_API_V1_STVN_D = """
      {
        // repo_api_v1.stvn_repo.stvn_d
        :meta {
          #name "repo_api_v1"
          #domain "stvn_repo"
          #kind #DEFS
        }
        :defs {
          :package :org/stvnadore/repo/v1 {
            :use [
              :org/stvnadore/prelude { #strip }
              :org/stvnadore/prelude/meta { #strip }
            ]

            :RegistryMode   :Enum[#IMMUTABLE #LOCAL_SANDBOX]
            :AuthMode       :Enum[#NONE #API_TOKEN]
            :SymbolCategory :Enum[#TYPE #CONSTANT]
            :SymbolRootKind :Enum[
              #BOOLEAN
              #INT
              #FLOAT
              #STRING
              #TIME_EPOCH
              #DATE_TIME
              #ENUM
              #TUPLE
              #OPTION
              #EITHER
              #UNION
              #SEQ
              #SET
              #MAP
            ]
            :ConflictKind   :Enum[#SCHEMA_CONFLICT #ALIAS_CONFLICT #STALE_SANDBOX_CAS]

            :CreatedAt         { #offset } :DateTime
            :UnsignedCount     { #unsigned } :Int
            :PositiveLine      { #unsigned #minIncl 1 } :Int
            :SchemaFileId      { #minSize 1 #maxSize 255 } :String
            :SymbolFqni        { #minSize 2 #maxSize 512 } :String
            :DiagnosticMessage { #minSize 1 #maxSize 4096 } :String
            :LookupKey         { #minSize 1 #maxSize 128 } :String

            // Located span: (1-based line, 0-based USV column, 0-based USV startOffset, 0-based USV endOffset)
            // Binary frames report line = 1 and 0-based byte offsets. Unlocated header/preimage faults use #None.
            :DiagnosticSpan :Tuple(
              :PositiveLine               // line (>= 1)
              :UnsignedCount              // column (0-based USV or byte offset)
              :UnsignedCount              // startOffset (0-based inclusive USV or byte offset)
              :UnsignedCount              // endOffset (0-based exclusive USV or byte offset)
            )

            :CompileDiagnostic :Tuple(
              :DiagnosticMessage          // message (4-Rule escaped or [RAW] fenced)
              :Option(:DiagnosticSpan)    // #Some span when located, #None when unlocated (-1 eliminated)
              :Option(:PosixId)           // canonicalCode (e.g. "E031", "W002")
              :Option(:PosixId)           // symbolicId (e.g. "ERR_DOCUMENT_KIND_MISMATCH")
            )

            :AllowedDomainList      { #maxSize 256 } :Seq(:StvnPosixId64)
            :CompileDiagnosticList  { #maxSize 1024 } :Seq(:CompileDiagnostic)
            :NonEmptyDiagnosticList { #minSize 1 #maxSize 1024 } :Seq(:CompileDiagnostic)

            :ServerHealth :Tuple(
              :SemVer                     // serverVersion
              :SemVer                     // stvnSpecVersion
              :RegistryMode               // registryMode
              :AuthMode                   // authMode
              :Boolean                    // readAuthRequired
              :Boolean                    // databaseHealthy
              :Boolean                    // casWritable
              :Option(:PosixId)           // authenticatedPrincipal
              :AllowedDomainList          // allowedDomains
            )

            :SchemaCatalogEntry :Tuple(
              :SchemaFileId               // schemaName (<name>.<domain>.stvn_d)
              :StvnPosixId64              // domain
              :Sha256LowerCase            // casHash (64-hex Document CAS Hash)
              :Option(:Sha256LowerCase)   // supersedesCasHash
              :CreatedAt                  // createdAt
              :UnsignedCount              // warningsCount
            )

            :CatalogEntryList       { #maxSize 1024 } :Seq(:SchemaCatalogEntry)
            :AmbiguousCandidateList { #minSize 2 #maxSize 1024 } :Seq(:SchemaCatalogEntry)
            :Sha256List             { #maxSize 1024 } :Seq(:Sha256LowerCase)

            :DryRunVerdict :Tuple(
              :Boolean                    // wouldCreate (#TRUE = 201 New, #FALSE = 200 Idempotent)
              :SchemaCatalogEntry         // projectedEntry
              :CompileDiagnosticList      // nonBlockingWarnings (W002, W003)
            )

            :CatalogPage :Tuple(
              :CatalogEntryList           // items
              :UnsignedCount              // totalCount
              :UnsignedCount              // limit
              :UnsignedCount              // offset
            )

            :SymbolSummary :Tuple(
              :SymbolFqni                 // symbolFqni
              :SymbolCategory             // category (#TYPE or #CONSTANT)
              :SymbolRootKind             // rootKind (#BOOLEAN..#MAP mapped bijectively from StvnVocabulary.TYPE_*)
              :Option(:Sha256LowerCase)   // typeSha256 (Strategy 0x07 wire digest)
              :Option(:UuidLowerCase)     // typeUuidV8 (Strategy 0x06 wire UUIDv8)
            )

            :SymbolSummaryList { #maxSize 4096 } :Seq(:SymbolSummary)

            :SchemaDetail :Tuple(
              :SchemaCatalogEntry         // entry
              :Sha256List                 // supersededByCasHashes
              :SymbolSummaryList          // symbols
            )

            :SandboxRebindReceipt :Tuple(
              :SchemaCatalogEntry         // updatedEntry
              :Sha256LowerCase            // previousCasHash
              :CompileDiagnosticList      // warnings
            )

            :SandboxResetReceipt :Tuple(
              :UnsignedCount              // archivedSchemasCount
              :UnsignedCount              // archivedShardsCount
            )

            :AliasConflictDetail :Tuple(
              :SchemaFileId               // submittedSchemaName
              :SchemaFileId               // existingSchemaName
              :Sha256LowerCase            // casHash
            )

            :SchemaConflictDetail :Tuple(
              :ConflictKind               // #SCHEMA_CONFLICT or #STALE_SANDBOX_CAS
              :SchemaFileId               // existingSchemaName
              :StvnPosixId64              // existingDomain
              :Sha256LowerCase            // existingCasHash
              :CreatedAt                  // existingCreatedAt
              :SchemaFileId               // submittedSchemaName
              :Sha256LowerCase            // submittedCasHash
            )

            // Right-biased: #Right = SchemaConflictDetail, #Left = AliasConflictDetail
            :ConflictError :Either(:AliasConflictDetail :SchemaConflictDetail)

            :DomainForbiddenError :Tuple(
              :PosixId                    // principalId
              :StvnPosixId64              // attemptedDomain
              :AllowedDomainList          // allowedDomains
              :DiagnosticMessage          // message
            )

            :AmbiguousWireTypeError :Tuple(
              :LookupKey                  // lookupKey (64-hex SHA-256 or 36-char UUIDv8)
              :AmbiguousCandidateList     // candidateSchemas (>= 2 matching schemas)
            )

            :ProtocolError :Tuple(
              :PosixId                    // errorCode (BAD_REQUEST, UNAUTHORIZED, NOT_FOUND, NOT_ACCEPTABLE, UNSUPPORTED_MEDIA_TYPE, STORAGE_UNAVAILABLE)
              :DiagnosticMessage          // message
            )

            :RepoErrorEnvelope :Union(
              :NonEmptyDiagnosticList     // #1 -> HTTP 422 Validation / Preimage / Lineage Mismatch
              :ConflictError              // #2 -> HTTP 409 Schema, Alias, or Stale-CAS Conflict
              :DomainForbiddenError       // #3 -> HTTP 403 Unauthorized '#domain'
              :AmbiguousWireTypeError     // #4 -> HTTP 409 Multiple Schemas Share Helper Wire Hash
              :ProtocolError              // #5 -> HTTP 400, 401, 404, 406, 415, 503
            )
          }
        }
      }
      """;

  private static final String REPO_API_TYPE_PREFIX = REPO_API_PACKAGE + "/";
  private static final String PRELUDE_TYPE_PREFIX = StvnVocabulary.PRELUDE_PACKAGE + "/";
  private static final String PRELUDE_CONST_PREFIX = StvnVocabulary.SIGIL_VALUE + "org/stvnadore/prelude/";

  private static final Set<String> BUNDLED_SYSTEM_FILENAMES = Set.of(
      StvnVocabulary.PRELUDE_FILENAME,
      REPO_API_FILENAME
  );

  private static final StvnDocument CACHED_REPO_API_DOCUMENT = bootstrapRepoApiDocument();
  private static final Set<String> DECLARED_REPO_API_PACKAGES =
      extractDeclaredPackages(CACHED_REPO_API_DOCUMENT.defs());
  private static final Set<String> BUNDLED_SYSTEM_USE_PACKAGES =
      buildBundledSystemUsePackages();
  private static final String CACHED_CANONICAL_FLATTENED = StvnSchemaFlattener.flatten(
      Map.of(REPO_API_FILENAME, REPO_API_V1_STVN_D),
      REPO_API_FILENAME,
      StvnParserConfig.SYSTEM_DEFAULT
  );
  private static final String CACHED_REPO_API_CAS_HASH = sha256Hex(CACHED_CANONICAL_FLATTENED);
  private static final StvnSchemaRegistry CACHED_WIRE_REGISTRY =
      StvnBinaryDecoder.createCatalogWireRegistry(CACHED_REPO_API_DOCUMENT.defs());
  private static final Map<UUID, StvnSchema> CACHED_SCHEMAS_BY_UUID =
      indexSchemasByUuid(CACHED_REPO_API_DOCUMENT.defs());
  private static final Map<ByteBuffer, StvnSchema> CACHED_SCHEMAS_BY_SHA256 =
      indexSchemasBySha256(CACHED_REPO_API_DOCUMENT.defs());

  private StvnRepoApi() {
    // Non-instantiable standard library holder
  }

  /**
   * Bijective enumeration mapping STVN root schema constructors and {@link StvnVocabulary}{@code .TYPE_*}
   * tokens to {@code :org/stvnadore/repo/v1/SymbolRootKind} enum variant tags.
   *
   * @since 2.1.0
   */
  public enum SymbolRootKind {
    /** Boolean root constructor ({@code :Boolean <-> #BOOLEAN}). */
    BOOLEAN(StvnVocabulary.TYPE_BOOLEAN, StvnVocabulary.ROOT_KIND_TAG_BOOLEAN),

    /** Integer root constructor ({@code :Int <-> #INT}). */
    INT(StvnVocabulary.TYPE_INT, StvnVocabulary.ROOT_KIND_TAG_INT),

    /** Floating-point root constructor ({@code :Float <-> #FLOAT}). */
    FLOAT(StvnVocabulary.TYPE_FLOAT, StvnVocabulary.ROOT_KIND_TAG_FLOAT),

    /** String root constructor ({@code :String <-> #STRING}). */
    STRING(StvnVocabulary.TYPE_STRING, StvnVocabulary.ROOT_KIND_TAG_STRING),

    /** Temporal epoch root constructor ({@code :TimeEpoch <-> #TIME_EPOCH}). */
    TIME_EPOCH(StvnVocabulary.TYPE_TIME_EPOCH, StvnVocabulary.ROOT_KIND_TAG_TIME_EPOCH),

    /** Calendar datetime root constructor ({@code :DateTime <-> #DATE_TIME}). */
    DATE_TIME(StvnVocabulary.TYPE_DATE_TIME, StvnVocabulary.ROOT_KIND_TAG_DATE_TIME),

    /** Symbolic enumeration or subset root constructor ({@code :Enum <-> #ENUM}). */
    ENUM(StvnVocabulary.TYPE_ENUM, StvnVocabulary.ROOT_KIND_TAG_ENUM),

    /** Positional tuple root constructor ({@code :Tuple <-> #TUPLE}). */
    TUPLE(StvnVocabulary.TYPE_TUPLE, StvnVocabulary.ROOT_KIND_TAG_TUPLE),

    /** Monadic option root constructor ({@code :Option <-> #OPTION}). */
    OPTION(StvnVocabulary.TYPE_OPTION, StvnVocabulary.ROOT_KIND_TAG_OPTION),

    /** Disjoint binary coproduct root constructor ({@code :Either <-> #EITHER}). */
    EITHER(StvnVocabulary.TYPE_EITHER, StvnVocabulary.ROOT_KIND_TAG_EITHER),

    /** Multi-branch union coproduct root constructor ({@code :Union <-> #UNION}). */
    UNION(StvnVocabulary.TYPE_UNION, StvnVocabulary.ROOT_KIND_TAG_UNION),

    /** Ordered sequence root constructor ({@code :Seq <-> #SEQ}). */
    SEQ(StvnVocabulary.TYPE_SEQ, StvnVocabulary.ROOT_KIND_TAG_SEQ),

    /** Unique set root constructor ({@code :Set <-> #SET}). */
    SET(StvnVocabulary.TYPE_SET, StvnVocabulary.ROOT_KIND_TAG_SET),

    /** Associative key-value map root constructor ({@code :Map <-> #MAP}). */
    MAP(StvnVocabulary.TYPE_MAP, StvnVocabulary.ROOT_KIND_TAG_MAP);

    private final String vocabularyTypeToken;
    private final String variantTag;

    SymbolRootKind(String vocabularyTypeToken, String variantTag) {
      this.vocabularyTypeToken = vocabularyTypeToken;
      this.variantTag = variantTag;
    }

    /**
     * Returns the canonical {@link StvnVocabulary} root type token (for example {@code ":Tuple"}).
     *
     * @return the canonical root type token
     */
    public String vocabularyTypeToken() {
      return vocabularyTypeToken;
    }

    /**
     * Returns the {@code :org/stvnadore/repo/v1/SymbolRootKind} enum variant tag (for example {@code "#TUPLE"}).
     *
     * @return the STVN enum variant tag
     */
    public String variantTag() {
      return variantTag;
    }

    /**
     * Derives the canonical {@link SymbolRootKind} for a lowered Pure-IR {@link StvnSchema}.
     *
     * @param schema the lowered Pure-IR schema
     * @return the corresponding {@link SymbolRootKind}
     * @throws IllegalArgumentException if {@code schema} is an unrecovered {@link StvnSchema.PoisonedSchema}
     */
    public static SymbolRootKind fromSchema(StvnSchema schema) {
      return switch (schema) {
        case StvnSchema.BooleanSchema ignored -> BOOLEAN;
        case StvnSchema.IntSchema ignored -> INT;
        case StvnSchema.FloatSchema ignored -> FLOAT;
        case StvnSchema.StringSchema ignored -> STRING;
        case StvnSchema.TimeEpochSchema ignored -> TIME_EPOCH;
        case StvnSchema.DateTimeSchema ignored -> DATE_TIME;
        case StvnSchema.EnumSchema ignored -> ENUM;
        case StvnSchema.EnumSubsetSchema ignored -> ENUM;
        case StvnSchema.TupleSchema ignored -> TUPLE;
        case StvnSchema.OptionSchema ignored -> OPTION;
        case StvnSchema.EitherSchema ignored -> EITHER;
        case StvnSchema.UnionSchema ignored -> UNION;
        case StvnSchema.SeqSchema ignored -> SEQ;
        case StvnSchema.SetSchema ignored -> SET;
        case StvnSchema.MapSchema ignored -> MAP;
        case StvnSchema.PoisonedSchema p -> p.bestEffortFallback()
            .map(SymbolRootKind::fromSchema)
            .orElseThrow(() -> new IllegalArgumentException(
                "Cannot derive SymbolRootKind from unrecovered PoisonedSchema: " + p.primaryDiagnosticCode()
            ));
      };
    }

    /**
     * Resolves a {@link SymbolRootKind} from a {@link StvnVocabulary}{@code .TYPE_*} token.
     *
     * @param token the candidate root type token (for example {@code ":Int"})
     * @return an {@link Optional} containing the matching {@link SymbolRootKind}, or empty if unrecognized
     */
    public static Optional<SymbolRootKind> fromVocabularyTypeToken(String token) {
      for (SymbolRootKind kind : values()) {
        if (kind.vocabularyTypeToken.equals(token)) {
          return Optional.of(kind);
        }
      }
      return Optional.empty();
    }

    /**
     * Resolves a {@link SymbolRootKind} from an STVN {@code #BOOLEAN}..{@code #MAP} enum variant tag.
     *
     * @param tag the candidate STVN enum variant tag (for example {@code "#INT"})
     * @return an {@link Optional} containing the matching {@link SymbolRootKind}, or empty if unrecognized
     */
    public static Optional<SymbolRootKind> fromVariantTag(String tag) {
      for (SymbolRootKind kind : values()) {
        if (kind.variantTag.equals(tag)) {
          return Optional.of(kind);
        }
      }
      return Optional.empty();
    }
  }

  private static StvnDocument bootstrapRepoApiDocument() {
    // Ensure StvnPrelude finishes static initialization before bootstrapping repo_api_v1.
    StvnPrelude.preludeCatalog();

    DiagnosticBag bag = new DiagnosticBag(32, REPO_API_FILENAME);
    StvnLexer lexer = new StvnLexer(CharStreams.fromString(REPO_API_V1_STVN_D));
    lexer.removeErrorListeners();
    StvnParser parser = new StvnParser(new CommonTokenStream(lexer));
    parser.removeErrorListeners();
    StvnErrorListener listener = StvnErrorListener.strict();
    lexer.addErrorListener(listener);
    parser.addErrorListener(listener);
    parser.setErrorHandler(new BailErrorStrategy());

    StvnParser.StvnDocumentContext docCtx = parser.stvnDocument();
    StvnDefsLowerer.DefsLoweringResult lowered = StvnDefsLowerer.lowerRepoApiBootstrap(docCtx, bag);
    if (!bag.toList().isEmpty()) {
      throw new IllegalStateException(
          "Bundled repo_api_v1.stvn_repo.stvn_d failed zero-diagnostic bootstrap validation: " + bag.toList()
      );
    }
    return new StvnDocument(
        lowered.meta(),
        lowered.defs(),
        Optional.empty(),
        Optional.empty(),
        lowered.hasDefsSection(),
        lowered.hasIncludes()
    );
  }

  /**
   * Returns the lowered immutable Pure-IR {@link StvnDocument} for {@code repo_api_v1.stvn_repo.stvn_d}.
   *
   * @return the bundled repository control-plane {@link StvnDocument}
   */
  public static StvnDocument repoApiDocument() {
    return CACHED_REPO_API_DOCUMENT;
  }

  /**
   * Returns the lowered immutable {@link StvnDefsCatalog} containing all {@code :org/stvnadore/repo/v1/*}
   * control-plane nominal schemas.
   *
   * @return the bundled repository control-plane {@link StvnDefsCatalog}
   */
  public static StvnDefsCatalog repoApiCatalog() {
    return CACHED_REPO_API_DOCUMENT.defs();
  }

  /**
   * Returns the zero-bracket canonical flattened {@code .stvn_d} preimage of {@code repo_api_v1.stvn_repo.stvn_d}.
   *
   * @return the canonical flattened {@code .stvn_d} string
   */
  public static String canonicalFlattenedSource() {
    return CACHED_CANONICAL_FLATTENED;
  }

  /**
   * Returns the 64-character lowercase hexadecimal SHA-256 Document CAS Hash of {@code repo_api_v1.stvn_repo.stvn_d}.
   *
   * @return the 64-hex Document CAS Hash
   */
  public static String repoApiCasHash() {
    return CACHED_REPO_API_CAS_HASH;
  }

  /**
   * Returns the pre-built immutable {@code O(1)} {@link StvnSchemaRegistry} resolving all
   * {@code :org/stvnadore/repo/v1/*} nominal types by Strategy {@code 0x06} UUIDv8 and Strategy
   * {@code 0x07} SHA-256 wire digest.
   *
   * @return the pre-built control-plane {@link StvnSchemaRegistry}
   */
  public static StvnSchemaRegistry repoApiWireRegistry() {
    return CACHED_WIRE_REGISTRY;
  }

  /**
   * Looks up a bundled {@code :org/stvnadore/repo/v1/*} nominal schema by its Strategy {@code 0x06} UUIDv8 digest.
   *
   * @param wireUuid the 128-bit Strategy {@code 0x06} UUIDv8 digest
   * @return an {@link Optional} containing the matching {@link StvnSchema}, or empty if not in {@code repo_api_v1}
   */
  public static Optional<StvnSchema> findSchemaByWireUuid(UUID wireUuid) {
    return Optional.ofNullable(CACHED_SCHEMAS_BY_UUID.get(wireUuid));
  }

  /**
   * Looks up a bundled {@code :org/stvnadore/repo/v1/*} nominal schema by its Strategy {@code 0x07} 32-byte SHA-256 digest.
   *
   * @param wireSha256 the 32-byte Strategy {@code 0x07} SHA-256 digest
   * @return an {@link Optional} containing the matching {@link StvnSchema}, or empty if not in {@code repo_api_v1}
   */
  public static Optional<StvnSchema> findSchemaByWireSha256(byte[] wireSha256) {
    return Optional.ofNullable(CACHED_SCHEMAS_BY_SHA256.get(ByteBuffer.wrap(wireSha256)));
  }

  /**
   * Looks up a bundled {@code :org/stvnadore/repo/v1/*} nominal schema by its short or fully qualified type name.
   *
   * @param shortOrFqniTypeName short type name (such as {@code ":ServerHealth"} or {@code "ServerHealth"})
   *                            or canonical FQNI (such as {@code ":org/stvnadore/repo/v1/ServerHealth"})
   * @return an {@link Optional} containing the matching {@link StvnSchema}, or empty if unknown
   */
  public static Optional<StvnSchema> findControlPlaneType(String shortOrFqniTypeName) {
    String fqni;
    if (shortOrFqniTypeName.startsWith(REPO_API_TYPE_PREFIX)) {
      fqni = shortOrFqniTypeName;
    } else if (shortOrFqniTypeName.startsWith(StvnVocabulary.SIGIL_TYPIC)) {
      fqni = REPO_API_TYPE_PREFIX + shortOrFqniTypeName.substring(1);
    } else {
      fqni = REPO_API_TYPE_PREFIX + shortOrFqniTypeName;
    }
    return repoApiCatalog().findType(fqni);
  }

  /**
   * Returns the immutable set of package targets declared by {@code repo_api_v1.stvn_repo.stvn_d}
   * ({@code :org/stvnadore/repo/v1}).
   *
   * @return immutable set of repository control-plane package targets
   */
  public static Set<String> declaredRepoApiPackages() {
    return DECLARED_REPO_API_PACKAGES;
  }

  /**
   * Returns the immutable union of all bundled system {@code :use} package targets
   * ({@link StvnPrelude#declaredPreludePackages()} and {@link #declaredRepoApiPackages()}).
   *
   * @return immutable set of all zero-I/O bundled system {@code :use} package targets
   */
  public static Set<String> bundledSystemUsePackages() {
    return BUNDLED_SYSTEM_USE_PACKAGES;
  }

  /**
   * Returns {@code true} if {@code targetPackage} matches {@code :org/stvnadore/repo/v1}.
   *
   * @param targetPackage typic package target from a {@code :use} statement
   * @return {@code true} if {@code targetPackage} is declared in {@code repo_api_v1}
   */
  public static boolean isRepoApiPackageTarget(String targetPackage) {
    return DECLARED_REPO_API_PACKAGES.contains(targetPackage);
  }

  /**
   * Returns {@code true} if {@code targetPackage} matches any bundled zero-I/O system {@code :use}
   * package ({@code :org/stvnadore/prelude/*} or {@code :org/stvnadore/repo/v1}).
   *
   * @param targetPackage typic package target from a {@code :use} statement
   * @return {@code true} if {@code targetPackage} is a bundled system {@code :use} package
   */
  public static boolean isBundledSystemUsePackageTarget(String targetPackage) {
    return BUNDLED_SYSTEM_USE_PACKAGES.contains(targetPackage);
  }

  /**
   * Returns {@code true} if {@code fileNameOrPath} resolves to a bundled system schema filename
   * ({@code prelude.stvn_core.stvn_d} or {@code repo_api_v1.stvn_repo.stvn_d}).
   *
   * @param fileNameOrPath raw filename or path string
   * @return {@code true} if the basename matches an immutable bundled system schema
   */
  public static boolean isSystemSchemaFilename(String fileNameOrPath) {
    if (fileNameOrPath.isEmpty()) {
      return false;
    }
    String normalized = StvnSchemaFlattener.normalizePath(fileNameOrPath);
    int slash = normalized.lastIndexOf('/');
    String base = slash >= 0 ? normalized.substring(slash + 1) : normalized;
    return BUNDLED_SYSTEM_FILENAMES.contains(base);
  }

  /**
   * Returns {@code true} if {@code fqni} belongs to {@code :org/stvnadore/repo/v1/*}.
   *
   * @param fqni canonical nominal type FQNI
   * @return {@code true} if {@code fqni} starts with {@code :org/stvnadore/repo/v1/}
   */
  public static boolean isRepoApiSymbolFqni(String fqni) {
    return fqni.startsWith(REPO_API_TYPE_PREFIX);
  }

  /**
   * Returns {@code true} if {@code fqni} is a constant belonging to {@code #org/stvnadore/repo/v1/*}.
   *
   * @param fqni canonical constant FQNI
   * @return {@code true} if {@code fqni} starts with {@code #org/stvnadore/repo/v1/}
   */
  public static boolean isRepoApiConstantFqni(String fqni) {
    return fqni.startsWith(StvnVocabulary.CONST_PREFIX_REPO_API_V1);
  }

  /**
   * Returns {@code true} if {@code fqni} belongs to any bundled system package
   * ({@code :org/stvnadore/prelude/*}, {@code #org/stvnadore/prelude/*},
   * {@code :org/stvnadore/repo/v1/*}, or {@code #org/stvnadore/repo/v1/*}).
   *
   * @param fqni canonical type or constant FQNI
   * @return {@code true} if {@code fqni} is a bundled system symbol
   */
  public static boolean isBundledSystemSymbolFqni(String fqni) {
    return fqni.startsWith(PRELUDE_TYPE_PREFIX)
        || fqni.startsWith(PRELUDE_CONST_PREFIX)
        || isRepoApiSymbolFqni(fqni)
        || isRepoApiConstantFqni(fqni);
  }

  /**
   * Formats a lowered control-plane {@link StvnValue} into a canonical 2-space hermetic
   * {@code application/stvn} {@code #BODY} document declaring
   * {@code :meta { #kind #BODY }} and {@code :defs { :use [ :org/stvnadore/repo/v1 { #strip } ] }}.
   *
   * @param shortOrFqniTypeName control-plane root type name (for example {@code ":ServerHealth"} or
   *                            {@code ":org/stvnadore/repo/v1/ServerHealth"})
   * @param payload             the lowered Pure-IR payload value matching {@code shortOrFqniTypeName}
   * @return formatted UTF-8 hermetic {@code .stvn} document ending with {@code \n}
   * @throws IllegalArgumentException if {@code shortOrFqniTypeName} is not declared in {@code :org/stvnadore/repo/v1}
   */
  public static String formatHermeticControlPlaneBody(String shortOrFqniTypeName, StvnValue payload) {
    StvnSchema targetSchema = findControlPlaneType(shortOrFqniTypeName)
        .orElseThrow(() -> new IllegalArgumentException(
            "Unknown control-plane type in " + REPO_API_PACKAGE + ": " + shortOrFqniTypeName
        ));
    String canonicalFqni = targetSchema.aliasName().orElse(REPO_API_TYPE_PREFIX + shortOrFqniTypeName);
    String shortType = StvnVocabulary.SIGIL_TYPIC + canonicalFqni.substring(REPO_API_TYPE_PREFIX.length());

    AstPrettyPrinter bodyPrinter = new AstPrettyPrinter(new PrinterOptions(
        PrinterOptions.Coverage.BODY_ONLY,
        AstPrettyPrinter.DEFAULT_INDENT_WIDTH,
        PrinterOptions.SymbolStyle.LONG_FORM,
        PrinterOptions.SumTypePolicy.HAPPY_PATH_INFERRED
    ));
    String formattedBody = bodyPrinter.printToString(payload);

    String rawDoc = StvnVocabulary.DELIM_OPEN_BRACE + "\n"
        + "  " + StvnVocabulary.KEYWORD_META + " " + StvnVocabulary.DELIM_OPEN_BRACE + "\n"
        + "    " + StvnVocabulary.FACET_KW_META_KIND + " " + StvnVocabulary.KIND_KW_BODY + "\n"
        + "  " + StvnVocabulary.DELIM_CLOSE_BRACE + "\n"
        + "  " + StvnVocabulary.KEYWORD_DEFS + " " + StvnVocabulary.DELIM_OPEN_BRACE + "\n"
        + "    " + StvnVocabulary.KEYWORD_USE + " " + StvnVocabulary.DELIM_OPEN_BRACKET + " "
        + REPO_API_PACKAGE + " " + StvnVocabulary.DELIM_OPEN_BRACE + " "
        + StvnVocabulary.FACET_KW_STRIP + " " + StvnVocabulary.DELIM_CLOSE_BRACE + " "
        + StvnVocabulary.DELIM_CLOSE_BRACKET + "\n"
        + "  " + StvnVocabulary.DELIM_CLOSE_BRACE + "\n"
        + "  " + StvnVocabulary.KEYWORD_TYPE + " " + shortType + "\n"
        + "  " + StvnVocabulary.KEYWORD_BODY + " " + formattedBody + "\n"
        + StvnVocabulary.DELIM_CLOSE_BRACE + "\n";
    String formatted = StvnSourceFormatter.format(rawDoc);
    return formatted.endsWith("\n") ? formatted : formatted + "\n";
  }

  private static Set<String> extractDeclaredPackages(StvnDefsCatalog catalog) {
    Set<String> pkgs = new LinkedHashSet<>();
    for (String fqni : catalog.nominalTypes().keySet()) {
      int lastSlash = fqni.lastIndexOf('/');
      if (lastSlash > 1) {
        pkgs.add(fqni.substring(0, lastSlash));
      }
    }
    for (String fqni : catalog.constants().keySet()) {
      int lastSlash = fqni.lastIndexOf('/');
      if (lastSlash > 1) {
        pkgs.add(StvnVocabulary.SIGIL_TYPIC + fqni.substring(1, lastSlash));
      }
    }
    return Collections.unmodifiableSet(pkgs);
  }

  private static Set<String> buildBundledSystemUsePackages() {
    Set<String> union = new LinkedHashSet<>(StvnPrelude.declaredPreludePackages());
    union.addAll(DECLARED_REPO_API_PACKAGES);
    return Collections.unmodifiableSet(union);
  }

  private static Map<UUID, StvnSchema> indexSchemasByUuid(StvnDefsCatalog catalog) {
    Map<UUID, StvnSchema> map = new LinkedHashMap<>();
    for (StvnSchema schema : catalog.nominalTypes().values()) {
      map.put(StvnSchemaHasher.hashSchema(schema), schema);
    }
    return Collections.unmodifiableMap(map);
  }

  private static Map<ByteBuffer, StvnSchema> indexSchemasBySha256(StvnDefsCatalog catalog) {
    Map<ByteBuffer, StvnSchema> map = new LinkedHashMap<>();
    for (StvnSchema schema : catalog.nominalTypes().values()) {
      byte[] sha = StvnSchemaHasher.computeSha256(schema);
      map.put(ByteBuffer.wrap(Arrays.copyOf(sha, sha.length)), schema);
    }
    return Collections.unmodifiableMap(map);
  }

  private static String sha256Hex(String text) {
    try {
      MessageDigest md = MessageDigest.getInstance("SHA-256");
      byte[] digest = md.digest(text.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 MessageDigest unavailable", e);
    }
  }
}
