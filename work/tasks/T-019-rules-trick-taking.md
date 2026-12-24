# T-019: Rules - Trick-Taking

- Parent: F-008
- Type: Task
- Feature: F-008
- Status: Done
- Owner: docs
- Related modules: docs
- Depends on: T-014

## Goal
Document trick-taking rules in docs/rules/R-007-playing-tricks.md.

## Scope

### Basic Trick Rules
- Play proceeds clockwise
- Lead player plays first card
- Other players must follow suit if able
- If can't follow suit, must play trump if able
- Highest card of led suit wins (unless trumped)
- Highest trump wins if trump played
- Trick winner leads next trick

### Card Following Rules
1. Must follow suit if possible
2. If can't follow suit, must trump if possible
3. If can't follow or trump, may play any card
4. Must beat if following and able (some variants)

### Trick Storage
- Each player keeps own tricks
- Tricks must maintain order of play
- Cannot manipulate trick order after play
- Only last completed trick can be reviewed during play

### Last Trick
- Special significance for Seven contract
- Trump 7 must win last trick for Seven
- "Silent Seven" if won without announcement (half value)

## Definition of Done
- Trick-taking rules complete in docs/rules/R-007-playing-tricks.md
- Card following obligations clear
- Trick storage rules documented

## Result

See [R-007](../../docs/rules/R-007-playing-tricks.md) for the sourced rules, variant distinctions, examples, Kotlin and TypeScript comparison, and follow-up implementation cases. R-001 and R-006 now refer to the documented trick ranks and Seven rule.
