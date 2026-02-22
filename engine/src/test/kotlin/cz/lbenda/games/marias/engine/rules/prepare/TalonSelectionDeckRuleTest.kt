package cz.lbenda.games.marias.engine.rules.prepare

import cz.lbenda.games.engine.actions.CommonGameAction
import cz.lbenda.games.engine.model.*
import cz.lbenda.games.marias.engine.action.MariashGameActionKinds
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole
import cz.lbenda.games.marias.engine.rules.binding.TalonSelectionDeckRule
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class TalonSelectionDeckRuleTest {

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
        pendingActions: List<cz.lbenda.games.engine.model.GameAction> = emptyList(),
        allowedActions: List<cz.lbenda.games.engine.model.GameAction> = emptyList(),
        awaiting: AwaitingForPlayer? = null,
        customState: GameCustomState? = null,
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
            allowedActions = allowedActions,
            customState = customState
        )

    @Test
    fun talonSelectionMovesCardsToTalonAndEndsPhase() {
        val chooser = player("p2", PlayerRole.CHOOSER)
        val chooserHand = ZonePath(chooser.id.value).createSubPath("hand")
        val cards = deckCards(chooserHand).take(3)
        val playState = MariashPlayState()
        val state = baseState(
            phase = CommonGamePhase.Binding,
            players = listOf(
                player("p1", PlayerRole.DEALER),
                chooser,
                player("p3", PlayerRole.DEFENSE)
            ),
            cards = cards,
            pendingActions = listOf(
                CommonGameAction.AtomicMoveCard(
                    id = GameActionInstanceId("talon-selection"),
                    kind = MariashGameActionKinds.TalonSelection,
                    playerId = chooser.id,
                    cardIds = listOf(cards[0].id, cards[1].id),
                    toZone = playState.talonZone
                )
            ),
            customState = playState
        )

        val newState = TalonSelectionDeckRule().apply(state)

        val talonZone = playState.talonZone
        assertEquals(2, newState.cards.count { it.zone == talonZone })
        assertEquals(1, newState.cards.count { it.zone == chooserHand })
        assertTrue(newState.allowedActions.any { it.kind == MariashGameActionKinds.Binding })
        assertEquals(MariashGameActionKinds.Binding, (newState.awaiting as AwaitingForPlayer).prompt)
    }
}
