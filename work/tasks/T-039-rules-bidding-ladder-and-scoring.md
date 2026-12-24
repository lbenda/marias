# T-039: Rules – Bidding Ladder and Scoring

- Parent: F-008
- Status: Blocked
- Owner: docs
- Depends on: R-005, R-006

## Goal
Document the bidding ladder, scoring hierarchy, and contract valuation
in docs/rules/R-007-bidding-and-scoring.md.

## Scope

### Bidding Ladder
Define the complete bidding hierarchy and relative strength
of all playable game / contract combinations.

### Contract Valuation
- Base contract values
- Red trump modifier
- Combined contracts (Seven + Hundred, Two Sevens, etc.)

### Special Rules
- Silent achievements
- Mistake (Omyl)
- Doubling rules (double, redouble, etc.)

## Out of Scope
- Game type selection (R-005)
- Contract definitions (R-006)

## Definition of Done
- Full bidding ladder documented
- Scoring modifiers explained
- Silent achievements covered
- Mistake rule documented

## Coordination result

- 24. 12. 2026: 9B review found:
  - It lists R-005 and R-006 as dependencies while explicitly excluding their content.
  - It requires `docs/rules/R-007-bidding-and-scoring.md`, but the repository already uses R-007 for playing tricks and R-009 for scoring.
  - Its auction and chosen-trump hierarchy is not separated or decided.
  - Silent achievements, Omyl and the exact doubling policy need verified variant decisions before drafting.
- No rule file was changed. Reopening requires a revised scope that names existing R-005/R-006/R-007/R-009 documents and defines whether the auction ladder or chosen-trump settlement is the target.
