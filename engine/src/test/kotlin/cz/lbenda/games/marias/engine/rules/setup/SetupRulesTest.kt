package cz.lbenda.games.marias.engine.rules.setup

import cz.lbenda.games.engine.actions.CommonGameAction
import cz.lbenda.games.engine.actions.CommonGameActionKinds
import cz.lbenda.games.engine.model.*
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class SetupRulesTest {

    private val gameId = GameInstanceId("game-1")
    private val ruleSetId = RuleSetId("marias:three-player:v1")
    private val seed = 1234L

    private fun joinAction(id: PlayerInstanceId, name: String) =
        CommonGameAction.JoinPlayer(
            id = GameActionInstanceId("join-$name"),
            playerId = id,
            player = BasicPlayer(id)
        )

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
        pendingActions: List<cz.lbenda.games.engine.model.GameAction> = emptyList(),
        allowedActions: List<cz.lbenda.games.engine.model.GameAction> = emptyList(),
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
    fun joinPlayerRuleAddsPlayersAndMovesToNotStarted() {
        val p1 = PlayerInstanceId("p1")
        val p2 = PlayerInstanceId("p2")
        val p3 = PlayerInstanceId("p3")
        val state = baseState(
            phase = CommonGamePhase.WaitForPlayerToJoin,
            pendingActions = listOf(
                joinAction(p1, "P1"),
                joinAction(p2, "P2"),
                joinAction(p3, "P3")
            )
        )

        val newState = JoinPlayerRule().apply(state)

        assertEquals(3, newState.players.size)
        val roles = newState.players.map { (it as MariashPlayer).playerRole }
        assertEquals(listOf(PlayerRole.CUTTER, PlayerRole.DEALER, PlayerRole.CHOOSER), roles)
        assertEquals(CommonGamePhase.NotStarted, newState.phase)
        assertTrue(newState.pendingActions.isEmpty())
    }

    @Test
    fun createZonesRuleBuildsAllZones() {
        val players = listOf(
            player("p1", PlayerRole.DEALER),
            player("p2", PlayerRole.CHOOSER),
            player("p3", PlayerRole.CUTTER)
        )
        val state = baseState(
            phase = CommonGamePhase.NotStarted,
            players = players
        )

        val newState = CreateZonesRule().apply(state)

        assertEquals(players.size * 3 + 4, newState.zones.size)
        assertNotNull(newState.zones.find { it.path == ZonePath("table").createSubPath("deck") })
        assertNotNull(newState.zones.find { it.path == ZonePath("table").createSubPath("trump") })
        assertNotNull(newState.zones.find { it.path == ZonePath("table").createSubPath("talon") })

        players.forEach { p ->
            val playerPath = ZonePath(p.id.value)
            val handPath = playerPath.createSubPath("hand")
            val trickPath = playerPath.createSubPath("trickPile")
            assertNotNull(newState.zones.find { it.path == handPath })
            assertNotNull(newState.zones.find { it.path == trickPath })
        }
    }

    @Test
    fun createDeckRuleCreates32CardsInDeck() {
        val zones = CreateZonesRule().apply(
            baseState(
                phase = CommonGamePhase.NotStarted,
                players = listOf(
                    player("p1", PlayerRole.DEALER),
                    player("p2", PlayerRole.CHOOSER),
                    player("p3", PlayerRole.CUTTER)
                )
            )
        ).zones
        val state = baseState(
            phase = CommonGamePhase.NotStarted,
            zones = zones
        )

        val newState = CreateDeckRule().apply(state)

        assertEquals(32, newState.cards.size)
        assertTrue(newState.cards.all { it.zone == ZonePath("table").createSubPath("deck") })
        assertEquals((1..32).toList(), newState.cards.map { it.index })
    }

    @Test
    fun moveToPrepareTurnWhenReady() {
        val state = baseState(
            phase = CommonGamePhase.NotStarted,
            players = listOf(
                player("p1", PlayerRole.DEALER),
                player("p2", PlayerRole.CHOOSER),
                player("p3", PlayerRole.CUTTER)
            ),
            zones = listOf(ZoneDef(ZonePath("deck"), ContainerKind.STACK, null, 32, null)),
            cards = deckCards()
        )

        val newState = MoveToTurnPreparePhase().apply(state)
        assertEquals(CommonGamePhase.PrepareTurn, newState.phase)
    }
}
