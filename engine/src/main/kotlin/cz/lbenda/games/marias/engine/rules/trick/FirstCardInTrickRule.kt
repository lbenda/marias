package cz.lbenda.games.marias.engine.rules.trick

import cz.lbenda.games.engine.actions.CommonGameAction
import cz.lbenda.games.engine.actions.CommonGameActionKinds
import cz.lbenda.games.engine.model.AwaitingForPlayer
import cz.lbenda.games.engine.model.CardExposure
import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameActionInstanceId
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole

class FirstCardInTrickRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.PlayTricks)
    override fun canApply(state: GameState): Boolean = state.allowedActions.isEmpty() &&
            state.pendingActions.isEmpty() &&
            countTrickCards(state) == 0 &&
            (state.customState as MariashPlayState).tricks < 10
    override fun apply(state: GameState): GameState {
        val playState = state.customState as MariashPlayState
        val playerId = playState.fristCardInTrickPlayer ?: state.players.first {
            val role = (it as MariashPlayer).playerRole
            role == PlayerRole.DECLARER || role == PlayerRole.CHOOSER
        }.id
        val handPath = (state.players.first { it.id == playerId } as MariashPlayer).handZone
        return state.copy(
            allowedActions = listOf(CommonGameAction.AtomicMoveCard(
                id = GameActionInstanceId("play-trick-card"),
                playerId = playerId,
                cardIds = emptyList(),
                toZone = playState.tableZone,
                availableCardIds = state.cards.filter { it.zone == handPath }.map { it.id },
                exposure = CardExposure.FaceUp,
                minCount = 1,
                maxCount = 1
            )),
            awaiting = AwaitingForPlayer(playerId, CommonGameActionKinds.MoveCard),
            customState = playState.copy(
                fristCardInTrickPlayer = playerId,
                tricks = playState.tricks + 1
            )
        )
    }
}
