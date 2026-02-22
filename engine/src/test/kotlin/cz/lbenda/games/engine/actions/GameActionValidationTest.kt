package cz.lbenda.games.engine.actions

import cz.lbenda.games.engine.model.*
import cz.lbenda.games.marias.engine.action.MariashGameAction
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class GameActionValidationTest {

    private val actionId = GameActionInstanceId("test-action")
    private val playerId = PlayerInstanceId("p1")
    private val toZone = ZonePath("hand")
    private val card1 = CardInstanceId("1")
    private val card2 = CardInstanceId("2")
    private val card3 = CardInstanceId("3")
    private val card4 = CardInstanceId("4")

    @Test
    fun `AtomicMoveCard validation - success`() {
        val action = CommonGameAction.AtomicMoveCard(
            id = actionId,
            playerId = playerId,
            cardIds = listOf(card1, card2),
            toZone = toZone,
            availableCardIds = listOf(card1, card2, card3),
            minCount = 1,
            maxCount = 2
        )
        val result = action.validate()
        assertTrue(result.isValid)
    }

    @Test
    fun `AtomicMoveCard validation - too few cards`() {
        val action = CommonGameAction.AtomicMoveCard(
            id = actionId,
            playerId = playerId,
            cardIds = listOf(card1),
            toZone = toZone,
            minCount = 2,
            maxCount = 3
        )
        val result = action.validate()
        assertFalse(result.isValid)
        assertEquals("tooFewCards", result.code)
        assertEquals(1, result.parameters["count"])
        assertEquals(2, result.parameters["min"])
    }

    @Test
    fun `AtomicMoveCard validation - too many cards`() {
        val action = CommonGameAction.AtomicMoveCard(
            id = actionId,
            playerId = playerId,
            cardIds = listOf(card1, card2, card3),
            toZone = toZone,
            minCount = 1,
            maxCount = 2
        )
        val result = action.validate()
        assertFalse(result.isValid)
        assertEquals("tooManyCards", result.code)
        assertEquals(3, result.parameters["count"])
        assertEquals(2, result.parameters["max"])
    }

    @Test
    fun `AtomicMoveCard validation - duplicate cards`() {
        val action = CommonGameAction.AtomicMoveCard(
            id = actionId,
            playerId = playerId,
            cardIds = listOf(card1, card1),
            toZone = toZone,
            minCount = 1,
            maxCount = 3
        )
        val result = action.validate()
        assertFalse(result.isValid)
        assertEquals("duplicateCards", result.code)
    }

    @Test
    fun `AtomicMoveCard validation - invalid cards`() {
        val action = CommonGameAction.AtomicMoveCard(
            id = actionId,
            playerId = playerId,
            cardIds = listOf(card1, card4),
            toZone = toZone,
            availableCardIds = listOf(card1, card2, card3),
            minCount = 1,
            maxCount = 3
        )
        val result = action.validate()
        assertFalse(result.isValid)
        assertEquals("invalidCards", result.code)
    }

    @Test
    fun `AtomicMoveCard setParam - cardIds list`() {
        var action = CommonGameAction.AtomicMoveCard(
            id = actionId,
            playerId = playerId,
            cardIds = emptyList(),
            toZone = toZone
        )
        action = action.setParam("cardIds", listOf("1", "2")) as CommonGameAction.AtomicMoveCard

        assertEquals(2, action.cardIds.size)
        assertEquals(CardInstanceId("1"), action.cardIds[0])
        assertEquals(CardInstanceId("2"), action.cardIds[1])
    }

    @Test
    fun `AtomicMoveCard setParam - square brackets with mixed types`() {
        var action = CommonGameAction.AtomicMoveCard(
            id = actionId,
            playerId = playerId,
            cardIds = emptyList(),
            toZone = toZone
        )
        action = action.setParam("cardIds[0]", "1") as CommonGameAction.AtomicMoveCard
        action = action.setParam("cardIds[1]", 2) as CommonGameAction.AtomicMoveCard

        assertEquals(2, action.cardIds.size)
        assertEquals(CardInstanceId("1"), action.cardIds[0])
        assertEquals(CardInstanceId("2"), action.cardIds[1])
    }

    @Test
    fun `AtomicMoveCard setParam - dot notation`() {
        var action = CommonGameAction.AtomicMoveCard(
            id = actionId,
            playerId = playerId,
            cardIds = emptyList(),
            toZone = toZone
        )
        action = action.setParam("cardIds.1", "2") as CommonGameAction.AtomicMoveCard
        action = action.setParam("cardIds.0", "1") as CommonGameAction.AtomicMoveCard

        assertEquals(2, action.cardIds.size)
        assertEquals(CardInstanceId("1"), action.cardIds[0])
        assertEquals(CardInstanceId("2"), action.cardIds[1])
    }

    @Test
    fun `AtomicMoveCard getParam and allParams`() {
        val action = CommonGameAction.AtomicMoveCard(
            id = actionId,
            playerId = playerId,
            cardIds = listOf(card1, card2),
            toZone = toZone,
            availableCardIds = listOf(card1, card2, card3),
            minCount = 1,
            maxCount = 2
        )

        assertEquals("1", action.getParam("cardIds[0]"))
        assertEquals("2", action.getParam("cardIds.1"))
        assertEquals(listOf("1", "2"), action.getParam("cardIds"))
        assertEquals("1", action.getParam("availableCardIds[0]"))
        assertEquals("3", action.getParam("availableCardIds.2"))
        assertEquals(listOf("1", "2", "3"), action.getParam("availableCardIds"))
        assertEquals(1, action.getParam("minCount"))
        assertEquals(2, action.getParam("maxCount"))
        assertEquals(toZone.value, action.getParam("toZone"))
        assertNull(action.getParam("unknown"))

        val all = action.allParams()
        assertEquals(1, all["minCount"])
        assertEquals(2, all["maxCount"])
        assertEquals(toZone.value, all["toZone"])
        assertEquals(listOf("1", "2"), all["cardIds"])
        assertEquals(listOf("1", "2", "3"), all["availableCardIds"])
    }

    @Test
    fun `JoinPlayer getParam and allParams`() {
        val action = CommonGameAction.JoinPlayer(
            id = actionId,
            playerId = playerId,
            player = BasicPlayer(playerId)
        )

        assertEquals(playerId.value, action.getParam("playerId"))
        assertNull(action.getParam("unknown"))

        val all = action.allParams()
        assertEquals(playerId.value, all["playerId"])
    }

    @Test
    fun `CutDeck validation and params`() {
        val action = MariashGameAction.CutDeck(
            id = actionId,
            playerId = playerId,
            zone = ZonePath("deck"),
            variant = MariashGameAction.CutDeckVariants.MIDDLE,
            availableVariants = listOf(MariashGameAction.CutDeckVariants.TOP, MariashGameAction.CutDeckVariants.MIDDLE)
        )

        assertTrue(action.validate().isValid)

        val requiredResult = action.copy(variant = null).validate()
        assertFalse(requiredResult.isValid)
        assertEquals("variantRequired", requiredResult.code)

        val invalidAction = action.copy(variant = MariashGameAction.CutDeckVariants.BOTTOM)
        val result = invalidAction.validate()
        assertFalse(result.isValid)
        assertEquals("invalidVariant", result.code)

        val setAction = action.setParam("variant", "TOP") as MariashGameAction.CutDeck
        assertEquals(MariashGameAction.CutDeckVariants.TOP, setAction.variant)

        val setNullAction = action.setParam("variant", null) as MariashGameAction.CutDeck
        assertNull(setNullAction.variant)

        assertEquals("deck", action.getParam("zone"))
        assertEquals("MIDDLE", action.getParam("variant"))
        assertEquals(listOf("TOP", "MIDDLE"), action.getParam("availableVariants"))

        val all = action.allParams()
        assertEquals("deck", all["zone"])
        assertEquals("MIDDLE", all["variant"])
        assertEquals(listOf("TOP", "MIDDLE"), all["availableVariants"])
    }
}
