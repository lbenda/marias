package cz.lbenda.games.marias.engine.rules.prepare

import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.model.MariashPlayState

class MoveToBindingPhaseRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.PrepareTurn)
    override fun canApply(state: GameState): Boolean {
        val playState = state.customState as? MariashPlayState ?: MariashPlayState()
        return state.pendingActions.isEmpty() &&
                state.allowedActions.isEmpty() &&
                state.cards.any { it.zone == playState.trumpZone }
    }
    override fun apply(state: GameState): GameState =
        state.copy(phase = CommonGamePhase.Binding, awaiting = null)
}
