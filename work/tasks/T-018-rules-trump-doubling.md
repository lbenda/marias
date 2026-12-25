# T-018: Rules - Trump Selection and Doubling

- Parent: F-008
- Status: Todo
- Owner: docs
- Related modules: docs
- Depends on: T-014

## Goal
Document trump selection and the doubling system in docs/rules/R-003-dealing.md and docs/rules/R-005-game-types.md.

## Scope

### Trump Selection
- Chooser places trump card face-down (implemented in T-013, F-007)
- Chooser asks **"Trump?"** - others respond **"Good"** or take talon
- After all say "Good", trump card is flipped face-up
- Declarer announces game type with trump suit (e.g., "Game in Hearts")
- Trump card returns to declarer's hand
- Declarer leads first trick

### Doubling System
From Article II rules 14-18:

- Must follow clockwise order strictly (rule 14)
- Must express clearly with words, not gestures (rule 15)
- Words: "double" or "good"
- Can double any announced contract component

### Doubling Levels
| Level | Czech | English | Multiplier |
|-------|-------|---------|------------|
| 0 | základní | base | 1x |
| 1 | flek | double | 2x |
| 2 | re | redouble | 4x |
| 3 | tutti | raise | 8x |
| 4 | boty | final raise | 16x (max) |

### Rules
- Contract higher than Seven doesn't need to match cards (rule 16)
- Player can double based on any card reasoning
- Maximum 4 levels (beyond is not a violation but invalid)

### Open Hand
Rules 19-22:
- If the hand is unbeatable, must show and not play
- Playing an open hand is considered "card shuffling" violation
- Open hand criteria by contract type:
  - Game/Hundred: Can't lose and won't lose any of 90 possible points
  - Seven: Won't give up any trick
  - Two Sevens: Can't lose regardless of defense play
  - Misère: Can't take any trick
  - Slam: Can't lose any trick

## Implementation Features
- Doubling system needs implementation
- Open hand detection (optional advanced feature)

## Definition of Done
- Trump selection rules complete (reference T-013)
- Doubling system documented
- Doubling levels table
- Open hand rules documented

## Coordination result

- 24. 12. 2026: 9B review compared T-018 with R-003, R-005, R-006 and R-009.
- It found duplicated scope: dealing/trump selection is already in R-003, game selection in R-005, doubling and open hand in R-006, and settlement in R-009.
- The task's Article II rule-number citation is not verifiable from the provided context.
- Open-hand criteria use qualitative "unbeatable" wording without measurable thresholds or verified chosen-trump versus auction differences.
- No rule file was changed. Reopening requires consolidating this task into the existing R files, removing duplicate or conflicting text and supplying a verified source for the article-level citations.
- User Q-005: open-hand may use a separate configurable limit, default to the standard limit, and retain the same red-trump multiplier. The task is reopened with this decision.
