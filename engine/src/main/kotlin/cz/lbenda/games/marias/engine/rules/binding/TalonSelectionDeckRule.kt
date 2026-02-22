package cz.lbenda.games.marias.engine.rules.binding

import cz.lbenda.games.engine.actions.CommonGameAction
import cz.lbenda.games.engine.model.AwaitingForPlayer
import cz.lbenda.games.engine.model.CardExposure
import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameActionInstanceId
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.model.reindexed
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.action.MariashGameActionKinds
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer

/**
 * Fires in the Binding phase when a TalonSelection action is pending.
 *
 * Moves the selected cards from the actor's hand to the talon zone, then generates
 * a BindingChoice for that actor:
 * - If no binding variant has been chosen yet (first talon selection): all variants.
 * - If a variant was already chosen and then declined: all variants except TRUMP_GAME.
 */
class TalonSelectionDeckRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.Binding)

    override fun canApply(state: GameState): Boolean =
        state.pendingActions.any { it.kind == MariashGameActionKinds.TalonSelection }

    override fun apply(state: GameState): GameState {
        val action = state.pendingActions
            .first { it.kind == MariashGameActionKinds.TalonSelection } as CommonGameAction.AtomicMoveCard

        val actorId = action.playerId
        val playState = state.customState as? MariashPlayState ?: MariashPlayState()
        val actorHand = (state.players.first { it.id == actorId } as MariashPlayer).handZone

        val movedCardIds = state.pendingActions
            .filter { it.kind == MariashGameActionKinds.TalonSelection }
            .flatMap { (it as CommonGameAction.AtomicMoveCard).cardIds }
            .toSet()

        val cards = state.cards.map { card ->
            when {
                card.id in movedCardIds ->
                    card.copy(zone = playState.talonZone, cardExposure = CardExposure.RevealedTo(setOf(actorId)))
                card.zone == actorHand ->
                    card.copy(cardExposure = CardExposure.RevealedTo(setOf(actorId)))
                else -> card
            }
        }

        val availableVariants = if (state.cardsInZone(playState.trumpZone).isNotEmpty()) {
            listOf(MariashGameAction.BindingVariants.TRUMP_GAME)
        } else {
            MariashGameAction.BindingVariants.entries.filter { it != MariashGameAction.BindingVariants.TRUMP_GAME }
        }
        val bindingChoice = MariashGameAction.BindingChoice(
            id = GameActionInstanceId("binding"),
            playerId = actorId,
            variant = if (availableVariants.size == 1) availableVariants[0] else null,
            availableVariants = availableVariants,
        )

        return state.copy(
            cards = cards.reindexed(),
            pendingActions = if (bindingChoice.variant == null) emptyList() else listOf(bindingChoice),
            allowedActions = if (bindingChoice.variant == null) listOf(bindingChoice) else emptyList(),
            awaiting = AwaitingForPlayer(actorId, MariashGameActionKinds.Binding),
        )
    }
}
