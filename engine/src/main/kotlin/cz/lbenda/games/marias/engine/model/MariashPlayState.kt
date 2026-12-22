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
    val trumpGameDeclaration: MariashGameAction.TrumpGameDeclarationVariants? = null,
    val trumpContractState: MariashTrumpContractState? = null,
    val trumpNegotiationState: MariashTrumpNegotiationState? = null,
    val trumpHundredCalledBy: PlayerInstanceId? = null,
    val trumpSevenCalledBy: PlayerInstanceId? = null,
    val tricks: Int = 0,
    val fristCardInTrickPlayer: PlayerInstanceId? = null,
    val turnCount: Int = 0,
    val pointsByPlayer: Map<PlayerInstanceId, Int> = emptyMap(),
    val declarerTeamPoints: Int? = null,
    val defenseTeamPoints: Int? = null,
    val trumpGameResult: MariashTrumpGameResult? = null,
    val trumpSevenWinner: MariashTrumpSevenWinner? = null,
    val trumpSevenDoublingVariant: MariashGameAction.DoublingVariants? = null,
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
        "trumpGameDeclaration" -> trumpGameDeclaration?.name
        "trumpContractState" -> trumpContractState?.toPublicValue()
        "trumpNegotiationState" -> trumpNegotiationState?.toPublicValue()
        "trumpHundredCalledBy" -> trumpHundredCalledBy?.value
        "trumpSevenCalledBy" -> trumpSevenCalledBy?.value
        "pointsByPlayer" -> pointsByPlayer.mapKeys { it.key.value }
        "declarerTeamPoints" -> declarerTeamPoints
        "defenseTeamPoints" -> defenseTeamPoints
        "trumpGameResult" -> trumpGameResult?.name
        "trumpSevenWinner" -> trumpSevenWinner.toPublicValue()
        "trumpSevenDoublingVariant" -> trumpSevenDoublingVariant?.name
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
        "trumpGameDeclaration" to trumpGameDeclaration?.name,
        "trumpContractState" to trumpContractState?.toPublicValue(),
        "trumpNegotiationState" to trumpNegotiationState?.toPublicValue(),
        "trumpHundredCalledBy" to trumpHundredCalledBy?.value,
        "trumpSevenCalledBy" to trumpSevenCalledBy?.value,
        "pointsByPlayer" to pointsByPlayer.mapKeys { it.key.value },
        "declarerTeamPoints" to declarerTeamPoints,
        "defenseTeamPoints" to defenseTeamPoints,
        "trumpGameResult" to trumpGameResult?.name,
        "trumpSevenWinner" to trumpSevenWinner.toPublicValue(),
        "trumpSevenDoublingVariant" to trumpSevenDoublingVariant?.name,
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

data class MariashTrumpContractState(
    val mainCommitment: MariashTrumpMainCommitment = MariashTrumpMainCommitment.GAME,
    val decisions: List<MariashTrumpCommitmentDecision> = emptyList(),
)

enum class MariashTrumpMainCommitment {
    GAME,
    HUNDRED,
}

enum class MariashTrumpCommitmentTrack {
    MAIN,
    SEVEN,
}

enum class MariashTrumpCommitmentDecisionAction {
    DECLARE,
    PASS,
    DOUBLE,
}

data class MariashTrumpCommitmentDecision(
    val playerId: PlayerInstanceId,
    val track: MariashTrumpCommitmentTrack,
    val action: MariashTrumpCommitmentDecisionAction,
    val doublingVariant: MariashGameAction.DoublingVariants? = null,
    val note: String? = null,
)

private fun MariashTrumpContractState.toPublicValue(): Map<String, Any?> = mapOf(
    "mainCommitment" to mainCommitment.name,
    "decisions" to decisions.map { it.toPublicValue() },
)

private fun MariashTrumpCommitmentDecision.toPublicValue(): Map<String, Any?> = mapOf(
    "playerId" to playerId.value,
    "track" to track.name,
    "action" to action.name,
    "doublingVariant" to doublingVariant?.name,
    "note" to note,
)

data class MariashTrumpNegotiationState(
    val openTracks: Set<MariashTrumpCommitmentTrack> = emptySet(),
    val actorPlayerId: PlayerInstanceId? = null,
    val side: MariashTrumpNegotiationSide = MariashTrumpNegotiationSide.DEFENSE,
    val defenseStep: Int = 1,
    val firstDefenseRoundDoubledTracks: Set<MariashTrumpCommitmentTrack> = emptySet(),
) {
    fun toPublicValue(): Map<String, Any?> = mapOf(
        "openTracks" to openTracks.map { it.name },
        "actorPlayerId" to actorPlayerId?.value,
        "side" to side.name,
        "defenseStep" to defenseStep,
        "firstDefenseRoundDoubledTracks" to firstDefenseRoundDoubledTracks.map { it.name },
    )
}

enum class MariashTrumpNegotiationSide {
    DEFENSE,
    DECLARER,
}

fun MariashPlayState.appendTrumpContractDecision(
    playerId: PlayerInstanceId,
    track: MariashTrumpCommitmentTrack,
    action: MariashTrumpCommitmentDecisionAction,
    doublingVariant: MariashGameAction.DoublingVariants? = null,
    note: String? = null,
): MariashPlayState {
    val contract = trumpContractState ?: MariashTrumpContractState()
    return copy(
        trumpContractState = contract.copy(
            decisions = contract.decisions + MariashTrumpCommitmentDecision(
                playerId = playerId,
                track = track,
                action = action,
                doublingVariant = doublingVariant,
                note = note,
            )
        )
    )
}

fun MariashPlayState.withTrumpMainCommitment(mainCommitment: MariashTrumpMainCommitment): MariashPlayState {
    val contract = trumpContractState ?: MariashTrumpContractState()
    return copy(trumpContractState = contract.copy(mainCommitment = mainCommitment))
}
