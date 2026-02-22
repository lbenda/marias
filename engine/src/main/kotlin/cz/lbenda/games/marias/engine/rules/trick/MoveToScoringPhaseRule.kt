package cz.lbenda.games.marias.engine.rules.trick

import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer

/**
 * Moves the game from trick play to scoring after all playable trick cards are resolved.
 *
 * End-of-tricks condition:
 * - no pending/allowed actions
 * - no cards in any player's hand
 * - no cards in current trick (table + marriage zones)
 * - 30 cards in players' trick piles
 * - 2 cards remain in talon
 */
class MoveToScoringPhaseRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.PlayTricks)

    override fun canApply(state: GameState): Boolean {
        val playState = state.customState as? MariashPlayState ?: return false
        val players = state.players.filterIsInstance<MariashPlayer>()

        if (state.pendingActions.isNotEmpty() || state.allowedActions.isNotEmpty()) return false
        if (players.any { player -> state.cards.any { it.zone == player.handZone } }) return false
        if (countTrickCards(state) != 0) return false

        val trickPileCards = players.sumOf { player -> state.cardsInZone(player.trickPileZone).size }
        val talonCards = state.cardsInZone(playState.talonZone).size

        return trickPileCards == 30 && talonCards == 2
    }

    override fun apply(state: GameState): GameState =
        state.copy(phase = CommonGamePhase.Scoring, awaiting = null)
}
