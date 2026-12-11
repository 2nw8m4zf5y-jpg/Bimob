- rounding/canonicalization output coordinates;
- критерии collapse/near-degenerate features;
- deterministic tie-break для одинаковых геометрических events;
- cross-platform reproducibility scope.

Угловая сортировка через `atan2` не является обязательной частью union boundary extraction. Это позволяет не использовать `theta≈π` как универсальный переключатель convex/reflex cap. Однако ray duplicate/near-duplicate policy, min-feature threshold и numeric tolerance остаются `OWNER/SOURCE DECISION REQUIRED`; exact polygon union не решает автоматически семантику topology merging.

### 13.6 R-08 acceptance obligations — кандидат, не frozen test register

- `R08-15` — primitive footprint oracle: каждая wall side/cap соответствует заданным half-thickness и longitudinal extent.
- `R08-16` — B01/A2 counterexample: внутреннюю хорду нельзя сохранить как exposed boundary.
- `R08-17` — k=0, k=1, k=2; opposing straight rays; same-direction duplicate/overlap; заданная policy должна корректно определять boundary graph без предположения о minimum k=3.
- `R08-18` — X/T/L/multi-ray: boundary union не теряет exposed parts и не сохраняет internal edges.
- `R08-19` — asymmetric half-thicknesses, в том числе reflex gap; oracle сравнивает physical union, а не секторный miter.
- `R08-20` — coincident/overlapping footprint edges: нет дублированных boundary segments и order-dependent output.
- `R08-21` — near-parallel and near-coincident inputs: ни silent collapse, ни invented merge без принятой tolerance policy.
- `R08-22` — zero/negative/non-finite length/thickness: поведение соответствует явно утверждённой input validation policy.
- `R08-23` — vertex touch / pinch / boundary graph degree>2: результат не насильно сериализуется как simple polygon без явной policy.
- `R08-24` — independent coverage oracle: сравнение membership/area/edges of `U` and returned boundary; oracle не повторяет production arrangement implementation.
- `R08-25` — permutation invariance: перестановка incident half-edges и wall input order не меняет canonical boundary representation.
- `R08-26` — preview/commit: одна и та же candidate physical union и boundary либо preview явно invalidated до commit.

Все перечисленные тесты: `SPECIFIED AS CANDIDATE / NOT EXECUTED`. Численные thresholds не назначены.

### 13.7 C-02 dependency and status

- B01 internal-chord counterexample: `PROVEN` для указанного кандидата.
- Physical-union boundary direction: `PROPOSED`, математически обоснован на уровне определения exposed boundary.
- Polygon arrangement implementation and robust predicates: `UNDERSPECIFIED`.
- Boundary graph topology / simple-polygon requirement: `OWNER/SOURCE DECISION REQUIRED`.
- Wall footprint / asymmetric thickness semantics against original ADR: `UNKNOWN`.
- Host/branch/trim ownership: separate contract dependency; not solved by geometric union.
- R08-15…R08-26: `NOT EXECUTED`.
- Source conformance: `UNKNOWN`.
- C-02: `OPEN / BLOCKED — PROPOSAL REQUIRES REVIEW`.
- C-03 / R-10: `NOT STARTED`; bevel work must use the accepted physical boundary model, not the rejected A2/C1 chord.
- Implementation Gate: `NOT AUTHORIZED`.

**Следующее bounded действие:** проверить proposed `U=⋃P_i` модель на независимых конкретных fixtures (включая B01, 0°/6°/12°, X-node, straight k=2, coincident rays, pinch case), затем сформулировать exact boundary graph output contract и его numeric assumptions. До этого R-08 не объявлять закрытым.

## 14. C-02 exploratory geometry checks — GEOS reference union (2026-12-09)

**Purpose:** exploratory falsification of the proposed footprint-union direction before specifying the full exact oracle. This is not a NAGAPLAS production test, not a normative acceptance suite, and not independent verification of source code.

### 14.1 Environment and method

- Geometry engine observed: Shapely `2.1.2`, GEOS `3.13.1`.
- Model: finite half-strip rectangles with `L=10` for named fixtures; positive symmetric half-widths `0.1`, except B01 fixture below.
- Boundary generation: GEOS polygon union.
- Separate sampled membership check: direct per-primitive projection checks (`s=u·(p−N)`, `q=n·(p−N)`) compared with GEOS union membership at grid-cell centers. This is a different membership procedure, but remains finite sampling and shares floating-point inputs.

### 14.2 B01 chord fixture

- P1: ray `0°`, `hL=1.0`, `hR=0.1`, `L=10`.
- P2: ray `170°`, `hL=hR=0.01`, `L=10`.
- `C_i=(0,1)`; `C_next=(0.0017364817766693029, 0.00984807753012208)` (right-normal offset of the 170° ray).
- Chord length: `0.9901534451486577`.
- Direct primitive-membership check: chord midpoint is covered by P1 and by U.
- GEOS observation: chord intersection with `U.boundary` has length `0`; the chord's interior length is covered by U.

Result: `OBSERVED / EXPLORATORY PASS` for the expected internal-edge behavior. The analytic convexity argument in §13.1 remains the proof; GEOS is supporting evidence only.

### 14.3 Named topology fixtures

For `0°/6°/12°`, X (`0°/90°/180°/270°`), straight `k=2` (`0°/180°`), and duplicate same-ray (`0°/0°`) finite footprints:
- GEOS union was valid in each case;
- returned boundary was a simple LineString in each observed case;
- all permutations of the supplied rays produced symmetric-difference area `0` against the baseline union;
- a 160×160 grid of cell-center samples per fixture (25,600 points each; 102,400 total) had zero membership mismatches between GEOS union and direct per-footprint projection classification.

### 14.4 Fixed-seed exploratory sample

A deterministic seed `20261209` generated 500 finite positive-thickness configurations (`k=1…8`, `L∈[1,10]`, each half-width in `[0.01,0.5]`). GEOS returned valid unions with simple boundaries in all 500 observed samples.

**Limit:** this finite sample does not prove that every permitted configuration has a simple boundary. It does show that the named standard fixtures and this sample did not reproduce a pinch/non-simple case under strictly positive widths and finite rectangles. Degenerate widths, zero lengths, exact coincident/overlapping edges, and tolerance-induced collapse remain untested.

### 14.5 Evidence classification

- B01 chord lies inside P1 under the stated assumptions: `PROVEN` by §13.1.
- GEOS union behavior on named fixtures and seeded sample: `OBSERVED`.
- Direct sampled membership agreement: `OBSERVED`, not a full coverage proof.
- Exact arrangement correctness, cross-platform determinism, source conformance: `UNKNOWN / NOT VERIFIED`.
- Production tests: `NOT EXECUTED`.
- C-02 status: `OPEN / BLOCKED — PROPOSAL REQUIRES REVIEW`.

### 14.6 Next bounded action

Investigate whether strictly positive half-thickness and positive finite length are sufficient to guarantee connected interior and a single simple boundary for the defined rectangle-union model; if not, produce a concrete counterexample. Separately test zero/one-sided thickness, zero-length input, exact duplicate rays, and vertex-touch cases. Keep numeric regularization and topology merging as separate owner/source decisions.

## 15. C-02 — доказуемые свойства non-degenerate half-strip model (2026-12-09)

**Предпосылки:** конечное число footprints `P_i` из §13.2; `L_i>0`; `h_i^L>0` и `h_i^R>0`; `u_i,n_i` ортонормированы; общий node `N`; математическая геометрия без округления. Эти свойства не утверждают, что предпосылки совпадают с историческим ADR.

### 15.1 Лемма S1 — radial/star-shaped property

Для любого `x=N+s u_i+q n_i ∈ P_i` и `λ∈[0,1]`:

`N+λ(x−N)=N+(λs)u_i+(λq)n_i`.

Так как `0≤s≤L_i`, то `0≤λs≤L_i`; так как `−h_i^R≤q≤h_i^L` и обе границы включают 0, то `−h_i^R≤λq≤h_i^L`. Следовательно, отрезок `N→x` целиком лежит в `P_i`.

Каждый `P_i` star-shaped относительно `N`; их объединение `U` также star-shaped относительно общего `N`. **PROVEN при предпосылках §15.**

### 15.2 Лемма S2 — angular support connected

