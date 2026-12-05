package org.stvnadore.core;

import org.jspecify.annotations.NullMarked;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

/**
 * Bijective coordinate mapper converting between normative STVN 2.0.0 0-based Unicode code-point
 * (Unicode Scalar Value) offsets and JVM / IDE 0-based UTF-16 {@code char} offsets.
 * <p>
 * When a source buffer contains only ASCII and Basic Multilingual Plane characters
 * ({@link #hasAstralCodePoints()} is {@code false}), {@link #fromSource(CharSequence)} allocates
 * zero auxiliary arrays and executes all offset conversions in {@code O(1)} constant time. When
 * {@code K >= 1} supplementary surrogate pairs ({@code > U+FFFF}) are present, conversions execute
 * in {@code O(log K)} time via binary search over a single compact {@code int[K]} index table.
 *
 * @since 2.0.0
 */
@NullMarked
public final class StvnSourceOffsets {

  private static final int[] EMPTY_INTS = new int[0];

  private final CharSequence source;
  private final int utf16Length;
  private final int codePointLength;
  private final int[] astralCodePointOffsets;

  /**
   * Half-open 0-based UTF-16 {@code char} span {@code [startOffset, endOffset)}.
   *
   * @param startOffset 0-based inclusive UTF-16 start index
   * @param endOffset   0-based exclusive UTF-16 end index
   * @since 2.0.0
   */
  public record Utf16Span(int startOffset, int endOffset) {
    /**
     * Validates non-negative monotonic UTF-16 span bounds.
     *
     * @param startOffset 0-based inclusive UTF-16 start index
     * @param endOffset   0-based exclusive UTF-16 end index
     * @throws IllegalArgumentException if {@code startOffset < 0} or {@code endOffset < startOffset}
     */
    public Utf16Span {
      if (startOffset < 0 || endOffset < startOffset) {
        throw new IllegalArgumentException(
            "Invalid UTF-16 span [" + startOffset + ", " + endOffset + ")"
        );
      }
    }
  }

  /**
   * Half-open 0-based Unicode code-point span {@code [startOffset, endOffset)}.
   *
   * @param startOffset 0-based inclusive Unicode code-point start index
   * @param endOffset   0-based exclusive Unicode code-point end index
   * @since 2.0.0
   */
  public record CodePointSpan(int startOffset, int endOffset) {
    /**
     * Validates non-negative monotonic code-point span bounds.
     *
     * @param startOffset 0-based inclusive Unicode code-point start index
     * @param endOffset   0-based exclusive Unicode code-point end index
     * @throws IllegalArgumentException if {@code startOffset < 0} or {@code endOffset < startOffset}
     */
    public CodePointSpan {
      if (startOffset < 0 || endOffset < startOffset) {
        throw new IllegalArgumentException(
            "Invalid code-point span [" + startOffset + ", " + endOffset + ")"
        );
      }
    }
  }

  /**
   * Resolved 1-based line and 0-based Unicode code-point column coordinate pair.
   *
   * @param line   1-based line index ({@code >= 1})
   * @param column 0-based Unicode code-point column offset ({@code >= 0})
   * @since 2.0.0
   */
  public record LineColumn(int line, int column) {
    /**
     * Validates line and column lower bounds.
     *
     * @param line   1-based line index ({@code >= 1})
     * @param column 0-based Unicode code-point column offset ({@code >= 0})
     * @throws IllegalArgumentException if {@code line < 1} or {@code column < 0}
     */
    public LineColumn {
      if (line < 1 || column < 0) {
        throw new IllegalArgumentException(
            "Invalid line/column coordinate (" + line + ", " + column + ")"
        );
      }
    }
  }

  private StvnSourceOffsets(
      CharSequence source,
      int utf16Length,
      int codePointLength,
      int[] astralCodePointOffsets
  ) {
    this.source = source;
    this.utf16Length = utf16Length;
    this.codePointLength = codePointLength;
    this.astralCodePointOffsets = astralCodePointOffsets;
  }

  /**
   * Indexes {@code source} in a single linear pass to support fast bidirectional conversion
   * between 0-based Unicode code-point offsets and 0-based UTF-16 {@code char} offsets.
   *
   * @param source the source character sequence to index
   * @return an immutable {@link StvnSourceOffsets} mapper for {@code source}
   * @throws NullPointerException if {@code source} is {@code null}
   */
  public static StvnSourceOffsets fromSource(CharSequence source) {
    Objects.requireNonNull(source, "source must not be null");
    int len = source.length();
    int firstHighIdx = -1;
    for (int i = 0; i < len; i++) {
      char c = source.charAt(i);
      if (Character.isHighSurrogate(c) && i + 1 < len && Character.isLowSurrogate(source.charAt(i + 1))) {
        firstHighIdx = i;
        break;
      }
    }
    if (firstHighIdx < 0) {
      return new StvnSourceOffsets(source, len, len, EMPTY_INTS);
    }

    int pairCount = 0;
    for (int i = firstHighIdx; i < len; i++) {
      char c = source.charAt(i);
      if (Character.isHighSurrogate(c) && i + 1 < len && Character.isLowSurrogate(source.charAt(i + 1))) {
        pairCount++;
        i++;
      }
    }

    int[] astralCpOffsets = new int[pairCount];
    int m = 0;
    for (int i = firstHighIdx; i < len; i++) {
      char c = source.charAt(i);
      if (Character.isHighSurrogate(c) && i + 1 < len && Character.isLowSurrogate(source.charAt(i + 1))) {
        astralCpOffsets[m] = i - m;
        m++;
        i++;
      }
    }
    return new StvnSourceOffsets(source, len, len - pairCount, astralCpOffsets);
  }

  /**
   * Returns {@code true} when {@code source} contains at least one supplementary astral scalar
   * ({@code > U+FFFF}) encoded as a valid UTF-16 surrogate pair.
   *
   * @return {@code true} if supplementary code points are present; {@code false} for pure ASCII/BMP text
   */
  public boolean hasAstralCodePoints() {
    return astralCodePointOffsets.length > 0;
  }

  /**
   * Returns the total number of supplementary astral code points ({@code > U+FFFF}) in {@code source}.
   *
   * @return count of valid UTF-16 surrogate pairs ({@code >= 0})
   */
  public int astralCodePointCount() {
    return astralCodePointOffsets.length;
  }

  /**
   * Returns the total length of {@code source} in UTF-16 {@code char} code units.
   *
   * @return UTF-16 {@code char} length ({@code >= 0})
   */
  public int utf16Length() {
    return utf16Length;
  }

  /**
   * Returns the total length of {@code source} in Unicode code points (matching ANTLR 4
   * {@code CodePointCharStream.size()} and {@code Character.codePointCount(source, 0, utf16Length())}).
   *
   * @return Unicode code-point length ({@code >= 0})
   */
  public int codePointLength() {
    return codePointLength;
  }

  /**
   * Converts a 0-based Unicode code-point offset in {@code [0, codePointLength()]} to its exact
   * 0-based UTF-16 {@code char} offset in {@code [0, utf16Length()]}.
   *
   * @param codePointOffset 0-based code-point offset
   * @return corresponding 0-based UTF-16 {@code char} offset
   * @throws IndexOutOfBoundsException if {@code codePointOffset < 0} or {@code codePointOffset > codePointLength()}
   */
  public int codePointToUtf16Offset(int codePointOffset) {
    if (codePointOffset < 0 || codePointOffset > codePointLength) {
      throw new IndexOutOfBoundsException(
          "Code-point offset " + codePointOffset + " out of bounds for length " + codePointLength
      );
    }
    if (astralCodePointOffsets.length == 0) {
      return codePointOffset;
    }
    int idx = Arrays.binarySearch(astralCodePointOffsets, codePointOffset);
    int astralBefore = idx >= 0 ? idx : ~idx;
    return codePointOffset + astralBefore;
  }

  /**
   * Clamps {@code codePointOffset} into {@code [0, codePointLength()]} and converts it to a
   * 0-based UTF-16 {@code char} offset in {@code [0, utf16Length()]}.
   *
   * @param codePointOffset candidate 0-based code-point offset
   * @return clamped 0-based UTF-16 {@code char} offset
   */
  public int clampCodePointToUtf16Offset(int codePointOffset) {
    int clamped = Math.max(0, Math.min(codePointOffset, codePointLength));
    return codePointToUtf16Offset(clamped);
  }

  /**
   * Converts a 0-based UTF-16 {@code char} offset in {@code [0, utf16Length()]} to its 0-based
   * Unicode code-point offset in {@code [0, codePointLength()]}.
   * <p>
   * At every Unicode scalar boundary ({@code 0..utf16Length()} excluding mid-pair low surrogates),
   * the returned offset equals {@code Character.codePointCount(source, 0, utf16Offset)}. When
   * {@code utf16Offset == h_m + 1} points at the trailing low surrogate of a valid surrogate pair
   * {@code [h_m, h_m + 2)}, {@code Character.codePointCount(source, 0, h_m + 1)} returns
   * {@code c_m + 1} because the prefix slice splits the pair, whereas this method intentionally
   * snaps to the enclosing supplementary scalar's start offset {@code c_m}
   * ({@code == utf16ToCodePointOffset(h_m)}).
   *
   * @param utf16Offset 0-based UTF-16 {@code char} offset
   * @return corresponding 0-based Unicode code-point offset
   * @throws IndexOutOfBoundsException if {@code utf16Offset < 0} or {@code utf16Offset > utf16Length()}
   */
  public int utf16ToCodePointOffset(int utf16Offset) {
    if (utf16Offset < 0 || utf16Offset > utf16Length) {
      throw new IndexOutOfBoundsException(
          "UTF-16 offset " + utf16Offset + " out of bounds for length " + utf16Length
      );
    }
    if (astralCodePointOffsets.length == 0) {
      return utf16Offset;
    }
    int lo = 0;
    int hi = astralCodePointOffsets.length;
    while (lo < hi) {
      int mid = (lo + hi) >>> 1;
      int lowSurrogateUtf16 = astralCodePointOffsets[mid] + mid + 1;
      if (lowSurrogateUtf16 <= utf16Offset) {
        lo = mid + 1;
      } else {
        hi = mid;
      }
    }
    return utf16Offset - lo;
  }

  /**
   * Clamps {@code utf16Offset} into {@code [0, utf16Length()]} and converts it to a 0-based
   * Unicode code-point offset in {@code [0, codePointLength()]}.
   *
   * @param utf16Offset candidate 0-based UTF-16 {@code char} offset
   * @return clamped 0-based Unicode code-point offset
   */
  public int clampUtf16ToCodePointOffset(int utf16Offset) {
    int clamped = Math.max(0, Math.min(utf16Offset, utf16Length));
    return utf16ToCodePointOffset(clamped);
  }

  /**
   * Converts a half-open 0-based code-point range {@code [startCodePoint, endCodePoint)} into an
   * exact half-open UTF-16 {@code char} {@link Utf16Span}.
   *
   * @param startCodePoint 0-based inclusive code-point start offset
   * @param endCodePoint   0-based exclusive code-point end offset
   * @return corresponding {@link Utf16Span}
   * @throws IndexOutOfBoundsException if {@code startCodePoint < 0}, {@code endCodePoint < startCodePoint},
   *                                   or {@code endCodePoint > codePointLength()}
   */
  public Utf16Span codePointRangeToUtf16(int startCodePoint, int endCodePoint) {
    if (startCodePoint < 0 || endCodePoint < startCodePoint || endCodePoint > codePointLength) {
      throw new IndexOutOfBoundsException(
          "Invalid code-point range [" + startCodePoint + ", " + endCodePoint
              + ") for length " + codePointLength
      );
    }
    return new Utf16Span(
        codePointToUtf16Offset(startCodePoint),
        codePointToUtf16Offset(endCodePoint)
    );
  }

  /**
   * Converts a half-open 0-based UTF-16 {@code char} range {@code [startUtf16, endUtf16)} into a
   * half-open Unicode code-point {@link CodePointSpan}.
   *
   * @param startUtf16 0-based inclusive UTF-16 start offset
   * @param endUtf16   0-based exclusive UTF-16 end offset
   * @return corresponding {@link CodePointSpan}
   * @throws IndexOutOfBoundsException if {@code startUtf16 < 0}, {@code endUtf16 < startUtf16},
   *                                   or {@code endUtf16 > utf16Length()}
   */
  public CodePointSpan utf16RangeToCodePoints(int startUtf16, int endUtf16) {
    if (startUtf16 < 0 || endUtf16 < startUtf16 || endUtf16 > utf16Length) {
      throw new IndexOutOfBoundsException(
          "Invalid UTF-16 range [" + startUtf16 + ", " + endUtf16 + ") for length " + utf16Length
      );
    }
    return new CodePointSpan(
        utf16ToCodePointOffset(startUtf16),
        utf16ToCodePointOffset(endUtf16)
    );
  }

  /**
   * Projects a located {@link StvnDiagnostic}'s 0-based code-point span {@code [startOffset, endOffset)}
   * into a clamped {@link Utf16Span} for JVM / IDE buffer highlighting, returning {@link Optional#empty()}
   * when the diagnostic is unlocated ({@code startOffset < 0} or {@code endOffset < startOffset}).
   *
   * @param diagnostic compiler diagnostic carrying 0-based USV offsets
   * @return optional clamped UTF-16 span
   * @throws NullPointerException if {@code diagnostic} is {@code null}
   */
  public Optional<Utf16Span> diagnosticToUtf16Span(StvnDiagnostic diagnostic) {
    Objects.requireNonNull(diagnostic, "diagnostic must not be null");
    int startCp = diagnostic.startOffset();
    int endCp = diagnostic.endOffset();
    if (startCp < 0 || endCp < startCp) {
      return Optional.empty();
    }
    int u16Start = clampCodePointToUtf16Offset(startCp);
    int u16End = Math.max(u16Start, clampCodePointToUtf16Offset(endCp));
    return Optional.of(new Utf16Span(u16Start, u16End));
  }

  /**
   * Extracts the substring spanning half-open 0-based Unicode code-point coordinates
   * {@code [startCodePoint, endCodePoint)}.
   *
   * @param startCodePoint 0-based inclusive code-point start offset
   * @param endCodePoint   0-based exclusive code-point end offset
   * @return substring corresponding to {@code [startCodePoint, endCodePoint)}
   * @throws IndexOutOfBoundsException if the code-point range is out of bounds
   */
  public String substringByCodePoints(int startCodePoint, int endCodePoint) {
    Utf16Span span = codePointRangeToUtf16(startCodePoint, endCodePoint);
    return source.subSequence(span.startOffset(), span.endOffset()).toString();
  }

  /**
   * Resolves the 1-based line number and 0-based Unicode code-point column at a clamped
   * {@code codePointOffset} within {@code source}.
   *
   * @param codePointOffset 0-based Unicode code-point offset (clamped to {@code [0, codePointLength()]})
   * @return resolved {@link LineColumn} coordinate
   */
  public LineColumn lineAndColumnAtCodePoint(int codePointOffset) {
    int targetUtf16 = clampCodePointToUtf16Offset(codePointOffset);
    int line = 1;
    int col = 0;
    int i = 0;
    while (i < targetUtf16) {
      char c = source.charAt(i);
      if (c == '\r') {
        i++;
        if (i < targetUtf16 && source.charAt(i) == '\n') {
          i++;
        }
        line++;
        col = 0;
      } else if (c == '\n') {
        i++;
        line++;
        col = 0;
      } else if (Character.isHighSurrogate(c)
          && i + 1 < utf16Length
          && Character.isLowSurrogate(source.charAt(i + 1))) {
        i += 2;
        col++;
      } else {
        i++;
        col++;
      }
    }
    return new LineColumn(line, col);
  }
}
