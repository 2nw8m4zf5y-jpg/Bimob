# Recovered historical source: D1 v10.3 CORRECTIVE PATCH

**Provenance status:** RECOVERED_FROM_USER_LIBRARY  
**Source item:** `Вставленный текст(10).txt`  
**Library creation timestamp:** 2026-12-01T06:22:33Z  
**Extraction:** full text read; no continuation indicated.  
**Interpretation:** historical corrective patch, not an independently approved final contract.  
**Integrity rule:** source wording below is preserved as recovered. No normative reconciliation or silent editing has been applied.

---

Ниже — полный, чистый, самодостаточный текст NAGAPLAS — D1 CONTRACT v10.3 CORRECTIVE PATCH без служебного сопровождения и без черновых вставок (чтобы вы могли одним нажатием скопировать его и отправить аудитору).
markdown
# NAGAPLAS — D1 CONTRACT v10.3 CORRECTIVE PATCH

- **Статус документа:** `CORRECTIVE PATCH FOR INDEPENDENT APPROVAL`
- **Implementation Gate:** `BLOCKED / NOT AUTHORIZED` (C++20 код не создаётся)
- **Закрываемые пункты аудита v10.2 (п. 1–7):**
  1. **FP-контракт:** ортогональные пробы DAZ и FTZ + явные платформенные требования IEEE-754 к `std::sqrt` и флагам сборки.
  2. **I16:** инварианты конечности, запрета `NaN`/`Inf`, канонизации `-0.0 -> +0.0` для числовых компонент ключа и инъективность реестра `conflictZones`.
  3. **Углы (`atan2`):** нормативное разграничение между строгим побитовым числовым сравнением при сортировке ветвей и нетранзитивным допуском `1e-12 рад` исключительно внутри тестового предиката `semantically_equal`.
  4. **T16 (единицы и чистота входа):** точные входные координаты в метрах (`bimob::Project`), переведённые значения в миллиметрах (`× 1000.0`), чистый набор из 11 стен и явное правило граничной длины (`L_W < minSegmentLengthMm` -> reject; `L_W == 1.0 мм` -> accept).
  5. **T16 (нормативные правила присвоения ID):** детерминированные формулы назначения `NodeId` (`1..19`), `EdgeId` (`1..17`) и порядка `junctions` (`1..9`).
  6. **T16b (Diagnostic, Quarantine & Provenance Permutation Oracle):** отдельный самодостаточный тест `T16b` (50 перестановок с фиксированными сидами `std::mt19937_64` `2001..2050`), проверяющий карантинный кластер (`ClusterDiameterExceeded` + `unresolvedJunctions`), дубликат стены (`DuplicateWallId` + `duplicateWalls`) и точное переназначение `sourceInputIndices` и `originalInputIndex`.

---

## 1. [Пункт 1] FP-контракт: ортогональные пробы DAZ/FTZ и платформенное требование к `std::sqrt`

1. **Ортогональные runtime-пробы `FE_TONEAREST`, `DAZ` и `FTZ` (без изменения глобальных FPU-флагов потока):**
   ```cpp
   [[nodiscard]] inline bool check_runtime_fp_environment() noexcept {
       // 1. Динамический режим округления IEEE-754
       if (std::fegetround() != FE_TONEAREST) {
           return false;
       }
       // 2. Ортогональная проба DAZ (Denormals-Are-Zero):
       // Вход: d_min = 2^-1074 (субнормаль). Множитель: scale = 2^100 (нормальное число).
       // Точное произведение: 2^-974 — строго НОРМАЛЬНОЕ число binary64 (>= 2^-1022),
       // поэтому FTZ (обнуление субнормального выхода) на него НЕ действует.
       // При активном DAZ вход d_min обнуляется до умножения -> результат 0.0 (false).
       volatile double d_min = std::numeric_limits<double>::denorm_min(); // 2^-1074
       volatile double scale = 1267650600228229401496703205376.0;         // 2^100 (exact binary64)
       volatile double norm_prod = d_min * scale;                         // без DAZ: 2^-974 > 0.0; с DAZ: 0.0
       if (!(norm_prod > 0.0)) {
           return false;
       }
       // 3. Ортогональная проба FTZ (Flush-To-Zero):
       // Входы: min_norm = 2^-1022 и half = 0.5 — оба строго НОРМАЛЬНЫЕ числа (DAZ не действует).
       // Точное произведение: 2^-1023 — субнормаль; при активном FTZ сбрасывается в 0.0 (false).
       volatile double min_norm = std::numeric_limits<double>::min(); // 2^-1022
       volatile double half = 0.5;
       volatile double sub_out = min_norm * half;                     // без FTZ: 2^-1023 > 0.0; с FTZ: 0.0
       if (!(sub_out > 0.0)) {
           return false;
       }
       return true;
   }
   ```
   - **Доказательство ортогональности:**
     - `norm_prod = 2^-1074 * 2^100 = 2^-974 > 2^-1022 = DBL_MIN` является строго нормальным числом binary64, поэтому режим FTZ на него не действует (`norm_prod == 0.0` возникает **исключительно** при DAZ).
     - В пробе FTZ оба операнда (`2^-1022` и `0.5`) являются нормальными числами, поэтому режим DAZ на них не действует (`sub_out == 0.0` возникает **исключительно** при FTZ).
2. **Платформенные требования IEEE-754 к `std::sqrt` и компиляторам:**
   - Целевая платформа обязана обеспечивать аппаратную инструкцию квадратного корня IEEE-754 (`sqrtsd` на x86_64, `fsqrt` на ARM64), гарантирующую корректное округление `std::sqrt(double)` с ошибкой $|\delta_6| \le 0.5u$ при `FE_TONEAREST`.
   - Категорически запрещены флаги компиляции `-ffast-math`, `-funsafe-math-optimizations`, `-freciprocal-math`, `-ffp-contract=fast` и `/fp:fast`. Обязательны `-fno-fast-math -ffp-contract=off` (GCC/Clang) или `/fp:precise` (MSVC).
   - В единице трансляции `wall_topology.cpp` проверяется `static_assert(std::numeric_limits<double>::is_iec559, "IEEE-754 binary64 required");` и действует `#pragma STDC FP_CONTRACT OFF`.

---

## 2. [Пункт 2] I16: Числовые инварианты ключа и уникальность `ConflictZoneId`

1. **Инварианты числовых компонент ключа `unresolvedJunctions`:**
   - Для каждого элемента $U \in \text{result.unresolvedJunctions}$ перед формированием и сортировкой гарантируются:
     1. `std::isfinite(U.positionMm.x) && std::isfinite(U.positionMm.y) && std::isfinite(U.maxResidualMm)` (значения `NaN`, `+Inf`, `-Inf` запрещены на уровне генератора `conflictZones`; при `!hasValidPosition` координаты `positionMm` фиксируются как `{0.0, 0.0}`, а `maxResidualMm = 0.0`).
     2. Все три значения (`positionMm.x`, `positionMm.y`, `maxResidualMm`) проходят `canonical_double` (`-0.0 -> +0.0`), поэтому в `OrderedDouble` их `validityRank == 0` и `cleanValue` не содержит `-0.0`.
     3. Лексикографический компаратор `unresolvedJunctions` по кортежу:
        `(hasValidPosition, nodeId, levelScope, levelId.has_value(), levelId.value_or(""), OrderedDouble(positionMm.x), OrderedDouble(positionMm.y), kind, zoneKind, unresolvedReason.has_value(), unresolvedReason.value_or(TopologyIssueCode::InvalidOptions), OrderedDouble(maxResidualMm), involvedWallIds, involvedPairIds, zoneOrdinal, branches)`
        является строгим слабым порядком (`strict weak ordering`) на всём допустимом домене значений.
2. **Инвариант инъективности реестра `conflictZones`:**
   - Реестр `conflictZones` индексируется структурой `ConflictZoneId { ConflictZoneKind zoneKind; PairId canonicalPairId; std::uint8_t zoneOrdinal; }` с запретом вставки дубликатов `ConflictZoneId` (проверяется при генерации).
   - Каждая запись `U` в `result.unresolvedJunctions` имеет `U.involvedPairIds = { canonicalPairId }` (ровно 1 элемент) и `U.isConfirmed == false`. Так как проекция ключа сортировки на компоненты `(zoneKind, involvedPairIds, zoneOrdinal)` инъективна на множестве уникальных `ConflictZoneId`, никакие два элемента `result.unresolvedJunctions` не могут иметь равных ключей сортировки.

---

## 3. [Пункт 3] Углы (`atan2`): строгое разделение сортировки и тестового компаратора

1. **Сортировка ветвей внутри `WallJunctionEvent::branches`:**
   - Выполняется **исключительно** по точному каноническому значению IEEE-754 `double` без каких-либо допусков (строгий слабый порядок, транзитивный):
     `(OrderedDouble(branch.outgoingAngleRad), branch.wallId, branch.edgeId)`.
   - Канонизация угла при вычислении:
     ```cpp
     double dx = canonical_double(F.positionMm.x - N.positionMm.x);
     double dy = canonical_double(F.positionMm.y - N.positionMm.y);
     double raw_angle = std::atan2(dy, dx);
     if (raw_angle <= -std::numbers::pi) {
         raw_angle = std::numbers::pi;
     }
     double outgoingAngleRad = canonical_double(raw_angle); // диапазон строго (-pi, +pi], -0.0 -> +0.0
     ```
2. **Область применения углового допуска `1e-12 рад`:**
   - Круговой угловой допуск $|\operatorname{atan2}(\sin(\alpha_1 - \alpha_2), \cos(\alpha_1 - \alpha_2))| \le 10^{-12}\text{ рад}$ **категорически запрещено** использовать в ядре `build_wall_topology` для сортировки, группировки, кластеризации или дедупликации.
   - Он применяется **только** внутри вспомогательного тестового предиката `semantically_equal(lhs, rhs)` и при проверке эталонных таблиц.

---

## 4. [Пункты 4–5] T16: Единицы измерения, правила ID и чистый эталон

1. **Единицы измерения и граничная длина стены:**
   - Входная модель `bimob::Project` хранит координаты в **метрах** (`Meters`), которые на входе `build_wall_topology` умножаются на `kMetersToMillimeters = 1000.0`.
   - Граничное правило длины: стена отклоняется (`WallBelowMinLength`) **тогда и только тогда, когда** $L_W < \text{minSegmentLengthMm}$ (строгое неравенство `<`). При `minSegmentLengthMm = 1.0` стены `"Q1".."Q4"` длиной ровно `1.0 мм` (`0.001 м`) **принимаются**.
2. **Нормативные правила присвоения идентификаторов (Фаза 7):**
   - `NodeId` (`1..N`): выжившие узлы (`degree >= 1`) сортируются по возрастанию полного кортежа:
     `(levelScope, levelId.value_or(""), OrderedDouble(positionMm.x), OrderedDouble(positionMm.y), isAmbiguous, minIncidentWallId, OrderedDouble(minIncidentWallT), OrderedDouble(maxResidualMm))`, после чего получают `id = 1, 2, ..., N`.
   - `EdgeId` (`1..M`): активные рёбра сортируются по возрастанию кортежа:
     `(wallId, OrderedDouble(tStart), OrderedDouble(tEnd))`, после чего получают `id = 1, 2, ..., M`.
   - `junctions`: сортируются по возрастанию `nodeId` (`1 < 2 < 3 < 4 < 5 < 6 < 7 < 8 < 9`).
3. **Входные данные T16 (`options = default`):**
   - **Уровни (2 записи, вход в метрах -> в мм):**
     - `"L1"`: `elevation = 0.0 м` (`0.0 мм`), `height = 3.0 м` (`3000.0 мм`), `name = "Ground"`
     - `"L2"`: `elevation = 3.0 м` (`3000.0 мм`), `height = 3.0 м` (`3000.0 мм`), `name = "First"`
   - **Стены (11 записей, вход в метрах -> точные координаты в мм):**
     - `"H1"`: `(0.0, 0.0) -> (2.0, 0.0) м` = `(0, 0) -> (2000, 0) мм`, `levelId = "L1"`
     - `"H2"`: `(0.0, 1.0) -> (2.0, 1.0) м` = `(0, 1000) -> (2000, 1000) мм`, `levelId = "L1"`
     - `"H3"`: `(0.0, 2.0) -> (2.0, 2.0) м` = `(0, 2000) -> (2000, 2000) мм`, `levelId = "L1"`
     - `"V1"`: `(0.0, 0.0) -> (0.0, 2.0) м` = `(0, 0) -> (0, 2000) мм`, `levelId = "L1"`
     - `"V2"`: `(1.0, 0.0) -> (1.0, 2.0) м` = `(1000, 0) -> (1000, 2000) мм`, `levelId = "L1"`
     - `"V3"`: `(2.0, 0.0) -> (2.0, 2.0) м` = `(2000, 0) -> (2000, 2000) мм`, `levelId = "L1"`
Используйте код с осторожностью.
- "Q1": (5.0, 0.0) -> (5.001, 0.0) м = (5000, 0) -> (5001, 0) мм, levelId = "L1" (L = 1.0 мм)
- "Q2": (5.0, 0.1) -> (5.001, 0.1) м = (5000, 100) -> (5001, 100) мм, levelId = "L1" (L = 1.0 мм)
- "Q3": (5.0, 0.2) -> (5.001, 0.2) м = (5000, 200) -> (5001, 200) мм, levelId = "L1" (L = 1.0 мм)
- "Q4": (5.0, 0.3) -> (5.001, 0.3) м = (5000, 300) -> (5001, 300) мм, levelId = "L1" (L = 1.0 мм)
- "U1": (0.0, 0.0) -> (1.0, 0.0) м = (0, 0) -> (1000, 0) мм, levelId = "L2" (L = 1000.0 мм)
4. Эталонные узлы T16 (nodes, 19 записей, все maxResidualMm = 0.0, isAmbiguous = false, candidatePointsMm = {positionMm}):

id	levelScope	levelId	positionMm	degree	incidentEdgeIds	incidentWallIds	nodeToleranceLimitMm
1	SingleLevel	"L1"	(0, 0)	2	{1, 12}	{"H1", "V1"}	2e-6
2	SingleLevel	"L1"	(0, 1000)	3	{3, 12, 13}	{"H2", "V1"}	2e-6
3	SingleLevel	"L1"	(0, 2000)	2	{5, 13}	{"H3", "V1"}	2e-6
4	SingleLevel	"L1"	(1000, 0)	3	{1, 2, 14}	{"H1", "V2"}	2e-6
5	SingleLevel	"L1"	(1000, 1000)	4	{3, 4, 14, 15}	{"H2", "V2"}	2e-6
6	SingleLevel	"L1"	(1000, 2000)	3	{5, 6, 15}	{"H3", "V2"}	2e-6
7	SingleLevel	"L1"	(2000, 0)	2	{2, 16}	{"H1", "V3"}	2e-6
8	SingleLevel	"L1"	(2000, 1000)	3	{4, 16, 17}	{"H2", "V3"}	2e-6
9	SingleLevel	"L1"	(2000, 2000)	2	{6, 17}	{"H3", "V3"}	2e-6
10	SingleLevel	"L1"	(5000, 0)	1	{7}	{"Q1"}	2e-6
11	SingleLevel	"L1"	(5001, 0)	1	{7}	{"Q1"}	2e-6
12	SingleLevel	"L1"	(5000, 100)	1	{8}	{"Q2"}	2e-6
13	SingleLevel	"L1"	(5001, 100)	1	{8}	{"Q2"}	2e-6
14	SingleLevel	"L1"	(5000, 200)	1	{9}	{"Q3"}	2e-6
15	SingleLevel	"L1"	(5001, 200)	1	{9}	{"Q3"}	2e-6
16	SingleLevel	"L1"	(5000, 300)	1	{10}	{"Q4"}	2e-6
17	SingleLevel	"L1"	(5001, 300)	1	{10}	{"Q4"}	2e-6
18	SingleLevel	"L2"	(0, 0)	1	{11}	{"U1"}	2e-6
19	SingleLevel	"L2"	(1000, 0)	1	{11}	{"U1"}	2e-6

5. Эталонные рёбра T16 (edges, 17 записей, все isSubdivisionSuppressed = false):

id	wallId	startNodeId	endNodeId	startPointMm	endPointMm	tStart	tEnd	lengthMm	levelId
1	"H1"	1	4	(0, 0)	(1000, 0)	0.0	0.5	1000.0	"L1"
2	"H1"	4	7	(1000, 0)	(2000, 0)	0.5	1.0	1000.0	"L1"
3	"H2"	2	5	(0, 1000)	(1000, 1000)	0.0	0.5	1000.0	"L1"
4	"H2"	5	8	(1000, 1000)	(2000, 1000)	0.5	1.0	1000.0	"L1"
5	"H3"	3	6	(0, 2000)	(1000, 2000)	0.0	0.5	1000.0	"L1"
6	"H3"	6	9	(1000, 2000)	(2000, 2000)	0.5	1.0	1000.0	"L1"
7	"Q1"	10	11	(5000, 0)	(5001, 0)	0.0	1.0	1.0	"L1"
8	"Q2"	12	13	(5000, 100)	(5001, 100)	0.0	1.0	1.0	"L1"
9	"Q3"	14	15	(5000, 200)	(5001, 200)	0.0	1.0	1.0	"L1"
10	"Q4"	16	17	(5000, 300)	(5001, 300)	0.0	1.0	1.0	"L1"
11	"U1"	18	19	(0, 0)	(1000, 0)	0.0	1.0	1000.0	"L2"
12	"V1"	1	2	(0, 0)	(0, 1000)	0.0	0.5	1000.0	"L1"
13	"V1"	2	3	(0, 1000)	(0, 2000)	0.5	1.0	1000.0	"L1"
14	"V2"	4	5	(1000, 0)	(1000, 1000)	0.0	0.5	1000.0	"L1"
15	"V2"	5	6	(1000, 1000)	(1000, 2000)	0.5	1.0	1000.0	"L1"
16	"V3"	7	8	(2000, 0)	(2000, 1000)	0.0	0.5	1000.0	"L1"
17	"V3"	8	9	(2000, 1000)	(2000, 2000)	0.5	1.0	1000.0	"L1"

6. Эталонные стыки T16 (junctions, 9 записей, все isConfirmed = true, levelScope = SingleLevel, levelId = "L1", maxResidualMm = 0.0, unresolvedReason = std::nullopt):

nodeId	kind	involvedWallIds	involvedPairIds	branches: (edgeId, wallId, farNodeId, outgoingAngleRad, isAtWallEndpoint)
1	Corner	{"H1", "V1"}	{("H1", "V1")}	(1, "H1", 4, 0.0, true), (12, "V1", 2, +π/2, true)
2	Tee	{"H2", "V1"}	{("H2", "V1")}	(12, "V1", 1, -π/2, false), (3, "H2", 5, 0.0, true), (13, "V1", 3, +π/2, false)
3	Corner	{"H3", "V1"}	{("H3", "V1")}	(13, "V1", 2, -π/2, true), (5, "H3", 6, 0.0, true)
4	Tee	{"H1", "V2"}	{("H1", "V2")}	(2, "H1", 7, 0.0, false), (14, "V2", 5, +π/2, true), (1, "H1", 1, +π, false)
5	Cross	{"H2", "V2"}	{("H2", "V2")}	(14, "V2", 4, -π/2, false), (4, "H2", 8, 0.0, false), (15, "V2", 6, +π/2, false), (3, "H2", 2, +π, false)
6	Tee	{"H3", "V2"}	{("H3", "V2")}	(15, "V2", 5, -π/2, true), (6, "H3", 9, 0.0, false), (5, "H3", 3, +π, false)
7	Corner	{"H1", "V3"}	{("H1", "V3")}	(16, "V3", 8, +π/2, true), (2, "H1", 4, +π, true)
8	Tee	{"H2", "V3"}	{("H2", "V3")}	(16, "V3", 7, -π/2, false), (17, "V3", 9, +π/2, false), (4, "H2", 5, +π, false)
9	Corner	{"H3", "V3"}	{("H3", "V3")}	(17, "V3", 8, -π/2, true), (6, "H3", 6, +π, true)

7. Ожидаемые диагностики и статистика T16:
	• unresolvedJunctions.empty() == true, duplicateWalls.empty() == true, issues.empty() == true, summaryReport.hasErrors() == false.
	• stats: inputWallCount = 11, acceptedWallCount = 11, rejectedWallCount = 0, duplicateWallRecordCount = 0, duplicateWallGroupCount = 0, nodeCount = 19, ambiguousNodeCount = 0, edgeCount = 17, confirmedJunctionCount = 9, unresolvedJunctionCount = 0, issueCount = 0, warningCount = 0, errorCount = 0.
	• Проверка 50 перестановок (std::mt19937_64 сиды 1001..1050): semantically_equal(perm_res, base_res) == true и совпадение с таблицами §4.4–4.7.

5. [Пункт 6] Новый тест T16b: Diagnostic, Quarantine & Provenance Permutation Oracle

1. Входные данные T16b (options = default, 1 уровень, 6 записей стен в исходном порядке idx = 0..5):
	• Уровень "L1": elevation = 0.0 м, height = 3.0 м, name = "Ground".
	• idx = 0: "D1" (проигравший дубликат) — (0.0, 0.0) -> (0.002, 0.0) м = (0, 0) -> (2, 0) мм, levelId = "L1".
	• idx = 1: "D1" (победитель по ключу (x0=0, y0=0, x1=1 < 2)) — (0.0, 0.0) -> (0.001, 0.0) м = (0, 0) -> (1, 0) мм, levelId = "L1".
	• idx = 2: "C1" — (10.0, 0.0) -> (10.002, 0.0) м = (10000, 0) -> (10002, 0) мм, levelId = "L1".
	• idx = 3: "C2" — (10.0020000008, 0.0) -> (10.004, 0.0) м = (10002 + 0.8e-6, 0) -> (10004, 0) мм, levelId = "L1".
	• idx = 4: "C3" — (10.0020000016, 0.0) -> (10.006, 0.0) м = (10002 + 1.6e-6, 0) -> (10006, 0) мм, levelId = "L1".
	• idx = 5: "C4" — (10.0020000024, 0.0) -> (10.008, 0.0) м = (10002 + 2.4e-6, 0) -> (10008, 0) мм, levelId = "L1".
	• (Обоснование карантина: 4 начала стен C1..C4 образуют цепочку с шагом 0.8e-6 ≤ 1e-6 мм и диаметром 2.4e-6 мм > eps_limit = 2.0e-6 мм, что вызывает ClusterDiameterExceeded и карантин всех 4 узлов с isAmbiguous = true.)
2. Точные проверяемые ожидания T16b на базовом входе и 50 перестановках perm (сиды 2001..2050):
	• semantically_equal(perm_res, base_res) == true.
	• nodes (10 изолированных узлов, отсортированных по positionMm.x):
		• id = 1: (0, 0), isAmbiguous = false ("D1")
		• id = 2: (1, 0), isAmbiguous = false ("D1")
		• id = 3: (10000, 0), isAmbiguous = false ("C1" end)
		• id = 4: (10002, 0), isAmbiguous = true ("C1" start, карантин)
		• id = 5: (10002 + 0.8e-6, 0), isAmbiguous = true ("C2" start, карантин)
		• id = 6: (10002 + 1.6e-6, 0), isAmbiguous = true ("C3" start, карантин)
		• id = 7: (10002 + 2.4e-6, 0), isAmbiguous = true ("C4" start, карантин)
		• id = 8: (10004, 0), isAmbiguous = false ("C2" end)
		• id = 9: (10006, 0), isAmbiguous = false ("C3" end)
		• id = 10: (10008, 0), isAmbiguous = false ("C4" end)
	• edges (5 рёбер: "C1", "C2", "C3", "C4", "D1"), junctions.empty() == true.
	• unresolvedJunctions (ровно 3 записи по смежным парам ("C1","C2"), ("C2","C3"), ("C3","C4"), все с nodeId == 0, isConfirmed == false, unresolvedReason == ClusterDiameterExceeded).
	• duplicateWalls (ровно 2 записи для "D1", явно проверяется переназначение originalInputIndex):
		• duplicateWalls[0]: endMm = (1, 0), isCanonicalRepresentative == true, originalInputIndex == perm_index_of("D1_winner").
		• duplicateWalls[1]: endMm = (2, 0), isCanonicalRepresentative == false, originalInputIndex == perm_index_of("D1_loser").
	• issues (ровно 2 дедуплицированные записи, явно проверяется переназначение sourceInputIndices):
		• DuplicateWallId (Warning, affectedWallIds = {"D1"}, sourceInputIndices == sorted({perm_index_of("D1_winner"), perm_index_of("D1_loser")})).
		• ClusterDiameterExceeded (Error, affectedWallIds = {"C1", "C2", "C3", "C4"}, affectedNodeIds = {4, 5, 6, 7}, sourceInputIndices == sorted({perm_index_of("C1")..perm_index_of("C4")})).
	• stats: inputWallCount = 6, acceptedWallCount = 5, rejectedWallCount = 0, duplicateWallRecordCount = 2, duplicateWallGroupCount = 1, nodeCount = 10, ambiguousNodeCount = 4, edgeCount = 5, confirmedJunctionCount = 0, unresolvedJunctionCount = 3, issueCount = 2, warningCount = 1, errorCount = 1.

---

<FollowUp>
Отправьте этот полный текст **D1 Contract v10.3 Corrective Patch** независимому Red Team аудитору и пришлите его вердикт (или команду **`IMPLEMENTATION: AUTHORIZED`** вместе с сырыми файлами `model.hpp`, `geometry_integrity.hpp` и `CMakeLists.txt`).
</FollowUp>
