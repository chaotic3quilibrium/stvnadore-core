package org.stvnadore.core.validation;

import org.jspecify.annotations.NullMarked;
import org.stvnadore.core.StvnDiagnostic;
import org.stvnadore.core.ir.StvnDocument;

import java.util.List;

/**
 * Sealed algebraic outcome of Repository Gate 1 and Gate 2 catalog schema validation and
 * publication pre-flight projection.
 *
 * @since 2.1.0
 */
@NullMarked
public sealed interface CatalogValidationOutcome
    permits CatalogValidationOutcome.Valid, CatalogValidationOutcome.Rejected {

  /**
   * Verified publishable schema outcome carrying the lowered Pure-IR {@link StvnDocument},
   * publishable {@code .stvn_d} UTF-8 source text, zero-bracket canonical CAS preimage,
   * 64-character lowercase SHA-256 Document CAS Hash, and any non-blocking warnings
   * ({@code W002}, {@code W003}).
   *
   * @param submittedSchemaName the basename submitted to the validator (for example {@code "orders.commerce.stvn_d"} or {@code "checkout_root.commerce.stvn_di"})
   * @param canonicalSchemaName the canonical catalog filename ({@code <name>.<domain>.stvn_d})
   * @param domain              the verified non-reserved POSIX {@code #domain} identifier
   * @param publishableSource   the publishable hermetic {@code .stvn_d} UTF-8 text (authored comments preserved for {@code .stvn_d}; 2-space pretty-projected text for {@code .stvn_di})
   * @param canonicalFlattened  the zero-bracket canonical {@code .stvn_d} CAS preimage text
   * @param casHash             the verified 64-character lowercase hexadecimal SHA-256 Document CAS Hash
   * @param document            the lowered hermetic {@code #DEFS} {@link StvnDocument}
   * @param warnings            immutable list of non-blocking {@code W002}/{@code W003} warnings
   * @since 2.1.0
   */
  record Valid(
      String submittedSchemaName,
      String canonicalSchemaName,
      String domain,
      String publishableSource,
      String canonicalFlattened,
      String casHash,
      StvnDocument document,
      List<StvnDiagnostic> warnings
  ) implements CatalogValidationOutcome {

    /**
     * Canonical constructor freezing the non-blocking warning list.
     *
     * @param submittedSchemaName the basename submitted to the validator
     * @param canonicalSchemaName the canonical {@code <name>.<domain>.stvn_d} catalog filename
     * @param domain              the verified non-reserved POSIX domain identifier
     * @param publishableSource   the publishable hermetic {@code .stvn_d} UTF-8 text
     * @param canonicalFlattened  the zero-bracket canonical {@code .stvn_d} CAS preimage text
     * @param casHash             the 64-character lowercase SHA-256 Document CAS Hash
     * @param document            the lowered hermetic {@code #DEFS} {@link StvnDocument}
     * @param warnings            non-blocking {@code W002}/{@code W003} warnings
     */
    public Valid {
      warnings = List.copyOf(warnings);
    }
  }

  /**
   * Fail-closed rejection outcome carrying one or more coordinate-pinned {@code E001}–{@code E040}
   * error diagnostics and any accumulated non-blocking warnings.
   *
   * @param errors   non-empty immutable list of {@code ERROR}-severity {@link StvnDiagnostic} instances
   * @param warnings immutable list of {@code WARNING}-severity {@link StvnDiagnostic} instances
   * @since 2.1.0
   */
  record Rejected(
      List<StvnDiagnostic> errors,
      List<StvnDiagnostic> warnings
  ) implements CatalogValidationOutcome {

    /**
     * Canonical constructor enforcing a non-empty error list and freezing diagnostic lists.
     *
     * @param errors   non-empty list of {@code ERROR}-severity diagnostics
     * @param warnings list of {@code WARNING}-severity diagnostics
     * @throws IllegalArgumentException if {@code errors} is empty
     */
    public Rejected {
      if (errors.isEmpty()) {
        throw new IllegalArgumentException("Rejected catalog validation outcome requires at least one error diagnostic");
      }
      errors = List.copyOf(errors);
      warnings = List.copyOf(warnings);
    }
  }
}
