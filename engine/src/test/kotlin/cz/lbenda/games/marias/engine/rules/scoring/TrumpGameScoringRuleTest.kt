package cz.lbenda.games.marias.engine.rules.scoring

import cz.lbenda.games.engine.model.*
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.MariashTrumpGameResult
import cz.lbenda.games.marias.engine.model.PlayerRole
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TrumpGameScoringRuleTest {

    private fun player(id: String, role: PlayerRole) = MariashPlayer(PlayerInstanceId(id), role)

    private fun card(
        id: String,
        suit: String,
        rank: String,
        zone: ZonePath,
        index: Int,
        exposure: CardExposure = CardExposure.FaceDown,
    ) = PlayCard(
        id = CardInstanceId(id),
        deckTypeId = DeckTypeId("french"),
        suitId = SuitId(suit),
        backSuitId = BackSuitId("blue"),
        rankId = RankId(rank),
        zone = zone,
        index = index,
        cardExposure = exposure,
    )

    private fun scoringState(
        players: List<MariashPlayer>,
        cards: List<PlayCard>,
        playState: MariashPlayState,
    ) = GameState(
        id = GameInstanceId("g"),
        ruleSetId = RuleSetId("marias:three-player:v1"),
        config = CommonGameConfig(minPlayers = 3, maxPlayers = 3, deckSize = 32),
        phase = CommonGamePhase.Scoring,
        players = players,
        cards = cards,
        pendingActions = emptyList(),
        allowedActions = emptyList(),
        awaiting = null,
        customState = playState,
    )

    @Test
    fun calculatesTrumpGamePointsAndDeclarerWin() {
        val p1 = player("p1", PlayerRole.DECLARER)
        val p2 = player("p2", PlayerRole.DEFENSE)
        val p3 = player("p3", PlayerRole.DEFENSE)

        val cards = listOf(
            card("c1", "hearts", "A", p1.trickPileZone, 1),
            card("c2", "clubs", "10", p1.trickPileZone, 2),
            card("c3", "spades", "Q", p1.trickPileZone, 3, CardExposure.FaceUp), // trump marriage = 40
            card("c4", "clubs", "A", p2.trickPileZone, 1),
            card("c5", "hearts", "Q", p2.trickPileZone, 2, CardExposure.FaceUp), // non-trump marriage = 20
            card("c6", "diamonds", "10", p3.trickPileZone, 1),
            card("c7", "clubs", "K", p3.trickPileZone, 2, CardExposure.FaceUp), // non-trump marriage = 20
        )

        val state = scoringState(
            players = listOf(p1, p2, p3),
            cards = cards,
            playState = MariashPlayState(
                bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME,
                trumpSuit = SuitId("spades"),
                fristCardInTrickPlayer = p1.id, // last trick winner bonus +10
            )
        )

        val rule = TrumpGameScoringRule()
        assertTrue(rule.canApply(state))

        val nextState = rule.apply(state)
        val nextPlayState = nextState.customState as MariashPlayState

        assertEquals(70, nextPlayState.pointsByPlayer[p1.id]) // 10(A)+10(10)+40(marriage)+10(last)
        assertEquals(30, nextPlayState.pointsByPlayer[p2.id]) // 10(A)+20(marriage)
        assertEquals(30, nextPlayState.pointsByPlayer[p3.id]) // 10(10)+20(marriage)
        assertEquals(70, nextPlayState.declarerTeamPoints)
        assertEquals(60, nextPlayState.defenseTeamPoints)
        assertEquals(MariashTrumpGameResult.DECLARER_WIN, nextPlayState.trumpGameResult)
    }

    @Test
    fun calculatesSplitWhenDefenseEqualsDeclarer() {
        val p1 = player("p1", PlayerRole.DECLARER)
        val p2 = player("p2", PlayerRole.DEFENSE)
        val p3 = player("p3", PlayerRole.DEFENSE)

        val cards = listOf(
            card("d1", "hearts", "A", p1.trickPileZone, 1), // 10
            card("d2", "clubs", "10", p1.trickPileZone, 2), // 10
            card("d3", "diamonds", "Q", p1.trickPileZone, 3, CardExposure.FaceUp), // 20 => 40 total
            card("e1", "spades", "A", p2.trickPileZone, 1), // 10
            card("e2", "hearts", "10", p3.trickPileZone, 1), // 10
            card("e3", "clubs", "K", p3.trickPileZone, 2, CardExposure.FaceUp), // 20 => 40 defense total
        )

        val state = scoringState(
            players = listOf(p1, p2, p3),
            cards = cards,
            playState = MariashPlayState(
                bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME,
                trumpSuit = SuitId("spades"),
                fristCardInTrickPlayer = null,
            )
        )

        val nextPlayState = (TrumpGameScoringRule().apply(state).customState as MariashPlayState)
        assertEquals(40, nextPlayState.declarerTeamPoints)
        assertEquals(40, nextPlayState.defenseTeamPoints)
        assertEquals(MariashTrumpGameResult.SPLIT, nextPlayState.trumpGameResult)
    }

    @Test
    fun calculatesDefenseWinWhenDefenseIsHigher() {
        val p1 = player("p1", PlayerRole.DECLARER)
        val p2 = player("p2", PlayerRole.DEFENSE)
        val p3 = player("p3", PlayerRole.DEFENSE)

        val cards = listOf(
            card("f1", "hearts", "A", p1.trickPileZone, 1), // 10
            card("f2", "clubs", "10", p2.trickPileZone, 1), // 10
            card("f3", "spades", "A", p2.trickPileZone, 2), // 10
            card("f4", "diamonds", "Q", p3.trickPileZone, 1, CardExposure.FaceUp), // 20
        )

        val state = scoringState(
            players = listOf(p1, p2, p3),
            cards = cards,
            playState = MariashPlayState(
                bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME,
                trumpSuit = SuitId("spades"),
            )
        )

        val nextPlayState = (TrumpGameScoringRule().apply(state).customState as MariashPlayState)
        assertEquals(10, nextPlayState.declarerTeamPoints)
        assertEquals(40, nextPlayState.defenseTeamPoints)
        assertEquals(MariashTrumpGameResult.DEFENSE_WIN, nextPlayState.trumpGameResult)
    }
}
