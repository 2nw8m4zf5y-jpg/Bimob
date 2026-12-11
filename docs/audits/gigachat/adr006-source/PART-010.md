- **Analytic/sector solver:** retain a local analytic traversal if it produces the same exposed fragments and ports for the accepted footprint model, with a proof and independent differential tests against the semantic oracle.

A full global 2D Boolean union is a separate architecture decision and is not required by this section. The owner must approve the production algorithm family and numerical strategy before implementation; exact-algebraic cost/feasibility has not been evaluated here.

### 19.6 Required independent fixtures

Candidate local-ownership test cases (NOT FROZEN; NOT EXECUTED against NAGAPLAS source):
- `C02-LOC-01`: one wall with two nodes; verify neither local junction emits the remote wall cap.
- `C02-LOC-02`: two endpoint trims exactly meet; no gap, no positive-length double ownership.
- `C02-LOC-03`: endpoint trims leave a regular wall-body interval; verify complete edge coverage and unique ownership.
- `C02-LOC-04`: requested trims conflict; deterministic resolution or atomic rejection, never overlap.
- `C02-LOC-05`: asymmetric thickness; reverse endpoint orientation and verify left/right swap and port equality.
- `C02-LOC-06`: 0°/6°/12° fan clipped at finite local stations; boundary fragments exclude artificial ports.
- `C02-LOC-07`: B01 internal-chord fixture inside local domain; internal chord absent from exposed fragments.
- `C02-LOC-08`: non-incident crossing inside node domain; explicit dispatch/rejection, not silent node ownership.
- `C02-LOC-09`: permutation invariance of canonical fragments, port IDs, and ownership.
- `C02-LOC-10`: independent full-footprint arrangement oracle restricted to the same clipping domain agrees with emitted fragments and ports.

### 19.7 Reassessment of the owner's hole concern

Under the exact §15 model, every `P_i` is convex and contains `N`; for every ray from `N`, `P_i` intersects it in an interval starting at `N`. Hence `U` is star-shaped and no bounded hole can occur, regardless of finite `L_i` or asymmetric positive half-thicknesses. The same argument applies to clipped `U_N` for positive trim stations.

The owner's warning correctly identifies that the local solver must not use a whole-edge `∂U` as its owned output, and that topology/regularity must be checked. However, the proposed far-cap closure cannot create a hole in this exact common-center half-strip union. If a counterexample is claimed, it must identify which premise changes (e.g. primitives do not share N, footprint is not a one-sided convex half-strip, thickness varies non-convexly, or an external clipping/trim operation is applied).

### 19.8 Status after review

- No-hole property for exact common-N half-strip union: `PROVEN` under §15 assumptions.
- Simple boundary for full or clipped positive-thickness union: `PROVEN` under §16 assumptions; this does not establish node ownership.
- Whole-edge boundary as local junction output: `REJECTED AS SCOPE`; it includes remote geometry.
- Local ownership partition and port semantics: `PROPOSED / UNDERSPECIFIED` pending R-07/R-10/R-27 reconciliation.
- Arrangement vs analytic production algorithm: `OWNER ARCHITECTURE DECISION REQUIRED`.
- Robust predicates, coincident-edge policy, binary64 output/error bound: `UNDERSPECIFIED`.
- Source conformance: `UNKNOWN`; production tests: `NOT EXECUTED`.
- C-02/R-08: `OPEN / BLOCKED — LOCAL OWNERSHIP CONTRACT REVISION REQUIRED`.
- C-03/R-10: `NOT STARTED`; do not proceed until local trim/port ownership is accepted.
- Repository mutation: `NONE`; Implementation Gate: `NOT AUTHORIZED`.

## 20. C-02 — port clearance, exact port conformity, and short-wall regime (2026-12-09)

**Source:** owner-provided review of Section 19. **Mode:** DESIGN ONLY. This section adds candidate constraints; it does not approve or replace the historical ADR.

### 20.1 Definitions

For each incident half-edge `i` at node `N`, with accepted trim station `τ_i>0`, define the closed local clipped footprint:

`Q_i(τ_i)={N+s u_i+q n_i | 0≤s≤τ_i, −h_i^R≤q≤h_i^L}`.

Define its interface port:

`Port_i(τ_i)={N+τ_i u_i+q n_i | −h_i^R≤q≤h_i^L}`.

For this section, `P_j(τ_j)` denotes the corresponding clipped footprint `Q_j(τ_j)`, not the original full-length wall footprint. All geometric statements assume the accepted exact footprint model, finite positive lengths, and strictly positive left/right half-thicknesses unless a degeneracy is explicitly handled.

### 20.2 Port-clearance condition — strengthened candidate

The owner-proposed condition

`Port_i(τ_i) ∩ int(Q_j(τ_j)) = ∅` for every `j≠i`

is a useful **interior-clearance** condition, but by itself it is not sufficient to guarantee that the complete port is an unsplit exposed boundary edge: a port may coincide with or touch another footprint's boundary, and union-side classification may then hide or subdivide portions of it.

Candidate **Exact Port Clearance (EPC)** therefore requires, for every distinct eligible incident primitive `j`:

1. the relative interior of `Port_i(τ_i)` is disjoint from the closed footprint `Q_j(τ_j)`; endpoint-only contact may be permitted only under a separately defined deterministic vertex/port ownership rule;
2. no arrangement vertex, crossing, or coincident boundary interval of another primitive lies in the relative interior of the port;
3. the complete port is present as one canonical segment in the local arrangement, with no partial exposure, hidden interval, or T-junction in its relative interior;
4. the port is tagged `PORT_EDGE` and excluded from node-owned external boundary output;
5. the regular wall body begins at exactly the same station and cross-section, with reversed orientation swapping `hL↔hR` as required.

A conservative sufficient station condition is to choose `τ_i` strictly beyond the last station at which the cross-section of half-edge `i` intersects any other clipped local footprint, including boundary contact, subject to finite edge length and the accepted exact geometry. This is a candidate construction rule, not a normative numeric margin. If no such station exists within the available edge interval, separate isolated-port decomposition is infeasible for that node configuration; do not silently clamp.

### 20.3 Exact port conformity

`Exact Port Conformity` is a separate postcondition, not implied by the interior-clearance test:

- the port segment equals the full cross-section from `−h_i^R` to `+h_i^L`;
- it is represented once in the canonical local boundary arrangement;
- no other primitive subdivides its relative interior;
- the corresponding regular-body interface uses identical exact endpoints before approved output rounding;
- any output-rounding mismatch or topology change causes controlled rejection/rollback under R-16/R-19, not repair by snapping.

A port may be tagged as a seam only when these conditions are verified. If a port is partly exposed or partly covered, the solver must return a controlled `PORT_NOT_ISOLATED`-class failure (error token is illustrative, not approved) or route the involved geometry to a separately specified joint-cluster solver.

### 20.4 Short-wall regime

For a wall edge `e=(A,B)` of length `ℓ_e`, independently computed endpoint trim requests must satisfy:

`τ_A,e + τ_B,e ≤ ℓ_e`.

The candidate contract explicitly prohibits blind clamping of either station below its accepted clearance requirement. If `τ_min,A + τ_min,B > ℓ_e`, there is no regular-body interval that satisfies both isolated junction contracts.

Permitted owner decision alternatives:

- **Strict fail-fast:** reject the topology/edit atomically with a controlled `OVERLAPPING_JUNCTIONS`-class error; preserve geometry, topology, indexes, revision and Undo state.
