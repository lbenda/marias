# T-060: SVG card asset set

- Type: Task
- Status: Done
- Feature: F-015-generic-ui-client
- Owner: ui/web
- Source: User request (2026-02-22)

## Goal
Use per-card SVG assets for the deck to simplify future design changes.

## Scope
IN:
- Generate SVG files for each card using UTF suit symbols.
- Update CardView to render SVG assets when face up.

OUT:
- Engine changes.
- Gameplay changes.

## Definition of Done
- SVG asset files exist for each card.
- CardView renders SVGs for face-up cards and preserves face-down behavior.
