package cz.lbenda.games.marias.engine.rules.binding

import cz.lbenda.games.engine.model.AwaitingForPlayer
import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameActionInstanceId
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.model.nextPlayer
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.action.MariashGameActionKinds
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.MariashTrumpCommitmentDecisionAction
import cz.lbenda.games.marias.engine.model.MariashTrumpCommitmentTrack
import cz.lbenda.games.marias.engine.model.PlayerRole
import cz.lbenda.games.marias.engine.model.appendTrumpContractDecision

/**
 * Handles doubling variants other than PASS.
 */
class DoublingActionRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.Binding)

    override fun canApply(state: GameState): Boolean {
        val action = state.pendingActions.firstOrNull { it.kind == MariashGameActionKinds.Doubling } as? MariashGameAction.Doubling
            ?: return false
        return action.variant != null && action.variant != MariashGameAction.DoublingVariants.PASS
    }

    override fun apply(state: GameState): GameState {
        val action = state.pendingActions.firstOrNull { it.kind == MariashGameActionKinds.Doubling } as MariashGameAction.Doubling
        val player = state.players.first { it.id == action.playerId } as MariashPlayer
        val playState = state.customState as? MariashPlayState ?: MariashPlayState()
        val variant = action.variant!!

        val nextDoubling = nextDoublingVariant(variant)
        val availableVariants = if (nextDoubling != null) {
            listOf(MariashGameAction.DoublingVariants.PASS, nextDoubling)
        } else {
            listOf(MariashGameAction.DoublingVariants.PASS)
        }

        val updatedPlayState = playState
            .copy(doublingVariant = variant)
            .appendTrumpContractDecision(
                playerId = player.id,
                track = MariashTrumpCommitmentTrack.MAIN,
                action = MariashTrumpCommitmentDecisionAction.DOUBLE,
                doublingVariant = variant,
                note = "Game/main commitment doubling step",
            )

        return if (player.playerRole == PlayerRole.DEFENSE) {
            // player is defense - the next level binding action has avalible (unitl max) and pass for declarer
            val declarer = state.players.first { (it as MariashPlayer).playerRole == PlayerRole.DECLARER }
            val nextAction = MariashGameAction.Doubling(
                id = GameActionInstanceId("doubling"),
                playerId = declarer.id,
                variant = null,
                availableVariants = availableVariants
            )
            state.copy(
                customState = updatedPlayState,
                pendingActions = emptyList(),
                allowedActions = listOf(nextAction),
                awaiting = AwaitingForPlayer(declarer.id, MariashGameActionKinds.Doubling)
            )
        } else {
            // player is declare - the first defence get avalibe action with pass and higher doubeling vaiant
            val defense1 = state.players.nextPlayer(action.playerId)
            val nextAction = MariashGameAction.Doubling(
                id = GameActionInstanceId("doubling"),
                playerId = defense1.id,
                variant = null,
                availableVariants = availableVariants
            )
            state.copy(
                customState = updatedPlayState,
                pendingActions = emptyList(),
                allowedActions = listOf(nextAction),
                awaiting = AwaitingForPlayer(defense1.id, MariashGameActionKinds.Doubling)
            )
        }
    }

    private fun nextDoublingVariant(variant: MariashGameAction.DoublingVariants): MariashGameAction.DoublingVariants? {
        val entries = MariashGameAction.DoublingVariants.entries
        val nextIdx = entries.indexOf(variant) + 1
        return if (nextIdx < entries.size) entries[nextIdx] else null
    }
}
