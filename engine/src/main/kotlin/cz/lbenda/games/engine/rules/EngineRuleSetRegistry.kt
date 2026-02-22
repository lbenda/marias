package cz.lbenda.games.engine.rules

import cz.lbenda.games.marias.engine.rules.MariasThreePlayerRuleSet

object EngineRuleSetRegistry {
    private val providers: Map<String, EngineRuleSetProvider> = mapOf(
        "marias:three-player:v1" to MariasThreePlayerRuleSet()
    )

    fun get(id: String): EngineRuleSetProvider? = providers[id]
    fun listIds(): Set<String> = providers.keys
}
