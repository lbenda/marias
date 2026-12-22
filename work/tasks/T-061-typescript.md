# T-061 · Migrate the engine and server to TypeScript

- Type: Task
- Status: Done
- Feature: F-016
- Architecture: A-015

## Goal
Run the existing game on two HomeAi nodes with a shared API contract.

## Scope
Port deterministic transitions and in-memory transport. Keep React and the Kotlin reference. Define local model routing.

## Definition of Done
Replay seeded games, verify HTTP and WebSocket, typecheck both layers and build the web client on both nodes. Run Playwright on the coordinator.
