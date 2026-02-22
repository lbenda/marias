package cz.lbenda.games.marias.engine.model

import cz.lbenda.games.engine.model.GameCustomState
import cz.lbenda.games.engine.model.PlayerInstanceId
import cz.lbenda.games.engine.model.SuitId
import cz.lbenda.games.engine.model.ZonePath
import cz.lbenda.games.marias.engine.action.MariashGameAction

/**
 * Marias-specific play state stored in [cz.lbenda.games.engine.model.GameState.customState].
 *
 * @param bindingVariant the game type chosen during the binding phase
 * @param turnCount number of tricks played in the current round
 */
data class MariashPlayState(
    val bindingVariant: MariashGameAction.BindingVariants? = null,
    val doublingVariant: MariashGameAction.DoublingVariants? = null,
    val trumpSuit: SuitId? = null,
    val tricks: Int = 0,
    val fristCardInTrickPlayer: PlayerInstanceId? = null,
    val turnCount: Int = 0,
    val pointsByPlayer: Map<PlayerInstanceId, Int> = emptyMap(),
    val declarerTeamPoints: Int? = null,
    val defenseTeamPoints: Int? = null,
    val trumpGameResult: MariashTrumpGameResult? = null,
    val trumpSevenWinner: MariashTrumpSevenWinner? = null,
    val paymentNetByPlayer: Map<PlayerInstanceId, Int> = emptyMap(),
    val trumpGamePaymentPerOpponent: Int? = null,
    val trumpSevenPaymentPerOpponent: Int? = null,
    var tableZone: ZonePath = ZonePath("table"),
    var deckZone: ZonePath = ZonePath("table").createSubPath("deck"),
    var talonZone: ZonePath = ZonePath("table").createSubPath("talon"),
    var trumpZone: ZonePath = ZonePath("table").createSubPath("trump"),
) : GameCustomState {
    override fun getParam(name: String): Any? = when (name) {
        "bindingVariant" -> bindingVariant
        "doublingVariant" -> doublingVariant
        "turnCount" -> turnCount
        "tricks" -> tricks
        "trumpSuit" -> trumpSuit?.value
        "pointsByPlayer" -> pointsByPlayer.mapKeys { it.key.value }
        "declarerTeamPoints" -> declarerTeamPoints
        "defenseTeamPoints" -> defenseTeamPoints
        "trumpGameResult" -> trumpGameResult?.name
        "trumpSevenWinner" -> trumpSevenWinner.toPublicValue()
        "paymentNetByPlayer" -> paymentNetByPlayer.mapKeys { it.key.value }
        "trumpGamePaymentPerOpponent" -> trumpGamePaymentPerOpponent
        "trumpSevenPaymentPerOpponent" -> trumpSevenPaymentPerOpponent
        else -> null
    }

    override fun allParams(): Map<String, Any?> = mapOf(
        "bindingVariant" to bindingVariant,
        "doublingVariant" to doublingVariant,
        "turnCount" to turnCount,
        "tricks" to tricks,
        "trumpSuit" to trumpSuit?.value,
        "pointsByPlayer" to pointsByPlayer.mapKeys { it.key.value },
        "declarerTeamPoints" to declarerTeamPoints,
        "defenseTeamPoints" to defenseTeamPoints,
        "trumpGameResult" to trumpGameResult?.name,
        "trumpSevenWinner" to trumpSevenWinner.toPublicValue(),
        "paymentNetByPlayer" to paymentNetByPlayer.mapKeys { it.key.value },
        "trumpGamePaymentPerOpponent" to trumpGamePaymentPerOpponent,
        "trumpSevenPaymentPerOpponent" to trumpSevenPaymentPerOpponent,
    )

    override fun getPublicParams(): Map<String, Any?> = allParams()
}

enum class MariashTrumpGameResult {
    DECLARER_WIN,
    DEFENSE_WIN,
    SPLIT,
}

sealed interface MariashTrumpSevenWinner {
    data object Nobody : MariashTrumpSevenWinner
    data class Player(val playerId: PlayerInstanceId) : MariashTrumpSevenWinner
}

private fun MariashTrumpSevenWinner?.toPublicValue(): Any? = when (this) {
    null -> null
    MariashTrumpSevenWinner.Nobody -> "NOBODY"
    is MariashTrumpSevenWinner.Player -> playerId.value
}
