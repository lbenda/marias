package cz.lbenda.games.marias.engine.state

import kotlinx.serialization.Serializable

/** Sides in the contract selection phase for alternating doubling rules. */
@Serializable
enum class Side {
    DECLARER,
    DEFENSE
}
