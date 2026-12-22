package cz.lbenda.games.marias.engine.rules.binding

import cz.lbenda.games.engine.model.AwaitingForPlayer
import cz.lbenda.games.engine.model.CardExposure
import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameActionInstanceId
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.model.moveCardToZone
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
 * Handles PASS in doubling phase.
 */
class DoublingPassRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.Binding)

    override fun canApply(state: GameState): Boolean {
        val action = state.pendingActions.firstOrNull { it.kind == MariashGameActionKinds.Doubling } as? MariashGameAction.Doubling
            ?: return false
        return action.variant == MariashGameAction.DoublingVariants.PASS
    }

    override fun apply(state: GameState): GameState {
        val action = state.pendingActions.firstOrNull { it.kind == MariashGameActionKinds.Doubling } as MariashGameAction.Doubling
        val player = state.players.first { it.id == action.playerId } as MariashPlayer
        val playState = state.customState as? MariashPlayState ?: MariashPlayState()

        val nextPlayer = state.players.nextPlayer(action.playerId) as MariashPlayer

        val passRecordedPlayState = playState.appendTrumpContractDecision(
            playerId = player.id,
            track = MariashTrumpCommitmentTrack.MAIN,
            action = MariashTrumpCommitmentDecisionAction.PASS,
            note = "Game/main commitment pass",
        )

        return when {
            // if it's first defense after declare, then next defense get same Doubeling avalible action
            player.playerRole == PlayerRole.DEFENSE && nextPlayer.playerRole == PlayerRole.DEFENSE -> {
                val availableVariants = if (action.availableVariants.size > 1) {
                    listOf(
                        MariashGameAction.DoublingVariants.PASS,
                        action.availableVariants[1]
                    )
                } else {
                    listOf(
                        MariashGameAction.DoublingVariants.PASS,
                        MariashGameAction.DoublingVariants.DOUBLE
                    )
                }
                val doublingAction = MariashGameAction.Doubling(
                    id = GameActionInstanceId("doubling"),
                    playerId = nextPlayer.id,
                    variant = null,
                    availableVariants = availableVariants
                )
                state.copy(
                    customState = passRecordedPlayState,
                    pendingActions = emptyList(),
                    allowedActions = listOf(doublingAction),
                    awaiting = AwaitingForPlayer(nextPlayer.id, MariashGameActionKinds.Doubling)
                )
            }
            // if it's second (last) defense or declarer then the MariashPlayState.doubelingVariant is leave if is non null or set to PASS if is null.
            else -> {
                val trumpCard = state.cardsInZone(playState.trumpZone).firstOrNull()
                var cards = state.cards
                if (trumpCard != null) {
                    val declarer = state.players.first { (it as MariashPlayer).playerRole == PlayerRole.DECLARER } as MariashPlayer
                    cards = cards.moveCardToZone(declarer.handZone, trumpCard.id, CardExposure.RevealedTo(setOf(declarer.id)))
                }
                val finalDoubling = playState.doublingVariant ?: MariashGameAction.DoublingVariants.PASS
                state.copy(
                    customState = passRecordedPlayState.copy(doublingVariant = finalDoubling),
                    pendingActions = emptyList(),
                    allowedActions = emptyList(),
                    awaiting = null,
                    cards = cards,
                )
            }
        }
    }
}
