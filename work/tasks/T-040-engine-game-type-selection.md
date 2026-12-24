# T-040: Engine support for game type selection and overrides

- Parent: F-013
- Status: Done
- Owner: engine
- Related modules: engine
- Depends on: T-017

## Goal
Implement the core logic for the Game Selection phase in the game engine.

## Scope
- Implement `GameSelection` phase state.
- Implement `SelectGameType` action.
- Implement logic for game type ranking and override validation.
- Implement talon handling during overrides (moving cards from talon to player hand and requiring discard).
- Implement transition from `GameSelection` to `ContractSelection` or `Bidding`.

## Definition of Done
- Game engine correctly handles game type selection by the chooser.
- Engine correctly handles overrides by other players.
- Override rules (ranking, talon usage) are strictly enforced.
- Unit tests cover all game types and override scenarios.

## TypeScript migration

Implemented within the existing `Binding` phase according to
[R-005](../../docs/rules/R-005-game-types.md). The action IDs remain compatible
with the server and web UI. The engine now enforces strictly higher game types,
private talon exchange, clockwise responses after the new declarer, and the
final declarer's first lead. Tests cover takeover by either defender, re-raising
Betl to Durch, invalid equal/lower bids, card count and visibility, and bidding
after a change of declarer. The independent Kotlin fixture remains unchanged;
documented divergences are checked separately.
