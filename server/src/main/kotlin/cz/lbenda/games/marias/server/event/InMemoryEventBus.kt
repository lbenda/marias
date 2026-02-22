package cz.lbenda.games.marias.server.event

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap

/**
 * Event bus for broadcasting game state changes to listeners.
 * Used by WebSocket connections and long-polling endpoints.
 */
interface GameEventBus<T> {
    /**
     * Subscribe to game events, returns Flow of state changes.
     * Flow completes when game is deleted.
     */
    fun subscribe(gameId: String): Flow<T>

    /**
     * Publish state change. Called by GameService after action dispatch.
     */
    fun publish(gameId: String, state: T)

    /**
     * Wait for state change or timeout.
     * @param gameId The game to watch
     * @param currentVersion Version the client currently has
     * @param timeoutMs Maximum time to wait
     * @return New state if changed, null if timeout
     */
    suspend fun waitForChange(gameId: String, currentVersion: Long, timeoutMs: Long): T?

    /**
     * Clean up resources for a game (called when game is deleted).
     */
    fun cleanup(gameId: String)
}

/**
 * In-memory implementation of GameEventBus for single-server deployment.
 * Uses MutableSharedFlow for efficient pub/sub.
 */
class InMemoryEventBus<T : Any>(private val getVersion: (T) -> Long) : GameEventBus<T> {
    // One flow per game, created lazily
    private val flows = ConcurrentHashMap<String, MutableSharedFlow<T>>()

    // Track latest state per game for new subscribers
    private val latestStates = ConcurrentHashMap<String, T>()

    private fun getOrCreateFlow(gameId: String): MutableSharedFlow<T> =
        flows.computeIfAbsent(gameId) {
            MutableSharedFlow(replay = 1, extraBufferCapacity = 16)
        }

    override fun subscribe(gameId: String): Flow<T> =
        getOrCreateFlow(gameId)

    override fun publish(gameId: String, state: T) {
        latestStates[gameId] = state
        val flow = getOrCreateFlow(gameId)
        flow.tryEmit(state)
    }

    override suspend fun waitForChange(
        gameId: String,
        currentVersion: Long,
        timeoutMs: Long
    ): T? {
        // First check if we already have a newer version
        val latest = latestStates[gameId]
        if (latest != null && getVersion(latest) > currentVersion) {
            return latest
        }

        // Wait for a new state with higher version
        val flow = getOrCreateFlow(gameId)
        return withTimeoutOrNull(timeoutMs) {
            flow.filter { getVersion(it) > currentVersion }.first()
        }
    }

    override fun cleanup(gameId: String) {
        flows.remove(gameId)
        latestStates.remove(gameId)
    }
}
