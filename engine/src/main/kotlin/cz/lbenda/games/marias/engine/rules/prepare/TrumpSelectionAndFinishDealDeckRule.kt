package cz.lbenda.games.marias.engine.rules.prepare

import cz.lbenda.games.engine.actions.CommonGameAction
import cz.lbenda.games.engine.model.CardExposure
import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.model.reindexed
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.action.MariashGameActionKinds
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole

class TrumpSelectionAndFinishDealDeckRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.PrepareTurn)
    override fun canApply(state: GameState): Boolean = state.pendingActions.any() { it.kind == MariashGameActionKinds.TrumpSelection && it is CommonGameAction.AtomicMoveCard && it.cardIds.isNotEmpty() }
    override fun apply(state: GameState): GameState {
        val playState = state.customState as? MariashPlayState ?: MariashPlayState()
        val chooser = state.players.first { p -> (p as MariashPlayer).playerRole == PlayerRole.CHOOSER } as MariashPlayer
        val chooserHand = chooser.handZone
        val action = state.pendingActions.first { it.kind == MariashGameActionKinds.TrumpSelection } as CommonGameAction.AtomicMoveCard
        val trumpId = action.cardIds[0]
        val cards = state.cards.map { card ->
            if (card.id == trumpId)
            {
                card.copy(zone = playState.trumpZone, cardExposure = CardExposure.RevealedTo(setOf(chooser.id)))
            } else if (card.zone == chooserHand) {
                card.copy(zone = chooserHand, cardExposure = CardExposure.RevealedTo(setOf(chooser.id)))
            }
            else {
                card
            }
        }
        val updatedCards = cards.reindexed()

        return state.copy(
            cards = updatedCards,
            pendingActions = emptyList(),
            allowedActions = emptyList(),
            awaiting = null)
    }
}
