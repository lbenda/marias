package cz.lbenda.games.engine.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FrenchPlayCardDecksTest {

    @Test
    fun `cardTypes from 7 returns 32 cards for single back suit`() {
        val cards = FrenchPlayCardDecks.cardTypes(from = 7, singleBackSuit = true)

        assertEquals(32, cards.size)
        assertEquals(32, cards.map { it.shortName }.toSet().size)
        assertEquals(4, cards.map { it.suit }.toSet().size)
        assertEquals(8, cards.map { it.rank }.toSet().size)
        assertEquals(1, cards.map { it.backSuit }.toSet().size)
    }

    @Test
    fun `cardTypes from 6 returns 36 cards for single back suit`() {
        val cards = FrenchPlayCardDecks.cardTypes(from = 6, singleBackSuit = true)

        assertEquals(36, cards.size)
        assertEquals(36, cards.map { it.shortName }.toSet().size)
        assertEquals(4, cards.map { it.suit }.toSet().size)
        assertEquals(9, cards.map { it.rank }.toSet().size)
        assertEquals(1, cards.map { it.backSuit }.toSet().size)
    }

    @Test
    fun `cardTypes standard returns 52 cards for single back suit`() {
        val cards = FrenchPlayCardDecks.cardTypes(from = 1, singleBackSuit = true)

        assertEquals(52, cards.size)
        assertEquals(52, cards.map { it.shortName }.toSet().size)
        assertEquals(4, cards.map { it.suit }.toSet().size)
        assertEquals(13, cards.map { it.rank }.toSet().size)
        assertEquals(1, cards.map { it.backSuit }.toSet().size)
    }

    @Test
    fun `cardTypes can include jokers`() {
        val cards = FrenchPlayCardDecks.cardTypes(from = 7, includeJokers = 2, singleBackSuit = true)

        assertEquals(34, cards.size)
        assertTrue(cards.any { it.rank == FrenchPlayCardDecks.Ranks.JOKER })
    }

    @Test
    fun `cardTypes with multiple back suits doubles deck size`() {
        val cards = FrenchPlayCardDecks.cardTypes(from = 7, singleBackSuit = false)

        assertEquals(64, cards.size)
        assertEquals(2, cards.map { it.backSuit }.toSet().size)
    }
}
