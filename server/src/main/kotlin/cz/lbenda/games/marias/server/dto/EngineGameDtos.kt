package cz.lbenda.games.marias.server.dto

import cz.lbenda.games.engine.actions.AffectZoneGameAction
import cz.lbenda.games.engine.actions.CardGameAction
import cz.lbenda.games.engine.actions.MovesToZoneGameAction
import cz.lbenda.games.engine.actions.VariantsGameAction
import cz.lbenda.games.engine.model.AwaitingForPlayer
import cz.lbenda.games.engine.model.CardExposure
import cz.lbenda.games.engine.model.GameAction
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.model.Player
import cz.lbenda.games.engine.model.PlayerInstanceId
import cz.lbenda.games.engine.model.PlayCard
import cz.lbenda.games.engine.model.ZoneDef
import cz.lbenda.games.engine.model.GameCustomState
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*

@Serializable
data class EngineCreateGameRequest(
    val ruleSetId: String,
    val gameSeed: Long? = null,
    val players: List<EnginePlayerRequest> = emptyList(),
    val viewPlayerId: String? = null,
)

@Serializable
data class EnginePlayerRequest(
    val id: String,
)

@Serializable
data class EngineActionRequest(
    val actionId: String? = null,
    val kind: String? = null,
    val variant: String? = null,
    val cardIds: List<String>? = null,
    val zone: String? = null,
    val toZone: String? = null,
    val params: Map<String, JsonElement?>? = null,
)

@Serializable
data class EngineGameResponse(
    val id: String,
    val ruleSetId: String,
    val phase: String,
    val gameSeed: Long,
    val players: List<EnginePlayerDto>,
    val zones: List<EngineZoneDto>,
    val cards: List<EngineCardDto>,
    val awaiting: EngineAwaitingDto?,
    val pendingActions: List<EngineActionDto>,
    val allowedActions: List<EngineActionDto>,
    val customState: Map<String, JsonElement?>? = null,
)

@Serializable
data class EnginePlayerDto(
    val id: String,
    val role: String? = null,
)

@Serializable
data class EngineZoneDto(
    val path: String,
    val kind: String,
    val parent: String? = null,
    val capacity: Int? = null,
    val slots: List<String>? = null,
)

@Serializable
data class EngineCardDto(
    val id: String? = null,
    val zone: String,
    val index: Int,
    val slot: String? = null,
    val exposure: String,
    val revealedTo: List<String>? = null,
    val deckTypeId: String? = null,
    val suitId: String? = null,
    val rankId: String? = null,
    val backSuitId: String? = null,
)

@Serializable
data class EngineAwaitingDto(
    val playerId: String,
    val prompt: String,
    val details: String? = null,
)

@Serializable
data class EngineActionDto(
    val id: String,
    val kind: String,
    val interaction: String,
    val params: Map<String, JsonElement?>? = null,
)

fun GameState.toEngineResponse(viewerId: String? = null): EngineGameResponse {
    val viewer = viewerId?.let { PlayerInstanceId(it) }
    return EngineGameResponse(
        id = id.value,
        ruleSetId = ruleSetId.value,
        phase = phaseName(phase),
        gameSeed = gameSeed,
        players = players.map { it.toDto() },
        zones = zones.map { it.toDto() },
        cards = cards.map { it.toDto(viewer) },
        awaiting = (awaiting as? AwaitingForPlayer)?.toDto(),
        pendingActions = pendingActions.map { it.toDto() },
        allowedActions = allowedActions
            .filter { viewer == null || it.playerId == viewer }
            .map { it.toDto() },
        customState = customState.toDto(),
    )
}

private fun Player.toDto(): EnginePlayerDto = when (this) {
    is MariashPlayer -> EnginePlayerDto(
        id = id.value,
        role = playerRole.name,
    )
    else -> EnginePlayerDto(
        id = id.value,
    )
}

private fun ZoneDef.toDto() = EngineZoneDto(
    path = path.value,
    kind = kind.name,
    parent = parent?.value,
    capacity = capacity,
    slots = slots?.map { it.value }
)

private fun PlayCard.toDto(viewerId: PlayerInstanceId?): EngineCardDto {
    val visible = canSeeCard(this, viewerId)
    val exposureName = when (val exp = cardExposure) {
        is CardExposure.FaceDown -> "FaceDown"
        is CardExposure.FaceUp -> "FaceUp"
        is CardExposure.RevealedTo -> "RevealedTo"
    }
    val revealedTo = (cardExposure as? CardExposure.RevealedTo)
        ?.playerIds
        ?.map { it.value }
        ?.takeIf { visible }
    return EngineCardDto(
        id = if (visible) id.value else null,
        zone = zone.value,
        index = index,
        slot = slot?.value,
        exposure = exposureName,
        revealedTo = revealedTo,
        deckTypeId = deckTypeId.value,
        suitId = if (visible) suitId.value else null,
        rankId = if (visible) rankId.value else null,
        backSuitId = backSuitId.value
    )
}

private fun AwaitingForPlayer.toDto() = EngineAwaitingDto(
    playerId = playerId.value,
    prompt = prompt.value,
    details = details
)

private fun GameAction.toDto(): EngineActionDto {
    val params = allParams().takeIf { it.isNotEmpty() }?.mapValues { it.value.toJsonElement() }
    return EngineActionDto(
        id = id.value,
        kind = kind.value,
        interaction = interaction.name,
        params = params
    )
}

private fun Any?.toJsonElement(): JsonElement = when (this) {
    null -> JsonNull
    is JsonElement -> this
    is Boolean -> JsonPrimitive(this)
    is Number -> JsonPrimitive(this)
    is String -> JsonPrimitive(this)
    is Iterable<*> -> buildJsonArray {
        forEach { add(it.toJsonElement()) }
    }
    is Map<*, *> -> buildJsonObject {
        forEach { (key, value) -> put(key.toString(), value.toJsonElement()) }
    }
    else -> JsonPrimitive(toString())
}

private fun GameCustomState?.toDto(): Map<String, JsonElement?>? = this?.getPublicParams()?.takeIf { it.isNotEmpty() }?.mapValues {
    it.value.toJsonElement()
}

private fun canSeeCard(card: PlayCard, viewerId: PlayerInstanceId?): Boolean {
    return when (val exp = card.cardExposure) {
        is CardExposure.FaceUp -> true
        is CardExposure.FaceDown -> false
        is CardExposure.RevealedTo -> viewerId != null && exp.playerIds.contains(viewerId)
    }
}

private fun phaseName(phase: cz.lbenda.games.engine.model.GamePhase): String {
    return phase.toString()
}
