package cz.lbenda.games.marias.engine.rules.trick

import cz.lbenda.games.engine.model.*
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MoveToScoringPhaseRuleTest {

    private fun player(id: String, role: PlayerRole) = MariashPlayer(PlayerInstanceId(id), role)

    private fun card(id: String, zone: ZonePath, index: Int) = PlayCard(
        id = CardInstanceId(id),
        deckTypeId = DeckTypeId("french"),
        suitId = SuitId("hearts"),
        backSuitId = BackSuitId("blue"),
        rankId = RankId("7"),
        zone = zone,
        index = index,
    )

    private fun trickPhaseState(cards: List<PlayCard>, playState: MariashPlayState, players: List<MariashPlayer>) = GameState(
        id = GameInstanceId("g"),
        ruleSetId = RuleSetId("marias:three-player:v1"),
        config = CommonGameConfig(minPlayers = 3, maxPlayers = 3, deckSize = 32),
        phase = CommonGamePhase.PlayTricks,
        players = players,
        cards = cards,
        pendingActions = emptyList(),
        allowedActions = emptyList(),
        awaiting = null,
        customState = playState,
    )

    @Test
    fun movesToScoringWhenAllTricksAreResolved() {
        val p1 = player("p1", PlayerRole.CHOOSER)
        val p2 = player("p2", PlayerRole.DEFENSE)
        val p3 = player("p3", PlayerRole.DEALER)
        val playState = MariashPlayState()

        val cards = buildList {
            repeat(10) { add(card("p1t$it", p1.trickPileZone, it + 1)) }
            repeat(10) { add(card("p2t$it", p2.trickPileZone, it + 1)) }
            repeat(10) { add(card("p3t$it", p3.trickPileZone, it + 1)) }
            add(card("talon1", playState.talonZone, 1))
            add(card("talon2", playState.talonZone, 2))
        }

        val state = trickPhaseState(cards, playState, listOf(p1, p2, p3))
        val rule = MoveToScoringPhaseRule()

        assertTrue(rule.canApply(state))
        assertEquals(CommonGamePhase.Scoring, rule.apply(state).phase)
    }

    @Test
    fun doesNotMoveToScoringWhenCardStillOnTable() {
        val p1 = player("p1", PlayerRole.CHOOSER)
        val p2 = player("p2", PlayerRole.DEFENSE)
        val p3 = player("p3", PlayerRole.DEALER)
        val playState = MariashPlayState()

        val cards = buildList {
            repeat(10) { add(card("p1t$it", p1.trickPileZone, it + 1)) }
            repeat(10) { add(card("p2t$it", p2.trickPileZone, it + 1)) }
            repeat(9) { add(card("p3t$it", p3.trickPileZone, it + 1)) }
            add(card("table1", playState.tableZone, 1))
            add(card("talon1", playState.talonZone, 1))
            add(card("talon2", playState.talonZone, 2))
        }

        val state = trickPhaseState(cards, playState, listOf(p1, p2, p3))
        assertFalse(MoveToScoringPhaseRule().canApply(state))
    }
}
