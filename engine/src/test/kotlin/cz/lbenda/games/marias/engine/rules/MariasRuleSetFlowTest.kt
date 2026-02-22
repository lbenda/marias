package cz.lbenda.games.marias.engine.rules

import cz.lbenda.games.engine.actions.CommonGameAction
import cz.lbenda.games.engine.actions.CommonGameActionKinds
import cz.lbenda.games.engine.model.*
import cz.lbenda.games.engine.rules.RuleEngine
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.action.MariashGameActionKinds
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole
import cz.lbenda.games.marias.engine.rules.binding.*
import cz.lbenda.games.marias.engine.rules.prepare.*
import cz.lbenda.games.marias.engine.rules.setup.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test

class MariasRuleSetFlowTest {

    private val gameId = GameInstanceId("flow-game")
    private val ruleSetId = RuleSetId("marias:three-player:v1")
    private val seed = 42L

    private fun joinAction(id: PlayerInstanceId, name: String) =
        CommonGameAction.JoinPlayer(
            id = GameActionInstanceId("join-$name"),
            playerId = id,
            player = BasicPlayer(id)
        )

    private fun makeTrigger(state: GameState): cz.lbenda.games.engine.rules.Trigger {
        val awaitingPrompt = (state.awaiting as? AwaitingForPlayer)?.prompt
        if (state.pendingActions.isEmpty() &&
            (awaitingPrompt == CommonGameActionKinds.ShuffleDeck ||
                awaitingPrompt == MariashGameActionKinds.TrumpSelection)
        ) {
            return cz.lbenda.games.engine.rules.Trigger.ActionKind(awaitingPrompt)
        }
        return cz.lbenda.games.engine.rules.Trigger.Phase(state.phase)
    }

    @Test
    fun ruleSetProgressesUntilWaitingStates() {
        val rules = listOf(
            JoinPlayerRule(),
            CreateZonesRule(),
            CreateDeckRule(),
            MoveToTurnPreparePhase(),
            AddCutTheDeckActionRule(),
            CutTheDeckRule(),
            FirstHalfDealDeckRule(),
            TrumpSelectionAndFinishDealDeckRule(),
            TalonSelectionDeckRule()
        )
        val engine = RuleEngine(
            ruleset = rules,
            makeTrigger = ::makeTrigger
        )

        val p1 = PlayerInstanceId("p1")
        val p2 = PlayerInstanceId("p2")
        val p3 = PlayerInstanceId("p3")
        val state0 = GameState(
            id = gameId,
            ruleSetId = ruleSetId,
            config = CommonGameConfig(minPlayers = 3, maxPlayers = 3, deckSize = 32),
            phase = CommonGamePhase.WaitForPlayerToJoin,
            gameSeed = seed,
            pendingActions = listOf(
                joinAction(p1, "P1"),
                joinAction(p2, "P2"),
                joinAction(p3, "P3")
            )
        )

        val state1 = engine.run(state0)
        assertEquals(CommonGamePhase.PrepareTurn, state1.phase)
        assertEquals(3, state1.players.size)

        val awaitingCut = state1.awaiting as AwaitingForPlayer
        assertEquals(CommonGameActionKinds.ShuffleDeck, awaitingCut.prompt)
        assertFalse(state1.allowedActions.isEmpty())

        val cutter = state1.players.first { (it as MariashPlayer).playerRole == PlayerRole.CUTTER } as MariashPlayer
        val cutActionTemplate = state1.allowedActions.first { it.kind == CommonGameActionKinds.ShuffleDeck } as MariashGameAction.CutDeck
        val cutAction = cutActionTemplate.copy(variant = MariashGameAction.CutDeckVariants.MIDDLE)
        val state2 = engine.run(state1.copy(pendingActions = listOf(cutAction)))

        val awaitingTrump = state2.awaiting as AwaitingForPlayer
        assertEquals(MariashGameActionKinds.TrumpSelection, awaitingTrump.prompt)
        assertEquals(cutter.id, state2.players.first { (it as MariashPlayer).playerRole == PlayerRole.DEFENSE }.id)
        assertNotNull(state2.allowedActions.firstOrNull { it.kind == MariashGameActionKinds.TrumpSelection })
    }
}
