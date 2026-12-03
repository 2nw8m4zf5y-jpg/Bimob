# PC-018.2 / A03 — Exact arithmetic and geometry test archive

This directory stores reproducible audit tests and evidence for A03. It is test/audit material only; it does not modify production source or authorize implementation.

## Contents

- `A03_exact_audit_package.zip.b64` — Base64-encoded ZIP containing the complete runnable package:
  - `a03_rat_audit.py`: Rat implementation and R-01…R-08 regression/property/differential tests plus exact A03 geometry tests.
  - `a03_exact_oracle.cpp`: independent C++20 exact oracle using Boost.Multiprecision `cpp_int`, raw binary64 decoding, and clamped-projection distance.
  - `compare_a03_oracles.py`: deterministic cross-language corpus and exact comparison of `L`, `q`, `O`, `D²`, classification, and threshold result.
  - `README_A03_AUDIT.md`: reproduction commands, test configuration, results, and limitations.
- `A03_TEST_RUN_LOG.txt` — test output and a note about the command-level timeout caveat.

## Restore and reproduce

Download `A03_exact_audit_package.zip.b64`, then decode it to a ZIP and extract:

```sh
base64 -d A03_exact_audit_package.zip.b64 > A03_exact_audit_package.zip
unzip A03_exact_audit_package.zip
python3 a03_rat_audit.py
g++ -std=c++20 -O2 -Wall -Wextra -Wpedantic -Werror a03_exact_oracle.cpp -o a03_exact_oracle
python3 compare_a03_oracles.py
```

Requires Python 3 and a C++20 compiler with Boost.Multiprecision headers.

## Recorded results

- R-01…R-08 interface regression: PASS.
- Exhaustive reduced-rational pair checks: 33,489.
- Deterministic arithmetic/property/differential batches: 20,000; seed `0xA03C0DE`.
- Binary64 bit-pattern tests: 50,000; seed `0xB1A2F64` (49,976 finite, 24 nonfinite).
- Directed classification cases: 12; directed threshold suite: 15; adjacent-float threshold cases: 3.
- Integrated Python Rat vs Fraction geometry: 1,000; seed `0xA03B0A`.
- C++ `cpp_int` vs Python Rat: 10,015 cases; exact intermediates also matched.

## Evidence limits / status

These are deterministic regression and randomized tests, not formal verification. Hypothesis was not installed and was not used. Python `Fraction` is not an independent runtime; the C++ oracle is a separate implementation but not external certification. A03 remains subject to independent review. `Implementation Gate` remains `NOT AUTHORIZED`.
