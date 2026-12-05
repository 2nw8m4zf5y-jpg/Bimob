#!/usr/bin/env python3
"""Generated exact-oracle properties and metamorphic tests for segment classification.

This is a deterministic property-based harness (standard library only). It
compares every generated/transformed case with an exact Fraction oracle and
checks invariance relations independently of the production classifier.
"""
import random
import subprocess
import sys

import verify_geometry_integrity_oracle as exact


DISJOINT, PROPER, TOUCH, OVERLAP = range(4)
SEED = 0xC0FFEE
BASE_CASES = 1200
VARIANTS = ("base", "swap", "reverse_first", "reverse_second", "rotate90", "translate", "scale2")


def generated_case(rng, index):
    x = rng.randint(-10000, 10000)
    y = rng.randint(-10000, 10000)
    d = rng.randint(1, 1000)
    kind = index % 8
    if kind == 0:  # Proper crossing
        return (x-d, y, x+d, y, x, y-d, x, y+d)
    if kind == 1:  # Endpoint touch
        return (x, y, x+d, y, x+d, y, x+d, y+d)
    if kind == 2:  # Collinear overlap
        return (x, y, x+3*d, y, x+d, y, x+4*d, y)
    if kind == 3:  # Collinear disjoint
        return (x, y, x+d, y, x+2*d, y, x+3*d, y)
    if kind == 4:  # Degenerate point on segment
        return (x, y, x, y, x-d, y, x+d, y)
    if kind == 5:  # Same segment, reversed
        return (x, y, x+d, y+d, x+d, y+d, x, y)
    if kind == 6:  # Parallel, separated
        return (x, y, x+d, y, x, y+d, x+d, y+d)
    # Unstructured integer-coordinate pair
    return tuple(rng.randint(-10000, 10000) for _ in range(8))


def transform(case, name, params):
    x1, y1, x2, y2, x3, y3, x4, y4 = case
    if name == "swap":
        return (x3, y3, x4, y4, x1, y1, x2, y2)
    if name == "reverse_first":
        return (x2, y2, x1, y1, x3, y3, x4, y4)
    if name == "reverse_second":
        return (x1, y1, x2, y2, x4, y4, x3, y3)
    if name == "rotate90":
        points = ((x1, y1), (x2, y2), (x3, y3), (x4, y4))
        rotated = tuple((-y, x) for x, y in points)
        return tuple(v for p in rotated for v in p)
    if name == "translate":
        tx, ty = params
        return (x1+tx, y1+ty, x2+tx, y2+ty,
                x3+tx, y3+ty, x4+tx, y4+ty)
    if name == "scale2":
        return tuple(2*v for v in case)
    raise ValueError(name)


def exact_result(case):
    x1, y1, x2, y2, x3, y3, x4, y4 = case
    first = ((exact.f(x1), exact.f(y1)), (exact.f(x2), exact.f(y2)))
    second = ((exact.f(x3), exact.f(y3)), (exact.f(x4), exact.f(y4)))
    return exact.classify(first, second)


def run_probe(executable, cases):
    payload = "".join(" ".join(format(float(v), ".17g") for v in case) + "\n"
                      for case in cases)
    result = subprocess.run([executable], input=payload, text=True,
                            capture_output=True, check=False)
    if result.returncode:
        raise RuntimeError(f"probe exit={result.returncode}: {result.stderr}")
    try:
        values = [int(value) for value in result.stdout.split()]
    except ValueError as exc:
        raise RuntimeError("probe emitted malformed output") from exc
    if len(values) != len(cases):
        raise RuntimeError(f"probe returned {len(values)} values for {len(cases)} cases")
    return values


def shrink_counterexample(executable, case):
    """Greedy coordinate shrinker; preserves the exact-oracle mismatch."""
    current = list(case)
    changed = True
    while changed:
        changed = False
        for index, value in enumerate(tuple(current)):
            candidates = []
            if value:
                candidates.extend((0, int(value / 2), 1 if value > 0 else -1))
            for candidate in candidates:
                if candidate == current[index]:
                    continue
                trial = current.copy()
                trial[index] = candidate
                trial = tuple(trial)
                actual = run_probe(executable, [trial])[0]
                if actual != exact_result(trial):
                    current = list(trial)
                    changed = True
                    break
            if changed:
                break
    return tuple(current)


def main():
    if len(sys.argv) != 2:
        print("usage: verify_geometry_integrity_properties.py <geometry_integrity_probe>",
              file=sys.stderr)
        return 2
    executable = sys.argv[1]
    rng = random.Random(SEED)
    groups = []
    flat = []
    for index in range(BASE_CASES):
        base = generated_case(rng, index)
        translation = (rng.randint(-1000000, 1000000),
                       rng.randint(-1000000, 1000000))
        group = [base]
        for name in VARIANTS[1:]:
            group.append(transform(base, name, translation))
        groups.append(group)
        flat.extend(group)

    expected = [exact_result(case) for case in flat]
    actual = run_probe(executable, flat)

    for index, (want, got) in enumerate(zip(expected, actual)):
        if want != got:
            group_index, variant_index = divmod(index, len(VARIANTS))
            minimized = shrink_counterexample(executable, flat[index])
            print("PROPERTY FAILURE: exact-oracle differential", file=sys.stderr)
            print(f"seed={SEED} generated_case={group_index} variant={VARIANTS[variant_index]}",
                  file=sys.stderr)
            print(f"expected={want} actual={got} case={flat[index]}", file=sys.stderr)
            print(f"shrunk_case={minimized}", file=sys.stderr)
            print(f"shrunk_expected={exact_result(minimized)} "
                  f"shrunk_actual={run_probe(executable, [minimized])[0]}", file=sys.stderr)
            return 1

    relation_checks = 0
    for group_index, group in enumerate(groups):
        base_actual = actual[group_index * len(VARIANTS)]
        base_expected = expected[group_index * len(VARIANTS)]
        for variant_index in range(1, len(VARIANTS)):
            offset = group_index * len(VARIANTS) + variant_index
            if expected[offset] != base_expected:
                print("INVALID TEST RELATION: exact oracle says transformation changed class",
                      file=sys.stderr)
                print(f"case={group_index} variant={VARIANTS[variant_index]} "
                      f"base={base_expected} transformed={expected[offset]}",
                      file=sys.stderr)
                return 2
            if actual[offset] != base_actual:
                print("METAMORPHIC FAILURE", file=sys.stderr)
                print(f"seed={SEED} case={group_index} "
                      f"variant={VARIANTS[variant_index]} "
                      f"base={base_actual} transformed={actual[offset]}",
                      file=sys.stderr)
                return 1
            relation_checks += 1

    print(f"PROPERTY PASS: {BASE_CASES} generated base cases; "
          f"{len(flat)} exact-oracle comparisons; "
          f"{relation_checks} metamorphic relations.")
    print(f"Seed: {SEED}; transformations: swap, endpoint reversal, 90-degree rotation, "
          "integer translation, positive scale x2.")
    print("Domain: integer binary64 coordinates; generated magnitudes stay far inside "
          "the 1e12 mm bound and away from the 1e-6 mm tolerance boundary.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
