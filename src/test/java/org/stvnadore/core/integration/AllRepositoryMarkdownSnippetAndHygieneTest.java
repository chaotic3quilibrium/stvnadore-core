package org.stvnadore.core.integration;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.stvnadore.core.StvnCompiler;
import org.stvnadore.core.StvnDiagnostic.DiagnosticSeverity;
import org.stvnadore.core.StvnParserConfig;
import org.stvnadore.core.annotations.StvnBits;
import org.stvnadore.core.annotations.StvnInt;
import org.stvnadore.core.annotations.StvnString;
import org.stvnadore.core.ir.StvnDocument;
import org.stvnadore.core.ir.StvnValue;
import org.stvnadore.core.mapper.StvnMapper;
import org.stvnadore.core.utils.StvnProjectPaths;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Permanent repository-wide Markdown hygiene and {@code ```stvn} snippet-compilation gate
 * across every tracked {@code .md} document in {@code ij_stvnadore_core} (excluding
 * {@code .git/**}, {@code temp/**}, {@code target/**}, and {@code build/**}).
 * <p>
 * Enforces {@code GATE-MD-01} (pure Unix {@code LF}, trailing {@code LF}, zero raw tabs outside
 * closed fenced string bodies, {@code .gitattributes} {@code *.md text eol=lf}, and
 * {@code .editorconfig} {@code [*.md] ij_formatter_enabled = false}), {@code GATE-MD-02}
 * (100% {@code ```stvn} compilation with zero errors and zero unannotated warnings on positive
 * snippets, plus deterministic failure on inline and heading-context negative traps),
 * {@code GATE-MD-03} (Rule {@code STR-04} fenced-string and excised {@code 1.x} vocabulary scan),
 * and {@code GATE-MD-04} (Mermaid quote, HTML-tag, and newline-escape hygiene).
 *
 * @since 2.0.1
 */
@NullMarked
class AllRepositoryMarkdownSnippetAndHygieneTest {

  private static final Path REPO_ROOT = StvnProjectPaths.resolveProjectBasedir();
  private static final Pattern STVN_BLOCK_PATTERN = Pattern.compile("```stvn\\s*\\n(.*?)```", Pattern.DOTALL);
  private static final Pattern FOREIGN_CODE_BLOCK_PATTERN =
      Pattern.compile("```(?!stvn\\b|mermaid\\b)[a-zA-Z0-9_+-]+\\s*\\n(.*?)```", Pattern.DOTALL);
  private static final Pattern MERMAID_BLOCK_PATTERN = Pattern.compile("```mermaid\\s*\\n(.*?)```", Pattern.DOTALL);
  private static final Pattern HEADING_PATTERN = Pattern.compile("(?m)^(#{1,6}\\s+.*)$");
  private static final Pattern NEGATIVE_HEADING_PATTERN =
      Pattern.compile("(?i)\\b(?:TRAP(?:\\s+\\d+)?|Invalid|Anti-Pattern|Negative\\s+Test\\s+Cases)\\b");
  private static final Pattern DEPRECATION_HEADING_PATTERN =
      Pattern.compile("(?i)^#{2,6}\\s+.*\\b(?:Elimination|Deprecation|Excision|Migration)\\b.*$");
  private static final Pattern FILENAME_HINT_PATTERN =
      Pattern.compile("//\\s*(?:[A-Za-z0-9_ ]+:\\s*)?([a-zA-Z0-9_.-]+\\.stvn(?:_[a-z]+)?(?:\\.stvn)?)");
  private static final Pattern NEGATIVE_MARKER_PATTERN =
      Pattern.compile("(?i)(//\\s*FATAL:|//\\s*INVALID:|//\\s*Error\\b|//\\s*Before\\s+Quick-Fix|TRAP\\s+\\d+|FATAL\\s+REJECTION)");
  private static final Pattern REJECTION_CONTEXT_PATTERN = Pattern.compile(
      "(?i)(removed|purged|excised|eliminat|replac(?:es|ed|ing)|prohibited|rejected|legacy|anti-pattern|trap\\s+\\d+"
          + "|NO_COMPOUND_TYPE_KEYWORDS|StvnFencedStringInspection|E025|E026|E034|E037|E038|FENCE_DELIMITER_MISMATCH)"
  );
  private static final Pattern FORBIDDEN_1X_PROSE_PATTERN = Pattern.compile(
      "\\.stvn_(?:f|df|incl|inclf|bin|bf|bdf)\\b"
          + "|\\.stvn_cas(?!\\.stvn)|\\.cas\\.stvn\\b"
          + "|:(?:Uint[0-9]+\\b|Int(?:1|7|8|16|32|64|128)\\b|Float(?:32|64|Exact)\\b"
          + "|StringFixed\\w*|StringNonEmpty\\w*|String[0-9]+\\b"
          + "|SeqNonEmpty\\w*|SetNonEmpty\\w*|MapNonEmpty\\w*|MapInv\\w*"
          + "|DateTime(?:Offset|Zoned|Audited)\\b|Epoch(?:Seconds|Millis|Micros|Nanos)\\b)"
          + "|\\B#unit\\b|\"\"\"->|:org/stvnadore/prelude/(?:Uuid|Sha256|Email)\\b"
          + "|2\\.0\\.0-SNAPSHOT|2\\.0\\.0-PROPOSAL|RFC Proposal|\\b2/62\\b|MCT\\s*§"
          + "|\\b(?:StvnFlattenWorkspaceAction|StvnStringCapacityUtils|DEFAULT_UNBOUNDED_STRING_CAPACITY"
          + "|StvnCanonicalDefinitionsResolver|openSelfDescribingBinary)\\b"
  );
  private static final Pattern CLOSED_FENCED_STRING_PATTERN =
      Pattern.compile("\"\"\"\\[([a-zA-Z0-9_-]{1,256})][ ]*\\n.*?\\[\\1]\"\"\"", Pattern.DOTALL);

  public record UserProfile(
      @StvnString(minSize = 1, maxSize = 64) String username,
      @StvnInt(minIncl = 18, maxIncl = 150) int age,
      @StvnBits(value = 49, unsigned = true) BigInteger accountId,
      Optional<String> bio
  ) {
  }

  private static List<Path> markdownFiles = List.of();

  @TempDir
  static Path sharedTempDir;

  @BeforeAll
  static void discoverMarkdownFiles() throws IOException {
    try (Stream<Path> walk = Files.walk(REPO_ROOT)) {
      markdownFiles = walk
          .filter(Files::isRegularFile)
          .filter(p -> p.getFileName().toString().endsWith(".md"))
          .filter(AllRepositoryMarkdownSnippetAndHygieneTest::isTrackedDocumentationPath)
          .sorted(Comparator.comparing(p -> REPO_ROOT.relativize(p).toString().replace('\\', '/')))
          .toList();
    }
    assertFalse(markdownFiles.isEmpty(), "Expected tracked Markdown files in ij_stvnadore_core");
    assertTrue(markdownFiles.size() >= 12,
        "Expected at least 12 tracked Markdown files in ij_stvnadore_core, found: " + markdownFiles.size());
  }

  private static boolean isTrackedDocumentationPath(Path path) {
    Path rel = REPO_ROOT.relativize(path);
    for (Path part : rel) {
      String seg = part.toString();
      if (seg.equals(".git") || seg.equals("temp") || seg.equals("target") || seg.equals("build")) {
        return false;
      }
    }
    return true;
  }

  @Test
  @DisplayName("GATE-MD-01: Tracked Markdown files, .gitattributes, and .editorconfig enforce LF, EOF newline, zero tabs, and formatter immunity")
  void testLfEolZeroTabsAndEditorConfigProtection() throws IOException {
    Path editorConfig = REPO_ROOT.resolve(".editorconfig");
    assertTrue(Files.exists(editorConfig), "Missing root .editorconfig");
    byte[] ecBytes = Files.readAllBytes(editorConfig);
    assertZeroCrAndTrailingLf(".editorconfig", ecBytes, new ArrayList<>());
    String ecText = new String(ecBytes, StandardCharsets.UTF_8);
    assertTrue(ecText.contains("root = true")
            && ecText.contains("end_of_line = lf")
            && ecText.contains("[*.md]")
            && ecText.contains("ij_formatter_enabled = false"),
        ".editorconfig must enforce end_of_line = lf and disable IntelliJ formatter on [*.md]");

    Path gitAttributes = REPO_ROOT.resolve(".gitattributes");
    assertTrue(Files.exists(gitAttributes), "Missing root .gitattributes");
    byte[] gaBytes = Files.readAllBytes(gitAttributes);
    assertZeroCrAndTrailingLf(".gitattributes", gaBytes, new ArrayList<>());
    String gaText = new String(gaBytes, StandardCharsets.UTF_8);
    assertTrue(gaText.contains("*.md") && gaText.contains("eol=lf") && gaText.contains(".editorconfig"),
        ".gitattributes must enforce '*.md text eol=lf' and '.editorconfig text eol=lf'");

    List<String> violations = new ArrayList<>();
    for (Path md : markdownFiles) {
      byte[] bytes = Files.readAllBytes(md);
      String rel = REPO_ROOT.relativize(md).toString().replace('\\', '/');
      assertZeroCrAndTrailingLf(rel, bytes, violations);

      String textWithoutFencedBodies = CLOSED_FENCED_STRING_PATTERN
          .matcher(new String(bytes, StandardCharsets.UTF_8))
          .replaceAll("");
      if (textWithoutFencedBodies.indexOf('\t') >= 0) {
        violations.add(rel + ": contains raw horizontal tab (0x09) outside closed STR-04 fenced string body");
      }
    }
    assertTrue(violations.isEmpty(), "Markdown EOL/tab hygiene violations:\n" + String.join("\n", violations));
  }

  private static void assertZeroCrAndTrailingLf(String label, byte[] bytes, List<String> violations) {
    for (int i = 0; i < bytes.length; i++) {
      if (bytes[i] == 0x0D) {
        violations.add(label + ": contains 0x0D (CR) byte at offset " + i);
        break;
      }
    }
    if (bytes.length > 0 && bytes[bytes.length - 1] != 0x0A) {
      violations.add(label + ": missing trailing LF (0x0A) newline at EOF");
    }
    assertTrue(violations.isEmpty() || !label.startsWith("."),
        () -> "Config file EOL hygiene violation: " + String.join(", ", violations));
  }

  @Test
  @DisplayName("GATE-MD-02: Every fenced ```stvn block across all core Markdown files compiles with 0 errors and 0 unannotated warnings (or fails if negative)")
  void testAllMarkdownStvnSnippetsCompileDeterministically() throws IOException {
    List<String> failures = new ArrayList<>();
    int positiveCount = 0;
    int negativeCount = 0;

    for (Path md : markdownFiles) {
      String rel = REPO_ROOT.relativize(md).toString().replace('\\', '/');
      Path fileSandbox = sharedTempDir.resolve(rel.replace('/', '_').replace('.', '_'));
      Files.createDirectories(fileSandbox.resolve("types"));
      stageStandardMockIncludes(fileSandbox);

      String content = Files.readString(md, StandardCharsets.UTF_8);
      Matcher m = STVN_BLOCK_PATTERN.matcher(content);
      int idx = 0;
      while (m.find()) {
        String raw = m.group(1);
        String prefix = content.substring(0, m.start());
        int startLine = (int) prefix.lines().count() + 1;
        String trimmed = raw.trim();
        boolean isRoot = isRootEnclosedDocument(trimmed);
        boolean isNegative = isNegativeSnippet(prefix, trimmed);
        boolean allowW003 = trimmed.contains("// EXPECTED_W003");

        String virtualFile = resolveVirtualFilename(trimmed, isRoot, idx);
        if (!isNegative && isRoot && (virtualFile.endsWith(".stvn_d") || virtualFile.endsWith(".stvn_di"))) {
          Path staged = fileSandbox.resolve(virtualFile);
          Path parent = staged.getParent();
          if (parent != null) {
            Files.createDirectories(parent);
          }
          Files.writeString(staged, raw, StandardCharsets.UTF_8);
        }

        String toCompile = wrapFragmentIfNeeded(trimmed, isRoot, isNegative, idx);
        String effectiveFile = (!isNegative && !isRoot) ? wrappedFilename(trimmed, idx) : virtualFile;
        boolean isSystem = effectiveFile.contains(".stvn_core.")
            || effectiveFile.contains(".stvn_ir.")
            || effectiveFile.contains(".stvn_cas.")
            || effectiveFile.contains(".stvn_repo.")
            || toCompile.contains("#domain \"stvn_cas\"");
        StvnParserConfig cfg = isSystem ? StvnParserConfig.SYSTEM_STRICT : StvnParserConfig.STRICT;
        var result = StvnCompiler.compileToResult(toCompile, fileSandbox.resolve(effectiveFile).toString(), cfg);

        if (isNegative) {
          negativeCount++;
          if (result.isSuccess() && !result.hasErrors()) {
            failures.add(rel + ":" + startLine + " (block #" + idx + ") negative snippet compiled unexpectedly");
          }
        } else {
          positiveCount++;
          boolean hasUnexpectedWarning = result.diagnostics().stream()
              .anyMatch(d -> d.severity() == DiagnosticSeverity.WARNING
                  && !(allowW003 && ("W003".equals(d.canonicalCode().orElse(""))
                      || "WARN_REDUNDANT_METADATA_FACET".equals(d.errorCode().orElse("")))));
          if (!result.isSuccess() || result.hasErrors() || hasUnexpectedWarning) {
            failures.add(rel + ":" + startLine + " (block #" + idx + ", " + effectiveFile + ") -> " + result.diagnostics());
          }
        }
        idx++;
      }
    }

    assertTrue(positiveCount > 0, "Expected positive ```stvn snippets across core Markdown files");
    assertTrue(negativeCount > 0, "Expected negative ```stvn trap snippets across core Markdown files");
    assertTrue(failures.isEmpty(), "Markdown STVN snippet compilation failures:\n" + String.join("\n", failures));
  }

  @Test
  @DisplayName("GATE-MD-03 & GATE-MD-04: Prose and Mermaid blocks contain zero excised 1.x vocabulary, unfenced triple quotes, or HTML/newline Mermaid hazards")
  void testProseVocabularyAndMermaidHygiene() throws IOException {
    List<String> violations = new ArrayList<>();
    for (Path md : markdownFiles) {
      String rel = REPO_ROOT.relativize(md).toString().replace('\\', '/');
      String content = Files.readString(md, StandardCharsets.UTF_8);

      // Strip negative ```stvn blocks (preserving exact line numbers) before positive prose scanning
      String positiveOnly = stripNegativeStvnBlocksPreservingLines(content);
      scanForForbidden1xTokens(rel, positiveOnly, violations);

      // Strip non-STVN foreign language blocks (e.g., Java 21 text blocks) before Rule STR-04 triple-quote scan
      String stvnAndProseOnly = replaceMatchesWithBlankLines(positiveOnly, FOREIGN_CODE_BLOCK_PATTERN);
      scanForUnfencedTripleQuotes(rel, stvnAndProseOnly, violations);

      Matcher mm = MERMAID_BLOCK_PATTERN.matcher(content);
      while (mm.find()) {
        int startLine = (int) content.substring(0, mm.start()).lines().count() + 1;
        String mermaid = mm.group(1);
        if (mermaid.contains("<br") || mermaid.contains("<i>") || mermaid.contains("\\\"") || mermaid.contains("\\n")) {
          violations.add(rel + ":" + startLine + " Mermaid block contains forbidden <br>, <i>, \\\", or \\n escape");
        }
      }
    }
    assertTrue(violations.isEmpty(), "Markdown prose/Mermaid hygiene violations:\n" + String.join("\n", violations));
  }

  @Test
  @DisplayName("README Quick Start UserProfile record marshalling matches StvnMapper and StvnCompiler.toCanonicalString 1:1")
  void testReadmeQuickStartRecordMarshallingParity() throws IOException {
    String readme = Files.readString(REPO_ROOT.resolve("README.md"), StandardCharsets.UTF_8);
    Matcher m = STVN_BLOCK_PATTERN.matcher(readme);
    String expectedCanonicalLine = "";
    while (m.find()) {
      String block = m.group(1).trim();
      if (block.startsWith("// user_profile.identity.stvn")) {
        String[] lines = block.split("\n");
        expectedCanonicalLine = lines[lines.length - 1].trim();
        break;
      }
    }
    assertFalse(expectedCanonicalLine.isEmpty(), "Expected user_profile.identity.stvn canonical output block in README.md");

    var schemaDoc = StvnCompiler.compile("""
        {
          :meta {
            #name "user_profile"
            #domain "identity"
            #kind #BODY
          }
          :defs {
            :Username { #minSize 1 #maxSize 64 } :String
            :Age { #minIncl 18 #maxExcl 151 } :Int
            :AccountId { #unsigned #size 49 } :Int
            :UserProfile :Tuple( :Username :Age :AccountId :Option( :String ) )
          }
          :type :UserProfile
          :body ( "placeholder" 18 0 #None )
        }
        """, "user_profile.identity.stvn").orElseThrow();
    var schema = schemaDoc.requireRootType();

    var profile = new UserProfile(
        "stvn_engineer",
        28,
        BigInteger.valueOf(500_000_000_000L),
        Optional.of("Zero-copy zero-null VOP specialist")
    );

    StvnValue stvnValue = StvnMapper.toValue(profile, schema).orElseThrow();
    var outputDoc = new StvnDocument(
        schemaDoc.meta(),
        schemaDoc.defs(),
        Optional.of(schema),
        Optional.of(stvnValue),
        schemaDoc.hasDefsSection(),
        schemaDoc.hasIncludes()
    );
    String canonicalStvn = StvnCompiler.toCanonicalString(outputDoc);
    assertEquals(expectedCanonicalLine, canonicalStvn,
        "README.md Expected STVN String Output Format must match StvnCompiler.toCanonicalString 1:1");

    StvnDocument parsedDoc = StvnCompiler.compile(canonicalStvn, "user_profile.identity.stvn").orElseThrow();
    UserProfile restored = StvnMapper.fromValue(parsedDoc.requirePayload(), UserProfile.class, schema).orElseThrow();
    assertEquals(profile, restored);
  }

  private static boolean isRootEnclosedDocument(String trimmed) {
    int idx = 0;
    int len = trimmed.length();
    while (idx < len) {
      while (idx < len && Character.isWhitespace(trimmed.charAt(idx))) {
        idx++;
      }
      if (idx + 1 < len && trimmed.charAt(idx) == '/' && trimmed.charAt(idx + 1) == '/') {
        int nl = trimmed.indexOf('\n', idx);
        if (nl < 0) {
          return false;
        }
        idx = nl + 1;
      } else {
        break;
      }
    }
    return idx < len && trimmed.charAt(idx) == '{' && trimmed.endsWith("}");
  }

  private static boolean isNegativeSnippet(String markdownPrefix, String trimmedBlock) {
    if (NEGATIVE_MARKER_PATTERN.matcher(trimmedBlock).find()) {
      return true;
    }
    Matcher hm = HEADING_PATTERN.matcher(markdownPrefix);
    String lastHeading = "";
    int lastHeadingEnd = 0;
    while (hm.find()) {
      lastHeading = hm.group(1);
      lastHeadingEnd = hm.end();
    }
    if (!lastHeading.isEmpty() && NEGATIVE_HEADING_PATTERN.matcher(lastHeading).find()) {
      String sinceHeading = markdownPrefix.substring(lastHeadingEnd);
      boolean firstStvnUnderHeading = !sinceHeading.contains("```stvn");
      if (firstStvnUnderHeading && !trimmedBlock.contains("// VALID:")) {
        return true;
      }
    }
    return false;
  }

  private static String stripNegativeStvnBlocksPreservingLines(String content) {
    StringBuilder sb = new StringBuilder(content.length());
    Matcher m = STVN_BLOCK_PATTERN.matcher(content);
    int cursor = 0;
    while (m.find()) {
      sb.append(content, cursor, m.start());
      String prefix = content.substring(0, m.start());
      String trimmed = m.group(1).trim();
      if (isNegativeSnippet(prefix, trimmed)) {
        appendLineBreaksOnly(sb, m.group(0));
      } else {
        sb.append(m.group(0));
      }
      cursor = m.end();
    }
    sb.append(content, cursor, content.length());
    return sb.toString();
  }

  private static String replaceMatchesWithBlankLines(String content, Pattern pattern) {
    StringBuilder sb = new StringBuilder(content.length());
    Matcher m = pattern.matcher(content);
    int cursor = 0;
    while (m.find()) {
      sb.append(content, cursor, m.start());
      appendLineBreaksOnly(sb, m.group(0));
      cursor = m.end();
    }
    sb.append(content, cursor, content.length());
    return sb.toString();
  }

  private static void appendLineBreaksOnly(StringBuilder sb, String segment) {
    for (int i = 0; i < segment.length(); i++) {
      if (segment.charAt(i) == '\n') {
        sb.append('\n');
      }
    }
  }

  private static void scanForForbidden1xTokens(String rel, String positiveOnly, List<String> violations) {
    String[] lines = positiveOnly.split("\n", -1);
    boolean inDeprecationAppendix = false;
    boolean inDeprecationSubheading = false;
    for (int i = 0; i < lines.length; i++) {
      String line = lines[i];
      if (line.startsWith("## Appendix C:") || line.startsWith("## Appendix D:")) {
        inDeprecationAppendix = true;
      } else if (line.startsWith("## Appendix E:")) {
        inDeprecationAppendix = false;
      }
      if (line.startsWith("#")) {
        inDeprecationSubheading = DEPRECATION_HEADING_PATTERN.matcher(line).matches();
      }
      if (inDeprecationAppendix || inDeprecationSubheading || REJECTION_CONTEXT_PATTERN.matcher(line).find()) {
        continue;
      }
      Matcher fm = FORBIDDEN_1X_PROSE_PATTERN.matcher(line);
      if (fm.find()) {
        violations.add(rel + ":" + (i + 1) + " forbidden 1.x/drift token '" + fm.group() + "': " + line.trim());
      }
    }
  }

  private static void scanForUnfencedTripleQuotes(String rel, String stvnAndProseOnly, List<String> violations) {
    String[] lines = stvnAndProseOnly.split("\n", -1);
    boolean inDeprecationAppendix = false;
    boolean inDeprecationSubheading = false;
    for (int i = 0; i < lines.length; i++) {
      String line = lines[i];
      if (line.startsWith("## Appendix C:") || line.startsWith("## Appendix D:")) {
        inDeprecationAppendix = true;
      } else if (line.startsWith("## Appendix E:")) {
        inDeprecationAppendix = false;
      }
      if (line.startsWith("#")) {
        inDeprecationSubheading = DEPRECATION_HEADING_PATTERN.matcher(line).matches();
      }
      if (inDeprecationAppendix || inDeprecationSubheading || REJECTION_CONTEXT_PATTERN.matcher(line).find()) {
        continue;
      }
      int tq = 0;
      while ((tq = line.indexOf("\"\"\"", tq)) != -1) {
        boolean validOpen = (tq + 3 < line.length()) && line.charAt(tq + 3) == '[';
        boolean validClose = (tq > 0) && line.charAt(tq - 1) == ']';
        if (!validOpen && !validClose) {
          violations.add(rel + ":" + (i + 1) + " unfenced triple-quote token: " + line.trim());
          break;
        }
        tq += 3;
      }
    }
  }

  private static void stageStandardMockIncludes(Path dir) throws IOException {
    Files.writeString(dir.resolve("types/network.types.stvn_di"),
        "{\n  :meta { #name \"network\" #domain \"types\" #kind #DEFS_INCLUDE }\n  :defs {\n"
            + "    :org/example/Endpoint :String\n    :org/example/TimeoutSec { #unsigned #size 8 } :Int\n"
            + "    #org/example/TIMEOUT :org/example/TimeoutSec 30\n  }\n}",
        StandardCharsets.UTF_8);
    Files.writeString(dir.resolve("shared_models.shared.stvn_di"),
        "{\n  :meta { #name \"shared_models\" #domain \"shared\" #kind #DEFS_INCLUDE }\n  :defs {\n"
            + "    :HostName :String\n    :Port { #unsigned #size 16 } :Int\n  }\n}",
        StandardCharsets.UTF_8);
    Files.writeString(dir.resolve("networking.net.stvn_di"),
        "{\n  :meta { #name \"networking\" #domain \"net\" #kind #DEFS_INCLUDE }\n  :defs {\n"
            + "    :net/http/Status :Int\n  }\n}",
        StandardCharsets.UTF_8);
  }

  private static String resolveVirtualFilename(String trimmed, boolean isRoot, int idx) {
    Matcher fn = FILENAME_HINT_PATTERN.matcher(trimmed);
    if (fn.find()) {
      return fn.group(1);
    }
    String domainStem = (!isRoot || trimmed.contains("#domain")) ? ".spec" : "";
    if (trimmed.contains("#kind #DEFS_INCLUDE")) {
      return "snippet_" + idx + domainStem + ".stvn_di";
    }
    if (trimmed.contains("#kind #DEFS")) {
      return "snippet_" + idx + domainStem + ".stvn_d";
    }
    if (trimmed.contains("#kind #BODY_INCLUDE")) {
      return "snippet_" + idx + domainStem + ".stvn_i";
    }
    if (trimmed.contains("#kind #BODY")) {
      return "snippet_" + idx + domainStem + ".stvn";
    }
    return "snippet_" + idx + ".stvn";
  }

  private static String wrapFragmentIfNeeded(String trimmed, boolean isRoot, boolean isNegative, int idx) {
    if (isNegative || isRoot) {
      return trimmed;
    }
    if ((trimmed.contains(":type") && trimmed.contains(":body"))
        || (trimmed.contains(":defs") && (trimmed.contains(":type") || trimmed.contains(":body")))) {
      return "{\n" + trimmed + "\n}";
    }
    if (trimmed.startsWith(":defs")) {
      return "{\n  :meta { #name \"snippet_" + idx + "\" #domain \"spec\" #kind #DEFS_INCLUDE }\n" + trimmed + "\n}";
    }
    return "{\n  :meta { #name \"snippet_" + idx + "\" #domain \"spec\" #kind #DEFS }\n  :defs {\n    "
        + trimmed + "\n  }\n}";
  }

  private static String wrappedFilename(String trimmed, int idx) {
    if ((trimmed.contains(":type") && trimmed.contains(":body"))
        || (trimmed.contains(":defs") && (trimmed.contains(":type") || trimmed.contains(":body")))) {
      return "snippet_" + idx + ".stvn";
    }
    if (trimmed.startsWith(":defs")) {
      return "snippet_" + idx + ".spec.stvn_di";
    }
    return "snippet_" + idx + ".spec.stvn_d";
  }
}
