package cz.lbenda.games.marias.engine.rules.prepare

import cz.lbenda.games.engine.actions.CommonGameActionKinds
import cz.lbenda.games.engine.model.AwaitingForPlayer
import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameActionInstanceId
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole

class AddCutTheDeckActionRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.PrepareTurn)
    override fun canApply(state: GameState): Boolean = state.players.any { (it as MariashPlayer).playerRole == PlayerRole.CUTTER } and state.pendingActions.isEmpty() and state.allowedActions.isEmpty()
    override fun apply(state: GameState): GameState {
        val playState = state.customState as? MariashPlayState ?: MariashPlayState()
        val cutterId = state.players.first { p -> (p as MariashPlayer).playerRole == PlayerRole.CUTTER }.id
        return state.copy(allowedActions = listOf(
                MariashGameAction.CutDeck(
                    id = GameActionInstanceId("cutTheDeck"),
                    playerId = cutterId,
                    zone = playState.deckZone,
                    variant = null,
                    availableVariants = MariashGameAction.CutDeckVariants.entries
                )
            ),
            awaiting = AwaitingForPlayer(cutterId, CommonGameActionKinds.ShuffleDeck)
        )
    }
}
