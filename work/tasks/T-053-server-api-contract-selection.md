# T-053: Server API for contract selection using Action Provider

- Type: Task
- Status: Todo
- Feature: F-016
- Source: R-006
- Architecture: A-013 (Rule-Based Engine and Action Provider)
- Depends on: T-056, T-052

## Goal

Refactor the system to support rule-independent client metadata and translations. Move `displayName` generation from the server to the UI and implement a mechanism for the `RuleSet` to provide its own "client package" (vocabulary/definitions) to the frontend via a server endpoint.

## Scope

**IN:**
- **Engine**: Update `GameRuleSet` interface to include a method for returning client-side metadata (vocabulary, translation keys, UI hints).
- **Server**: Implement a new endpoint (e.g., `/games/{id}/rules/metadata`) to serve this rule-specific client package.
- **Server**: Remove `displayName` from all action DTOs and API responses.
- **UI**: Implement fetching of rule metadata and using it to translate raw action values into human-readable text.
- **Shared**: Define the structure of the `RuleClientMetadata` (vocabulary) that bridges the engine and the UI.

**OUT:**
- Implementation of the actual Mariash vocabulary (part of T-054 or T-056).
- Permanent storage of translations in the server database.

## Objective

Achieve a "Zero-Knowledge Server" for game rules. The server only relays generic data and provides a channel for the RuleSet to tell the UI how to display itself.

## Requirements

### 1. Rule-Provided Client Metadata

Add to `GameRuleSet` interface:
```kotlin
interface GameRuleSet {
    // ...
    /** Returns metadata required by the client to render this ruleset (e.g. vocabulary). */
    fun getClientMetadata(): RuleClientMetadata
}
```

### 2. New Server Endpoint

`GET /games/{id}/rules/metadata`
- Returns the `RuleClientMetadata` for the ruleset used in that game.
- Content includes mapping of action types, phase names, and payload values to localization keys or direct strings.

### 3. UI Refactoring

- On game load, the UI fetches the rule metadata.
- When rendering `possibleActions`, the UI looks up the translation for the action type and its payload using the fetched metadata.
- Example: Action `AnnounceContract(contract="HUNDRED")` is mapped using the vocabulary to "Announce Hundred".

### 4. Remove Server-Side DisplayNames

- Delete `displayName` field from `GameAction` DTOs and `GameResponse`.
- Clean up any label-generation logic in `MariasRuleSet` or server services.

## Acceptance Criteria

- [ ] `GameRuleSet` supports providing client metadata.
- [ ] Server has a working endpoint to serve rule metadata.
- [ ] `GameResponse` no longer contains `displayName`.
- [ ] UI correctly fetches metadata and translates at least one action type as a PoC.
- [ ] Mariash ruleset implementation provides a basic vocabulary.

## Definition of Done

- [ ] `getClientMetadata()` implemented in `GameRuleSet`.
- [ ] `GET /rules/metadata` endpoint implemented and tested.
- [ ] `displayName` field removed from API.
- [ ] UI updated to use rule-provided vocabulary for translations.
- [ ] Integration test verifies that UI can translate a raw action using metadata from the server.

## Related

- F-016: Contract Selection and Doubling
- R-006: Contract (Commitments)
- A-013: Rule-Based Engine and Action Provider
- T-056: RuleSet extension for contract selection
- T-052: Contract metadata in universal state model
- T-054: Web UI for contract selection (next)
- T-005: OpenAPI generation and docs (reference)
