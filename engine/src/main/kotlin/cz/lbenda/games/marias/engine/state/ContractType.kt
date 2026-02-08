package cz.lbenda.games.marias.engine.state

import kotlinx.serialization.Serializable

/** Contract types available during contract selection (trump games only). */
@Serializable
enum class ContractType {
    GAME,
    SEVEN,
    HUNDRED,
    HUNDRED_SEVEN
}
