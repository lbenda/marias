package cz.lbenda.games.marias.engine.rules.binding

import cz.lbenda.games.engine.model.*
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.MariashTrumpCommitmentDecisionAction
import cz.lbenda.games.marias.engine.model.MariashTrumpCommitmentTrack
import cz.lbenda.games.marias.engine.model.PlayerRole
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class DoublingRulesTest {

    private val gameId = GameInstanceId("game-1")
    private val ruleSetId = RuleSetId("marias:three-player:v1")

    private fun player(id: String, role: PlayerRole) =
        MariashPlayer(PlayerInstanceId(id), role)

    private fun baseState(
        players: List<MariashPlayer>,
        pendingActions: List<GameAction> = emptyList(),
        customState: GameCustomState? = null
    ): GameState =
        GameState(
            id = gameId,
            ruleSetId = ruleSetId,
            players = players,
            phase = CommonGamePhase.Binding,
            customState = customState,
            pendingActions = pendingActions
        )

    @Test
    fun `DoublingPassRule - first defense passes, next defense gets doubling`() {
        val declarer = player("p1", PlayerRole.DECLARER)
        val defense1 = player("p2", PlayerRole.DEFENSE)
        val defense2 = player("p3", PlayerRole.DEFENSE)
        
        val action = MariashGameAction.Doubling(
            id = GameActionInstanceId("d1"),
            playerId = defense1.id,
            variant = MariashGameAction.DoublingVariants.PASS
        )
        
        val state = baseState(
            players = listOf(declarer, defense1, defense2),
            pendingActions = listOf(action)
        )

        val rule = DoublingPassRule()
        assertTrue(rule.canApply(state))
        
        val newState = rule.apply(state)
        
        assertEquals(1, newState.allowedActions.size)
        val nextAction = newState.allowedActions.first() as MariashGameAction.Doubling
        assertEquals(defense2.id, nextAction.playerId)
        assertEquals(listOf(MariashGameAction.DoublingVariants.PASS, MariashGameAction.DoublingVariants.DOUBLE), nextAction.availableVariants)
        
        val awaiting = newState.awaiting as AwaitingForPlayer
        assertEquals(defense2.id, awaiting.playerId)
    }

    @Test
    fun `DoublingPassRule - second defense passes, doubling ends`() {
        val declarer = player("p1", PlayerRole.DECLARER)
        val defense1 = player("p2", PlayerRole.DEFENSE)
        val defense2 = player("p3", PlayerRole.DEFENSE)
        
        val action = MariashGameAction.Doubling(
            id = GameActionInstanceId("d1"),
            playerId = defense2.id,
            variant = MariashGameAction.DoublingVariants.PASS
        )
        
        val state = baseState(
            players = listOf(declarer, defense1, defense2),
            pendingActions = listOf(action)
        )

        val rule = DoublingPassRule()
        val newState = rule.apply(state)
        
        assertTrue(newState.allowedActions.isEmpty())
        assertNull(newState.awaiting)
        val playState = newState.customState as MariashPlayState
        assertEquals(MariashGameAction.DoublingVariants.PASS, playState.doublingVariant)
    }

    @Test
    fun `DoublingActionRule - defense doubles, declarer gets redouble`() {
        val declarer = player("p1", PlayerRole.DECLARER)
        val defense1 = player("p2", PlayerRole.DEFENSE)
        val defense2 = player("p3", PlayerRole.DEFENSE)
        
        val action = MariashGameAction.Doubling(
            id = GameActionInstanceId("d1"),
            playerId = defense1.id,
            variant = MariashGameAction.DoublingVariants.DOUBLE
        )
        
        val state = baseState(
            players = listOf(declarer, defense1, defense2),
            pendingActions = listOf(action)
        )

        val rule = DoublingActionRule()
        assertTrue(rule.canApply(state))
        
        val newState = rule.apply(state)
        
        val playState = newState.customState as MariashPlayState
        assertEquals(MariashGameAction.DoublingVariants.DOUBLE, playState.doublingVariant)
        assertTrue(playState.trumpContractState!!.decisions.any {
            it.track == MariashTrumpCommitmentTrack.MAIN &&
                    it.action == MariashTrumpCommitmentDecisionAction.DOUBLE &&
                    it.doublingVariant == MariashGameAction.DoublingVariants.DOUBLE
        })
        
        assertEquals(1, newState.allowedActions.size)
        val nextAction = newState.allowedActions.first() as MariashGameAction.Doubling
        assertEquals(declarer.id, nextAction.playerId)
        assertEquals(listOf(MariashGameAction.DoublingVariants.PASS, MariashGameAction.DoublingVariants.REDOUBLE), nextAction.availableVariants)
    }

    @Test
    fun `DoublingActionRule - declarer redoubles, first defense gets raise`() {
        val declarer = player("p1", PlayerRole.DECLARER)
        val defense1 = player("p2", PlayerRole.DEFENSE)
        val defense2 = player("p3", PlayerRole.DEFENSE)
        
        val action = MariashGameAction.Doubling(
            id = GameActionInstanceId("d1"),
            playerId = declarer.id,
            variant = MariashGameAction.DoublingVariants.REDOUBLE
        )
        
        val state = baseState(
            players = listOf(declarer, defense1, defense2),
            pendingActions = listOf(action),
            customState = MariashPlayState(doublingVariant = MariashGameAction.DoublingVariants.DOUBLE)
        )

        val rule = DoublingActionRule()
        val newState = rule.apply(state)
        
        val playState = newState.customState as MariashPlayState
        assertEquals(MariashGameAction.DoublingVariants.REDOUBLE, playState.doublingVariant)
        
        assertEquals(1, newState.allowedActions.size)
        val nextAction = newState.allowedActions.first() as MariashGameAction.Doubling
        assertEquals(defense1.id, nextAction.playerId)
        assertEquals(listOf(MariashGameAction.DoublingVariants.PASS, MariashGameAction.DoublingVariants.RAISE), nextAction.availableVariants)
    }
}
