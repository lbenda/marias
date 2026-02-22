package cz.lbenda.games.marias.server.routes

import cz.lbenda.games.marias.server.dto.EngineActionRequest
import cz.lbenda.games.marias.server.dto.EngineCreateGameRequest
import cz.lbenda.games.marias.server.dto.toEngineResponse
import cz.lbenda.games.marias.server.service.EngineGameService
import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import io.ktor.websocket.*
import kotlinx.coroutines.channels.ClosedReceiveChannelException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class EngineWebSocketMessage(
    val type: String,
    val version: Long? = null,
    val data: cz.lbenda.games.marias.server.dto.EngineGameResponse? = null,
    val message: String? = null
)

private val engineJson = Json {
    prettyPrint = false
    encodeDefaults = true
    ignoreUnknownKeys = true
}

fun Route.engineGameRoutes(service: EngineGameService) {
    route("/engine/games") {
        post {
            val req = call.receive<EngineCreateGameRequest>()
            val result = service.create(req)
            val state = result.state
                ?: return@post call.respond(HttpStatusCode.BadRequest, mapOf("error" to (result.error ?: "Invalid request")))
            call.respond(HttpStatusCode.Created, state.toEngineResponse(req.viewPlayerId))
        }

        get("/{id}/players/{playerId}") {
            val gameId = call.parameters["id"]!!
            val playerId = call.parameters["playerId"]!!
            val state = service.get(gameId)
                ?: return@get call.respond(HttpStatusCode.NotFound, "Game not found")
            call.respond(state.toEngineResponse(playerId))
        }

        // Long/short polling for engine games
        get("/{id}/players/{playerId}/events") {
            val gameId = call.parameters["id"]!!
            val playerId = call.parameters["playerId"]!!

            val currentState = service.get(gameId)
                ?: return@get call.respond(HttpStatusCode.NotFound, "Game not found")

            val ifNoneMatch = call.request.headers[HttpHeaders.IfNoneMatch]
            val clientVersion = parseVersion(ifNoneMatch)
            val prefer = call.request.headers["Prefer"]
            val waitSeconds = parseWaitTime(prefer).coerceAtMost(60)

            call.response.headers.append(HttpHeaders.CacheControl, "no-store")

            if (clientVersion == null || currentState.version > clientVersion) {
                call.response.headers.append(HttpHeaders.ETag, "v${currentState.version}")
                return@get call.respond(currentState.toEngineResponse(playerId))
            }

            if (waitSeconds <= 0) {
                call.response.headers.append(HttpHeaders.ETag, "v${currentState.version}")
                return@get call.respond(HttpStatusCode.NotModified)
            }

            val timeoutMs = waitSeconds * 1000L
            val newState = service.waitForChange(gameId, clientVersion, timeoutMs)
            if (newState != null) {
                call.response.headers.append(HttpHeaders.ETag, "v${newState.version}")
                call.respond(newState.toEngineResponse(playerId))
            } else {
                call.response.headers.append(HttpHeaders.ETag, "v${currentState.version}")
                call.respond(HttpStatusCode.NotModified)
            }
        }

        // WebSocket endpoint for engine games
        webSocket("/{id}/players/{playerId}/ws") {
            val gameId = call.parameters["id"]!!
            val playerId = call.parameters["playerId"]!!

            val initialState = service.get(gameId)
            if (initialState == null) {
                val errorMsg = EngineWebSocketMessage(type = "error", message = "Game not found")
                send(Frame.Text(engineJson.encodeToString(errorMsg)))
                close(CloseReason(CloseReason.Codes.CANNOT_ACCEPT, "Game not found"))
                return@webSocket
            }

            val initialMsg = EngineWebSocketMessage(
                type = "state",
                version = initialState.version,
                data = initialState.toEngineResponse(playerId)
            )
            send(Frame.Text(engineJson.encodeToString(initialMsg)))

            val subscriptionJob = launch {
                service.subscribe(gameId)
                    .onEach { state ->
                        val msg = EngineWebSocketMessage(
                            type = "state",
                            version = state.version,
                            data = state.toEngineResponse(playerId)
                        )
                        send(Frame.Text(engineJson.encodeToString(msg)))
                    }
                    .catch { /* log if needed */ }
                    .collect { }
            }

            try {
                for (frame in incoming) {
                    when (frame) {
                        is Frame.Text -> { /* ignore for now */ }
                        is Frame.Ping -> send(Frame.Pong(frame.data))
                        else -> { }
                    }
                }
            } catch (e: ClosedReceiveChannelException) {
                // normal close
            } catch (e: Exception) {
                // log error if needed
            } finally {
                subscriptionJob.cancel()
            }
        }

        post("/{id}/players/{playerId}/actions") {
            val gameId = call.parameters["id"]!!
            val playerId = call.parameters["playerId"]!!
            val req = call.receive<EngineActionRequest>()

            // First check if the game even exists to return 404
            if (service.get(gameId) == null) {
                return@post call.respond(HttpStatusCode.NotFound, mapOf("error" to "Game not found"))
            }

            val result = service.dispatch(gameId, playerId, req)
            if (result.state == null) {
                return@post call.respond(HttpStatusCode.BadRequest, mapOf("error" to (result.error ?: "Invalid action")))
            }
            call.respond(result.state.toEngineResponse(playerId))
        }

        delete("/{id}") {
            if (service.delete(call.parameters["id"]!!)) call.respond(HttpStatusCode.NoContent)
            else call.respond(HttpStatusCode.NotFound, "Game not found")
        }
    }
}

private fun parseVersion(header: String?): Long? {
    if (header == null) return null
    val cleaned = header.trim().removeSurrounding("\"").removePrefix("v")
    return cleaned.toLongOrNull()
}

private fun parseWaitTime(header: String?): Long {
    if (header == null) return 0L
    val waitMatch = Regex("""wait=(\d+)""").find(header)
    return waitMatch?.groupValues?.get(1)?.toLongOrNull() ?: 0L
}
