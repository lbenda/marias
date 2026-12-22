package cz.lbenda.games.marias.engine.rules.binding

import cz.lbenda.games.engine.model.AwaitingForPlayer
import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.action.MariashGameActionKinds
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.MariashTrumpCommitmentDecisionAction
import cz.lbenda.games.marias.engine.model.MariashTrumpCommitmentTrack
import cz.lbenda.games.marias.engine.model.MariashTrumpMainCommitment
import cz.lbenda.games.marias.engine.model.MariashTrumpNegotiationSide
import cz.lbenda.games.marias.engine.model.MariashTrumpNegotiationState
import cz.lbenda.games.marias.engine.model.PlayerRole
import cz.lbenda.games.marias.engine.model.appendTrumpContractDecision
import cz.lbenda.games.marias.engine.model.withTrumpMainCommitment

/**
 * Applies the first defense TRUMP_GAME response after declarer declaration.
 *
 * Supports declaration choices after declarer declaration:
 * - declaring HUNDRED / SEVEN / HUNDRED_SEVEN (if declarer did not call them)
 * - PASS
 *
 * After declarations are resolved, starts TRUMP_GAME commitment negotiation
 * (MAIN and optionally SEVEN tracks) with dedicated commitment-choice actions.
 */
class TrumpGameDefenseChoiceRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.Binding)

    override fun canApply(state: GameState): Boolean {
        val action = state.pendingActions.firstOrNull { it.kind == MariashGameActionKinds.TrumpGameDefenseChoice }
            as? MariashGameAction.TrumpGameDefenseChoice ?: return false
        val playState = state.customState as? MariashPlayState ?: return false
        return playState.bindingVariant == MariashGameAction.BindingVariants.TRUMP_GAME && action.variant != null
    }

    override fun apply(state: GameState): GameState {
        val action = state.pendingActions.first { it.kind == MariashGameActionKinds.TrumpGameDefenseChoice } as MariashGameAction.TrumpGameDefenseChoice
        val actor = state.players.first { it.id == action.playerId } as MariashPlayer
        val playState = state.customState as? MariashPlayState ?: MariashPlayState()

        var updatedPlayState = playState
        when (action.variant!!) {
            MariashGameAction.TrumpGameDefenseChoiceVariants.DECLARE_HUNDRED -> {
                updatedPlayState = updatedPlayState
                    .copy(trumpHundredCalledBy = actor.id)
                    .withTrumpMainCommitment(MariashTrumpMainCommitment.HUNDRED)
                    .appendTrumpContractDecision(actor.id, MariashTrumpCommitmentTrack.MAIN, MariashTrumpCommitmentDecisionAction.DECLARE, note = "DEFENSE called HUNDRED")
            }
            MariashGameAction.TrumpGameDefenseChoiceVariants.DECLARE_SEVEN -> {
                updatedPlayState = updatedPlayState
                    .copy(trumpSevenCalledBy = actor.id)
                    .appendTrumpContractDecision(actor.id, MariashTrumpCommitmentTrack.SEVEN, MariashTrumpCommitmentDecisionAction.DECLARE, note = "DEFENSE called SEVEN")
            }
            MariashGameAction.TrumpGameDefenseChoiceVariants.DECLARE_HUNDRED_SEVEN -> {
                updatedPlayState = updatedPlayState
                    .copy(trumpHundredCalledBy = actor.id, trumpSevenCalledBy = actor.id)
                    .withTrumpMainCommitment(MariashTrumpMainCommitment.HUNDRED)
                    .appendTrumpContractDecision(actor.id, MariashTrumpCommitmentTrack.MAIN, MariashTrumpCommitmentDecisionAction.DECLARE, note = "DEFENSE called HUNDRED")
                    .appendTrumpContractDecision(actor.id, MariashTrumpCommitmentTrack.SEVEN, MariashTrumpCommitmentDecisionAction.DECLARE, note = "DEFENSE called SEVEN")
            }
            MariashGameAction.TrumpGameDefenseChoiceVariants.PASS -> {
                updatedPlayState = updatedPlayState.appendTrumpContractDecision(
                    actor.id,
                    MariashTrumpCommitmentTrack.MAIN,
                    MariashTrumpCommitmentDecisionAction.PASS,
                    note = "DEFENSE passed TRUMP_GAME response",
                )
            }
            MariashGameAction.TrumpGameDefenseChoiceVariants.DOUBLE_GAME,
            MariashGameAction.TrumpGameDefenseChoiceVariants.DOUBLE_SEVEN,
            MariashGameAction.TrumpGameDefenseChoiceVariants.DOUBLE_BOTH -> {
                // Backward-compatible support: interpret as immediate start of negotiation,
                // with the actual double performed in the commitment-choice step.
                updatedPlayState = updatedPlayState.appendTrumpContractDecision(
                    actor.id,
                    when (action.variant) {
                        MariashGameAction.TrumpGameDefenseChoiceVariants.DOUBLE_SEVEN -> MariashTrumpCommitmentTrack.SEVEN
                        else -> MariashTrumpCommitmentTrack.MAIN
                    },
                    MariashTrumpCommitmentDecisionAction.PASS,
                    note = "Legacy defense choice variant encountered; starting commitment negotiation",
                )
            }
        }
        val activeTracks = buildSet {
            add(MariashTrumpCommitmentTrack.MAIN)
            if (updatedPlayState.trumpSevenCalledBy != null) add(MariashTrumpCommitmentTrack.SEVEN)
        }
        val negotiation = MariashTrumpNegotiationState(
            openTracks = activeTracks,
            actorPlayerId = actor.id,
            side = MariashTrumpNegotiationSide.DEFENSE,
            defenseStep = 1,
            firstDefenseRoundDoubledTracks = emptySet(),
        )
        val choiceVariant = when (action.variant) {
            MariashGameAction.TrumpGameDefenseChoiceVariants.DOUBLE_GAME ->
                MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_MAIN
            MariashGameAction.TrumpGameDefenseChoiceVariants.DOUBLE_SEVEN ->
                MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_SEVEN
            MariashGameAction.TrumpGameDefenseChoiceVariants.DOUBLE_BOTH ->
                MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_BOTH
            else -> null
        }

        val commitmentAction = MariashGameAction.TrumpGameCommitmentChoice(
            id = cz.lbenda.games.engine.model.GameActionInstanceId("trump-game-commitment-choice"),
            playerId = actor.id,
            variant = choiceVariant,
            availableVariants = availableCommitmentChoiceVariants(activeTracks),
        )
        return if (choiceVariant != null) {
            state.copy(
                customState = updatedPlayState.copy(trumpNegotiationState = negotiation),
                pendingActions = listOf(commitmentAction),
                allowedActions = emptyList(),
                awaiting = null,
            )
        } else {
            state.copy(
                customState = updatedPlayState.copy(trumpNegotiationState = negotiation),
                pendingActions = emptyList(),
                allowedActions = listOf(commitmentAction.copy(variant = null)),
                awaiting = AwaitingForPlayer(actor.id, MariashGameActionKinds.TrumpGameCommitmentChoice),
            )
        }
    }

    private fun availableCommitmentChoiceVariants(
        openTracks: Set<MariashTrumpCommitmentTrack>
    ): List<MariashGameAction.TrumpGameCommitmentChoiceVariants> {
        val hasMain = MariashTrumpCommitmentTrack.MAIN in openTracks
        val hasSeven = MariashTrumpCommitmentTrack.SEVEN in openTracks
        return when {
            hasMain && hasSeven -> listOf(
                MariashGameAction.TrumpGameCommitmentChoiceVariants.PASS_ALL,
                MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_MAIN,
                MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_SEVEN,
                MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_BOTH,
                MariashGameAction.TrumpGameCommitmentChoiceVariants.PASS_MAIN_DOUBLE_SEVEN,
                MariashGameAction.TrumpGameCommitmentChoiceVariants.PASS_SEVEN_DOUBLE_MAIN,
            )
            hasMain -> listOf(
                MariashGameAction.TrumpGameCommitmentChoiceVariants.PASS_ALL,
                MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_MAIN,
            )
            hasSeven -> listOf(
                MariashGameAction.TrumpGameCommitmentChoiceVariants.PASS_ALL,
                MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_SEVEN,
            )
            else -> listOf(MariashGameAction.TrumpGameCommitmentChoiceVariants.PASS_ALL)
        }
    }
}
