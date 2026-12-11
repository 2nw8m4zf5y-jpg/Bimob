Для любого unit direction `v`, ray `N+r v` при достаточно малом `r>0` входит в `P_i`, если `v·u_i>0`; не входит при `v·u_i<0`, поскольку longitudinal coordinate `s=r(v·u_i)` отрицателен. При `v·u_i=0` ray входит на cap в пределах соответствующей положительной half-thickness.

Следовательно, angular support каждого non-degenerate `P_i` равен closed semicircle `S_i={v∈S¹ | v·u_i≥0}`. Любые две closed semicircles на `S¹` пересекаются: расстояние между их центрами не больше `π`, а сумма радиусов дуг равна `π`. Поэтому конечное объединение `⋃S_i` connected.

**PROVEN при положительных обеих half-thicknesses.** Это ограничивает angular domain U одной связной дугой или полной окружностью; само по себе ещё не доказывает simple boundary.

### 15.3 Лемма S3 — interior(U) connected

Для любых двух half-strips `P_i,P_j`:
- если `u_j≠−u_i`, forward open half-planes `v·u_i>0` и `v·u_j>0` имеют непустое пересечение. При достаточно малом `r>0` thickness bounds и `L_i,L_j>0` не ограничивают эту общую открытую область; следовательно, `interior(P_i)∩interior(P_j)≠∅`;
- если `u_j=−u_i`, обе half-thicknesses у обоих footprints положительны. В достаточно малой окрестности N один footprint покрывает сторону `s_i>0`, другой — `s_j>0`; их lateral intervals содержат общий ненулевой интервал вокруг q=0. Поэтому `P_i∪P_j` содержит открытую окрестность N, и interiors соединяются через неё.

Значит, interior каждого footprint соединён с interior любого другого через interior(U), и `interior(U)` connected. **PROVEN при предпосылках §15.**

### 15.4 Что эти леммы НЕ закрывают

- Star-shaped и connected interior не заменяют полного доказательства, что polygonal boundary всегда один simple Jordan cycle при всех разрешённых длинах/толщинах/совпадениях.
- Не доказано отсутствие boundary graph vertex-degree>2 при всех exact multi-ray/coincident configurations.
- Не определены zero/one-sided thickness: при `hL=0` или `hR=0` angular support становится полуоткрытым/дегенеративным; при `hL=hR=0` footprint имеет нулевую площадь и side-membership boundary oracle в обычном polygonal смысле неприменим.
- `L=0`, non-finite values, exact duplicate rays и rounding-induced collapse требуют отдельной input/degeneracy policy.

### 15.5 Статус

- S1 radial/star-shaped: `PROVEN` при §15 assumptions.
- S2 connected angular support: `PROVEN` при §15 assumptions.
- S3 connected interior: `PROVEN` при §15 assumptions.
- Single simple boundary theorem: `NOT PROVEN`.
- Degenerate/one-sided thickness policy: `UNDERSPECIFIED`.
- C-02: `OPEN / BLOCKED — PROPOSAL REQUIRES REVIEW`.
- Implementation Gate: `NOT AUTHORIZED`.

**Следующее bounded действие:** доказать single-simple-boundary theorem для non-degenerate finite half-strips либо найти конкретный counterexample; отдельно определить reject/repair semantics для degenerate footprints. Никаких numeric tolerances не назначать без источника/решения владельца.

## 16. C-02 — simple-boundary theorem for the non-degenerate finite half-strip union (2026-12-09)

**Предпосылки остаются ровно §15:** конечное число finite half-strip rectangles; `L_i>0`; `h_i^L,h_i^R>0`; orthonormal `u_i,n_i`; общий `N`; exact mathematical geometry. Theorem относится к этому candidate model, не к исходному коду или историческому ADR.

### 16.1 Теорема S4

`U=⋃P_i` имеет одну простую замкнутую polygonal boundary (Jordan curve), если объединение footprints непусто и выполняются предпосылки §15.

### 16.2 Доказательство

1. По S1 (§15.1), `U` star-shaped относительно `N`. Поэтому для любого направления `θ` пересечение `U` с ray `N+r v(θ)` является одним радиальным интервалом `0≤r≤ρ(θ)` (либо только `{N}`), где `ρ(θ)` — максимальная радиальная дальность.
2. По S2 (§15.2), angular support `S={θ | ρ(θ)>0}` является объединением конечного числа closed semicircles. Любые две такие semicircles пересекаются; следовательно, `S` connected. На окружности connected closed subset — либо одна дуга, либо вся окружность.
3. Для каждого rectangle радиальная дальность `ρ_i(θ)` непрерывна на его closed semicircle: это минимум конечных ray/edge intersection bounds, включая cap endpoints. За пределами semicircle footprint не имеет положительной radial extent; extension by zero может иметь jump только на endpoint semicircle. `ρ` — верхняя envelope конечного числа таких piecewise-algebraic functions, поэтому имеет конечное число breakpoints. Внутри непрерывного участка outer boundary задаётся radial point `N+ρ(θ)v(θ)`. В каждом breakpoint значение `ρ(θ₀)` равно максимуму двух one-sided limits `ρ₋,ρ₊`: isolated higher spike невозможен, поскольку ни один footprint не имеет angular support только в одной точке.
4. В breakpoint `θ₀` boundary connector — radial segment между `ρ₋` и `ρ₊` (вне angular support соответствующий limit равен 0). Точки с радиусом ниже `min(ρ₋,ρ₊)` являются interior; точки между one-sided limits являются boundary, поскольку с одной angular side они inside, а с другой outside; точки выше `max(ρ₋,ρ₊)` находятся outside. При equal limits connector вырождается в точку.
5. Если `S=S¹`, положительные `L_i,h_i^L,h_i^R` и конечное покрытие semicircles дают uniform positive radial neighborhood of N; N interior. Sweep outer radial chain по полной окружности с radial connectors в конечных breakpoints образует closed curve.
6. Если `S` — proper arc `[θ_a,θ_b]`, outer radial chain идёт по этой дуге. В каждом endpoint breakpoint один one-sided limit равен 0, поэтому boundary connector идёт от N до endpoint radial reach. Два endpoint connectors замыкают outer chain через N.
7. Boundary points на разных rays не совпадают, кроме N. В full-circle case N не boundary; в proper-arc case только два endpoint connectors достигают N. На одном ray connector единственный и outer point является его endpoint. Поэтому полученная closed boundary curve не имеет self-intersections. Поскольку U — finite polygonal union, curve polygonal.

Следовательно, boundary является одной простой замкнутой polygonal curve. **PROVEN в точной non-degenerate finite half-strip model при §15 assumptions.**

### 16.3 Точные ограничения

- Теорема не покрывает `hL=0`, `hR=0`, обе толщины нулевые, `L=0`, non-finite inputs, tolerance snapping/collapse или rounded output.
- Теорема доказывает topology boundary математического union; она не задаёт robust arrangement implementation, canonical vertex ordering, output rounding или Native Core representation.
- Теорема не утверждает, что union boundary равна host/branch trim policy или нормативной connection ownership.
- Историческая модель physical footprint и толщин всё ещё `UNKNOWN` до восстановления оригинала/owner approval.

### 16.4 Обновлённый статус C-02

- S1 radial/star-shaped: `PROVEN`.
- S2 connected angular support: `PROVEN`.
- S3 connected interior: `PROVEN`.
- S4 one simple polygonal boundary: `PROVEN` under §15 assumptions.
- GEOS named fixtures and 500 seeded samples: `OBSERVED`, supporting but not needed for the proof.
- Degenerate-input policy and numerical implementation: `UNDERSPECIFIED`.
- Physical footprint semantics vs original ADR: `UNKNOWN`.
- C-02: `OPEN / BLOCKED — CANDIDATE MODEL MATHEMATICALLY SUPPORTED, CONTRACT NOT APPROVED`.
- C-03 / R-10: `NOT STARTED`; next only after R-08 input/degeneracy/numeric contract is fixed.
- Implementation Gate: `NOT AUTHORIZED`.

## 17. C-02 — degeneracy counterexample and candidate input policy (2026-12-09)

### 17.1 Counterexample D-01 — one-sided thickness can create a pinched boundary

Let `N=(0,0)`, `L=1` and two opposite rays:
- `P₀`: `u₀=(1,0)`, `n₀=(0,1)`, `h₀^L=1`, `h₀^R=0`; hence `P₀=[0,1]×[0,1]`.
- `P₁₈₀`: `u₁=(-1,0)`, `n₁=(0,-1)`, `h₁^L=1`, `h₁^R=0`; hence `P₁₈₀=[-1,0]×[-1,0]`.

Their intersection is exactly `{N}`. The union has two interior components and two rectangular lobes touching at N; its boundary is not one simple Jordan curve.

**PROVEN:** allowing one-sided zero thickness invalidates the simple-boundary guarantee in §16. This is not a floating-point artifact; it is an exact geometric degeneracy.

