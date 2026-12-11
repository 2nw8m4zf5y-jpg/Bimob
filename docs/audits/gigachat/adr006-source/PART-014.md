**Source:** owner-provided C-02/R-08 checklist. **Mode:** DESIGN ONLY. This addendum reviews the proposed contract; it does not approve implementation or recover the historical ADR-006 original.

#### Accepted portions

1. The pre-certificate gate must validate the exact serialized/exported vertex representation, not reconstruct an ideal footprint from pre-export direction vectors.
2. A finite-coordinate check, controlled range, nonzero port segment, and nondegenerate convex quadrilateral are mandatory before SAT certification.
3. For a convex quadrilateral and a segment, the candidate SAT axes are the normals of all four quadrilateral edges plus the segment normal (at most five). The projection extrema must include every vertex of both sets.
4. The directed projection-gap construction is sound: compute outward intervals for all vertex projections, form conservative minima/maxima, then compute both oriented gaps with downward rounding. `CERTIFIED` requires at least one axis whose lower gap is at least an upward-rounded `d_phys * norm_hi(axis)`; otherwise return `NOT CERTIFIED`.
5. The environment contract must prohibit unsafe reassociation/fast-math, specify rounding behavior, and handle subnormal, overflow, underflow, NaN, infinity, and signed zero. Compiler/toolchain compatibility remains to be verified against the actual project toolchain.

#### Blocking corrections before normative closure

**V20-F01 — convexity predicate must be complete and robust.** The proposed “all four consecutive turns have the same nonzero cross-product sign” is not accepted as the sole stated validation oracle without a proof for the exact ordering predicate. Use exact/robust orientation predicates and explicitly verify that every non-edge vertex lies strictly on the same side of each directed edge (or an equivalent proven strict-convexity test), with a deterministic canonical CCW order. Reject if a predicate interval contains zero and no exact fallback resolves its sign. This directly validates strict convexity and excludes collinear/collapsed output.

**V20-F02 — TwoSum / TwoProd path needs exact operation preconditions.** TwoSum can recover an exact sum under its specified IEEE round-to-nearest conditions; TwoProd requires a proven residual construction and its range preconditions. The proposed coordinate cap does not by itself prevent underflow in every projection product when coordinates or products are near zero. Therefore either (a) specify a complete directed-rounding interval implementation that safely encloses subnormal results and forbids FTZ/DAZ, or (b) specify exact expansion arithmetic with scaling and explicit fallback/rejection. Do not claim that all subnormal operations are excluded by a coordinate magnitude cap alone.

**V20-F03 — coordinate cap arithmetic is plausible but must be tied to the exact graph.** With `B_max = 2^500` metres, coordinate differences are bounded by `2^501`; edge cross-product terms are below `2^1002` and their difference below `2^1003`; vertex projection products/sums and axis norm squares also remain below binary64 overflow for the stated five-axis construction. This is a conservative candidate upper bound, not a toolchain-verified result. It does not prevent underflow/cancellation at the lower end. All range claims must be rechecked for each exact operation, including scaled hypot and directed interval endpoints.

**V20-F04 — proposed lower bounds require owner approval and scale policy.** A possible conservative candidate is `L_edge_min = 2^-500 m`, `d_phys_min = 2^-500 m`, and `d_phys_max = 2^500 m`, paired with `B_max = 2^500 m`. Under an axis norm lower bound `>=2^-500`, the positive product `d_phys_min * norm` is at least `2^-1000`, a normal binary64 value; the upper product is below `2^1003`. However, these bounds are extremely broad in practical CAD units and do not prevent all intermediate subnormal products. This candidate is NOT normative and requires explicit owner acceptance plus unit/scale compatibility review. If subnormal products are permitted, the interval implementation must enclose them correctly.

**V20-F05 — robust norm and predicate implementation.** `dx*dx + dy*dy` remains prohibited for unrestricted inputs. Use a specified scaled hypot/norm routine with explicit scaling, directed rounding for the upper norm, and deterministic rejection on non-finite/vacuous intervals. Strict convexity and axis degeneracy must use robust orientation/sign predicates; ordinary binary64 cross products are not sufficient near zero.

**V20-F06 — FENV/compiler compatibility is not verified.** `#pragma STDC FENV_ACCESS ON`, compiler flags, explicit rounding-mode changes, `TwoProd`, and FMA behavior depend on the exact compiler/version/target and build configuration. No live project toolchain or CMake configuration was inspected in this DESIGN ONLY session. Therefore compatibility is `UNKNOWN / NOT VERIFIED`; do not claim the verifier is executable on the project's target until a compile-time/runtime conformance test confirms the required semantics.

#### Certificate result semantics

- `CERTIFIED`: a rigorous outward-rounded interval proves a physical projection gap `>= d_phys` on at least one valid candidate axis of the exact exported sets.
- `NOT CERTIFIED`: no axis proves the requested gap, an interval is too wide, or a supported arithmetic path cannot establish finite bounds. This is not a proof that the geometry is infeasible.
- `INVALID_EXPORTED_GEOMETRY`: non-finite coordinate, invalid ordering, zero-length port/edge, non-strictly-convex quad, or unsupported topology.
- `NUMERICAL_PRECISION_EXCEEDED`: the required interval/error budget cannot be met under the specified arithmetic model.

#### Closure status

- Full set-projection SAT architecture: `ACCEPTED AS SPECIFICATION DIRECTION`.
- Five-axis candidate set and interval extrema: `PROVEN UNDER CONVEX QUADRILATERAL + SEGMENT ASSUMPTIONS`.
- Strict convexity gate as written: `NEEDS ROBUST COMPLETE PREDICATE`.
- `B_max = 2^500 m`: `CONSERVATIVE CANDIDATE / OPERATION-BOUND REVIEW REQUIRED`.
- `L_edge_min = d_phys_min = 2^-500 m`, `d_phys_max = 2^500 m`: `PROPOSED / OWNER DECISION REQUIRED`; not adopted as normative.
- FENV/compiler compatibility: `UNKNOWN / NOT VERIFIED`.
- Project implementation and adversarial interval tests: `NOT EXECUTED`.
- C-02/R-08: `OPEN / BLOCKED — ROBUST CONVEXITY PREDICATE, SUBNORMAL-SAFE INTERVAL IMPLEMENTATION, OWNER RANGE DECISION, AND TOOLCHAIN CONFORMANCE REQUIRED`.
- C-03/R-10: `NOT STARTED`.
- Source conformance: `UNKNOWN`; repository mutation: `NONE`; Implementation Gate: `NOT AUTHORIZED`.


### 23.8 Independent audit of owner-submitted C-02/R-08 REV 9 and targeted REV 10 correction package

**Date:** 2026-12-09. **Mode:** DESIGN ONLY / READ-ONLY. **Input:** owner-submitted REV 9 text in the current conversation.

#### Audit verdict

REV 9 is `NEEDS REVISION`; it does not close all seven audit groups. The independent review found: (1) the stated TwoSum proof still contains unsupported intermediate claims; (2) IntervalAdd does not specify the exact residual-directed endpoint algorithm; (3) D1's corrected domain and lower bound are mathematically consistent under the stated exact binary64-input interpretation; (4) D2's `2.5u` norm claim needs a complete subnormal-aware derivation; (5) D3's absolute-error structure is plausible but requires explicit primitive guarantees and finite checks; (6) TC-03-POS contains a wrong Gap HEX and an ambiguous threshold arithmetic interpretation; (7) T-01 needs a canonical exact arithmetic model; (8) T-05 is exhaustive only if the input intervals are valid outward enclosures; (9) T-06c needs port arcs to be proper, nonempty, pairwise vertex/edge-disjoint subpaths.

#### Corrected TC-03-POS values

- Port x: `0x4024000000089706` = `10.000000001000000082740370999090373516082763671875`.
