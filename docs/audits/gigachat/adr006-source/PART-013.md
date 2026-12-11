The coincident-ray policy and clearance semantics are accepted in principle; the numeric error formula remains a candidate and must not be labelled proven. The closure claim in Rev 3 is therefore **not accepted**.

### 22.5 Status

- Coincident-ray domain policy: `OWNER-PROPOSED / ACCEPTABLE SUBJECT TO ROBUST THRESHOLD PREDICATE`.
- Clearance semantics and conditional proof: `VERIFIED BY DERIVATION`, conditional on valid `E_sat_total`.
- Submitted `eps_dir` / `eps_cs` / `E_sat_total`: `REJECTED AS PROVEN BOUND; OPERATION-LEVEL DERIVATION REQUIRED`.
- Export ULP allowance: `UNDERSPECIFIED / CURRENT CLAIM NOT VALID IN GENERAL`.
- C-02/R-08: `OPEN / BLOCKED — RIGOROUS OPERATION-LEVEL SAT ERROR BOUND REQUIRED`.
- C-03/R-10: `NOT STARTED`.
- Source conformance: `UNKNOWN`; production tests: `NOT EXECUTED`; repository mutation: `NONE`; Implementation Gate: `NOT AUTHORIZED`.

## 23. C-02 — independent review of exported-geometry interval SAT verifier (2026-12-09)

**Source:** owner-provided Section 22 Extension. **Mode:** DESIGN ONLY. This is a review addendum to the recovery working copy, not a recovered or amended historical ADR-006. No implementation authorization is implied.

### 23.1 Accepted architecture

Separating candidate station generation from a deterministic verifier over the final exported binary64 vertices is sound. Once output coordinates are fixed, each coordinate is an exact represented binary64 datum; the verifier need not bound the solver's internal error to certify the geometry actually exported. The stated clearance proof using `delta_eff = d_phys + E_sat_total` remains valid if the verifier produces a rigorous interval for the exact SAT projection gap of those exported coordinates and the axis scaling is handled correctly.

The conservative interval rejection zone for near-coincident rays is also acceptable in principle. It must compute the lower bound on `|s|` as zero whenever `[s_lo,s_hi]` contains zero, and otherwise as `min(|s_lo|,|s_hi|)`. The accepted predicate must use robust interval bounds for both `c` and `s`; boundary ambiguity is rejected deterministically.

### 23.2 SAT axis completeness and separation criterion

The proposed description of “4 directions” is not sufficiently precise. For a general convex quadrilateral and a segment, the standard polygon/segment intersection candidate axes are the normals of **all four quadrilateral edges** plus the segment normal (at most five axes; duplicate/parallel axes may be deduplicated only by a deterministic exact rule). A rounded parallelogram is not guaranteed to retain only two unique edge-normal directions.

For clearance certification, the verifier must do more than evaluate an arbitrary vertex pair. For each candidate axis `a`, compute rigorous projection intervals for every port endpoint and every rectangle vertex, then outward-rounded extrema:

- `PortMin(a) = min_k dot(V_port,k, a)`;
- `PortMax(a) = max_k dot(V_port,k, a)`;
- `RectMin(a) = min_m dot(V_rect,m, a)`;
- `RectMax(a) = max_m dot(V_rect,m, a)`.

The two oriented projection gaps are `RectMin-PortMax` and `PortMin-RectMax`. A positive lower bound of at least `d_phys * norm_hi(a)` on **either** oriented gap certifies Euclidean distance at least `d_phys`, because the projection gap along any axis is a lower bound on Euclidean distance. If no candidate axis certifies the required gap, the verifier must return `NOT CERTIFIED` and the candidate must be adjusted/rejected; it must not report proven clearance. This finite axis set is a conservative certificate, not a complete exact-distance algorithm for arbitrary separated convex features; a valid candidate can therefore be rejected by the verifier.

The expression `P_exact(U,W)` for a single vertex pair is only a projection difference. It equals the set-to-set separating gap only after the pair is proven to be the correct extremal pair, or after all projections and extrema are evaluated as above. The contract must not silently select arbitrary `U,W`.

### 23.3 Exact differences and interval arithmetic preconditions

`TwoSum(U,-W)` can recover an exact two-component representation of the finite subtraction under its stated IEEE round-to-nearest assumptions, but it does not by itself certify the subsequent dot product, extrema, or norm. The implementation contract must specify:

- finite operands and no intermediate overflow; reject or use scaling if subtraction/products can overflow;
- rounding mode and whether the environment is required to remain round-to-nearest for EFTs;
- a proven `TwoProd` implementation (e.g. correctly constrained FMA residual or a specified splitter algorithm) and its overflow/subnormal preconditions, or use directed-rounding interval operations throughout;
- outward rounding for every interval endpoint, product, sum, min/max, square, square root, and `d_phys * norm_hi`;
- treatment of signed zero, subnormals, infinities, NaNs, and compiler contraction/reassociation.

The stated `norm_hi = fl_up(sqrt(fl_up(a_x^2+a_y^2)))` is valid only if each square and sum is actually rounded upward in the prescribed sequence and no overflow/underflow invalidates the interval. `fl_up` must be a defined operation, not a notation left to compiler behavior.

### 23.4 Exported primitive validity

The verifier must first validate the exported port segment and rectangle representation. In particular, the four rectangle vertices must be finite, consistently ordered, non-self-intersecting, and convex (or the contract must explicitly certify the convex hull as the intended footprint). Degenerate edges, collapsed thickness, duplicate vertices, or an unexpected topology change must produce a controlled `NOT CERTIFIED`/domain error. The physical object is the exact set specified by the output format; the verifier must use that same set, not reconstruct an ideal rectangle from `d`, `n`, `tau`, and `h`.

### 23.5 Candidate construction graph G1–G3

The DAG is useful as a reproducibility contract but is not itself a numerical proof. G1's `dx*dx + dy*dy` may overflow or underflow even when the true edge length is finite and representable; `l_comp >= l_min` does not prevent this. Require a scaled norm/hypot algorithm or reject such inputs before squaring. Specify finite checks and the exact operation sequence/compiler options.

G2's direction is correctly treated as represented, not mathematically unit. However, the verifier should derive axes from the final exported polygon edges where applicable, not rely on the pre-export direction vectors to define the final rounded footprint. G3's global `fl(N + p_loc)` is the geometry being certified; local construction and global export must be shared consistently by every primitive in the same output topology.

### 23.6 Status

- Candidate generation separated from final-output certification: `ACCEPTED ARCHITECTURE`.
- Clearance proof using an interval-certified exported-geometry gap: `VERIFIED BY DERIVATION`, conditional on valid projection intervals and axis norm bounds.
- Coincident-ray conservative interval policy: `OWNER-PROPOSED / ACCEPTABLE SUBJECT TO EXACT INTERVAL LOWER-ABS TEST`.
- SAT axis description (“4 directions”) and arbitrary pair projection: `NEEDS REVISION`; use all quadrilateral edge normals plus port normal and rigorous set projection extrema.
- EFT/interval operation graph, overflow/subnormal/compiler constraints: `UNDERSPECIFIED`.
- G1 norm overflow/underflow: `BLOCKING NUMERICAL EDGE CASE`.
- Exported convex footprint validation: `REQUIRED / NOT SPECIFIED`.
- C-02/R-08: `OPEN / BLOCKED — COMPLETE EXPORTED-SET SAT INTERVAL CERTIFICATE REQUIRED`.
- C-03/R-10: `NOT STARTED`.
- Source conformance: `UNKNOWN`; production tests: `NOT EXECUTED`; repository mutation: `NONE`; Implementation Gate: `NOT AUTHORIZED`.


### 23.7 Owner checklist review — exported geometry validation and floating-point environment (v20 candidate)

