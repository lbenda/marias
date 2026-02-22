package cz.lbenda.games.marias.engine.rules.trick

import cz.lbenda.games.engine.model.*
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer

/**
 * Resolves the trick when 3 cards have been played (tableZone + all marriageZones) and no
 * pending or allowed actions exist.
 *
 * Determines the winner, then moves all trick cards to the winner's trickPile:
 *  - Table zone cards → FaceDown (regular play)
 *  - Marriage zone cards → FaceUp (marriage announcement)
 */
class TrickResolutionRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.PlayTricks)
    override fun canApply(state: GameState): Boolean = countTrickCards(state) == 3 && state.pendingActions.isEmpty() && state.allowedActions.isEmpty()
    override fun apply(state: GameState): GameState {
        val playState = state.customState as MariashPlayState
        val players = state.players
        val trickCards = allTrickCardsInOrder(state)

        val trickSuit = trickCards.first().suitId
        val trumpSuit = playState.trumpSuit

        // Determine winner
        var winningCard = trickCards.first()
        for (card in trickCards.drop(1)) {
            if (isBetter(card, winningCard, trickSuit, trumpSuit)) {
                winningCard = card
            }
        }

        val winningCardIdx = trickCards.indexOf(winningCard)
        val firstPlayerId = playState.fristCardInTrickPlayer!!
        val firstPlayerIdx = players.indexOfFirst { it.id == firstPlayerId }
        val winner = players[(firstPlayerIdx + winningCardIdx) % players.size] as MariashPlayer

        // Table cards → winner's trickPile FaceDown; marriage cards → FaceUp
        val tableCardIds = state.cards.filter { it.zone == playState.tableZone }.map { it.id }
        val marriageCardIds = players.filterIsInstance<MariashPlayer>()
            .flatMap { player -> state.cards.filter { it.zone == player.marriageZone }.map { it.id } }

        val updatedCards = state.cards
            .moveCardsToZone(winner.trickPileZone, tableCardIds, CardExposure.FaceDown)
            .moveCardsToZone(winner.trickPileZone, marriageCardIds, CardExposure.FaceUp)
            .reindexed()

        val updatedPlayState = playState.copy(
            fristCardInTrickPlayer = winner.id,
            tricks = playState.tricks + 1
        )

        return state.copy(
            cards = updatedCards,
            customState = updatedPlayState,
            pendingActions = emptyList(),
            allowedActions = emptyList(),
            awaiting = null
        )
    }

    private fun isBetter(card: PlayCard, currentBest: PlayCard, trickSuit: SuitId, trumpSuit: SuitId?): Boolean {
        if (trumpSuit != null) {
            if (card.suitId == trumpSuit && currentBest.suitId != trumpSuit) return true
            if (card.suitId != trumpSuit && currentBest.suitId == trumpSuit) return false
            if (card.suitId == trumpSuit && currentBest.suitId == trumpSuit) {
                return rankValue(card.rankId) > rankValue(currentBest.rankId)
            }
        }

        if (card.suitId == trickSuit && currentBest.suitId == trickSuit) {
            return rankValue(card.rankId) > rankValue(currentBest.rankId)
        }

        // If card is not trick suit and not trump (already handled), it can't beat trick suit
        return false
    }

    private fun rankValue(rankId: RankId): Int {
        return when (rankId.value) {
            "7" -> 1
            "8" -> 2
            "9" -> 3
            "J" -> 4
            "Q" -> 5
            "K" -> 6
            "10" -> 7
            "A" -> 8
            else -> 0
        }
    }
}
