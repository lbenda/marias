package cz.lbenda.games.marias.engine.rules.setup

import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger

class MoveToTurnPreparePhase : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.NotStarted)
    override fun canApply(state: GameState): Boolean = state.cards.isNotEmpty() && state.zones.isNotEmpty() && state.players.size == 3
    override fun apply(state: GameState): GameState = state.copy(phase = CommonGamePhase.PrepareTurn);
}
