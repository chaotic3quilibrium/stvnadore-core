package org.stvnadore.core.ir;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.Optional;

/**
 * Immutable Canonical IR record representing document identity metadata declared within a {@code :meta} block
 * or binary Byte 5 metadata frame.
 *
 * @param name            the declared document name, or empty if omitted
 * @param domain          the declared namespace domain, or empty if omitted
 * @param kind            the declared document structural kind, or empty if omitted
 * @param sourceSpan      the optional character or byte coordinate span of the metadata frame, or empty for synthetic instances
 * @param keywordSpan     the optional coordinate span of the {@code :meta} keyword token (or Byte 5 control byte in binary frames)
 * @param nameValueSpan   the optional coordinate span of the {@code #name} value literal (or binary UTF-8 slice)
 * @param domainValueSpan the optional coordinate span of the {@code #domain} value literal (or binary UTF-8 slice)
 * @param kindFacetSpan   the optional coordinate span of the {@code #kind} facet declaration (or Byte 5 control byte in binary frames)
 * @since 2.0.0
 */
@NullMarked
public record StvnDocumentMeta(
    Optional<String> name,
    Optional<String> domain,
    Optional<StvnDocumentKind> kind,
    Optional<SourceSpan> sourceSpan,
    Optional<SourceSpan> keywordSpan,
    Optional<SourceSpan> nameValueSpan,
    Optional<SourceSpan> domainValueSpan,
    Optional<SourceSpan> kindFacetSpan
) {

  /**
   * Immutable source coordinate span identifying the declaration locus of a document metadata frame or facet.
   * <p>
   * Coordinate conventions match {@link org.stvnadore.core.StvnDiagnostic}: 1-based {@code line},
   * 0-based Unicode code-point {@code column}, 0-based inclusive Unicode code-point {@code startOffset},
   * and 0-based exclusive Unicode code-point {@code endOffset} in textual mode (or 0-based byte offsets
   * in binary mode).
   *
   * @param line        the 1-based source line index
   * @param column      the 0-based Unicode code-point column in textual mode, or byte offset in binary mode
   * @param startOffset the 0-based inclusive Unicode code-point start offset in textual mode, or byte offset in binary mode
   * @param endOffset   the 0-based exclusive Unicode code-point end offset in textual mode, or byte offset in binary mode
   * @since 2.0.0
   */
  public record SourceSpan(
      int line,
      int column,
      int startOffset,
      int endOffset
  ) {
  }

  /**
   * Canonical constructor verifying that all {@link Optional} containers are non-null.
   *
   * @param name            the declared document name
   * @param domain          the declared namespace domain
   * @param kind            the declared document structural kind
   * @param sourceSpan      the optional outer source coordinate span
   * @param keywordSpan     the optional {@code :meta} keyword coordinate span
   * @param nameValueSpan   the optional {@code #name} value coordinate span
   * @param domainValueSpan the optional {@code #domain} value coordinate span
   * @param kindFacetSpan   the optional {@code #kind} facet coordinate span
   */
  public StvnDocumentMeta {
    Objects.requireNonNull(name, "name must not be null");
    Objects.requireNonNull(domain, "domain must not be null");
    Objects.requireNonNull(kind, "kind must not be null");
    Objects.requireNonNull(sourceSpan, "sourceSpan must not be null");
    Objects.requireNonNull(keywordSpan, "keywordSpan must not be null");
    Objects.requireNonNull(nameValueSpan, "nameValueSpan must not be null");
    Objects.requireNonNull(domainValueSpan, "domainValueSpan must not be null");
    Objects.requireNonNull(kindFacetSpan, "kindFacetSpan must not be null");
  }

  /**
   * Convenience constructor retaining binary and source compatibility with 4-component callers,
   * defaulting fine-grained facet spans to {@link Optional#empty()}.
   *
   * @param name       the declared document name
   * @param domain     the declared namespace domain
   * @param kind       the declared document structural kind
   * @param sourceSpan the optional outer source coordinate span
   */
  public StvnDocumentMeta(
      Optional<String> name,
      Optional<String> domain,
      Optional<StvnDocumentKind> kind,
      Optional<SourceSpan> sourceSpan
  ) {
    this(
        name,
        domain,
        kind,
        sourceSpan,
        Optional.empty(),
        Optional.empty(),
        Optional.empty(),
        Optional.empty()
    );
  }

  /**
   * Convenience constructor defaulting all coordinate spans to {@link Optional#empty()}.
   *
   * @param name   the declared document name
   * @param domain the declared namespace domain
   * @param kind   the declared document structural kind
   */
  public StvnDocumentMeta(
      Optional<String> name,
      Optional<String> domain,
      Optional<StvnDocumentKind> kind
  ) {
    this(name, domain, kind, Optional.empty());
  }

  /**
   * Constructs a complete metadata record with name, domain, and kind.
   *
   * @param name   the document name
   * @param domain the namespace domain
   * @param kind   the document structural kind
   * @return a new {@link StvnDocumentMeta} instance
   */
  public static StvnDocumentMeta of(String name, String domain, StvnDocumentKind kind) {
    return new StvnDocumentMeta(Optional.of(name), Optional.of(domain), Optional.of(kind));
  }

  /**
   * Constructs a metadata record with name and kind, leaving domain unconstrained.
   *
   * @param name the document name
   * @param kind the document structural kind
   * @return a new {@link StvnDocumentMeta} instance
   */
  public static StvnDocumentMeta ofNameAndKind(String name, StvnDocumentKind kind) {
    return new StvnDocumentMeta(Optional.of(name), Optional.empty(), Optional.of(kind));
  }

  /**
   * Constructs a metadata record with kind only, leaving name and domain unconstrained.
   *
   * @param kind the document structural kind
   * @return a new {@link StvnDocumentMeta} instance
   */
  public static StvnDocumentMeta ofKind(StvnDocumentKind kind) {
    return new StvnDocumentMeta(Optional.empty(), Optional.empty(), Optional.of(kind));
  }

  /**
   * Returns a copy of this metadata record associated with the given outer {@link SourceSpan}.
   *
   * @param span the source coordinate span to attach
   * @return a new {@link StvnDocumentMeta} instance carrying {@code span}
   */
  public StvnDocumentMeta withSourceSpan(SourceSpan span) {
    Objects.requireNonNull(span, "span must not be null");
    return new StvnDocumentMeta(
        name,
        domain,
        kind,
        Optional.of(span),
        keywordSpan,
        nameValueSpan,
        domainValueSpan,
        kindFacetSpan
    );
  }

  /**
   * Compares semantic document identity ({@code name}, {@code domain}, and {@code kind}) across
   * textual, canonical, and binary representations independent of physical coordinate span offsets.
   *
   * @param obj the reference object with which to compare
   * @return {@code true} if {@code obj} is an {@link StvnDocumentMeta} with equal {@code name}, {@code domain}, and {@code kind}
   */
  @Override
  public boolean equals(@Nullable Object obj) {
    if (this == obj) {
      return true;
    }
    if (!(obj instanceof StvnDocumentMeta other)) {
      return false;
    }
    return Objects.equals(this.name, other.name)
        && Objects.equals(this.domain, other.domain)
        && Objects.equals(this.kind, other.kind);
  }

  /**
   * Computes a hash code from semantic document identity ({@code name}, {@code domain}, and {@code kind}).
   *
   * @return the semantic identity hash code
   */
  @Override
  public int hashCode() {
    return Objects.hash(name, domain, kind);
  }
}
