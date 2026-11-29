#!/usr/bin/env python3
"""NAGAPLAS Test Registry M1 regression checks. Fail closed."""
from __future__ import annotations
import copy, hashlib, json, re, sys
from pathlib import Path
from jsonschema import Draft202012Validator

ROOT = Path(__file__).resolve().parents[1]
SCHEMA_PATH = ROOT / "docs/test-registry/schemas/test-registry.schema.json"
REGISTRY_PATH = ROOT / "docs/test-registry/TEST-REGISTRY.json"
MD_PATH = ROOT / "docs/test-registry/TEST-REGISTRY.md"
schema = json.loads(SCHEMA_PATH.read_text(encoding="utf-8"))
registry = json.loads(REGISTRY_PATH.read_text(encoding="utf-8"))
markdown = MD_PATH.read_text(encoding="utf-8")
results = []

def record(rc, name, ok, detail):
    results.append((rc, name, bool(ok), detail))

def trace_validator():
    return Draft202012Validator(schema["$defs"]["traceability"])

# RC-01/02: independent Python Draft 2020-12 meta and instance validation.
try:
    Draft202012Validator.check_schema(schema)
    record("RC-01", "Schema meta-validation", True, "Draft202012Validator.check_schema passed")
except Exception as e:
    record("RC-01", "Schema meta-validation", False, str(e))
try:
    errs = list(Draft202012Validator(schema).iter_errors(registry))
    record("RC-02", "Registry against schema", not errs, "0 errors" if not errs else "; ".join(e.message for e in errs[:5]))
except Exception as e:
    record("RC-02", "Registry against schema", False, str(e))

# RC-03..08: exercise all six version fields using their actual schema patterns.
version_paths = [
    ("schema.properties.version", schema.get("properties", {}).get("version")),
    ("full_definition.definition_version", schema["$defs"]["full_definition"]["properties"].get("definition_version")),
    ("execution_record.definition_version", schema["$defs"]["execution_record"]["properties"].get("definition_version")),
    ("definition_validation_result.definition_version", schema["$defs"]["definition_validation_result"]["properties"].get("definition_version")),
    ("approval_record.definition_version", schema["$defs"]["approval_record"]["properties"].get("definition_version")),
    ("mapping_document.mapping_version", schema["$defs"]["mapping_document"]["properties"].get("mapping_version")),
]
EXPECTED_SEMVER_PATTERN = r"^(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)$"
all_six_match = all(
    isinstance(v, dict) and v.get("pattern") == EXPECTED_SEMVER_PATTERN
    for _, v in version_paths
)
semver = re.compile(EXPECTED_SEMVER_PATTERN)
semver_probes = [
    ("RC-03", "SemVer valid 0.0.0", "0.0.0", True),
    ("RC-04", "SemVer valid 1.2.3", "1.2.3", True),
    ("RC-05", "SemVer valid multi-digit", "10.12.3", True),
    ("RC-06", "SemVer rejects leading major zero", "01.2.3", False),
    ("RC-07", "SemVer rejects leading minor zero", "1.02.3", False),
    ("RC-08", "SemVer rejects leading patch zero", "1.2.03", False),
]
for rc, name, value, should_match in semver_probes:
    probe_ok = bool(semver.fullmatch(value)) == should_match
    record(rc, name, all_six_match and probe_ok, f"all_6_fields_match={all_six_match}; probe={value}; expected_match={should_match}")

# RC-09..11: condition on traceability contract/pilot refs.
empty_critical = {"requirement_refs": [], "contract_refs": [{"doc_id":"X","section_id":"Y","resolution_status":"UNRESOLVED"}],
 "critical_refs": [], "included_feature_refs": [], "deferred_limited_feature_refs": [], "change_record_refs": [], "pilot_refs": [], "evidence_refs":[]}
pilot_missing = copy.deepcopy(empty_critical); pilot_missing["contract_refs"] = []; pilot_missing["pilot_refs"]=[{"doc_id":"P","section_id":"S","resolution_status":"UNRESOLVED"}]
valid_critical = copy.deepcopy(pilot_missing); valid_critical["critical_refs"]=[{"ref_type":"PILOT","ref_id":"P","section_id":"S"}]
tv=trace_validator()
record("RC-09", "Reject contract refs without critical refs", not tv.is_valid(empty_critical), "conditional traceability probe")
record("RC-10", "Reject pilot refs without critical refs", not tv.is_valid(pilot_missing), "conditional traceability probe")
record("RC-11", "Accept populated critical refs", tv.is_valid(valid_critical), "positive traceability probe")

# RC-12..14: checksum format and nullable branch from schema.
checksum_schema = schema["$defs"]["mapping_document"]["properties"]["mapping_checksum"]
checksum_pattern = next((x.get("pattern") for x in checksum_schema.get("anyOf",[]) if x.get("type")=="string"), None)
checksum_re = re.compile(checksum_pattern or r"^$")
record("RC-12", "Accept lowercase SHA-256 format", bool(checksum_pattern) and bool(checksum_re.fullmatch("a"*64)), f"pattern={checksum_pattern}")
record("RC-13", "Nullable checksum branch", any(x.get("type")=="null" for x in checksum_schema.get("anyOf",[])), "schema contains null branch")
record("RC-14", "Reject uppercase/length-invalid checksum", bool(checksum_pattern) and not checksum_re.fullmatch("A"*64) and not checksum_re.fullmatch("a"*63) and not checksum_re.fullmatch("a"*65), "format probes")

# Mapping integrity semantics are tested through a small deterministic helper.
def mapping_integrity(entries):
    if not entries: return "NOT_VERIFIED"
    for item in entries:
        expected=item.get("mapping_checksum")
        raw=item.get("raw_bytes")
        if expected is None or raw is None: return "NOT_VERIFIED"
        actual=hashlib.sha256(raw).hexdigest()
        if actual != expected: return "MISMATCH"
    return "VERIFIED"
sample=b"mapping fixture"
good={"mapping_checksum":hashlib.sha256(sample).hexdigest(),"raw_bytes":sample}
bad={"mapping_checksum":"0"*64,"raw_bytes":sample}
missing={"mapping_checksum":None,"raw_bytes":sample}
record("RC-15", "Missing checksum yields NOT_VERIFIED", mapping_integrity([missing])=="NOT_VERIFIED", "synthetic integrity fixture")
record("RC-16", "Empty mappings yields NOT_VERIFIED", mapping_integrity([])=="NOT_VERIFIED", "synthetic empty fixture")
record("RC-17", "Matching raw SHA-256 yields VERIFIED", mapping_integrity([good])=="VERIFIED", "synthetic byte fixture")
record("RC-18", "Checksum mismatch yields MISMATCH", mapping_integrity([bad])=="MISMATCH", "synthetic byte fixture")

# RC-19/20: arithmetic and markdown contract.
cr=registry.get("count_reconciliation",{})
claimed=cr.get("claimed_count")
reconciled=cr.get("reconciled_source_id_count", cr.get("recovered_test_id_count"))
estimate=cr.get("unreconciled_estimate")
calc=max(0,claimed-reconciled) if isinstance(claimed,int) and isinstance(reconciled,int) else None
record("RC-19", "Unreconciled arithmetic", calc is not None and estimate==calc, f"claimed={claimed}; reconciled={reconciled}; expected={calc}; actual={estimate}")
formula="max(0, claimed_count - reconciled_source_id_count)"
record("RC-20", "Markdown formula consistency", formula in markdown and estimate==calc, f"formula present={formula in markdown}; estimate={estimate}")

print("# NAGAPLAS Test Registry M1 RC-01..RC-20")
print(f"Schema: {SCHEMA_PATH.relative_to(ROOT)}")
print(f"Registry: {REGISTRY_PATH.relative_to(ROOT)}")
print()
for rc,name,ok,detail in results:
    print(f"| {rc} | {'PASS' if ok else 'FAIL'} | {name} | {detail} |")
passed=sum(1 for _,_,ok,_ in results if ok)
failed=len(results)-passed
print(f"\nTOTAL: {passed}/20 PASS; {failed} FAIL")
if failed or len(results)!=20:
    sys.exit(1)
