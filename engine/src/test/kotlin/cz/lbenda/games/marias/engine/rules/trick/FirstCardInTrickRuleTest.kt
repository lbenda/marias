package cz.lbenda.games.marias.engine.rules.trick

import cz.lbenda.games.engine.actions.CommonGameAction
import cz.lbenda.games.engine.actions.CommonGameActionKinds
import cz.lbenda.games.engine.model.*
import cz.lbenda.games.engine.rules.RuleEngine
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FirstCardInTrickRuleTest {

    @Test
    fun testFirstCardInTrickRule() {
        val rule = FirstCardInTrickRule()
        val p1 = PlayerInstanceId("p1")
        val p2 = PlayerInstanceId("p2")
        val p3 = PlayerInstanceId("p3")

        val players = listOf(
            MariashPlayer(p1, PlayerRole.CHOOSER),
            MariashPlayer(p2, PlayerRole.DEFENSE),
            MariashPlayer(p3, PlayerRole.DEFENSE)
        )

        val handPath = ZonePath("p1/hand")
        val cards = listOf(
            PlayCard(CardInstanceId("c1"), DeckTypeId("d"), SuitId("S"), BackSuitId("B"), RankId("7"), handPath),
            PlayCard(CardInstanceId("c2"), DeckTypeId("d"), SuitId("H"), BackSuitId("B"), RankId("8"), handPath)
        )

        val state = GameState(
            id = GameInstanceId("g1"),
            ruleSetId = RuleSetId("marias"),
            phase = CommonGamePhase.PlayTricks,
            players = players,
            cards = cards,
            customState = MariashPlayState(tricks = 1)
        )

        assertTrue(rule.canApply(state))
        val nextState = rule.apply(state)

        assertEquals(1, nextState.allowedActions.size)
        val action = nextState.allowedActions.first() as CommonGameAction.AtomicMoveCard
        assertEquals(p1, action.playerId)
        assertEquals(ZonePath("table"), action.toZone)
        assertEquals(2, action.availableCardIds.size)
        assertEquals(1, action.minCount)
        assertEquals(1, action.maxCount)
        assertEquals(CommonGameActionKinds.MoveCard, (nextState.awaiting as AwaitingForPlayer).prompt)
    }

    @Test
    fun testSubsequentTrick() {
        val rule = FirstCardInTrickRule()
        val p1 = PlayerInstanceId("p1")
        val p2 = PlayerInstanceId("p2")
        val p3 = PlayerInstanceId("p3")

        val players = listOf(
            MariashPlayer(p1, PlayerRole.CHOOSER),
            MariashPlayer(p2, PlayerRole.DEFENSE),
            MariashPlayer(p3, PlayerRole.DEFENSE)
        )

        val handPath = ZonePath("p2/hand")
        val cards = listOf(
            PlayCard(CardInstanceId("c1"), DeckTypeId("d"), SuitId("S"), BackSuitId("B"), RankId("7"), handPath)
        )

        val state = GameState(
            id = GameInstanceId("g1"),
            ruleSetId = RuleSetId("marias"),
            phase = CommonGamePhase.PlayTricks,
            players = players,
            cards = cards,
            customState = MariashPlayState(tricks = 2, fristCardInTrickPlayer = p2)
        )

        assertTrue(rule.canApply(state))
        val nextState = rule.apply(state)

        assertEquals(1, nextState.allowedActions.size)
        val action = nextState.allowedActions.first() as CommonGameAction.AtomicMoveCard
        assertEquals(p2, action.playerId)
        assertEquals(ZonePath("table"), action.toZone)
        assertEquals(1, action.availableCardIds.size)
        assertEquals(p2, (nextState.awaiting as AwaitingForPlayer).playerId)
    }
}
