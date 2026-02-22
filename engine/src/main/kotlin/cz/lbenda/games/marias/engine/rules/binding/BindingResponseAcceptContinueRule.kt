package cz.lbenda.games.marias.engine.rules.binding

import cz.lbenda.games.engine.model.AwaitingForPlayer
import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameActionInstanceId
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.model.nextPlayer
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.action.MariashGameActionKinds
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole

/**
 * Fires when a player responds ACCEPT to a binding choice and the next player in order
 * is not the chooser — binding round continues with a BindingResponse action for that player.
 */
class BindingResponseAcceptContinueRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.Binding)

    override fun canApply(state: GameState): Boolean {
        val action = pendingAccept(state) ?: return false
        return !isNextPlayerChooser(state, action)
    }

    override fun apply(state: GameState): GameState {
        val action = pendingAccept(state)!!
        val nextPlayerId = state.players.nextPlayer(action.playerId).id
        return state.copy(
            pendingActions = emptyList(),
            allowedActions = listOf(
                MariashGameAction.BindingResponse(
                    id = GameActionInstanceId("binding-response"),
                    playerId = nextPlayerId,
                    variant = null,
                )
            ),
            awaiting = AwaitingForPlayer(nextPlayerId, MariashGameActionKinds.BindingResponse)
        )
    }
}

private fun pendingAccept(state: GameState): MariashGameAction.BindingResponse? =
    state.pendingActions
        .filterIsInstance<MariashGameAction.BindingResponse>()
        .firstOrNull { it.variant == MariashGameAction.BindingResponseVariants.ACCEPT }

private fun isNextPlayerChooser(state: GameState, action: MariashGameAction.BindingResponse): Boolean {
    val next = state.players.nextPlayer(action.playerId) as MariashPlayer
    return next.playerRole == PlayerRole.CHOOSER
}
