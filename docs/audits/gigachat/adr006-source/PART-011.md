- **Super-junction clustering:** combine the connected conflicting nodes and affected incident half-edges into one jointly solved local domain, recompute ownership/ports for the cluster, and emit no separate internal port between clustered nodes. Clustering must preserve logical node/wall identity or define an explicit reversible topology transformation; it must respect R-12 level/plane eligibility and R-07 priority.

The contract must select one behavior or specify a deterministic mode policy. It must not choose per-run based on incidental input order. Automatic clustering is not approved by this section.

### 20.5 Required invariants and candidate tests

- `C02-PORT-01`: every accepted port satisfies EPC against all other clipped incident footprints.
- `C02-PORT-02`: full port segment exists exactly once; no interior split, hidden segment, or partial exposure.
- `C02-PORT-03`: port seam is excluded from external boundary fragments and matches the regular-body cross-section exactly.
- `C02-PORT-04`: acute fan fixtures (6°, 12°), asymmetric thickness, reversed half-edge orientation, and finite unequal trim stations.
- `C02-PORT-05`: boundary-touch/coincident-port fixture is resolved by explicit endpoint ownership or rejected; never silently accepted as a full port.
- `C02-PORT-06`: short wall with `τ_A+τ_B=ℓ`; exact single shared station, no gap or double ownership.
- `C02-PORT-07`: short wall with `τ_A+τ_B>ℓ`; selected strict rejection or approved cluster path; no blind clamping.
- `C02-PORT-08`: clearance infeasible within finite wall length; controlled failure or approved cluster, no overlapping separate junction outputs.
- `C02-PORT-09`: permutation invariance of stations, port IDs, ownership and canonical geometry.
- `C02-PORT-10`: transaction rollback preserves all state on any clearance, conformity, or short-wall failure.

All tests are candidate tests, `NOT FROZEN` and `NOT EXECUTED` against NAGAPLAS source.

### 20.6 Status

- Owner's interior-clearance concern: `VALID`.
- Interior-clearance condition alone sufficient for exact unsplit port: `REJECTED AS INSUFFICIENT`.
- EPC and exact port conformity: `PROPOSED / NEEDS CONTRACT REVIEW`.
- Short-wall fail-fast vs super-junction: `OWNER DECISION REQUIRED`.
- Trim station computation/minimum clearance and numeric model: `UNDERSPECIFIED`.
- C-02/R-08: `OPEN / BLOCKED — PORT ISOLATION AND SHORT-WALL POLICY REQUIRED`.
- C-03/R-10: `NOT STARTED`.
- Source conformance: `UNKNOWN`; production tests: `NOT EXECUTED`.
- Repository mutation: `NONE`; Implementation Gate: `NOT AUTHORIZED`.

## 21. C-02 — review of margin-scaled fast path and projection error budget (2026-12-09)

**Source:** owner-provided Section 20 Rev 2 candidate. **Mode:** DESIGN ONLY. This is a review addendum to the recovery working copy, not a recovered or amended historical ADR-006. No implementation authorization is implied.

### 21.1 Margin-scaled pair thresholds

The owner correction to scale `delta_clear` through the relevant projection coefficient is mathematically accepted under the stated exact unit-vector model. For the selected separating-axis branches, the lower bounds are:

- `s_ij > 0`: `(h_j^L - E_y,min(i,j) + delta_clear) / s_ij`;
- `s_ij < 0`: `(-h_j^R - E_y,max(i,j) - delta_clear) / s_ij`;
- `c_ij < 0`: `(-E_x,max(i,j) - delta_clear) / c_ij`;
- `c_ij <= 0` port branch: `max(-h_j^R*s_ij, h_j^L*s_ij) + delta_clear`.

Non-applicable branches are `+infinity`; `s=0` has no normal-axis threshold. Taking the minimum of applicable sufficient separating-axis thresholds, clamped below by zero, and then the maximum over other incident rays yields a conservative per-ray threshold. The edge condition using endpoint thresholds and `tau_floor` is a valid sufficient fast-path check when `B_{A,e}` and `B_{B,e}` are explicitly defined as the corresponding endpoint-node thresholds computed against every eligible incident ray at that node.

The 6-degree example is consistent with the normal-axis branch: `delta_clear/sin(6°) ≈ 9.5668e-4 m`. The stated `B_safe ≈ 4.77124 m` follows only because `c>0`, so the back and port branches are inapplicable (`+infinity`) for that pair.

**Important scope:** this fast path is sufficient, not complete. Failure of its inequality does not prove that the joint station-feasibility problem is infeasible. The exact/disjunctive joint solver remains required as fallback. The `max(0,tau_j*c)` term in A5 must be handled by its sign branch in that solver; the overall feasibility problem is disjunctive linear, not generally a single LP.

### 21.2 Projection error bound — not yet proven as stated

The proposed dependency on `R_max`, `l_min`, `tau_max`, and `h_max` is directionally appropriate, but the numerical constants and coverage of the error budget are not yet a rigorous binary64 bound. In particular:

1. `C_norm <= 8` is not established without a specified operation sequence for endpoint subtraction, length evaluation, normalization, treatment of underflow/overflow, and finite/nonzero validation. The bound must be derived for that exact algorithm, not asserted as a universal normalization constant.
2. The model must distinguish exact real input coordinates from already-rounded binary64 input coordinates. A bound on arithmetic after input parsing does not include error relative to intended real-world coordinates; the contract must state which interpretation is normative.
3. `eps_vtx` does not explicitly include the error in the computed trim station `tau`, the node coordinate if it is itself computed, half-thickness inputs if transformed, or any intermediate solver/output quantization. Add named bounds for these inputs/intermediates or define them as exact represented inputs.
4. `eps_dot` must be derived from a fixed evaluation sequence and cover vertex subtraction, both projection operands, direction/normal error, multiply-add behavior (including whether FMA is permitted), and interval min/max selection. The present `4*u_mach*D_pair` term is plausible as a conservative arithmetic allowance but is not proven from an identified sequence.
5. The formula `D_pair <= 2*(tau_max+h_max)` is valid only in the stated local frame with both vertices measured from the same exact node origin and the corresponding bounded geometry. If absolute coordinates are projected or subtracted before recentering, an additional `O(u*R_max)` cancellation term must be included.
6. All bound calculations themselves must be outward-rounded or conservatively inflated; non-finite, overflowed, underflow-sensitive, or non-positive computed bounds must fail validation rather than silently pass.

Therefore `E_proj=2*eps_dot` may be retained as a candidate conservative composition only after each component is defined and proven to bound the actual projection comparison. It is not currently `PROVEN`.

### 21.3 Clearance semantics under rounding

The invariant `delta_clear >= k_safety*E_proj`, with `k_safety>=4`, can guarantee a positive separation margin if `E_proj` is a valid bound and the computed SAT gap is at least `delta_clear`. It does **not** by itself guarantee that the exact geometric clearance is at least `delta_clear`: if the computed gap can overestimate the exact gap by `E_proj`, the exact gap is only guaranteed to be at least `delta_clear-E_proj`.

The contract must choose one meaning:

- **Minimum physical clearance:** if `delta_clear` is the required exact geometric clearance, use a computed SAT margin of at least `delta_clear + E_proj` (or a rigorously equivalent outward-rounded comparison), and separately validate the safety factor policy.
- **Numerical separation margin:** if `delta_clear` is only a computational separation target, state that the guaranteed exact clearance is bounded below by `delta_clear-E_proj`; do not label it the physical minimum clearance.

