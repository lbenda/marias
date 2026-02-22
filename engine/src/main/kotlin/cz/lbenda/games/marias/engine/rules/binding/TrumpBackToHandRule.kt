package cz.lbenda.games.marias.engine.rules.binding

import cz.lbenda.games.engine.actions.CommonGameAction
import cz.lbenda.games.engine.actions.CommonGameActionKinds
import cz.lbenda.games.engine.model.CardExposure
import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.model.moveCardToZone
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger

/**
 * Fires in the Binding phase when the CHOOSER dispatches the trumpBack (DrawCard) action
 * to take the trump card from the trump zone into their hand.
 *
 * Moves the card, then restores the TalonSelection action (excluding the trump card
 * from the selectable set so it cannot be discarded to the talon).
 */
class TrumpBackToHandRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.Binding)

    override fun canApply(state: GameState): Boolean =
        state.pendingActions.any { it.kind == CommonGameActionKinds.DrawCard }

    override fun apply(state: GameState): GameState {
        val action = state.pendingActions
            .first { it.kind == CommonGameActionKinds.DrawCard } as CommonGameAction.AtomicMoveCard

        return state.copy(
            cards = state.cards.moveCardToZone(action.toZone, action.cardIds[0], CardExposure.RevealedTo(setOf(action.playerId))),
            pendingActions = emptyList(),
            allowedActions = emptyList(),
            awaiting = null,
        )
    }
}
