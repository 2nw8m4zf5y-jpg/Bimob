#!/usr/bin/env python3
"""Fail-closed structural validation for M2 candidate Test-ID discovery data."""
from __future__ import annotations
import json
import re
import sys
from pathlib import Path

CANONICAL = re.compile(r"^TEST\\.[A-Z0-9_.]+\\.[0-9]{3}$")
SHA256 = re.compile(r"^[a-f0-9]{64}$")


def validate_document(data: object) -> list[str]:
    errors: list[str] = []
    if not isinstance(data, dict):
        return ["root must be an object"]
    candidates = data.get("candidate_ids")
    if not isinstance(candidates, list):
        return ["candidate_ids must be an array"]
    seen: set[str] = set()
    occurrence_total = 0
    source_hashes = data.get("source_hashes")
    if not isinstance(source_hashes, dict):
        errors.append("source_hashes must be an object")
        source_hashes = {}
    for source_name, source in source_hashes.items():
        if not isinstance(source, dict):
            errors.append(f"source_hashes[{source_name}] must be an object")
            continue
        digest = source.get("sha256")
        if not isinstance(digest, str) or not SHA256.fullmatch(digest):
            errors.append(f"source_hashes[{source_name}].sha256 must be lowercase 64-char SHA-256")
    for i, candidate in enumerate(candidates):
        prefix = f"candidate_ids[{i}]"
        if not isinstance(candidate, dict):
            errors.append(f"{prefix} must be an object")
            continue
        test_id = candidate.get("test_id")
        if not isinstance(test_id, str) or not test_id:
            errors.append(f"{prefix}.test_id must be a non-empty string")
            continue
        if test_id in seen:
            errors.append(f"duplicate test_id: {test_id}")
        seen.add(test_id)
        pattern_match = bool(CANONICAL.fullmatch(test_id))
        if candidate.get("matches_canonical_test_id_pattern") is not pattern_match:
            errors.append(f"{prefix}.matches_canonical_test_id_pattern disagrees with canonical pattern")
        source_refs = candidate.get("source_refs")
        if not isinstance(source_refs, list) or not source_refs or not all(isinstance(s, str) and s for s in source_refs):
            errors.append(f"{prefix}.source_refs must be a non-empty string array")
            source_refs = []
        if len(set(source_refs)) != len(source_refs):
            errors.append(f"{prefix}.source_refs contains duplicates")
        occurrences = candidate.get("occurrences")
        if not isinstance(occurrences, list) or not occurrences:
            errors.append(f"{prefix}.occurrences must be non-empty")
            continue
        occurrence_total += len(occurrences)
        for j, occurrence in enumerate(occurrences):
            op = f"{prefix}.occurrences[{j}]"
            if not isinstance(occurrence, dict):
                errors.append(f"{op} must be an object")
                continue
            source_id = occurrence.get("source_id")
            if source_id not in source_refs:
                errors.append(f"{op}.source_id must be listed in source_refs")
            if source_id not in source_hashes:
                errors.append(f"{op}.source_id missing from source_hashes")
            for key in ("section_or_line", "context_snippet"):
                value = occurrence.get(key)
                if not isinstance(value, str) or not value.strip():
                    errors.append(f"{op}.{key} must be non-empty")
    declared_count = data.get("candidate_unique_ids_extracted")
    if declared_count != len(candidates):
        errors.append(f"candidate_unique_ids_extracted={declared_count} but candidate_ids length={len(candidates)}")
    declared_occurrences = data.get("occurrence_count")
    if declared_occurrences != occurrence_total:
        errors.append(f"occurrence_count={declared_occurrences} but actual occurrence total={occurrence_total}")
    return errors


def main() -> int:
    path = Path(__file__).resolve().parents[1] / "docs/test-registry/M2-CANDIDATE-TEST-IDS.json"
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
    except Exception as exc:
        print(f"FAIL: JSON parse: {exc}")
        return 1
    errors = validate_document(data)
    checks = [
        ("JSON syntax", True),
        ("candidate IDs unique", not any("duplicate test_id" in e for e in errors)),
        ("candidate count synchronized", not any("candidate_unique_ids_extracted" in e for e in errors)),
        ("non-empty occurrences", not any(".occurrences must be non-empty" in e for e in errors)),
        ("source SHA-256 format", not any("SHA-256" in e for e in errors)),
        ("occurrence provenance/locators", not any("source_id" in e or "section_or_line" in e or "context_snippet" in e for e in errors)),
        ("canonical-pattern flags", not any("canonical pattern" in e for e in errors)),
        ("occurrence count synchronized", not any("occurrence_count=" in e for e in errors)),
    ]
    for name, ok in checks:
        print(f"{'PASS' if ok else 'FAIL'} | {name}")
    if errors:
        print("\nValidation errors:")
        for error in errors:
            print(f"- {error}")
    print(f"TOTAL: {sum(ok for _, ok in checks)}/{len(checks)} PASS")
    return 0 if not errors else 1


if __name__ == "__main__":
    sys.exit(main())
