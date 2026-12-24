# T-021: Rules - Marriages (Hlášky)

- Parent: F-008
- Type: Task
- Feature: F-008
- Status: Done
- Owner: docs
- Related modules: docs
- Depends on: T-014

## Goal
Document marriage (hláška) rules in [R-008](../../docs/rules/R-008-marriages.md).

## Scope

- Define pair eligibility, point values, timing and ownership of announcements.
- Document talon and no-trump restrictions, the announced Hundred threshold, and the chosen-trump versus auction differences.
- Compare the rules with the current TypeScript engine and Kotlin reference, and identify scoring follow-up work.

## Implementation Notes
- Both engines already detect eligible marriages automatically, including on a following play.
- Add a regression for announcement during a lost trick and retention of a single public marker.
- Detailed Hundred scoring and settlement remain in [T-020](T-020-rules-scoring-payment.md).

## Definition of Done
- Marriage rules complete in docs/rules/R-008-marriages.md
- Values and timing documented
- Restrictions documented
