package cz.lbenda.games.engine.rules

import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GamePhase
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class RuleEngineTest {

    private data class TestState(
        val phase: GamePhase,
        val value: Int,
    )

    @Test
    fun runAppliesRulesUntilStable() {
        val anyRule = object : Rule<TestState> {
            override val trigger: Trigger = Trigger.Any
            override fun canApply(state: TestState): Boolean = state.value == 0
            override fun apply(state: TestState): TestState = state.copy(value = 1)
        }
        val phaseRule = object : Rule<TestState> {
            override val trigger: Trigger = Trigger.Phase(CommonGamePhase.WaitForPlayerToJoin)
            override fun canApply(state: TestState): Boolean = state.value == 1
            override fun apply(state: TestState): TestState = state.copy(
                phase = CommonGamePhase.NotStarted,
                value = 2
            )
        }

        val engine = RuleEngine(
            ruleset = listOf(anyRule, phaseRule),
            makeTrigger = { Trigger.Phase(it.phase) }
        )

        val result = engine.run(TestState(CommonGamePhase.WaitForPlayerToJoin, 0))
        assertEquals(CommonGamePhase.NotStarted, result.phase)
        assertEquals(2, result.value)
    }

    @Test
    fun runThrowsWhenNotConverging() {
        val togglingRule = object : Rule<TestState> {
            override val trigger: Trigger = Trigger.Any
            override fun canApply(state: TestState): Boolean = true
            override fun apply(state: TestState): TestState =
                state.copy(
                    phase = if (state.phase == CommonGamePhase.WaitForPlayerToJoin)
                        CommonGamePhase.NotStarted else CommonGamePhase.WaitForPlayerToJoin,
                    value = state.value + 1
                )
        }

        val engine = RuleEngine(
            ruleset = listOf(togglingRule),
            makeTrigger = { Trigger.Phase(it.phase) },
            maxIterations = 5
        )

        assertThrows(IllegalStateException::class.java) {
            engine.run(TestState(CommonGamePhase.WaitForPlayerToJoin, 0))
        }
    }
}
