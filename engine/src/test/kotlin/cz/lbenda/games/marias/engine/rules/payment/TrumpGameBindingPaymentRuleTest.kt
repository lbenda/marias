package cz.lbenda.games.marias.engine.rules.payment

import cz.lbenda.games.engine.model.*
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.model.*
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TrumpGameBindingPaymentRuleTest {

    private fun player(id: String, role: PlayerRole) = MariashPlayer(PlayerInstanceId(id), role)

    private fun state(playState: MariashPlayState): GameState {
        val p1 = player("p1", PlayerRole.DECLARER)
        val p2 = player("p2", PlayerRole.DEFENSE)
        val p3 = player("p3", PlayerRole.DEFENSE)
        return GameState(
            id = GameInstanceId("g"),
            ruleSetId = RuleSetId("marias:three-player:v1"),
            config = CommonGameConfig(minPlayers = 3, maxPlayers = 3, deckSize = 32),
            phase = CommonGamePhase.BindingPayment,
            players = listOf(p1, p2, p3),
            cards = emptyList(),
            pendingActions = emptyList(),
            allowedActions = emptyList(),
            awaiting = null,
            customState = playState,
        )
    }

    @Test
    fun declarerWinPaymentUsesDoublingHeartsAndSilent100() {
        val p1 = PlayerInstanceId("p1")
        val p2 = PlayerInstanceId("p2")
        val p3 = PlayerInstanceId("p3")
        val gameState = state(
            MariashPlayState(
                bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME,
                doublingVariant = MariashGameAction.DoublingVariants.REDOUBLE, // x4
                trumpSuit = SuitId("hearts"), // x2
                declarerTeamPoints = 120, // silent100 x8 ( >100 +20 => double + two tens)
                defenseTeamPoints = 0,
                trumpGameResult = MariashTrumpGameResult.DECLARER_WIN,
                trumpSevenWinner = MariashTrumpSevenWinner.Nobody,
            )
        )

        val rule = TrumpGameBindingPaymentRule()
        assertTrue(rule.canApply(gameState))

        val playState = rule.apply(gameState).customState as MariashPlayState
        assertEquals(64, playState.trumpGamePaymentPerOpponent) // 1 * 4 * 2 * 8
        assertEquals(0, playState.trumpSevenPaymentPerOpponent)
        assertEquals(128, playState.paymentNetByPlayer[p1])
        assertEquals(-64, playState.paymentNetByPlayer[p2])
        assertEquals(-64, playState.paymentNetByPlayer[p3])
    }

    @Test
    fun silentSevenPaysEvenWhenTeamLosesGame() {
        val p1 = PlayerInstanceId("p1")
        val p2 = PlayerInstanceId("p2")
        val p3 = PlayerInstanceId("p3")
        val gameState = state(
            MariashPlayState(
                bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME,
                doublingVariant = MariashGameAction.DoublingVariants.PASS,
                trumpSuit = SuitId("clubs"),
                declarerTeamPoints = 110,
                defenseTeamPoints = 90,
                trumpGameResult = MariashTrumpGameResult.DECLARER_WIN,
                trumpSevenWinner = MariashTrumpSevenWinner.Player(p2), // defense team wins seven
            )
        )

        val playState = (TrumpGameBindingPaymentRule().apply(gameState).customState as MariashPlayState)

        assertEquals(4, playState.trumpGamePaymentPerOpponent) // 1 * 1 * 1 * silent100(110 => x4)
        assertEquals(1, playState.trumpSevenPaymentPerOpponent)
        // Game: declarer +8, defenses -4/-4; Seven: declarer -2, defenses +1/+1 => net +6/-3/-3
        assertEquals(6, playState.paymentNetByPlayer[p1])
        assertEquals(-3, playState.paymentNetByPlayer[p2])
        assertEquals(-3, playState.paymentNetByPlayer[p3])
    }
}
