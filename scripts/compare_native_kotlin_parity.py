#!/usr/bin/env python3
"""Compare Native C++ and Kotlin canonical snapshots for every shared scenario.

JSON object key order is ignored. Array order is preserved because the canonical
serializers are required to emit deterministic ID/evaluation ordering. Numeric
tokens are parsed as Decimal so comparison does not introduce binary-float
rounding in the oracle.
"""
from decimal import Decimal
import json
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1] / "build" / "parity-out"
NATIVE = ROOT / "native"
KOTLIN = Path(__file__).resolve().parents[1] / "core" / "build" / "parity-out" / "kotlin"
REQUIRED = (
    "crud_batch.json",
    "cascade_delete.json",
    "walljoin_topologies.json",
    "cycle_rollback.json",
    "engine_limits.json",
    "undo_redo_gestures.json",
)
MAX_DIFFS = 100


def load(path: Path):
    return json.loads(
        path.read_text(encoding="utf-8"),
        parse_float=Decimal,
        parse_int=Decimal,
        parse_constant=lambda value: (_ for _ in ()).throw(
            ValueError(f"non-standard JSON number: {value}")
        ),
    )


def differences(left, right, path="$"):
    if type(left) is not type(right):
        return [(path, f"type differs: Native={type(left).__name__}, Kotlin={type(right).__name__}")]
    if isinstance(left, dict):
        out = []
        for key in sorted(left.keys() | right.keys()):
            child = f"{path}.{key}"
            if key not in left:
                out.append((child, "missing from Native"))
            elif key not in right:
                out.append((child, "missing from Kotlin"))
            else:
                out.extend(differences(left[key], right[key], child))
            if len(out) >= MAX_DIFFS:
                break
        return out
    if isinstance(left, list):
        if len(left) != len(right):
            return [(path, f"array length differs: Native={len(left)}, Kotlin={len(right)}")]
        out = []
        for index, (a, b) in enumerate(zip(left, right)):
            out.extend(differences(a, b, f"{path}[{index}]"))
            if len(out) >= MAX_DIFFS:
                break
        return out
    if left != right:
        return [(path, f"value differs: Native={left!r}, Kotlin={right!r}")]
    return []


def main() -> int:
    errors = []
    compared = 0
    for name in REQUIRED:
        native_path = NATIVE / name
        kotlin_path = KOTLIN / name
        if not native_path.is_file():
            errors.append(f"{name}: missing Native snapshot: {native_path}")
            continue
        if not kotlin_path.is_file():
            errors.append(f"{name}: missing Kotlin snapshot: {kotlin_path}")
            continue
        try:
            native = load(native_path)
            kotlin = load(kotlin_path)
        except Exception as exc:
            errors.append(f"{name}: invalid snapshot JSON: {exc}")
            continue
        if not isinstance(native, dict) or not isinstance(kotlin, dict):
            errors.append(f"{name}: both snapshots must be JSON objects")
            continue
        diffs = differences(native, kotlin)
        if diffs:
            errors.append(f"{name}: {len(diffs)}+ structural difference(s)")
            errors.extend(f"  {path}: {message}" for path, message in diffs)
        else:
            compared += 1
            print(f"PASS {name}: Native and Kotlin snapshots are structurally identical")
    if errors:
        print("Native/Kotlin parity FAILED:", file=sys.stderr)
        print("\n".join(errors), file=sys.stderr)
        return 1
    print(f"Native/Kotlin parity PASS: {compared}/{len(REQUIRED)} scenarios identical")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
