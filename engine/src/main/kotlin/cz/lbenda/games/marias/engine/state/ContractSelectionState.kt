package cz.lbenda.games.marias.engine.state

import kotlinx.serialization.Serializable

@Serializable
data class Commitment(
    val id: String,
    val contractType: ContractType,
    val ownerId: String,
    val ownerSide: Side,
    val doublingLevel: Int = 0,
    val lastDoubledBySide: Side? = null
)

@Serializable
data class OpenHandState(
    val declaringPlayerId: String,
    val defenseResponses: Map<String, Boolean> = emptyMap()
) {
    val resolved: Boolean get() = defenseResponses.size == 2
    val accepted: Boolean get() = resolved && defenseResponses.values.all { it }
}

@Serializable
data class ContractSelectionState(
    val declarerCommitment: Commitment? = null,
    val defenseCommitments: List<Commitment> = emptyList(),
    val currentResponderId: String? = null,
    val acceptedSinceLastRaise: Set<String> = emptySet(),
    val openHand: OpenHandState? = null,
    val waitingForOpenHandResponse: Boolean = false,
    val nextCommitmentId: Int = 1
)
