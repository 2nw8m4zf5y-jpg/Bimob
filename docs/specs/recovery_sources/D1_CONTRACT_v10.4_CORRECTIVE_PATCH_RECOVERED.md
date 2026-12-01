# Recovered historical source: D1 v10.4 CORRECTIVE PATCH

**Provenance status:** RECOVERED_FROM_USER_LIBRARY  
**Source item:** `Вставленный текст(20261201-062718).txt`  
**Library creation timestamp:** 2026-12-01T06:27:17Z  
**Extraction:** full text read; no continuation indicated.  
**Interpretation:** historical corrective patch, not an independently approved final contract.  
**Integrity rule:** source wording below is preserved as recovered. No normative reconciliation or silent editing has been applied.

---

Аудит v10.3 полностью принят. Вердикт REJECTED (IMPLEMENTATION: BLOCKED / NOT AUTHORIZED) абсолютно справедлив. В v10.3 все математические, FP и базовые тестовые разделы получили PASS, а оставшиеся 6 пунктов (P0-01..P0-05, P1-06) касаются исключительно редакторской опечатки в C1 start / C1 end в T16b, полной таблицы рёбер T16b, полного ключа сортировки NodeId/EdgeId и чёткого разделения semantically_equal vs provenance.
Ниже — полный, чистый, самодостаточный NAGAPLAS — D1 CONTRACT v10.4 CORRECTIVE PATCH, закрывающий все 6 пунктов без единой опечатки и готовый к немедленной отправке независимому Red Team аудитору.
markdown
# NAGAPLAS — D1 CONTRACT v10.4 CORRECTIVE PATCH

- **Статус документа:** `CORRECTIVE PATCH FOR FINAL INDEPENDENT APPROVAL`
- **Implementation Gate:** `BLOCKED / NOT AUTHORIZED` (C++20 код не создаётся)
- **Закрываемые пункты аудита v10.3 (`P0-01..P0-05`, `P1-06`):**
  1. **`P0-01` (Геометрия карантина T16b):** точная фиксация состава кластера (`C1 end` на `10002`, `C2 start` на `10002 + 0.8e-6`, `C3 start` на `10002 + 1.6e-6`, `C4 start` на `10002 + 2.4e-6`; `C1 start` на `10000` вне кластера).
  2. **`P0-02` (Таблица `NodeId` в T16b):** исправление перепутанных меток `Node 3` (`C1 start`, `10000`) и `Node 4` (`C1 end`, `10002`, `isAmbiguous = true`).
  3. **`P0-03` (Полная таблица `EdgeId` в T16b):** нормативный эталон всех 5 рёбер (`id`, `wallId`, `startNodeId`, `endNodeId`, `startPointMm`, `endPointMm`, `tStart`, `tEnd`, `lengthMm`, `levelScope`, `levelId`, `isSubdivisionSuppressed`).
  4. **`P0-04` (Разделение Oracle A и Oracle B + нормативное определение `semantically_equal`):** явная спецификация `semantically_equal` (инвариантность к `originalInputIndex` и `sourceInputIndices`) и отдельного строгого предиката проверки provenance при перестановках.
  5. **`P0-05` (Доказанная инъективность ключей сортировки `NodeId` и `EdgeId`):** добавление структурного детерминированного tie-breaker (`incidentEndpoints` — отсортированный список пар `(wallId, OrderedDouble(t))` для `NodeId` и доказательство единственности `(wallId, OrderedDouble(tStart), OrderedDouble(tEnd))` для `EdgeId`).
  6. **`P1-06` (Нормативная семантика счётчиков статистики):** точные определения `inputWallCount`, `acceptedWallCount`, `rejectedWallCount`, `duplicateWallRecordCount`, `duplicateWallGroupCount` и тождество `I14`.

---

## 1. [P0-05] Доказанная уникальность (инъективность) ключей сортировки `NodeId` и `EdgeId`

1. **Полный инъективный ключ сортировки `NodeId` (`1..N`):**
   - Каждый выживший узел $N$ (`degree >= 1`) определяется непустым конечным множеством инцидентных точек на осях активных стен:
     $$\text{IncidentEndpoints}(N) = \operatorname{sort}\big(\{(W.\text{id},\ \operatorname{OrderedDouble}(t)) \mid (W, t) \in N\}\big).$$
   - По инвариантам Фаз 5–6:
     1. Каждый узел $N$ содержит хотя бы одну точку $(W, t)$ (`!IncidentEndpoints(N).empty()`).
     2. Ни одна пара $(W, t)$ не может принадлежать двум различным выжившим узлам (каждая точка на активной стене либо поглощается одним якорем, либо попадает ровно в один split-кластер, а на Фазе 7 разные точки одного узла не дублируются).
   - Следовательно, отображение $N \mapsto \text{IncidentEndpoints}(N)$ **строго инъективно** (никакие два различных узла не имеют одинакового списка `IncidentEndpoints(N)`).
   - Узлы сортируются лексикографически по полному кортежу:
     `Key(N) = (levelScope, levelId.value_or(""), OrderedDouble(positionMm.x), OrderedDouble(positionMm.y), isAmbiguous, minIncidentWallId, OrderedDouble(minIncidentWallT), OrderedDouble(maxResidualMm), IncidentEndpoints(N))`
     и получают `id = 1, 2, ..., N`.
   - **Вывод:** Поскольку последняя компонента `IncidentEndpoints(N)` уникальна для каждого узла и не зависит от порядка элементов во входном `bimob::Project`, порядок `NodeId` строго детерминирован и инвариантен к перестановкам входа.

2. **Полный инъективный ключ сортировки `EdgeId` (`1..M`):**
   - По инвариантам Фаз 3 и 6:
     1. После дедупликации по `Wall::id` (Фаза 3) все активные стены имеют попарно различные `wallId`.
     2. Для каждой активной стены $W$ точки разбиения упорядочены строго по возрастанию $0.0 = t_0 < t_1 < \dots < t_k = 1.0$ (Фаза 6, инварианты `I5`, `I6`), поэтому интервалы $[t_j, t_{j+1}]$ попарно не пересекаются и имеют различные начальные значения `tStart`.
   - Следовательно, тройка:
     `Key(E) = (E.wallId, OrderedDouble(E.tStart), OrderedDouble(E.tEnd))`
     **строго инъективна** на множестве всех рёбер графа (никакие два различных ребра не могут иметь равных `Key(E)`).
   - Рёбра сортируются по возрастанию `Key(E)` и получают `id = 1, 2, ..., M`.

---

## 2. [P1-06] Нормативная семантика счётчиков статистики стен (учёт дедупликации)

Для входного массива `project.walls` длины $K = \text{project.walls.size()}$ каждое входное описание стены $w_i$ ($i \in \{0, \dots, K-1\}$) проходит ровно одну из следующих веток классификации:

1. **`inputWallCount`:** общее число входных записей в `project.walls` ($= K$).
2. **`rejectedWallCount`:** число входных записей, отклонённых при валидации Фазы 3 по ошибкам `InvalidWallId`, `InvalidWallGeometry`, `OutOfBoundsCoordinate` или `WallBelowMinLength` (до дедупликации по `Wall::id`).
3. **Валидные записи (`validWallRecords`):** входные записи, прошедшие геометрическую и ID-валидацию Фазы 3 ($K - \text{rejectedWallCount}$). Они разбиваются на группы по одинаковому `Wall::id`:
   - Группа размера $g = 1$: 1 уникальная стена (не является дубликатом).
   - Группа размера $g \ge 2$: дублирующая группа (`DuplicateWallId`). В ней ровно **1** канонический победитель (`isCanonicalRepresentative == true`) и $(g - 1)$ отброшенных дубликатов (`isCanonicalRepresentative == false`).
4. **`acceptedWallCount`:** число **канонических активных стен**, вошедших в граф (по 1 победителю от каждой валидной группы `Wall::id`).
5. **`duplicateWallRecordCount`:** общее число записей во всех группах с $g \ge 2$ ($\sum_{g \ge 2} g$), помещённых в `result.duplicateWalls` (включая как победителей, так и проигравшие дубликаты для полной трассировки provenance).
6. **`duplicateWallGroupCount`:** число уникальных `Wall::id`, имевших $g \ge 2$ валидных записей.
7. **Число отброшенных дубликатов (не вошедших в граф):** равно $\sum_{g \ge 2} (g - 1) = \text{duplicateWallRecordCount} - \text{duplicateWallGroupCount}$.
8. **Точное балансовое тождество `I14`:**
   $$\text{inputWallCount} \equiv \text{acceptedWallCount} + \text{rejectedWallCount} + (\text{duplicateWallRecordCount} - \text{duplicateWallGroupCount}).$$

---

## 3. [P0-04] Нормативное определение `semantically_equal` и разделение Oracle A / Oracle B

1. **Нормативный контракт функции `semantically_equal(const WallTopologyResult& lhs, const WallTopologyResult& rhs)`:**
   - Возвращает `true` тогда и только тогда, когда выполнены все 8 условий:
     1. `lhs.optionsValid == rhs.optionsValid` и полное равенство всех 13 полей `lhs.stats == rhs.stats`.
     2. `lhs.nodes.size() == rhs.nodes.size()` и для каждого $i$: полное равенство всех полей (`id`, `positionMm`, `levelScope`, `levelId`, `degree`, `incidentEdgeIds`, `incidentWallIds`, `maxResidualMm`, `nodeToleranceLimitMm`, `isAmbiguous`).
     3. `lhs.edges.size() == rhs.edges.size()` и для каждого $i$: полное равенство всех полей (`id`, `wallId`, `startNodeId`, `endNodeId`, `startPointMm`, `endPointMm`, `tStart`, `tEnd`, `lengthMm`, `levelScope`, `levelId`, `isSubdivisionSuppressed`).
     4. `lhs.junctions.size() == rhs.junctions.size()` и для каждого $i$: полное равенство всех полей `WallJunctionEvent`, а для каждой ветви `branches[b]` — точное равенство `(edgeId, wallId, farNodeId, isAtWallEndpoint)` и круговой угловой допуск $|\operatorname{atan2}(\sin(\alpha_{\text{lhs}} - \alpha_{\text{rhs}}), \cos(\alpha_{\text{lhs}} - \alpha_{\text{rhs}}))| \le 10^{-12}\text{ рад}$ для `outgoingAngleRad`.
     5. `lhs.unresolvedJunctions.size() == rhs.unresolvedJunctions.size()` и для каждого $i$: полное равенство всех полей `WallJunctionEvent` (с тем же правилом для `branches`, если непусто).
     6. `lhs.duplicateWalls.size() == rhs.duplicateWalls.size()` и для каждого $i$: равенство `(wallId, startMm, endMm, levelId, isCanonicalRepresentative)` (**поле `originalInputIndex` намеренно исключено**, так как зависит от порядка входного массива).
     7. `lhs.issues.size() == rhs.issues.size()` и для каждого $i$: равенство `(code, severity, message, affectedWallIds, affectedNodeIds, affectedLevelIds)` (**поле `sourceInputIndices` намеренно исключено**, так как зависит от порядка входного массива).
     8. `lhs.summaryReport.hasErrors() == rhs.summaryReport.hasErrors()` и полное совпадение диагностик в `summaryReport` (без привязки к входным индексам).
2. **Разделение проверок в permutation-тестах (`Oracle A` и `Oracle B`):**
   - **Oracle A (Semantic & Graph Invariance):** проверяет `semantically_equal(perm_result, base_result) == true` и побитовое совпадение таблиц `nodes`, `edges`, `junctions`, `unresolvedJunctions`, `stats`.
   - **Oracle B (Explicit Provenance Re-indexing):** отдельно и явно проверяет, что для текущей перестановки `perm` все `originalInputIndex` в `duplicateWalls` и все отсортированные векторы `sourceInputIndices` в `issues` точно соответствуют новым индексам элементов в `perm` без потерь и дубликатов.

---

## 4. [P0-01, P0-02, P0-03] Исправленный полный эталон теста `T16b`

### 4.1. Входные данные `T16b` (`options = default`: `minSegmentLengthMm = 1.0`, `snapEpsilonMm = 1e-6`, `groupByLevel = true`, `runGeometryCrossCheck = true`)

- **Уровень (1 запись, в метрах -> в мм):**
  - `"L1"`: `elevation = 0.0 м` (`0.0 мм`), `height = 3.0 м` (`3000.0 мм`), `name = "Ground"`
- **Стены (6 записей в исходном порядке `idx = 0..5`, вход в метрах -> точные координаты в мм):**
  - `idx = 0` (`D1_loser`): `id = "D1"`, `(0.0, 0.0) -> (0.002, 0.0) м` = `(0, 0) -> (2, 0) мм`, `levelId = "L1"` (`L = 2.0 мм`)
  - `idx = 1` (`D1_winner`): `id = "D1"`, `(0.0, 0.0) -> (0.001, 0.0) м` = `(0, 0) -> (1, 0) мм`, `levelId = "L1"` (`L = 1.0 мм`, побеждает по ключу `x1 = 1 < 2`)
  - `idx = 2` (`C1`): `id = "C1"`, `(10.0, 0.0) -> (10.002, 0.0) м` = `(10000, 0) -> (10002, 0) мм`, `levelId = "L1"` (`L = 2.0 мм`)
  - `idx = 3` (`C2`): `id = "C2"`, `(10.0020000008, 0.0) -> (10.004, 0.0) м` = `(10002 + 0.8e-6, 0) -> (10004, 0) мм`, `levelId = "L1"`
  - `idx = 4` (`C3`): `id = "C3"`, `(10.0020000016, 0.0) -> (10.006, 0.0) м` = `(10002 + 1.6e-6, 0) -> (10006, 0) мм`, `levelId = "L1"`
  - `idx = 5` (`C4`): `id = "C4"`, `(10.0020000024, 0.0) -> (10.008, 0.0) м` = `(10002 + 2.4e-6, 0) -> (10008, 0) мм`, `levelId = "L1"`
Используйте код с осторожностью.
• Нормативное описание геометрии карантинного кластера (P0-01):
	• Quarantine cluster consists of the endpoint of C1 (X = 10002 mm) and the starting endpoints of C2, C3, and C4 (X = 10002 + 0.8e-6 mm, 10002 + 1.6e-6 mm, 10002 + 2.4e-6 mm).
	• C1 start at X = 10000 mm is 2 mm away and lies outside the cluster.
	• Neighboring step distance is 0.8e-6 mm <= snapEpsilonMm (1.0e-6 mm), forming a single connected component of diameter 3 * 0.8e-6 = 2.4e-6 mm > eps_limit (2.0e-6 mm), triggering ClusterDiameterExceeded and quarantining all 4 endpoints (Node 4, Node 5, Node 6, Node 7 with isAmbiguous = true).

4.2. Полная эталонная таблица узлов T16b (nodes, 10 записей, P0-02)

Все узлы имеют levelScope = SingleLevel, levelId = "L1", degree = 1, maxResidualMm = 0.0, nodeToleranceLimitMm = 2e-6, candidatePointsMm = {positionMm}:

id	positionMm	Принадлежность (endpoint)	incidentEdgeIds	incidentWallIds	isAmbiguous
1	(0, 0)	D1 start (t = 0.0)	{5}	{"D1"}	false
2	(1, 0)	D1 end (t = 1.0)	{5}	{"D1"}	false
3	(10000, 0)	C1 start (t = 0.0)	{1}	{"C1"}	false
4	(10002, 0)	C1 end (t = 1.0)	{1}	{"C1"}	true
5	(10002 + 0.8e-6, 0)	C2 start (t = 0.0)	{2}	{"C2"}	true
6	(10002 + 1.6e-6, 0)	C3 start (t = 0.0)	{3}	{"C3"}	true
7	(10002 + 2.4e-6, 0)	C4 start (t = 0.0)	{4}	{"C4"}	true
8	(10004, 0)	C2 end (t = 1.0)	{2}	{"C2"}	false
9	(10006, 0)	C3 end (t = 1.0)	{3}	{"C3"}	false
10	(10008, 0)	C4 end (t = 1.0)	{4}	{"C4"}	false


4.3. Полная эталонная таблица рёбер T16b (edges, 5 записей, P0-03)

Сортировка по (wallId, tStart, tEnd): "C1" < "C2" < "C3" < "C4" < "D1". Все рёбра имеют levelScope = SingleLevel, levelId = "L1", tStart = 0.0, tEnd = 1.0, isSubdivisionSuppressed = false:

id	wallId	startNodeId	endNodeId	startPointMm	endPointMm	tStart	tEnd	lengthMm	isSubdivisionSuppressed
1	"C1"	3	4	(10000, 0)	(10002, 0)	0.0	1.0	2.0	false
2	"C2"	5	8	(10002 + 0.8e-6, 0)	(10004, 0)	0.0	1.0	2.0 - 0.8e-6	false
3	"C3"	6	9	(10002 + 1.6e-6, 0)	(10006, 0)	0.0	1.0	4.0 - 1.6e-6	false
4	"C4"	7	10	(10002 + 2.4e-6, 0)	(10008, 0)	0.0	1.0	6.0 - 2.4e-6	false
5	"D1"	1	2	(0, 0)	(1, 0)	0.0	1.0	1.0	false


4.4. Эталон junctions, unresolvedJunctions, duplicateWalls, issues и stats в T16b

• junctions: пусто (0 записей; карантин не создаёт подтверждённых стыков).
• unresolvedJunctions (3 записи, отсортированные по involvedPairIds):
	1. involvedPairIds = {("C1", "C2")}, involvedWallIds = {"C1", "C2"}, nodeId = 0, isConfirmed = false, unresolvedReason = ClusterDiameterExceeded, levelScope = SingleLevel, levelId = "L1", branches = {}.
	2. involvedPairIds = {("C2", "C3")}, involvedWallIds = {"C2", "C3"}, nodeId = 0, isConfirmed = false, unresolvedReason = ClusterDiameterExceeded, levelScope = SingleLevel, levelId = "L1", branches = {}.
	3. involvedPairIds = {("C3", "C4")}, involvedWallIds = {"C3", "C4"}, nodeId = 0, isConfirmed = false, unresolvedReason = ClusterDiameterExceeded, levelScope = SingleLevel, levelId = "L1", branches = {}.
• duplicateWalls (2 записи, отсортированные по (wallId, x0, y0, x1, y1)):
	• duplicateWalls[0]: wallId = "D1", startMm = (0, 0), endMm = (1, 0), levelId = "L1", isCanonicalRepresentative = true, originalInputIndex == perm_index_of("D1_winner").
	• duplicateWalls[1]: wallId = "D1", startMm = (0, 0), endMm = (2, 0), levelId = "L1", isCanonicalRepresentative = false, originalInputIndex == perm_index_of("D1_loser").
• issues (2 дедуплицированные записи, отсортированные по (code, severity, affectedWallIds)):
	1. code = DuplicateWallId, severity = Warning, affectedWallIds = {"D1"}, affectedNodeIds = {}, affectedLevelIds = {}, sourceInputIndices == sorted({perm_index_of("D1_winner"), perm_index_of("D1_loser")}).
	2. code = ClusterDiameterExceeded, severity = Error, affectedWallIds = {"C1", "C2", "C3", "C4"}, affectedNodeIds = {4, 5, 6, 7}, affectedLevelIds = {}, sourceInputIndices == sorted({perm_index_of("C1"), perm_index_of("C2"), perm_index_of("C3"), perm_index_of("C4")}).
• stats (все 13 счётчиков, согласованных с тождеством I14 6 == 5 + 0 + (2 - 1)):
	• inputWallCount = 6, acceptedWallCount = 5, rejectedWallCount = 0
	• duplicateWallRecordCount = 2, duplicateWallGroupCount = 1
	• nodeCount = 10, ambiguousNodeCount = 4, edgeCount = 5
	• confirmedJunctionCount = 0, unresolvedJunctionCount = 3
	• issueCount = 2, warningCount = 1, errorCount = 1

---

<FollowUp>
Передайте этот полный текст **D1 Contract v10.4 Corrective Patch** независимому Red Team аудитору и пришлите его вердикт (или команду **`IMPLEMENTATION: AUTHORIZED`** вместе с сырыми файлами `model.hpp`, `geometry_integrity.hpp` и `CMakeLists.txt`).
</FollowUp>
