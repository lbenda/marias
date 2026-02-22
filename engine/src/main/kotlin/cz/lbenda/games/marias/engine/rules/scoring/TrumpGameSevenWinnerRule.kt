package cz.lbenda.games.marias.engine.rules.scoring

import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.MariashTrumpSevenWinner

/**
 * Resolves who won the trump seven ("sedma").
 *
 * Condition:
 * - only for TRUMP_GAME
 * - inspect the player who won the last trick (stored in fristCardInTrickPlayer)
 * - if their last 3 cards in trick pile contain trump 7, they won the seven
 * - otherwise nobody won the seven
 */
class TrumpGameSevenWinnerRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.Scoring)

    override fun canApply(state: GameState): Boolean {
        val playState = state.customState as? MariashPlayState ?: return false
        if (state.pendingActions.isNotEmpty() || state.allowedActions.isNotEmpty()) return false
        if (playState.bindingVariant != MariashGameAction.BindingVariants.TRUMP_GAME) return false
        if (playState.trumpSevenWinner != null) return false
        return playState.trumpSuit != null
    }

    override fun apply(state: GameState): GameState {
        val playState = state.customState as MariashPlayState
        val winnerId = playState.fristCardInTrickPlayer
        val trumpSuit = playState.trumpSuit!!

        val trumpSevenWinner = if (winnerId == null) {
            MariashTrumpSevenWinner.Nobody
        } else {
            val player = state.players.filterIsInstance<MariashPlayer>().firstOrNull { it.id == winnerId }
            if (player == null) {
                MariashTrumpSevenWinner.Nobody
            } else {
                val lastThreeCards = state.cardsInZone(player.trickPileZone)
                    .sortedByDescending { it.index }
                    .take(3)
                if (lastThreeCards.any { it.suitId == trumpSuit && it.rankId.value == "7" }) {
                    MariashTrumpSevenWinner.Player(player.id)
                } else {
                    MariashTrumpSevenWinner.Nobody
                }
            }
        }

        return state.copy(
            customState = playState.copy(trumpSevenWinner = trumpSevenWinner),
            pendingActions = emptyList(),
            allowedActions = emptyList(),
            awaiting = null,
        )
    }
}
