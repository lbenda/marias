# T-057: UI game seed input and display

- Type: Task
- Status: Done
- Feature: F-015-generic-ui-client
- Owner: ui/web
- Source: User request (2026-02-22)

## Goal
Add a visible game seed in the UI and allow creating a game with a specific seed.

## Scope
IN:
- Show the game seed in the UI where game creation happens.
- Generate a default seed value in the create-game form.
- Allow the user to edit the seed before creating a game.
- Use the provided seed when calling the create-game API.

OUT:
- Any server-side seed generation logic.
- Changes to game rules or deterministic engine behavior beyond passing the seed.

## Definition of Done
- Create-game UI shows a seed field prefilled with a generated value.
- User can edit the seed field.
- Create-game request uses the seed from the UI.
- No unrelated UI changes.
