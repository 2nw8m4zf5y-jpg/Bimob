Do not mix these two meanings. The margin-scaled station thresholds must use the final effective SAT margin selected by this contract, including the error allowance exactly once.

### 21.4 Required revisions and tests

- Fix and prove the binary64 operation-level bounds for direction normalization, vertex construction, and projection comparison; include trim-station error or explicitly make stations exact represented inputs.
- State input-coordinate semantics, local-origin/recentering procedure, FMA policy, subnormal policy, overflow/underflow rejection, and outward-rounding method.
- Define whether `delta_clear` means exact physical clearance or computational margin; derive the effective SAT margin accordingly.
- Test adversarial large-offset/short-edge, near-parallel and near-antiparallel, asymmetric thickness, reversed orientation, station solver near-boundary, subnormal/overflow rejection, and independent high-precision/exact oracle cases.
- Verify fast-path acceptance against the joint solver; verify fast-path rejection is routed to fallback and is not reported as infeasibility.

### 21.5 Status

- Margin-scaled threshold algebra: `VERIFIED BY DERIVATION` under the exact unit-vector/SAT branch assumptions.
- 6-degree numeric example: `VERIFIED BY CALCULATION` (rounded values are illustrative).
- Fast path: `PROPOSED / SUFFICIENT ONLY`; joint feasibility fallback required.
- `E_proj` operation-level binary64 proof: `UNDERSPECIFIED / NOT PROVEN`.
- Clearance meaning under rounding: `OWNER CONTRACT CLARIFICATION REQUIRED`.
- C-02/R-08: `OPEN / BLOCKED — PROJECTION ERROR BOUND AND CLEARANCE SEMANTICS REQUIRED`.
- C-03/R-10: `NOT STARTED`.
- Source conformance: `UNKNOWN`; production tests: `NOT EXECUTED`; repository mutation: `NONE`; Implementation Gate: `NOT AUTHORIZED`.

## 22. C-02 — independent review of numerical/clearance closure Rev 3 (2026-12-09)

**Source:** owner-provided Section 21 Rev 3. **Mode:** DESIGN ONLY. This is a review addendum to the recovery working copy, not a recovered or amended historical ADR. No implementation authorization is implied.

### 22.1 Coincident-ray pre-solver invariant

The proposed rejection predicate `c_ij > 0 && abs(s_ij) <= sin_min_angle` correctly targets same-direction coincident/nearly-coincident rays while allowing antiparallel rays (`c<0`, `s=0`). With exact unit directions and an exact predicate, its complement guarantees `abs(s_ij)>sin_min_angle` for every accepted pair with `c_ij>0`, so the normal-axis denominator is bounded away from zero in that branch.

The rule is accepted as an **owner-proposed domain policy**, subject to these contract details:

- Define whether `c_ij` and `s_ij` in the predicate are exact predicates on represented input directions or rounded binary64 values. Rounded `c>0` / `abs(s)<=sin_min_angle` can misclassify inputs near the threshold; use a robust/exact predicate or define a deterministic conservative classification band.
- Define `sin_min_angle` as a fixed accepted constant (or versioned parameter), its units/domain, and the deterministic error payload identifying node and incident edge IDs.
- Reject duplicate/coincident directed rays before computing any `B_safe`; do not attempt to merge them implicitly. This policy does not itself settle duplicate graph-edge identity or reverse-oriented duplicates.

### 22.2 Clearance semantics

The proof of `delta_eff = d_phys + E_sat_total` is valid **conditional on** `E_sat_total` being a proven upper bound for the SAT-gap error relative to the exact geometry of the exported binary64 primitives, and on the chosen SAT axis being unit length (or the margin being scaled by its norm).

For disjoint compact segment/rectangle geometry, a positive projection gap on a unit separating axis lower-bounds Euclidean distance. Therefore a proven exact SAT gap `>= d_phys` implies physical distance `>= d_phys`. This is a sound target semantics and avoids double-counting the error.

### 22.3 E_sat_total derivation is not closed

The submitted expression is **not accepted as a rigorous binary64 bound as written**. Specific defects/omissions:

1. `eps_dir` is not established by the stated operation-count argument. The norm calculation needs a specified robust algorithm (e.g. scaled hypot), explicit finite/nonzero/overflow/underflow handling, and a derivation for endpoint subtraction and normalization. A general `sqrt(dx*dx+dy*dy)` can overflow/underflow even when the true norm is representable. The asserted `3u` norm bound does not cover that without algorithmic preconditions.
2. The componentwise direction perturbation cannot be propagated as `2*eps_dir` into dot/cross without a bound on the vector norms and a second-order term. For perturbed components, explicitly bound all products and cross terms, or use a direct interval/error-free bound. If `eps_dir` is not small, the proposed bound may be vacuous or invalid; define a validation limit and reject non-finite/vacuous bounds.
3. The claimed `12*M_loc*u` arithmetic bound for all A1–A5 is not derived from the actual evaluation graphs. The inequalities include nested `max/min`, products such as `h*s`, `tau*c`, and in A5 the branch-dependent `max(0,tau_j*c)`. A bound must enumerate each branch and operation, including coefficient products, sums, and comparison operands; arbitrary associativity and FMA policy must be explicit.
4. `E_sat_total` does not clearly include rounding of `tau_i*d_i`, `q*n_i`, half-thickness products, the local vertices/port endpoints, or the exact chosen local primitive representation. Declaring computed `tau` an exact represented input removes solver error only after that value is fixed; it does not remove construction-rounding error in `tau*d` or in the resulting vertices.
5. The global export term is not proven. For round-to-nearest binary64, one ULP at magnitude `x` can be as large as approximately `2*u*|x|` in the upper part of a binade; `u*(R_max+M_loc)` is not a universal bound for one ULP. Use a correctly defined `ulp(x)`/`nextafter` bound or a proven half-ULP rounding bound under explicit normal/subnormal assumptions. Bound the difference of the two exported operands with the correct number of coordinate-rounding contributions.
6. The phrase “outward rounding by at most 1 ULP” is not enough to show the stated export term contains it. Directed `nextafter` expansion can move by a full ULP, while round-to-nearest error is bounded differently. Specify which operation is performed and add its bound separately unless the composition is proven.
7. Node-centered calculations reduce cancellation but do not alone prove that all coordinates are formed from the exact same represented node origin or that final exported port and footprint are derived consistently. The local-to-global transform and output topology must be part of the proof.

### 22.4 Required numerical contract

Before declaring closure, provide an operation-level derivation or a validated interval-arithmetic implementation specification that:

- fixes input semantics (exact represented binary64 coordinates versus intended real measurements);
- fixes robust direction normalization, scaling, FMA/contraction, subnormal, overflow/underflow, and non-finite policies;
- defines the precise local construction of every endpoint and rectangle vertex, including computed station values;
- derives a bound for each SAT branch and its `max/min` branch, with outward-rounded bound arithmetic;
- bounds local-to-global export using ULP/nextafter at actual coordinate magnitudes and accounts for every operand;
- rejects when a finite conservative bound cannot be established or exceeds the accepted precision budget;
- validates the computed SAT gap against `d_phys + E_sat_total` on the exported primitives, with an independent high-precision/exact oracle for adversarial cases.

