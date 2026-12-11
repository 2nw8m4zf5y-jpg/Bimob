Invalid input, arrangement inconsistency, output-rounding collapse, or postcondition failure yields a controlled error and all-or-nothing rollback. Geometry, topology, trim, spatial indexes, revision and Undo state must remain unchanged. Exact error IDs/messages and transaction mapping remain owner/source review items under R-16/R-19/R-20.

### 18.6 Minimum acceptance suite (candidate; not frozen)

- `R08-C3-01`: analytic B01 internal-chord counterexample; no internal chord in output.
- `R08-C3-02`: exact union boundary agrees with independent footprint-membership/arrangement oracle.
- `R08-C3-03`: 0°/6°/12°, X, T, L, straight k=2, same-ray duplicate and opposing rays.
- `R08-C3-04`: asymmetric half-thicknesses and reflex angular gaps.
- `R08-C3-05`: exact coincident edges; physical edge dedupe, logical IDs preserved.
- `R08-C3-06`: permutation invariance of canonical output bytes.
- `R08-C3-07`: strict invalid domain (zero/one-sided thickness, zero/negative length, zero direction, non-finite, negative dimensions) returns controlled rejection and no mutation.
- `R08-C3-08`: exact-to-binary64 output rounding collapse is rejected, not silently repaired.
- `R08-C3-09`: returned polygon is CCW, simple, has no zero-length edges and independent coverage matches U.
- `R08-C3-10`: Preview/Commit consistency for the same accepted candidate and geometry revision.

All candidate tests: `NOT EXECUTED` against NAGAPLAS source. Freeze the Master Test Register only after the requirement and oracle are approved.

### 18.7 C-02 closure conditions

C-02/R-08 can be considered contract-ready only after:
1. owner/source confirms physical wall footprint and thickness semantics;
2. owner accepts strict positive-thickness input domain or specifies boundary-graph semantics for degenerate cases;
3. numeric model, robust predicates, canonical output, approved world-space rounding error bound `E_out_max`, and rounding-failure policy are accepted;
4. host/branch/trim ownership is explicitly separated and cross-referenced to R-07/R-27;
5. independent acceptance oracle and finite test register are reviewed/frozen;
6. original ADR-006 Rev 2.1 is recovered and every clause is reconciled, or owner explicitly approves this reconstructed candidate as a new normative revision.

Until these conditions are met: `C-02 OPEN / BLOCKED — CANDIDATE CONTRACT READY FOR REVIEW, NOT APPROVED`; `Implementation Gate NOT AUTHORIZED`.

## 19. C-02 — independent review of local junction ownership and clipping (2026-12-09)

**Source:** owner-provided review challenging C-02 v3 scope. **Mode:** DESIGN ONLY. This section supplements candidate §§15–18; it does not approve or replace the historical ADR.

### 19.1 Scope correction: global footprint union is not a junction-owned contour

Candidate §18.2 defined `U=⋃P_i` using each half-edge footprint all the way to its finite endpoint `L_i`. Its exposed boundary is the boundary of the entire incident wall-footprint union. It can therefore include:
- remote wall end caps;
- exposed side/cap segments near the other endpoint of the same wall;
- interactions with other incident footprints far from N;
- geometry that should be owned by a neighboring node or regular wall body.

That set boundary is a valid physical-union semantic object, but **it is not by itself the output contract of a local junction solver**. Candidate v3's simple-polygon theorem is not a proof of node ownership, trim locality, or non-overlapping output between adjacent nodes.

### 19.2 Candidate local ownership partition

For each graph wall edge `e=(A,B)` with centerline length `ℓ_e>0`, define endpoint-owned trim stations `τ_A,e` and `τ_B,e` measured from their respective endpoints. The accepted ownership contract must require:

`τ_A,e ≥ 0`, `τ_B,e ≥ 0`, and `τ_A,e + τ_B,e ≤ ℓ_e`.

The edge is partitioned into:
- A-junction-owned interval `[0,τ_A,e]`;
- regular wall-body interval `[τ_A,e, ℓ_e−τ_B,e]`;
- B-junction-owned interval `[ℓ_e−τ_B,e, ℓ_e]`.

The exact rule that computes/limits `τ` is **UNDERSPECIFIED** and must be reconciled with R-07 join priority, R-10 trim construction, and R-27 logical edge intervals. This section does not choose midpoint, fixed-distance, or angle-dependent trim values. If requested endpoint trims conflict (`τ_A+τ_B>ℓ`), they must be resolved by an accepted deterministic contract or rejected atomically; silent overlap is prohibited.

For node `N`, each incident clipped physical primitive is:

`Q_N,e={N+s u_e+q n_e | 0≤s≤τ_N,e, −h_e^R≤q≤h_e^L}`.

`U_N=⋃_{e incident to N and join-eligible} Q_N,e` is the **bounded local physical footprint union**. Inputs from different levels/planes must already have been filtered by R-12. Non-incident wall crossings inside the local domain are not silently absorbed into this junction; they require a separate topology/intersection owner or a global physical-boundary stage.

### 19.3 Boundary fragments and interface ports

At each cut station `s=τ_N,e`, define the interface port cross-section:

`C_N,e={N+τ_N,e u_e+q n_e | −h_e^R≤q≤h_e^L}`.

The node solver's semantic output is **not a closed standalone polygon**. It is:
1. exposed physical boundary fragments of `U_N` that belong to the node's local domain;
2. the exact interface-port geometry and IDs;
3. boundary ownership labels separating node-owned external fragments from artificial cut/interface edges.

An arrangement edge is physically exposed iff exactly one of its two adjacent open sides belongs to `U_N`, under the accepted exact/robust side-membership predicate. Edges with both sides inside are internal and removed; edges with both sides outside are not boundary. Port/interface edges are tagged as seams and are not emitted as external contour. The regular wall body starts at the same port with matching cross-section; its union with the node-owned piece removes the artificial seam. Port mismatch is a contract failure, not a cosmetic gap to patch.

The node-local union `U_N` satisfies the same finite positive-thickness half-strip assumptions as §16 when all `τ_N,e>0`; therefore §16's simple-boundary result applies to the **closed clipped union including its artificial cut edges**. After excluding port seams, the node's external output is generally an open boundary-fragment graph, not a closed Jordan polygon. This is the intended distinction.

### 19.4 Adjacent-node non-overlap invariant

For every wall edge, endpoint ownership intervals must be disjoint or meet exactly at one common cut station. No positive-length centerline interval may be owned by both endpoint junction solvers. Physical cross-section ports must agree with the regular wall body and with any opposing endpoint representation after orientation reversal (`hL↔hR`).

Required invariants:
- each wall-edge parameter value belongs to at most one endpoint junction interval and at most one regular-body interval;
- endpoint intervals plus regular-body interval cover the full edge without gap;
- interface stations and port geometry are deterministic under endpoint/input permutation;
- a junction result contains no remote cap beyond its accepted trim station;
- two adjacent junction solvers do not emit overlapping external contour ownership;
- commit/preview use the same trim partition and port coordinates.

### 19.5 Architecture boundary: local arrangement vs analytic solver

The physical-union definition is a **semantic oracle**, not automatic authorization to replace the production algorithm with a full-graph Boolean Union.

Two implementation families remain possible:
- **Bounded local arrangement / union:** construct and classify only clipped incident footprints in `U_N`, remove internal edges, emit exposed fragments and ports. This still requires robust arrangement predicates, coincident-edge policy, deterministic construction, and rounding/error handling, but does not require unioning the entire graph.
