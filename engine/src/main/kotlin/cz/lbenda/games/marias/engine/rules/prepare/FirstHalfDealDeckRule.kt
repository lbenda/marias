package cz.lbenda.games.marias.engine.rules.prepare

import cz.lbenda.games.engine.actions.CommonGameAction
import cz.lbenda.games.engine.actions.CommonGameActionKinds
import cz.lbenda.games.engine.model.AwaitingForPlayer
import cz.lbenda.games.engine.model.CardExposure
import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameActionInstanceId
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.model.moveCardToZone
import cz.lbenda.games.engine.model.nextPlayer
import cz.lbenda.games.engine.model.reindexed
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.action.MariashGameActionKinds
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole

class FirstHalfDealDeckRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.PrepareTurn)
    override fun canApply(state: GameState): Boolean {
        val playState = state.customState as? MariashPlayState ?: MariashPlayState()
        return state.awaiting?.prompt == CommonGameActionKinds.DealingCard && state.cards.filter { it.zone == playState.deckZone }.size == 32
    }
    override fun apply(state: GameState): GameState {
        val playState = state.customState as? MariashPlayState ?: MariashPlayState()
        val chooser = state.players.first { p -> (p as MariashPlayer).playerRole == PlayerRole.CHOOSER } as MariashPlayer
        val defense = state.players.first { p -> (p as MariashPlayer).playerRole == PlayerRole.DEFENSE } as MariashPlayer
        val dealer = state.players.first { p -> (p as MariashPlayer).playerRole == PlayerRole.DEALER } as MariashPlayer

        val deckCards = state.cards.filter { it.zone == playState.deckZone }.sortedBy { it.index }
        val otherCards = state.cards.filter { it.zone != playState.deckZone }

        val dealtCards = deckCards.mapIndexed { index, card ->
            val (playerId, exposure) = when {
                index <= 6 -> chooser.id to CardExposure.RevealedTo(setOf(chooser.id)) // 0..6 = 7 cards
                index <= 11 -> defense.id to CardExposure.RevealedTo(setOf(defense.id)) // 7..11 = 5 cards
                index <= 16 -> dealer.id to CardExposure.RevealedTo(setOf(dealer.id)) // 12..16 = 5 cards
                index <= 21 -> chooser.id to CardExposure.FaceDown // 17..21 = 5 cards
                index <= 26 -> defense.id to CardExposure.RevealedTo(setOf(defense.id)) // 22..26 = 5 cards
                else -> dealer.id to CardExposure.RevealedTo(setOf(dealer.id)) // 27..31 = 5 cards
            }

            val handPath = when (playerId) {
                chooser.id -> chooser.handZone
                defense.id -> defense.handZone
                else -> dealer.handZone
            }
            card.copy(zone = handPath, cardExposure = exposure)
        }

        val cards = (otherCards + dealtCards).reindexed()
        val allowedCards = cards.filter { it.zone == chooser.handZone && it.cardExposure != CardExposure.FaceDown }.map { it.id }

        return state.copy(
            cards = cards,
            allowedActions = listOf(
                CommonGameAction.AtomicMoveCard(
                    GameActionInstanceId("trump-selection"),
                    kind = MariashGameActionKinds.TrumpSelection,
                    playerId = chooser.id,
                    cardIds = emptyList(),
                    toZone = playState.trumpZone,
                    availableCardIds = allowedCards,
                    minCount = 1,
                    maxCount = 1
                )
            ),
            awaiting = AwaitingForPlayer(chooser.id, MariashGameActionKinds.TrumpSelection)
        )
    }
}
