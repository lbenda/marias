package cz.lbenda.games.marias.server.service

import cz.lbenda.games.engine.actions.CommonGameAction
import cz.lbenda.games.engine.model.*
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.server.dto.EngineActionRequest
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import java.lang.reflect.Method

class EngineGameServiceResolveActionTest {

    @Test
    fun `resolveAction should apply cardIds from request using setParam`() {
        val service = EngineGameService()
        val actionId = GameActionInstanceId("test-action")
        val playerId = PlayerInstanceId("p1")
        val toZone = ZonePath("hand")
        
        val baseAction = CommonGameAction.AtomicMoveCard(
            id = actionId,
            playerId = playerId,
            cardIds = emptyList(),
            toZone = toZone
        )

        val state = GameState(
            id = GameInstanceId("g1"),
            ruleSetId = RuleSetId("r1"),
            allowedActions = listOf(baseAction)
        )

        val req = EngineActionRequest(
            actionId = "test-action",
            params = mapOf("cardIds" to JsonArray(listOf(JsonPrimitive("card1"), JsonPrimitive("card2"))))
        )

        // Using reflection to call private resolveAction
        val method: Method = EngineGameService::class.java.getDeclaredMethod("resolveAction", GameState::class.java, String::class.java, EngineActionRequest::class.java)
        method.isAccessible = true
        val resolvedAction = method.invoke(service, state, "p1", req) as? CommonGameAction.AtomicMoveCard

        assertNotNull(resolvedAction)
        assertEquals(2, resolvedAction!!.cardIds.size)
        assertEquals(CardInstanceId("card1"), resolvedAction.cardIds[0])
        assertEquals(CardInstanceId("card2"), resolvedAction.cardIds[1])
    }

    @Test
    fun `resolveAction should apply variant from request using setParam`() {
        val service = EngineGameService()
        val actionId = GameActionInstanceId("cut")
        val playerId = PlayerInstanceId("p1")
        
        val baseAction = MariashGameAction.CutDeck(
            id = actionId,
            playerId = playerId,
            zone = ZonePath("deck"),
            variant = MariashGameAction.CutDeckVariants.MIDDLE,
            availableVariants = MariashGameAction.CutDeckVariants.entries
        )

        val state = GameState(
            id = GameInstanceId("g1"),
            ruleSetId = RuleSetId("r1"),
            allowedActions = listOf(baseAction)
        )

        val req = EngineActionRequest(
            actionId = "cut",
            params = mapOf("variant" to JsonPrimitive("TOP"))
        )

        // Using reflection to call private resolveAction
        val method: Method = EngineGameService::class.java.getDeclaredMethod("resolveAction", GameState::class.java, String::class.java, EngineActionRequest::class.java)
        method.isAccessible = true
        val resolvedAction = method.invoke(service, state, "p1", req) as? MariashGameAction.CutDeck

        assertNotNull(resolvedAction)
        assertEquals(MariashGameAction.CutDeckVariants.TOP, resolvedAction!!.variant)
    }

    @Test
    fun `resolveAction should resolve by kind if actionId is missing`() {
        val service = EngineGameService()
        val playerId = PlayerInstanceId("p1")
        
        val baseAction = MariashGameAction.BindingChoice(
            id = GameActionInstanceId("binding"),
            playerId = playerId,
            variant = MariashGameAction.BindingVariants.TRUMP_GAME,
            availableVariants = MariashGameAction.BindingVariants.entries
        )

        val state = GameState(
            id = GameInstanceId("g1"),
            ruleSetId = RuleSetId("r1"),
            allowedActions = listOf(baseAction)
        )

        val req = EngineActionRequest(
            kind = "mariash:binding",
            params = mapOf("variant" to JsonPrimitive("SLAM"))
        )

        // Using reflection to call private resolveAction
        val method: Method = EngineGameService::class.java.getDeclaredMethod("resolveAction", GameState::class.java, String::class.java, EngineActionRequest::class.java)
        method.isAccessible = true
        val resolvedAction = method.invoke(service, state, "p1", req) as? MariashGameAction.BindingChoice

        assertNotNull(resolvedAction)
        assertEquals(MariashGameAction.BindingVariants.SLAM, resolvedAction!!.variant)
    }
}
