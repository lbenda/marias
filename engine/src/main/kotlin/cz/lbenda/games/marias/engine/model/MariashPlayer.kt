package cz.lbenda.games.marias.engine.model

import cz.lbenda.games.engine.model.Player
import cz.lbenda.games.engine.model.PlayerInstanceId
import cz.lbenda.games.engine.model.ZonePath

/**
 * Basic implementation of player
 */
data class MariashPlayer(
    override val id : PlayerInstanceId,
    val playerRole : PlayerRole,
    val path : ZonePath = ZonePath(id.value),
    val handZone : ZonePath = ZonePath(id.value).createSubPath("hand"),
    val trickPileZone : ZonePath = ZonePath(id.value).createSubPath("trackPile"),
    val marriageZone : ZonePath = ZonePath("table").createSubPath(id.value),
) : Player

/**
 * Role of player
 */
enum class PlayerRole {
    CHOOSER, DECLARER, CUTTER, DEALER, DEFENSE, SITTING_OUT
}