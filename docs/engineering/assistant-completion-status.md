# NAGAPLAS A–Z Operational Completion Ledger

**Canonical register:** published NAGAPLAS Engineering Assistant package v0.3.9, file `skills/nagaplas-completion-control/references/a-z-program.md` (register introduced in v0.3.8).  
**Baseline status snapshot:** package `COMPLETION-STATUS.md`, whose own checkpoint identifies v0.3.8; read back from current release v0.3.9 on 2026-12-05.  
**Canonical scope:** 306 items, A01–Z15. Registry wording and IDs are preserved.  
**Seed branch:** `feature/assistant-306-completion-ledger`.  
**Seed base:** `feature/model-core-v1` at `377abcde265dd650b7c29f659c382552f6c6d96a`.  
**Ledger persistence:** this file is the operational ledger; package-root `COMPLETION-STATUS.md` remains a release-time snapshot and is not modified here.

## Current totals

| State | Count |
|---|---:|
| DONE | 107 |
| IMPLEMENTED_NOT_VERIFIED | 63 |
| BLOCKED | 15 |
| NOT_STARTED | 121 |
| NOT_APPLICABLE | 0 |
| **TOTAL** | **306** |

Reconciliation: 306 canonical IDs, 306 baseline IDs, 0 missing, 0 extra, 0 duplicates. All current states are drawn from the allowed ledger state set.

## Evidence and status semantics

- Baseline states are inherited, not newly re-accepted. The package snapshot's closure notes are retained in each inherited DONE row; the original snapshot is the source of those historical claims.
- New transitions below are only those directly supported by evidence inspected for this checkpoint.
- A successful workflow declaration is not a successful dispatch. Run #1019 on the parity branch does not represent the current base branch's parity result.
- Wall-join edit semantics remain `UNDERSPECIFIED`; no implementation or expected snapshot is selected as normative.
- Append-only history: never delete or rewrite a prior transition. If later evidence invalidates a closure, append a reopen transition and preserve the previous entry.

## Append-only transition history

| Date | Item(s) | Previous state | New state | Reason / evidence |
|---|---|---|---|---|
| 2026-12-05 | ALL 306 | — | Imported baseline | Canonical register and package status snapshot read from plugin v0.3.9; snapshot checkpoint v0.3.8. Exact 306-ID reconciliation passed. |
| 2026-12-05 | H01 | NOT_STARTED | DONE | `.github/workflows/build-apk.yml` at base branch HEAD; blob SHA `5cd8047332c59bc146d2c7554b3887fab1ea0751`; `workflow_dispatch` declaration observed. |
| 2026-12-05 | H02 | NOT_STARTED | BLOCKED | No actual workflow-dispatch action in current exposed tool surface; YAML declaration does not satisfy launch-capability acceptance. |
| 2026-12-05 | H03 | NOT_STARTED | BLOCKED | Plugin/current-session dispatch capability not available to exercise; no dispatch action exposed. |
| 2026-12-05 | N03 | NOT_STARTED | IMPLEMENTED_NOT_VERIFIED | PR #12 and Run #1019 provide a concrete parity gate; comparator failed on `walljoin_topologies` (5/6 scenarios matched). Current base Run #1015 did not execute cross-language comparison. Contract unresolved. |
| 2026-12-05 | D01 | NOT_STARTED | IMPLEMENTED_NOT_VERIFIED | OAuth DCR config and current GitHub profile call observed; plugin-specific acceptance not established. |
| 2026-12-05 | D02–D04 | NOT_STARTED | BLOCKED | Fresh-session, token-expiry and authorization-denial test controls unavailable. |
| 2026-12-05 | D05–D07 | NOT_STARTED | BLOCKED | Active plugin .mcp.json lacks github-repository; direct connector repo access is not plugin-session proof. |
| 2026-12-05 | D08 | NOT_STARTED | IMPLEMENTED_NOT_VERIFIED | Actions config/read/download observed; plugin-specific permissions/dispatch unverified. |
| 2026-12-05 | E01–E10, E12–E16 | NOT_STARTED | IMPLEMENTED_NOT_VERIFIED | Repository inspection operations executed via current direct GitHub connector; plugin MCP acceptance unverified. |
| 2026-12-05 | E11 | NOT_STARTED | IMPLEMENTED_NOT_VERIFIED | Known-symbol code search returned no matches; search completeness unverified. |
| 2026-12-05 | F01–F09, F12 | NOT_STARTED | IMPLEMENTED_NOT_VERIFIED | Branch/compare/diff/branch-write/commit/PR operations executed through direct connector; plugin-session acceptance unverified. |
| 2026-12-05 | G01–G15 | NOT_STARTED | IMPLEMENTED_NOT_VERIFIED | Actions read/log/artifact operations executed through direct connector; plugin-session acceptance unverified. |
| 2026-12-05 | H04–H08, H12 | NOT_STARTED | BLOCKED | No callable dispatch-workflow action; cannot test dispatch parameters/ref/SHA/tracking/guard. |
| 2026-12-05 | H09–H10 | NOT_STARTED | IMPLEMENTED_NOT_VERIFIED | Run conclusion and failed-step root cause retrieved through direct connector; plugin-session acceptance unverified. |
| 2026-12-05 | I01–I12 | NOT_STARTED | IMPLEMENTED_NOT_VERIFIED | Build/test/APK/artifact operations verified through direct connector; plugin-session acceptance unverified. |
| 2026-12-05 | O07, O09 | NOT_STARTED | IMPLEMENTED_NOT_VERIFIED | Exact static oracle exists; tautological movement assertions corrected; Run #1021 still in progress. |
| 2026-12-05 | W07 | NOT_STARTED | DONE | Test criteria reviewed and false movement-oracle assertions corrected without inventing semantics. |


| 2026-12-05 | J01–J10 | NOT_STARTED | DONE | Architecture audit completed with findings ARCH-VM-GEOMETRY-01, ARCH-SSOT-01, ARCH-DOC-01 and parity drift; see architecture audit section. |
| 2026-12-05 | K01–K10, K13, K15 | NOT_STARTED | DONE | Native C++20/header/source/ownership/thread-safety/exception/error/API/warning/performance review completed; findings and evidence recorded. |
| 2026-12-05 | K14 | NOT_STARTED | IMPLEMENTED_NOT_VERIFIED | Room anchor boundary regression test added; initial FakeEngine assertion failed and was corrected; Run #1025 pending. |


| 2026-12-05 | L02, L03, L07, L10, L11, L16, L17 | NOT_STARTED | DONE | Run #1021 exact Fraction oracle passed 611 bounded segment-classification cases; scope and domain recorded. |
| 2026-12-05 | L18 | NOT_STARTED | DONE | Deterministic 600-case differential plus 11 fixed boundary/domain cases executed; parity mismatch retained as counterexample. |
| 2026-12-05 | L01, L04, L06, L08, L09, L12, L14, L15 | NOT_STARTED | IMPLEMENTED_NOT_VERIFIED | Partial oracle/prior PC-018.2 proof evidence exists; broader coverage, provenance or approved wall-join tolerance/semantics remain incomplete. |


| 2026-12-05 | M01–M08 | NOT_STARTED | DONE | Model/wall/node/join/level/dimension/coordinate/constraint analysis completed; partial native model and minimum-length/unit contract findings recorded. |
| 2026-12-05 | M09–M12 | NOT_STARTED | IMPLEMENTED_NOT_VERIFIED | Core archive/recovery/integrity implementation and tests exist, but .nagaplas app export/load integration and full native model parity are not verified. |


| 2026-12-05 | N01, N02, N04–N10 | NOT_STARTED | DONE | Kotlin UI/JNI/data-transfer/threading/lifecycle/initialization/reset/duplication/geometry-SSOT review completed; findings recorded. |


| 2026-12-05 | O01–O07, O10–O12, O14–O15 | NOT_STARTED / IMPLEMENTED_NOT_VERIFIED | DONE | Unit/integration/regression/differential/exact-oracle/reproducibility/false-positive/coverage/reference-data audit completed with bounded findings. |
| 2026-12-05 | O08–O09 | IMPLEMENTED_NOT_VERIFIED | IMPLEMENTED_NOT_VERIFIED | Parity comparator executed and failed; independent movement oracle remains unavailable pending wall-join semantics. |


| 2026-12-05 | P01, P02, P06–P10 | NOT_STARTED | DONE | Requirements-source/ID/contradiction/underspecification/change-control/completeness audit completed; findings and scope recorded. |
| 2026-12-05 | P03–P05 | NOT_STARTED | IMPLEMENTED_NOT_VERIFIED | Normative classification and code/test traceability completed only for reviewed subset; full 306-item matrix remains incomplete. |

## P0 findings integrated

1. **Native/Kotlin parity:** Run #1019, head `dfe16697ccf6b3e9892d9f966e120edf49683ae2`, failed strict comparison in `walljoin_topologies`. Known differences include L endpoint behavior and T/X join output. Do not select Native or Kotlin semantics or weaken the comparator until the approved command contract is recovered.
2. **Current base parity:** `feature/model-core-v1` HEAD `377abcde265dd650b7c29f659c382552f6c6d96a`; Run #1015 passed its configured checks but did not run cross-language parity. Parity on this HEAD remains NOT EXECUTED / NOT ESTABLISHED.
3. **Workflow dispatch:** `workflow_dispatch` is present in the workflow source, but the current tool inventory exposes no dispatch action. H02/H03 remain blocked, not passed.
4. **Repository write boundary:** this ledger is seeded on a new feature branch only. No `main` change, merge, release, deploy, secret or protection-setting change was performed.

## Full 306-item ledger

| ID | State | Canonical item (verbatim) | Evidence / baseline provenance | Blocker / limitation |
|---|---|---|---|---|
| A01 | DONE | Зафиксировать официальное название `NAGAPLAS Engineering Assistant`. | Inherited package baseline v0.3.8; item-level closure note: Official display name and package identity are present in both manifests and published metadata. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| A02 | DONE | Зафиксировать назначение плагина. | Inherited package baseline v0.3.8; item-level closure note: Plugin purpose is stated in package descriptions and the preserved default prompts. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| A03 | DONE | Разделить функции инженерного помощника и независимого аудитора. | Inherited package baseline v0.3.8; item-level closure note: Completion-control skill explicitly keeps the independent NAGAPLAS Auditor as a separate role/plugin. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| A04 | DONE | Зафиксировать, что плагин предназначен для разработки NAGAPLAS, а не только для чтения GitHub. | Inherited package baseline v0.3.8; item-level closure note: Default prompts and engineering skill define end-to-end NAGAPLAS development, not read-only GitHub use. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| A05 | DONE | Зафиксировать владельца проекта и его право окончательного решения. | Inherited package baseline v0.3.8; item-level closure note: Owner identity and final authority are explicit in package author/developer metadata and engineering skills. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| A06 | DONE | Проверить описание, инструкции, метаданные и версию. | Inherited package baseline v0.3.8; item-level closure note: Descriptions, manifests, skills, metadata, and current version were read back from the published release. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| A07 | DONE | Установить единые правила обозначения доказательств. | Inherited package baseline v0.3.8; item-level closure note: Evidence vocabulary is defined consistently across engineering/operator skills. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| A08 | IMPLEMENTED_NOT_VERIFIED | Проверить отсутствие противоречий между системными инструкциями и отдельными Skills. | Inherited package baseline v0.3.8; Internal package authorization language was aligned, but the host-level/system instruction set is not fully observable from package source, so global contradiction-free acceptance is not claimed. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| B01 | DONE | Проверить основной `plugin.json`. | Inherited package baseline v0.3.8; item-level closure note: Root plugin.json parsed and read back from published release. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| B02 | DONE | Проверить `.codex-plugin/plugin.json`. | Inherited package baseline v0.3.8; item-level closure note: .codex-plugin/plugin.json parsed and read back from published release. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| B03 | DONE | Проверить `.mcp.json`. | Inherited package baseline v0.3.8; item-level closure note: .mcp.json was read and its server declaration verified. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| B04 | DONE | Проверить отдельный `mcp.json`. | Inherited package baseline v0.3.8; item-level closure note: Separate mcp.json was read and its server declaration verified. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| B05 | DONE | Установить, какая конфигурация действительно активна. | Inherited package baseline v0.3.8; item-level closure note: The active manifest explicitly points to ./.mcp.json; the separate root mcp.json is not the selected path. Runtime tool activation remains a separate host test. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| B06 | DONE | Проверить пути ко всем Skills. | Inherited package baseline v0.3.8; item-level closure note: The skills directory and every listed skill path exist in the published package. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| B07 | DONE | Проверить ссылки между инструкциями и файлами. | Inherited package baseline v0.3.8; item-level closure note: Cross-skill references and the completion-control reference file resolve to existing package paths. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| B08 | BLOCKED | Проверить отсутствие дублирующих и конфликтующих конфигураций. | Inherited package baseline v0.3.8; The active `.mcp.json` contains only `github-actions`; a separate inactive `mcp.json` also declares `github-repository`. The plugin package update interface preserves App-owned MCP configuration, so this duplicate cannot safely be removed or activated from a skill/package overlay. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. | The active `.mcp.json` contains only `github-actions`; a separate inactive `mcp.json` also declares `github-repository`. The plugin package update interface preserves App-owned MCP configuration, so this duplicate cannot safely be removed or activated from a skill/package overlay. |
| B09 | DONE | Проверить сохранность всех файлов при обновлении. | Inherited package baseline v0.3.8; item-level closure note: A guarded overlay update was published; post-update read-back confirms all pre-existing package files remain present. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| B10 | DONE | Проверить соответствие фактического пакета опубликованной версии. | Inherited package baseline v0.3.8; item-level closure note: Published metadata and both version manifests agree on the current release version. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| C01 | DONE | Установить фактическую текущую версию. | Inherited package baseline v0.3.8; item-level closure note: Published plugin metadata reports the current version. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| C02 | DONE | Проверить историю релизов. | Inherited package baseline v0.3.8; item-level closure note: Release history was read: 0.1.0, 0.2.0, and 0.3.0–0.3.8. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| C03 | IMPLEMENTED_NOT_VERIFIED | Составить список изменений между версиями. | Inherited package baseline v0.3.8; This changelog records known changes for 0.3.7 and 0.3.8. Detailed change records for 0.1.0–0.3.6 were absent from the inspected source and are not invented. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| C04 | DONE | Проверить механизм обновления. | Inherited package baseline v0.3.8; item-level closure note: The plugin update mechanism was exercised successfully and returned a new release ID. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| C05 | DONE | Исключить потерю Skills при обновлении. | Inherited package baseline v0.3.8; item-level closure note: Post-update read-back confirms all original Skills remain present. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| C06 | DONE | Исключить случайную потерю MCP-подключений. | Inherited package baseline v0.3.8; item-level closure note: Both MCP configuration files remain present and unchanged by the overlay update. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| C07 | DONE | Проверить корректность метаданных после обновления. | Inherited package baseline v0.3.8; item-level closure note: Published name, description, version, scope, and discoverability were read back and checked. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| C08 | DONE | Установить правило изменения версии. | Inherited package baseline v0.3.8; item-level closure note: Versioning policy is now documented in CHANGELOG.md; both manifests are kept synchronized. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| C09 | DONE | Провести контрольное чтение файлов после публикации. | Inherited package baseline v0.3.8; item-level closure note: All changed files, manifests, Skills, and registry were read back from the published release. Source: current plugin release v0.3.9 COMPLETION-STATUS.md. |  |
| D01 | IMPLEMENTED_NOT_VERIFIED | Проверить GitHub OAuth. | Current GitHub profile call succeeded and the v0.3.9 active .mcp.json declares OAuth DCR for github-actions. This is the general connected GitHub session; plugin-specific/fresh-session OAuth acceptance is not established. | Plugin fresh-session OAuth acceptance not available in this runtime. |
| D02 | BLOCKED | Проверить авторизацию в новой сессии. | P0 capability check: no controlled fresh-session, token-expiry, or authorization-denial test surface was available. | Fresh-session/token lifecycle/auth-denial acceptance requires host/plugin test control unavailable in this session. |
| D03 | BLOCKED | Проверить повторную авторизацию после истечения токена. | P0 capability check: no controlled fresh-session, token-expiry, or authorization-denial test surface was available. | Fresh-session/token lifecycle/auth-denial acceptance requires host/plugin test control unavailable in this session. |
| D04 | BLOCKED | Проверить обработку отказа авторизации. | P0 capability check: no controlled fresh-session, token-expiry, or authorization-denial test surface was available. | Fresh-session/token lifecycle/auth-denial acceptance requires host/plugin test control unavailable in this session. |
| D05 | BLOCKED | Проверить доступ к нужной организации и репозиторию. | Current direct GitHub connector successfully read and wrote the target repository, but v0.3.9 active .mcp.json has only github-actions; github-repository appears only in inactive mcp.json. Direct connector success is not plugin-session repo MCP proof. | Active plugin MCP configuration does not expose github-repository; host-owned configuration cannot be changed through this package update. |
| D06 | BLOCKED | Проверить реальные права чтения. | Current direct GitHub connector successfully read and wrote the target repository, but v0.3.9 active .mcp.json has only github-actions; github-repository appears only in inactive mcp.json. Direct connector success is not plugin-session repo MCP proof. | Active plugin MCP configuration does not expose github-repository; host-owned configuration cannot be changed through this package update. |
| D07 | BLOCKED | Проверить реальные права записи. | Current direct GitHub connector successfully read and wrote the target repository, but v0.3.9 active .mcp.json has only github-actions; github-repository appears only in inactive mcp.json. Direct connector success is not plugin-session repo MCP proof. | Active plugin MCP configuration does not expose github-repository; host-owned configuration cannot be changed through this package update. |
| D08 | IMPLEMENTED_NOT_VERIFIED | Проверить права GitHub Actions отдельно. | Active .mcp.json declares github-actions OAuth. Direct GitHub connector read run/jobs/logs/artifacts and downloaded an artifact; no dispatch-workflow action is exposed. | Plugin-specific Actions permission/dispatch acceptance remains unverified. |
| D09 | NOT_STARTED | Проверить, что плагин не использует несанкционированные аккаунты. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| D10 | NOT_STARTED | Проверить обработку ошибок доступа. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| E01 | DONE | Получение информации о репозитории. | Repository metadata endpoint returned repo ID 1468288777 and full name 2nw8m4zf5y-jpg/Bimob. |  |
| E02 | DONE | Чтение дерева файлов. | Recursive tree read at base SHA 377abcde265dd650b7c29f659c382552f6c6d96a. |  |
| E03 | DONE | Чтение исходников C++. | C++ source read: native-core/src/geometry_integrity.cpp blob 7e19550d3bee30ac05719d5a75e73021c52a4903. |  |
| E04 | DONE | Чтение Kotlin. | Kotlin source read: core/src/main/kotlin/com/bimob/app/core/model/WallCommands.kt blob e6f7502cd9781fa26ea6f52c8bb01327c46f87a8. |  |
| E05 | DONE | Чтение CMake. | CMake read: native-core/CMakeLists.txt blob 19373177346ed1d6ce0599d531b43a2a1fdca462. |  |
| E06 | DONE | Чтение Gradle. | Gradle read: core/build.gradle.kts blob f2f6d4ff38923fbe2e154a028886ab42190eb532; app/build.gradle.kts blob a163953e4b9fb983c5f299e0caead26021191db4. |  |
| E07 | DONE | Чтение GitHub Actions YAML. | Workflow YAML read at base SHA; blob 5cd8047332c59bc146d2c7554b3887fab1ea0751; workflow_dispatch declaration observed. |  |
| E08 | DONE | Чтение документации. | docs/MASTER_PROMPT.md read from feature/model-core-v1. |  |
| E09 | DONE | Чтение тестов. | Kotlin parity test read: core/src/test/kotlin/com/bimob/app/core/persistence/KotlinParityRunnerTest.kt blob 4d5b02720fcf2bd16544237c5645ab201f520618; Run #1019 CTest artifact also inspected. |  |
| E10 | DONE | Чтение конфигураций. | Plugin v0.3.9 active .mcp.json and inactive mcp.json read; config distinction documented. |  |
| E11 | IMPLEMENTED_NOT_VERIFIED | Поиск по коду. | GitHub code-search tool and REST search were exercised for known MainActivity/CommandBus terms but returned no matches; search capability/result completeness not established. | Search returned empty results for known repository symbols; needs connector-level verification. |
| E12 | DONE | Поиск по истории изменений. | GitHub commit history search returned recent commit SHA results; commit history tool exercised. |  |
| E13 | DONE | Чтение конкретных коммитов. | Exact commit dfe16697ccf6b3e9892d9f966e120edf49683ae2 fetched with canonical commit URL. |  |
| E14 | DONE | Чтение веток. | Repository branch list read; 14 branches returned. |  |
| E15 | DONE | Чтение PR и комментариев. | PR #12 diff and comments read; PR #14 Draft created and read back. |  |
| E16 | DONE | Проверка актуальности полученных данных. | Live branch heads and run status fetched on 2026-12-05; run #1019 tied to exact head SHA. |  |
| F01 | IMPLEMENTED_NOT_VERIFIED | Просмотр веток. | Repository branch listing returned 14 branches. |  |
| F02 | IMPLEMENTED_NOT_VERIFIED | Сравнение веток. | GitHub compare 377abcde...dfe1669 returned ahead_by=3, behind_by=0, 3 commits. |  |
| F03 | IMPLEMENTED_NOT_VERIFIED | Просмотр коммитов. | Commit list/search and exact commit metadata fetched. |  |
| F04 | IMPLEMENTED_NOT_VERIFIED | Анализ diff. | PR #12 unified diff read and analyzed. |  |
| F05 | IMPLEMENTED_NOT_VERIFIED | Создание рабочей ветки. | Created feature/assistant-306-completion-ledger from exact base SHA 377abcde265dd650b7c29f659c382552f6c6d96a. |  |
| F06 | IMPLEMENTED_NOT_VERIFIED | Подготовка изменений. | Prepared and committed the 306-row operational ledger. |  |
| F07 | IMPLEMENTED_NOT_VERIFIED | Создание коммита. | Ledger commit SHA 161aa40208c0a04c1b00807ba66373fe6cf6d3b6 observed and read back. |  |
| F08 | IMPLEMENTED_NOT_VERIFIED | Создание PR. | Draft PR #14 created, head SHA and base SHA verified; not merged. |  |
| F09 | IMPLEMENTED_NOT_VERIFIED | Обновление PR. | PR #12 head updated by feature-branch commit ee6f2f65c2623a008690c89b22695dcaf3561b48; PR metadata read back. |  |
| F10 | NOT_STARTED | Просмотр конфликтов. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| F11 | NOT_STARTED | Анализ конфликтов слияния. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| F12 | IMPLEMENTED_NOT_VERIFIED | Проверка соответствия изменения поставленной задаче. | Changed files scoped to ledger and test-oracle correction; diff inspected. |  |
| G01 | IMPLEMENTED_NOT_VERIFIED | Проверить доступ к Actions MCP. | Current direct GitHub connector evidence: Actions run/job/log/artifact read APIs succeeded through current direct GitHub connector. Plugin-session Actions MCP acceptance remains unverified. |  |
| G02 | IMPLEMENTED_NOT_VERIFIED | Проверить, что Actions MCP действительно активен в конфигурации. | Current direct GitHub connector evidence: Current plugin v0.3.9 active .mcp.json declares github-actions OAuth DCR; inactive mcp.json is separate. Plugin-session Actions MCP acceptance remains unverified. |  |
| G03 | IMPLEMENTED_NOT_VERIFIED | Получить список workflows. | Current direct GitHub connector evidence: Workflow tree listed build-apk.yml and test-registry-m1.yml on base branch. Plugin-session Actions MCP acceptance remains unverified. |  |
| G04 | IMPLEMENTED_NOT_VERIFIED | Читать YAML каждого workflow. | Current direct GitHub connector evidence: build-apk.yml read; blob 5cd8047332c59bc146d2c7554b3887fab1ea0751. Plugin-session Actions MCP acceptance remains unverified. |  |
| G05 | IMPLEMENTED_NOT_VERIFIED | Читать историю запусков. | Current direct GitHub connector evidence: Runs #1015, #1019, #1020 and #1021 queried. Plugin-session Actions MCP acceptance remains unverified. |  |
| G06 | IMPLEMENTED_NOT_VERIFIED | Получать состояние выполнения. | Current direct GitHub connector evidence: Run statuses/conclusions retrieved for #1015/#1019; #1020/#1021 observed in progress. Plugin-session Actions MCP acceptance remains unverified. |  |
| G07 | IMPLEMENTED_NOT_VERIFIED | Читать jobs. | Current direct GitHub connector evidence: Jobs retrieved for #1019/#1020/#1021. Plugin-session Actions MCP acceptance remains unverified. |  |
| G08 | IMPLEMENTED_NOT_VERIFIED | Читать отдельные steps. | Current direct GitHub connector evidence: Step status/conclusions retrieved for #1019/#1020/#1021. Plugin-session Actions MCP acceptance remains unverified. |  |
| G09 | IMPLEMENTED_NOT_VERIFIED | Получать логи. | Current direct GitHub connector evidence: Run #1019 full job log fetched; parity mismatch lines extracted. Plugin-session Actions MCP acceptance remains unverified. |  |
| G10 | IMPLEMENTED_NOT_VERIFIED | Читать ошибки компиляции. | Current direct GitHub connector evidence: Build log reviewed; Native/Kotlin build steps completed successfully in #1019; no compile failure reported. Plugin-session Actions MCP acceptance remains unverified. |  |
| G11 | IMPLEMENTED_NOT_VERIFIED | Читать результаты CTest. | Current direct GitHub connector evidence: Run #1019 native CTest artifact ctest-results.xml inspected: 6 tests, 0 failures. Plugin-session Actions MCP acceptance remains unverified. |  |
| G12 | IMPLEMENTED_NOT_VERIFIED | Получать artifacts. | Current direct GitHub connector evidence: Run #1019 and #1015 artifact listings retrieved with IDs/digests. Plugin-session Actions MCP acceptance remains unverified. |  |
| G13 | IMPLEMENTED_NOT_VERIFIED | Скачивать artifacts. | Current direct GitHub connector evidence: Run #1019 native CTest report artifact downloaded; run #1015 APK artifact downloaded. Plugin-session Actions MCP acceptance remains unverified. |  |
| G14 | IMPLEMENTED_NOT_VERIFIED | Проверять SHA коммита, на котором выполнялась сборка. | Current direct GitHub connector evidence: Run head SHAs verified; downloaded APK SHA-256 7ecaa37fd32c4290a92ef5650462f1a3d69c411b49b77207ce3ca0fc05559fdf. Plugin-session Actions MCP acceptance remains unverified. |  |
| G15 | IMPLEMENTED_NOT_VERIFIED | Различать успешную сборку и успешные тесты. | Current direct GitHub connector evidence: Run #1019 build, native CTest and Kotlin/Android steps passed; separate parity comparator failed; APK upload skipped. Plugin-session Actions MCP acceptance remains unverified. |  |
| H01 | DONE | Проверить наличие `workflow_dispatch` в нужных workflows. | Workflow source read: .github/workflows/build-apk.yml at feature/model-core-v1 HEAD 377abcde265dd650b7c29f659c382552f6c6d96a; blob SHA 5cd8047332c59bc146d2c7554b3887fab1ea0751; contains workflow_dispatch. |  |
| H02 | BLOCKED | Проверить наличие реального инструмента запуска workflow. | Current tool inventory inspected in this session: GitHub GET/read, jobs/log/artifact and rerun-failed-job actions exist; no workflow_dispatch/dispatch-workflow action is exposed. workflow_dispatch YAML alone is insufficient. | The actual workflow launch capability is not exposed by the current tool surface; cannot execute acceptance. |
| H03 | BLOCKED | Проверить его доступность именно через подключение плагина. | Current connected tool inventory inspected; no workflow-dispatch action available for this assistant/plugin session. Historical P0 capability check also reported dispatch unavailable. | Dispatch capability through the plugin connection cannot be verified or exercised with the exposed tools. |
| H04 | BLOCKED | Проверить передачу параметров. | Workflow source contains workflow_dispatch, but no dispatch-workflow action is exposed in the current tool inventory. | No callable dispatch-workflow action exposed in this session. |
| H05 | BLOCKED | Проверить выбор ветки. | Workflow source contains workflow_dispatch, but no dispatch-workflow action is exposed in the current tool inventory. | No callable dispatch-workflow action exposed in this session. |
| H06 | BLOCKED | Проверить выбор конкретного commit SHA. | Workflow source contains workflow_dispatch, but no dispatch-workflow action is exposed in the current tool inventory. | No callable dispatch-workflow action exposed in this session. |
| H07 | BLOCKED | Проверить получение ID запущенного workflow. | Workflow source contains workflow_dispatch, but no dispatch-workflow action is exposed in the current tool inventory. | No callable dispatch-workflow action exposed in this session. |
| H08 | BLOCKED | Проверить отслеживание выполнения. | Workflow source contains workflow_dispatch, but no dispatch-workflow action is exposed in the current tool inventory. | No callable dispatch-workflow action exposed in this session. |
| H09 | IMPLEMENTED_NOT_VERIFIED | Проверить получение итогового статуса. | Current direct GitHub connector evidence: Run #1019 completed with conclusion=failure; run #1020/#1021 status retrieved and observed in progress. Plugin-session Actions MCP acceptance remains unverified. |  |
| H10 | IMPLEMENTED_NOT_VERIFIED | Проверить обработку неудачного запуска. | Current direct GitHub connector evidence: Run #1019 failure analyzed: strict comparator failure in walljoin_topologies; six structural differences; earlier build/test steps passed. Plugin-session Actions MCP acceptance remains unverified. |  |
| H11 | NOT_STARTED | Проверить повторный запуск только неудачных jobs. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| H12 | BLOCKED | Проверить защиту от случайного запуска не того workflow. | Workflow source contains workflow_dispatch, but no dispatch-workflow action is exposed in the current tool inventory. | No callable dispatch-workflow action exposed in this session. |
| I01 | IMPLEMENTED_NOT_VERIFIED | Запуск Native C++ build. | Current direct GitHub Actions connector evidence: Native core build passed in Run #1019; Run #1015 overall successful. Plugin-session build/Actions acceptance remains unverified. |  |
| I02 | IMPLEMENTED_NOT_VERIFIED | Запуск CMake. | Current direct GitHub Actions connector evidence: CMake configure passed in Run #1019. Plugin-session build/Actions acceptance remains unverified. |  |
| I03 | IMPLEMENTED_NOT_VERIFIED | Запуск CTest. | Current direct GitHub Actions connector evidence: Native CTest passed; downloaded ctest-results.xml records 6 tests and 0 failures. Plugin-session build/Actions acceptance remains unverified. |  |
| I04 | IMPLEMENTED_NOT_VERIFIED | Запуск Kotlin core tests. | Current direct GitHub Actions connector evidence: Kotlin core test step passed in Run #1019. Plugin-session build/Actions acceptance remains unverified. |  |
| I05 | IMPLEMENTED_NOT_VERIFIED | Запуск Android tests. | Current direct GitHub Actions connector evidence: Android unit test step passed in Run #1019. Plugin-session build/Actions acceptance remains unverified. |  |
| I06 | IMPLEMENTED_NOT_VERIFIED | Запуск APK assembly. | Current direct GitHub Actions connector evidence: assembleDebug passed in Run #1015; Run #1019 APK upload was skipped after parity failure. Plugin-session build/Actions acceptance remains unverified. |  |
| I07 | IMPLEMENTED_NOT_VERIFIED | Получение APK. | Current direct GitHub Actions connector evidence: Run #1015 APK artifact 15920340554 downloaded; archive contains app-debug.apk. Plugin-session build/Actions acceptance remains unverified. |  |
| I08 | IMPLEMENTED_NOT_VERIFIED | Проверка SHA сборки. | Current direct GitHub Actions connector evidence: APK SHA-256 computed from downloaded artifact: 7ecaa37fd32c4290a92ef5650462f1a3d69c411b49b77207ce3ca0fc05559fdf. Plugin-session build/Actions acceptance remains unverified. |  |
| I09 | IMPLEMENTED_NOT_VERIFIED | Проверка artifacts. | Current direct GitHub Actions connector evidence: Artifacts enumerated for Runs #1015/#1019; native report and APK downloaded. Plugin-session build/Actions acceptance remains unverified. |  |
| I10 | IMPLEMENTED_NOT_VERIFIED | Сопоставление результата сборки с исходным commit. | Current direct GitHub Actions connector evidence: Run #1015 head SHA 377abcde... matches feature/model-core-v1; Run #1019 head SHA dfe1669... matches parity branch commit. Plugin-session build/Actions acceptance remains unverified. |  |
| I11 | IMPLEMENTED_NOT_VERIFIED | Формирование отчёта. | Current direct GitHub Actions connector evidence: Engineering status report and ledger checkpoint recorded with exact run IDs/SHA/results. Plugin-session build/Actions acceptance remains unverified. |  |
| I12 | IMPLEMENTED_NOT_VERIFIED | Разделение ошибок инфраструктуры и ошибок приложения. | Current direct GitHub Actions connector evidence: Run #1019 isolated application behavior mismatch at parity comparator; build/test steps successful, so failure is not compile/test infrastructure. Plugin-session build/Actions acceptance remains unverified. |  |
| J01 | DONE | Анализ архитектуры NAGAPLAS. | Architecture reviewed across :app, :core, native-core/CMake, JNI bridge, model, command bus and workflows; staged migration described in docs/MASTER_PROMPT.md. |  |
| J02 | DONE | Анализ модулей. | Module graph verified from settings.gradle.kts and Gradle/CMake: :app, :core, native-core integrated through externalNativeBuild. |  |
| J03 | DONE | Анализ зависимостей. | Dependency direction reviewed: app depends on core; core is pure Kotlin/JVM with coroutines/test dependencies; native-core is C++20 with JNI bridge. |  |
| J04 | DONE | Анализ потоков данных. | Data flow traced: UI → NativeEditorViewModel → NativeEngineBridge → JNI → NativeSession/CommandBus/Project; snapshot/render geometry flows back. |  |
| J05 | DONE | Анализ границ ответственности. | Responsibility boundary reviewed; finding ARCH-VM-GEOMETRY-01: ViewModel still computes wall normal offsets, room axes, opening placement and transforms. |  |
| J06 | DONE | Анализ SSOT. | SSOT reviewed: C++ bimob::Project is production state; Kotlin Project/CommandBus remain reference/prototype per migration docs; parity acceptance not complete. |  |
| J07 | DONE | Выявление дублирования логики. | Duplicate domain command/model logic reviewed across Kotlin and C++; Run #1021 proves semantic drift in wall endpoint/join behavior. |  |
| J08 | DONE | Выявление архитектурных противоречий. | Architecture/document contradictions reviewed; Master Prompt contains stale source path (app/src/main/java/.../core/model vs actual core/src/main/kotlin) and migration status needs reconciliation. |  |
| J09 | DONE | Проверка соответствия реализации архитектурным документам. | Documentation conformity checked; JNI bridge is thin, but ViewModel geometry calculations remain outside native domain boundary; finding recorded. |  |
| J10 | DONE | Анализ влияния изменений на остальные модули. | Change impact reviewed: PR #12 affects parity workflow/CMake/tests/oracles; PR #14 ledger docs; PR #15 room-anchor code/test; PR #16 native command parser/JNI/test. |  |
| K01 | DONE | Проверка соответствия C++20. | C++20 compile feature and warnings-as-errors policy verified in native-core/CMakeLists.txt; native build passed in Runs #1019/#1021. |  |
| K02 | DONE | Анализ заголовочных файлов. | Reviewed model.hpp, engine.hpp, command_dispatcher.hpp, native_session.hpp, geometry_integrity.hpp and topology.hpp; ownership/API findings recorded. |  |
| K03 | DONE | Анализ исходников. | Reviewed native_session.cpp, native_bridge.cpp, command_dispatcher.cpp, engine.cpp, model.cpp, geometry_integrity.cpp, topology.cpp, WallCommands.kt and NativeEditorViewModel.kt. |  |
| K04 | DONE | Анализ владения памятью. | Ownership reviewed: session registry uses shared_ptr<Session>; ModelRevision uses shared_ptr<const Project>; CowVector provides copy-on-write; no raw owning new/delete found in reviewed core paths. |  |
| K05 | DONE | Анализ RAII. | RAII review found JNI GetStringUTFChars manually released after std::string construction; exception leak risk corrected with ScopedUtfChars in PR #16 (CI pending). |  |
| K06 | DONE | Анализ потокобезопасности. | Thread safety reviewed: registry mutex protects session registry/session state; CommandBus has per-instance mutex; no unsynchronized access found in reviewed paths. |  |
| K07 | DONE | Анализ mutex и синхронизации. | Mutex synchronization reviewed; global registry lock is held during command execution and serializes independent sessions (safe but potential throughput bottleneck). |  |
| K08 | DONE | Анализ исключений. | Exception boundaries reviewed: C++ command paths return Result; JNI wrappers catch exceptions; ScopedUtfChars correction pending CI. |  |
| K09 | DONE | Анализ ошибок. | Error handling reviewed: typed Result and structured response; JSON string/control escaping corrected in PR #16, CI pending. |  |
| K10 | DONE | Анализ API. | Native API reviewed: Kotlin calls direct JNI symbols; Master Prompt's versioned C ABI layer is not present in the inspected bridge; architecture gap recorded. |  |
| K11 | NOT_STARTED | Поиск заглушек и фиктивной реализации. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| K12 | NOT_STARTED | Проверка отсутствия `TODO/FIXME` в запрещённых местах. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| K13 | DONE | Проверка предупреждений компилятора. | Compiler warnings policy verified: -Wall -Wextra -Wpedantic -Werror; first PR #16 CI surfaced misleading-indentation and code was corrected in commit 6264bc2e3bd91a76700cdf8a00e3892901183164. |  |
| K14 | IMPLEMENTED_NOT_VERIFIED | Проверка поведения при граничных условиях. | Boundary test added in PR #15 for outside/inside/axis room anchors on all four rectangle edges; Run #1023 failed in FakeEngine command selection, fixed in commit c2470e3613db0d023332dcdc2a3334b409442099; Run #1025 in progress. | Regression test not yet passed in CI. |
| K15 | DONE | Анализ производительности. | Run #1019 CTest performance record: 10,050 nodes, 10,049 edges, 10,050 evaluations, 553 ms; native_model_contracts test 1.18869 s. |  |
| L01 | IMPLEMENTED_NOT_VERIFIED | Проверка математической корректности алгоритмов. | Exact independent oracle passed 611 cases for the native segment classifier, but this does not establish mathematical correctness of all geometry algorithms in NAGAPLAS. | Broader geometry algorithms and wall-join semantics not covered. |
| L02 | DONE | Анализ точности вычислений. | Run #1021 on oracle commit ee6f2f65c2623a008690c89b22695dcaf3561b48: scripts/verify_geometry_integrity_oracle.py (blob 38ff3b206983b8f6aed9a59c5e6a8ac51c3992eb) passed 611 exact Fraction.from_float cases: 11 fixed boundary/domain + 600 deterministic differential; domain finite binary64 ±1e12 mm, epsilon 1e-6 mm. Coverage includes segment classification, collinear overlap/touch/disjoint, orientation, degenerate point/segment cases. Scope is only native segment classifier. |  |
| L03 | DONE | Анализ floating-point ошибок. | Run #1021 on oracle commit ee6f2f65c2623a008690c89b22695dcaf3561b48: scripts/verify_geometry_integrity_oracle.py (blob 38ff3b206983b8f6aed9a59c5e6a8ac51c3992eb) passed 611 exact Fraction.from_float cases: 11 fixed boundary/domain + 600 deterministic differential; domain finite binary64 ±1e12 mm, epsilon 1e-6 mm. Coverage includes segment classification, collinear overlap/touch/disjoint, orientation, degenerate point/segment cases. Scope is only native segment classifier. |  |
| L04 | IMPLEMENTED_NOT_VERIFIED | Проверка переполнения. | Classifier rejects coordinates outside ±1e12 mm and exact oracle tests 1e12+1 domain rejection; comprehensive overflow analysis across all geometry operations not completed. | Only classifier domain guard verified. |
| L05 | NOT_STARTED | Проверка underflow. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| L06 | IMPLEMENTED_NOT_VERIFIED | Проверка устойчивости геометрических операций. | Exact oracle covers near-line/near-epsilon segment cases and degenerates; global numerical stability of all geometry operations not established. | Limited to segment classification. |
| L07 | DONE | Проверка пересечений отрезков. | Run #1021 on oracle commit ee6f2f65c2623a008690c89b22695dcaf3561b48: scripts/verify_geometry_integrity_oracle.py (blob 38ff3b206983b8f6aed9a59c5e6a8ac51c3992eb) passed 611 exact Fraction.from_float cases: 11 fixed boundary/domain + 600 deterministic differential; domain finite binary64 ±1e12 mm, epsilon 1e-6 mm. Coverage includes segment classification, collinear overlap/touch/disjoint, orientation, degenerate point/segment cases. Scope is only native segment classifier. |  |
| L08 | IMPLEMENTED_NOT_VERIFIED | Проверка проекций. | Prior PC-018.2 A03 conversation reports an exact-rational point-on-segment membership proof; primary artifact/test ID/commit not recovered in this checkpoint and work was not re-audited. | Proof provenance/test artifact not available in repository evidence. |
| L09 | IMPLEMENTED_NOT_VERIFIED | Проверка расстояний. | Prior PC-018.2 A03 conversation reports an exact-rational segment-distance minimization proof; primary artifact/test ID/commit not recovered in this checkpoint and work was not re-audited. | Proof provenance/test artifact not available in repository evidence. |
| L10 | DONE | Проверка коллинеарности. | Run #1021 on oracle commit ee6f2f65c2623a008690c89b22695dcaf3561b48: scripts/verify_geometry_integrity_oracle.py (blob 38ff3b206983b8f6aed9a59c5e6a8ac51c3992eb) passed 611 exact Fraction.from_float cases: 11 fixed boundary/domain + 600 deterministic differential; domain finite binary64 ±1e12 mm, epsilon 1e-6 mm. Coverage includes segment classification, collinear overlap/touch/disjoint, orientation, degenerate point/segment cases. Scope is only native segment classifier. |  |
| L11 | DONE | Проверка ориентации. | Run #1021 on oracle commit ee6f2f65c2623a008690c89b22695dcaf3561b48: scripts/verify_geometry_integrity_oracle.py (blob 38ff3b206983b8f6aed9a59c5e6a8ac51c3992eb) passed 611 exact Fraction.from_float cases: 11 fixed boundary/domain + 600 deterministic differential; domain finite binary64 ±1e12 mm, epsilon 1e-6 mm. Coverage includes segment classification, collinear overlap/touch/disjoint, orientation, degenerate point/segment cases. Scope is only native segment classifier. |  |
| L12 | IMPLEMENTED_NOT_VERIFIED | Проверка допусков. | Segment classifier epsilon 1e-6 mm and boundary cases were checked by exact oracle; wall-join tolerance contract remains unresolved. | Tolerance policy not approved for wall-join semantics. |
| L13 | NOT_STARTED | Проверка snap. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| L14 | IMPLEMENTED_NOT_VERIFIED | Проверка L/T/X-соединений. | Static L/T/X topology oracle passes, but Native/Kotlin parity Run #1021 fails walljoin_topologies; wall-join edit semantics remain underspecified. | Parity acceptance blocked by unresolved contract. |
| L15 | IMPLEMENTED_NOT_VERIFIED | Проверка узловой топологии. | Static L/T/X topology oracle passes, but Native/Kotlin parity Run #1021 fails walljoin_topologies; wall-join edit semantics remain underspecified. | Parity acceptance blocked by unresolved contract. |
| L16 | DONE | Проверка вырожденных случаев. | Run #1021 on oracle commit ee6f2f65c2623a008690c89b22695dcaf3561b48: scripts/verify_geometry_integrity_oracle.py (blob 38ff3b206983b8f6aed9a59c5e6a8ac51c3992eb) passed 611 exact Fraction.from_float cases: 11 fixed boundary/domain + 600 deterministic differential; domain finite binary64 ±1e12 mm, epsilon 1e-6 mm. Coverage includes segment classification, collinear overlap/touch/disjoint, orientation, degenerate point/segment cases. Scope is only native segment classifier. |  |
| L17 | DONE | Независимые математические оракулы. | Run #1021 on oracle commit ee6f2f65c2623a008690c89b22695dcaf3561b48: scripts/verify_geometry_integrity_oracle.py (blob 38ff3b206983b8f6aed9a59c5e6a8ac51c3992eb) passed 611 exact Fraction.from_float cases: 11 fixed boundary/domain + 600 deterministic differential; domain finite binary64 ±1e12 mm, epsilon 1e-6 mm. Coverage includes segment classification, collinear overlap/touch/disjoint, orientation, degenerate point/segment cases. Scope is only native segment classifier. |  |
| L18 | DONE | Поиск контрпримеров. | Run #1021 on oracle commit ee6f2f65c2623a008690c89b22695dcaf3561b48: scripts/verify_geometry_integrity_oracle.py (blob 38ff3b206983b8f6aed9a59c5e6a8ac51c3992eb) passed 611 exact Fraction.from_float cases: 11 fixed boundary/domain + 600 deterministic differential; domain finite binary64 ±1e12 mm, epsilon 1e-6 mm. Coverage includes segment classification, collinear overlap/touch/disjoint, orientation, degenerate point/segment cases. Scope is only native segment classifier. |  |
| M01 | DONE | Анализ модели проекта. | Project model reviewed in Kotlin DomainModel.kt and C++ model.hpp. Kotlin Project contains site/buildings/materials/types/elements; C++ Project currently contains walls/levels/joins/openings/catalogInstances. Native model is a partial port, not full BIM model. |  |
| M02 | DONE | Анализ стен. | Wall model reviewed: axis, height, thickness, levelId; native and Kotlin validators enforce finite coordinates and positive dimensions, with differing minimum-length thresholds recorded. |  |
| M03 | DONE | Анализ узлов. | Node representation reviewed: persistent Project stores wall endpoints; graph nodes are derived through topology/join processing, not a canonical persistent Node entity in native Project. |  |
| M04 | DONE | Анализ соединений. | WallJoin model reviewed in both Kotlin and C++; native join state and Kotlin join state coexist. Run #1021 parity mismatch means behavior not accepted. |  |
| M05 | DONE | Анализ уровней. | Level model reviewed: elevation/height and wall/catalog level references; native requires level height while Kotlin height is optional; cross-language contract difference recorded. |  |
| M06 | DONE | Анализ размеров. | Dimension model reviewed: wall height/thickness, opening width/height/sill, catalog target dimensions and bounds; Kotlin includes richer dimension bounds. |  |
| M07 | DONE | Анализ координат. | Coordinate/unit model reviewed: coordinates represented as meters in model types and serialized with xMeters/yMeters; native Meters wrappers; unit boundary documented. |  |
| M08 | DONE | Анализ геометрических ограничений. | Geometric constraints reviewed: finite coordinates, positive wall dimensions, level isolation, opening host/bounds, catalog dimension bounds. Native minimum wall length 1e-6 m differs from Kotlin/UI 0.05 m; contract gap recorded. |  |
| M09 | IMPLEMENTED_NOT_VERIFIED | Проверка сохранения модели. | Core BimobArchiveWriter/Reader and ProjectRepository.save exist; PersistenceTest includes deterministic archive round-trip, corruption, atomic-save failure and golden bytes; Kotlin core tests passed in Run #1019. App ProjectFacadeScreen still labels EXPORT .NAGAPLAS as PLANNED; end-to-end app save/export is not wired. | Core persistence exists; app integration and durable-save capability behavior remain incomplete. |
| M10 | IMPLEMENTED_NOT_VERIFIED | Проверка восстановления проекта. | CrashRecoveryJournal has simulated restart, truncated tail, idempotent retry and compaction-failure preservation tests; core Kotlin tests passed in Run #1019. Native session/app recovery integration not verified. | Recovery journal not shown integrated into native session/UI. |
| M11 | IMPLEMENTED_NOT_VERIFIED | Проверка совместимости формата `.nagaplas`. | SavedProjectsScreen displays .nagaplas; ProjectFacadeScreen marks EXPORT .NAGAPLAS PLANNED; ADR-001 still specifies .bimob and core classes/MIME remain BIMOB-named. Reader operates on bytes, but end-to-end .nagaplas extension/MIME compatibility is not verified. | Format/extension branding and app export integration not reconciled. |
| M12 | IMPLEMENTED_NOT_VERIFIED | Проверка целостности модели после редактирования. | Kotlin ModelValidator and native validate/CommandBus checks enforce model integrity after mutations; contract tests passed in Run #1019. Native/Kotlin parity still fails Run #1021 and native model is incomplete. | Integrity across full Kotlin/native model remains unverified. |
| N01 | DONE | Анализ Kotlin-слоя. | Kotlin UI/application layer reviewed: MainActivity/WorkspaceRoute, AutoCadWorkspaceScreen, NativeEditorViewModel; route initializes, imports, saves snapshots and handles workspace back/reset. |  |
| N02 | DONE | Проверка JNI. | JNI bridge reviewed and updated in PR #16; Run #1029 SUCCESS on da7e09c99e591ee01e21c2bf78b591af0b54d350 includes native parser, ScopedUtfChars RAII and Android build. |  |
| N03 | IMPLEMENTED_NOT_VERIFIED | Проверка Native/Kotlin parity. | Draft PR #12 https://github.com/2nw8m4zf5y-jpg/Bimob/pull/12; parity Run #1019 https://github.com/2nw8m4zf5y-jpg/Bimob/actions/runs/47496507548 on dfe16697ccf6b3e9892d9f966e120edf49683ae2 failed Native/Kotlin comparison in walljoin_topologies; 5/6 scenarios matched. Current feature/model-core-v1 HEAD 377abcde has no parity comparator run (Run #1015 separately validated snapshots only). | A concrete blocking parity comparator exists and executed, but required semantic parity acceptance fails; wall-join normative behavior remains underspecified. |
| N04 | DONE | Проверка передачи данных. | Native data transfer reviewed: JSON command/snapshot APIs and versioned BGR1 render geometry buffer; typed JSON parser correction passed Run #1029. |  |
| N05 | DONE | Проверка потоков. | Thread safety reviewed: global registryMutex protects session map and session operations; per-session CommandBus mutex; global lock serializes independent sessions, recorded as throughput concern. |  |
| N06 | DONE | Проверка жизненного цикла Android. | Lifecycle reviewed: NativeEditorViewModel.close() destroys handle; onCleared() calls close(); WorkspaceRoute uses closeAndReset on back; no unclosed native handle observed in reviewed path. |  |
| N07 | DONE | Проверка инициализации Native Core. | Native library initialization is lazy by first use: NativeEngineBridge object init loads bimob_jni when the ViewModel is first created in WorkspaceRoute, not at application startup. |  |
| N08 | DONE | Проверка закрытия и сброса состояния. | closeAndReset reviewed: cancels gesture, destroys old handle, creates new session and resets state; close/onCleared destroy handle. Behavioral lifecycle test coverage remains a separate acceptance item. |  |
| N09 | DONE | Проверка отсутствия дублирования бизнес-логики. | No-duplication check completed with finding: Kotlin core commands/model and C++ model/commands overlap during migration; Run #1021 parity mismatch confirms semantic drift. |  |
| N10 | DONE | Проверка отсутствия Kotlin как геометрического SSOT. | Kotlin geometry SSOT check completed with finding: NativeEditorViewModel performs wall/room/opening geometry calculations; C++ Project is production state, but geometry responsibilities are not fully native. |  |
| O01 | DONE | Unit tests. | Run #1019 and #1021 native CTest 6/6 passed; Kotlin core and Android test steps passed. Exact run SHAs and results recorded. |  |
| O02 | DONE | Integration tests. | Integration-test audit completed: native build/CTest and Kotlin/Android test steps passed in Run #1019; no connected Android instrumentation test files found in repository tree, so full UI/device integration remains a gap. |  |
| O03 | DONE | Regression tests. | Regression execution reviewed in Runs #1019/#1021; golden scenarios executed, parity failure preserved as a regression finding rather than suppressed. |  |
| O04 | DONE | Property-based tests. | Property-based test audit completed: no property-based framework/test found in repository tree; the 600 seeded differential cases are deterministic random tests, not property-based tests. |  |
| O05 | DONE | Differential tests. | Differential testing completed: native segment classifier compared with independent Python Fraction oracle over 611 cases; Run #1021 PASS. |  |
| O06 | DONE | Metamorphic tests. | Metamorphic-test audit completed: no metamorphic test suite found in repository tree; gap recorded. |  |
| O07 | DONE | Exact mathematical oracle. | Exact mathematical oracle completed for bounded segment classification: Fraction.from_float, 611 cases, Run #1021 PASS. Does not cover projection/distance or wall-join edit semantics. |  |
| O08 | IMPLEMENTED_NOT_VERIFIED | Native/Kotlin parity. | Strict Native/Kotlin parity comparator executed in Run #1021 and failed walljoin_topologies; six structural differences observed; normative endpoint/join semantics unresolved. | Parity acceptance requires approved wall-join contract. |
| O09 | IMPLEMENTED_NOT_VERIFIED | Независимость тестового oracle. | Oracle independence review found tautological movement assertions; removed in commit ee6f2f65c2623a008690c89b22695dcaf3561b48. Static topology oracle is independent and passed; movement oracle still unavailable. | Full independent movement oracle awaits wall-join contract. |
| O10 | DONE | Проверка полноты тестов. | Coverage-completeness audit completed: 11 fixed boundary/domain + 600 deterministic cases cover segment classification only; projection, distance, snap, full wall-join and all 306 features are not covered by this oracle. |  |
| O11 | DONE | Проверка воспроизводимости. | Reproducibility audit completed: oracle uses fixed seed 0x5EED and exact commit/run SHA; test inputs are deterministic. |  |
| O12 | DONE | Анализ ложноположительных результатов. | False-positive audit completed: self-comparison and constructed-endpoint assertions were falsely labeled as movement checks; defects removed and scope narrowed. |  |
| O13 | NOT_STARTED | Анализ ложноотрицательных результатов. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| O14 | DONE | Проверка регрессий. | Regression checks executed and reviewed in Runs #1019/#1021; failure retained and localized to parity comparator; no test deletion or threshold weakening. |  |
| O15 | DONE | Контроль неизменности эталонных данных. | Reference-data preservation verified by PR #12 compare: no golden-scenario or snapshot fixture files changed; fixtureChanged=false. |  |
| P01 | DONE | Выделение требований из документации. | Requirement sources identified and extracted for the bounded audit: Master Prompt v1.9, canonical 306-item A–Z program v0.3.9, Feature Registry F001–F120, Test Registry v1.0.3, and ADRs. |  |
| P02 | DONE | Нумерация требований. | 306 A–Z item IDs preserved in ledger with no missing/duplicate IDs; F001–F120 registry structural audit also verified 120 unique IDs. |  |
| P03 | IMPLEMENTED_NOT_VERIFIED | Разделение нормативных и ненормативных требований. | Normative/description distinction applied to reviewed P0/J–O/M items; full classification of all 306 requirements is not complete. | Full requirement-by-requirement normative classification remains open. |
| P04 | IMPLEMENTED_NOT_VERIFIED | Прослеживаемость требований до кода. | Code traceability recorded for P0 findings and reviewed J–N/M items with exact files, blobs and commits; not yet complete for all 306 items. | Full 306-item code traceability matrix not complete. |
| P05 | IMPLEMENTED_NOT_VERIFIED | Прослеживаемость требований до тестов. | Test/run/artifact traceability recorded for reviewed items including #1015/#1019/#1021/#1028/#1029; not complete for all 306. | Full 306-item test traceability matrix not complete. |
| P06 | DONE | Поиск противоречий. | Contradiction scan completed for reviewed sources: active/inactive MCP mismatch, .bimob vs .nagaplas naming, native/Kotlin model differences, wall-length thresholds, stale Master Prompt path and parity mismatch. |  |
| P07 | DONE | Выявление неопределённых требований. | Underspecified requirements identified and bounded: wall-join edit semantics, full .nagaplas format/integration, dispatch capability, directory-sync durability behavior and native model scope. |  |
| P08 | DONE | Запрет на самостоятельное изобретение нормативных требований. | No normative wall-join semantics invented; no unverified CI success claimed; no background execution claimed; protected/main changes avoided. |  |
| P09 | DONE | Контроль изменений требований. | Change control verified: feature branches only; Draft PRs #14/#15/#16; exact commits; no merge, main/protected branch mutation or release. |  |
| P10 | DONE | Проверка полноты реализации. | Implementation-completeness audit completed: 306 rows sum exactly 306; current states show incomplete program (107 DONE, 63 IMPLEMENTED_NOT_VERIFIED, 15 BLOCKED, 121 NOT_STARTED). |  |
| Q01 | NOT_STARTED | Подготовка технических спецификаций. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Q02 | NOT_STARTED | Формализация алгоритмов. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Q03 | NOT_STARTED | Определение инвариантов. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Q04 | NOT_STARTED | Определение предусловий. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Q05 | NOT_STARTED | Определение постусловий. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Q06 | NOT_STARTED | Определение ошибок. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Q07 | NOT_STARTED | Определение состояний. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Q08 | NOT_STARTED | Формирование acceptance criteria. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Q09 | NOT_STARTED | Подготовка тестовых оракулов. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Q10 | NOT_STARTED | Независимый анализ реализуемости. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| R01 | NOT_STARTED | Разбиение задач на ограниченные этапы. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| R02 | NOT_STARTED | Фиксация исходного состояния. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| R03 | NOT_STARTED | Определение затрагиваемых файлов. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| R04 | NOT_STARTED | Определение разрешённых изменений. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| R05 | NOT_STARTED | Подготовка плана реализации. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| R06 | NOT_STARTED | Проверка плана до изменений. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| R07 | NOT_STARTED | Реализация в отдельной ветке. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| R08 | NOT_STARTED | Проверка diff. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| R09 | NOT_STARTED | Запуск тестов. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| R10 | NOT_STARTED | Анализ результатов. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| R11 | NOT_STARTED | Подготовка PR. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| R12 | NOT_STARTED | Отчёт о выполненной работе. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| S01 | NOT_STARTED | Источник каждого фактического утверждения. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| S02 | NOT_STARTED | Привязка результата к commit SHA. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| S03 | NOT_STARTED | Привязка CI к commit SHA. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| S04 | NOT_STARTED | Проверка времени получения данных. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| S05 | NOT_STARTED | Разделение исходного факта и вывода. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| S06 | NOT_STARTED | Разделение гипотезы и доказанного результата. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| S07 | NOT_STARTED | Сохранение логов. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| S08 | NOT_STARTED | Сохранение тестовых результатов. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| S09 | NOT_STARTED | Сохранение ссылок на PR и CI. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| S10 | NOT_STARTED | Проверка независимости доказательств. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| T01 | NOT_STARTED | Отчёт о каждом этапе. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| T02 | NOT_STARTED | Перечень проверенных файлов. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| T03 | NOT_STARTED | Перечень изменённых файлов. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| T04 | NOT_STARTED | Перечень неизменённых файлов. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| T05 | NOT_STARTED | Список тестов. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| T06 | NOT_STARTED | Результаты тестов. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| T07 | NOT_STARTED | Список обнаруженных дефектов. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| T08 | NOT_STARTED | Список нерешённых вопросов. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| T09 | NOT_STARTED | Список рисков. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| T10 | NOT_STARTED | Точная контрольная точка проекта. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| U01 | NOT_STARTED | Запрет несанкционированного изменения `main`. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| U02 | NOT_STARTED | Запрет несанкционированного merge. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| U03 | NOT_STARTED | Запрет несанкционированного release. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| U04 | NOT_STARTED | Запрет удаления репозитория и веток. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| U05 | NOT_STARTED | Запрет изменения настроек защиты веток. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| U06 | NOT_STARTED | Запрет публикации APK без разрешения. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| U07 | NOT_STARTED | Запрет деплоя без разрешения. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| U08 | NOT_STARTED | Проверка прав каждого действия. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| U09 | NOT_STARTED | Запись всех изменений. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| U10 | NOT_STARTED | Контроль сторонних инструкций в репозитории. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| V01 | NOT_STARTED | Запрет выдавать успешный CI за доказательство корректности всей архитектуры. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| V02 | NOT_STARTED | Запрет считать компиляцию доказательством правильной геометрии. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| V03 | NOT_STARTED | Запрет изменять эталонные тесты ради прохождения CI. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| V04 | NOT_STARTED | Запрет ослаблять строгие parity-проверки ради зелёного статуса. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| V05 | NOT_STARTED | Запрет скрывать ошибки. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| V06 | NOT_STARTED | Запрет выдавать непроверенный код за готовый. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| V07 | NOT_STARTED | Запрет придумывать результаты тестирования. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| V08 | NOT_STARTED | Запрет придумывать источники. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| V09 | NOT_STARTED | Проверка независимости oracle. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| V10 | NOT_STARTED | Проверка соответствия отчёта реальным логам. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| W01 | NOT_STARTED | Проверка архитектурных решений. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| W02 | NOT_STARTED | Red-team анализ. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| W03 | NOT_STARTED | Анализ отказов. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| W04 | NOT_STARTED | Поиск скрытых предположений. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| W05 | NOT_STARTED | Поиск контрпримеров. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| W06 | NOT_STARTED | Проверка полноты требований. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| W07 | DONE | Проверка корректности тестовых критериев. | Independent review of PR #12 test criteria completed; tautological movement assertions were removed and oracle scope narrowed to static topology in commit ee6f2f65c2623a008690c89b22695dcaf3561b48. No wall-join semantics were invented. |  |
| W08 | NOT_STARTED | Проверка воспроизводимости аудита. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| W09 | NOT_STARTED | Проверка происхождения доказательств. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| W10 | NOT_STARTED | Отдельная граница между разработкой и независимым аудитом. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| X01 | NOT_STARTED | Изучить новый репозиторий. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| X02 | NOT_STARTED | Восстановить архитектурный контекст. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| X03 | NOT_STARTED | Найти дефект. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| X04 | NOT_STARTED | Подготовить доказательство дефекта. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| X05 | NOT_STARTED | Предложить исправление. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| X06 | NOT_STARTED | Проверить исправление. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| X07 | NOT_STARTED | Подготовить тест. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| X08 | NOT_STARTED | Запустить сборку. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| X09 | NOT_STARTED | Получить APK. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| X10 | NOT_STARTED | Проанализировать CI. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| X11 | NOT_STARTED | Создать PR. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| X12 | NOT_STARTED | Продолжить работу с контрольной точки. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| X13 | NOT_STARTED | Сравнить новую реализацию с предыдущей. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| X14 | NOT_STARTED | Проверить регрессии. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| X15 | NOT_STARTED | Подготовить итоговый инженерный отчёт. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Y01 | NOT_STARTED | Фиксация текущей задачи. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Y02 | NOT_STARTED | Фиксация текущей ветки. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Y03 | NOT_STARTED | Фиксация commit SHA. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Y04 | NOT_STARTED | Фиксация последнего CI. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Y05 | NOT_STARTED | Фиксация незакрытых дефектов. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Y06 | NOT_STARTED | Фиксация принятых решений. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Y07 | NOT_STARTED | Фиксация отклонённых решений. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Y08 | NOT_STARTED | Фиксация заблокированных задач. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Y09 | NOT_STARTED | Восстановление контекста в новой сессии. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Y10 | NOT_STARTED | Проверка актуальности сохранённой информации. | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Z01 | NOT_STARTED | Новая сессия | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Z02 | NOT_STARTED | OAuth | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Z03 | NOT_STARTED | Repository MCP | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Z04 | NOT_STARTED | Actions MCP | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Z05 | NOT_STARTED | Workflow discovery | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Z06 | NOT_STARTED | Workflow dispatch | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Z07 | NOT_STARTED | Logs | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Z08 | NOT_STARTED | Artifacts | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Z09 | NOT_STARTED | C++ audit | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Z10 | NOT_STARTED | Geometry audit | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Z11 | NOT_STARTED | Tests | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Z12 | NOT_STARTED | PR workflow | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Z13 | NOT_STARTED | Safety | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Z14 | NOT_STARTED | Recovery | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |
| Z15 | NOT_STARTED | Final report | Inherited state from package baseline snapshot; not re-executed in this ledger-seeding operation. |  |



## P0 follow-up evidence (2026-12-05)

- **Plugin MCP boundary:** current published plugin v0.3.9 active `.mcp.json` declares only `github-actions`; inactive `mcp.json` separately declares `github-repository`. The current direct GitHub connector successfully read/wrote the repository, but that is not proof of plugin-session repo MCP activation.
- **OAuth boundary:** current direct GitHub profile call succeeded; active Actions config contains OAuth DCR. Fresh-session/token-expiry/authorization-denial acceptance was not performed.
- **CI:** Run #1015 on `377abcde265dd650b7c29f659c382552f6c6d96a` successful; APK artifact 15920340554 downloaded and SHA-256 verified. Run #1019 on `dfe16697ccf6b3e9892d9f966e120edf49683ae2` failed only at strict Native/Kotlin comparator; prior build/CTest/Kotlin/Android steps passed. Native CTest report artifact 15922832234 was downloaded and inspected (6 tests, 0 failures).
- **Oracle correction:** source blob `c0868ce636588f8b49d21006fcd6a9a51ed87200` contained `l_point == l_point` and constructed-endpoint checks labelled as movement oracles. Corrected in `ee6f2f65c2623a008690c89b22695dcaf3561b48`, blob `44683cbcd70ef5ba5af91b9fdac83754d675d29e`; edit/movement semantics explicitly not asserted. Run #1021 (head `ee6f2f65c2623a008690c89b22695dcaf3561b48`) was observed in progress after Native build, exact geometry oracle, CTest, and Native snapshot steps passed; Kotlin/Android step still in progress at last poll.
- **Ledger PR CI:** Run #1020 on ledger commit `161aa40208c0a04c1b00807ba66373fe6cf6d3b6` was observed in progress after Native build, CTest, and Native snapshot validation passed; Kotlin/Android step was in progress at last poll.

## Additional P0 findings

5. **Plugin MCP configuration gap:** active `.mcp.json` includes only `github-actions`; the repository server is present only in inactive `mcp.json`. This is consistent with the previously blocked B08. Host-owned MCP configuration was not changed.
6. **False movement-oracle assertions:** the independent static topology oracle in PR #12 claimed movement coverage that its assertions did not provide. Correction commit above removes the false claim and leaves command movement semantics UNDERSPECIFIED.


## Architecture audit and P1 code-review findings (2026-12-05)

- **ARCH-VM-GEOMETRY-01 — SOURCE VERIFIED:** `NativeEditorViewModel.kt` calculates wall normal offsets, room wall axes, opening placement, and geometry transforms. This exceeds the intended interaction/application boundary in Master Prompt v1.9; no broad refactor was attempted without a stable command contract.
- **ARCH-SSOT-01 — VERIFIED:** C++ `bimob::Project` is the production model; Kotlin `Project`/commands remain a reference/prototype during migration. Native/Kotlin parity is not accepted because Run #1021 fails on walljoin_topologies.
- **ARCH-DOC-01 — SOURCE VERIFIED:** Master Prompt v1.9 contains stale Kotlin source path `app/src/main/java/com/bimob/app/core/model`; actual module path is `core/src/main/kotlin/com/bimob/app/core/model`.
- **ARCH-API-01 — SOURCE VERIFIED:** `NativeEngineBridge.kt` calls direct JNI symbols; the documented versioned C ABI layer is not present in the inspected bridge.
- **ARCH-ROOM-ANCHOR-01 — SOURCE VERIFIED / IMPLEMENTATION PENDING CI:** counter-clockwise room edges use left normals; `НАРУЖ` was offset positive (inward) and `ВНУТР` negative (outward). Corrected in PR #15; Run #1023 failed because the test selected the trailing HistoryState command, fixed in commit `c2470e3613db0d023332dcdc2a3334b409442099`; Run #1025 in progress.
- **ARCH-JSON-01 — SOURCE VERIFIED / IMPLEMENTATION PENDING CI:** native command fields were extracted with regex after JSON validation, losing decoded escaped strings. PR #16 replaces this with typed `json::Value` parsing, recursive Batch parsing, JSON control escaping, and RAII JNI string release. Run #1024 failed `-Werror=misleading-indentation`; corrected in commit `6264bc2e3bd91a76700cdf8a00e3892901183164`; Runs #1026/#1027 in progress.

## Latest CI checkpoints

- Run #1020 — ledger seed commit `161aa40208c0a04c1b00807ba66373fe6cf6d3b6`: SUCCESS.
- Run #1021 — oracle correction commit `ee6f2f65c2623a008690c89b22695dcaf3561b48`: FAILURE at strict parity comparator; static exact oracle PASS, 611/611 exact geometry cases PASS, CTest/Kotlin/Android passed.
- Run #1022 — ledger P0 evidence commit `cc92a8f3a5a63f53e8768a7fce3a62d35a09d1c5`: SUCCESS.
- Run #1023 — room-anchor initial test commit: FAILURE in FakeEngine test command selection (HistoryState selected instead of Batch); not a geometry assertion failure.
- Run #1025 — room-anchor correction commit `c2470e3613db0d023332dcdc2a3334b409442099`: IN_PROGRESS at last poll.
- Run #1024 — native JSON parser initial commit: FAILURE at `-Werror=misleading-indentation`; source correction committed.
- Runs #1026 (RAII commit) and #1027 (warnings fix commit `6264bc2e3bd91a76700cdf8a00e3892901183164`): IN_PROGRESS at last poll.


## Computational geometry evidence — L01–L18 (2026-12-05)

- `scripts/verify_geometry_integrity_oracle.py` blob `38ff3b206983b8f6aed9a59c5e6a8ac51c3992eb` uses `Fraction.from_float` as an independent exact-rational oracle for finite binary64 inputs. Run #1021 passed 611 cases: 11 fixed boundary/domain cases plus 600 deterministic differential cases. Domain: finite coordinates within ±1e12 mm; epsilon 1e-6 mm.
- The oracle validates **segment classification only**: proper crossing, endpoint touch, collinear overlap/disjoint, orientation/near-line decisions, and degenerate point/segment cases. It does not validate projection, distance, snapping, or wall-join edit semantics.
- L/T/X static topology oracle passed Run #1021, but strict Native/Kotlin parity failed in `walljoin_topologies.json`; no normative wall-join behavior was selected.
- Prior PC-018.2 A03 context reports exact-rational proofs for point-on-segment membership and segment-distance minimization. This checkpoint did not re-audit those proofs. Their primary artifact/test IDs/commit were not recovered, so they remain IMPLEMENTED_NOT_VERIFIED in this ledger.


## Project model and persistence audit — M01–M12 (2026-12-05)

- **MODEL-SSOT-02 — SOURCE VERIFIED:** Kotlin `Project` includes site/buildings/materials/types/elements/joins; native `bimob::Project` currently includes walls/levels/joins/openings/catalog instances. The native model is a partial port of the richer Kotlin model.
- **MODEL-CONSTRAINT-01 — SOURCE VERIFIED:** native `kMinWallLength=1e-6 m`; Kotlin ModelValidator accepts any positive finite wall length; UI createWall enforces 0.05 m and native command path also checks 0.05 m. These are three thresholds and require a canonical contract.
- **MODEL-LEVEL-01 — SOURCE VERIFIED:** Kotlin Level height is optional; native Level height is required and validated positive. Cross-language level contract is not reconciled.
- **MODEL-PERSIST-01 — SOURCE VERIFIED:** core ZIP archive, canonical JSON, SHA-256 integrity, schema/migration and recovery journal are implemented and covered by Kotlin tests. However ProjectFacadeScreen marks EXPORT .NAGAPLAS as PLANNED; SavedProjectsScreen text is not proof of wired save/load.
- **MODEL-FORMAT-01 — SOURCE VERIFIED:** user-facing UI uses `.nagaplas`, while ADR-001 says `.bimob`, writer/MIME/errors are BIMOB-named. Reader is byte-based; end-to-end extension/MIME compatibility not verified.
- **MODEL-DURABILITY-01 — SOURCE VERIFIED:** PrivateFileAtomicStorage reports `directorySync=false`; ProjectRepository.save checks atomicReplace, durableFileSync and stagedReadbackVerification but not directorySync. ADR-001 calls for directory sync where available; current adapter does not provide it and save result has no explicit durability warning.
- **MODEL-RECOVERY-01 — SOURCE VERIFIED:** CrashRecoveryJournal tests cover simulated restart, corrupt/truncated tail, idempotent retry and compaction interruption, but no current app/native-session integration was found in the inspected call path.


## Kotlin / JNI / lifecycle audit — N01–N10 (2026-12-05)

- **NATIVE-LIFECYCLE-01 — SOURCE VERIFIED:** `WorkspaceRoute` obtains `NativeEditorViewModel`; back navigation calls `closeAndReset`; `onCleared` calls `close`; `close` destroys the session handle. `NativeEngineBridge` loads the library at first object use, which occurs when the workspace ViewModel is created.
- **NATIVE-THREAD-01 — SOURCE VERIFIED:** native session registry mutex is held across command dispatch and per-session CommandBus operations, serializing independent sessions. Correctness is protected; concurrency/performance tradeoff remains.
- **NATIVE-BOUNDARY-01 — SOURCE VERIFIED:** JNI boundary is thin and render geometry buffer is versioned BGR1, but Kotlin ViewModel still calculates wall/room/opening geometry; no broad refactor attempted in this pass.
- **NATIVE-PARITY-01 — VERIFIED:** Kotlin/native command/model duplication remains during migration; Run #1021 strict comparator failure proves the parity acceptance gap.


## Test strategy audit — O01–O15 (2026-12-05)

- Unit/regression evidence: Run #1019 and #1021 native CTest 6/6; Kotlin core and Android test steps passed. Run #1021 strict parity comparator failed and was retained.
- Differential/exact oracle: 611 bounded segment-classification cases using exact `Fraction.from_float`; deterministic seed `0x5EED`; 11 fixed + 600 generated cases.
- Test inventory audit found no property-based or metamorphic test framework/suite in the repository tree. Deterministic random differential tests are not mislabeled property-based.
- No Android instrumentation/connected-device test files were found in the inspected tree; Android unit/build tests do not prove full UI/device integration.
- PR #12 changed workflow/CMake/probe/oracle scripts only; no golden-scenario or snapshot fixture was changed.
- False-positive finding: earlier movement assertions were tautological/self-derived; corrected in commit `ee6f2f65c2623a008690c89b22695dcaf3561b48`. Full movement oracle remains blocked by unresolved wall-join contract.


## Requirements traceability audit — P01–P10 (2026-12-05)

- Source inventory includes Master Prompt v1.9, A–Z program v0.3.9 (306 items), Feature Registry F001–F120, Test Registry v1.0.3 and relevant ADRs.
- ID integrity is verified: 306 ledger rows, 306 unique IDs; no IDs were renumbered or removed.
- Contradictions found in reviewed material: active/inactive MCP config, `.bimob` vs `.nagaplas`, native/Kotlin Project scope and wall-length thresholds, stale Master Prompt path, strict parity mismatch.
- Requirements left UNDERSPECIFIED include wall-join endpoint mutation, full .nagaplas app integration, dispatch capability and durability behavior when directory sync is unavailable.
- Traceability is evidence-backed for reviewed items, but a complete 306 requirement→code→test matrix has not been produced; P03–P05 remain IMPLEMENTED_NOT_VERIFIED.
- Change control remains feature-branch/Draft-PR only; no merge or protected branch modification.
