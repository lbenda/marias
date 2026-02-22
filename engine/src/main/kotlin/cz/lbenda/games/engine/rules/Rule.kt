package cz.lbenda.games.engine.rules

import cz.lbenda.games.engine.model.GamePhase
import cz.lbenda.games.engine.model.GameActionKind

interface Rule<S : Any> {
    val trigger: Trigger
    fun canApply(state: S): Boolean
    fun apply(state: S): S
}

sealed interface Trigger {
    data object Any : Trigger
    data class ActionKind(val kind: GameActionKind) : Trigger
    data class Phase(val flowStatus: GamePhase) : Trigger
}
