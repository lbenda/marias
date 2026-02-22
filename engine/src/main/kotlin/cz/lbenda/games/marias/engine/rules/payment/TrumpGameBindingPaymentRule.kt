package cz.lbenda.games.marias.engine.rules.payment

import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.model.PlayerInstanceId
import cz.lbenda.games.engine.model.SuitId
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.MariashTrumpGameResult
import cz.lbenda.games.marias.engine.model.MariashTrumpSevenWinner
import cz.lbenda.games.marias.engine.model.PlayerRole

/**
 * Calculates settlement movement between players for TRUMP_GAME in BindingPayment phase.
 *
 * Implemented in this step:
 * - base game payment = 1 * doublingMultiplier
 * - trump hearts doubles base game payment
 * - silent 100 doubles for >100 and each +10 over 100 doubles again
 * - silent 7 pays 1 (or 2 if hearts trump) to the winning team, even if that team lost the game
 *
 * Not implemented yet:
 * - declared 100 / declared 7 variants
 */
class TrumpGameBindingPaymentRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.BindingPayment)

    override fun canApply(state: GameState): Boolean {
        val playState = state.customState as? MariashPlayState ?: return false
        if (state.pendingActions.isNotEmpty() || state.allowedActions.isNotEmpty()) return false
        if (playState.bindingVariant != MariashGameAction.BindingVariants.TRUMP_GAME) return false
        if (playState.paymentNetByPlayer.isNotEmpty()) return false
        if (playState.trumpGameResult == null || playState.trumpSevenWinner == null) return false
        if (playState.declarerTeamPoints == null || playState.defenseTeamPoints == null) return false

        val players = state.players.filterIsInstance<MariashPlayer>()
        return players.count { it.playerRole == PlayerRole.DECLARER } == 1 &&
                players.count { it.playerRole == PlayerRole.DEFENSE } >= 1
    }

    override fun apply(state: GameState): GameState {
        val playState = state.customState as MariashPlayState
        val players = state.players.filterIsInstance<MariashPlayer>()
        val declarer = players.first { it.playerRole == PlayerRole.DECLARER }
        val defenses = players.filter { it.playerRole == PlayerRole.DEFENSE }

        val gamePaymentPerOpponent = calculateTrumpGamePaymentPerOpponent(playState)
        val sevenPaymentPerOpponent = calculateSilentSevenPaymentPerOpponent(playState)

        val netByPlayer = players.associate { it.id to 0 }.toMutableMap()

        when (playState.trumpGameResult) {
            MariashTrumpGameResult.DECLARER_WIN -> transferDeclarerVsDefenses(netByPlayer, declarer.id, defenses.map { it.id }, gamePaymentPerOpponent)
            MariashTrumpGameResult.DEFENSE_WIN -> transferDefensesVsDeclarer(netByPlayer, declarer.id, defenses.map { it.id }, gamePaymentPerOpponent)
            MariashTrumpGameResult.SPLIT -> Unit
            null -> Unit
        }

        when (val sevenWinner = playState.trumpSevenWinner) {
            is MariashTrumpSevenWinner.Player -> {
                val winnerPlayer = players.firstOrNull { it.id == sevenWinner.playerId }
                if (winnerPlayer != null) {
                    if (winnerPlayer.playerRole == PlayerRole.DECLARER) {
                        transferDeclarerVsDefenses(netByPlayer, declarer.id, defenses.map { it.id }, sevenPaymentPerOpponent)
                    } else if (winnerPlayer.playerRole == PlayerRole.DEFENSE) {
                        transferDefensesVsDeclarer(netByPlayer, declarer.id, defenses.map { it.id }, sevenPaymentPerOpponent)
                    }
                }
            }
            MariashTrumpSevenWinner.Nobody -> Unit
            null -> Unit
        }

        return state.copy(
            customState = playState.copy(
                paymentNetByPlayer = netByPlayer.toMap(),
                trumpGamePaymentPerOpponent = gamePaymentPerOpponent,
                trumpSevenPaymentPerOpponent = sevenPaymentPerOpponent,
            ),
            pendingActions = emptyList(),
            allowedActions = emptyList(),
            awaiting = null,
        )
    }

    private fun calculateTrumpGamePaymentPerOpponent(playState: MariashPlayState): Int {
        val doublingMultiplier = doublingMultiplier(playState.doublingVariant)
        val heartsMultiplier = if (playState.trumpSuit == HEARTS) 2 else 1
        val silent100Multiplier = silent100Multiplier(playState)
        return 1 * doublingMultiplier * heartsMultiplier * silent100Multiplier
    }

    private fun calculateSilentSevenPaymentPerOpponent(playState: MariashPlayState): Int {
        return if (playState.trumpSevenWinner == MariashTrumpSevenWinner.Nobody) 0
        else if (playState.trumpSuit == HEARTS) 2 else 1
    }

    private fun silent100Multiplier(playState: MariashPlayState): Int {
        val winnerPoints = when (playState.trumpGameResult) {
            MariashTrumpGameResult.DECLARER_WIN -> playState.declarerTeamPoints
            MariashTrumpGameResult.DEFENSE_WIN -> playState.defenseTeamPoints
            MariashTrumpGameResult.SPLIT, null -> null
        } ?: return 1

        if (winnerPoints <= 100) return 1
        val doublings = 1 + ((winnerPoints - 100) / 10)
        return 1 shl doublings
    }

    private fun doublingMultiplier(variant: MariashGameAction.DoublingVariants?): Int = when (variant) {
        null, MariashGameAction.DoublingVariants.PASS -> 1
        MariashGameAction.DoublingVariants.DOUBLE -> 2
        MariashGameAction.DoublingVariants.REDOUBLE -> 4
        MariashGameAction.DoublingVariants.RAISE -> 8
        MariashGameAction.DoublingVariants.RERAISE -> 16
        MariashGameAction.DoublingVariants.SURGE -> 32
        MariashGameAction.DoublingVariants.RESURGE -> 64
    }

    private fun transferDeclarerVsDefenses(
        netByPlayer: MutableMap<PlayerInstanceId, Int>,
        declarerId: PlayerInstanceId,
        defenseIds: List<PlayerInstanceId>,
        amountPerDefense: Int
    ) {
        if (amountPerDefense == 0) return
        netByPlayer[declarerId] = netByPlayer.getValue(declarerId) + amountPerDefense * defenseIds.size
        defenseIds.forEach { defenseId ->
            netByPlayer[defenseId] = netByPlayer.getValue(defenseId) - amountPerDefense
        }
    }

    private fun transferDefensesVsDeclarer(
        netByPlayer: MutableMap<PlayerInstanceId, Int>,
        declarerId: PlayerInstanceId,
        defenseIds: List<PlayerInstanceId>,
        amountPerDefense: Int
    ) {
        if (amountPerDefense == 0) return
        netByPlayer[declarerId] = netByPlayer.getValue(declarerId) - amountPerDefense * defenseIds.size
        defenseIds.forEach { defenseId ->
            netByPlayer[defenseId] = netByPlayer.getValue(defenseId) + amountPerDefense
        }
    }

    companion object {
        private val HEARTS = SuitId("hearts")
    }
}
