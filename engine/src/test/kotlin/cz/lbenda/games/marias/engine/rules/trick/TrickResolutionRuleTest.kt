package cz.lbenda.games.marias.engine.rules.trick

import cz.lbenda.games.engine.model.*
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TrickResolutionRuleTest {

    private fun card(id: String, suit: String, rank: String, zone: ZonePath, index: Int) =
        PlayCard(
            id = CardInstanceId(id),
            deckTypeId = DeckTypeId("french"),
            suitId = SuitId(suit),
            backSuitId = BackSuitId("blue"),
            rankId = RankId(rank),
            zone = zone,
            index = index,
        )

    private fun player(id: String, role: PlayerRole) = MariashPlayer(PlayerInstanceId(id), role)

    private fun baseState(
        cards: List<PlayCard>,
        custom: MariashPlayState
    ) = GameState(
        id = GameInstanceId("g"),
        ruleSetId = RuleSetId("marias:three-player:v1"),
        config = CommonGameConfig(minPlayers = 3, maxPlayers = 3, deckSize = 32),
        phase = CommonGamePhase.PlayTricks,
        players = listOf(
            player("p1", PlayerRole.CHOOSER),
            player("p2", PlayerRole.DEFENSE),
            player("p3", PlayerRole.DEALER)
        ),
        cards = cards,
        pendingActions = emptyList(),
        allowedActions = emptyList(),
        awaiting = null,
        customState = custom,
    )

    @Test
    fun trickWonByTrickSuitNoTrumpOnTable() {
        val table = ZonePath("table")
        val p1 = PlayerInstanceId("p1")
        
        // p1 (CHOOSER) played Hearts 9 (index 1)
        // p2 played Hearts 7 (index 2)
        // p3 played Hearts K (index 3)
        // Hearts 9 wins because K is rank 6 and 9 is rank 3? NO, rankValue: 7:1, 8:2, 9:3, J:4, Q:5, K:6, 10:7, A:8.
        // So K (6) > 9 (3) > 7 (1). K wins.
        
        val c1 = card("c1", "hearts", "9", table, 1)
        val c2 = card("c2", "hearts", "7", table, 2)
        val c3 = card("c3", "hearts", "K", table, 3)
        
        val state = baseState(
            cards = listOf(c1, c2, c3),
            custom = MariashPlayState(
                bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME,
                trumpSuit = SuitId("spades"),
                fristCardInTrickPlayer = p1,
                tricks = 1
            )
        )
        
        val rule = TrickResolutionRule()
        assertTrue(rule.canApply(state))
        val nextState = rule.apply(state)
        
        val playState = nextState.customState as MariashPlayState
        assertEquals(1, playState.tricks)
        // Winner is p3 (firstPlayerIdx=0 (p1), winningCardIdx=2 (c3) -> (0+2)%3 = 2 -> p3)
        assertEquals(PlayerInstanceId("p3"), playState.fristCardInTrickPlayer)
        
        val p3TrickPile = ZonePath("p3/trickPile")
        assertTrue(nextState.cards.all { it.zone == p3TrickPile })
        assertEquals(3, nextState.cards.size)
    }

    @Test
    fun trickWonByTrumpSuit() {
        val table = ZonePath("table")
        val p1 = PlayerInstanceId("p1")
        
        // p1 played Hearts A (index 1)
        // p2 played Hearts 7 (index 2)
        // p3 played Spades 7 (index 3) - Spades is trump
        
        val c1 = card("c1", "hearts", "A", table, 1)
        val c2 = card("c2", "hearts", "7", table, 2)
        val c3 = card("c3", "spades", "7", table, 3)
        
        val state = baseState(
            cards = listOf(c1, c2, c3),
            custom = MariashPlayState(
                bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME,
                trumpSuit = SuitId("spades"),
                fristCardInTrickPlayer = p1,
                tricks = 1
            )
        )
        
        val rule = TrickResolutionRule()
        val nextState = rule.apply(state)
        
        val playState = nextState.customState as MariashPlayState
        assertEquals(PlayerInstanceId("p3"), playState.fristCardInTrickPlayer)
        val p3TrickPile = ZonePath("p3/trickPile")
        assertTrue(nextState.cards.all { it.zone == p3TrickPile })
    }

    @Test
    fun trickWonByOvertrumping() {
        val table = ZonePath("table")
        val p1 = PlayerInstanceId("p1")
        
        // p1 played Hearts 7 (index 1)
        // p2 played Spades 7 (index 2) - Trump
        // p3 played Spades 8 (index 3) - Overtrump
        
        val c1 = card("c1", "hearts", "7", table, 1)
        val c2 = card("c2", "spades", "7", table, 2)
        val c3 = card("c3", "spades", "8", table, 3)
        
        val state = baseState(
            cards = listOf(c1, c2, c3),
            custom = MariashPlayState(
                bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME,
                trumpSuit = SuitId("spades"),
                fristCardInTrickPlayer = p1,
                tricks = 1
            )
        )
        
        val rule = TrickResolutionRule()
        val nextState = rule.apply(state)
        
        val playState = nextState.customState as MariashPlayState
        assertEquals(PlayerInstanceId("p3"), playState.fristCardInTrickPlayer)
    }

    @Test
    fun nonTrumpGameHighestOfTrickSuitWins() {
        val table = ZonePath("table")
        val p1 = PlayerInstanceId("p1")
        
        // p1 played Hearts 9 (index 1)
        // p2 played Spades A (index 2) - Higher rank but NOT trick suit
        // p3 played Hearts 10 (index 3) - Higher rank in trick suit
        
        val c1 = card("c1", "hearts", "9", table, 1)
        val c2 = card("c2", "spades", "A", table, 2)
        val c3 = card("c3", "hearts", "10", table, 3)
        
        val state = baseState(
            cards = listOf(c1, c2, c3),
            custom = MariashPlayState(
                bindingVariant = MariashGameAction.BindingVariants.SLAM,
                trumpSuit = null,
                fristCardInTrickPlayer = p1,
                tricks = 5
            )
        )
        
        val rule = TrickResolutionRule()
        val nextState = rule.apply(state)
        
        val playState = nextState.customState as MariashPlayState
        // p3 wins (index 2 in tableCards)
        assertEquals(PlayerInstanceId("p3"), playState.fristCardInTrickPlayer)
        assertEquals(5, playState.tricks)
    }

    @Test
    fun marriageZoneCardGoesToOwnerTrickPileEvenWhenOwnerLosesTrick() {
        val table = ZonePath("table")
        val p1 = player("p1", PlayerRole.CHOOSER)
        val p2 = player("p2", PlayerRole.DEFENSE)
        val p3 = player("p3", PlayerRole.DEALER)

        val marriageCard = card("c1", "hearts", "Q", p1.marriageZone, 1)
        val p2Card = card("c2", "hearts", "A", table, 1)
        val p3Card = card("c3", "clubs", "7", table, 2)

        val state = GameState(
            id = GameInstanceId("g"),
            ruleSetId = RuleSetId("marias:three-player:v1"),
            config = CommonGameConfig(minPlayers = 3, maxPlayers = 3, deckSize = 32),
            phase = CommonGamePhase.PlayTricks,
            players = listOf(p1, p2, p3),
            cards = listOf(marriageCard, p2Card, p3Card),
            pendingActions = emptyList(),
            allowedActions = emptyList(),
            awaiting = null,
            customState = MariashPlayState(
                bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME,
                trumpSuit = null,
                fristCardInTrickPlayer = p1.id,
                tricks = 2
            ),
        )

        val nextState = TrickResolutionRule().apply(state)
        val nextPlayState = nextState.customState as MariashPlayState

        assertEquals(p2.id, nextPlayState.fristCardInTrickPlayer)

        val movedMarriageCard = nextState.cards.first { it.id == marriageCard.id }
        val movedP2Card = nextState.cards.first { it.id == p2Card.id }
        val movedP3Card = nextState.cards.first { it.id == p3Card.id }

        assertEquals(p1.trickPileZone, movedMarriageCard.zone)
        assertEquals(CardExposure.FaceUp, movedMarriageCard.cardExposure)

        assertEquals(p2.trickPileZone, movedP2Card.zone)
        assertEquals(p2.trickPileZone, movedP3Card.zone)
        assertEquals(CardExposure.FaceDown, movedP2Card.cardExposure)
        assertEquals(CardExposure.FaceDown, movedP3Card.cardExposure)
    }
}
