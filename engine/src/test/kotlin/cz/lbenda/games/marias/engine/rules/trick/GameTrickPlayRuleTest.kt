package cz.lbenda.games.marias.engine.rules.trick

import cz.lbenda.games.engine.actions.CommonGameAction
import cz.lbenda.games.engine.actions.CommonGameActionKinds
import cz.lbenda.games.engine.model.*
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class GameTrickPlayRuleTest {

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
        pending: List<GameAction> = emptyList(),
        allowed: List<GameAction> = emptyList(),
        custom: GameCustomState = MariashPlayState(bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME),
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
        pendingActions = pending,
        allowedActions = allowed,
        awaiting = null,
        customState = custom,
    )


    @Test
    fun movesCardToTableAndPreparesNextPlayer() {
        val chooserHand = ZonePath("p1/hand")
        val p2Hand = ZonePath("p2/hand")
        val table = ZonePath("table")
        val trumpZone = ZonePath("trump")
        val c1 = card("c1","hearts","9", chooserHand, 1)
        val p2c = card("p2a","hearts","7", p2Hand, 1)
        val trump = card("t","hearts","A", trumpZone, 1)
        val state0 = baseState(
            cards = listOf(c1, p2c, trump),
            pending = listOf(
                CommonGameAction.AtomicMoveCard(
                    id = GameActionInstanceId("m1"),
                    playerId = PlayerInstanceId("p1"),
                    cardIds = listOf(c1.id),
                    toZone = table,
                )
            )
        )

        val s1 = GameTrickPlayRule().apply(state0)

        // Card moved to table and is face up
        val tableCards = s1.cards.filter { it.zone == table }
        assertEquals(1, tableCards.size)
        assertEquals(CardExposure.FaceUp, tableCards[0].cardExposure)

        // Next player is p2 and can move a card
        val awaiting = s1.awaiting as AwaitingForPlayer
        assertEquals(PlayerInstanceId("p2"), awaiting.playerId)
        assertEquals(CommonGameActionKinds.MoveCard, awaiting.prompt)
        val nextAction = s1.allowedActions.first() as CommonGameAction.AtomicMoveCard
        assertEquals(PlayerInstanceId("p2"), nextAction.playerId)
        assertEquals(listOf(p2c.id), nextAction.availableCardIds)
    }

    @Test
    fun mustOvertakeWithinSuitIfPossibleElseAnyInSuit() {
        val chooserHand = ZonePath("p1/hand")
        val p2Hand = ZonePath("p2/hand")
        val table = ZonePath("table")
        val trumpZone = ZonePath("trump")

        val c1 = card("c1","clubs","9", chooserHand, 1)
        val p2low = card("p2l","clubs","8", p2Hand, 1)
        val p2high = card("p2h","clubs","K", p2Hand, 2)
        val p2other = card("p2o","spades","A", p2Hand, 3)
        val trump = card("t","hearts","A", trumpZone, 1)

        val state0 = baseState(
            cards = listOf(c1, p2low, p2high, p2other, trump),
            pending = listOf(
                CommonGameAction.AtomicMoveCard(
                    id = GameActionInstanceId("m1"),
                    playerId = PlayerInstanceId("p1"),
                    cardIds = listOf(c1.id),
                    toZone = table,
                )
            ),
            custom = MariashPlayState(
                bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME,
                fristCardInTrickPlayer = PlayerInstanceId("p1")
            )
        )

        val s1 = GameTrickPlayRule().apply(state0)
        val nextAction = s1.allowedActions.first() as CommonGameAction.AtomicMoveCard
        // Must play clubs and must overtake: only higher card should be allowed
        assertEquals(listOf(p2high.id), nextAction.availableCardIds)
    }

    @Test
    fun ifNoTrickSuitMustPlayTrumpAndOvertrumpIfPossible() {
        val chooserHand = ZonePath("p1/hand")
        val p2Hand = ZonePath("p2/hand")
        val table = ZonePath("table")
        val trumpZone = ZonePath("trump")

        val c1 = card("c1","clubs","9", chooserHand, 1)
        val p2tLow = card("p2tl","hearts","9", p2Hand, 1)
        val p2tHigh = card("p2th","hearts","Q", p2Hand, 2)
        val p2other = card("p2o","spades","7", p2Hand, 3)
        val trump = card("t","hearts","7", trumpZone, 1)

        val s1 = GameTrickPlayRule().apply(
            baseState(
                cards = listOf(c1, p2tLow, p2tHigh, p2other, trump),
                pending = listOf(
                    CommonGameAction.AtomicMoveCard(
                        id = GameActionInstanceId("m1"),
                        playerId = PlayerInstanceId("p1"),
                        cardIds = listOf(c1.id),
                        toZone = table,
                    )
                ),
                custom = MariashPlayState(
                    bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME,
                    trumpSuit = SuitId("hearts")
                )
            )
        )
        val nextAction = s1.allowedActions.first() as CommonGameAction.AtomicMoveCard
        // No clubs in hand; must play trump. Since no trump on table yet, any trump is allowed.
        assertEquals(setOf(p2tLow.id, p2tHigh.id), nextAction.availableCardIds.toSet())
    }

    @Test
    fun ifNoTrickOrTrumpCanPlayAny() {
        val chooserHand = ZonePath("p1/hand")
        val p2Hand = ZonePath("p2/hand")
        val table = ZonePath("table")
        val trumpZone = ZonePath("trump")

        val c1 = card("c1","clubs","9", chooserHand, 1)
        val p2a = card("a","spades","9", p2Hand, 1)
        val p2b = card("b","diamonds","Q", p2Hand, 2)
        val trump = card("t","hearts","7", trumpZone, 1)

        val s1 = GameTrickPlayRule().apply(
            baseState(
                cards = listOf(c1, p2a, p2b, trump),
                pending = listOf(
                    CommonGameAction.AtomicMoveCard(
                        id = GameActionInstanceId("m1"),
                        playerId = PlayerInstanceId("p1"),
                        cardIds = listOf(c1.id),
                        toZone = table,
                    )
                ),
                custom = MariashPlayState(
                    bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME,
                    trumpSuit = SuitId("hearts")
                )
            )
        )
        val nextAction = s1.allowedActions.first() as CommonGameAction.AtomicMoveCard
        assertEquals(setOf(p2a.id, p2b.id), nextAction.availableCardIds.toSet())
    }

    @Test
    fun nonTrumpGameFollowSuitAndOvertake() {
        val p1Hand = ZonePath("p1/hand")
        val p2Hand = ZonePath("p2/hand")
        val table = ZonePath("table")

        val c1 = card("c1","clubs","9", p1Hand, 1)
        val p2low = card("p2l","clubs","8", p2Hand, 1)
        val p2high = card("p2h","clubs","10", p2Hand, 2) // 10 is higher than 9
        val p2other = card("p2o","spades","A", p2Hand, 3)

        val state0 = baseState(
            cards = listOf(c1, p2low, p2high, p2other),
            pending = listOf(
                CommonGameAction.AtomicMoveCard(
                    id = GameActionInstanceId("m1"),
                    playerId = PlayerInstanceId("p1"),
                    cardIds = listOf(c1.id),
                    toZone = table,
                )
            ),
            custom = MariashPlayState(
                bindingVariant = MariashGameAction.BindingVariants.SLAM,
                trumpSuit = null,
                fristCardInTrickPlayer = PlayerInstanceId("p1")
            )
        )

        val s1 = GameTrickPlayRule().apply(state0)
        val nextAction = s1.allowedActions.first() as CommonGameAction.AtomicMoveCard
        // Must follow suit and overtake (10 > 9)
        assertEquals(listOf(p2high.id), nextAction.availableCardIds)
    }

    @Test
    fun nonTrumpGameIfNoTrickSuitCanPlayAny() {
        val p1Hand = ZonePath("p1/hand")
        val p2Hand = ZonePath("p2/hand")
        val table = ZonePath("table")

        val c1 = card("c1","clubs","9", p1Hand, 1)
        val p2a = card("a","spades","9", p2Hand, 1)
        val p2b = card("b","diamonds","Q", p2Hand, 2)

        val state0 = baseState(
            cards = listOf(c1, p2a, p2b),
            pending = listOf(
                CommonGameAction.AtomicMoveCard(
                    id = GameActionInstanceId("m1"),
                    playerId = PlayerInstanceId("p1"),
                    cardIds = listOf(c1.id),
                    toZone = table,
                )
            ),
            custom = MariashPlayState(
                bindingVariant = MariashGameAction.BindingVariants.SLAM,
                trumpSuit = null
            )
        )

        val s1 = GameTrickPlayRule().apply(state0)
        val nextAction = s1.allowedActions.first() as CommonGameAction.AtomicMoveCard
        // No clubs in hand, and no trump suit, so can play any card.
        assertEquals(setOf(p2a.id, p2b.id), nextAction.availableCardIds.toSet())
    }
}
