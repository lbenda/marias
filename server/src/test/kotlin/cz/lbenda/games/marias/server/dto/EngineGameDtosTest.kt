package cz.lbenda.games.marias.server.dto

import cz.lbenda.games.engine.actions.CommonGameAction
import cz.lbenda.games.engine.actions.CommonGameActionKinds
import cz.lbenda.games.engine.model.*
import kotlinx.serialization.json.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test

class EngineGameDtosTest {

    @Test
    fun `toDto should include params in EngineActionDto`() {
        val actionId = GameActionInstanceId("test-action")
        val playerId = PlayerInstanceId("p1")
        val toZone = ZonePath("hand")
        val card1 = CardInstanceId("c1")
        val card2 = CardInstanceId("c2")

        val action = CommonGameAction.AtomicMoveCard(
            id = actionId,
            playerId = playerId,
            cardIds = listOf(card1),
            toZone = toZone,
            availableCardIds = listOf(card1, card2),
            minCount = 1,
            maxCount = 2
        )

        val state = GameState(
            id = GameInstanceId("g1"),
            ruleSetId = RuleSetId("r1"),
            allowedActions = listOf(action)
        )

        val response = state.toEngineResponse()
        val actionDto = response.allowedActions.first()

        assertEquals("test-action", actionDto.id)
        assertNotNull(actionDto.params)
        val params = actionDto.params!!
        
        assertEquals(JsonPrimitive(1), params["minCount"])
        assertEquals(JsonPrimitive(2), params["maxCount"])
        assertEquals(JsonPrimitive("hand"), params["toZone"])
        
        val cardIds = params["cardIds"] as JsonArray
        assertEquals(1, cardIds.size)
        assertEquals(JsonPrimitive("c1"), cardIds[0])
        
        val available = params["availableCardIds"] as JsonArray
        assertEquals(2, available.size)
        assertEquals(JsonPrimitive("c1"), available[0])
        assertEquals(JsonPrimitive("c2"), available[1])

        // Verify that duplicated fields are removed from top level
        assertEquals(CommonGameActionKinds.MoveCard.value, actionDto.kind)
        assertEquals(ActionInteraction.ChooseCards.name, actionDto.interaction)
    }
}
