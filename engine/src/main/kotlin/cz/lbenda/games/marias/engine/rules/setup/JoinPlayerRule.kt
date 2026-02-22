package cz.lbenda.games.marias.engine.rules.setup

import cz.lbenda.games.engine.actions.CommonGameAction
import cz.lbenda.games.engine.actions.CommonGameActionKinds
import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.model.ZonePath
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole

class JoinPlayerRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.WaitForPlayerToJoin)
    override fun canApply(state: GameState): Boolean = state.pendingActions.isNotEmpty() && state.pendingActions.all { it.kind == CommonGameActionKinds.JoinToGame }
    override fun apply(state: GameState): GameState {
        val players = state.players.toMutableList()
        for (pendingAction in state.pendingActions.filterIsInstance<CommonGameAction.JoinPlayer>())
        {
            if (pendingAction.player == null)
            {
                continue;
            }
            players += MariashPlayer(id = pendingAction.player.id,
                if (players.size == 0) PlayerRole.CUTTER else if (players.size == 1) PlayerRole.DEALER else PlayerRole.CHOOSER,
                ZonePath(pendingAction.player.id.value),
                ZonePath(pendingAction.player.id.value).createSubPath("hand"),
                ZonePath(pendingAction.player.id.value).createSubPath("trickPile"),
            )
        }
        return state.copy(players = players,
            phase = if (players.size == state.config.maxPlayers) CommonGamePhase.NotStarted else CommonGamePhase.WaitForPlayerToJoin,
            pendingActions = emptyList(),
            allowedActions = emptyList(),
            customState = state.customState ?: MariashPlayState(),
            awaiting = null,
        )
    }
}
