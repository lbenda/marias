# R-005 - Game Types

- Phase: Game Selection

During the game selection phase, the active player chooses the game type.
The game type determines the overall ruleset and win condition.

| Type       | Description                                    |
|------------|------------------------------------------------|
| Trump Game | Standard game played with a chooser trump suit |
| Misère     | Declarer must not win any trick                |
| Slam       | Declarer must win all tricks                   |

The selecting player becomes the declarer unless another player overrides the choice
by selecting a higher-ranking game type.

**Note:** In a Trump Game, the revealed trump card is visible to all players.
All players know both the trump suit and the exact card used to declare it.
This information is strategically important.

If the selected game type is Trump Game, the chooser (declarer in that time) must select a contract as defined in R-006.

If the selected game type is Misère or Slam, the game proceeds directly to the Bidding phase.

## Turn Order

The player in the chooser position initiates the Game Selection phase. He becomes the first declarer.

After discarding talon, the declarer must select one of the available game types.

## Game Type Ranking

Game types are ordered by strength.
A game type may only be overridden by selecting a strictly higher-ranked type.

Ranking (from lowest to highest):

1. Trump Game
2. Misère
3. Slam

## Overriding the Game Type

Starting with the player to the left of the current declarer and continuing clockwise,
each player may either:

- accept the selected game type, or
- override it by selecting a higher-ranked game type.

To override a game type, the player must:
1. take the talon,
2. discard an equal number of cards,
3. declare a higher-ranked game type.

The overriding player becomes the new declarer.

## Restrictions

- A player who has taken and discarded the talon may not override the game type again.
- A game type cannot be downgraded or changed to an equal-ranked type.
- Trump Game contracts (Seven, Hundred, etc.) do not apply to Misère or Slam.

## End of Game Selection

The Game Selection phase ends when all players have, in turn order,
either accepted the currently selected game type or are no longer eligible to override it.

Once the phase ends:
- the declarer is fixed,
- the game type is fixed,
- the game proceeds to the Contract Selection phase (Trump Game only)
  or directly to the Bidding phase.

The final declarer leads the first trick. Acceptance and subsequent bidding start
with the player after that declarer. A new higher game starts a new acceptance
round. The previous declarer may respond to it as a defender.

## Sources and implementation

- [Czech Mariash Association, General Rules, Articles II and VII(1)](https://www.talon.cz/pravidla/Obecn%C3%A1_pravidla_mari%C3%A1%C5%A1e.pdf)
  specifies the chosen-trump sequence, taking the talon for Betl or Durch after
  the trump question and the possibility of raising Betl to Durch. The selected
  trump card returns to the original chooser's hand when the talon is taken.
- Article VII(3) describes auction Mariash, where bids determine the game level
  before taking the talon. Its bidding sequence and additional commitments are
  outside this chosen-trump game selection.

The TypeScript engine represents selection, contract declaration and bidding
within its existing `Binding` phase. It keeps the established action IDs and
limits the variants offered according to the current game. A player taking the
talon must return exactly two distinct cards before selecting a higher game.

The Kotlin reference currently permits a refusal after Slam and resumes the
response round from the original chooser's successor after a takeover. Its
seed 10 replay consequently assigns the original chooser the declarer role.
TypeScript follows the chosen-trump rules instead. The unchanged replay fixture
is compared through the takeover, and independent tests verify the corrected
response order, bidding and lead. The general Ace/Ten discard restriction in
R-004 is tracked separately in T-027 for the active TypeScript runtime.
