package org.stvnadore.core.parser;

import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.Lexer;
import org.antlr.v4.runtime.LexerNoViableAltException;
import org.antlr.v4.runtime.Parser;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;
import org.antlr.v4.runtime.RuleContext;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.TokenStream;
import org.antlr.v4.runtime.misc.Interval;
import org.antlr.v4.runtime.misc.IntervalSet;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.stvnadore.core.StvnDiagnostic;
import org.stvnadore.core.StvnStringCharacterPolicy;
import org.stvnadore.core.StvnVocabulary;
import org.stvnadore.core.validation.DiagnosticBag;
import org.stvnadore.core.validation.StvnSyntaxCancellationException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pass 1 syntax error sanitizer for the STVN 2.0.0 4-pass lowering pipeline.
 * <p>
 * Translates 100% of ANTLR4 lexer and parser recognition failures into deterministic,
 * Simplified Technical English (STE) {@link StvnDiagnostic} records carrying dual
 * specification codes ({@code E001}–{@code E040}) and symbolic identifiers ({@code ERR_*}),
 * while enforcing Section 7.3.1 Document Bootstrap Clause Blame Pinning.
 *
 * @since 2.0.0
 */
@NullMarked
public final class StvnSyntaxErrorSanitizer {

  private static final Pattern CLOSING_FENCE_PATTERN =
      Pattern.compile("\\[([a-zA-Z0-9_-]+)\\]\"\"\"");
  private static final Pattern MISSING_AT_PATTERN =
      Pattern.compile("(?i)missing\\s+(.+?)\\s+at\\s+");
  private static final Pattern TOKEN_RECOG_PATTERN =
      Pattern.compile("(?i)token recognition error at:\\s*");
  private static final Pattern NO_VIABLE_ALT_PATTERN =
      Pattern.compile("(?i)no viable alternative at input\\s*");
  private static final Pattern MISMATCHED_INPUT_PATTERN =
      Pattern.compile("(?i)mismatched input\\s*");
  private static final Pattern EXTRANEOUS_INPUT_PATTERN =
      Pattern.compile("(?i)extraneous input\\s*");

  private StvnSyntaxErrorSanitizer() {
  }

  /**
   * Scans the raw STVN source text for horizontal tab characters ({@code '\t'}, {@code U+0009})
   * outside the verbatim body of Rule STR-04 fenced string literals ({@code """[TAG]\n...[TAG]"""}),
   * records {@code E001} ({@link DiagnosticBag#ERR_TAB_CHARACTER_FORBIDDEN}) for each contiguous
   * non-fenced tab span at its exact {@code [startOffset, endOffset)} and {@code (line, column)}
   * coordinates, and replaces each non-fenced {@code '\t'} 1:1 with an ASCII space ({@code ' '}).
   *
   * @param source        the raw STVN document source text
   * @param diagnosticBag the optional diagnostic accumulator bag
   * @param strict        {@code true} to throw {@link StvnSyntaxCancellationException} on the first non-fenced tab
   * @return the 1:1 offset-preserving sanitized source string with non-fenced tabs replaced by spaces
   */
  public static String sanitizeNonFencedTabs(
      String source,
      @Nullable DiagnosticBag diagnosticBag,
      boolean strict
  ) {
    if (source.indexOf('\t') < 0) {
      return source;
    }

    char[] chars = source.toCharArray();
    int len = chars.length;
    int i = 0;
    int cpIdx = 0;
    int line = 1;
    int col = 0;

    while (i < len) {
      char c = chars[i];

      // 1. Single-line '//' comment: scan to end of line, sanitizing any tabs inside the comment
      if (c == '/' && i + 1 < len && chars[i + 1] == '/') {
        i += 2;
        cpIdx += 2;
        col += 2;
        while (i < len && chars[i] != '\n' && chars[i] != '\r') {
          if (chars[i] == '\t') {
            int tabStart = cpIdx;
            int tabStartCol = col;
            while (i < len && chars[i] == '\t') {
              chars[i] = ' ';
              i++;
              cpIdx++;
              col++;
            }
            recordTabDiagnostic(diagnosticBag, strict, line, tabStartCol, tabStart, cpIdx);
          } else if (isPairedSurrogateAt(chars, i, len)) {
            i += 2;
            cpIdx++;
            col++;
          } else {
            i++;
            cpIdx++;
            col++;
          }
        }
        continue;
      }

      // 2. Triple-quoted string: check for Rule STR-04 opening fence '"""[TAG]' followed by [ \t]* ('\r\n' | '\r' | '\n')
      if (c == '"' && i + 2 < len && chars[i + 1] == '"' && chars[i + 2] == '"') {
        int tagOpen = i + 3;
        if (tagOpen < len && chars[tagOpen] == '[') {
          int p = tagOpen + 1;
          while (p < len && isFenceTagChar(chars[p])) {
            p++;
          }
          int tagLen = p - (tagOpen + 1);
          if (tagLen >= 1 && tagLen <= 256 && p < len && chars[p] == ']') {
            int afterBracket = p + 1;
            int scan = afterBracket;
            while (scan < len && (chars[scan] == ' ' || chars[scan] == '\t')) {
              scan++;
            }
            if (scan < len && (chars[scan] == '\r' || chars[scan] == '\n')) {
              String fenceTag = source.substring(tagOpen + 1, p);
              String closeSeq = "[" + fenceTag + "]\"\"\"";
              int openPrefixLen = afterBracket - i;
              i = afterBracket;
              cpIdx += openPrefixLen;
              col += openPrefixLen;
              while (i < scan) {
                if (chars[i] == '\t') {
                  int tabStart = cpIdx;
                  int tabStartCol = col;
                  while (i < scan && chars[i] == '\t') {
                    chars[i] = ' ';
                    i++;
                    cpIdx++;
                    col++;
                  }
                  recordTabDiagnostic(diagnosticBag, strict, line, tabStartCol, tabStart, cpIdx);
                } else {
                  i++;
                  cpIdx++;
                  col++;
                }
              }
              if (chars[i] == '\r') {
                i++;
                cpIdx++;
                if (i < len && chars[i] == '\n') {
                  i++;
                  cpIdx++;
                }
              } else {
                i++;
                cpIdx++;
              }
              line++;
              col = 0;

              if (source.indexOf(closeSeq, i) >= 0) {
                int closeLen = closeSeq.length();
                while (i < len) {
                  if (chars[i] == '[' && source.startsWith(closeSeq, i)) {
                    i += closeLen;
                    cpIdx += closeLen;
                    col += closeLen;
                    break;
                  }
                  char bodyChar = chars[i];
                  if (bodyChar == '\r') {
                    i++;
                    cpIdx++;
                    if (i < len && chars[i] == '\n') {
                      i++;
                      cpIdx++;
                    }
                    line++;
                    col = 0;
                  } else if (bodyChar == '\n') {
                    i++;
                    cpIdx++;
                    line++;
                    col = 0;
                  } else if (isPairedSurrogateAt(chars, i, len)) {
                    i += 2;
                    cpIdx++;
                    col++;
                  } else {
                    i++;
                    cpIdx++;
                    col++;
                  }
                }
              }
              continue;
            }
          }
        }
      }

      // 3. Simple single-line double-quoted string '"..."' (not starting with '"""')
      if (c == '"' && !(i + 2 < len && chars[i + 1] == '"' && chars[i + 2] == '"')) {
        i++;
        cpIdx++;
        col++;
        while (i < len && chars[i] != '"' && chars[i] != '\n' && chars[i] != '\r') {
          if (chars[i] == '\\' && i + 1 < len && chars[i + 1] != '\n' && chars[i + 1] != '\r' && chars[i + 1] != '\t') {
            if (isPairedSurrogateAt(chars, i + 1, len)) {
              i += 3;
              cpIdx += 2;
              col += 2;
            } else {
              i += 2;
              cpIdx += 2;
              col += 2;
            }
          } else if (chars[i] == '\t') {
            int tabStart = cpIdx;
            int tabStartCol = col;
            while (i < len && chars[i] == '\t') {
              chars[i] = ' ';
              i++;
              cpIdx++;
              col++;
            }
            recordTabDiagnostic(diagnosticBag, strict, line, tabStartCol, tabStart, cpIdx);
          } else if (isPairedSurrogateAt(chars, i, len)) {
            i += 2;
            cpIdx++;
            col++;
          } else {
            i++;
            cpIdx++;
            col++;
          }
        }
        if (i < len && chars[i] == '"') {
          i++;
          cpIdx++;
          col++;
        }
        continue;
      }

      // 4. Normal structural context
      if (c == '\t') {
        int tabStart = cpIdx;
        int tabStartCol = col;
        while (i < len && chars[i] == '\t') {
          chars[i] = ' ';
          i++;
          cpIdx++;
          col++;
        }
        recordTabDiagnostic(diagnosticBag, strict, line, tabStartCol, tabStart, cpIdx);
      } else if (c == '\r') {
        i++;
        cpIdx++;
        if (i < len && chars[i] == '\n') {
          i++;
          cpIdx++;
        }
        line++;
        col = 0;
      } else if (c == '\n') {
        i++;
        cpIdx++;
        line++;
        col = 0;
      } else if (isPairedSurrogateAt(chars, i, len)) {
        i += 2;
        cpIdx++;
        col++;
      } else {
        i++;
        cpIdx++;
        col++;
      }
    }

    return new String(chars);
  }

  /**
   * Executes Pass 1 character hygiene across the entire raw STVN source stream:
   * <ul>
   *   <li>Rejects raw {@link StvnStringCharacterPolicy#isForbiddenRawSourceCodePoint(int)} scalars
   *       anywhere in structural syntax, {@code //} comments, {@code "..."} simple strings, and
   *       {@code """[TAG]...[TAG]"""} fenced string tags and verbatim bodies ({@code E001},
   *       {@link DiagnosticBag#ERR_FORBIDDEN_RAW_CHARACTER}).</li>
   *   <li>Rejects raw unpaired UTF-16 surrogate code units ({@code E001},
   *       {@link DiagnosticBag#ERR_UNPAIRED_SURROGATE}) and neutralizes them 1:1 prior to ANTLR
   *       {@code CharStreams.fromString} buffer construction.</li>
   *   <li>Rejects horizontal tabs ({@code '\t'}, {@code U+0009}) outside closed Rule STR-04 fenced
   *       string bodies ({@code E001}, {@link DiagnosticBag#ERR_TAB_CHARACTER_FORBIDDEN}).</li>
   * </ul>
   *
   * @param source        the raw STVN document source text
   * @param diagnosticBag the optional diagnostic accumulator bag
   * @param strict        {@code true} to throw {@link StvnSyntaxCancellationException} on the first violation
   * @return the 1:1 UTF-16 offset-preserving sanitized source text safe for ANTLR lexing
   */
  public static String sanitizeSourceHygiene(
      String source,
      @Nullable DiagnosticBag diagnosticBag,
      boolean strict
  ) {
    if (!requiresSourceHygieneScan(source)) {
      return source;
    }

    char[] chars = source.toCharArray();
    boolean mutated = false;
    int len = chars.length;
    int i = 0;
    int cpIdx = 0;
    int line = 1;
    int col = 0;

    while (i < len) {
      char c = chars[i];

      // 1. Single-line '//' comment (terminated by '\r\n', '\r', or '\n')
      if (c == '/' && i + 1 < len && chars[i + 1] == '/') {
        i += 2;
        cpIdx += 2;
        col += 2;
        while (i < len && chars[i] != '\n' && chars[i] != '\r') {
          char cc = chars[i];
          if (cc == '\t') {
            int tabStart = cpIdx;
            int tabStartCol = col;
            while (i < len && chars[i] == '\t') {
              chars[i] = ' ';
              mutated = true;
              i++;
              cpIdx++;
              col++;
            }
            recordTabDiagnostic(diagnosticBag, strict, line, tabStartCol, tabStart, cpIdx);
          } else if (Character.isHighSurrogate(cc)) {
            if (i + 1 < len && Character.isLowSurrogate(chars[i + 1])) {
              int cp = Character.toCodePoint(cc, chars[i + 1]);
              if (StvnStringCharacterPolicy.isForbiddenRawSourceCodePoint(cp)) {
                recordForbiddenRawCharacterDiagnostic(diagnosticBag, strict, cp, line, col, cpIdx, cpIdx + 1);
                chars[i] = ' ';
                chars[i + 1] = ' ';
                mutated = true;
              }
              i += 2;
              cpIdx++;
              col++;
            } else {
              recordUnpairedSurrogateDiagnostic(diagnosticBag, strict, cc, line, col, cpIdx, cpIdx + 1);
              chars[i] = ' ';
              mutated = true;
              i++;
              cpIdx++;
              col++;
            }
          } else if (Character.isLowSurrogate(cc)) {
            recordUnpairedSurrogateDiagnostic(diagnosticBag, strict, cc, line, col, cpIdx, cpIdx + 1);
            chars[i] = ' ';
            mutated = true;
            i++;
            cpIdx++;
            col++;
          } else if (StvnStringCharacterPolicy.isForbiddenRawSourceCodePoint(cc)) {
            recordForbiddenRawCharacterDiagnostic(diagnosticBag, strict, cc, line, col, cpIdx, cpIdx + 1);
            chars[i] = ' ';
            mutated = true;
            i++;
            cpIdx++;
            col++;
          } else {
            i++;
            cpIdx++;
            col++;
          }
        }
        continue;
      }

      // 2. Rule STR-04 fenced string: '"""[TAG]' followed by [ \t]* ('\r\n' | '\r' | '\n')
      if (c == '"' && i + 2 < len && chars[i + 1] == '"' && chars[i + 2] == '"') {
        int tagOpen = i + 3;
        if (tagOpen < len && chars[tagOpen] == '[') {
          int p = tagOpen + 1;
          while (p < len && isFenceTagChar(chars[p])) {
            p++;
          }
          int tagLen = p - (tagOpen + 1);
          if (tagLen >= 1 && tagLen <= 256 && p < len && chars[p] == ']') {
            int afterBracket = p + 1;
            int scan = afterBracket;
            while (scan < len && (chars[scan] == ' ' || chars[scan] == '\t')) {
              scan++;
            }
            if (scan < len && (chars[scan] == '\r' || chars[scan] == '\n')) {
              String fenceTag = source.substring(tagOpen + 1, p);
              String closeSeq = "[" + fenceTag + "]\"\"\"";
              int openPrefixLen = afterBracket - i;
              i = afterBracket;
              cpIdx += openPrefixLen;
              col += openPrefixLen;
              while (i < scan) {
                if (chars[i] == '\t') {
                  int tabStart = cpIdx;
                  int tabStartCol = col;
                  while (i < scan && chars[i] == '\t') {
                    chars[i] = ' ';
                    mutated = true;
                    i++;
                    cpIdx++;
                    col++;
                  }
                  recordTabDiagnostic(diagnosticBag, strict, line, tabStartCol, tabStart, cpIdx);
                } else {
                  i++;
                  cpIdx++;
                  col++;
                }
              }
              if (chars[i] == '\r') {
                i++;
                cpIdx++;
                if (i < len && chars[i] == '\n') {
                  i++;
                  cpIdx++;
                }
              } else {
                i++;
                cpIdx++;
              }
              line++;
              col = 0;

              if (source.indexOf(closeSeq, i) >= 0) {
                int closeLen = closeSeq.length();
                while (i < len) {
                  if (chars[i] == '[' && source.startsWith(closeSeq, i)) {
                    i += closeLen;
                    cpIdx += closeLen;
                    col += closeLen;
                    break;
                  }
                  char bc = chars[i];
                  if (bc == '\r') {
                    i++;
                    cpIdx++;
                    if (i < len && chars[i] == '\n') {
                      i++;
                      cpIdx++;
                    }
                    line++;
                    col = 0;
                  } else if (bc == '\n') {
                    i++;
                    cpIdx++;
                    line++;
                    col = 0;
                  } else if (Character.isHighSurrogate(bc)) {
                    if (i + 1 < len && Character.isLowSurrogate(chars[i + 1])) {
                      int cp = Character.toCodePoint(bc, chars[i + 1]);
                      if (StvnStringCharacterPolicy.isForbiddenRawSourceCodePoint(cp)) {
                        recordForbiddenRawCharacterDiagnostic(diagnosticBag, strict, cp, line, col, cpIdx, cpIdx + 1);
                      }
                      i += 2;
                      cpIdx++;
                      col++;
                    } else {
                      recordUnpairedSurrogateDiagnostic(diagnosticBag, strict, bc, line, col, cpIdx, cpIdx + 1);
                      chars[i] = '\u0000';
                      mutated = true;
                      i++;
                      cpIdx++;
                      col++;
                    }
                  } else if (Character.isLowSurrogate(bc)) {
                    recordUnpairedSurrogateDiagnostic(diagnosticBag, strict, bc, line, col, cpIdx, cpIdx + 1);
                    chars[i] = '\u0000';
                    mutated = true;
                    i++;
                    cpIdx++;
                    col++;
                  } else {
                    if (StvnStringCharacterPolicy.isForbiddenRawSourceCodePoint(bc)) {
                      recordForbiddenRawCharacterDiagnostic(diagnosticBag, strict, bc, line, col, cpIdx, cpIdx + 1);
                    }
                    i++;
                    cpIdx++;
                    col++;
                  }
                }
              }
              continue;
            }
          }
        }
      }

      // 3. Simple single-line double-quoted string '"..."'
      if (c == '"' && !(i + 2 < len && chars[i + 1] == '"' && chars[i + 2] == '"')) {
        i++;
        cpIdx++;
        col++;
        while (i < len && chars[i] != '"' && chars[i] != '\n' && chars[i] != '\r') {
          char sc = chars[i];
          if (sc == '\\' && i + 1 < len && chars[i + 1] != '\n' && chars[i + 1] != '\r' && chars[i + 1] != '\t') {
            char escapedNext = chars[i + 1];
            if (Character.isSurrogate(escapedNext)
                || StvnStringCharacterPolicy.isForbiddenRawSourceCodePoint(escapedNext)) {
              i++;
              cpIdx++;
              col++;
            } else {
              i += 2;
              cpIdx += 2;
              col += 2;
            }
          } else if (sc == '\t') {
            int tabStart = cpIdx;
            int tabStartCol = col;
            while (i < len && chars[i] == '\t') {
              chars[i] = ' ';
              mutated = true;
              i++;
              cpIdx++;
              col++;
            }
            recordTabDiagnostic(diagnosticBag, strict, line, tabStartCol, tabStart, cpIdx);
          } else if (Character.isHighSurrogate(sc)) {
            if (i + 1 < len && Character.isLowSurrogate(chars[i + 1])) {
              int cp = Character.toCodePoint(sc, chars[i + 1]);
              if (StvnStringCharacterPolicy.isForbiddenRawSourceCodePoint(cp)) {
                recordForbiddenRawCharacterDiagnostic(diagnosticBag, strict, cp, line, col, cpIdx, cpIdx + 1);
              }
              i += 2;
              cpIdx++;
              col++;
            } else {
              recordUnpairedSurrogateDiagnostic(diagnosticBag, strict, sc, line, col, cpIdx, cpIdx + 1);
              chars[i] = '\u0000';
              mutated = true;
              i++;
              cpIdx++;
              col++;
            }
          } else if (Character.isLowSurrogate(sc)) {
            recordUnpairedSurrogateDiagnostic(diagnosticBag, strict, sc, line, col, cpIdx, cpIdx + 1);
            chars[i] = '\u0000';
            mutated = true;
            i++;
            cpIdx++;
            col++;
          } else {
            if (StvnStringCharacterPolicy.isForbiddenRawSourceCodePoint(sc)) {
              recordForbiddenRawCharacterDiagnostic(diagnosticBag, strict, sc, line, col, cpIdx, cpIdx + 1);
            }
            i++;
            cpIdx++;
            col++;
          }
        }
        if (i < len && chars[i] == '"') {
          i++;
          cpIdx++;
          col++;
        }
        continue;
      }

      // 4. Structural syntax context
      if (c == '\t') {
        int tabStart = cpIdx;
        int tabStartCol = col;
        while (i < len && chars[i] == '\t') {
          chars[i] = ' ';
          mutated = true;
          i++;
          cpIdx++;
          col++;
        }
        recordTabDiagnostic(diagnosticBag, strict, line, tabStartCol, tabStart, cpIdx);
      } else if (c == '\r') {
        i++;
        cpIdx++;
        if (i < len && chars[i] == '\n') {
          i++;
          cpIdx++;
        }
        line++;
        col = 0;
      } else if (c == '\n') {
        i++;
        cpIdx++;
        line++;
        col = 0;
      } else if (Character.isHighSurrogate(c)) {
        if (i + 1 < len && Character.isLowSurrogate(chars[i + 1])) {
          int cp = Character.toCodePoint(c, chars[i + 1]);
          if (StvnStringCharacterPolicy.isForbiddenRawSourceCodePoint(cp)) {
            recordForbiddenRawCharacterDiagnostic(diagnosticBag, strict, cp, line, col, cpIdx, cpIdx + 1);
            chars[i] = ' ';
            chars[i + 1] = ' ';
            mutated = true;
          }
          i += 2;
          cpIdx++;
          col++;
        } else {
          recordUnpairedSurrogateDiagnostic(diagnosticBag, strict, c, line, col, cpIdx, cpIdx + 1);
          chars[i] = ' ';
          mutated = true;
          i++;
          cpIdx++;
          col++;
        }
      } else if (Character.isLowSurrogate(c)) {
        recordUnpairedSurrogateDiagnostic(diagnosticBag, strict, c, line, col, cpIdx, cpIdx + 1);
        chars[i] = ' ';
        mutated = true;
        i++;
        cpIdx++;
        col++;
      } else if (StvnStringCharacterPolicy.isForbiddenRawSourceCodePoint(c)) {
        recordForbiddenRawCharacterDiagnostic(diagnosticBag, strict, c, line, col, cpIdx, cpIdx + 1);
        chars[i] = ' ';
        mutated = true;
        i++;
        cpIdx++;
        col++;
      } else {
        i++;
        cpIdx++;
        col++;
      }
    }

    return mutated ? new String(chars) : source;
  }

  private static boolean requiresSourceHygieneScan(String source) {
    int len = source.length();
    for (int i = 0; i < len; ) {
      char c = source.charAt(i);
      if (c == '\t') {
        return true;
      }
      if (c >= 0x20 && c < 0x7F) {
        i++;
        continue;
      }
      if (c == '\n' || c == '\r') {
        i++;
        continue;
      }
      if (Character.isHighSurrogate(c)) {
        if (i + 1 >= len || !Character.isLowSurrogate(source.charAt(i + 1))) {
          return true;
        }
        int cp = Character.toCodePoint(c, source.charAt(i + 1));
        if (StvnStringCharacterPolicy.isForbiddenRawSourceCodePoint(cp)) {
          return true;
        }
        i += 2;
      } else if (Character.isLowSurrogate(c)) {
        return true;
      } else {
        if (StvnStringCharacterPolicy.isForbiddenRawSourceCodePoint(c)) {
          return true;
        }
        i++;
      }
    }
    return false;
  }

  private static void recordForbiddenRawCharacterDiagnostic(
      @Nullable DiagnosticBag diagnosticBag,
      boolean strict,
      int codePoint,
      int line,
      int column,
      int startOffset,
      int endOffset
  ) {
    String scalarId = StvnStringCharacterPolicy.formatUnicodeScalarId(codePoint);
    String charName = StvnStringCharacterPolicy.resolveUnicodeCharacterName(codePoint);
    String escapeRec = StvnStringCharacterPolicy.formatRecommendedSimpleEscape(codePoint);
    String msg = (codePoint == 0xFEFF && startOffset == 0)
        ? "STVN Syntax Error: Forbidden raw byte-order mark or format character " + scalarId
            + " (" + charName + ") at offset 0; save STVN source text as UTF-8 without BOM, or encode inside a double-quoted string using "
            + escapeRec + " if intentional (" + DiagnosticBag.ERR_FORBIDDEN_RAW_CHARACTER + ")"
        : "STVN Syntax Error: Forbidden raw control or format character " + scalarId
            + " (" + charName + "); encode inside a double-quoted string using "
            + escapeRec + " if intentional (" + DiagnosticBag.ERR_FORBIDDEN_RAW_CHARACTER + ")";
    if (strict) {
      throw new StvnSyntaxCancellationException(
          msg,
          line,
          column,
          startOffset,
          endOffset,
          null,
          "E001",
          DiagnosticBag.ERR_FORBIDDEN_RAW_CHARACTER
      );
    }
    if (diagnosticBag != null) {
      diagnosticBag.addErrorDual(
          msg,
          startOffset,
          endOffset,
          line,
          column,
          null,
          "E001",
          DiagnosticBag.ERR_FORBIDDEN_RAW_CHARACTER
      );
    }
  }

  private static void recordUnpairedSurrogateDiagnostic(
      @Nullable DiagnosticBag diagnosticBag,
      boolean strict,
      char codeUnit,
      int line,
      int column,
      int startOffset,
      int endOffset
  ) {
    String scalarId = StvnStringCharacterPolicy.formatUnicodeScalarId(codeUnit);
    String charName = StvnStringCharacterPolicy.resolveUnicodeCharacterName(codeUnit);
    String msg = "STVN Syntax Error: Forbidden unpaired UTF-16 surrogate code unit " + scalarId
        + " (" + charName + ") in STVN source text (" + DiagnosticBag.ERR_UNPAIRED_SURROGATE + ")";
    if (strict) {
      throw new StvnSyntaxCancellationException(
          msg,
          line,
          column,
          startOffset,
          endOffset,
          null,
          "E001",
          DiagnosticBag.ERR_UNPAIRED_SURROGATE
      );
    }
    if (diagnosticBag != null) {
      diagnosticBag.addErrorDual(
          msg,
          startOffset,
          endOffset,
          line,
          column,
          null,
          "E001",
          DiagnosticBag.ERR_UNPAIRED_SURROGATE
      );
    }
  }

  private static boolean isPairedSurrogateAt(char[] chars, int index, int len) {
    return Character.isHighSurrogate(chars[index])
        && index + 1 < len
        && Character.isLowSurrogate(chars[index + 1]);
  }

  private static boolean isFenceTagChar(char c) {
    return (c >= 'a' && c <= 'z')
        || (c >= 'A' && c <= 'Z')
        || (c >= '0' && c <= '9')
        || c == '_'
        || c == '-';
  }

  private static void recordTabDiagnostic(
      @Nullable DiagnosticBag diagnosticBag,
      boolean strict,
      int line,
      int column,
      int startOffset,
      int endOffset
  ) {
    String msg = "STVN Syntax Error: Tab character ('\\t', U+0009) is strictly forbidden in STVN syntax outside fenced string literals; use standard spaces instead ("
        + DiagnosticBag.ERR_TAB_CHARACTER_FORBIDDEN + ")";
    if (strict) {
      throw new StvnSyntaxCancellationException(
          msg,
          line,
          column,
          startOffset,
          endOffset,
          null,
          "E001",
          DiagnosticBag.ERR_TAB_CHARACTER_FORBIDDEN
      );
    }
    if (diagnosticBag != null) {
      diagnosticBag.addErrorDual(
          msg,
          startOffset,
          endOffset,
          line,
          column,
          null,
          "E001",
          DiagnosticBag.ERR_TAB_CHARACTER_FORBIDDEN
      );
    }
  }

  /**
   * Immutable sanitized Pass 1 syntax diagnostic payload.
   *
   * @param message              the STE-compliant diagnostic message prefixed with {@code STVN Syntax Error: }
   * @param coreMessage          the STE-compliant diagnostic message without prefix
   * @param line                 the 1-based source line number
   * @param column               the 0-based character column offset
   * @param startOffset          the 0-based inclusive start character offset
   * @param endOffset            the 0-based exclusive end character offset
   * @param canonicalCode        the normative specification code ({@code E001}–{@code E040})
   * @param symbolicId           the symbolic diagnostic identifier
   * @param clauseStructureError {@code true} if this error represents an incomplete bootstrap clause
   */
  public record SanitizedSyntaxDiagnostic(
      String message,
      String coreMessage,
      int line,
      int column,
      int startOffset,
      int endOffset,
      String canonicalCode,
      String symbolicId,
      boolean clauseStructureError
  ) {
    /**
     * Converts this sanitized record into an immutable {@link StvnDiagnostic}.
     *
     * @param cause the underlying recognition exception, or {@code null}
     * @return the constructed {@link StvnDiagnostic}
     */
    public StvnDiagnostic toDiagnostic(@Nullable Throwable cause) {
      return new StvnDiagnostic(
          message,
          StvnDiagnostic.DiagnosticSeverity.ERROR,
          line,
          column,
          startOffset,
          endOffset,
          cause,
          Optional.of(canonicalCode),
          Optional.of(symbolicId)
      );
    }
  }

  /**
   * Scans the default-channel token stream for malformed fenced string opening tokens
   * ({@link StvnLexer#MALFORMED_FENCE_OPEN}) absorbed during Pass 1 container-slot recovery,
   * recording deterministic {@code E025} ({@link DiagnosticBag#ERR_FENCE_DELIMITER_MISMATCH})
   * or {@code E026} ({@link DiagnosticBag#ERR_PROHIBITED_FENCE_ARROW}) diagnostics pinned
   * strictly to each malformed opening fence delimiter line.
   *
   * @param tokens        the buffered ANTLR token stream produced by {@link StvnLexer}
   * @param parser        the active {@link Parser} instance used for sanitization context
   * @param diagnosticBag the optional diagnostic accumulator bag, or {@code null} in strict mode
   * @param strict        {@code true} to throw {@link StvnSyntaxCancellationException} on the first malformed fence
   * @return an immutable list of {@link StvnDiagnostic} entries corresponding to all malformed fences in {@code tokens}
   * @throws StvnSyntaxCancellationException if {@code strict} is {@code true} and a malformed fence token is present
   */
  public static List<StvnDiagnostic> scanMalformedFenceTokens(
      CommonTokenStream tokens,
      Parser parser,
      @Nullable DiagnosticBag diagnosticBag,
      boolean strict
  ) {
    tokens.fill();
    List<StvnDiagnostic> recorded = new ArrayList<>();
    for (int i = 0; i < tokens.size(); i++) {
      Token tok = tokens.get(i);
      if (tok.getChannel() != Token.DEFAULT_CHANNEL || tok.getType() != StvnLexer.MALFORMED_FENCE_OPEN) {
        continue;
      }
      SanitizedSyntaxDiagnostic sanitized = sanitize(
          parser,
          tok,
          tok.getLine(),
          tok.getCharPositionInLine(),
          "",
          null
      );
      if (strict) {
        throw new StvnSyntaxCancellationException(
            sanitized.message(),
            sanitized.line(),
            sanitized.column(),
            sanitized.startOffset(),
            sanitized.endOffset(),
            null,
            sanitized.canonicalCode(),
            sanitized.symbolicId()
        );
      }
      StvnDiagnostic existing = null;
      if (diagnosticBag != null) {
        for (StvnDiagnostic prev : diagnosticBag.toList()) {
          if (prev.startOffset() == sanitized.startOffset()
              && (DiagnosticBag.ERR_FENCE_DELIMITER_MISMATCH.equals(prev.symbolicId().orElse(""))
                  || DiagnosticBag.ERR_PROHIBITED_FENCE_ARROW.equals(prev.symbolicId().orElse("")))) {
            existing = prev;
            break;
          }
        }
      }
      if (existing != null) {
        recorded.add(existing);
      } else {
        StvnDiagnostic diag = sanitized.toDiagnostic(null);
        if (diagnosticBag != null) {
          diagnosticBag.add(diag);
        }
        recorded.add(diag);
      }
    }
    return List.copyOf(recorded);
  }

  /**
   * Sanitizes a raw ANTLR lexer or parser recognition error into a deterministic
   * {@link SanitizedSyntaxDiagnostic}.
   *
   * @param recognizer         the ANTLR recognizer (lexer or parser)
   * @param offendingSymbol    the offending token symbol, or {@code null}
   * @param line               the reported 1-based line number
   * @param charPositionInLine the reported 0-based column offset
   * @param rawMsg             the raw ANTLR error message
   * @param e                  the recognition exception, or {@code null}
   * @return the sanitized syntax diagnostic record
   */
  public static SanitizedSyntaxDiagnostic sanitize(
      Recognizer<?, ?> recognizer,
      @Nullable Object offendingSymbol,
      int line,
      int charPositionInLine,
      @Nullable String rawMsg,
      @Nullable RecognitionException e
  ) {
    int startOffset = -1;
    int endOffset = -1;
    Token offendingToken = null;
    boolean isBareColon = false;
    boolean isBareHash = false;
    boolean isRootMissing = false;
    boolean isBareBoolean = false;
    String effectiveRawMsg = rawMsg != null ? rawMsg : "";

    if (offendingSymbol instanceof Token token) {
      offendingToken = token;
      startOffset = token.getStartIndex();
      endOffset = token.getType() == Token.EOF
          ? startOffset
          : Math.max(startOffset + 1, token.getStopIndex() + 1);
      if (StvnVocabulary.SIGIL_TYPIC.equals(token.getText())) {
        isBareColon = true;
      } else if (StvnVocabulary.SIGIL_VALUE.equals(token.getText())) {
        isBareHash = true;
      }

      if (recognizer instanceof Parser parser) {
        var stream = parser.getTokenStream();
        if (stream != null) {
          int idx = token.getTokenIndex();
          if (isFirstDefaultChannelToken(stream, idx)
              && token.getType() != StvnLexer.LBRACE
              && token.getType() != StvnLexer.TAB_CHARACTER
              && token.getType() != StvnLexer.MALFORMED_FENCE_OPEN
              && token.getType() != StvnLexer.MALFORMED_FENCE_CLOSE) {
            isRootMissing = true;
          }
          Token prevDefault = previousDefaultChannelToken(stream, idx);
          isBareBoolean = isBareBooleanIdentifier(token, prevDefault, isRootMissing);
          if (prevDefault != null
              && !isBareBoolean
              && token.getType() != StvnLexer.MALFORMED_FENCE_OPEN
              && token.getType() != StvnLexer.MALFORMED_FENCE_CLOSE
              && (prevDefault.getType() == StvnLexer.KW_PRESERVE_INDENT
                  || prevDefault.getType() == StvnLexer.KW_EQUATABLE
                  || prevDefault.getType() == StvnLexer.KW_COMPARABLE)) {
            startOffset = prevDefault.getStartIndex();
            endOffset = prevDefault.getStopIndex() + 1;
            line = prevDefault.getLine();
            charPositionInLine = prevDefault.getCharPositionInLine();
          } else if (prevDefault != null
              && token.getType() != StvnLexer.KW_DEFS
              && token.getType() != StvnLexer.KW_TYPE
              && token.getType() != StvnLexer.KW_BODY
              && token.getType() != StvnLexer.KW_META) {
            Token prev = prevDefault;
            int prevType = prev.getType();
            if (prevType == StvnLexer.KW_DEFS && token.getType() != StvnLexer.LBRACE) {
              offendingToken = prev;
              startOffset = prev.getStartIndex();
              endOffset = prev.getStopIndex() + 1;
              line = prev.getLine();
              charPositionInLine = prev.getCharPositionInLine();
              effectiveRawMsg = "Incomplete '" + StvnVocabulary.KEYWORD_DEFS
                  + "' section: declare a definitions block '{ ... }' after '" + StvnVocabulary.KEYWORD_DEFS + "'";
            } else if (prevType == StvnLexer.KW_META && token.getType() != StvnLexer.LBRACE) {
              offendingToken = prev;
              startOffset = prev.getStartIndex();
              endOffset = prev.getStopIndex() + 1;
              line = prev.getLine();
              charPositionInLine = prev.getCharPositionInLine();
              effectiveRawMsg = "Incomplete '" + StvnVocabulary.KEYWORD_META
                  + "' section: declare a metadata block '{ ... }' after '" + StvnVocabulary.KEYWORD_META + "'";
            } else if (prevType == StvnLexer.KW_TYPE && isClauseOrBoundary(token)) {
              offendingToken = prev;
              startOffset = prev.getStartIndex();
              endOffset = prev.getStopIndex() + 1;
              line = prev.getLine();
              charPositionInLine = prev.getCharPositionInLine();
              effectiveRawMsg = "Incomplete '" + StvnVocabulary.KEYWORD_TYPE
                  + "' section: declare a target schema type after '" + StvnVocabulary.KEYWORD_TYPE
                  + "' (for example, '" + StvnVocabulary.KEYWORD_TYPE + " " + StvnVocabulary.TYPE_INT + "')";
            } else if (prevType == StvnLexer.KW_BODY && isClauseOrBoundary(token)) {
              offendingToken = prev;
              startOffset = prev.getStartIndex();
              endOffset = prev.getStopIndex() + 1;
              line = prev.getLine();
              charPositionInLine = prev.getCharPositionInLine();
              effectiveRawMsg = "Incomplete '" + StvnVocabulary.KEYWORD_BODY
                  + "' section: declare a payload value after '" + StvnVocabulary.KEYWORD_BODY + "'";
            }
          }

          // Pin prohibited '{ ... }' options/alias block inside ':include [ ... ]' across balanced braces
          RuleContext checkCtx = e != null && e.getCtx() != null ? e.getCtx() : parser.getContext();
          if (token.getType() == StvnLexer.LBRACE && isInsideIncludeStmt(checkCtx)) {
            endOffset = findBalancedIncludeBraceEnd(stream, token.getTokenIndex(), endOffset);
          }

          // Pin unclosed / mismatched fenced string at EOF back to FENCE_START
          if (offendingToken != null && offendingToken.getType() == Token.EOF) {
            IntervalSet expected = e != null ? e.getExpectedTokens() : parser.getExpectedTokens();
            if (expected != null && expected.contains(StvnLexer.FENCE_END)) {
              Token lastFenceStart = findLastFenceStart(stream);
              if (lastFenceStart != null) {
                line = lastFenceStart.getLine();
                charPositionInLine = lastFenceStart.getCharPositionInLine();
                startOffset = lastFenceStart.getStartIndex();
                endOffset = Math.max(startOffset + 1, token.getStartIndex());
              }
            }
          }
        }
      }
    } else if (recognizer instanceof Lexer lexerRec) {
      if (e instanceof LexerNoViableAltException lnvae && lnvae.getStartIndex() >= 0) {
        startOffset = lnvae.getStartIndex();
      } else if (lexerRec._tokenStartCharIndex >= 0) {
        startOffset = lexerRec._tokenStartCharIndex;
      } else {
        startOffset = lexerRec.getCharIndex();
      }

      var input = lexerRec.getInputStream();
      int streamSize = input != null ? input.size() : 0;

      int matchedEnd = lexerRec.getCharIndex();
      if (matchedEnd <= startOffset) {
        matchedEnd = startOffset + 1;
      }

      int scanLimit = Math.min(streamSize, Math.max(startOffset, 0) + 4096);
      int eol = streamSize;
      for (int i = Math.max(0, startOffset); i < scanLimit; i++) {
        int cp = codePointAtStream(input, i);
        if (cp == '\r' || cp == '\n' || cp < 0) {
          eol = i;
          break;
        }
      }

      while (matchedEnd > startOffset && matchedEnd <= streamSize
          && isLineBreakCodePoint(codePointAtStream(input, matchedEnd - 1))) {
        matchedEnd--;
      }

      endOffset = Math.min(matchedEnd, eol);

      if (startOffset >= 0 && startOffset < streamSize) {
        int cp = codePointAtStream(input, startOffset);
        if (cp == '#') {
          endOffset = startOffset + 1;
          isBareHash = true;
        } else if (cp == ':') {
          endOffset = startOffset + 1;
          isBareColon = true;
        }
      }

      if (endOffset <= startOffset) {
        endOffset = Math.min(startOffset + 1, streamSize);
      }
    }

    String coreMsg = buildSanitizedCoreMessage(
        recognizer,
        offendingToken,
        effectiveRawMsg,
        e,
        isBareColon,
        isBareHash,
        isBareBoolean,
        isRootMissing
    );
    coreMsg = purgeResidualAntlrJargon(coreMsg);

    boolean isClauseError = coreMsg.startsWith("Incomplete '" + StvnVocabulary.KEYWORD_META + "' section:")
        || coreMsg.startsWith("Incomplete '" + StvnVocabulary.KEYWORD_DEFS + "' section:")
        || coreMsg.startsWith("Incomplete '" + StvnVocabulary.KEYWORD_TYPE + "' section:")
        || coreMsg.startsWith("Incomplete '" + StvnVocabulary.KEYWORD_BODY + "' section:");

    String symbolicId = classifySymbolicId(
        offendingToken,
        coreMsg,
        isBareColon,
        isBareHash,
        isBareBoolean,
        isRootMissing,
        isClauseError
    );
    String canonicalCode = DiagnosticBag.resolveCanonicalCode(symbolicId).orElse("E002");

    boolean omitSyntaxPrefix = isClauseError
        || DiagnosticBag.ERR_META_POSITION_INVALID.equals(symbolicId)
        || DiagnosticBag.ERR_SECTION_ORDER_VIOLATION.equals(symbolicId)
        || DiagnosticBag.ERR_DUPLICATE_ROOT_SECTION.equals(symbolicId);
    String prefixedMsg = (omitSyntaxPrefix || coreMsg.startsWith("STVN Syntax Error:"))
        ? coreMsg
        : "STVN Syntax Error: " + coreMsg;

    return new SanitizedSyntaxDiagnostic(
        prefixedMsg,
        coreMsg,
        line,
        charPositionInLine,
        startOffset,
        endOffset,
        canonicalCode,
        symbolicId,
        isClauseError
    );
  }

  /**
   * Formats a clean, STE-compliant diagnostic message without raw ANTLR parser-generator jargon.
   *
   * @param recognizer     the ANTLR parser or lexer instance
   * @param offendingToken the offending token, or {@code null}
   * @param rawMsg         the raw message from ANTLR
   * @param e              the underlying recognition exception, or {@code null}
   * @return the sanitized core message text
   */
  public static String formatSanitizedMessage(
      Recognizer<?, ?> recognizer,
      @Nullable Token offendingToken,
      @Nullable String rawMsg,
      @Nullable RecognitionException e
  ) {
    boolean isBareColon = offendingToken != null && StvnVocabulary.SIGIL_TYPIC.equals(offendingToken.getText());
    boolean isBareHash = offendingToken != null && StvnVocabulary.SIGIL_VALUE.equals(offendingToken.getText());
    boolean isRootMissing = false;
    boolean isBareBoolean = false;
    if (recognizer instanceof Parser parser && offendingToken != null) {
      var stream = parser.getTokenStream();
      int idx = offendingToken.getTokenIndex();
      if (isFirstDefaultChannelToken(stream, idx)
          && offendingToken.getType() != StvnLexer.LBRACE
          && offendingToken.getType() != StvnLexer.TAB_CHARACTER
          && offendingToken.getType() != StvnLexer.MALFORMED_FENCE_OPEN
          && offendingToken.getType() != StvnLexer.MALFORMED_FENCE_CLOSE) {
        isRootMissing = true;
      }
      Token prevDefault = stream != null ? previousDefaultChannelToken(stream, idx) : null;
      isBareBoolean = isBareBooleanIdentifier(offendingToken, prevDefault, isRootMissing);
    }
    String msg = buildSanitizedCoreMessage(
        recognizer,
        offendingToken,
        rawMsg != null ? rawMsg : "",
        e,
        isBareColon,
        isBareHash,
        isBareBoolean,
        isRootMissing
    );
    return purgeResidualAntlrJargon(msg);
  }

  private static boolean isBareBooleanIdentifier(
      @Nullable Token token,
      @Nullable Token prevDefaultToken,
      boolean isRootMissing
  ) {
    if (isRootMissing || token == null || token.getType() != StvnLexer.IDENTIFIER) {
      return false;
    }
    if (prevDefaultToken != null && prevDefaultToken.getType() == StvnLexer.FSLASH) {
      return false;
    }
    String text = token.getText();
    return text != null && ("true".equalsIgnoreCase(text) || "false".equalsIgnoreCase(text));
  }

  private static String formatBareBooleanCoreMessage(String rawTokenText) {
    boolean isTrue = "true".equalsIgnoreCase(rawTokenText);
    String canonicalForm = isTrue ? StvnVocabulary.VAL_TRUE : StvnVocabulary.VAL_FALSE;
    String shortForm = isTrue ? StvnVocabulary.VAL_TRUE_SHORT : StvnVocabulary.VAL_FALSE_SHORT;
    return "Bare boolean literal '" + rawTokenText
        + "' is prohibited in STVN syntax; use '" + canonicalForm + "' (or '" + shortForm + "')";
  }

  private static String buildSanitizedCoreMessage(
      Recognizer<?, ?> recognizer,
      @Nullable Token offendingToken,
      String rawMsg,
      @Nullable RecognitionException e,
      boolean isBareColon,
      boolean isBareHash,
      boolean isBareBoolean,
      boolean isRootMissing
  ) {
    if (isBareColon) {
      return "Standalone colon ':' is prohibited in STVN syntax; attach ':' directly as a prefix to a type or clause identifier";
    }
    if (isBareHash) {
      return "Standalone hash '#' is prohibited in STVN syntax; attach '#' directly to a value or facet identifier, or use '//' for comments";
    }
    if (isBareBoolean && offendingToken != null && offendingToken.getText() != null) {
      return formatBareBooleanCoreMessage(offendingToken.getText());
    }

    if (recognizer instanceof Lexer) {
      if (rawMsg.contains("\t") || rawMsg.contains("\\t")) {
        return "Tab character ('\\t', U+0009) is strictly forbidden in STVN syntax outside fenced string literals; use standard spaces instead (ERR_TAB_CHARACTER_FORBIDDEN)";
      }
      return sanitizeLexerFallback(rawMsg);
    }

    if (recognizer instanceof Parser parser) {
      RuleContext ctx = e != null && e.getCtx() != null ? e.getCtx() : parser.getContext();
      String tokenText = offendingToken != null && offendingToken.getText() != null ? offendingToken.getText() : "";
      int tokenType = offendingToken != null ? offendingToken.getType() : Token.INVALID_TYPE;

      if (tokenType == StvnLexer.TAB_CHARACTER) {
        return "Tab character ('\\t', U+0009) is strictly forbidden in STVN syntax outside fenced string literals; use standard spaces instead (ERR_TAB_CHARACTER_FORBIDDEN)";
      }

      if (tokenType == StvnLexer.MALFORMED_FENCE_OPEN) {
        return formatMalformedFenceTokenMessage(parser.getTokenStream(), offendingToken, tokenText);
      }

      if (tokenType == StvnLexer.MALFORMED_FENCE_CLOSE) {
        return "Rule STR-04 violation: Orphan or unexpected closing fence delimiter " + escapeWsAndQuote(tokenText);
      }

      if (tokenType == Token.EOF) {
        IntervalSet expected = e != null ? e.getExpectedTokens() : parser.getExpectedTokens();
        if (expected != null && expected.contains(StvnLexer.FENCE_END)) {
          return formatUnclosedFenceMessage(parser);
        }
      }

      if (rawMsg.startsWith("Incomplete '")) {
        return rawMsg;
      }

      if (isRootMissing) {
        return "Document root must be enclosed within curly braces '{ ... }'; found leading token "
            + escapeWsAndQuote(tokenType == Token.EOF ? "<EOF>" : tokenText);
      }

      if (tokenType == StvnLexer.KW_META) {
        return "Misplaced '" + StvnVocabulary.KEYWORD_META + "' section prohibited: '"
            + StvnVocabulary.KEYWORD_META + "' must appear before '"
            + StvnVocabulary.KEYWORD_DEFS + "', '" + StvnVocabulary.KEYWORD_TYPE + "', and '"
            + StvnVocabulary.KEYWORD_BODY + "' (canonical order: "
            + StvnVocabulary.KEYWORD_META + " -> " + StvnVocabulary.KEYWORD_DEFS + " -> "
            + StvnVocabulary.KEYWORD_TYPE + " -> " + StvnVocabulary.KEYWORD_BODY + ")";
      }

      if (tokenType == StvnLexer.LBRACE && isInsideIncludeStmt(ctx)) {
        return StvnErrorStrategy.buildProhibitedIncludeBlockCoreMessage();
      }

      boolean inCollectionLiteral = isInCollectionLiteral(ctx);

      if (offendingToken != null) {
        var stream = parser.getTokenStream();
        int idx = offendingToken.getTokenIndex();
        Token prevToken = previousDefaultChannelToken(stream, idx);

        if (prevToken != null && prevToken.getType() == StvnLexer.KW_DEFS && isClauseOrBoundary(offendingToken)) {
          return "Incomplete '" + StvnVocabulary.KEYWORD_DEFS
              + "' section: declare a definitions block '{ ... }' after '" + StvnVocabulary.KEYWORD_DEFS + "'";
        }
        if (prevToken != null && prevToken.getType() == StvnLexer.KW_TYPE && isClauseOrBoundary(offendingToken)) {
          return "Incomplete '" + StvnVocabulary.KEYWORD_TYPE
              + "' section: declare a target schema type after '" + StvnVocabulary.KEYWORD_TYPE
              + "' (for example, '" + StvnVocabulary.KEYWORD_TYPE + " " + StvnVocabulary.TYPE_INT + "')";
        }
        if (prevToken != null && prevToken.getType() == StvnLexer.KW_BODY && isClauseOrBoundary(offendingToken)) {
          return "Incomplete '" + StvnVocabulary.KEYWORD_BODY
              + "' section: declare a payload value after '" + StvnVocabulary.KEYWORD_BODY + "'";
        }
        if (prevToken != null && prevToken.getType() == StvnLexer.KW_META && isClauseOrBoundary(offendingToken)) {
          return "Incomplete '" + StvnVocabulary.KEYWORD_META
              + "' section: declare a metadata block '{ ... }' after '" + StvnVocabulary.KEYWORD_META + "'";
        }

        if (prevToken != null
            && (prevToken.getType() == StvnLexer.KW_PRESERVE_INDENT
                || prevToken.getType() == StvnLexer.KW_EQUATABLE
                || prevToken.getType() == StvnLexer.KW_COMPARABLE)) {
          return "Metadata facet '" + prevToken.getText() + "' requires an explicit boolean value ("
              + StvnVocabulary.VAL_TRUE + " or " + StvnVocabulary.VAL_FALSE + ")";
        }

        if (stream != null && "(".equals(tokenText)) {
          Token prev = previousDefaultChannelToken(stream, idx);
          Token next = nextDefaultChannelToken(stream, idx);
          if (prev != null && next != null && ")".equals(next.getText())) {
            if (StvnVocabulary.TYPE_TUPLE.equals(prev.getText())) {
              return "empty composite argument list: " + StvnVocabulary.TYPE_TUPLE + "() requires at least one schema type";
            }
            if (StvnVocabulary.TYPE_UNION.equals(prev.getText())) {
              return "empty composite argument list: " + StvnVocabulary.TYPE_UNION + "() requires at least 2 schema types";
            }
            if (isSingleArgCollectionKeyword(prev.getText())) {
              return "empty composite argument list: collection requires schema type argument";
            }
            if (isTwoArgCollectionKeyword(prev.getText())) {
              return "insufficient composite arguments: expected 2 schema type arguments";
            }
          }
        }

        if (stream != null && "[".equals(tokenText)) {
          Token prev = previousDefaultChannelToken(stream, idx);
          Token next = nextDefaultChannelToken(stream, idx);
          if (prev != null && next != null) {
            if (StvnVocabulary.TYPE_ENUM.equals(prev.getText()) && "]".equals(next.getText())) {
              return "empty enum variant list: " + StvnVocabulary.TYPE_ENUM + "[] requires at least one value keyword variant";
            }
            if ((StvnVocabulary.KEYWORD_INCLUDE.equals(prev.getText()) || StvnVocabulary.KEYWORD_USE.equals(prev.getText()))
                && "]".equals(next.getText())) {
              return "Empty directive '" + prev.getText() + " []' is prohibited";
            }
          }
        }

        if (stream != null && ")".equals(tokenText)) {
          Token prev = previousDefaultChannelToken(stream, idx);
          Token prev2 = prev != null ? previousDefaultChannelToken(stream, prev.getTokenIndex()) : null;
          if (prev != null && prev2 != null && "(".equals(prev.getText())) {
            if (StvnVocabulary.TYPE_TUPLE.equals(prev2.getText())) {
              return "empty composite argument list: " + StvnVocabulary.TYPE_TUPLE + "() requires at least one schema type";
            }
            if (StvnVocabulary.TYPE_UNION.equals(prev2.getText())) {
              return "empty composite argument list: " + StvnVocabulary.TYPE_UNION + "() requires at least 2 schema types";
            }
            if (isSingleArgCollectionKeyword(prev2.getText())) {
              return "empty composite argument list: collection requires schema type argument";
            }
            if (isTwoArgCollectionKeyword(prev2.getText())) {
              return "insufficient composite arguments: expected 2 schema type arguments";
            }
          }
        }

        if (stream != null && "]".equals(tokenText)) {
          Token prev = previousDefaultChannelToken(stream, idx);
          Token prev2 = prev != null ? previousDefaultChannelToken(stream, prev.getTokenIndex()) : null;
          if (prev != null && prev2 != null) {
            if ("[".equals(prev.getText()) && StvnVocabulary.TYPE_ENUM.equals(prev2.getText())) {
              return "empty enum variant list: " + StvnVocabulary.TYPE_ENUM + "[] requires at least one value keyword variant";
            }
            if ("[".equals(prev.getText())
                && (StvnVocabulary.KEYWORD_INCLUDE.equals(prev2.getText()) || StvnVocabulary.KEYWORD_USE.equals(prev2.getText()))) {
              return "Empty directive '" + prev2.getText() + " []' is prohibited";
            }
          }
        }
      }

      if (")".equals(tokenText)) {
        if (isProductTypeContext(ctx)) {
          return "empty composite argument list: " + StvnVocabulary.TYPE_TUPLE + "() requires at least one schema type";
        }
        if (isUnionContext(ctx)) {
          return "empty composite argument list: " + StvnVocabulary.TYPE_UNION + "() requires at least 2 schema types";
        }
        if (isSingleArgumentCollection(ctx)) {
          return "empty composite argument list: collection requires schema type argument";
        }
        if (isTwoArgumentCollection(ctx)) {
          return "insufficient composite arguments: expected 2 schema type arguments";
        }
      }

      if ("]".equals(tokenText) && isEnumDefContext(ctx)) {
        return "empty enum variant list: " + StvnVocabulary.TYPE_ENUM + "[] requires at least one value keyword variant";
      }

      String offendingText = tokenType == Token.EOF ? "<EOF>" : tokenText;
      String displayToken = escapeWsAndQuote(offendingText);

      if (ctx instanceof StvnParser.MapEntryContext
          && (StvnVocabulary.DELIM_CLOSE_BRACE.equals(tokenText)
              || StvnVocabulary.DELIM_OPEN_BRACKET.equals(tokenText)
              || tokenType == Token.EOF)) {
        return "missing required token '" + StvnVocabulary.DELIM_CLOSE_BRACKET + "' before " + displayToken;
      }

      IntervalSet expectedTokens = e != null ? e.getExpectedTokens() : parser.getExpectedTokens();
      if (expectedTokens != null && !expectedTokens.isNil() && offendingToken != null) {
        String simplifiedExpected = simplifyExpectedTokenSet(expectedTokens, parser, ctx);
        if (inCollectionLiteral) {
          return "unexpected extraneous symbol " + displayToken;
        }
        return "unexpected token " + displayToken + "; expected " + simplifiedExpected;
      }

      if (offendingToken != null) {
        if (inCollectionLiteral) {
          return "unexpected extraneous symbol " + displayToken;
        }
        return "unexpected token " + displayToken;
      }
    }

    return sanitizeLexerFallback(rawMsg);
  }

  private static String classifySymbolicId(
      @Nullable Token offendingToken,
      String coreMsg,
      boolean isBareColon,
      boolean isBareHash,
      boolean isBareBoolean,
      boolean isRootMissing,
      boolean isClauseError
  ) {
    if (coreMsg.contains("ERR_TAB_CHARACTER_FORBIDDEN")
        || (offendingToken != null && offendingToken.getType() == StvnLexer.TAB_CHARACTER)) {
      return DiagnosticBag.ERR_TAB_CHARACTER_FORBIDDEN;
    }
    if (isBareColon) {
      return DiagnosticBag.ERR_BARE_COLON_PROHIBITED;
    }
    if (isBareHash) {
      return DiagnosticBag.ERR_BARE_HASH_PROHIBITED;
    }
    if (isBareBoolean || coreMsg.startsWith("Bare boolean literal '")) {
      return DiagnosticBag.ERR_BARE_BOOLEAN_PROHIBITED;
    }
    if (coreMsg.contains("delimiter arrow '->' is prohibited")
        || (offendingToken != null && offendingToken.getText() != null && offendingToken.getText().startsWith("\"\"\"->["))) {
      return DiagnosticBag.ERR_PROHIBITED_FENCE_ARROW;
    }
    if (coreMsg.contains("Rule STR-04 violation") || coreMsg.contains("Unclosed fenced string")) {
      return DiagnosticBag.ERR_FENCE_DELIMITER_MISMATCH;
    }
    if (coreMsg.contains("requires an explicit boolean value ("
        + StvnVocabulary.VAL_TRUE + " or " + StvnVocabulary.VAL_FALSE + ")")) {
      return DiagnosticBag.ERR_INVALID_METADATA_FACET;
    }
    if (coreMsg.startsWith("Empty directive '")) {
      return DiagnosticBag.ERR_EMPTY_DIRECTIVE_BLOCK;
    }
    if (isClauseError) {
      return DiagnosticBag.ERR_MALFORMED_SECTION_STRUCTURE;
    }
    if ((offendingToken != null && offendingToken.getType() == StvnLexer.KW_META)
        || coreMsg.contains("Misplaced '" + StvnVocabulary.KEYWORD_META + "' section prohibited")
        || coreMsg.contains("Document '" + StvnVocabulary.KEYWORD_META + "' block must appear before")) {
      return DiagnosticBag.ERR_META_POSITION_INVALID;
    }
    if (isRootMissing) {
      return DiagnosticBag.ERR_ROOT_ENCLOSURE_MISSING;
    }
    return "STVN_SYNTAX_ERROR";
  }

  private static int codePointAtStream(@Nullable CharStream input, int cpIndex) {
    if (input == null || cpIndex < 0 || cpIndex >= input.size()) {
      return -1;
    }
    String slice = input.getText(Interval.of(cpIndex, cpIndex));
    return slice.isEmpty() ? -1 : slice.codePointAt(0);
  }

  private static boolean isLineBreakCodePoint(int cp) {
    return cp == '\r' || cp == '\n';
  }

  private static @Nullable Token findLastFenceStart(org.antlr.v4.runtime.TokenStream stream) {
    Token found = null;
    for (int i = 0; i < stream.size(); i++) {
      Token t = stream.get(i);
      if (t.getType() == StvnLexer.FENCE_START) {
        found = t;
      }
    }
    return found;
  }

  /**
   * Formats a Rule STR-04 diagnostic core message for a malformed opening fence delimiter token.
   *
   * @param tokenText the raw {@link StvnLexer#MALFORMED_FENCE_OPEN} token text
   * @return the sanitized core message without the {@code STVN Syntax Error: } prefix
   */
  public static String formatMalformedFenceMessage(String tokenText) {
    return formatMalformedFenceMessage(tokenText, null);
  }

  /**
   * Formats a Rule STR-04 diagnostic core message for a malformed opening fence delimiter token
   * and an optional paired closing fence delimiter token.
   *
   * @param tokenText        the raw {@link StvnLexer#MALFORMED_FENCE_OPEN} token text
   * @param closingTokenText the paired {@link StvnLexer#MALFORMED_FENCE_END} token text, or {@code null}
   * @return the sanitized core message without the {@code STVN Syntax Error: } prefix
   */
  public static String formatMalformedFenceMessage(String tokenText, @Nullable String closingTokenText) {
    if (tokenText.startsWith("\"\"\"->[")) {
      return "Rule STR-04 violation: Fenced string delimiter arrow '->' is prohibited";
    }
    if (!tokenText.contains("[")) {
      return "Rule STR-04 violation: Unfenced block strings are prohibited; multi-line strings must use fenced syntax \"\"\"[TAG]";
    }
    int start = tokenText.indexOf('[');
    int end = tokenText.indexOf(']', start >= 0 ? start : 0);
    String tag = (start >= 0 && end > start) ? tokenText.substring(start + 1, end) : "";

    if (tag.isEmpty()) {
      return "Rule STR-04 violation: Fenced string delimiter tag must not be empty";
    }
    if (tag.contains(" ") || tag.contains("\t") || tag.contains("\r") || tag.contains("\n")) {
      return "Rule STR-04 violation: Fenced string delimiter tag must not contain whitespace, got '" + tag + "'";
    }
    int tagCodePoints = tag.codePointCount(0, tag.length());
    if (tagCodePoints > 256) {
      return "Rule STR-04 violation: Fenced string delimiter tag length exceeds maximum of 256 characters, got " + tagCodePoints;
    }
    if (isValidFenceTag(tag) && (tokenText.endsWith("\n") || tokenText.endsWith("\r"))) {
      if (closingTokenText != null && closingTokenText.startsWith("[") && closingTokenText.endsWith("]\"\"\"")) {
        String foundClosingTag = closingTokenText.substring(1, closingTokenText.length() - 4);
        return "Rule STR-04 violation: Unclosed fenced string: expected closing delimiter '[" + tag
            + "]\"\"\"', found mismatched closing tag '[" + foundClosingTag + "]'";
      }
      return "Rule STR-04 violation: Unclosed fenced string: expected closing delimiter '[" + tag + "]\"\"\"'";
    }
    return "Rule STR-04 violation: Fenced string delimiter tag '" + tag
        + "' contains invalid characters; must match positive character class ^[a-zA-Z0-9_-]{1,256}$";
  }

  private static boolean isValidFenceTag(String tag) {
    if (tag.isEmpty() || tag.length() > 256) {
      return false;
    }
    for (int i = 0; i < tag.length(); i++) {
      if (!isFenceTagChar(tag.charAt(i))) {
        return false;
      }
    }
    return true;
  }

  private static String formatMalformedFenceTokenMessage(
      @Nullable TokenStream stream,
      @Nullable Token openTok,
      String tokenText
  ) {
    String closingText = null;
    if (stream != null && openTok != null) {
      int startIdx = openTok.getTokenIndex();
      if (startIdx < 0) {
        for (int k = 0; k < stream.size(); k++) {
          Token cand = stream.get(k);
          if (cand.getStartIndex() == openTok.getStartIndex()
              && cand.getType() == StvnLexer.MALFORMED_FENCE_OPEN) {
            startIdx = k;
            break;
          }
        }
      }
      if (startIdx >= 0) {
        for (int i = startIdx + 1; i < stream.size(); i++) {
          Token t = stream.get(i);
          int type = t.getType();
          if (type == StvnLexer.MALFORMED_FENCE_CONTENT || t.getChannel() != Token.DEFAULT_CHANNEL) {
            continue;
          }
          if (type == StvnLexer.MALFORMED_FENCE_END) {
            closingText = t.getText();
          }
          break;
        }
      }
    }
    return formatMalformedFenceMessage(tokenText, closingText);
  }

  private static String formatUnclosedFenceMessage(Parser parser) {
    String expectedTag = "";
    var stream = parser.getTokenStream();
    for (int i = 0; i < stream.size(); i++) {
      Token t = stream.get(i);
      if (t.getType() == StvnLexer.FENCE_START) {
        String txt = t.getText();
        int open = txt.indexOf('[');
        int close = txt.indexOf(']', open);
        if (open >= 0 && close > open) {
          expectedTag = txt.substring(open + 1, close);
        }
      }
    }

    String fullInput = stream.getText();
    Matcher m = CLOSING_FENCE_PATTERN.matcher(fullInput);
    String foundClosingTag = null;
    while (m.find()) {
      String tag = m.group(1);
      if (!tag.equals(expectedTag)) {
        foundClosingTag = tag;
      }
    }

    if (foundClosingTag != null && !expectedTag.isEmpty()) {
      return "Rule STR-04 violation: Unclosed fenced string: expected closing delimiter '[" + expectedTag
          + "]\"\"\"', found mismatched closing tag '[" + foundClosingTag + "]'";
    }
    if (!expectedTag.isEmpty()) {
      return "Rule STR-04 violation: Unclosed fenced string: expected closing delimiter '[" + expectedTag + "]\"\"\"'";
    }
    return "Rule STR-04 violation: Unclosed fenced string: expected closing delimiter '[TAG]\"\"\"'";
  }

  private static String sanitizeLexerFallback(String rawMsg) {
    if (rawMsg.isEmpty()) {
      return "invalid syntax construct";
    }
    int quoteStart = rawMsg.indexOf('\'');
    int quoteEnd = rawMsg.lastIndexOf('\'');
    if (TOKEN_RECOG_PATTERN.matcher(rawMsg).find() && quoteStart >= 0 && quoteEnd > quoteStart) {
      String inner = stripTrailingNewlines(rawMsg.substring(quoteStart + 1, quoteEnd));
      return "unrecognized lexical character sequence '" + inner + "'";
    }
    return purgeResidualAntlrJargon(rawMsg);
  }

  /**
   * Eliminates any residual ANTLR recognizer phrases from a diagnostic message string.
   *
   * @param message the candidate diagnostic message
   * @return the STE-sanitized diagnostic message containing zero ANTLR generator jargon
   */
  public static String purgeResidualAntlrJargon(String message) {
    String cleaned = message;
    cleaned = TOKEN_RECOG_PATTERN.matcher(cleaned).replaceAll("unrecognized lexical character sequence ");
    cleaned = NO_VIABLE_ALT_PATTERN.matcher(cleaned).replaceAll("invalid syntax construct near ");
    cleaned = MISMATCHED_INPUT_PATTERN.matcher(cleaned).replaceAll("unexpected token ");
    cleaned = EXTRANEOUS_INPUT_PATTERN.matcher(cleaned).replaceAll("unexpected extraneous symbol ");
    cleaned = MISSING_AT_PATTERN.matcher(cleaned).replaceAll("missing required token $1 before ");
    if (cleaned.contains(" expecting {")) {
      int idx = cleaned.indexOf(" expecting {");
      String prefix = cleaned.substring(0, idx).trim();
      String setPart = cleaned.substring(idx + " expecting {".length());
      String[] elements = setPart.split("[,}]");
      if (elements.length > 4) {
        cleaned = prefix + "; expected <valid token>";
      }
    }
    cleaned = cleaned.replace(" expecting ", "; expected ");
    return cleaned;
  }

  private static String stripTrailingNewlines(String inner) {
    String res = inner;
    while (res.endsWith("\\n") || res.endsWith("\\r") || res.endsWith("\n") || res.endsWith("\r")) {
      if (res.endsWith("\\n") || res.endsWith("\\r")) {
        res = res.substring(0, res.length() - 2);
      } else {
        res = res.substring(0, res.length() - 1);
      }
    }
    return res;
  }

  private static boolean isInCollectionLiteral(@Nullable RuleContext ctx) {
    RuleContext cur = ctx;
    while (cur != null) {
      String name = cur.getClass().getSimpleName();
      if ("ListLiteralContext".equals(name)
          || "CollectionValueContext".equals(name)
          || "MapLiteralContext".equals(name)
          || "TupleLiteralContext".equals(name)) {
        return true;
      }
      cur = cur.parent;
    }
    return false;
  }

  private static boolean isProductTypeContext(@Nullable RuleContext ctx) {
    RuleContext cur = ctx;
    while (cur != null) {
      String name = cur.getClass().getSimpleName();
      if ("ProductTypeContext".equals(name) || "TupleTypeContext".equals(name)) {
        return true;
      }
      if (StvnVocabulary.isConstructorMatch(cur.getText(), StvnVocabulary.TYPE_TUPLE)) {
        return true;
      }
      cur = cur.parent;
    }
    return false;
  }

  private static boolean isUnionContext(@Nullable RuleContext ctx) {
    RuleContext cur = ctx;
    while (cur != null) {
      String name = cur.getClass().getSimpleName();
      if ("SumTypeContext".equals(name) && StvnVocabulary.isConstructorMatch(cur.getText(), StvnVocabulary.TYPE_UNION)) {
        return true;
      }
      cur = cur.parent;
    }
    return false;
  }

  private static boolean isEnumDefContext(@Nullable RuleContext ctx) {
    RuleContext cur = ctx;
    while (cur != null) {
      String name = cur.getClass().getSimpleName();
      if ("EnumDefContext".equals(name)
          || StvnVocabulary.isConstructorMatch(cur.getText(), StvnVocabulary.TYPE_ENUM)) {
        return true;
      }
      cur = cur.parent;
    }
    return false;
  }

  private static boolean isSingleArgCollectionKeyword(@Nullable String text) {
    return StvnVocabulary.TYPE_SEQ.equals(text)
        || StvnVocabulary.TYPE_SET.equals(text)
        || StvnVocabulary.TYPE_OPTION.equals(text);
  }

  private static boolean isTwoArgCollectionKeyword(@Nullable String text) {
    return StvnVocabulary.TYPE_MAP.equals(text)
        || StvnVocabulary.TYPE_EITHER.equals(text);
  }

  private static boolean isSingleArgumentCollection(@Nullable RuleContext ctx) {
    RuleContext cur = ctx;
    while (cur != null) {
      String text = cur.getText();
      if (StvnVocabulary.isConstructorMatch(text, StvnVocabulary.TYPE_SEQ)
          || StvnVocabulary.isConstructorMatch(text, StvnVocabulary.TYPE_SET)
          || StvnVocabulary.isConstructorMatch(text, StvnVocabulary.TYPE_OPTION)) {
        return true;
      }
      cur = cur.parent;
    }
    return false;
  }

  private static boolean isTwoArgumentCollection(@Nullable RuleContext ctx) {
    RuleContext cur = ctx;
    while (cur != null) {
      String text = cur.getText();
      if (StvnVocabulary.isConstructorMatch(text, StvnVocabulary.TYPE_MAP)
          || StvnVocabulary.isConstructorMatch(text, StvnVocabulary.TYPE_EITHER)) {
        return true;
      }
      cur = cur.parent;
    }
    return false;
  }

  private static String simplifyExpectedTokenSet(
      IntervalSet tokens,
      Parser parser,
      @Nullable RuleContext ctx
  ) {
    boolean hasAtomic = tokens.contains(StvnParser.ATOM_INT)
        || tokens.contains(StvnParser.ATOM_STRING)
        || tokens.contains(StvnParser.ATOM_BOOLEAN)
        || tokens.contains(StvnParser.ATOM_FLOAT);
    boolean hasCollection = tokens.contains(StvnParser.COLL_SEQ)
        || tokens.contains(StvnParser.COLL_SET)
        || tokens.contains(StvnParser.COLL_MAP);
    boolean hasTypeKw = tokens.contains(StvnParser.TYPE_KEYWORD_BASE);
    boolean hasValueKw = tokens.contains(StvnParser.VALUE_KEYWORD_BASE)
        || tokens.contains(StvnParser.KW_TRUE)
        || tokens.contains(StvnParser.UNION_TAG_PREFIX);

    if (hasAtomic || hasCollection || hasTypeKw) {
      return "<schema type>";
    }
    if (tokens.contains(StvnParser.KW_PACKAGE) || tokens.contains(StvnParser.KW_USE)) {
      return "<definition keyword>";
    }
    if (tokens.contains(StvnParser.LITERAL_INTEGER) && tokens.contains(StvnParser.LITERAL_STRING_SIMPLE)) {
      return "<value>";
    }
    if (hasValueKw && tokens.size() > 5) {
      return "<value keyword>";
    }
    if (tokens.contains(StvnParser.KW_EQUATABLE)
        || tokens.contains(StvnParser.KW_MIN_INCL)
        || tokens.contains(StvnParser.KW_REGEX)) {
      return "<metadata keyword>";
    }

    IntervalSet effectiveTokens = filterTopLevelSectionFollowSet(tokens, ctx != null ? ctx : parser.getContext());

    if (effectiveTokens.size() == 1) {
      return parser.getVocabulary().getDisplayName(effectiveTokens.getMinElement());
    }
    if (effectiveTokens.size() <= 3) {
      return effectiveTokens.toString(parser.getVocabulary());
    }

    var list = effectiveTokens.toList();
    var voc = parser.getVocabulary();
    return "{" + voc.getDisplayName(list.get(0)) + ", "
        + voc.getDisplayName(list.get(1)) + ", "
        + voc.getDisplayName(list.get(2)) + ", ... (" + list.size() + " options)}";
  }

  private static IntervalSet filterTopLevelSectionFollowSet(IntervalSet tokens, @Nullable RuleContext ctx) {
    if (tokens.size() == 5
        && tokens.contains(StvnParser.RBRACE)
        && tokens.contains(StvnParser.KW_META)
        && tokens.contains(StvnParser.KW_DEFS)
        && tokens.contains(StvnParser.KW_TYPE)
        && tokens.contains(StvnParser.KW_BODY)) {
      RuleContext cur = ctx;
      StvnParser.DocumentBodyContext docBody = null;
      boolean inBody = false;
      boolean inType = false;
      boolean inDefs = false;
      boolean inMeta = false;
      while (cur != null) {
        if (cur instanceof StvnParser.BodyEntryContext) {
          inBody = true;
        } else if (cur instanceof StvnParser.TypeEntryContext) {
          inType = true;
        } else if (cur instanceof StvnParser.DefsEntryContext) {
          inDefs = true;
        } else if (cur instanceof StvnParser.MetaEntryContext) {
          inMeta = true;
        } else if (cur instanceof StvnParser.DocumentBodyContext db) {
          docBody = db;
        } else if (cur instanceof StvnParser.StvnDocumentContext stvnDoc && docBody == null) {
          docBody = stvnDoc.documentBody();
        }
        cur = cur.parent;
      }
      if (docBody != null) {
        boolean hasBody = inBody || !docBody.bodyEntry().isEmpty();
        boolean hasType = inType || !docBody.typeEntry().isEmpty();
        boolean hasDefs = inDefs || !docBody.defsEntry().isEmpty();
        boolean hasMeta = inMeta || !docBody.metaEntry().isEmpty();
        IntervalSet filtered = new IntervalSet(tokens);
        if (hasMeta || hasDefs || hasType || hasBody) {
          filtered.remove(StvnParser.KW_META);
        }
        if (hasDefs || hasType || hasBody) {
          filtered.remove(StvnParser.KW_DEFS);
        }
        if (hasType || hasBody) {
          filtered.remove(StvnParser.KW_TYPE);
        }
        if (hasBody) {
          filtered.remove(StvnParser.KW_BODY);
        }
        return filtered;
      }
    }
    return tokens;
  }

  private static String escapeWsAndQuote(@Nullable String s) {
    if (s == null) {
      return "null";
    }
    String escaped = s.replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    return "'" + escaped + "'";
  }

  private static boolean isClauseOrBoundary(@Nullable Token token) {
    if (token == null) {
      return false;
    }
    int type = token.getType();
    return type == StvnLexer.KW_META
        || type == StvnLexer.KW_DEFS
        || type == StvnLexer.KW_TYPE
        || type == StvnLexer.KW_BODY
        || type == StvnLexer.RBRACE
        || type == Token.EOF;
  }

  private static boolean isFirstDefaultChannelToken(@Nullable TokenStream stream, int idx) {
    if (stream == null || idx <= 0) {
      return true;
    }
    return previousDefaultChannelToken(stream, idx) == null;
  }

  private static @Nullable Token previousDefaultChannelToken(
      @Nullable TokenStream stream,
      int idx
  ) {
    if (stream == null || idx <= 0) {
      return null;
    }
    for (int i = idx - 1; i >= 0; i--) {
      Token candidate = stream.get(i);
      if (candidate.getChannel() == Token.DEFAULT_CHANNEL) {
        return candidate;
      }
    }
    return null;
  }

  private static @Nullable Token nextDefaultChannelToken(
      @Nullable TokenStream stream,
      int idx
  ) {
    if (stream == null || idx < 0) {
      return null;
    }
    for (int i = idx + 1; i < stream.size(); i++) {
      Token candidate = stream.get(i);
      if (candidate.getChannel() == Token.DEFAULT_CHANNEL) {
        return candidate;
      }
    }
    return null;
  }

  private static boolean isInsideIncludeStmt(@Nullable RuleContext ctx) {
    for (RuleContext curr = ctx; curr != null; curr = curr.parent) {
      if (curr instanceof StvnParser.IncludeStmtContext) {
        return true;
      }
    }
    return false;
  }

  private static int findBalancedIncludeBraceEnd(TokenStream stream, int openTokenIdx, int fallbackEnd) {
    if (stream instanceof CommonTokenStream cts) {
      cts.fill();
    }
    if (openTokenIdx < 0 || openTokenIdx >= stream.size()) {
      return fallbackEnd;
    }
    Token openTok = stream.get(openTokenIdx);
    if (openTok.getType() != StvnLexer.LBRACE) {
      return fallbackEnd;
    }
    int depth = 1;
    int lastStop = Math.max(fallbackEnd, openTok.getStopIndex() + 1);
    for (int i = openTokenIdx + 1; i < stream.size(); i++) {
      Token t = stream.get(i);
      if (t.getChannel() != Token.DEFAULT_CHANNEL) {
        continue;
      }
      int type = t.getType();
      if (type == Token.EOF || StvnErrorStrategy.isTopLevelKeyword(t)) {
        break;
      }
      if (type == StvnLexer.RBRACK && depth == 1) {
        break;
      }
      lastStop = Math.max(lastStop, t.getStopIndex() + 1);
      if (type == StvnLexer.LBRACE) {
        depth++;
      } else if (type == StvnLexer.RBRACE) {
        depth--;
        if (depth == 0) {
          return lastStop;
        }
      }
    }
    return lastStop;
  }
}
