# NAGAPLAS — D1 CONTRACT v10.7
## Reconstruction working copy

> **STATUS: INCOMPLETE RECONSTRUCTION — NOT THE ORIGINAL DOCUMENT — NOT NORMATIVE — NOT FOR IMPLEMENTATION.**
>
> This file is a controlled recovery record. It must not be cited as the original D1 Contract v10.7 and must not be used to authorize implementation. Exact normative text that could not be recovered is deliberately left unresolved rather than recreated from assumptions.

## 1. Repository and recovery scope

- Repository: `2nw8m4zf5y-jpg/Bimob`
- Target branch: `feature/d1-wall-topology-adapter`
- Base SHA recorded in the supplied v10.7 patch: `377abcde265dd650b7c29f659c382552f6c6d96a`
- Branch tip observed during recovery: `5d3e54163ebd7ffce93671a4e97a61fdbd94352d`
- Recovery date: 2026-12-01
- Source code changes: none made by this recovery.
- `main`: not modified.

### Git tree checks

The recursive Git tree was inspected at both:
1. the recorded base commit `377abcde265dd650b7c29f659c382552f6c6d96a`;
2. the observed branch tip `5d3e54163ebd7ffce93671a4e97a61fdbd94352d`.

Neither tree contained a D1 Contract v10.7 document or a D1 specification file. This establishes only that the document was not present in those inspected trees; it does not establish that it never existed elsewhere.

## 2. Recovery evidence inventory

| Source | Availability | What it establishes | Limitation |
|---|---|---|---|
| User-pasted `D1 CONTRACT v10.7 ATOMIC CORRECTIVE PATCH (CLOSING ALL v10.6 FINDINGS)` | Full patch text recovered directly from the user's message on 2026-12-01 and preserved in `recovery_sources/D1_CONTRACT_v10.7_ATOMIC_CORRECTIVE_PATCH_RECOVERED_SOURCE.md` | C1-C7 and Appendices A/B are now available as a recovered source transcription | Markdown indentation/line wrapping normalized; not a byte-for-byte message export; this is the atomic corrective patch, not proof that the entire parent D1 specification is recovered |
| D1 v10.6 | Not recovered | Version immediately preceding v10.7 is identified by the v10.7 title | Exact source and findings unavailable |
| D1 v10.5 | Not recovered | Prior history references v10.5 and its rejected status | Exact source unavailable |
| D1 v10.4 Corrective Patch | Recovered; preserved separately | Exact historical corrective-patch text | Not the whole v10.7 contract |
| D1 v10.3 Corrective Patch | Recovered; preserved separately | Exact historical corrective-patch text | Not the whole v10.7 contract |
| D1 v10.2 Corrective Patch | Located in Library | Corrective scope and historical material are recoverable | Not yet copied into this repository recovery set |
| D1 v6 | Embedded in a historical Master Context Transfer DOCX | Earlier mathematical and geometric baseline material is available | Not the direct parent of v10.7; intervening revisions v7–v10.1 are not fully recovered |

### Preserved historical source files

- `recovery_sources/D1_CONTRACT_v10.3_CORRECTIVE_PATCH_RECOVERED.md`
- `recovery_sources/D1_CONTRACT_v10.4_CORRECTIVE_PATCH_RECOVERED.md`

These files preserve the recovered source text without merging or silently reconciling revisions.

## 3. Confirmed v10.7 audit state

The accepted Working Baseline 1.0 records:

- D1 Contract v10.7: `REJECTED`.
- Implementation Gate: `BLOCKED`.
- Implementation defects: not established by the contract audit.
- Source code: unchanged as part of the audit.
- B-01: three Appendix B distance hexadecimal values are incorrect in the submitted contract.
- B-02: the extraneous phrase `Используйте код с осторожностью` is present in the submitted contract.
- B-03 / C1.3.4: the specification does not state a complete general algorithm for arbitrary collision-chain length (n). This is confirmed under-specification, not proof that every implied implementation must fail.
- C findings remain contract under-specifications; H findings remain hypotheses requiring evidence.
- The B/C/H classification is not to be reopened without new evidence.

### Corrected Appendix B values recorded by Working Baseline 1.0

| Pair | Decimal distance | Correct binary64 hex |
|---|---:|---|
| Node4 → Node5 | 8.000006346264854e-7 | `0x3eaad7f400000000` |
| Node5 → Node6 | 8.000006346264854e-7 | `0x3eaad7f400000000` |
| Node6 → Node7 | 7.999988156370819e-7 | `0x3eaad7f000000000` |
| Node4 → Node7 | 2.4000000848900527e-6 | `0x3ec421f600000000` |

The recorded conclusion is that the overall diameter exceeds the epsilon limit and quarantine is triggered. These corrected values are audit-baseline data, not a reconstruction of the original Appendix B table.

## 4. C1.3.4: known scope, unresolved normative text

The accepted audit baseline identifies C1.3.4 as an under-specified collision-chain resolution problem.

The following are known research constraints, not reconstructed contract clauses:

- No representation model is selected in advance.
- DD-native, binary64-canonical, dual-representation, and collision-quarantine models must be compared neutrally.
- Strict ordering, geometric identity, coverage continuity, endpoint consistency, determinism, and API representation must be examined.
- No DD rounding rule, normalization rule, collision-shifting rule, or endpoint-anchor precedence rule may be attributed to v10.7 without the source text.

The mathematical dossier is a separate research artifact. It does not amend this contract.

## 5. Missing material: do not infer

The following cannot currently be reconstructed verbatim and must remain marked `UNRECOVERED`:

1. Full v10.7 opening sections and normative definitions.
2. Full sections 1–3 of the user-pasted v10.7 atomic patch.
3. Exact v10.7 text for sections C1–C7.
4. Exact v10.7 Appendix A.
5. Any v10.7 parent-specification material not contained in the recovered atomic corrective patch.
6. Full v10.6 source and its findings list.
7. Full intermediate revision chain v7–v10.1.
8. Any normative clauses introduced or changed between v10.4 and v10.7 that are not explicitly recorded in the accepted audit baseline.

No clause is to be synthesized from common IEEE-754, DD, C++ or geometric conventions. No gap is to be silently filled from an implementation.

## 6. Reconstruction protocol

For every recovered block, record:
- exact source/version;
- exact source location or message timestamp;
- whether wording is verbatim or summarized;
- any subsequent accepted correction;
- conflicts with another revision;
- status: `VERBATIM_RECOVERED`, `DERIVED_FROM_AUDIT_RECORD`, `UNRECOVERED`, or `CONFLICTING_SOURCES`.

Do not merge versions until parent-child relationships and patch applicability are verified. Preserve historical versions separately. Any editorial reconstruction must remain visibly distinct from normative text.

## 7. Current disposition

**This file remains a recovery checkpoint, not a completed parent D1 Wall Topology Adapter Specification.**

The user-provided v10.7 atomic corrective patch C1-C7 and Appendices A/B has now been recovered as a source transcription at `recovery_sources/D1_CONTRACT_v10.7_ATOMIC_CORRECTIVE_PATCH_RECOVERED_SOURCE.md`. Its Markdown formatting was normalized; it is not a byte-for-byte export. The recovered patch must now be audited independently against RT-01..RT-10 and compared with the v10.3/v10.4 sources and Working Baseline 1.0. Missing parent-specification clauses and unavailable v10.6 source remain unrecovered. Do not change the accepted audit baseline or implementation gate merely because the source text was recovered.
