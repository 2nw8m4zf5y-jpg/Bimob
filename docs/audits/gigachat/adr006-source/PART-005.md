### 12.2 Обязательные общие acceptance properties

До нормативного принятия соответствующих R-разделов контракт должен определять и проверять:

1. **Permutation invariance:** перестановка входных стен/лучей не меняет канонический результат соединения, кроме явно разрешённых owner-controlled tie-breaks.
2. **Atomic failure:** ошибка любого шага join/edit не оставляет частично обновлённые geometry, topology, indexes, revision или Undo state.
3. **No-op stability:** повтор операции, не меняющей каноническое состояние, не создаёт лишний revision/Undo entry.
4. **Edit reversibility:** Undo возвращает предыдущее каноническое состояние; Redo возвращает committed состояние; Cancel gesture возвращает исходное состояние.
5. **Persistence round-trip:** save/load сохраняет IDs, topology, constraints, detach/pin state и канонические параметры в пределах утверждённой модели.
6. **Incremental/full equivalence:** локальный пересчёт даёт тот же канонический результат, что независимый полный rebuild на том же входном состоянии.
7. **Independent integrity oracle:** проверяет допустимые пересечения, нулевые/отрицательные длины, ссылочную целостность, physical footprint/trim, openings и разрешённые junction cases; oracle не должен просто повторять production algorithm.
8. **Preview/commit consistency:** target и результат, показанные пользователю в preview, совпадают с фактически committed результатом либо preview явно инвалидируется до commit.

### 12.3 Решения, которые нельзя молча назначить

Следующие параметры/политики остаются `OWNER DECISION REQUIRED` либо `SOURCE REQUIRED`:
- численные angle, snap, hysteresis, miter/bevel и clearance thresholds;
- точный JoinPriority tuple и смысл «основной» стены;
- допустимые cross-level/layer joins и vertical overlap semantics;
- canonical representation topology/trim/pin/detach;
- политика rollback vs persistent error state;
- границы gesture/coalescing и revision semantics;
- performance targets из отсутствующего Appendix E;
- исторические формулировки и ID из оригинального ADR-006 Rev 2.1.

### 12.4 Статус дополнения

| Область | Статус |
|---|---|
| Пункты владельца 7–23 внесены в рабочую копию | `RECORDED / TRACEABLE` |
| Сопоставление с R-07…R-23 | `PROPOSED MAPPING` |
| Нормативное утверждение | `NOT APPROVED` |
| Сверка с историческим ADR-006 Rev 2.1 | `BLOCKED — ORIGINAL NOT RECOVERED` |
| Source conformance | `UNKNOWN` |
| Test execution | `NOT EXECUTED` |
| Repository mutation | `NONE` |
| Implementation Gate | `NOT AUTHORIZED` |


## 13. C-02 / R-08 — следующий кандидат: внешняя граница объединения физических footprints (2026-12-09)

**Основание:** продолжение независимого математического review C-02 после отклонения Rev 2.2-CANDIDATE-2. Используются только явно заданные ниже кандидатные предпосылки и контрпримеры; исходный код не доступен и не проверялся.
**Статус:** `PROPOSED / DESIGN ONLY / NOT APPROVED`.
**Нормативный источник:** исторический ADR-006 Rev 2.1 по-прежнему не восстановлен. Этот раздел не является его цитатой или заменой.

### 13.1 Почему секторные cap/miter-формулы не должны быть исходным способом построения границы

Кандидатные C1/A2-формулы пытались соединить локальные точки соседних offset-линий прямым ребром. Но принадлежность ребра сектору сама по себе не доказывает, что оно лежит на внешней границе физического материала.

Для уже зарегистрированного B01-примера `N=(0,0)`, луча `0°` и `170°`, `h_i^L=1.0`, `h_{i+1}^R=0.01`, точки `C_i=(0,1)` и `C_{i+1}≈(0.001736,0.009848)` дают хорду, которая целиком лежит внутри первой wall strip (её открытая часть имеет `x>0` и `0<y<1`). Поскольку strip выпуклая, весь отрезок между этими точками находится внутри неё. Следовательно, эта хорда не может быть внешней границей объединения стен.

**PROVEN при указанных геометрических предпосылках:** кандидатная хорда является внутренним ребром объединения, а не exposed boundary. Проблема не устраняется одним изменением bevel/miter threshold.

### 13.2 Кандидатная физическая модель

Для каждого incident directed half-edge `i` от общего узла `N` заданы:
- направленный unit vector `u_i`;
- левый unit normal `n_i`;
- левая и правая half-thickness `h_i^L ≥ 0`, `h_i^R ≥ 0`;
- конечная длина `L_i > 0` для finite wall primitive либо `L_i=+∞` только для математического локального ray model.

Кандидатный footprint конечной wall half-edge:

`P_i = { N + s u_i + q n_i | 0 ≤ s ≤ L_i, -h_i^R ≤ q ≤ h_i^L }`.

Для математического ray-моделя верхняя граница `s≤L_i` заменяется `s≥0`. Wall, проходящая через node, представляется двумя directed half-edges с одним wall identity; это не создаёт автоматически два независимых Wall объекта.

Физическая область соединения определяется как:

`U = ⋃ᵢ P_i`.

Кандидатная внешняя граница — `∂U`, извлечённая из polygonal union всех footprints. Junction topology (Node/half-edge/Wall IDs, host/branch priority, trim ownership) остаётся отдельной логической моделью и не выводится только из polygon union.

**Ключевое следствие:** R-08 не выбирает произвольный cap для каждого углового сектора. Он должен выдавать exposed boundary физического объединения. Внутренние перекрывающиеся edges удаляются как внутренние; все внешние части footprint сохраняются.

### 13.3 Кандидатное правило извлечения exposed boundary

1. Построить footprints по принятой wall geometry и thickness semantics.
2. Создать planar arrangement из всех footprint edges и их пересечений; разбить исходные edges на атомарные сегменты в местах пересечений и совпадений.
3. Для каждого атомарного сегмента определить принадлежность `U` на двух его открытых сторонах независимым robust point/face classification.
4. Сохранить сегмент как boundary edge только если ровно одна из двух сторон принадлежит `U`. Если обе стороны внутри — сегмент internal и исключается. Если обе снаружи — сегмент не является границей union.
5. Детерминированно объединить совпадающие атомарные сегменты, сохранить каноническую ориентацию (interior on left) и построить boundary graph.
6. Сшивать сегменты в cycles/paths только по явно заданной vertex-incidence policy; не предполагать заранее, что результат всегда один простой polygon.
7. Проверить полученную boundary graph независимым integrity oracle и сравнить с `U`.

Пункт 3 не может использовать production join output как oracle. Иначе polygon-union builder проверял бы сам себя, что является способом получить зелёный тест, а не доказательство.

### 13.4 Границы доказательства и обязательные ограничения

**PROVEN (при корректном arrangement и точной классификации сторон):** правило «ровно одна сторона атомарного сегмента принадлежит U» определяет exposed boundary сегменты polygon union и исключает внутренние edges. Это следует из определения границы объединения областей.

**PROVEN:** каждый `P_i` звёздно-выпуклый относительно `N` при указанной параметризации; для любого `x∈P_i` отрезок `N→x` остаётся в `P_i`. Поэтому `U` также star-shaped относительно `N` как объединение таких footprints с общей точкой.

**НЕ ДОКАЗАНО / не следует из этого:**
- что boundary graph всегда является одним простым CCW polygon;
- что boundary graph не имеет vertex-touch/pinch cases;
- что физическая граница совпадает с логическим trim/host policy;
- что любой output можно без потерь представить текущим Native Core data model;
- что Float64 implementation даст точные arrangement predicates или cross-platform bitwise equality;
- что выбранная wall footprint model является исторически нормативной моделью ADR-006.

Если потребитель требует один simple polygon, контракт обязан отдельно определить regularization/degenerate handling либо controlled rejection. Нельзя молча склеивать касающиеся boundary cycles или удалять малые features.

### 13.5 Численная модель — обязательный открытый пункт

Для arrangement необходимо явно определить:
- как `u_i/n_i` и wall corners вычисляются из исходных координат;
- единицы толщин и длины;
- exact/robust predicates для edge intersection, collinearity и side-of-edge;
- обработку coincident edges и vertex-on-edge;
