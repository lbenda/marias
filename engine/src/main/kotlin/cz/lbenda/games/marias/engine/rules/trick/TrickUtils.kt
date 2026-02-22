package cz.lbenda.games.marias.engine.rules.trick

import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.model.PlayCard
import cz.lbenda.games.engine.model.Player
import cz.lbenda.games.engine.model.nextPlayer
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer

/**
 * Returns all cards played in the current trick in play order.
 * Includes cards from [MariashPlayState.tableZone] and each player's [MariashPlayer.marriageZone].
 * Play order starts with [MariashPlayState.fristCardInTrickPlayer].
 * A player's marriage zone card appears at its correct position in the sequence;
 * table cards fill the remaining slots in play order.
 */
fun allTrickCardsInOrder(state : GameState): List<PlayCard> {
    val playState = state.customState as MariashPlayState
    val firstPlayerId = playState.fristCardInTrickPlayer ?: return emptyList()
    val tableCards = state.cardsInZone(playState.tableZone).sortedBy { it.index }
    val result = mutableListOf<PlayCard>()
    var player = state.players.find { it.id == firstPlayerId }
    var idx = 0;
    do {
        if (player == null) break
        val marriageCards = state.cardsInZone((player as MariashPlayer).marriageZone)
        if (marriageCards.isNotEmpty())
        {
            result += marriageCards.first()
        }
        else
        {
            if (idx < tableCards.size) {
                result += tableCards[idx]
                idx++;
            }
        }
        player = state.players.nextPlayer(player.id)
    } while (player.id != playState.fristCardInTrickPlayer)

    return result
}

/**
 * Total number of cards played so far in the current trick.
 * Counts cards in [MariashPlayState.tableZone] and all player [MariashPlayer.marriageZone]s.
 */
fun countTrickCards(state : GameState): Int {
    return state.cardsInZone((state.customState as MariashPlayState).tableZone).count() +
            state.players.map { it as MariashPlayer }.sumOf { state.cardsInZone(it.marriageZone).count() }
}

