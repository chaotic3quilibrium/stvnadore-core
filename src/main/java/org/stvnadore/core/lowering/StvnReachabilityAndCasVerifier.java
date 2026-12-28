package org.stvnadore.core.lowering;

import org.jspecify.annotations.NullMarked;
import org.stvnadore.core.StvnVocabulary;
import org.stvnadore.core.ir.StvnDefsCatalog;
import org.stvnadore.core.ir.StvnDocument;
import org.stvnadore.core.ir.StvnDocumentKind;
import org.stvnadore.core.ir.StvnDocumentMeta;
import org.stvnadore.core.ir.StvnSchema;
import org.stvnadore.core.ir.StvnValue;
import org.stvnadore.core.validation.DiagnosticBag;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/**
 * Pass 4 stateless reachability, alias-desugaring, and Content-Addressable Storage (CAS)
 * canonicalizer for the STVN 2.0.0 4-pass lowering pipeline.
 * <p>
 * Computes the Appendix G transitive reachability closure over lowered {@link StvnDocument}
 * and {@link StvnValue} IR trees, verifies that all nominal schema references are desugared
 * to canonical FQNIs, orders {@link StvnDefsCatalog} entries in deterministic topological
 * depth-first post-order, and enforces {@code E029} ({@code DEAD_CODE_CANONICAL_FAIL})
 * when strict canonical dead-code rejection is requested.
 *
 * @since 2.0.0
 */
@NullMarked
public final class StvnReachabilityAndCasVerifier {

  private static final String PRELUDE_TYPE_PREFIX = StvnVocabulary.SIGIL_TYPIC + "org/stvnadore/prelude/";
  private static final String PRELUDE_CONST_PREFIX = StvnVocabulary.SIGIL_VALUE + "org/stvnadore/prelude/";
  private static final String REPO_API_TYPE_PREFIX = StvnVocabulary.REPO_API_V1_PACKAGE + "/";
  private static final String REPO_API_CONST_PREFIX = StvnVocabulary.CONST_PREFIX_REPO_API_V1;

  private StvnReachabilityAndCasVerifier() {
    // Non-instantiable stateless pass
  }

  /**
   * Executes Pass 4 structural verification and deterministic topological DFS post-order
   * catalog ordering during standard document compilation.
   * <p>
   * Reachable nominal types seeded from {@code rootType} and {@code payload} are ordered first
   * in topological DFS post-order, followed by any remaining declared definitions in DFS post-order
   * so downstream inspection via {@link StvnDefsCatalog#findType(String)} retains full unit visibility.
   *
   * @param document      the lowered IR document produced by Passes 2 and 3
   * @param diagnosticBag the diagnostic accumulator
   * @return a verified {@link StvnDocument} with topologically ordered definitions
   */
  public static StvnDocument verifyAndOrder(
      StvnDocument document,
      DiagnosticBag diagnosticBag
  ) {
    Objects.requireNonNull(document, "document must not be null");
    Objects.requireNonNull(diagnosticBag, "diagnosticBag must not be null");

    StvnDefsCatalog srcCatalog = document.defs();
    if (srcCatalog.nominalTypes().isEmpty() && srcCatalog.constants().isEmpty()) {
      return document;
    }

    boolean preserveRepoApiDefs = isRepoApiSystemDocument(document);
    Map<String, StvnSchema> orderedTypes = new LinkedHashMap<>();
    Set<String> activeStack = new HashSet<>();

    if (document.rootType().isPresent()) {
      collectReachableTypesPostOrder(
          document.rootType().get(),
          srcCatalog,
          orderedTypes,
          activeStack,
          preserveRepoApiDefs
      );
    }
    if (document.payload().isPresent()) {
      collectReachableFromValue(
          document.payload().get(),
          srcCatalog,
          orderedTypes,
          activeStack,
          preserveRepoApiDefs
      );
    }

    // Preserve remaining declared unit definitions in deterministic DFS post-order for non-canonical inspection
    for (var entry : srcCatalog.nominalTypes().entrySet()) {
      String fqni = entry.getKey();
      if (!orderedTypes.containsKey(fqni)) {
        visitCatalogTypePostOrder(
            fqni,
            entry.getValue(),
            srcCatalog,
            orderedTypes,
            activeStack,
            preserveRepoApiDefs
        );
      }
    }

    StvnDefsCatalog orderedCatalog = new StvnDefsCatalog(orderedTypes, srcCatalog.constants());
    return new StvnDocument(
        document.meta(),
        orderedCatalog,
        document.rootType(),
        document.payload(),
        document.hasDefsSection(),
        document.hasIncludes()
    );
  }

  /**
   * Executes Appendix G canonical reachability pruning, implicit system-schema exclusion, topological
   * DFS post-order ordering, and optional {@code E029} ({@code DEAD_CODE_CANONICAL_FAIL}) enforcement.
   *
   * @param document       the lowered IR document to canonicalize
   * @param failOnDeadCode {@code true} to emit {@code E029} when unreachable definitions exist in {@code document.defs()}
   * @param diagnosticBag  the diagnostic accumulator
   * @return a canonicalized {@link StvnDocument} ready for bijective CAS serialization and SHA-256 hashing
   */
  public static StvnDocument verifyAndPruneCanonical(
      StvnDocument document,
      boolean failOnDeadCode,
      DiagnosticBag diagnosticBag
  ) {
    return verifyAndPruneCanonical(document, failOnDeadCode, Map.of(), diagnosticBag);
  }

  /**
   * Executes Appendix G canonical reachability pruning, implicit system-schema exclusion, topological
   * DFS post-order ordering, and optional {@code E029} ({@code DEAD_CODE_CANONICAL_FAIL}) enforcement
   * with exact source coordinate spans for unreachable definitions.
   *
   * @param document        the lowered IR document to canonicalize
   * @param failOnDeadCode  {@code true} to emit {@code E029} when unreachable definitions exist in {@code document.defs()}
   * @param definitionSpans source coordinate spans indexed by canonical FQNI for {@code E029} pinning
   * @param diagnosticBag   the diagnostic accumulator
   * @return a canonicalized {@link StvnDocument} ready for bijective CAS serialization and SHA-256 hashing
   */
  public static StvnDocument verifyAndPruneCanonical(
      StvnDocument document,
      boolean failOnDeadCode,
      Map<String, StvnPayloadLowerer.Span> definitionSpans,
      DiagnosticBag diagnosticBag
  ) {
    Objects.requireNonNull(document, "document must not be null");
    Objects.requireNonNull(definitionSpans, "definitionSpans must not be null");
    Objects.requireNonNull(diagnosticBag, "diagnosticBag must not be null");

    StvnDefsCatalog srcCatalog = document.defs();
    boolean preserveRepoApiDefs = isRepoApiSystemDocument(document);
    boolean isDefsOnlyDoc = document.meta()
        .flatMap(StvnDocumentMeta::kind)
        .map(k -> k == StvnDocumentKind.DEFS || k == StvnDocumentKind.DEFS_INCLUDE)
        .orElseGet(() -> document.rootType().isEmpty() && document.payload().isEmpty());

    Map<String, StvnSchema> reachableTypes = new LinkedHashMap<>();
    Set<String> activeStack = new HashSet<>();

    if (isDefsOnlyDoc) {
      for (var entry : srcCatalog.nominalTypes().entrySet()) {
        if (!isExcludedBundledSystemType(entry.getKey(), preserveRepoApiDefs)) {
          visitCatalogTypePostOrder(
              entry.getKey(),
              entry.getValue(),
              srcCatalog,
              reachableTypes,
              activeStack,
              preserveRepoApiDefs
          );
        }
      }
      for (var constEntry : srcCatalog.constants().values()) {
        collectReachableTypesPostOrder(
            constEntry.schema(),
            srcCatalog,
            reachableTypes,
            activeStack,
            preserveRepoApiDefs
        );
        collectReachableFromValue(
            constEntry.value(),
            srcCatalog,
            reachableTypes,
            activeStack,
            preserveRepoApiDefs
        );
      }
      Map<String, StvnSchema> sortedDefsTypes = topologicalSortLexicographical(reachableTypes);
      StvnDefsCatalog defsOut = new StvnDefsCatalog(
          sortedDefsTypes,
          filterNonExcludedConstants(srcCatalog.constants(), preserveRepoApiDefs)
      );
      return new StvnDocument(
          document.meta(),
          defsOut,
          document.rootType(),
          document.payload(),
          !defsOut.nominalTypes().isEmpty() || !defsOut.constants().isEmpty(),
          false
      );
    }

    if (document.rootType().isPresent()) {
      collectReachableTypesPostOrder(
          document.rootType().get(),
          srcCatalog,
          reachableTypes,
          activeStack,
          preserveRepoApiDefs
      );
    }
    if (document.payload().isPresent()) {
      collectReachableFromValue(
          document.payload().get(),
          srcCatalog,
          reachableTypes,
          activeStack,
          preserveRepoApiDefs
      );
    }

    if (failOnDeadCode) {
      Set<String> deadSymbols = new LinkedHashSet<>();
      for (String declaredType : srcCatalog.nominalTypes().keySet()) {
        if (!isExcludedBundledSystemType(declaredType, preserveRepoApiDefs)
            && !reachableTypes.containsKey(declaredType)) {
          deadSymbols.add(declaredType);
        }
      }
      for (String declaredConst : srcCatalog.constants().keySet()) {
        if (!isExcludedBundledSystemConstant(declaredConst, preserveRepoApiDefs)) {
          deadSymbols.add(declaredConst);
        }
      }
      for (String dead : deadSymbols) {
        StvnPayloadLowerer.Span span = definitionSpans.get(dead);
        int start = span != null ? span.start() : 0;
        int end = span != null ? span.end() : 1;
        int line = span != null ? span.line() : 1;
        int col = span != null ? span.column() : 0;
        diagnosticBag.addError(
            "Unreachable definition '" + dead + "' is prohibited in canonical STVN output",
            start, end, line, col, null,
            DiagnosticBag.ERR_DEAD_CODE_CANONICAL_FAIL
        );
      }
    }

    // Constants are inlined during Passes 2 & 3; canonical payload projection emits only reachable nominal types
    Map<String, StvnSchema> sortedReachableTypes = topologicalSortLexicographical(reachableTypes);
    StvnDefsCatalog prunedCatalog = new StvnDefsCatalog(sortedReachableTypes, Map.of());
    return new StvnDocument(
        document.meta(),
        prunedCatalog,
        document.rootType(),
        document.payload(),
        !sortedReachableTypes.isEmpty(),
        false
    );
  }

  /**
   * Synthesizes a self-contained canonical {@link StvnDocument} from a standalone {@link StvnValue}
   * by extracting all reachable non-system nominal {@link StvnSchema} definitions in topological
   * DFS post-order with lexicographical tie-breaking across independent components.
   *
   * @param value the standalone lowered IR value
   * @return a canonical {@link StvnDocument} enclosing the reachable definitions, root schema, and value
   */
  public static StvnDocument synthesizeDocumentFromValue(StvnValue value) {
    Objects.requireNonNull(value, "value must not be null");
    Map<String, StvnSchema> reachableTypes = new LinkedHashMap<>();
    Set<String> activeStack = new HashSet<>();
    StvnDefsCatalog emptyCat = StvnDefsCatalog.EMPTY;

    collectReachableTypesPostOrder(value.schema(), emptyCat, reachableTypes, activeStack, false);
    collectReachableFromValue(value, emptyCat, reachableTypes, activeStack, false);

    Map<String, StvnSchema> sortedTypes = topologicalSortLexicographical(reachableTypes);
    StvnDefsCatalog catalog = new StvnDefsCatalog(sortedTypes, Map.of());
    return new StvnDocument(
        Optional.empty(),
        catalog,
        Optional.of(value.schema()),
        Optional.of(value),
        !sortedTypes.isEmpty(),
        false
    );
  }

  /**
   * Orders a map of nominal {@link StvnSchema} definitions in topological dependency order
   * (dependencies preceding dependents) with deterministic lexicographical tie-breaking across
   * independent DAG components.
   *
   * @param types the map of nominal FQNIs to lowered schemas
   * @return a new {@link LinkedHashMap} ordered topologically and lexicographically
   */
  public static Map<String, StvnSchema> topologicalSortLexicographical(Map<String, StvnSchema> types) {
    if (types.size() <= 1) {
      return new LinkedHashMap<>(types);
    }
    List<String> sortedKeys = new ArrayList<>(types.keySet());
    Collections.sort(sortedKeys);

    Map<String, List<String>> depsMap = new LinkedHashMap<>();
    for (String key : sortedKeys) {
      Set<String> rawDeps = new LinkedHashSet<>();
      collectDirectNominalDeps(types.get(key), rawDeps);
      rawDeps.remove(key);
      List<String> sortedDeps = new ArrayList<>();
      for (String d : rawDeps) {
        if (types.containsKey(d)) {
          sortedDeps.add(d);
        }
      }
      Collections.sort(sortedDeps);
      depsMap.put(key, sortedDeps);
    }

    Map<String, StvnSchema> ordered = new LinkedHashMap<>();
    Set<String> visited = new HashSet<>();
    Set<String> visiting = new HashSet<>();
    for (String key : sortedKeys) {
      if (!visited.contains(key)) {
        dfsLexicographical(key, types, depsMap, visited, visiting, ordered);
      }
    }
    return ordered;
  }

  private static void dfsLexicographical(
      String key,
      Map<String, StvnSchema> types,
      Map<String, List<String>> depsMap,
      Set<String> visited,
      Set<String> visiting,
      Map<String, StvnSchema> orderedOut
  ) {
    if (visited.contains(key) || visiting.contains(key)) {
      return;
    }
    visiting.add(key);
    for (String dep : depsMap.getOrDefault(key, List.of())) {
      if (!visited.contains(dep)) {
        dfsLexicographical(dep, types, depsMap, visited, visiting, orderedOut);
      }
    }
    visiting.remove(key);
    visited.add(key);
    StvnSchema s = types.get(key);
    if (s != null) {
      orderedOut.put(key, s);
    }
  }

  private static void collectDirectNominalDeps(StvnSchema schema, Set<String> depsOut) {
    switch (schema) {
      case StvnSchema.EnumSubsetSchema sub -> {
        sub.parentEnum().aliasName().ifPresent(depsOut::add);
        sub.rootEnum().aliasName().ifPresent(depsOut::add);
      }
      case StvnSchema.TupleSchema tup -> {
        for (StvnSchema child : tup.fieldSchemas()) {
          collectChildRefOrTraverse(child, depsOut);
        }
      }
      case StvnSchema.OptionSchema opt -> collectChildRefOrTraverse(opt.valueSchema(), depsOut);
      case StvnSchema.EitherSchema eith -> {
        collectChildRefOrTraverse(eith.leftSchema(), depsOut);
        collectChildRefOrTraverse(eith.rightSchema(), depsOut);
      }
      case StvnSchema.UnionSchema un -> {
        for (StvnSchema branch : un.branchSchemas()) {
          collectChildRefOrTraverse(branch, depsOut);
        }
      }
      case StvnSchema.SeqSchema seq -> collectChildRefOrTraverse(seq.elementSchema(), depsOut);
      case StvnSchema.SetSchema set -> collectChildRefOrTraverse(set.elementSchema(), depsOut);
      case StvnSchema.MapSchema map -> {
        collectChildRefOrTraverse(map.keySchema(), depsOut);
        collectChildRefOrTraverse(map.valueSchema(), depsOut);
      }
      case StvnSchema.PoisonedSchema ps -> ps.bestEffortFallback()
          .ifPresent(fb -> collectChildRefOrTraverse(fb, depsOut));
      default -> {
        // Leaf schema
      }
    }
  }

  private static void collectChildRefOrTraverse(StvnSchema child, Set<String> depsOut) {
    if (child instanceof StvnSchema.PoisonedSchema p) {
      p.aliasName().ifPresent(depsOut::add);
      p.bestEffortFallback().ifPresent(fb -> collectChildRefOrTraverse(fb, depsOut));
      return;
    }
    if (child.aliasName().isPresent()) {
      depsOut.add(child.aliasName().get());
    } else {
      collectDirectNominalDeps(child, depsOut);
    }
  }

  private static boolean isRepoApiSystemDocument(StvnDocument document) {
    return document.meta()
        .flatMap(StvnDocumentMeta::domain)
        .filter(StvnVocabulary.DOMAIN_STVN_REPO::equals)
        .isPresent();
  }

  private static boolean isExcludedBundledSystemType(String fqni, boolean preserveRepoApiDefs) {
    if (fqni.startsWith(PRELUDE_TYPE_PREFIX)) {
      return true;
    }
    return !preserveRepoApiDefs && fqni.startsWith(REPO_API_TYPE_PREFIX);
  }

  private static boolean isExcludedBundledSystemConstant(String fqni, boolean preserveRepoApiDefs) {
    if (fqni.startsWith(PRELUDE_CONST_PREFIX)) {
      return true;
    }
    return !preserveRepoApiDefs && fqni.startsWith(REPO_API_CONST_PREFIX);
  }

  private static Map<String, StvnDefsCatalog.StvnConstant> filterNonExcludedConstants(
      Map<String, StvnDefsCatalog.StvnConstant> constants,
      boolean preserveRepoApiDefs
  ) {
    Map<String, StvnDefsCatalog.StvnConstant> sorted = new TreeMap<>();
    for (var entry : constants.entrySet()) {
      if (!isExcludedBundledSystemConstant(entry.getKey(), preserveRepoApiDefs)) {
        sorted.put(entry.getKey(), entry.getValue());
      }
    }
    return new LinkedHashMap<>(sorted);
  }

  private static void collectReachableFromValue(
      StvnValue value,
      StvnDefsCatalog catalog,
      Map<String, StvnSchema> orderedOut,
      Set<String> activeStack,
      boolean preserveRepoApiDefs
  ) {
    collectReachableTypesPostOrder(value.schema(), catalog, orderedOut, activeStack, preserveRepoApiDefs);
    switch (value) {
      case StvnValue.StvnTuple tup -> {
        for (StvnValue child : tup.elements()) {
          collectReachableFromValue(child, catalog, orderedOut, activeStack, preserveRepoApiDefs);
        }
      }
      case StvnValue.StvnOption opt -> opt.value()
          .ifPresent(inner -> collectReachableFromValue(inner, catalog, orderedOut, activeStack, preserveRepoApiDefs));
      case StvnValue.StvnEither eith ->
          collectReachableFromValue(eith.value(), catalog, orderedOut, activeStack, preserveRepoApiDefs);
      case StvnValue.StvnUnion un ->
          collectReachableFromValue(un.value(), catalog, orderedOut, activeStack, preserveRepoApiDefs);
      case StvnValue.StvnSeq seq -> {
        for (StvnValue elem : seq.elements()) {
          collectReachableFromValue(elem, catalog, orderedOut, activeStack, preserveRepoApiDefs);
        }
      }
      case StvnValue.StvnSet set -> {
        for (StvnValue elem : set.elements()) {
          collectReachableFromValue(elem, catalog, orderedOut, activeStack, preserveRepoApiDefs);
        }
      }
      case StvnValue.StvnMap map -> {
        for (StvnValue.KeyValueEntry entry : map.entries()) {
          collectReachableFromValue(entry.key(), catalog, orderedOut, activeStack, preserveRepoApiDefs);
          collectReachableFromValue(entry.value(), catalog, orderedOut, activeStack, preserveRepoApiDefs);
        }
      }
      default -> {
        // Scalar or error leaf value
      }
    }
  }

  private static void collectReachableTypesPostOrder(
      StvnSchema schema,
      StvnDefsCatalog catalog,
      Map<String, StvnSchema> orderedOut,
      Set<String> activeStack,
      boolean preserveRepoApiDefs
  ) {
    if (schema instanceof StvnSchema.PoisonedSchema p) {
      if (p.aliasName().isPresent()) {
        String target = p.aliasName().get();
        if (!isExcludedBundledSystemType(target, preserveRepoApiDefs)
            && !orderedOut.containsKey(target)
            && !activeStack.contains(target)) {
          catalog.findType(target).ifPresent(resolved ->
              visitCatalogTypePostOrder(target, resolved, catalog, orderedOut, activeStack, preserveRepoApiDefs));
        }
      }
      p.bestEffortFallback()
          .ifPresent(fb -> collectReachableTypesPostOrder(fb, catalog, orderedOut, activeStack, preserveRepoApiDefs));
      return;
    }

    Optional<String> aliasOpt = schema.aliasName();
    if (aliasOpt.isPresent()) {
      String fqni = aliasOpt.get();
      if (isExcludedBundledSystemType(fqni, preserveRepoApiDefs)) {
        return;
      }
      if (orderedOut.containsKey(fqni) || activeStack.contains(fqni)) {
        return;
      }
      StvnSchema targetSchema = catalog.findType(fqni).orElse(schema);
      visitCatalogTypePostOrder(fqni, targetSchema, catalog, orderedOut, activeStack, preserveRepoApiDefs);
      return;
    }

    traverseChildSchemas(schema, catalog, orderedOut, activeStack, preserveRepoApiDefs);
  }

  private static void visitCatalogTypePostOrder(
      String fqni,
      StvnSchema schema,
      StvnDefsCatalog catalog,
      Map<String, StvnSchema> orderedOut,
      Set<String> activeStack,
      boolean preserveRepoApiDefs
  ) {
    if (orderedOut.containsKey(fqni) || !activeStack.add(fqni)) {
      return;
    }
    try {
      traverseChildSchemas(schema, catalog, orderedOut, activeStack, preserveRepoApiDefs);
      if (!isExcludedBundledSystemType(fqni, preserveRepoApiDefs)) {
        orderedOut.put(fqni, schema);
      }
    } finally {
      activeStack.remove(fqni);
    }
  }

  private static void traverseChildSchemas(
      StvnSchema schema,
      StvnDefsCatalog catalog,
      Map<String, StvnSchema> orderedOut,
      Set<String> activeStack,
      boolean preserveRepoApiDefs
  ) {
    switch (schema) {
      case StvnSchema.EnumSubsetSchema sub -> {
        collectReachableTypesPostOrder(sub.parentEnum(), catalog, orderedOut, activeStack, preserveRepoApiDefs);
        collectReachableTypesPostOrder(sub.rootEnum(), catalog, orderedOut, activeStack, preserveRepoApiDefs);
      }
      case StvnSchema.TupleSchema tup -> {
        for (StvnSchema child : tup.fieldSchemas()) {
          collectReachableTypesPostOrder(child, catalog, orderedOut, activeStack, preserveRepoApiDefs);
        }
      }
      case StvnSchema.OptionSchema opt ->
          collectReachableTypesPostOrder(opt.valueSchema(), catalog, orderedOut, activeStack, preserveRepoApiDefs);
      case StvnSchema.EitherSchema eith -> {
        collectReachableTypesPostOrder(eith.leftSchema(), catalog, orderedOut, activeStack, preserveRepoApiDefs);
        collectReachableTypesPostOrder(eith.rightSchema(), catalog, orderedOut, activeStack, preserveRepoApiDefs);
      }
      case StvnSchema.UnionSchema un -> {
        for (StvnSchema branch : un.branchSchemas()) {
          collectReachableTypesPostOrder(branch, catalog, orderedOut, activeStack, preserveRepoApiDefs);
        }
      }
      case StvnSchema.SeqSchema seq ->
          collectReachableTypesPostOrder(seq.elementSchema(), catalog, orderedOut, activeStack, preserveRepoApiDefs);
      case StvnSchema.SetSchema set ->
          collectReachableTypesPostOrder(set.elementSchema(), catalog, orderedOut, activeStack, preserveRepoApiDefs);
      case StvnSchema.MapSchema map -> {
        collectReachableTypesPostOrder(map.keySchema(), catalog, orderedOut, activeStack, preserveRepoApiDefs);
        collectReachableTypesPostOrder(map.valueSchema(), catalog, orderedOut, activeStack, preserveRepoApiDefs);
      }
      case StvnSchema.PoisonedSchema ps -> ps.bestEffortFallback()
          .ifPresent(fb -> collectReachableTypesPostOrder(fb, catalog, orderedOut, activeStack, preserveRepoApiDefs));
      default -> {
        // Atomic or root enum leaf schema
      }
    }
  }
}
