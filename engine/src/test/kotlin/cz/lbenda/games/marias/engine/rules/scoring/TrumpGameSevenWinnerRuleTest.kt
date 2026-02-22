package cz.lbenda.games.marias.engine.rules.scoring

import cz.lbenda.games.engine.model.*
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.MariashTrumpSevenWinner
import cz.lbenda.games.marias.engine.model.PlayerRole
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TrumpGameSevenWinnerRuleTest {

    private fun player(id: String, role: PlayerRole) = MariashPlayer(PlayerInstanceId(id), role)

    private fun card(id: String, suit: String, rank: String, zone: ZonePath, index: Int) = PlayCard(
        id = CardInstanceId(id),
        deckTypeId = DeckTypeId("french"),
        suitId = SuitId(suit),
        backSuitId = BackSuitId("blue"),
        rankId = RankId(rank),
        zone = zone,
        index = index,
    )

    private fun state(players: List<MariashPlayer>, cards: List<PlayCard>, playState: MariashPlayState) = GameState(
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
    fun assignsSevenToLastTrickWinnerWhenTrumpSevenIsInLastThreeCards() {
        val p1 = player("p1", PlayerRole.DECLARER)
        val p2 = player("p2", PlayerRole.DEFENSE)
        val p3 = player("p3", PlayerRole.DEFENSE)

        val cards = listOf(
            card("x1", "hearts", "A", p1.trickPileZone, 1),
            card("x2", "clubs", "10", p1.trickPileZone, 2),
            card("x3", "spades", "7", p1.trickPileZone, 3), // in last 3
            card("x4", "diamonds", "K", p1.trickPileZone, 4),
        )

        val state = state(
            listOf(p1, p2, p3),
            cards,
            MariashPlayState(
                bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME,
                trumpSuit = SuitId("spades"),
                fristCardInTrickPlayer = p1.id,
            )
        )

        val rule = TrumpGameSevenWinnerRule()
        assertTrue(rule.canApply(state))
        val nextPlayState = rule.apply(state).customState as MariashPlayState

        assertEquals(MariashTrumpSevenWinner.Player(p1.id), nextPlayState.trumpSevenWinner)
    }

    @Test
    fun assignsNobodyWhenTrumpSevenNotInLastThreeCardsOfLastTrickWinner() {
        val p1 = player("p1", PlayerRole.DECLARER)
        val p2 = player("p2", PlayerRole.DEFENSE)
        val p3 = player("p3", PlayerRole.DEFENSE)

        val cards = listOf(
            card("y1", "spades", "7", p1.trickPileZone, 1), // trump 7 exists, but not in last 3
            card("y2", "hearts", "A", p1.trickPileZone, 2),
            card("y3", "clubs", "10", p1.trickPileZone, 3),
            card("y4", "diamonds", "K", p1.trickPileZone, 4),
            card("y5", "hearts", "Q", p1.trickPileZone, 5),
        )

        val state = state(
            listOf(p1, p2, p3),
            cards,
            MariashPlayState(
                bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME,
                trumpSuit = SuitId("spades"),
                fristCardInTrickPlayer = p1.id,
            )
        )

        val nextPlayState = TrumpGameSevenWinnerRule().apply(state).customState as MariashPlayState
        assertEquals(MariashTrumpSevenWinner.Nobody, nextPlayState.trumpSevenWinner)
    }
}
