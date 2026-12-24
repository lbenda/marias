# T-020: Rules - Scoring and Payment

- Parent: F-008
- Type: Task
- Feature: F-008
- Status: Done
- Owner: docs
- Related modules: docs
- Depends on: T-014, T-017

## Goal
Document scoring and payment rules in docs/rules/R-009-scoring.md.

## Scope
- Document rates and point counting, contract success, announced and silent commitment valuation, independent settlement, limits, assured hands and tournament premium points in [R-009](../../docs/rules/R-009-scoring.md).
- Distinguish chosen-trump and tournament auction provisions and additive and multiplicative settlement.
- Compare TypeScript and Kotlin reference scoring and identify independent verification cases.

## Definition of Done
- Scoring rules complete in docs/rules/R-009-scoring.md
- Payment table documented
- Win conditions for each contract
- Limit rules explained

## Result

R-009 contains the sourced rules, formulas, examples, comparison with the current engines and remaining implementation cases. Related equipment, talon and commitment rules now refer to the correct scoring conventions. Engine implementation and independent end-to-end settlement tests remain follow-up work.
