package cz.lbenda.games.marias.engine.test

import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer

/**
 * Produces a human-readable snapshot of a [GameState] for debugging.
 */
fun GameState.toDebugString(): String = buildString {
    appendLine("GameState(id=${id.value}, version=$version)")
    appendLine("  phase=$phase")
    appendLine("  awaiting=$awaiting")
    appendLine("  pendingActions=${pendingActions.size}: ${pendingActions.map { "${it::class.simpleName}(${it.kind.value})" }}")
    appendLine("  allowedActions=${allowedActions.size}: ${allowedActions.map { "${it::class.simpleName}(${it.kind.value}, player=${it.playerId?.value})" }}")

    val ps = customState as? MariashPlayState
    if (ps != null) {
        appendLine("  binding=${ps.bindingVariant}, doubling=${ps.doublingVariant}")
        appendLine("  trumpSuit=${ps.trumpSuit?.value}, tricks=${ps.tricks}, turnCount=${ps.turnCount}")
        appendLine("  firstCardPlayer=${ps.fristCardInTrickPlayer?.value}")
    }

    players.forEach { p ->
        val mp = p as? MariashPlayer ?: return@forEach
        val hand = cardsInZone(mp.handZone).sortedBy { it.index }
        val trickPile = cardsInZone(mp.trickPileZone)
        appendLine("  ${mp.id.value} (${mp.playerRole}):")
        appendLine("    hand(${hand.size}): ${hand.joinToString { "${it.rankId.value}${it.suitId.value}" }}")
        appendLine("    trickPile(${trickPile.size})")
    }

    if (ps != null) {
        val tableCards = cardsInZone(ps.tableZone)
        val talonCards = cardsInZone(ps.talonZone)
        val trumpCards = cardsInZone(ps.trumpZone)
        appendLine("  table(${tableCards.size}): ${tableCards.joinToString { "${it.rankId.value}${it.suitId.value}" }}")
        appendLine("  talon(${talonCards.size}): ${talonCards.joinToString { "${it.rankId.value}${it.suitId.value}" }}")
        appendLine("  trump(${trumpCards.size}): ${trumpCards.joinToString { "${it.rankId.value}${it.suitId.value}" }}")
    }
}
