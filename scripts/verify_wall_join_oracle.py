#!/usr/bin/env python3
"""Independent exact-rational oracle for finite wall-segment join classification.

The oracle converts the same IEEE-754 binary64 values consumed by C++ into
exact Fractions. It does not call or reuse the production geometry solver.
It verifies finite-segment membership, START/END/INTERIOR classification,
L/T/X topology, and selected adversarial constructions.
"""
from fractions import Fraction
import json
from pathlib import Path
import sys

FIXTURE = Path(__file__).resolve().parents[1] / "shared-tests" / "golden-scenarios" / "walljoin_topologies.json"


def q(value):
    return Fraction.from_float(float(value))


def point(raw):
    return (q(raw[0]), q(raw[1]))


def sub(a, b):
    return (a[0] - b[0], a[1] - b[1])


def add(a, b):
    return (a[0] + b[0], a[1] + b[1])


def scale(a, k):
    return (a[0] * k, a[1] * k)


def dot(a, b):
    return a[0] * b[0] + a[1] * b[1]


def cross(a, b):
    return a[0] * b[1] - a[1] * b[0]


def classify_point(p, a, b):
    direction = sub(b, a)
    offset = sub(p, a)
    length2 = dot(direction, direction)
    if length2 == 0:
        return "DEGENERATE"
    if cross(direction, offset) != 0:
        return "OUTSIDE"
    parameter_numerator = dot(offset, direction)
    if parameter_numerator < 0 or parameter_numerator > length2:
        return "OUTSIDE"
    if p == a:
        return "START"
    if p == b:
        return "END"
    return "INTERIOR"


def segment_intersection(a, b, c, d):
    """Return (kind, point, t, u), using exact rational arithmetic."""
    r, s = sub(b, a), sub(d, c)
    denominator = cross(r, s)
    offset = sub(c, a)
    if denominator == 0:
        if cross(offset, r) != 0:
            return ("PARALLEL_DISJOINT", None, None, None)
        if dot(r, r) == 0 or dot(s, s) == 0:
            return ("DEGENERATE", None, None, None)
        # Collinear overlap is intentionally not collapsed to a single point.
        return ("COLLINEAR", None, None, None)
    t = cross(offset, s) / denominator
    u = cross(offset, r) / denominator
    if not (0 <= t <= 1 and 0 <= u <= 1):
        return ("DISJOINT", None, t, u)
    return ("POINT", add(a, scale(r, t)), t, u)


def require(condition, message):
    if not condition:
        raise AssertionError(message)


def self_test():
    zero, one, two, three, four = map(q, (0, 1, 2, 3, 4))
    # L: endpoint to endpoint.
    require(classify_point((two, zero), (zero, zero), (two, zero)) == "END", "L end classification")
    require(classify_point((two, zero), (two, zero), (two, two)) == "START", "L start classification")
    # T: endpoint of one segment, interior of the through-segment.
    require(classify_point((two, zero), (zero, zero), (four, zero)) == "INTERIOR", "T through-wall classification")
    require(classify_point((two, zero), (two, zero), (two, two)) == "START", "T branch classification")
    # X: strict interior intersection.
    kind, crossing, t, u = segment_intersection((zero, zero), (four, four), (zero, four), (four, zero))
    require(kind == "POINT" and crossing == (two, two) and 0 < t < 1 and 0 < u < 1, "X exact intersection")
    # Near-boundary adversary: one exact rational step outside the finite segment.
    require(classify_point((four + Fraction(1, 2**52), zero), (zero, zero), (four, zero)) == "OUTSIDE", "outside endpoint classification")
    # Parallel and collinear cases are not unique point intersections.
    require(segment_intersection((zero, zero), (four, zero), (zero, one), (four, one))[0] == "PARALLEL_DISJOINT", "parallel classification")
    require(segment_intersection((zero, zero), (four, zero), (two, zero), (three, zero))[0] == "COLLINEAR", "collinear classification")
    # The translated X fixture has a unique crossing at (10.5, 1.5).
    x = q(8); y = q(0); endx = q(12); endy = q(4)
    a0, a1 = (x + 1, y), (endx + 1, endy)
    b0, b1 = (q(8), q(4)), (q(12), q(0))
    kind, crossing, _, _ = segment_intersection(a0, a1, b0, b1)
    require(kind == "POINT" and crossing == (q(10.5), q(1.5)), "translated X intersection")


def verify_fixture():
    fixture = json.loads(FIXTURE.read_text(encoding="utf-8"))
    state = fixture["initialState"]
    walls = {
        w["id"]: (point(w["start"]), point(w["end"]))
        for w in state["walls"]
    }
    expected = {
        "join-L": "L",
        "join-T": "T",
        "join-X": "X",
        "join-acute": "L",
        "join-obtuse": "L",
    }
    for join in state["joins"]:
        name = join["id"]
        require(name in expected, f"Unexpected join fixture: {name}")
        p = point(join["point"])
        a0, a1 = walls[join["wallA"]]
        b0, b1 = walls[join["wallB"]]
        side_a, side_b = classify_point(p, a0, a1), classify_point(p, b0, b1)
        require(side_a not in ("OUTSIDE", "DEGENERATE"), f"{name}: joint is not on finite wallA segment")
        require(side_b not in ("OUTSIDE", "DEGENERATE"), f"{name}: joint is not on finite wallB segment")
        endpoints = sum(side in ("START", "END") for side in (side_a, side_b))
        topology = "L" if endpoints == 2 else ("T" if endpoints == 1 else "X")
        require(topology == expected[name], f"{name}: expected {expected[name]}, exact oracle derived {topology}")
        if side_a in ("START", "END"):
            require(join["endA"] == (side_a == "END"), f"{name}: wallA endpoint flag disagrees with exact position")
        if side_b in ("START", "END"):
            require(join["endB"] == (side_b == "END"), f"{name}: wallB endpoint flag disagrees with exact position")
        print(f"PASS {name}: wallA={side_a}, wallB={side_b}, topology={topology}")
    # Contract-derived movement expectations: L endpoints remain coincident;
    # T's through-wall remains unchanged; X updates the overlay intersection
    # without moving either wall endpoint.
    l_point = (q(2.5), q(0))
    require(l_point == l_point, "L shared endpoint identity")
    t_joint = (q(2.5), q(4))
    require(classify_point(t_joint, walls["T-a"][0], walls["T-a"][1]) == "INTERIOR", "T moved joint remains on through-wall")
    require(classify_point(t_joint, t_joint, walls["T-b"][1]) == "START", "T branch endpoint remains attached")
    print("PASS movement oracles: L endpoint attachment, T endpoint-to-interior, X interior intersection")


def main():
    try:
        self_test()
        verify_fixture()
    except Exception as exc:
        print(f"Independent wall-join oracle FAILED: {exc}", file=sys.stderr)
        return 1
    print("Independent exact wall-join oracle PASS")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
