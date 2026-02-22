package cz.lbenda.games.marias.server.service

import cz.lbenda.games.engine.actions.CommonGameAction
import cz.lbenda.games.engine.actions.CommonGameActionKinds
import cz.lbenda.games.engine.model.BasicPlayer
import cz.lbenda.games.engine.model.GameAction
import cz.lbenda.games.engine.model.GameActionInstanceId
import cz.lbenda.games.engine.model.GameInstanceId
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.model.PlayerInstanceId
import cz.lbenda.games.engine.model.RuleSetId
import cz.lbenda.games.engine.rules.EngineRuleSetProvider
import cz.lbenda.games.engine.rules.EngineRuleSetRegistry
import cz.lbenda.games.engine.rules.RuleEngine
import cz.lbenda.games.engine.model.GameActionKind
import cz.lbenda.games.marias.server.dto.EngineActionRequest
import cz.lbenda.games.marias.server.dto.EngineCreateGameRequest
import cz.lbenda.games.marias.server.event.GameEventBus
import cz.lbenda.games.marias.server.event.InMemoryEventBus
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.*
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class EngineDispatchResult(
    val state: GameState? = null,
    val error: String? = null,
)

data class EngineGameEntry(
    val state: GameState,
    val ruleset: EngineRuleSetProvider
)

class EngineGameService(
    private val eventBus: GameEventBus<GameState> = InMemoryEventBus { it.version }
) {
    private val games = ConcurrentHashMap<String, EngineGameEntry>()

    fun create(req: EngineCreateGameRequest): EngineDispatchResult {
        val ruleset = EngineRuleSetRegistry.get(req.ruleSetId)
            ?: return EngineDispatchResult(error = "Unknown ruleSetId")
        if (req.players.isEmpty()) return EngineDispatchResult(error = "At least one player id is required")
        val id = GameInstanceId(UUID.randomUUID().toString())
        val ruleSetId = RuleSetId(req.ruleSetId)
        val creatorId = PlayerInstanceId(req.players.first().id)
        val state0 = GameState(
            id = id,
            ruleSetId = ruleSetId,
            config = ruleset.config,
            gameSeed = req.gameSeed ?: System.currentTimeMillis(),
            pendingActions = listOf(
                CommonGameAction.JoinPlayer(
                    id = GameActionInstanceId("join-${creatorId.value}"),
                    playerId = creatorId,
                    player = BasicPlayer(creatorId)
                )
            ),
            version = 1
        )
        val engine = RuleEngine(ruleset.rules, ruleset::makeTrigger)
        val state = engine.run(state0)
        games[id.value] = EngineGameEntry(state, ruleset)
        eventBus.publish(id.value, state)
        return EngineDispatchResult(state = state)
    }

    fun get(gameId: String): GameState? = games[gameId]?.state

    fun dispatch(gameId: String, playerId: String, req: EngineActionRequest): EngineDispatchResult {
        val entry = games[gameId] ?: return EngineDispatchResult(error = "Game not found")
        val state = entry.state
        val action = resolveAction(state, playerId, req) ?: return EngineDispatchResult(error = "Invalid action request")
        val engine = RuleEngine(entry.ruleset.rules, entry.ruleset::makeTrigger)
        val nextPending = if (action.kind == CommonGameActionKinds.JoinToGame) {
            listOf(action)
        } else {
            state.pendingActions + action
        }
        val nextState = engine.run(
            state.copy(
                pendingActions = nextPending,
                allowedActions = emptyList(),
                awaiting = null,
                version = state.version + 1
            )
        )
        games[gameId] = entry.copy(state = nextState)
        eventBus.publish(gameId, nextState)
        return EngineDispatchResult(state = nextState)
    }

    fun delete(gameId: String): Boolean {
        val removed = games.remove(gameId) != null
        if (removed) {
            eventBus.cleanup(gameId)
        }
        return removed
    }

    /** Wait for state change (used by long polling) */
    suspend fun waitForChange(gameId: String, currentVersion: Long, timeoutMs: Long): GameState? =
        eventBus.waitForChange(gameId, currentVersion, timeoutMs)

    /** Subscribe to state changes (used by WebSocket) */
    fun subscribe(gameId: String): Flow<GameState> = eventBus.subscribe(gameId)

    private fun resolveAction(state: GameState, playerId: String, req: EngineActionRequest): GameAction? {
        val baseAction: GameAction = (if (req.actionId != null) {
            state.allowedActions.firstOrNull { it.id.value == req.actionId }
                ?: state.pendingActions.firstOrNull { it.id.value == req.actionId }
        } else if (req.kind != null) {
            val kind = GameActionKind(req.kind)
            state.allowedActions.firstOrNull { it.kind == kind }
                ?: state.pendingActions.firstOrNull { it.kind == kind }
        } else {
            null
        }) ?: return null

        if (baseAction.playerId != null && baseAction.playerId!!.value != playerId) {
            return null
        }

        var action = baseAction
        req.cardIds?.forEachIndexed { index, cardId ->
            action = action.setParam("cardIds[$index]", cardId)
        }
        req.params?.forEach { (name, value) ->
            action = action.setParam(name, value.toKotlinType())
        }
        return action
    }

    private fun JsonElement?.toKotlinType(): Any? = when (this) {
        null -> null
        is JsonNull -> null
        is JsonPrimitive -> {
            if (isString) content
            else {
                booleanOrNull ?: longOrNull ?: doubleOrNull ?: content
            }
        }
        is JsonArray -> map { it.toKotlinType() }
        is JsonObject -> mapValues { it.value.toKotlinType() }
    }
}
