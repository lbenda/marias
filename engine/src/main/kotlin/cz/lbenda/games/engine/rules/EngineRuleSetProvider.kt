package cz.lbenda.games.engine.rules

import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.model.GameConfig

interface EngineRuleSetProvider {
    val id: String
    val config: GameConfig
    val rules: List<Rule<GameState>>
    fun makeTrigger(state: GameState): Trigger = Trigger.Phase(state.phase)
}
