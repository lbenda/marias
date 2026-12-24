# R-007 - Playing Tricks

- Phase: Playing Tricks
- Applies to three-player chosen-trump Mariash (volený mariáš). The basic trick rules also apply to auction Mariash (licitovaný mariáš).

## Play order and rank

- Each player starts with ten cards after the talon is settled (R-003 through R-005).
- The chooser leads the first trick in a trump game. In Misère (betl) and Slam (durch), the declarer leads, even if they took over from the chooser.
- Play moves clockwise. Each player contributes one card, and the winner of the trick leads the next one.
- In a trump game, ranks from weakest to strongest are `7 8 9 J Q K 10 A` in every suit. Every trump outranks every card of a non-trump suit.
- In Misère and Slam there is no trump suit. Ranks are `7 8 9 10 J Q K A` from weakest to strongest. Misère succeeds if the declarer takes no tricks, and Slam succeeds if the declarer takes all ten.

Sources: [Czech Mariash Association, General Rules, Articles II and IV](https://www.talon.cz/pravidla/Obecn%C3%A1_pravidla_mari%C3%A1%C5%A1e.pdf) and [Mariáš od A do Z, card hierarchy](https://www.csm1986.cz/public/CMS_Materialy/00_Spolecne_pro_vsechny_druhy_mariase/Literatura/Marias_od_A_do_Z.pdf#page=3).

## Legal cards

The lead may normally be any card in hand, subject to the announced Seven restriction below. On subsequent turns, apply these obligations in order:

1. Follow the suit led if holding any cards of that suit.
2. Otherwise, in a trump game, play a trump if holding one.
3. Otherwise, any card in hand is permitted.

Within the suit required by steps 1 or 2, play a card that can win the trick so far if one is available. If none can win, any card of the required suit is allowed. The same obligations apply when a partner currently leads the trick.

For example, with hearts as trumps:

| Cards played in order | Next player's relevant cards | Legal cards |
| --- | --- | --- |
| `9♣` | `7♣ K♣ 7♥` | `K♣` |
| `9♣ 7♥` | `7♣ A♣ A♥` | `7♣ A♣` |
| `9♣ J♥` | `7♥ K♥ A♥ 7♠` | `K♥ A♥` |
| `9♣ A♥` | `7♥ K♥ 7♠` | `7♥ K♥` |
| `9♣` | `8♦ A♠` | `8♦ A♠` |

The second case illustrates that following suit remains mandatory after the trick has been trumped, but a higher card in the led suit cannot beat that trump. In a no-trump game, only the led suit and the appropriate rank order are relevant.

Some casual tables relax the obligation to overtrump. The strict rule above is the competition baseline. A casual undertrumping option would need an explicit ruleset setting and separate tests.

Sources: [General Rules, Article II, paragraphs 6–8](https://www.talon.cz/pravidla/Obecn%C3%A1_pravidla_mari%C3%A1%C5%A1e.pdf) and [Hraj Mariáš, following, beating and trumping](https://hrajmarias.cz/navody/priznat-prebit-trumfnout).

## Trick resolution and storage

- Resolve a trick after all three players have played. The highest trump wins if any trump was played. Otherwise, the highest card of the led suit wins. Cards in other suits cannot win.
- The winner collects the trick face down. Preserve the playing order within each trick and the chronological order of tricks. The publicly announced marriage card may be kept face up by its announcer (R-008).
- During play, the most recently completed trick may be inspected. Earlier tricks and the talon remain concealed; post-game inspection for a suspected violation follows the selected variant's rules.
- A full round consists of ten tricks. The final trick awards ten points in point-based games (R-009).

Sources: [General Rules, Articles II–III](https://www.talon.cz/pravidla/Obecn%C3%A1_pravidla_mari%C3%A1%C5%A1e.pdf) and [2014 auction rules, Article II, paragraphs 10–11](https://www.talon.cz/pravidla/mari%C3%A1%C5%A1_pravidla_licitovan%C3%BD_2014.pdf) (also available in the original Kotlin checkout under `docs/`).

## Seven and the final trick

- An announced Seven succeeds only if the announcing side wins the last trick with the seven of trumps. The seven retains its normal rank and can be beaten by any higher trump.
- Retain the announced seven until the final trick and play other trumps first whenever the legal-card obligations permit. A forced early play loses the commitment.
- In a chosen-trump game the defense may announce Seven against the declarer. In three-player auction Mariash, announcing Seven against the declarer is prohibited. The Two Sevens commitment belongs to the auction variant (T-023).
- A silent Seven may arise when an unannounced trump seven is played in the last trick. Winning with it earns half the announced Seven base rate. If the seven is beaten, the silent Seven can instead create a liability. Eligibility and payments depend on the variant and commitment (R-009).

Sources: [General Rules, Articles IV, V and VII](https://www.talon.cz/pravidla/Obecn%C3%A1_pravidla_mari%C3%A1%C5%A1e.pdf) and [2014 auction rules, Articles I and II](https://www.talon.cz/pravidla/mari%C3%A1%C5%A1_pravidla_licitovan%C3%BD_2014.pdf).

## TypeScript and Kotlin reference comparison

The TypeScript `src/deck.ts` (`legal`, `winningIndex`) and `src/engine.ts` (`begin`, `next`, `play`) reproduce much of the Kotlin `GameTrickPlayRule`, `FirstCardInTrickRule` and `TrickResolutionRule` behavior. `src/engine.test.ts` compares permitted options, actors, phases and results with the independent Kotlin replay fixture and includes a direct overtrumping test. The Kotlin `GameTrickPlayRuleTest` covers following suit, beating, trumping and free discards; `TrickResolutionRuleTest` covers the winning card and collection of tricks.

| Case | Current TypeScript and Kotlin reference | Required follow-up |
| --- | --- | --- |
| Follow suit, trump when void, free discard, winning card | Implemented for ordinary trump play | Keep existing replay coverage. |
| Led suit already trumped | TypeScript now permits all cards in the led suit | Keep the direct and replay regression cases. |
| No-trump rank | TypeScript now ranks Ten below the Jack; Kotlin `GameTrickPlayRule` and `TrickResolutionRule` use trump-game ranking for Ten | No-trump offers and trick winners tested independently. Replay seeds 8 and 11 diverge in the next leader after a Ten loses to a King; seed 9 rejects Ten when an Ace can beat the led King. |
| First leader after takeover | TypeScript `begin` uses the original chooser | Track the new declarer and verify their first lead. |
| Announced Seven | `legal` has no commitment-specific restriction | Reserve announced seven as required and evaluate the actual winning card. |
| Last trick and inspection | Trick winner receives ordinary cards; marriage marks are stored separately. TypeScript clears the active trick after collection. | Track completed tricks and their order explicitly enough to inspect exactly the last trick and score commitments. |

The Kotlin trace establishes migration parity; it does not resolve discrepancies with the game rules. Cover each correction with independent rule-based tests before changing the corresponding engine behavior.
