# R-009 - Scoring

## Sources and applicability

- [Czech Mariash Association, General Rules, Articles III–VI](https://www.talon.cz/pravidla/Obecn%C3%A1_pravidla_mari%C3%A1%C5%A1e.pdf)
- [Chosen-trump tournament rules (2007), sections A–D](https://www.talon.cz/pravidla/mari%C3%A1%C5%A1_pravidla_volen%C3%BD.pdf)
- [Auction tournament rules (2014), Articles I–IV](https://www.talon.cz/pravidla/mari%C3%A1%C5%A1_pravidla_licitovan%C3%BD_2014.pdf), also available in the original Kotlin checkout's `docs/` directory.
- [Mariáš od A do Z, settlement examples](https://www.csm1986.cz/public/CMS_Materialy/00_Spolecne_pro_vsechny_druhy_mariase/Literatura/Marias_od_A_do_Z.pdf) and [Hraj Mariáš, additive and multiplicative settlement](https://hrajmarias.cz/navody/scitany-a-nasobeny-marias).

Use the general rules and the chosen-trump provisions for the three-player game currently being migrated. Auction rules apply to the separately identified auction variant, including Two Sevens. Tournament premium points and payments are separate quantities. The digital game uses integer stake units and simulated balances.

## Points and the contract result

Each captured Ace or Ten is worth 10, and the final trick awards 10 more. A completed legal trump game consequently distributes 90 raw points. Announcements add 20 or 40 each (R-008), independently of who captured the trick containing a marriage marker. The combined defense score includes both defenders. With all eight scoring cards and the final-trick bonus accounted for, the aggregate is an odd multiple of ten, so the two sides cannot tie. For example, 40 raw points plus a 20-point marriage beats the other side's 50 raw points. The talon remains separate and can contain only zero-point cards in legal trump play. In no-trump contracts points have no bearing on the result.

| Commitment | Condition for success |
| --- | --- |
| Game (Hra) | The declaring side has the higher total, including all marriages. |
| Game and Seven (Sedma) | Evaluate Game and the last trick won with the trump Seven separately. |
| Hundred (Sto) | Raw points plus the highest single eligible marriage reach 100. |
| Hundred and Seven (Sto a Sedma) | Evaluate Hundred and Seven separately. |
| Misère (Betl) | The actor captures zero tricks. A captured trick immediately defeats the contract. |
| Slam (Durch) | The actor captures all ten tricks. A lost trick immediately defeats the contract. |
| Two Sevens (Dvě sedmy, auction) | The actor wins trick nine with the nominated auxiliary Seven and trick ten with the trump Seven. |
| Two Sevens and Hundred (auction) | Evaluate each of the two commitments separately. |

Chosen-trump defense counter-commitments may include Seven and Hundred. Record the declaring side and the multiplier of every active commitment through settlement. An ordinary game with a silent bonus and an announced Hundred have different qualification and payment rules. In particular, Hundred replaces the declaring side's ordinary Game condition when settling the main commitment. The source rules for counter-commitments specify their availability, and the current negotiation represents a single main commitment. Test mixed declarations and opposing-side calls before extending that representation.

## Base rates

| Item | Stake units | At CZK 0.20 per unit |
| --- | ---: | ---: |
| Game | 1 | 0.20 |
| Seven | 2 | 0.40 |
| Hundred | 4 | 0.80 |
| Misère | 15 | 3.00 |
| Slam | 30 | 6.00 |
| Two Sevens (auction) | 40 | 8.00 |
| Silent Seven | 1 | 0.20 |
| Auction mistake (omyl) | 6 | 1.20 |
| Minor penalty | 10 | 2.00 |
| Major penalty | 50 | 10.00 |
| Standard limit | 500 | 100.00 |
| Raised tournament limit | 750 | 150.00 |

Red trump refers to the traditional Hearts suit (červené); the French deck's Diamonds represent Bells (kule). Hearts doubles the game rate. Each accepted double independently doubles the corresponding commitment's rate; four raises give a factor of 16. The 2014 auction rules cap the doubling ladder at four. General rules allow alternating raises subject to the applicable table rules. The two no-trump games have fixed base rates with their own allowed doubling.

## Hundred settlement

Let `raw` be the declaring side's captured point cards and final-trick bonus. Let `best` be its largest announced marriage (zero if absent), `all` its sum of marriage points, and `opposing` the sum of the opposing side's marriages. The rate `R` includes the Hundred base units, trumps and that commitment's doubling.

- If `raw + best >= 100`, success is established. In additive Mariash the amount is `R * (1 + (raw + all - 100) / 10)`.
- Otherwise there is a loss of `R * ((100 - raw - best + opposing) / 10)`. Only the qualifying marriage reduces the shortfall. Opposing marriages increase it.

For example, with 60 raw points and a trump marriage plus a second non-trump marriage, the Hundred succeeds at 100 and pays three rates for 120. With 50 raw points and the same marriages it fails even though the total is 110. If the opposite side also has a 20-point marriage, three rates are payable by the caller's side.

Under the multiplicative variant, a successful Hundred doubles its rate per extra ten. A failed Hundred has one rate for the first missing ten, doubling for each subsequent ten including the opposing marriages. Agree on the variant before dealing. Use the additive schedule as the general-rules baseline for independent rule-based verification. The existing Kotlin reference behavior for multiplicative silent Hundred will need an explicit migration decision.

## Silent results

- Silent Hundred applies to an ordinary Game component, including Game and Seven. Count all marriages. At a total of 100 or more, the additive payment uses twice the final Game rate for each ten starting at 100. If the Game rate including all doubles and trump is `G`, the result is `2 * G * (1 + (winnerPoints - 100) / 10)`; the multiplicative alternative is `G * 2 ** (1 + (winnerPoints - 100) / 10)`. A declared Hundred has its own payment and excludes this bonus.
- Silent Seven applies when the trump Seven has been left unannounced in Game or Hundred. If it wins the tenth trick, its side earns the half-Seven rate. If the card is played in the tenth trick and beaten, its side pays that rate, even when a teammate's higher trump wins. An earlier appearance or a Seven discarded into the talon creates no silent result. An announced Seven component excludes a separate silent Seven payment.

The last trick's original players and winning card must be available to evaluate Seven. Marriage markers may be stored outside the actual trick winner's pile, so the final three cards of a captured pile cannot serve as reliable trick history.

## Settlement, limits and tournament provisions

For an ordinary three-player settlement, credit the actor with twice the signed per-opponent net and debit each defender by that net (reverse the signs for a loss). The signed total is the sum of all independently evaluated components. A defender who calls a commitment earns or pays on behalf of the defense side. A resting fourth player participates in the corresponding tournament payment. Always conserve the sum of balances, including any exceptional transfers.

The general ceiling is 500 stake units per payable game after multipliers. The chosen-trump and auction tournament schedules include a 750-unit raised ceiling for specified participation of both defenders in doubling. Use the prescribed ceiling in the appropriate variant. The exact allocation and order of capping combined components in exceptional payouts require tests before implementing tournament settlements.

An assured hand (ložená hra) is established from the cards and guaranteed result; the ordinary hand is paid at its usual rate. For a guaranteed hand with a double, the non-doubling defenders owe their normal undoubled share. The doubling defenders divide the remaining liability between themselves. Formal tests must establish the guaranteed result and who participated in doubling. An open-hand claim that an opponent disputes can lead to play with the claiming player's cards exposed. See the variant-specific assured-hand and penalty provisions.

The open-hand limit is configurable for tournament use and defaults to the
standard limit used by the other game commitments. Red-trump multipliers remain
unchanged from the selected commitment and do not acquire a separate open-hand
rate.

Renonc penalties transfer the fixed minor or major amount to each other player. Serious play violations may additionally forfeit the game and require the offender to cover the side's liability. The auction rules distinguish procedural errors and in-play forfeits. Penalties and rule-error handling belong to T-022. The auction mistake rules include a special surrender after bidding ordinary Seven (Article II.17).

Tournament premium points (PB) reward games according to the particular tournament's scoring tables. At 50 PB or more the result is recorded on the table sheet and authenticated by the involved players. A virtual cash balance alone cannot establish PB. Implementing tournament records, exact PB award tables, the raised limit and renonc procedures is separate from the playable three-player settlement.

## Comparison with the current engines and verification cases

TypeScript `src/engine.ts` (`score`) and Kotlin `TrumpGameScoringRule`, `TrumpGameSevenWinnerRule`, and `TrumpGameBindingPaymentRule` agree substantially for ordinary Game. The Kotlin `TrumpGameScoringRuleTest` verifies scored cards, marriage ownership, final-trick bonus and defense aggregation. Its synthetic split example uses a partial deck and omits the final-trick bonus. `TrumpGameBindingPaymentRuleTest` exercises the multiplicative 120-point case (with Hearts and redouble, 64 units per opponent) and payment in opposite directions for silent Seven and Game. The TypeScript migration replays independent Kotlin traces and tests marriage announcements directly.

| Case (units, non-Hearts unless stated) | Rule-based result | Current engine/reference |
| --- | --- | --- |
| Game, actor 100 and defense 30, no double | +2 per defender | +1 in both engines (strict greater-than-100 condition). |
| Game, actor 120 and defense 30, no double | +6 additive; +8 multiplicative | +8 in both engines. |
| Game, Hearts with one double, actor 50 vs 40 | +4 per defender | Correct. |
| Hundred, 50 raw + 40 + 20 marriages vs 40 raw + 20 marriage | Declared Hundred fails; 12 units owed per opponent with additive payment | Both score the total as Game; no independent Hundred settlement. |
| Hundred 60 raw + 40, actor's announced Seven beaten | +4 from Hundred, -2 for Seven, net +2 per defender | Both use ordinary Game and pile inspection. |
| Actor loses Game, wins final trick with unannounced trump Seven | -1 Game and +1 silent Seven cancel | Basic independent transfers exist; exact winning card still needs verification. |
| Defender's unannounced trump Seven beaten in last trick by teammate | Both defenders owe the actor 1 for silent Seven | Both engines may award Seven to last-trick winner, with incorrect direction. |
| Seven appears in penultimate trick and older pile cards include it | No silent Seven | Last-three-card heuristic can misidentify it when marriage markers have been separated. |
| Defense announces Seven with its own multiplier | Settlement according to caller's side and Seven's multiplier | Negotiation tracks callers and separate multipliers, but scoring omits them. |
| Betl succeeds with zero won tricks, Slam succeeds with all ten | +15 or +30 per opponent before any doubles | TypeScript reaches Scoring without settlement for no-trump games. |
| Cap and exception allocation | Each variant's limit applied; total net zero | Base transfers conserve balances; limits and assured-hand allocation absent. |

Keep the Kotlin replay fixture as a historical comparison. Introduce independent deterministic examples for changed rules, including the exact-100 boundary, additive/multiplicative distinction, scoring after a declarant takeover, and tests for both sides of each commitment. Record the selected payment policy and any expected differences from the reference when implementing the settlement.
