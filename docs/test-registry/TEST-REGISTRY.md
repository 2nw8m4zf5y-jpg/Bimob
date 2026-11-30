# NAGAPLAS Test Registry

**Document ID:** `NAGAPLAS-TEST-REGISTRY`
**Version:** `1.0.3`
**Status:** `DRAFT`
**Created from:** v1.0.5 Delta rev 12 (final)
**Machine validation:** `NOT_RUN`

> **Integrity statement:** Реестр создан из подтверждённых Test Definitions, контрактных и проектных реконструкций, помеченных `definition_origin`. `REGISTERED`, `VALID`, `APPROVED`, `PASS` — четыре разных понятия. Все 6 Full Definitions — `NOT_VALIDATED`. Все 5 Category Markers — не Test ID. Reconstruction Placeholders — 0. `source_inventory.verification_status: UNVERIFIED`. `source_id_reconciliation.records: []`. Machine validation не выполнялась. Ни одного PASS или APPROVED не присвоено.

---

## §1. Purpose

Test Registry — единственный источник истины для Test Definitions, Test Execution Records, Evidence, Definition Validation Results, Approval Records, Source ID Reconciliation и Mapping Documents.

---

## §2. Registration Rules

| Объект | Правило |
|---|---|
| Full Definition | Полное определение теста |
| Reconstruction Placeholder | Конкретный восстановленный Test ID, без полного определения |
| Category Marker | Маркер категории, не Test ID |
| Test ID | Уникален, неизменяем, повторно не используется |
| `NOT_REGISTERED` | Не означает, что тест существует в готовом виде |
| `NOT_VALIDATED` | Определение не прошло проверку |
| `VALID` | Только при наличии matching Validation Record |
| `APPROVED` | Только при наличии matching Approval Record |
| `PASS` | Только при наличии Execution Record с PASS и VERIFIED Evidence |

**R-01.** Definition ≠ Execution.
**R-02.** Placeholder не проходит Schema Validation как Full Definition.
**R-03.** `REGISTERED` ≠ `VALID` ≠ `APPROVED` ≠ `PASS`.
**R-04.** Трассируемость через `traceability`.
**R-05.** Изменение смысла теста → новая версия Definition.
**R-06.** `VALID` требует matching Definition Validation Result.
**R-07.** `APPROVED` требует matching Approval Record.
**R-08.** Cross-reference resolution — отдельный Integrity слой.
**R-09.** Все вложенные объекты — `additionalProperties: false`.
**R-10.** `PASS` требует ≥1 VERIFIED Evidence.
**R-11.** Все Evidence при `PASS` обязательны.
**R-12.** Validation/Approval Record привязаны к `definition_version`.
**R-13.** `COMPLETE` требует disposition для каждого recovered ID.
**R-14.** Disposition определяет reconciled status, не unresolved.
**R-15.** Source Inventory IDs ≡ Reconciliation IDs при `COMPLETE`.
**R-16.** Три типа объектов взаимно исключающие.
**R-17.** Один Source ID → ровно один канонический Registry ID.

---

## §3. Definition Origin

| Значение | Смысл |
|---|---|
| `SOURCE_DERIVED` | Из проверенного оригинала |
| `CONTRACT_DERIVED` | Из CR, связанного с источником |
| `PROJECT_DESIGNED` | Создан как проектное решение |
| `RECONSTRUCTED_FROM_CONVERSATION` | Восстановлен из переписки |

---

## §4. Object Types (взаимно исключающие)

| Тип | `registration_status` | Считается в |
|---|---|---|
| Full Definition | `REGISTERED` | `registered_full_count` |
| Reconstruction Placeholder | `RECONSTRUCTION_PLACEHOLDER` | `reconstruction_placeholder_count` |
| Category Marker | `NOT_REGISTERED` | `placeholder_category_count` |

Один объект — ровно один тип. `oneOf` в Schema.

---

## §5. Validation Governance

`validation_status`: `NOT_VALIDATED | VALID | INVALID | INCOMPLETE`.
`VALID` требует matching Validation Record с тем же `definition_version`.

---

## §6. Approval Governance

`approval_status: APPROVED` требует matching Approval Record с тем же `definition_version`.

---

## §6a. Registry Integrity Rules

### §6a.1 External Reference Resolution (F-REG-15, F-REG-20, F-REG-23)

`critical_refs` matching требует однозначного разрешения. BV-16, BV-17.

### §6a.2 Evidence Link Integrity (F-REG-18)

Для любого Execution с `PASS` все Evidence обязательны. Все должны быть `VERIFIED`. BV-06, BV-09, BV-10, BV-11.

### §6a.3 Version Consistency (F-REG-19)

Validation и Approval Records привязаны к `definition_version`. При изменении Definition старые Records сохраняются в истории, не применяются к текущей версии.

### §6a.4 Count Reconciliation (F-REG-17, F-REG-21, F-REG-24, F-REG-28, F-REG-29, F-REG-30, F-REG-32, F-VAL-10, F-VAL-11, F-VAL-13, F-VAL-14)

**`source_inventory`:**
- `inventory_type: TEST_ID_INVENTORY` — обязательно. Feature Inventory не может быть использован.
- `verification_status: UNVERIFIED | VERIFIED | MISMATCH`.
- `VERIFIED` требует реальный source document, checksum, verified_at, verified_by.
- `source_document_format: NOT_AVAILABLE` — только при `UNVERIFIED`.
- `source_document_ref: NOT_RECOVERED` — маркер отсутствия, не URI.

**Метрики:**
- `registered_full_count` — физические Full Definitions.
- `reconstruction_placeholder_count` — физические Reconstruction Placeholders.
- `placeholder_category_count` — физические Category Markers.
- `recovered_test_id_count` — unique source IDs с подтверждённой идентичностью: REGISTERED или RECONSTRUCTED с PLACEHOLDER_CREATED/FULL_DEFINITION_CREATED. SOURCE_MAPPED_ONLY не recovered.
- `unreconciled_estimate = max(0, claimed_count - reconciled_source_id_count)` — arithmetic planning estimate.
- `reconciled_source_id_count` — computed: unique source IDs с валидным disposition.

**Disposition semantics:**
- `DEFERRED`, `EXCLUDED_WITH_APPROVAL` — reconciled, не recovered.
- `SOURCE_MAPPED_ONLY` — reconciled, не recovered.

**Один Source ID → ровно один канонический Registry ID.** Конфликтующие mapping — BV-29.

**COMPLETE требует:**
- `source_inventory.verification_status: VERIFIED`;
- Set(Source Inventory IDs) ≡ Set(Reconciliation IDs);
- Нет extra IDs, нет duplicates;
- Все dispositions валидны (BV-20…BV-29);
- Каждый recovered ID имеет explicit disposition.

### §6a.5 Blocking Integrity Violations (BV-01…BV-29)

| ID | Violation |
|---|---|
| BV-01 | Duplicate `test_id` |
| BV-02 | Evidence → несуществующий Execution |
| BV-03 | Execution → несуществующее Evidence |
| BV-04 | `test_id` mismatch Evidence/Execution |
| BV-05 | `execution_id` mismatch Evidence/Execution |
| BV-06 | `PASS` без Evidence |
| BV-07 | Duplicate `evidence_id` |
| BV-08 | Evidence привязан к нескольким Execution |
| BV-09 | `HASH_MISMATCH` mandatory Evidence |
| BV-10 | `MISSING` mandatory Evidence |
| BV-11 | `UNAVAILABLE` mandatory Evidence |
| BV-12 | Version mismatch Definition/Validation |
| BV-13 | Version mismatch Definition/Approval |
| BV-14 | Некорректный Approval Record |
| BV-15 | `critical_refs: []` при наличии `contract_refs`/`pilot_refs` |
| BV-16 | `critical_refs` не разрешается однозначно |
| BV-17 | Дубликаты в `critical_refs` |
| BV-18 | Отсутствие обязательного Test ID после COMPLETE |
| BV-19 | SI-01…SI-35 нарушение |
| BV-20 | `SOURCE_ID_DISPOSITION_INVALID` (7 триггеров) |
| BV-21 | `DEFERRED_WITHOUT_JUSTIFICATION` |
| BV-22 | `EXCLUDED_APPROVAL_INVALID` |
| BV-23 | `RECONSTRUCTED_MAPPING_INVALID` |
| BV-24 | `RECONSTRUCTED_REGISTRY_ID_INVALID` (linkage) |
| BV-25 | `REGISTERED_MAPPING_INVALID` |
| BV-26 | `SOURCE_INVENTORY_COUNT_MISMATCH` |
| BV-27 | `RECONSTRUCTION_STATUS_INVALID` |
| BV-28 | `SOURCE_ID_DUPLICATE` |
| BV-29 | `CONFLICTING_MAPPING` |

**BV-20 — 7 триггеров:**
1. Отсутствие записи в reconciliation records для оригинального ID.
2. `disposition` не входит в enum.
3. Missing, null, empty, или invalid disposition в записи.
4. `REGISTERED` без `registry_test_id` или с несуществующим ID.
5. `EXCLUDED_WITH_APPROVAL` без `approval_ref` или с несуществующим.
6. `RECONSTRUCTED` без `source_mapping`.
7. Дубликат `original_test_id` в records.

**BV-24 — linkage:**
- PLACEHOLDER_CREATED: `reconciliation.original_test_id == placeholder.original_test_id`, `reconciliation.registry_test_id == placeholder.test_id`.
- FULL_DEFINITION_CREATED: mapping подтверждает `original_test_id → registry_test_id`, `reconciliation.registry_test_id == full_definition.test_id`.
- Совпадение по имени/описанию — не linkage.

**BV-28 — область применения:** Source Inventory, reconciliation records, mapping records, импортированные документы.

---

## §6b. Mapping Document Contract

| Поле | Требование |
|---|---|
| `mapping_id` | Уникален в Registry |
| `mapping_version` | Restricted SemVer |
| `mapping_checksum_algorithm` | `SHA-256` |
| `mapping_checksum` | SHA-256 по точным исходным байтам файла; string или null |
| `records[]` | `original_test_id`, `registry_test_id`, `mapping_type` |

**Integrity rules:**
- Every document in `mapping_documents` is included in the mapping set evaluated by Registry Integrity Validator.
- SHA-256 is calculated over exact raw bytes of each mapping document.
- Missing `mapping_checksum` and `mapping_checksum: null` have identical semantics: `NOT_VERIFIED`.
- An empty `mapping_documents: []` results in `NOT_VERIFIED`, never `PASS`.
- Integrity can be reported `VERIFIED` only when every document in the evaluated set has a valid checksum matching its actual raw bytes.
- Any checksum mismatch prevents `VERIFIED`.
- Structural Validation and Hash Integrity Verification are separate results.

**Mapping semantics:**
- One `original_test_id` → exactly one canonical `registry_test_id` in the evaluated mapping set.
- Conflict — BV-29.
- `REGISTERED` → `mapping_type: DIRECT`.
- `RECONSTRUCTED` → `mapping_type: RECONSTRUCTED`.
- `registry_test_id` exists in `test_definitions`.

---

## §7. Registration Composition

**Full Definitions (6):** все `NOT_VALIDATED`, `PENDING`.
**Reconstruction Placeholders (0).**
**Category Markers (5):** не Test ID, `counts_toward_claimed: false`.
**Execution Records:** 0.
**Evidence:** 0.
**Validation Results:** 0.
**Approval Records:** 0.
**Reconciliation Records:** 0.
**Mapping Documents:** 0.

**`claimed_count`:** 96.
**`registered_full_count`:** 6.
**`recovered_test_id_count`:** 0.
**`unreconciled_estimate`:** 96 (planning estimate).
**`reconciliation_status`:** `INCOMPLETE_UNTIL_EXACT_IDS_RECOVERED`.

---

## §8. Semantic Invariants (SI-01…SI-35)

| ID | Invariant |
|---|---|
| SI-01 | `registered_full_count` = фактическое число Full Definitions |
| SI-02 | `placeholder_category_count` = фактическое число Category Markers |
| SI-03 | Category Markers не входят в `registered_full_count` |
| SI-04 | `unreconciled_estimate ≥ 0` |
| SI-05 | При `INCOMPLETE`: `unreconciled_estimate = max(0, claimed_count − reconciled_source_id_count)` |
| SI-05a | При `COMPLETE`: `unreconciled_estimate = 0` |
| SI-06 | `COMPLETE` запрещён без source inventory |
| SI-07 | `COMPLETE` требует `recovered_test_id_count = claimed_count` |
| SI-08 | Арифметические показатели не подтверждены без source inventory |
| SI-09 | `recovered_test_id_count ≤ claimed_count` |
| SI-10 | Absorbed by SI-01 |
| SI-11 | Absorbed by SI-02 |
| SI-12 | `COMPLETE` требует проверенного source inventory и документированного reconciliation |
| SI-13 | `unreconciled_estimate` не подтверждённое число отсутствующих ID |
| SI-14 | Дубликаты не увеличивают `recovered_test_id_count` |
| SI-15 | Test ID recovered только при source mapping |
| SI-16 | `COMPLETE` требует disposition для каждого recovered ID |
| SI-17 | `unresolved_source_count` из verified Source Inventory ID set |
| SI-18 | `unreconciled_estimate` ≠ `unresolved_source_count` |
| SI-19 | `0 ≤ mapped_source_count ≤ claimed_count` |
| SI-20 | `0 ≤ unresolved_source_count ≤ claimed_count` |
| SI-21 | Сумма = `claimed_count` при `VERIFIED` |
| SI-22 | Set(Source Inventory IDs) ≡ Set(Reconciliation IDs) при `COMPLETE` |
| SI-23 | `unique(Source Inventory IDs) = claimed_count` при `VERIFIED` |
| SI-24 | Нет extra IDs при `COMPLETE` |
| SI-25 | Нет duplicates в reconciliation records |
| SI-26 | `source_inventory.claimed_count = count_reconciliation.claimed_count` |
| SI-27 | `recovered_test_id_count ≤ reconciled_source_id_count` |
| SI-28 | `reconciled_source_id_count = count(unique source IDs with valid disposition)` |
| SI-29 | `recovered_test_id_count` = unique source IDs с identity verified AND (REGISTERED OR RECONSTRUCTED with PLACEHOLDER/FULL_DEFINITION) AND exactly one canonical mapping |
| SI-30 | `reconstruction_placeholder_count` = физические Reconstruction Placeholders |
| SI-31 | `reconstruction_placeholder_count` не входит в `registered_full_count` |
| SI-32 | Mapping: `original_test_id` ∈ verified Source Inventory, `registry_test_id` существует |
| SI-33 | Full Definition / Reconstruction Placeholder / Category Marker взаимно исключающие |
| SI-34 | Физическое количество объектов ≠ recovered count |
| SI-35 | Один `original_test_id` → ровно один канонический `registry_test_id` |

---

## §9. Machine Validation Checklist

Все проверки: `NOT_RUN`.

JSON parsing, Schema Draft 2020-12, ID uniqueness, cross-reference, count reconciliation, placeholder audit, traceability resolution, `format: date-time`, Approval Record consistency, Validation Record matching, Registry Integrity, Evidence Link Integrity, Version Consistency, Definition VALID vs Registry VALID, Blocking violations, SI-01…SI-35, `registration_rules` schema sync, source inventory reconciliation, set-equality, mapping uniqueness, BV-20…BV-29, three-type mutual exclusion.

---

## §10. Status

| Поле | Значение |
|---|---|
| Document status | `DRAFT` |
| Version | `1.0.3` |
| Full Definitions | 6 |
| Reconstruction Placeholders | 0 |
| Category Markers | 5 |
| Mapping Documents | 0 |
| `source_inventory.verification_status` | `UNVERIFIED` |
| `source_id_reconciliation.records` | `[]` |
| `source_id_reconciliation.status` | `INCOMPLETE` |
| `reconciliation_status` | `INCOMPLETE_UNTIL_EXACT_IDS_RECOVERED` |
| Machine validation | `NOT_RUN` |
| Baseline | `NOT_FROZEN` |