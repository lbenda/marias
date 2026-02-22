package cz.lbenda.games.marias.engine.rules.scoring

import cz.lbenda.games.engine.model.*
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.model.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MoveToBindingPaymentPhaseRuleTest {

    private fun player(id: String, role: PlayerRole) = MariashPlayer(PlayerInstanceId(id), role)

    private fun scoringState(playState: MariashPlayState) = GameState(
        id = GameInstanceId("g"),
        ruleSetId = RuleSetId("marias:three-player:v1"),
        config = CommonGameConfig(minPlayers = 3, maxPlayers = 3, deckSize = 32),
        phase = CommonGamePhase.Scoring,
        players = listOf(
            player("p1", PlayerRole.DECLARER),
            player("p2", PlayerRole.DEFENSE),
            player("p3", PlayerRole.DEFENSE),
        ),
        cards = emptyList(),
        pendingActions = emptyList(),
        allowedActions = emptyList(),
        awaiting = null,
        customState = playState,
    )

    @Test
    fun movesToBindingPaymentWhenTrumpGameAndSevenAreResolved() {
        val state = scoringState(
            MariashPlayState(
                bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME,
                pointsByPlayer = mapOf(
                    PlayerInstanceId("p1") to 50,
                    PlayerInstanceId("p2") to 30,
                    PlayerInstanceId("p3") to 20,
                ),
                declarerTeamPoints = 50,
                defenseTeamPoints = 50,
                trumpGameResult = MariashTrumpGameResult.SPLIT,
                trumpSevenWinner = MariashTrumpSevenWinner.Nobody,
            )
        )

        val rule = MoveToBindingPaymentPhaseRule()
        assertTrue(rule.canApply(state))
        assertEquals(CommonGamePhase.BindingPayment, rule.apply(state).phase)
    }

    @Test
    fun doesNotMoveToBindingPaymentBeforeSevenWinnerIsResolved() {
        val state = scoringState(
            MariashPlayState(
                bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME,
                pointsByPlayer = mapOf(
                    PlayerInstanceId("p1") to 70,
                    PlayerInstanceId("p2") to 20,
                    PlayerInstanceId("p3") to 10,
                ),
                declarerTeamPoints = 70,
                defenseTeamPoints = 30,
                trumpGameResult = MariashTrumpGameResult.DECLARER_WIN,
                trumpSevenWinner = null,
            )
        )

        assertFalse(MoveToBindingPaymentPhaseRule().canApply(state))
    }
}
