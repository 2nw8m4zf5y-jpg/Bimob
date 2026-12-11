# NAGAPLAS TEST-REGISTRY v1.0.3 — Delta rev 15

**Base:** Rev 14 (REJECTED)
**Status:** DRAFT / PATCH CANDIDATE
**Scope:** schema, registry JSON, Markdown contract
**Branch target:** `feature/model-core-v1`
**GitHub:** persisted as patch candidate in commit `dca06c3f69db884d24cf96b2f1bf11ce94df94fa`

## Changes

### `schemas/test-registry.schema.json`
- R14-02 / R14-03 / DEF-05: unified Restricted SemVer regex in all six version fields: `^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)$`.
- R14-05 / DEF-01: conditional `critical_refs` minimum one when `contract_refs` or `pilot_refs` is nonempty.
- R14-06: explicit `anyOf` string SHA-256 or null for three checksum fields.

### `TEST-REGISTRY.json`
- DEF-01: add Pilot critical refs to `TEST.PILOT2.DEFERRED.DEPS.001` and `TEST.PILOT3.CLOSURE.001`; exact refs: `PILOT / PASS-A-PILOT-SELECTION / PILOT-2-SCOPE-CLASSIFICATION` and `PILOT / PASS-A-PILOT-SELECTION / PILOT-3-DEPENDENCY-CLOSURE` (copied from existing `pilot_refs`).
- DEF-02: `unreconciled_estimate` changed 90 → 96.

### `TEST-REGISTRY.md`
- §6a.4: count formula uses `claimed_count - reconciled_source_id_count`.
- §6b: specifies raw-byte SHA-256; absent/null checksum and empty mapping set yield `NOT_VERIFIED`; `VERIFIED` requires all evaluated checksums match; mismatch prevents verification; structural and integrity statuses remain separate.
- §7: planning estimate 90 → 96.
- §8 SI-05: synchronized formula.

## Regression checks

| Check | Expected | Candidate result |
|---|---|---|
| JSON parse schema | Valid | PASS |
| JSON parse registry | Valid | PASS |
| Draft 2020-12 schema meta-validation | Valid | PASS |
| Registry against updated schema | 0 errors | PASS |
| Restricted SemVer valid probes `0.0.0`, `1.2.3`, `10.12.3` | Accept | PASS |
| Restricted SemVer leading-zero probes `01.2.3`, `1.02.3`, `1.2.03` | Reject | PASS |
| Conditional critical refs with nonempty pilot/contract refs but empty critical refs | Reject | PASS |
| Conditional critical refs with at least one critical ref | Accept | PASS |
| Checksum valid lowercase 64-hex | Accept | PASS |
| Checksum null | Accept | PASS |
| Invalid checksum string | Reject | PASS |
| Empty mapping documents | Integrity NOT_VERIFIED | Contract documented; no runtime integrity tool test |
| Raw-byte checksum match/mismatch | VERIFIED / not VERIFIED | NOT_RUN (no mapping artifacts) |
| Count reconciliation | 96 | PASS |
| §6a.4, §7, SI-05 formula/value consistency | Consistent | PASS |
| Ajv / Node.js | Independent validator | NOT_RUN |

## Status

- Rev 14: `REJECTED`
- Delta rev 15: `PATCH CANDIDATE`
- Schema + Registry validation: `PASS` (candidate, 0 errors)
- Ajv: `NOT_RUN`
- Baseline: `NOT_FROZEN`
- Approval: `NOT_ASSIGNED`
- Raw standalone source bytes: `NOT_VERIFIED`; source was extracted from combined DOCX

## Repository persistence correction

This candidate is already committed to `feature/model-core-v1`. GitHub status is `CHANGED` for this branch; `main` remains untouched. The initial local-preparation wording above has been corrected in this revision of the Delta record.
