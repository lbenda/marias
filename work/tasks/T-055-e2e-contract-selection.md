# T-055: E2E test for contract selection and doubling

- Type: Task
- Status: Todo
- Feature: F-016
- Source: A-014

## Goal

Add a Playwright end-to-end test that validates the Contract Selection phase behavior as defined in [R-006](../../docs/rules/R-006-contract-commitments.md), building on the existing Playwright coverage.

## Scope

- Extend the Playwright suite in `ui/web/tests` (reuse existing setup/tests where possible).
- Drive a game from creation through Game Type Selection (R-005) into Contract Selection (R-006).
- Verify a declarer contract announcement and at least one defense response (Good or Double).
- Assert the UI reflects the selected contract and current doubling state for the phase.

## Definition of Done

- A new Playwright spec exists for contract selection and passes in headless mode.
- The test reuses existing Playwright infrastructure without adding new dependencies.
- `npm run test:e2e` executes the new test successfully in the local setup.
