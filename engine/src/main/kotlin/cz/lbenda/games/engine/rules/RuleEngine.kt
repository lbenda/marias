package cz.lbenda.games.engine.rules

class RuleEngine<S : Any>(
    private val ruleset: List<Rule<S>>,
    private val makeTrigger: (S) -> Trigger,
    private val maxIterations: Int = 10_000,
) {
    private val rulesByTrigger: Map<Trigger, List<Rule<S>>> =
        ruleset.groupBy { it.trigger }

    private val alwaysRules: List<Rule<S>> =
        rulesByTrigger[Trigger.Any].orEmpty()

    fun run(state0: S): S {
        var state = state0

        for (iteration in 0 until maxIterations) {
            val trigger = makeTrigger(state)
            val candidates = alwaysRules + rulesByTrigger[trigger].orEmpty()

            var changed = false
            for (rule in candidates) {
                if (rule.canApply(state)) {
                    val newState = rule.apply(state)
                    if (newState != state) {
                        state = newState
                        changed = true
                    }
                }
            }

            if (!changed) return state
        }

        error("RuleEngine did not converge within $maxIterations iterations. Possible rule cycle. Trigger=${makeTrigger(state)}")
    }
}
