- Exact-decimal threshold `T=3/10^9`; upward binary64 endpoint: `0x3E29C511DC3A41E0`. If the implementation multiplies binary64 operands, its exact product is a different rational and the specification must say so.
- Axis 0/4 exact gap: `6.00000049644222599454224109649658203125E-9`, exactly represented by `0x3E39C51200000000`. REV 9's `0x3E339C5120000000` is wrong.
- Axis 2 exact gap: `-60.00000000600000049644222599454224109649658203125`, bits `0xC04E0000000CE289`.
- Axes 1/3: `-60.0`, bits `0xC04E000000000000`.

#### Targeted REV 10 package

A separate targeted revision package was generated at `C02_REV10_targeted_revision.md`. It specifies the canonical Knuth TwoSum operation ordering, residual-directed IntervalAdd, a revised D2 proof target, D3 finite/interval guards, corrected TC-03 fixture, exact dyadic station comparison for T-01, and explicit T-05/T-06c preconditions. It deliberately does not mark TwoSum or D2 closed without the required proof appendix.

#### Current gate state

- C-02/R-08: `OPEN / BLOCKED — REV 10 PROOF APPENDIX AND OWNER ACCEPTANCE REQUIRED`.
- Source conformance: `UNKNOWN`; production tests: `NOT EXECUTED`; independent source verification: `NOT EXECUTED`.
- Repository/source/branch/test/CI/PR mutation: `NONE`.
- Implementation Gate: `NOT AUTHORIZED`.
- Progress remains 97% and measures specification/analysis only.



### 23.9 REV 10.1 — second-pass mathematical appendix and adversarial review

**Date:** 2026-12-09. **Mode:** DESIGN ONLY. **Source:** assistant-authored REV 10 package, second-pass adversarial review. This is not an independent review by a separate auditor and does not constitute owner approval.

#### Scope and authority

The review covers the exact operation graph and numerical claims in `C02_REV10_targeted_revision.md`. No repository, source, branch, test, CI, PR, or production artifact was changed. The canonical roadmap and live source were not inspected. Source conformance remains `UNKNOWN`; production tests remain `NOT EXECUTED`; Implementation Gate remains `NOT AUTHORIZED`.

#### Findings

**R10.1-F01 — TwoSum intermediate bounds.** Under finite binary64 inputs `|a|,|b|<=2^1020`, RNE, gradual underflow, and binary64 evaluation without reassociation, conservative bounds establish finite intermediates through `da` and `db`: `|s|<=2M`, `|bb|<4M`, `|av|<7M`, `|da|<9M`, `|db|<6M`, where `M=2^1020`. All are below `DBL_MAX`. The final `da+db` is the exact TwoSum residual under the classical error-free-transform theorem; its small residual bound, rather than the loose sum of operand magnitudes, establishes no overflow. The REV 10 package still lacks a self-contained derivation of the exact-transform theorem's cancellation/branch cases. Status: intermediate bounds `PROVEN`; EFT identity `CONDITIONALLY PROVEN BY CLASSICAL TWOSUM THEOREM`; TwoSum closure `OPEN`.

**R10.1-F02 — IntervalAdd.** The residual-directed predecessor/successor rule is sound if TwoSum returns exact `x+y=s+e`. It remains sound at binade boundaries and through zero/subnormal values under gradual underflow; reject an infinite neighbor. Status: `PROVEN CONDITIONAL ON TWOSUM AND FP ENVIRONMENT`.

**R10.1-F03 — D2.** The `3u` norm error target can be derived from two rounded squares, one rounded nonnegative sum, and correctly rounded square root using the absolute subnormal error term `eta/2`; the smaller square may round to zero without invalidating the bound. The direction error expression `(6R/L+5)u` is conservative under the stated D1 domain and explicit square-sum-square-root-division DAG: `x2=fl(dx*dx)`, `y2=fl(dy*dy)`, `t=fl(x2+y2)`, `l=fl_RNE_sqrt(t)`, then `q_k=fl(w_k/l)`. Since `|dx|,|dy|<=2^231`, squares and sum cannot overflow; D1 keeps the sum normal and away from zero. One square may underflow and is covered by the absolute `eta/2` term. Correct rounding, gradual underflow, finite checks, no reassociation/FMA contraction, and `l>0` are mandatory. An unspecified library `hypot` is not interchangeable. Status: `PROVEN UNDER STATED DOMAIN AND OPERATION GRAPH`.

**R10.1-F04 — D3.** The `6.25u` coefficient is justified for the exact local-origin-zero per-coordinate DAG `p1=fl(s*d_k)`, `p2=fl(q*n_k)`, `v_k=fl(p1+p2)`. It is not justified if a nonzero origin is added in the same graph or if station/thickness/node/export errors are included without separate bounds. The normative text must include the exact DAG and identify excluded error sources. Status: `CONDITIONALLY ACCEPTABLE`.

**R10.1-F05 — TC-03-POS.** Exact rational checks confirm the port coordinate, gap HEX, threshold upper HEX, and listed axis gaps. Status: numeric fixture `VERIFIED BY EXACT RATIONAL CALCULATION`; production SAT test `NOT EXECUTED`.

**R10.1-F06 — T-01.** Comparing exact dyadic `S^2` with exact dyadic `Q` avoids a rounded square root and gives the exact station/edge-length trichotomy for `S>=0,Q>0`. Status: `PROVEN UNDER EXACT DYADIC INPUT SEMANTICS`.

**R10.1-F07 — T-05/T-06c.** The exhaustive interval classifier must be written explicitly as `CONFIRMED_COINCIDENT` iff `c_lo>0 && abs_s_hi<=sin_min_angle`; `CONFIRMED_DISTINCT` iff `c_hi<=0 || abs_s_lo>sin_min_angle`; otherwise `UNCERTAIN`. T-06c's exactly-k-chain result follows from deleting k pairwise vertex/edge-disjoint nonempty proper paths from one finite simple cycle, conditional on correct arrangement topology. Status: both `PROVEN UNDER STATED PRECONDITIONS`.

#### Adversarial arithmetic observations

- 558,838 exact-rational TwoSum pair checks within the stated magnitude domain found no identity counterexample or non-finite intermediate.
- 250,000 exact-rational interval-add containment checks found no endpoint enclosure counterexample.
- TC-03-POS exact rational constants were independently recalculated.

These are `OBSERVED` checks in a private Python environment. They are not a formal proof, are not NAGAPLAS production tests, and do not establish compiler/runtime conformance.

#### Current disposition

- REV 10.1 is a targeted mathematical clarification, not owner-approved normative text.
- TwoSum exact-transform proof remains `OPEN`.
- D2 is `PROVEN` under its explicit numeric domain and operation graph.
- D3 is `CONDITIONALLY ACCEPTABLE` until the zero-origin DAG and excluded error sources are normative.
- TC-03-POS constants are `VERIFIED`; production test `NOT EXECUTED`.
- T-01, T-05, and T-06c are `PROVEN` under their stated exact-input/interval/topology assumptions.
- Global C-02/R-08 remains `OPEN / BLOCKED`; global arrangement, exposed-boundary correctness, owner decisions, source conformance, toolchain/FENV compatibility, and production verification are not closed.
- Repository mutation: `NONE`; Implementation Gate: `NOT AUTHORIZED`.
- Specification/analysis progress remains `97%`.


### 23.10 REV 10.2 — TwoSum theorem provenance and remaining proof obligation

**Date:** 2026-12-09. **Mode:** DESIGN ONLY / mathematical source review.

The candidate's six-operation graph was mapped directly to Knuth's published TwoSum algorithm. The correspondence is exact after materializing `av = fl(s-bb)`, `da = fl(a-av)`, and `db = fl(b-bb)` before the final addition. This graph identity is VERIFIED, subject to strict preservation of binary64 rounding points.

**Bibliographic correction recorded in §23.11:** the owner-supplied PDF is titled *Fast High Precision Summation* and labels the Knuth procedure Algorithm 2.4, not Algorithm 2.1. The exact identity is equation (2.11). Do not conflate this PDF with the separately titled Rump–Ogita–Oishi paper *Accurate Floating-Point Summation Part I: Faithful Rounding* or transfer a DOI to the supplied PDF without independently verified bibliographic metadata.

