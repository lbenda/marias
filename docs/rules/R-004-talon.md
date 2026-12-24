# R-004 - Talon Rules

- Phase: Game Selection

## Ownership
- The talon belongs to no player and must remain separate
- In legal trump play the talon contains zero-point cards. Misère and Slam use trick counts. For tournament premium points the cards discarded by the actor contribute to the evaluation of their original hand (R-009).

## Discard Restrictions
- **Aces and Tens cannot be discarded** to the talon (major violation)
- Exception: Misère and Slam contracts allow any cards to be discarded
- Announced Seven cannot be discarded to talon

In chosen Mariash the trump seven may be discarded for Game or Hundred, but
the announcing player must hold it to call Seven or Hundred-Seven. The
separately selected trump card counts as part of the chooser's holding.
A seven of another suit can be discarded without restricting this declaration.
See R-006 for the corresponding restriction on defensive announcements and the
auction variant.

In the current three-player chosen-game flow, keeping the selected trump card
reserves a trump game. The discard action offers only cards other than Aces
and Tens. Taking that trump card back, or taking over the talon for a higher
non-trump game, permits any two cards from the actor's hand. The same rank
restriction applies to trump games in the auction variant.

The Kotlin `TalonSelectionDeckRule` moves the selected cards without rank
validation. Several reference replays therefore contain an illegal trump game
discard. TypeScript rejects that action before moving any cards. The comparison
fixture remains independent and those replays are checked up to rejection.

Sources: [ČSM general rules](https://www.talon.cz/pravidla/Obecn%C3%A1_pravidla_mari%C3%A1%C5%A1e.pdf),
[ČSM Mariáš od A do Z, Talon](https://www.csm1986.cz/public/CMS_Materialy/00_Spolecne_pro_vsechny_druhy_mariase/Literatura/Marias_od_A_do_Z.pdf),
[ČSM licitovaný míchaný 2023](https://www.csm1986.cz/public/CMS_Materialy/02_Licitovany_michany/Dokumenty_CSM/Pravidla_licit.marias_Mix_2023_schvalena.pdf).

## Timing
- During game selection, a defender taking the talon to declare a higher game
  may inspect its cards and must discard exactly two cards (R-005)
- Once discarded, the talon is face down. Only a permitted takeover exposes
  those cards to the new holder.
- Once the final game is accepted and bidding starts, the talon may no longer
  be inspected or changed.

Source: [Czech Mariash Association, General Rules, Articles VI(2) and VII(1)](https://www.talon.cz/pravidla/Obecn%C3%A1_pravidla_mari%C3%A1%C5%A1e.pdf).

## Wrong Card Count
- If discovered before play: can be doubled, then warned (violation)
- If discovered after play starts: game violation
