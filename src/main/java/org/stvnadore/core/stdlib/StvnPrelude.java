package org.stvnadore.core.stdlib;

import org.antlr.v4.runtime.BailErrorStrategy;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.jspecify.annotations.NullMarked;
import org.stvnadore.core.StvnVocabulary;
import org.stvnadore.core.ir.StvnDefsCatalog;
import org.stvnadore.core.ir.StvnDocument;
import org.stvnadore.core.lowering.StvnDefsLowerer;
import org.stvnadore.core.parser.StvnErrorListener;
import org.stvnadore.core.parser.StvnLexer;
import org.stvnadore.core.parser.StvnParser;
import org.stvnadore.core.validation.DiagnosticBag;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Static registry for standard library types and constants implicitly available via
 * {@code :org/stvnadore/prelude/*} across all STVN compilation units.
 * <p>
 * Exposes the lowered, immutable {@link StvnDocument} and {@link StvnDefsCatalog}
 * spanning {@code :org/stvnadore/prelude} (17 domain types and 8 regex constants),
 * {@code :org/stvnadore/prelude/meta} (4 meta-circular identity types),
 * {@code :org/stvnadore/prelude/ieee754} (11 IEEE-754 and RFC 8259 JSON interchange types), and
 * {@code :org/stvnadore/prelude/ieee754/bits} (15 bit-exact IEEE-754 NaN payload types).
 *
 * @since 1.0.0
 */
@NullMarked
public final class StvnPrelude {

  /**
   * The canonical STVN source string defining the standard library prelude schema ({@code .stvn_d}).
   */
  public static final String PRELUDE_STVN_D = """
      {
        :meta {
          #name "prelude"
          #domain "stvn_core"
          #kind #DEFS
        }
        //File:        prelude.stvn_core.stvn_d
        //Description: Made available implicitly in every .stvn* file
        //Version:     2.0.1
        //Date:        2026.12.14
        :defs {
          :package :org/stvnadore/prelude {
            #UUID_LOWER_CASE_REGEX :String "^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$"
            #UUID_MIXED_CASE_REGEX :String "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
            :UuidLowerCase { #minSize 36 #maxSize 36 #regex #UUID_LOWER_CASE_REGEX } :String
            :UuidMixedCase { #minSize 36 #maxSize 36 #regex #UUID_MIXED_CASE_REGEX } :String

            :Ulid { #minSize 26 #maxSize 26 #regex "^[0-7][0-9A-HJKMNP-TV-Z]{25}$" } :String

            #SHA256_LOWER_CASE_REGEX :String "^[0-9a-f]{64}$"
            #SHA256_MIXED_CASE_REGEX :String "^[0-9a-fA-F]{64}$"
            :Sha256LowerCase { #minSize 64 #maxSize 64 #regex #SHA256_LOWER_CASE_REGEX } :String
            :Sha256MixedCase { #minSize 64 #maxSize 64 #regex #SHA256_MIXED_CASE_REGEX } :String

            :SemVer {
              #minSize 5
              #maxSize 128
              #regex \"\"\"[REGEX]
                ^(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)(?:-((?:0|[1-9][0-9]*|[0-9]*[a-zA-Z-][0-9a-zA-Z-]*)(?:\\.(?:0|[1-9][0-9]*|[0-9]*[a-zA-Z-][0-9a-zA-Z-]*))*))?(?:\\+([0-9a-zA-Z-]+(?:\\.[0-9a-zA-Z-]+)*))?$[REGEX]\"\"\"
            } :String

            #EMAIL_LOWER_CASE_REGEX :String \"\"\"[REGEX]
              ^[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}$[REGEX]\"\"\"
            #EMAIL_MIXED_CASE_REGEX :String \"\"\"[REGEX]
              ^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$[REGEX]\"\"\"
            :EmailLowerCase { #minSize 3 #maxSize 254 #regex #EMAIL_LOWER_CASE_REGEX } :String
            :EmailMixedCase { #minSize 3 #maxSize 254 #regex #EMAIL_MIXED_CASE_REGEX } :String

            :IPv4 {
              #minSize 7
              #maxSize 15
              #regex \"\"\"[REGEX]
                ^((25[0-5]|(2[0-4]|1[0-9]|[1-9]|)[0-9])\\.?\\b){4}$[REGEX]\"\"\"
            } :String
            :Port { #unsigned #size 16 #minIncl 1 } :Int

            :Percentage { #minIncl 0.0 #maxIncl 100.0 } :Float
            :Probability { #minIncl 0.0 #maxIncl 1.0 } :Float
            :Currency { #exact } :Float
            :Latitude { #minIncl -90.0 #maxIncl 90.0 } :Float
            :Longitude { #minIncl -180.0 #maxIncl 180.0 } :Float

            #POSIX_ID_REGEX :String "^[a-zA-Z0-9_-]+$"
            :PosixId { #minSize 1 #maxSize 255 #regex #POSIX_ID_REGEX } :String
            #POLYGLOT_CODE_ID_REGEX :String "^[a-zA-Z_][a-zA-Z0-9_]*$"
            :PolyglotCodeId { #minSize 1 #maxSize 128 #regex #POLYGLOT_CODE_ID_REGEX } :String
          }

          :package :org/stvnadore/prelude/meta {
            :use [ :org/stvnadore/prelude { #strip } ]

            :StvnPosixId64 { #minSize 1 #maxSize 64 #regex #POSIX_ID_REGEX } :String
            :StvnDocumentKind :Enum[#BODY #DEFS #BODY_INCLUDE #DEFS_INCLUDE]
            :StvnDocumentMeta :Tuple(:Option(:StvnPosixId64) :Option(:StvnPosixId64) :StvnDocumentKind)
            :StvnCatalogMeta :Tuple(:StvnPosixId64 :StvnPosixId64 :StvnDocumentKind)
          }

          :package :org/stvnadore/prelude/ieee754 {
            :FiniteFloat32 { #size 32 } :Float
            :FiniteFloat64 :Float

            :Ieee754Alt          :Enum[#NEGATIVE_INFINITY #NEGATIVE_ZERO #POSITIVE_INFINITY #NAN]
            :Ieee754NonFiniteAlt { #filterExcl [#NEGATIVE_ZERO] } :Ieee754Alt
            :JsonRfc8259Alt      { #filterIncl [#NEGATIVE_ZERO] } :Ieee754Alt

            :Ieee754Float32          { #comparable #FALSE } :Union(:FiniteFloat32 :Ieee754Alt)
            :Ieee754Float64          { #comparable #FALSE } :Union(:FiniteFloat64 :Ieee754Alt)
            :Ieee754NonFiniteFloat32 { #comparable #FALSE } :Union(:FiniteFloat32 :Ieee754NonFiniteAlt)
            :Ieee754NonFiniteFloat64 { #comparable #FALSE } :Union(:FiniteFloat64 :Ieee754NonFiniteAlt)
            :JsonRfc8259Float32      { #comparable #FALSE } :Union(:FiniteFloat32 :JsonRfc8259Alt)
            :JsonRfc8259Float64      { #comparable #FALSE } :Union(:FiniteFloat64 :JsonRfc8259Alt)
          }

          :package :org/stvnadore/prelude/ieee754/bits {
            :use [ :org/stvnadore/prelude/ieee754 { #strip } ]

            :Ieee754Sign      :Enum[#POSITIVE #NEGATIVE]
            :Ieee754NanKind   :Enum[#QUIET_NAN #SIGNALING_NAN]
            :QuietNanTag      { #filterIncl [#QUIET_NAN] } :Ieee754NanKind
            :SignalingNanTag  { #filterIncl [#SIGNALING_NAN] } :Ieee754NanKind
            :Ieee754NonNanAlt { #filterExcl [#NAN] } :Ieee754Alt

            :QuietNanPayload32     { #unsigned #size 22 } :Int
            :SignalingNanPayload32 { #unsigned #size 22 #minIncl 1 } :Int
            :QuietNan32            :Tuple(:QuietNanTag :Ieee754Sign :QuietNanPayload32)
            :SignalingNan32        :Tuple(:SignalingNanTag :Ieee754Sign :SignalingNanPayload32)
            :Ieee754BitExact32     { #comparable #FALSE } :Union(:FiniteFloat32 :Ieee754NonNanAlt :QuietNan32 :SignalingNan32)

            :QuietNanPayload64     { #unsigned #size 51 } :Int
            :SignalingNanPayload64 { #unsigned #size 51 #minIncl 1 } :Int
            :QuietNan64            :Tuple(:QuietNanTag :Ieee754Sign :QuietNanPayload64)
            :SignalingNan64        :Tuple(:SignalingNanTag :Ieee754Sign :SignalingNanPayload64)
            :Ieee754BitExact64     { #comparable #FALSE } :Union(:FiniteFloat64 :Ieee754NonNanAlt :QuietNan64 :SignalingNan64)
          }
        }
      }""";

  private static final StvnDocument CACHED_PRELUDE_DOCUMENT = bootstrapPreludeDocument();
  private static final Set<String> DECLARED_PRELUDE_PACKAGES =
      extractDeclaredPreludePackages(CACHED_PRELUDE_DOCUMENT.defs());

  private StvnPrelude() {
    // Non-instantiable standard library holder
  }

  private static StvnDocument bootstrapPreludeDocument() {
    DiagnosticBag bag = new DiagnosticBag();
    StvnLexer lexer = new StvnLexer(CharStreams.fromString(PRELUDE_STVN_D));
    lexer.removeErrorListeners();
    StvnParser parser = new StvnParser(new CommonTokenStream(lexer));
    parser.removeErrorListeners();
    StvnErrorListener listener = StvnErrorListener.strict();
    lexer.addErrorListener(listener);
    parser.addErrorListener(listener);
    parser.setErrorHandler(new BailErrorStrategy());

    StvnParser.StvnDocumentContext docCtx = parser.stvnDocument();
    StvnDefsLowerer.DefsLoweringResult lowered = StvnDefsLowerer.lowerPreludeBootstrap(docCtx, bag);
    if (bag.hasErrors()) {
      throw new IllegalStateException("Standard library prelude failed bootstrap validation: " + bag.toList());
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
   * Returns the lowered immutable IR {@link StvnDocument} representing the standard library prelude.
   *
   * @return the standard library prelude {@link StvnDocument}
   * @since 2.0.0
   */
  public static StvnDocument preludeDocument() {
    return CACHED_PRELUDE_DOCUMENT;
  }

  /**
   * Returns the lowered immutable {@link StvnDefsCatalog} containing all standard library prelude types and constants.
   *
   * @return the standard library prelude {@link StvnDefsCatalog}
   * @since 2.0.0
   */
  public static StvnDefsCatalog preludeCatalog() {
    return CACHED_PRELUDE_DOCUMENT.defs();
  }

  /**
   * Returns {@code true} if {@code targetPackage} matches a package declared in the Standard Library
   * Prelude ({@code :org/stvnadore/prelude}, {@code :org/stvnadore/prelude/meta},
   * {@code :org/stvnadore/prelude/ieee754}, or {@code :org/stvnadore/prelude/ieee754/bits}).
   *
   * @param targetPackage typic package target from a {@code :use} statement
   * @return {@code true} if the package exists in the Prelude catalog
   * @since 2.0.0
   */
  public static boolean isPreludePackageTarget(String targetPackage) {
    return DECLARED_PRELUDE_PACKAGES.contains(targetPackage);
  }

  /**
   * Returns the immutable, declaration-ordered set of authoritative Standard Library Prelude
   * package paths.
   *
   * @return immutable set of declared Prelude package paths
   * @since 2.0.1
   */
  public static Set<String> declaredPreludePackages() {
    return DECLARED_PRELUDE_PACKAGES;
  }

  private static Set<String> extractDeclaredPreludePackages(StvnDefsCatalog catalog) {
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
}
