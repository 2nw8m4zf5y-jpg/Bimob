# NAGAPLAS M2 — Source Discovery Record

**Record:** M2-SOURCE-DISCOVERY-001  
**Version:** 0.1.0  
**Status:** DRAFT / PARTIAL / NOT CANONICAL  
**Repository ref inspected:** feature/model-core-v1 @ 346432371412b49c30789057a244dc325688efe8  
**Discovery date:** 2026-11-30

## 1. Purpose
Record an initial source-discovery pass for M2 without promoting candidate identifiers into the canonical 96-ID inventory or falsely closing reconciliation.

## 2. Repository inspection
The recursive Git tree at the inspected commit contains the registry, schema, Rev-15 delta and M1 validator, but no original TEST_ID_INVENTORY, CS-01…CS-09 source files, QA inventory, PASS-A-PILOT-SELECTION record, or source mapping documents. This is a repository-scope finding, not a claim that such files do not exist elsewhere.

## 3. Retrieved Library source artifacts
These artifacts were materialized from ChatGPT Library and hashed as the exact retrieved bytes. The two CS contract artifacts are conversation-exported text; their original authoring format and approval state are not independently established. Hashes identify retrieved artifacts, not presumed original source files.

| Source | Artifact | Size | SHA-256 | Status |
|---|---|---:|---|---|
| CS-01 | Вставленный текст(3).txt | 18,670 | 7b39ab6cecb54e8a7fc140287ff7829ea9b1a5e51ccc9f200f1e8bd27b59f219 | Retrieved text; draft |
| CS-02 | Вставленный текст(4).txt | 22,432 | 74dd7a04374e1936ae94e6b65877f89469dc34de14b03a7a2f8a91d095bc6883 | Retrieved text; draft |
| Pilot selection | PASS-A-PILOT-SELECTION.md | 9,368 | 40f509afa182b3b97d15c386fc3ac582c27f42c39ca34ff4736f21898fc993a0 | REVIEW; source verification pending |
| Pilot selection | PASS-A-PILOT-SELECTION.json | 10,641 | c0e50a8345b04a3369a49e32f54b1ed1288abdd2d5d39aec0710c2cbb1a24a28 | REVIEW; source verification pending |
| Feature source | NAGAPLAS_Features_F001_F120.csv | 101,404 | da4980a175ed1bd8c440a98b4249e89b32dd03df93e18bddf170a6d48ee453bf | Feature inventory, not Test-ID inventory |

## 4. Candidate Test IDs
Extraction used exact-token regex `TEST\\.[A-Z0-9_.-]+`, then exact-string deduplication. CS-01 yielded 13 IDs; CS-02 yielded 12; combined unique set is 23. Duplicates across sources: TEST.LIFECYCLE.001 and TEST.SCHEMA.NEGATIVE.001.

The detailed source-to-ID list is in `M2-CANDIDATE-TEST-IDS.json`.

## 5. Exclusions
- PASS-A-PILOT-SELECTION defines pilot scope, risks and candidate dependencies; it is not the 96-ID source inventory.
- NAGAPLAS_Features_F001_F120.csv is a Feature register (F-ID), not a Test-ID inventory. Its hash is provenance only; no F-ID is counted as a Test ID.
- Current registry has six full definitions; these do not prove the original source set.

## 6. Open source-recovery gaps
1. Original TEST_ID_INVENTORY not recovered; filename, format, version and checksum unknown.
2. CS-03 through CS-09 originals not recovered in this pass.
3. QA source / full test-case list not recovered.
4. Exact 96-ID set unverified. The 23 extracted tokens are candidates from two draft text artifacts and must not be used to claim reconciliation.
5. CS-01/CS-02 provenance is provisional; original source bytes/approval must be established before canonical mapping.

## 7. M2 status
- SOURCE_DISCOVERY: PARTIAL
- CANDIDATE_IDS: 23
- ORIGINAL_INVENTORY: NOT_RECOVERED
- CLAIMED_96_RECONCILIATION: NOT_RUN / BLOCKED
- MAPPING_DOCUMENTS: NOT_CREATED
- CS-01 / CS-04 / CS-07: OPEN
- PASS-A-PILOT-SELECTION: REVIEW / SOURCE_VERIFICATION_PENDING

## 8. Next action
Continue searching Library and prior conversation artifacts for CS-03…CS-09, QA source, original 96-ID inventory and CS-01/CS-04/CS-07 originals. On recovery, preserve source bytes, calculate SHA-256, extract IDs with source locators, and compare sets. Do not invent missing IDs.
