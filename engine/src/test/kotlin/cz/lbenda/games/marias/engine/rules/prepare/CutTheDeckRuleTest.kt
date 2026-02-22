package cz.lbenda.games.marias.engine.rules.prepare

import cz.lbenda.games.engine.actions.CommonGameActionKinds
import cz.lbenda.games.engine.model.*
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole
import kotlin.random.Random
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class CutTheDeckRuleTest {

    private val gameId = GameInstanceId("game-1")
    private val ruleSetId = RuleSetId("marias:three-player:v1")
    private val seed = 1234L

    private fun player(id: String, role: PlayerRole) =
        MariashPlayer(PlayerInstanceId(id), role)

    private fun deckCards(zone: ZonePath = ZonePath("deck")): List<PlayCard> =
        FrenchPlayCardDecks.cardTypes(from = 7)
            .mapIndexed { index, type -> type.createFromCardType(zone, index + 1) }

    private fun baseState(
        phase: GamePhase,
        players: List<MariashPlayer> = emptyList(),
        zones: List<ZoneDef> = emptyList(),
        cards: List<PlayCard> = emptyList(),
        pendingActions: List<GameAction> = emptyList(),
        allowedActions: List<GameAction> = emptyList(),
        awaiting: AwaitingForPlayer? = null,
    ): GameState =
        GameState(
            id = gameId,
            ruleSetId = ruleSetId,
            config = CommonGameConfig(minPlayers = 3, maxPlayers = 3, deckSize = 32),
            players = players,
            zones = zones,
            cards = cards,
            phase = phase,
            awaiting = awaiting,
            gameSeed = seed,
            pendingActions = pendingActions,
            allowedActions = allowedActions
        )

    @Test
    fun cutTheDeckRuleReordersCardsAndSetsDealerAwaiting() {
        val dealer = player("p1", PlayerRole.DEALER)
        val chooser = player("p2", PlayerRole.CHOOSER)
        val cutter = player("p3", PlayerRole.CUTTER)
        val cards = deckCards()
        val action = MariashGameAction.CutDeck(
            id = GameActionInstanceId("cut"),
            playerId = cutter.id,
            zone = ZonePath("deck"),
            variant = MariashGameAction.CutDeckVariants.MIDDLE
        )
        val state = baseState(
            phase = CommonGamePhase.PrepareTurn,
            players = listOf(dealer, chooser, cutter),
            cards = cards,
            pendingActions = listOf(action)
        )

        val newState = CutTheDeckRule().apply(state)

        val halving = action.variant!!.from + (0..5).random(Random(seed))
        val expectedCards = cards.filter { it.index >= halving }.sortedBy { it.index } +
                cards.filter { it.index < halving }.sortedBy { it.index }

        val actualCards = newState.cards.filter { it.zone == ZonePath("deck") }.sortedBy { it.index }
        assertEquals(expectedCards.map { it.id }, actualCards.map { it.id })
        assertEquals((1..cards.size).toList(), actualCards.map { it.index })

        val roles = newState.players.map { (it as MariashPlayer).playerRole }
        assertEquals(listOf(PlayerRole.DEALER, PlayerRole.CHOOSER, PlayerRole.DEFENSE), roles)
        assertTrue(newState.allowedActions.isEmpty())
        assertTrue(newState.pendingActions.isEmpty())
        val awaiting = newState.awaiting as AwaitingForPlayer
        assertEquals(dealer.id, awaiting.playerId)
        assertEquals(CommonGameActionKinds.DealingCard, awaiting.prompt)
    }

    @Test
    fun cutTheDeckInMiddleWith10Cards() {
        val cutter = player("p3", PlayerRole.CUTTER)
        val cards = (1..10).map { i ->
            PlayCard(
                id = CardInstanceId("card-$i"),
                deckTypeId = DeckTypeId("test"),
                suitId = SuitId("spades"),
                backSuitId = BackSuitId("red"),
                rankId = RankId(i.toString()),
                zone = ZonePath("deck"),
                index = i
            )
        }
        val action = MariashGameAction.CutDeck(
            id = GameActionInstanceId("cut"),
            playerId = cutter.id,
            zone = ZonePath("deck"),
            variant = MariashGameAction.CutDeckVariants.TOP // TOP is 3
        )
        // TOP is 3. With seed 1234, jitter is likely to be small.
        // Let's see what halving we get with TOP and seed 1234.

        val state = baseState(
            phase = CommonGamePhase.PrepareTurn,
            players = listOf(player("p1", PlayerRole.DEALER), player("p2", PlayerRole.CHOOSER), cutter),
            cards = cards,
            pendingActions = listOf(action)
        )

        // Force 'halving' to be 6 by overriding the rule's jitter for this test if needed,
        // or just calculate what it should be with the given seed.
        // Jitter for seed 1234L:
        val jitter = (0..5).random(Random(seed)) // This will be some value.

        val newState = CutTheDeckRule().apply(state)

        val expectedHalving = (action.variant!!.from + jitter).coerceIn(1, 9)
        println("Halving point: $expectedHalving")

        val cardRanks = newState.cards.filter { it.zone == ZonePath("deck") }.sortedBy { it.index }.map { it.rankId.value.toInt() }
        println("Card ranks in order of new index: $cardRanks")

        val expectedRanks = cards.filter { it.index >= expectedHalving }.map { it.rankId.value.toInt() } +
                cards.filter { it.index < expectedHalving }.map { it.rankId.value.toInt() }
        assertEquals(expectedRanks, cardRanks)
    }
}
