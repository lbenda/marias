package cz.lbenda.games.marias.engine.rules.trick

import cz.lbenda.games.engine.actions.CommonGameAction
import cz.lbenda.games.engine.actions.CommonGameActionKinds
import cz.lbenda.games.engine.model.*
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer

/**
 * Handles trick play for Mariáš games while fewer than 3 cards are on the table.
 *
 * Reacts to a pending AtomicMoveCard that moves a card to the table:
 *  - For TRUMP_GAME: detects a marriage (Q+K or K+Q of the same suit) and redirects
 *    the played card to [MariashPlayer.marriageZone] instead of the tableZone.
 *  - Applies the move (card becomes FaceUp on the table or marriageZone).
 *  - Determines next player in order and offers them an AtomicMoveCard to the table
 *    with available cards filtered according to Mariáš rules:
 *      • Must follow trick suit if possible; if able, must overtake, else any lower of that suit
 *      • If no trick suit, must play trump; if able, must overtrump, else any trump
 *      • If neither, can play any card
 *
 * Total trick card count includes both the tableZone and all player marriageZones.
 */
class GameTrickPlayRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.PlayTricks)

    override fun canApply(state: GameState): Boolean {
        val playState = state.customState as? MariashPlayState ?: return false
        if (playState.bindingVariant == null) return false
        val pendingMove = state.pendingActions.firstOrNull() as? CommonGameAction.AtomicMoveCard ?: return false
        if (pendingMove.toZone != playState.tableZone) return false
        return countTrickCards(state) < 3
    }

    override fun apply(state: GameState): GameState {
        val playState = state.customState as MariashPlayState
        val pendingMove = state.pendingActions.first() as CommonGameAction.AtomicMoveCard

        // For TRUMP_GAME: redirect to marriageZone if played card forms a marriage (Q+K same suit)
        val isTrumpGame = playState.bindingVariant == MariashGameAction.BindingVariants.TRUMP_GAME
        val playingPlayer = state.players.first { it.id == pendingMove.playerId } as MariashPlayer
        val targetZone = if (isTrumpGame) {
            val playedCard = state.cards.first { it.id == pendingMove.cardIds.first() }
            if (isMarriage(playedCard, playingPlayer, state.cards)) playingPlayer.marriageZone
            else pendingMove.toZone
        } else {
            pendingMove.toZone
        }

        val updatedCards = state.cards.moveCardsToZone(targetZone, pendingMove.cardIds, CardExposure.FaceUp)

        val updatedState = state.copy(cards = updatedCards)
        val trickCards = allTrickCardsInOrder(updatedState)
        val trickSuit = trickCards.firstOrNull()?.suitId
        val trumpSuit = playState.trumpSuit

        val nextPlayer = state.players.nextPlayer(pendingMove.playerId)
        val nextAllowed = mutableListOf<GameAction>()
        if (trickCards.size < 3) {
            val nextHand = (nextPlayer as MariashPlayer).handZone
            val nextHandCards = updatedCards.filter { it.zone == nextHand }
            val available = filterPlayableCards(nextHandCards, trickCards, trickSuit, trumpSuit)
            nextAllowed += CommonGameAction.AtomicMoveCard(
                id = GameActionInstanceId("play-trick-card-${trickCards.size + 1}"),
                playerId = nextPlayer.id,
                cardIds = emptyList(),
                toZone = pendingMove.toZone,
                availableCardIds = available.map { it.id },
                minCount = 1,
                maxCount = 1
            )
        }

        return state.copy(
            cards = updatedCards,
            pendingActions = emptyList(),
            allowedActions = nextAllowed,
            awaiting = if (nextAllowed.isEmpty()) null else AwaitingForPlayer(nextPlayer.id, CommonGameActionKinds.MoveCard)
        )
    }

    /**
     * Returns true if [card] forms a marriage: it is a Q with the matching K (or K with matching Q)
     * of the same suit still present in the player's hand.
     */
    private fun isMarriage(card: PlayCard, player: MariashPlayer, cards: List<PlayCard>): Boolean {
        val rank = card.rankId.value
        if (rank != "Q" && rank != "K") return false
        val partnerRank = if (rank == "Q") "K" else "Q"
        return cards.any { it.zone == player.handZone && it.suitId == card.suitId && it.rankId.value == partnerRank }
    }

    private fun filterPlayableCards(
        hand: List<PlayCard>,
        table: List<PlayCard>,
        trickSuit: SuitId?,
        trumpSuit: SuitId?,
    ): List<PlayCard> {
        if (hand.isEmpty()) return hand
        val bySuit = hand.groupBy { it.suitId }

        fun maxRankInTable(suit: SuitId?): Int? {
            if (suit == null) return null
            val ranks = table.filter { it.suitId == suit }.map { rankValue(it.rankId) }
            return ranks.maxOrNull()
        }
        val maxTrick = maxRankInTable(trickSuit)
        val maxTrump = maxRankInTable(trumpSuit)

        // 1) Must follow trick suit if present in hand
        if (trickSuit != null && bySuit.containsKey(trickSuit)) {
            val sameSuit = bySuit[trickSuit]!!.sortedBy { rankValue(it.rankId) }
            val higher = if (maxTrick != null) sameSuit.filter { rankValue(it.rankId) > maxTrick } else sameSuit
            return if (higher.isNotEmpty()) higher else sameSuit
        }

        // 2) Otherwise must play trump if present (and trumpSuit exists)
        if (trumpSuit != null && bySuit.containsKey(trumpSuit)) {
            val trumps = bySuit[trumpSuit]!!.sortedBy { rankValue(it.rankId) }
            val higherTrumps = if (maxTrump != null) trumps.filter { rankValue(it.rankId) > maxTrump } else trumps
            return if (higherTrumps.isNotEmpty()) higherTrumps else trumps
        }

        // 3) Otherwise can play any card
        return hand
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
