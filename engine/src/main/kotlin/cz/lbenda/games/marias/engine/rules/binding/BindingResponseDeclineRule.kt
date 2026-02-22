package cz.lbenda.games.marias.engine.rules.binding

import cz.lbenda.games.engine.actions.CommonGameAction
import cz.lbenda.games.engine.model.AwaitingForPlayer
import cz.lbenda.games.engine.model.CardExposure
import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameActionInstanceId
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.model.moveCardToZone
import cz.lbenda.games.engine.model.moveCardsToZone
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.action.MariashGameActionKinds
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole

/**
 * Fires when a player responds DECLINE to a binding choice.
 *
 * - Trump card returns to the CHOOSER's hand (visible only to CHOOSER).
 * - Talon cards move to the declining player's hand (visible only to that player),
 *   so they can select 2 cards to put back in the talon.
 * - A TalonSelection action is generated for the declining player.
 *   After that selection, [TalonSelectionDeckRule] will offer BindingChoice
 *   without the TRUMP_GAME variant.
 */
class BindingResponseDeclineRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.Binding)

    override fun canApply(state: GameState): Boolean =
        state.pendingActions
            .filterIsInstance<MariashGameAction.BindingResponse>()
            .any { it.variant == MariashGameAction.BindingResponseVariants.DECLINE }

    override fun apply(state: GameState): GameState {
        val action = state.pendingActions
            .filterIsInstance<MariashGameAction.BindingResponse>()
            .first { it.variant == MariashGameAction.BindingResponseVariants.DECLINE }

        val decliner = state.players.first { it.id == action.playerId } as MariashPlayer
        val chooser = state.players.first { (it as MariashPlayer).playerRole == PlayerRole.CHOOSER } as MariashPlayer
        var playState = state.customState as? MariashPlayState ?: MariashPlayState()

        var updatedCards = state.cards
        val trumpCard = state.cardsInZone(playState.trumpZone).firstOrNull()

        if (trumpCard != null)
        {
            updatedCards = updatedCards.moveCardToZone(chooser.handZone, trumpCard.id, CardExposure.RevealedTo(setOf(chooser.id)))
        }
        updatedCards = updatedCards.moveCardsToZone(decliner.handZone, state.cardsInZone(playState.talonZone).map { it.id }, CardExposure.RevealedTo(setOf(decliner.id)))

        playState = playState.copy(bindingVariant = null)
        val declinerHandCards = updatedCards.filter { it.zone == decliner.handZone }
        val talonSelectionAction = CommonGameAction.AtomicMoveCard(
            id = GameActionInstanceId("talon-selection"),
            kind = MariashGameActionKinds.TalonSelection,
            playerId = decliner.id,
            cardIds = emptyList(),
            toZone = playState.talonZone,
            availableCardIds = declinerHandCards.map { it.id },
            minCount = 2,
            maxCount = 2,
        )

        return state.copy(
            cards = updatedCards,
            customState = playState,
            pendingActions = emptyList(),
            allowedActions = listOf(talonSelectionAction),
            awaiting = AwaitingForPlayer(decliner.id, MariashGameActionKinds.TalonSelection),
        )
    }
}
