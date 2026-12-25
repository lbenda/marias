# T-041: Server API for game type selection

- Parent: F-013
- Status: Done
- Owner: server
- Related modules: server
- Depends on: T-040

## Goal
Expose game type selection and override actions via the REST API.

## Scope
- Define request/response models for `SelectGameType` action.
- Add endpoint to submit game type selection.
- Update game state DTO to include current game type and selection phase info.
- Ensure proper authorization (only the current active player can select/override).

## Definition of Done
- REST API allows players to select and override game types.
- API correctly reflects the current phase and active player.
- Integration tests verify the end-to-end flow from engine to API.

## Local coordination result

- 24. 12. 2026: local 9B review found this task describes a dedicated ruleset/game-type endpoint that is no longer consistent with the active architecture.
- Game type and override actions are already generic `EngineActionRequest`/`/actions` operations in `src/engine.ts` and `src/api.ts`.
- Reopen only after defining the missing API behavior relative to the generic action provider, not as a second server-specific route.
- User Q-006: keep game-type selection on the generic actions API. No separate route is required.
