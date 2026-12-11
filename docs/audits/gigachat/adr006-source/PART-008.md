### 17.2 Candidate strict-validity policy for a wall-solid footprint

If R-08 requires one simple polygonal external boundary, a conservative candidate input domain is:
- finite coordinates and finite direction components;
- nonzero valid direction, canonicalized to an orthonormal `(u,n)` pair under the accepted numeric model;
- `L>0` (the separate minimum-wall-length threshold remains governed by R-16 and is not assigned here);
- `hL>0` and `hR>0`;
- no negative thickness.

Candidate handling outside this domain:
- `hL=0` or `hR=0`: reject as `DEGENERATE_WALL_FOOTPRINT`, or route to a separately specified boundary-graph mode if the product explicitly permits one-sided wall solids;
- `hL=hR=0`: treat as a centerline/zero-area primitive, not a physical wall footprint; reject from R-08 polygon union unless a separate axis-only model is specified;
- `L≤0`, zero direction, negative dimensions, or non-finite inputs: reject before arrangement;
- exact duplicate/coincident footprints: deduplicate physical boundary edges geometrically, but preserve distinct logical wall identities; ownership/metadata tie-break remains R-07;
- if exact arrangement vertices collapse or self-intersect after output rounding, reject/rollback rather than silently snapping or deleting features.

The proposed error token and rollback behavior are candidate names/policy only, not recovered normative IDs or approved error codes. No epsilon thickness is to be invented to make a degenerate input look valid.

### 17.3 Status

- D-01 one-sided-thickness counterexample: `PROVEN`.
- Strict positive-thickness domain sufficiency for simple boundary: supported by theorem S4 (§16), under exact finite half-strip assumptions.
- Owner acceptance of strict-validity/reject policy: `NOT APPROVED`.
- Zero/one-sided thickness product semantics: `OWNER/SOURCE DECISION REQUIRED`.
- Numeric normalization, exact predicates, rounding-collapse behavior: `UNDERSPECIFIED`.
- C-02: `OPEN / BLOCKED — MATHEMATICAL CANDIDATE STRONG; INPUT/Numeric CONTRACT STILL OPEN`.
- Implementation Gate: `NOT AUTHORIZED`.

**Next bounded action:** consolidate R-08 into a concise candidate contract with (a) footprint input domain, (b) union-boundary output, (c) invalid/degenerate rejection semantics, and (d) numerical representation requirements. Then compare every clause against the recovered original ADR when available; do not begin C-03 until this candidate is owner/source-reviewed.

## 18. R-08 consolidated candidate contract — C-02 v3 (2026-12-09)

**Status:** `CANDIDATE / OWNER REVIEW REQUIRED / NOT APPROVED`.
**Scope:** physical external boundary of an eligible multi-wall junction only. Logical topology, host/branch priority, trim ownership, level/layer eligibility, OSNAP and persistence remain governed by their separate R-requirements.

### 18.1 Preconditions and input domain

R-12 must first filter the incident walls to the same-level/same-plane join-eligible set; R-08 must not union plan footprints from different elevations/layers as if they were one physical junction. For each eligible directed half-edge `i`, provide canonical node coordinate `N`, its finite centerline endpoint `E_i`, and finite left/right physical half-thicknesses `h_i^L,h_i^R` in the same world-length unit as coordinates. Define `d_i=E_i−N`, `L_i=sqrt(d_i·d_i)`, `u_i=d_i/L_i`, and `n_i=(-u_{iy},u_{ix})` in the exact numeric model. Do not accept an independently supplied inconsistent `u_i` and `L_i`.

Candidate strict-validity conditions:
- all coordinate and dimension inputs finite;
- `E_i≠N` and `L_i>0`;
- `h_i^L>0` and `h_i^R>0`;
- no negative dimensions;
- wall thickness is constant over this half-edge, or the wall is split into explicitly defined constant-thickness primitives;
- all half-edges refer to the same canonical `N`; endpoint discrepancies must be resolved by upstream topology/snap policy, not an R-08 epsilon;
- if a wall crossing N is represented by two half-edges, both retain the same logical wall identity and the reversed orientation swaps left/right thickness (`hL↔hR`).

The R-16 minimum wall length remains a separate threshold and is not assigned by R-08. If an input violates the strict physical-footprint domain, candidate behavior is controlled rejection before mutation; no epsilon width, implicit repair, or silent feature collapse.

### 18.2 Physical semantics

`P_i={N+s u_i+q n_i | 0≤s≤L_i, −h_i^R≤q≤h_i^L}`.

`U=⋃P_i`.

R-08 physical boundary output is the unique simple polygonal boundary `∂U` under the exact non-degenerate assumptions proven in §16. It is not a sector-by-sector cap list and does not determine wall host/branch ownership.

### 18.3 Output invariants

Candidate output MUST:
- have exact semantic geometry equal to the exposed boundary of U; serialized coordinates must represent that boundary under the approved numeric/error contract in §18.4;
- contain no internal edges, duplicate boundary edges, self-intersections, or zero-length edges;
- preserve all exposed physical edges and remove only edges proven internal to U;
- be independent of input wall/half-edge permutation;
- preserve logical wall/node IDs outside the geometric union result;
- remove exact redundant collinear degree-2 vertices from the geometry sequence (semantic edge metadata breaks are stored separately);
- orient vertices CCW with material interior on left, then rotate the open vertex sequence to start at the lexicographically smallest exact `(x,y)` vertex; do not repeat the first vertex as a closing duplicate;
- not merge distinct logical walls merely because their physical footprints coincide.

Exact coincident geometric edges are represented once in the physical boundary. If boundary metadata requires a wall owner, resolve it by the separately accepted R-07 deterministic priority; do not infer owner from input order.

### 18.4 Candidate numerical semantics

A fully deterministic exact candidate model:
1. Interpret each finite binary64 input coordinate and thickness as its exact dyadic rational value.
2. Construct unit direction/normal and footprint corners in an exact algebraic model (normalization may introduce square roots); do not substitute arbitrary angular epsilons.
3. Use exact arrangement predicates/constructions, or filtered predicates with exact fallback, for intersections, collinearity, point-on-edge, side classification and coincident-edge handling.
4. Canonicalize exact boundary geometry before output conversion.
5. Round each output coordinate once to IEEE-754 binary64, round-to-nearest ties-to-even; normalize signed zero to +0. Each coordinate error is bounded by 0.5 ULP of that coordinate. For each vertex, compute the Euclidean rounding bound from the two coordinate bounds; the corresponding linearly matched polygonal boundary has Hausdorff deviation no greater than the maximum vertex bound, provided topology and vertex correspondence are preserved.
6. Require this derived geometric error bound to be no greater than an owner-approved `E_out_max` in world units. `E_out_max` is currently `OWNER DECISION REQUIRED`; no threshold is invented here. Validate the rounded polygon. If rounding creates collapsed edges, duplicate nonadjacent vertices, self-intersection, orientation failure, loss of required topology, or exceeds `E_out_max`, reject the transaction with a controlled geometry error; do not silently snap/repair.

This is a rigorous candidate semantics, not a claim that the current Native Core implements exact algebraic geometry or that the proposed cost is acceptable. A practical robust implementation may be proposed separately, but it must conform to this semantic oracle and demonstrate cross-platform reproducibility.

### 18.5 Candidate failure policy

