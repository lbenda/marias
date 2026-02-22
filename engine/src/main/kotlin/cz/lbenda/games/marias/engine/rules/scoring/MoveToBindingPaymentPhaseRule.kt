package cz.lbenda.games.marias.engine.rules.scoring

import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.model.MariashPlayState

/**
 * Moves from scoring to binding payment once TRUMP_GAME scoring is fully calculated.
 *
 * For now this transition requires:
 * - trump game points/result calculated
 * - trump seven winner resolved
 */
class MoveToBindingPaymentPhaseRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.Scoring)

    override fun canApply(state: GameState): Boolean {
        val playState = state.customState as? MariashPlayState ?: return false
        if (state.pendingActions.isNotEmpty() || state.allowedActions.isNotEmpty()) return false
        if (playState.bindingVariant != MariashGameAction.BindingVariants.TRUMP_GAME) return false

        return playState.trumpGameResult != null &&
                playState.trumpSevenWinner != null &&
                playState.declarerTeamPoints != null &&
                playState.defenseTeamPoints != null &&
                playState.pointsByPlayer.isNotEmpty()
    }

    override fun apply(state: GameState): GameState =
        state.copy(phase = CommonGamePhase.BindingPayment, awaiting = null)
}
