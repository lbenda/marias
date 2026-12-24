# R-008 - Marriages

- Phase: Playing Tricks (R-007) and scoring (R-009)
- Applies to point-based contracts in both chosen-trump and auction Mariash.

## The pair and its value

A player holding the King (`K`) and Queen (`Q`, Czech *svršek*) of the same suit has a marriage (*hláška*). A pair split between players or between a hand and the talon is ineligible. A marriage is worth 40 points in the trump suit and 20 in each other suit. A player can announce multiple marriages in different suits.

## Announcement during play

1. Choose a legal card according to R-007. Marriage announcements do not change the follow, trump or overtake obligations.
2. When playing either member of a pair for the first time, while its mate is still in hand, announce the marriage. This can happen when leading, following, trumping or discarding.
3. Keep the played card as a public marker in the announcing player's trick pile after resolving the trick. It participates in trick resolution at its ordinary rank and position. The other card remains concealed in hand until played normally.
4. Credit the bonus to the announcer even if an opponent wins the trick or the announcer wins no tricks at all. The second card of the pair produces no further bonus.

At a physical table, failing to announce when playing the first member forfeits the bonus. The digital implementation announces eligible pairs automatically on a legal card play. It must not expose unplayed pairs. A discarded King or Queen can break a marriage before play starts. Misère and Slam have no marriage bonuses or announcements.

Source: [Czech Mariash Association, General Rules, Article III](https://www.talon.cz/pravidla/Obecn%C3%A1_pravidla_mari%C3%A1%C5%A1e.pdf). For the automatic digital convention, see [Hraj Mariáš, marriages](https://hrajmarias.cz/navody/hlasky-dvacitka-a-ctyricitka).

## Contract consequences and variants

- For an ordinary Game or a silent Hundred, count each announced marriage toward its owner's side's point total. The two defenders' bonuses are combined with their trick points.
- For an announced Hundred, the qualifying threshold allows only one marriage. The declaring side needs at least 60 trick points with a trump marriage or 80 with a non-trump marriage. Further marriages affect the resulting payment after the commitment is evaluated. See R-009 for the settlement calculation.
- A declaration of Hundred is a contract selected before play, distinct from announcing a marriage during play. In chosen-trump Mariash the defense can call Hundred or Seven in the first response round. In three-player auction Mariash, those counter-commitments are prohibited; defense marriages still score normally.
- The general chosen-trump rules describe Hundred as requiring a marriage. The 2014 auction tournament rules allow bidding above Seven without the corresponding cards. An auction implementation therefore needs its own contract eligibility policy (including losing an unsupported Hundred).

Sources: [General Rules, Articles IV, V and VII](https://www.talon.cz/pravidla/Obecn%C3%A1_pravidla_mari%C3%A1%C5%A1e.pdf) and [2014 auction rules, Article II, paragraphs 16 and 23](https://www.talon.cz/pravidla/mari%C3%A1%C5%A1_pravidla_licitovan%C3%BD_2014.pdf).

## Examples and engine comparison

With diamonds as trumps:

| Situation | Expected outcome |
| --- | --- |
| `10♣` is led, the following player holds `K♣ Q♣`, plays `K♣`, and loses to the Ten | 20 points for the following player. The Ten's owner takes the ordinary trick cards. |
| A player holding `K♦ Q♦` legally plays `Q♦` | 40 points for that player, regardless of the trick winner. |
| A player later plays the remaining card of an announced pair | No additional marriage points. |
| `K♣` is in the talon and its former owner plays `Q♣` | Zero marriage points. |
| A player holds two pairs during Misère or Slam | Zero marriage points, both pairs play as normal cards. |
| Hundred with 50 trick points, a 40-point and a 20-point marriage | The announced Hundred fails because 50 + 40 is below 100. In an ordinary Game the same 110 points would count toward a silent Hundred. |

TypeScript `src/engine.ts` (`play`, `score`) and Kotlin `GameTrickPlayRule`, `TrickResolutionRule` and `TrumpGameScoringRule` already implement the basic automatic detection, public marker, and 20/40-point credit to the owner. TypeScript gates detection on a selected trump suit; Kotlin gates it on `TRUMP_GAME`. Neither needs an additional player action for the automatic convention.

The Kotlin `TrickResolutionRuleTest.marriageZoneCardGoesToOwnerTrickPileEvenWhenOwnerLosesTrick` checks marker ownership and the winning player's next lead. `TrumpGameScoringRuleTest.calculatesTrumpGamePointsAndDeclarerWin` checks trump and non-trump points and defense aggregation. The TypeScript Kotlin replay tests retain the reference behavior, and the direct marriage regression checks announcement while following, public marker ownership, hidden mate, and one bonus marker per suit.

Both implementations currently derive marriage points from face-up cards in the players' piles. Keep announcement ownership distinct from actual trick ownership and card order when adding completed-trick history. TypeScript currently treats all marriage points as ordinary game points and does not use a single qualifying marriage to evaluate Hundred; that scoring work belongs to R-009/T-020. Contract eligibility and the effect of secondary marriages on payment also require independent tests.
