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
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole

class BindingChoiceRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.Binding)

    override fun canApply(state: GameState): Boolean =
        state.pendingActions.any { it.kind == MariashGameActionKinds.Binding }

    override fun apply(state: GameState): GameState {
        val action = state.pendingActions
            .first { it.kind == MariashGameActionKinds.Binding } as MariashGameAction.BindingChoice

        val playState = (state.customState as? MariashPlayState ?: MariashPlayState())
            .copy(bindingVariant = action.variant)

        val chooser = state.players.first { (it as MariashPlayer).playerRole == PlayerRole.CHOOSER }
        val nextPlayerId = state.players.nextPlayer(chooser.id).id

        return state.copy(
            pendingActions = emptyList(),
            customState = playState,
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
