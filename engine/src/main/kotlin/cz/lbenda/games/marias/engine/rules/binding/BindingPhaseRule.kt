package cz.lbenda.games.marias.engine.rules.binding

import cz.lbenda.games.engine.actions.CommonGameAction
import cz.lbenda.games.engine.actions.CommonGameActionKinds
import cz.lbenda.games.engine.model.AwaitingForPlayer
import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameAction
import cz.lbenda.games.engine.model.GameActionInstanceId
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.action.MariashGameActionKinds
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole

/**
 * Fires at the start of the Binding phase (empty pending + allowed actions).
 *
 * Generates:
 * - A TalonSelection action for the CHOOSER (select 2 hand cards to put in talon).
 * - A trumpBack action so the CHOOSER can draw the trump card from the trump zone into their hand.
 */
class BindingPhaseRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.Binding)

    override fun canApply(state: GameState): Boolean =
        state.pendingActions.isEmpty() && state.allowedActions.isEmpty() && (state.customState as? MariashPlayState)?.doublingVariant == null

    override fun apply(state: GameState): GameState {
        val playState = state.customState as MariashPlayState
        val chooser = state.players.first { (it as MariashPlayer).playerRole == PlayerRole.CHOOSER } as MariashPlayer
        val chooserHand = chooser.handZone

        val allowedActions = mutableListOf<GameAction>();
        val trumpCards = state.cardsInZone(playState.trumpZone)
        if (trumpCards.isNotEmpty())
        {
            allowedActions += CommonGameAction.AtomicMoveCard(
                id = GameActionInstanceId("trumpBack"),
                kind = CommonGameActionKinds.DrawCard,
                playerId = chooser.id,
                cardIds = emptyList(),
                availableCardIds = listOf(trumpCards[0].id),
                toZone = chooserHand,
                minCount = 1,
                maxCount = 1,
            )
        }
        val availableCardIds = state.cards.filter { it.zone == chooserHand }.map { it.id }
        allowedActions += CommonGameAction.AtomicMoveCard(
            id = GameActionInstanceId("talon-selection"),
            kind = MariashGameActionKinds.TalonSelection,
            playerId = chooser.id,
            cardIds = emptyList(),
            toZone = playState.talonZone,
            availableCardIds = availableCardIds,
            minCount = 2,
            maxCount = 2,
        )

        return state.copy(
            allowedActions = allowedActions,
            awaiting = AwaitingForPlayer(chooser.id, MariashGameActionKinds.TalonSelection),
        )
    }
}
