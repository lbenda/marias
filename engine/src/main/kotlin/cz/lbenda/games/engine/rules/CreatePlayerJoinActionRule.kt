package cz.lbenda.games.engine.rules

import cz.lbenda.games.engine.actions.CommonGameAction
import cz.lbenda.games.engine.actions.CommonGameActionKinds
import cz.lbenda.games.engine.model.AwaitingForPlayer
import cz.lbenda.games.engine.model.AwaitingNoPlayer
import cz.lbenda.games.engine.model.BasicPlayer
import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameAction
import cz.lbenda.games.engine.model.GameActionInstanceId
import cz.lbenda.games.engine.model.GameState

class CreatePlayerJoinActionRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.WaitForPlayerToJoin)
    override fun canApply(state: GameState): Boolean = state.pendingActions.isEmpty() && state.players.size < state.config.maxPlayers && state.allowedActions.isEmpty()
    override fun apply(state: GameState): GameState {
        val allowedActions = mutableListOf<GameAction>()
        for (i in (state.players.size + 1)..state.config.maxPlayers) {
            allowedActions += CommonGameAction.JoinPlayer(id = GameActionInstanceId("joinPlayer-$i"))
        }
        val awaiting = AwaitingNoPlayer(CommonGameActionKinds.JoinToGame)
        return state.copy(
            allowedActions = allowedActions,
            awaiting = awaiting
        )
    }
}
