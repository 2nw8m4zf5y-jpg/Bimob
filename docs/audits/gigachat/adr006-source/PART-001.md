# ADR-006 — OSNAP, Wall Join Topology, Geometric Integrity and Transactional Editing

**Рабочий документ восстановления источника. Не является историческим оригиналом ADR-006 Rev 2.1.**  
**Статус:** `RECOVERY WORKING COPY / NON-NORMATIVE / NOT APPROVED`  
**Дата создания:** 2026-12-09  
**Репозиторий:** `2nw8m4zf5y-jpg/Bimob`  
**Зафиксированная база аудита:** `f4dc2b262f322b1d0834d9ef7b7e71c11e1853ba`  
**Tree SHA из отчёта:** `4604ee12ded31498126577cc067b5dd580d59fc9`

---

## 0. Назначение и правила происхождения

Этот файл создан в рабочем окружении ассистента по материалам `NAGAPLAS / BIMOB — INDEPENDENT ENGINEERING AUDIT REPORT (V2)`.

Он **не восстанавливает дословный текст** исторического ADR-006 Rev 2.1. В исходном аудиторском отчёте прямо зафиксировано, что полный текст ADR-006 Rev 2.1 отсутствовал, а сам документ не был найден в проверенном манифесте репозитория. Поэтому:

1. Нельзя считать приведённые ниже формулировки оригинальными положениями Rev 2.1.
2. Названия и краткие описания R-07…R-29 взяты из матрицы трассируемости аудиторского отчёта.
3. Подробные математические контрпримеры считаются доказанными только для явно описанных в отчёте кандидатных правил.
4. Предложения исправлений остаются предложениями, пока владелец не утвердит их.
5. Все неизвестные нормативные значения, состояния, форматы и алгоритмы остаются `UNKNOWN` или `UNDERSPECIFIED`; они не заполняются догадками.
6. Этот документ нельзя использовать как основание для заявления о соответствии исходному ADR-006 Rev 2.1.

## 1. История и область решения

### 1.1 Подтверждённая область по названию целевого ADR

- OSNAP.
- Wall Join Topology.
- Geometric Integrity.
- Transactional Editing.
- Native/Kotlin Parity.

### 1.2 Историческая редакция

Целевая историческая редакция: `ADR-006 Rev 2.1`.

Полный оригинальный текст, включая требования `R-07…R-29` и приложения `B, D, E, F`, в использованном аудиторском источнике отсутствовал. Содержание этих приложений здесь не реконструируется.

### 1.3 Базовая версия репозитория, упомянутая в аудите

- Branch: `feature/nagaplas-foundation-001`
- Commit: `f4dc2b262f322b1d0834d9ef7b7e71c11e1853ba`
- Tree: `4604ee12ded31498126577cc067b5dd580d59fc9`

Доступ к исходникам и тестовым артефактам на этой базе в отчёте отмечен как отсутствующий. Этот документ не подтверждает состояние реализации.

## 2. Термины и нормативная модель

| Термин | Состояние |
|---|---|
| OSNAP | Название функциональной области; точное нормативное определение UNKNOWN |
| Wall | Стена; точная модель данных и инварианты UNKNOWN |
| Topology node | Узел топологии; точная структура и владение состоянием UNKNOWN |
| Incident ray / half-edge | Используется в математическом разборе как направленный луч от узла вдоль инцидентной стены; историческое нормативное определение UNKNOWN |
| JoinPolicy | Упоминается в R-12; полный набор значений и семантика UNKNOWN |
| JoinPriority | Упоминается в R-07; точная структура tuple UNKNOWN |
| Interior attachment | Упоминается в R-14 и математическом контрпримере R-18; полная нормативная семантика UNKNOWN |
| Pinned node | Упоминается в R-15; точные инварианты UNKNOWN |
| Gesture | Упоминается в R-20 и R-21; полный автомат состояний UNKNOWN |
| Canonical persistence | Упоминается в R-23; формат и правила восстановления UNKNOWN |

## 3. Реестр требований R-07…R-29

**Важно:** таблица фиксирует только то, что явно присутствует в аудиторском отчёте. Это не подмена отсутствующего нормативного текста.

| ID | Название/область из отчёта | Выявленная неопределённость или кандидатная проблема | Статус по отчёту |
|---|---|---|---|
| R-07 | JoinPriority tuple | Поля tuple и канонизация неизвестны; лексикографический строгий полный порядок сохраняется при конечных канонизированных значениях; NaN может нарушить транзитивность | Contract UNKNOWN; mathematical property PROVEN при указанных предпосылках |
| R-08 | X-junction & multi-ray topology | Кандидат C-02: обычный convex-sector miter некорректен для reflex-сектора; требуется спецификация секторов и построения границ | Candidate contradiction; implementation UNKNOWN |
| R-09 | Collinear continuation/overlap | Кандидат C-01: одного совпадения направлений и перекрытия проекций недостаточно без проверки поперечного расстояния | Candidate contradiction; implementation UNKNOWN |
| R-10 | Bevel construction | Кандидат C-03: радиальное масштабирование конечных точек bevel нарушает условия offset supporting lines | Candidate contradiction; implementation UNKNOWN |
| R-11 | OSNAP radius & hysteresis | Не определены преобразование dp→world при неравномерном масштабе/повороте и порядок разрешения равных кандидатов | UNDERSPECIFIED |
| R-12 | Level & JoinPolicy filtering | Не определена семантика касания по высоте при нулевом перекрытии | UNDERSPECIFIED |
| R-13 | Detach & explicit Attach | Кандидат C-04: риск повторного AutoJoin без атомарного исключения detached endpoints | Candidate contradiction; implementation UNKNOWN |
| R-14 | MoveWallEndpoint / MoveTopologyNode / MoveWall | Кандидат C-05: не определено атомарное разрешение связанных Interior attachments и rollback при OverconstrainedHostAxis | UNDERSPECIFIED |
| R-15 | Pinned nodes & geometry | Кандидат C-06: неясна область pin-состояния и граница между постоянным состоянием модели и параметром команды | UNDERSPECIFIED / candidate contradiction |
| R-16 | Model validation | Кандидаты C-07/C-08: граничные значения t и проверка минимального угла с учётом reflex complement | Candidate contradiction / UNDERSPECIFIED |
| R-17 | Semantic no-op | Для no-op математически требуется каноническое равенство состояния, отсутствие revision bump и undo entry; исторические критерии UNKNOWN | Contract UNKNOWN; property PROVEN as stated |
| R-18 | Node deletion & degradation | Кандидат C-09: degree должен отражать инцидентные rays/half-edges, а не только число уникальных Wall объектов | UNDERSPECIFIED; counterexample PROVEN |
| R-19 | Atomic editing & transactions | Для атомарной операции требуется all-or-nothing commit и один revision bump; исторические детали UNKNOWN | Contract UNKNOWN; property PROVEN as stated |
| R-20 | Undo/Redo & gesture rollback | Требуются точные критерии восстановления состояния и отсутствия побочных эффектов при Cancel; исторические детали UNKNOWN | Contract UNKNOWN |
| R-21 | Spatial index lifecycle | Кандидат C-10: конфликт между неизменностью индекса в активном жесте и внешней инвалидацией без abort/rebase | Candidate contradiction |
| R-22 | Visual snap indicators | Не определена синхронизация UI preview и Native commit | UNDERSPECIFIED |
| R-23 | Canonical persistence | Не определена граница Strict import и Recovery import | UNDERSPECIFIED |
| R-24 | Float64 precision parity | Кандидат C-11: `Double.compare` не является числовым равенством конечных координат для signed zero/NaN | Candidate contradiction |
| R-25 | Anchor-based group snapping | Кандидат C-12: формула смещения известна из отчёта, но tie-break правила не определены | UNDERSPECIFIED |
| R-26 | OSNAP / ORTHO / GRID priority | В отчёте указана модель строгого приоритета OSNAP > ORTHO > GRID; исторический нормативный текст UNKNOWN | Property PROVEN as stated; contract UNKNOWN |
| R-27 | T-junction & logical topology edge intervals | Не определено отношение логического half-edge к физическому trim | UNDERSPECIFIED |
| R-28 | Opening clearance | Кандидат C-13: проверка только точки attachment недостаточна; требуется проверка полного физического trim interval | UNDERSPECIFIED; counterexample PROVEN |
| R-29 | Spatial index performance & memory | Неизвестно, являются ли показатели обязательными нормативами или benchmark; Appendix E отсутствует | UNDERSPECIFIED / UNKNOWN |

## 4. Математические результаты, подтверждённые в аудиторском отчёте

Этот раздел воспроизводит только математическую суть явных кандидатных контрпримеров. Он не утверждает, что соответствующие алгоритмы присутствуют в исходном коде.

### 4.1 R-08 — Reflex sectors (candidate C-02)

