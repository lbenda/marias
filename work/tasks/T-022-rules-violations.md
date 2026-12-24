# T-022: Rules - Violations and Penalties

- Parent: F-008
- Status: Blocked
- Owner: docs
- Related modules: docs
- Depends on: T-014

## Goal
Document violation rules and penalties in docs/rules/.

## Scope
From Articles IV and V of source:

### Game Violations - Minor Penalty
1. Not following suit
2. Not beating a lower card (when required)
3. Incorrect lead
4. Playing out of turn
5. Signals, hints, influencing, revealing cards to partner
6. Wrong talon card count (discovered after play starts)
7. Declarer changing/looking at talon after bidding commented
8. Playing announced Seven prematurely
9. Sitting-out player looking at others' cards
10. Looking at cards when collecting (without rights from previous game)

### Technical Violations - Minor Penalty
11. Cutting and shuffling cards (playing lay-down hand)
12. Wrong talon count (discovered before play)
13. Not following doubling order
14. Not showing sevens or 4+ helpers in Two Sevens
15. Second+ dealing mistake in round
16. Sitting-out player seeing cards / showing cards to sitting-out
17. Looking at discarded cards without rights
18. Not sorting discarded cards by suit

### Game Violations - Major Penalty
19. Discarding Ace or Ten to talon (except Misère/Slam)
20. Discarding announced Seven to talon
21. Playing player looking at others' cards or talon

### Not Violations
1. Revealing your cards to opponent
2. Doubling beyond 4th level (invalid but not penalized)
3. Non-offensive mariash humor

### Consequences
1. Technical violation: only pays penalty to all others
2. Game violation: offending side loses regardless of play state
3. Game not continued after violation
4. Payment based on doubled state at violation time
5. For Game/Hundred: points based on "forfeited points"
6. Only first violation counts if multiple occur

### Violation Claims
- Can be claimed until card collection begins
- Sitting-out player can also claim
- Referee decides disputed cases

## Implementation Notes
- Most violations are for tournament play
- Basic implementation: follow suit, beat when required
- Advanced: full violation tracking (optional)

## Coordination result

- 24. 12. 2026: 9B review identified internal contradictions before any rule text was added:
  - It duplicates some conduct in minor and major violation categories.
  - It gives inconsistent timing for wrong talon counts.
  - It conflicts on revealing cards versus using cards as signals or hints.
  - It combines "game does not continue" with payment based on a doubled state reached during play.
- No source or penalty text was invented and no rule file was changed.
- Reopening requires a primary rule source or owner decision clarifying the categories, discovery timing, claims and consequences. Then document only the verified variant under `docs/rules/` and keep tournament-only rules explicit.

## Definition of Done
- Violation rules complete in docs/rules/
- All violation types listed
- Penalties documented
- Consequence rules explained
