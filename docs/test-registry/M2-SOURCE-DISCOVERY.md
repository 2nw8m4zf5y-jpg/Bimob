# NAGAPLAS M2 — Source Discovery Record

**Record:** M2-SOURCE-DISCOVERY-001  
**Version:** 0.1.3  
**Status:** DRAFT / PARTIAL / NOT CANONICAL  
**Branch:** `feature/model-core-v1`  
**Commit chain:** `3464323` → `7125400` → `a709075` → `8198828`  
**Discovery date:** 2026-11-30

## 1. Purpose
Maintain source discovery and candidate extraction without promoting unverified IDs into the canonical inventory or closing reconciliation by assumption.

## 2. CI status correction
Run #10, ID `46357195487`, commit `8198828`, workflow **NAGAPLAS Test Registry M1 Validation** completed **SUCCESS**. Job `Draft 2020-12 + Ajv + RC-01..RC-20` succeeded. Evidence artifact:
- `test-registry-m1-evidence-8198828f7d3b71aa2d9611833ff0310cd8a9d3ef`
- Size: 1,672 bytes
- SHA-256: `d87764fd8130252d4eee2f901f577e1a624fd86645a001fb218fb6dc53152bce`

This proves the M1 workflow passed on this commit, not M2 extraction structural validation (which is being added separately).

## 3. Complete scan of Library text artifacts
Library listing was enumerated (148 entries across pages). All available `Вставленный текст*.txt` artifacts were materialized and inspected, including numbered 1–7 and the unnumbered file. Exact retrieved byte hashes:

| Artifact | Size | SHA-256 | Classification / result |
|---|---:|---|---|
| Вставленный текст.txt | 26,241 | 8f88adf82e82c1d60602216b6b5703faa59e28588b1897997e1a95479b811afb | Build log; not inventory |
| Вставленный текст(1).txt | 36,320 | 805d5396fd2ab7391366a00b9bda33c17c26d07085d67a14cdafefa78f01e829 | UI implementation text; no CS/Test IDs |
| Вставленный текст(2).txt | 17,230 | 3a3d74f4fc7bea1093573d62e871ef828934e7b4a6d34926ef3fe4b1f8538d2f | Architecture critique; no CS/Test IDs |
| Вставленный текст(3).txt | 18,670 | 7b39ab6cecb54e8a7fc140287ff7829ea9b1a5e51ccc9f200f1e8bd27b59f219 | CS-01 draft; extracted earlier |
| Вставленный текст(4).txt | 22,432 | 74dd7a04374e1936ae94e6b65877f89469dc34de14b03a7a2f8a91d095bc6883 | CS-02 draft; extracted earlier |
| Вставленный текст(5).txt | 16,058 | 960f65be6e9bfcf8c0b157b5fd5f93c40354bdf2c05be9b01c1294b951910de5 | JSON Schema candidate; inventory type referenced, no ID list |
| Вставленный текст(6).txt | 13,109 | 32442642fa5921887c7177129e8557dc59d2d222bd4bbe1635e548e5ad17e0d7 | Registry candidate; claims 96, inventory version NOT_RECOVERED, checksum null; includes placeholders |
| Вставленный текст(7).txt | 15,008 | 97d34cbcdf61d0a691970d2f27431e9a632768586f2456ab2d8c8c353a6fd84 | Registry/reconciliation specification; states 96, no inventory ID list |

## 4. Search outcome
Terms searched within the text artifacts: CS-03…CS-09, TEST_ID_INVENTORY, 96, IR-, AR-, NIR-.

- CS-03…CS-09 source files: **not recovered**. They appear as cross-references/dependencies in CS-01/CS-02, not as their own source documents.
- Original QA/Test-ID inventory: **not recovered**.
- A claimed count of 96 is confirmed in registry candidate documents `Вставленный текст(6).txt` and `Вставленный текст(7).txt`.
- Actual 96-ID list, original inventory version, and checksum remain absent.
- Registry candidates contain legacy category placeholders for IR, AR, NIR, B and M. These are markers, not test IDs; exact counts are unknown. This does not establish a legacy-to-TEST.* mapping.
- Files 1 and 2 are not source inventory/contracts; file 5 is schema material; unnumbered file is build output.

This is a timeboxed exhaustive scan of the currently listed Library text artifacts, not proof that no source exists in unexported prior chats or external archives.

## 5. Candidate Test IDs
CS-01/CS-02 candidate extraction remains:
- 23 unique IDs, 41 occurrences
- 13 candidates from CS-01 (28 occurrences)
- 12 candidates from CS-02 (13 occurrences)
- 2 cross-source duplicate IDs
- 23/23 canonical pattern matches
- each occurrence has source, locator and context
- no mapping to canonical registry entries

The JSON is versioned `0.1.2` and includes scan inventory and SHA-256 records.

## 6. M2-AUD-04 — automated structural validation
Added a standalone Python validator and regression tests (no external dependency):
- JSON syntax
- candidate IDs uniqueness
- declared candidate count equals list length
- occurrence list is non-empty per candidate
- SHA-256 field format
- occurrence source is declared and has source hash
- non-empty source locator/context
- canonical-pattern classification boolean matches regex
- total occurrence count matches declaration

Regression tests cover duplicate IDs, empty occurrences, count mismatch, invalid SHA-256, canonical flag mismatch and missing locator. CI runs M2 validation separately from M1 schema validation; M2 candidates are not fed into canonical Registry schema.

## 7. CI verification of M2-AUD-04\n\n- Run #14 / ID `46357698993`: **SUCCESS** (20s workflow; validation job success).\n- Commit: `c3a89c497e958897f7419d1bae980fe89615de10`.\n- M1: 20/20 PASS. M2 candidate checks: 8/8 PASS. Regression tests: 7/7 PASS.\n- Evidence artifact: `test-registry-m1-evidence-c3a89c497e958897f7419d1bae980fe89615de10`, 2,168 bytes, SHA-256 `67a18634bce9952ab5c0d0d1a352c69567cd88a17548ab937e1817544aa6ab31`.\n- A transient failed run #13 was caused by an escaped literal `\\n` in the workflow path filter; corrected before Run #14. The canonical ID regex escaping and Library source SHA were also corrected and verified on the passing commit.\n\n## 8. M2 status
- SOURCE_DISCOVERY: PARTIAL (Library text-artifact scan exhausted)
- CANDIDATE_IDS: 23 / occurrences: 41
- ORIGINAL_INVENTORY: NOT_RECOVERED
- CLAIMED_96: CONFIRMED AS CLAIM ONLY
- ACTUAL_96_IDS: NOT_RECOVERED
- CLAIMED_96_RECONCILIATION: NOT_RUN / BLOCKED
- CS-03…CS-09: NOT_RECOVERED
- QA INVENTORY: NOT_RECOVERED
- LEGACY ID MAPPING: NOT_CREATED
- M2 CI structural checks: VERIFIED PASS in Run #14 on commit `c3a89c497e958897f7419d1bae980fe89615de10`

## 9. Next
M2 source search is timeboxed and exhausted for currently listed Library text artifacts. Continue development of C++20 Core with source provenance discipline: recovered/direct IDs may be mapped; missing historical IDs must remain missing and any necessary reconstructed/project-designed tests must be explicitly labeled, with mapping document and evidence. Do not present reconstructed IDs as recovered originals.
