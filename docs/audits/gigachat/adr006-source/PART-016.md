The supplied paper explicitly assumes IEEE 754 rounding to nearest in §2, defines operation evaluation in working precision, gives Knuth's Algorithm 2.4, states `x = fl(a+b)` and `x+y=a+b` in equation (2.11), and expressly says this remains true in the presence of underflow. These source facts are independently checked against the supplied PDF. The paper's theorem statement does not, in the lines reviewed, spell out a separate compiler/FTZ/DAZ contract. Those are target-implementation conformance obligations, not quotations from the paper.

A finite-result implementation must separately establish that no operation overflows. The REV 10.1 input guard `|a|,|b|<=2^1020` proves `|a+b|<=2^1021<DBL_MAX`, so the first addition cannot overflow. REV 10.1's intermediate bounds through `da` and `db` remain valid under their stated assumptions. The final addition's safety is supported by the exact-transform theorem, not by the loose bound `|da|+|db|`.

**Status refinement:**
- Knuth graph correspondence: `VERIFIED`.
- Correct title / Algorithm 2.4 / equation (2.11) in the supplied PDF: `VERIFIED`.
- RNE premise and explicit underflow statement in the supplied PDF: `VERIFIED`.
- First-addition no-overflow premise: `PROVEN`.
- Intermediate bounds through `db`: `PROVEN` under REV 10.1 assumptions.
- Final addition safety: `CONDITIONALLY PROVEN BY THE PUBLISHED THEOREM`.
- Self-contained derivation in ADR: `OPEN`.
- Production compiler/runtime conformance: `UNKNOWN`.
- Production tests: `NOT EXECUTED`.

The remaining mathematical obligation is to ensure the candidate's exact six-operation graph satisfies every premise needed to invoke the theorem, including finite/no-overflow results at every operation. The remaining implementation obligation is distinct: prove that the target compiler, flags, ABI, runtime floating-point environment, and hardware execute the required binary64 operations with the intended rounding points and without transformations that change the graph. The external theorem does not prove that implementation fact.

Detailed source mapping, source corrections, proof-policy alternatives, and implementation-conformance obligations are in `C02_REV10_2_TwoSum_theorem_provenance_and_proof_obligations.md`. Overall C-02/R-08 remains `OPEN / BLOCKED`; Implementation Gate remains `NOT AUTHORIZED`. No repository mutation occurred.

### 23.11 REV 10.2 owner clarification — source premises versus target implementation obligations

**Date:** 2026-12-09. **Mode:** DESIGN ONLY / owner-submitted audit clarification, independently checked against the linked PDF.

#### A. Source facts VERIFIED

The linked primary PDF is *Fast High Precision Summation* by Siegfried M. Rump, Takeshi Ogita, and Shin'ichi Oishi. In §2 it defines `fl` as working-precision floating-point evaluation and states that IEEE 754 operations are assumed to use rounding to nearest. The Knuth procedure is Algorithm 2.4:

```text
x = fl(a + b)
z = fl(x - a)
y = fl((a - (x - z)) + (b - z))
```

Equation (2.11) states `x = fl(a+b)` and `x+y = a+b`; the text immediately following explicitly says this remains true in the presence of underflow. The paper also makes operation order explicit where parentheses are crucial. These details were checked directly in §2 of the supplied PDF. Page numbering is intentionally omitted here because PDF viewer indexing and the paper's printed pagination are not the same.

#### B. Do not overstate the source

The cited passage establishes the abstract algorithm theorem under the paper's floating-point model. It does not establish that a particular NAGAPLAS compiler, build configuration, runtime environment, or CPU executes the candidate source with those semantics. Nor should FTZ/DAZ, compiler reassociation, FMA contraction, or build flags be attributed as explicit clauses of the cited theorem unless a separate source establishes that. They are implementation-level conformance conditions required to preserve the theorem's assumed arithmetic model.

The no-overflow condition must be handled explicitly for the concrete finite-result implementation. The input guard proves the first addition's range; REV 10.1's intermediate bounds cover the listed intermediates through `db`; the final addition is justified by invoking the theorem only after its full preconditions and finite-operation applicability have been established. A magnitude bound on `|da|+|db|` is not a substitute for that theorem.

#### C. Mandatory target-conformance evidence before closure

1. **Algorithm identity:** line-by-line mapping from the compiled source expression to Algorithm 2.4, including every intermediate and rounding point.
2. **Arithmetic environment:** establish binary64 format, RNE at each operation, gradual underflow, and runtime control/state. FTZ/DAZ must be demonstrably disabled or otherwise shown not to alter required semantics.
3. **Overflow and finite values:** prove every operation's result is finite over the accepted input domain; preserve the first-addition proof, REV 10.1 intermediate bounds, and theorem-based final residual argument.
4. **Operation ordering:** establish that compiler transformations do not reassociate, eliminate, widen, contract, or otherwise change the required sequence. Inspect actual compile commands and relevant generated machine code where necessary; a source-level expression or a flag name alone is not sufficient evidence.
5. **Toolchain identity:** record compiler and version, target triple/ABI, optimization mode, floating-point flags, relevant language/compiler options, runtime FENV configuration, and CPU/runtime features that affect floating-point behavior.
6. **Executable conformance tests:** add/run tests on each supported target that exercise rounding-mode assumptions, subnormal preservation, signed zero as relevant, overflow rejection/guard behavior, and exact `x+y=a+b` against an independent exact oracle. Such tests supplement, but do not replace, the mathematical proof and configuration inspection.
7. **Reproducibility:** retain exact build invocation, environment, source SHA, test binary identity, test output, and target identity. A host test is not evidence for a different Android ABI or CPU target.

These are proposed audit acceptance obligations, not evidence that the current project already satisfies them. Current production compiler/runtime conformance remains `UNKNOWN`; production tests remain `NOT EXECUTED`.

#### D. Current decision and gate

- External Knuth TwoSum theorem in the linked paper: `VERIFIED`.
- Theorem applicability to the exact candidate graph and full accepted input domain: `OPEN` pending complete precondition trace.
- Self-contained derivation: `OPEN` unless the owner explicitly accepts the external theorem as a normative lemma.
- Target compiler/runtime conformance: `UNKNOWN / NOT VERIFIED`.
- Production conformance tests: `NOT EXECUTED`.
- `TwoSum = OPEN`.
- `C-02/R-08 = OPEN / BLOCKED`.
- `Implementation Gate = NOT AUTHORIZED`.

No source, repository, branch, CI, or production implementation was changed. Specification/analysis progress remains 97%.
### 23.12 REV 10.3 — композиционный диапазон IntervalAdd

**Дата:** 2026-12-11. **Режим:** DESIGN ONLY / READ-ONLY.  
**Основание:** продолжение численного review REV 10.2.  
**Статус:** `PROPOSED / NOT APPROVED`. Новая находка: `F-C02-NUM-01 — HIGH`.

#### 23.12.1 Контракт одиночного вызова и контрпример композиции

В REV 10.1/10.2 для каждого входного binary64-конца интервала установлен локальный предел:

\[
M=2^{1020},\qquad |x|\le M.
\]

Для одиночного вызова возьмём вырожденные интервалы:

\[
A=B=[M,M].
\]

Обе точные суммы концов равны:

\[
M+M=2M=2^{1021}.
\]

Результат `IntervalAdd(A,B)` равен `[2M,2M]`: сумма представима точно, остаток TwoSum равен нулю, поэтому правило `nextafter` не расширяет границы. Результат конечен и корректен для одиночного вызова, но:

\[
|2M|=2^{1021}>M.
\]

