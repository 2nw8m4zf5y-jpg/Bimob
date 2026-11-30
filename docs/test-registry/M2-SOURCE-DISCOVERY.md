# NAGAPLAS M2 — Source Discovery Record

**Record:** M2-SOURCE-DISCOVERY-001  
**Version:** 0.1.1  
**Status:** DRAFT / PARTIAL / NOT CANONICAL  
**Branch:** `feature/model-core-v1`  
**Commit chain:** `3464323` → `7125400` → `a709075`  
**Discovery date:** 2026-11-30

## 1. Purpose
Record source-discovery work without promoting candidate identifiers into the canonical 96-ID inventory or falsely closing reconciliation.

## 2. Repository and CI audit correction
The M2 documents were added in commit `71254006341f47a68b3a6f03cdb05c2dbde5c43f`, then regex notation corrected in `a7090753699bc470209e07f3a1e54a2c60f7222f`. The latter's parent is `7125400`; `3464323` is the grandparent/baseline, not its direct parent.

**M1 validation CI was triggered and passed on both M2 commits:**
- Run #8, ID `46356538269`, commit `7125400`, Success.
- Run #9, ID `46356571776`, commit `a709075`, Success.
- Job: `Draft 2020-12 + Ajv + RC-01..RC-20`, conclusion Success.

This corrects the earlier statement that CI was not run for the M2 documentation commit. Run #9 confirms that the M2 documents did not break the existing M1 validation workflow; it does **not** validate candidate extraction logic or establish inventory reconciliation.

## 3. Retrieved Library source artifacts
These artifacts were materialized from ChatGPT Library and hashed as exact retrieved bytes. The two CS contracts are conversation-exported text; original authoring format and approval state remain unverified. Hashes identify retrieved artifacts, not presumed originals.

| Source | Artifact | Size | SHA-256 | Status |
|---|---|---:|---|---|
| CS-01 | Вставленный текст(3).txt | 18,670 | 7b39ab6cecb54e8a7fc140287ff7829ea9b1a5e51ccc9f200f1e8bd27b59f219 | Retrieved text; draft |
| CS-02 | Вставленный текст(4).txt | 22,432 | 74dd7a04374e1936ae94e6b65877f89469dc34de14b03a7a2f8a91d095bc6883 | Retrieved text; draft |
| Pilot selection | PASS-A-PILOT-SELECTION.md | 9,368 | 40f509afa182b3b97d15c386fc3ac582c27f42c39ca34ff4736f21898fc993a0 | REVIEW; source verification pending |
| Pilot selection | PASS-A-PILOT-SELECTION.json | 10,641 | c0e50a8345b04a3369a49e32f54b1ed1288abdd2d5d39aec0710c2cbb1a24a28 | REVIEW; source verification pending |
| Feature source | NAGAPLAS_Features_F001_F120.csv | 101,404 | da4980a175ed1bd8c440a98b4249e89b32dd03df93e18bddf170a6d48ee453bf | Feature inventory, not Test-ID inventory |

CS-01 and CS-02 text artifacts were independently materialized and inspected for token occurrences in this revision. The other Library artifacts listed above have hashes recorded but were not content-inspected during this extraction step.

## 4. Candidate Test IDs and extraction controls
Discovery uses a broad regex `TEST\.[A-Z0-9_.-]+` to find possible tokens, strips trailing sentence punctuation, then deduplicates normalized exact strings. Each candidate is separately classified against canonical schema pattern:

`^TEST\.[A-Z0-9_.]+\.[0-9]{3}$`

The hyphen is intentionally absent from the canonical pattern. Nonconforming legacy-like tokens must be retained as discovery findings, marked noncanonical, and excluded from canonical registration until reviewed. Every extracted occurrence now records source, line locator, and context snippet.

- CS-01: 13 unique candidate IDs, 28 occurrences.
- CS-02: 12 unique candidate IDs, 13 occurrences.
- Cross-source overlap: 2 IDs (`TEST.LIFECYCLE.001`, `TEST.SCHEMA.NEGATIVE.001`).
- Combined: 23 unique IDs, 41 occurrences.
- All 23 candidates match the canonical pattern.
- No candidate is mapped to a canonical Registry ID.

Regression examples are encoded in the JSON: `See TEST.AI.SAFETY.001.` must extract without the trailing period; `TEST.LEGACY-01` must be retained and classified noncanonical.

Detailed occurrences and locators are in `M2-CANDIDATE-TEST-IDS.json`.

## 5. Exclusions
- PASS-A-PILOT-SELECTION defines pilot scope, risks and candidate dependencies; it is not the 96-ID source inventory.
- NAGAPLAS_Features_F001_F120.csv is a Feature register (F-ID), not a Test-ID inventory. No F-ID is counted as a Test ID.
- Current registry has six Full Definitions; these do not prove the original source set.

## 6. Audit findings disposition
- **M2-AUD-01 (MEDIUM):** addressed in v0.1.1. Broad discovery and canonical classification are separated; trailing punctuation normalization and regression cases documented.
- **M2-AUD-02 (LOW):** addressed. Commit parent chain and M1 CI runs #8/#9 recorded accurately.
- **M2-AUD-03 (MEDIUM):** addressed for the 23 recovered candidates by adding per-occurrence source/line/context locators. A mapping to existing Registry IDs is intentionally not inferred.
- **Legacy naming risk:** unresolved. Category markers IR/AR/NIR/B/M are not evidence of the original 96 ID set. Mapping requires source evidence and explicit reconciliation.

## 7. Open source-recovery gaps
1. Original TEST_ID_INVENTORY not recovered; filename, format, version and checksum unknown.
2. CS-03 through CS-09 originals not recovered in this pass.
3. QA source / full test-case list not recovered.
4. Exact 96-ID set unverified. Candidate set from CS-01/02 must not be used to claim reconciliation.
5. CS-01/CS-02 provenance remains provisional; approval/original source format not established.
6. Source artifacts remain in ChatGPT Library; Git currently stores extraction results and hashes, not the original retrieved bytes.

## 8. M2 status
- SOURCE_DISCOVERY: PARTIAL
- CANDIDATE_IDS: 23 / occurrences: 41
- CANONICAL_PATTERN_CHECK: 23/23 PASS (candidate-level classification only)
- ORIGINAL_INVENTORY: NOT_RECOVERED
- CLAIMED_96_RECONCILIATION: NOT_RUN / BLOCKED
- MAPPING_DOCUMENTS: NOT_CREATED
- CS-03…CS-09 / QA inventory: NOT_RECOVERED
- PASS-A-PILOT-SELECTION: REVIEW / SOURCE_VERIFICATION_PENDING

## 9. Next action
Continue searching Library and prior conversation artifacts for CS-03…CS-09, QA source, original 96-ID inventory and source mapping. On recovery, preserve exact bytes, calculate SHA-256, extract IDs with locators, and compare sets. Do not invent missing IDs or map by name similarity alone.
