package cz.lbenda.games.marias.engine.rules.prepare

import cz.lbenda.games.engine.actions.CommonGameActionKinds
import cz.lbenda.games.engine.model.*
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class AddCutTheDeckActionRuleTest {

    private val gameId = GameInstanceId("game-1")
    private val ruleSetId = RuleSetId("marias:three-player:v1")
    private val seed = 1234L

    private fun player(id: String, role: PlayerRole) =
        MariashPlayer(PlayerInstanceId(id), role)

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
    fun addCutTheDeckActionRuleSetsAwaitingForCutter() {
        val cutter = player("p3", PlayerRole.CUTTER)
        val state = baseState(
            phase = CommonGamePhase.PrepareTurn,
            players = listOf(
                player("p1", PlayerRole.DEALER),
                player("p2", PlayerRole.CHOOSER),
                cutter
            )
        )

        val newState = AddCutTheDeckActionRule().apply(state)

        assertEquals(1, newState.allowedActions.size)
        val action = newState.allowedActions.first() as MariashGameAction.CutDeck
        assertNull(action.variant)
        assertEquals(MariashGameAction.CutDeckVariants.entries.size, action.availableVariants.size)
        val awaiting = newState.awaiting as AwaitingForPlayer
        assertEquals(cutter.id, awaiting.playerId)
        assertEquals(CommonGameActionKinds.ShuffleDeck, awaiting.prompt)
    }
}
