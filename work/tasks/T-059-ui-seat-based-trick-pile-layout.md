# T-059: UI seat-based trick pile layout

- Type: Task
- Status: Done
- Feature: F-015-generic-ui-client
- Owner: ui/web
- Source: User request (2026-02-22)

## Goal
Position trick piles by player seat (left, bottom, right) and label with player names.

## Scope
IN:
- Use active player as the bottom/center seat.
- Place left/right trick piles based on circular ordering P1-P2-P3.
- Show player name labels with each trick pile.

OUT:
- Engine changes.
- Seat/turn logic changes.

## Definition of Done
- Trick pile row is rendered with left, bottom, right positions.
- Labels show player names.
- Positions follow: P1 left of P2, P3 right of P2, P1 left is P3, P1 right is P2, P3 left is P2, P3 right is P1.
