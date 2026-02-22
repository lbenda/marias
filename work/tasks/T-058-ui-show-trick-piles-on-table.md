# T-058: UI show trick piles on table

- Type: Task
- Status: Done
- Feature: F-015-generic-ui-client
- Owner: ui/web
- Source: User request (2026-02-22)

## Goal
Show each player's trick pile on the game table with a count and a rotated face-up card.

## Scope
IN:
- Render a trick pile section for every player zone ending with `/trickPile`.
- Show a count of cards in the trick pile.
- Display any face-up card rotated 90°.

OUT:
- Engine changes.
- Rules changes.

## Definition of Done
- Game table shows all trick pile zones.
- Each trick pile shows a card count and a rotated face-up card when present.
- No unrelated UI changes.
