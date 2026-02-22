package cz.lbenda.games.marias.engine.rules.binding;

import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.model.ZonePath
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.model.MariashPlayState

public class MoveToTrickPhaseRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.Binding)
    override fun canApply(state: GameState): Boolean =
            state.pendingActions.isEmpty() &&
                    state.allowedActions.isEmpty() &&
                    (state.customState as? MariashPlayState)?.bindingVariant != null

    override fun apply(state: GameState): GameState =
            state.copy(phase = CommonGamePhase.PlayTricks, awaiting = null)
}
