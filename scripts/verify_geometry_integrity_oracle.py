#!/usr/bin/env python3
"""Differential C++ segment classification against an exact Fraction oracle."""
from fractions import Fraction
import math
import random
import subprocess
import sys

EPS = Fraction.from_float(1e-6)
DISJOINT, PROPER, TOUCH, OVERLAP = range(4)


def f(v): return Fraction.from_float(float(v))
def sub(a,b): return (a[0]-b[0], a[1]-b[1])
def dot(a,b): return a[0]*b[0]+a[1]*b[1]
def cross(a,b): return a[0]*b[1]-a[1]*b[0]
def len2(a,b): return dot(sub(b,a),sub(b,a))


def near_line(a,b,p):
    d=sub(b,a); l2=dot(d,d)
    if l2 <= EPS*EPS: return dot(sub(p,a),sub(p,a)) <= EPS*EPS
    c=cross(d,sub(p,a))
    return c*c <= EPS*EPS*l2


def on_segment(p,a,b):
    d=sub(b,a); l2=dot(d,d)
    if l2 <= EPS*EPS: return dot(sub(p,a),sub(p,a)) <= EPS*EPS
    c=cross(d,sub(p,a))
    if c*c > EPS*EPS*l2: return False
    proj=dot(sub(p,a),d)
    if proj < 0 and proj*proj > EPS*EPS*l2: return False
    over=proj-l2
    if over > 0 and over*over > EPS*EPS*l2: return False
    return True


def orient(a,b,p):
    c=cross(sub(b,a),sub(p,a))
    if near_line(a,b,p): return 0
    return 1 if c>0 else -1


def classify(s,t):
    if any(not math.isfinite(float(v)) or abs(v)>f(1e12) for p in (*s,*t) for v in p): return DISJOINT
    sl2,tl2=len2(*s),len2(*t); sp,tp=sl2<=EPS*EPS,tl2<=EPS*EPS
    if sp and tp: return TOUCH if dot(sub(s[0],t[0]),sub(s[0],t[0]))<=EPS*EPS else DISJOINT
    if sp: return TOUCH if on_segment(s[0],*t) else DISJOINT
    if tp: return TOUCH if on_segment(t[0],*s) else DISJOINT
    if all(near_line(s[0],s[1],p) for p in t) and all(near_line(t[0],t[1],p) for p in s):
        axis=s if sl2>=tl2 else t
        use_x=abs(axis[1][0]-axis[0][0])>=abs(axis[1][1]-axis[0][1])
        a1,a2=(p[0] if use_x else p[1] for p in s)
        b1,b2=(p[0] if use_x else p[1] for p in t)
        lo=max(min(a1,a2),min(b1,b2)); hi=min(max(a1,a2),max(b1,b2))
        if hi<lo-EPS: return DISJOINT
        return OVERLAP if hi-lo>EPS else TOUCH
    o1,o2=orient(s[0],s[1],t[0]),orient(s[0],s[1],t[1])
    o3,o4=orient(t[0],t[1],s[0]),orient(t[0],t[1],s[1])
    if o1*o2<0 and o3*o4<0: return PROPER
    if o1==0 and on_segment(t[0],*s): return TOUCH
    if o2==0 and on_segment(t[1],*s): return TOUCH
    if o3==0 and on_segment(s[0],*t): return TOUCH
    if o4==0 and on_segment(s[1],*t): return TOUCH
    return DISJOINT


def cases():
    e=1e-6
    fixed=[
      (((0,0),(10,0)),((5,-2),(5,2)),PROPER),
      (((0,0),(10,0)),((10,0),(10,5)),TOUCH),
      (((0,0),(10,0)),((5,0),(15,0)),OVERLAP),
      (((0,0),(10,0)),((0,2),(10,2)),DISJOINT),
      (((0,0),(e/4,0)),((e/2,0),(3*e/4,0)),TOUCH),
      (((0,0),(10,0)),((2,e/2),(8,e/2)),OVERLAP),
      (((0,0),(10,0)),((2,2*e),(8,2*e)),DISJOINT),
      (((0,0),(0,0)),((e/2,0),(e/2,0)),TOUCH),
      (((0,0),(0,0)),((2*e,0),(2*e,0)),DISJOINT),
      (((-1e12,0),(1e12,0)),((0,-1),(0,1)),PROPER),
      (((1e12+1,0),(1e12+2,0)),((0,0),(1,1)),DISJOINT),
    ]
    for s,t,want in fixed:
        sf=tuple(tuple(f(v) for v in p) for p in s); tf=tuple(tuple(f(v) for v in p) for p in t)
        got=classify(sf,tf)
        if got!=want: raise AssertionError(f"oracle fixture expected {want}, got {got}: {s} {t}")
        yield s,t,got
    rng=random.Random(0x4E414741504C4153)
    for _ in range(600):
        c=[rng.randint(-10000,10000) for _ in range(8)]
        s=((c[0],c[1]),(c[2],c[3])); t=((c[4],c[5]),(c[6],c[7]))
        sf=tuple(tuple(f(v) for v in p) for p in s); tf=tuple(tuple(f(v) for v in p) for p in t)
        yield s,t,classify(sf,tf)


def main():
    if len(sys.argv)!=2: return 2
    data=list(cases())
    payload="".join(" ".join(format(float(v),".17g") for p in (*s,*t) for v in p)+"\n" for s,t,_ in data)
    result=subprocess.run([sys.argv[1]],input=payload,text=True,capture_output=True,check=False)
    if result.returncode:
        print(result.stderr,file=sys.stderr); return result.returncode
    try: actual=[int(x) for x in result.stdout.split()]
    except ValueError: print("malformed C++ probe output",file=sys.stderr); return 1
    expected=[x[2] for x in data]
    if len(actual)!=len(expected):
        print(f"probe returned {len(actual)} values for {len(expected)} cases",file=sys.stderr); return 1
    bad=[(i,expected[i],actual[i],data[i][:2]) for i in range(len(expected)) if expected[i]!=actual[i]]
    if bad:
        for i,e,g,case in bad[:20]: print(f"case {i}: expected={e}, actual={g}, input={case}",file=sys.stderr)
        print(f"EXACT ORACLE FAILED: {len(bad)}/{len(expected)}",file=sys.stderr); return 1
    print(f"EXACT ORACLE PASS: {len(expected)} cases (11 boundary/domain + 600 deterministic differential)")
    print("Domain: finite binary64 coordinates within +/-1e12 mm; epsilon=1e-6 mm")
    return 0


if __name__=="__main__": raise SystemExit(main())
