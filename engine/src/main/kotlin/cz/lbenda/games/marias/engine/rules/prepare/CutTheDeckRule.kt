package cz.lbenda.games.marias.engine.rules.prepare

import cz.lbenda.games.engine.actions.CommonGameActionKinds
import cz.lbenda.games.engine.model.AwaitingForPlayer
import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole
import kotlin.random.Random

class CutTheDeckRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.PrepareTurn)

    override fun canApply(state: GameState): Boolean {
        val first = state.pendingActions.firstOrNull() ?: return false
        if (first.kind != CommonGameActionKinds.ShuffleDeck) return false
        return first is MariashGameAction.CutDeck
    }

    override fun apply(state: GameState): GameState {
        val dealerId = state.players.first { p -> (p as MariashPlayer).playerRole == PlayerRole.DEALER }.id
        val action = state.pendingActions.firstOrNull() as? MariashGameAction.CutDeck ?: return state

        val cardCount = state.cards.size
        val deckZone = state.cards.firstOrNull { it.id == state.cards.first().id }?.zone ?: action.zone
        val deckCards = state.cards.filter { it.zone == deckZone }.sortedBy { it.index }
        val otherCards = state.cards.filter { it.zone != deckZone }
        val deckSize = deckCards.size

        // Determine cut position with small jitter, then clamp to valid range 1..(N-1)
        val jittered = action.variant!!.from + (0..5).random(Random(state.gameSeed))
        val halving = jittered.coerceIn(1, (deckSize - 1).coerceAtLeast(1))

        val rotatedDeck = deckCards.map { c ->
            if (c.index >= halving) c.copy(index = c.index - halving + 1)
            else c.copy(index = c.index + (deckSize - halving) + 1)
        }

        return state.copy(
            cards = (otherCards + rotatedDeck).sortedBy { it.index },
            players = state.players.map { p -> if ((p as MariashPlayer).playerRole == PlayerRole.CUTTER) p.copy(playerRole = PlayerRole.DEFENSE) else p },
            allowedActions = emptyList(),
            pendingActions = state.pendingActions.drop(1),
            awaiting = AwaitingForPlayer(dealerId, CommonGameActionKinds.DealingCard)
        )
    }
}
