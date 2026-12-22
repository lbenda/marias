package cz.lbenda.games.marias.engine.rules.binding

import cz.lbenda.games.engine.model.AwaitingForPlayer
import cz.lbenda.games.engine.model.CardExposure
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
import cz.lbenda.games.marias.engine.model.MariashTrumpMainCommitment
import cz.lbenda.games.marias.engine.model.PlayerRole
import cz.lbenda.games.marias.engine.model.appendTrumpContractDecision
import cz.lbenda.games.marias.engine.model.withTrumpMainCommitment

/**
 * Applies declarer's TRUMP_GAME declaration (nothing / 100 / 7 / 100+7),
 * reveals trump card, and lets the first defense choose a TRUMP_GAME response
 * (declare 100/7 if missing, or choose to double game/seven).
 */
class TrumpGameDeclarationRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.Binding)

    override fun canApply(state: GameState): Boolean {
        val action = state.pendingActions.firstOrNull { it.kind == MariashGameActionKinds.TrumpGameDeclaration }
            as? MariashGameAction.TrumpGameDeclaration ?: return false
        val playState = state.customState as? MariashPlayState ?: return false
        return playState.bindingVariant == MariashGameAction.BindingVariants.TRUMP_GAME && action.variant != null
    }

    override fun apply(state: GameState): GameState {
        val action = state.pendingActions.first { it.kind == MariashGameActionKinds.TrumpGameDeclaration } as MariashGameAction.TrumpGameDeclaration
        val playState = state.customState as? MariashPlayState ?: MariashPlayState()
        val declarer = state.players.first { (it as MariashPlayer).playerRole == PlayerRole.DECLARER } as MariashPlayer
        val firstDefense = state.players.nextPlayer(declarer.id) as MariashPlayer
        val updatedCards = state.cards.map { card ->
            if (card.zone == playState.trumpZone) card.copy(cardExposure = CardExposure.FaceUp) else card
        }
        var updatedPlayState = playState.copy(
            trumpGameDeclaration = action.variant,
            trumpHundredCalledBy = if (declaresHundred(action.variant)) declarer.id else playState.trumpHundredCalledBy,
            trumpSevenCalledBy = if (declaresSeven(action.variant)) declarer.id else playState.trumpSevenCalledBy,
        )
        if (declaresHundred(action.variant)) {
            updatedPlayState = updatedPlayState
                .withTrumpMainCommitment(MariashTrumpMainCommitment.HUNDRED)
                .appendTrumpContractDecision(
                    playerId = declarer.id,
                    track = MariashTrumpCommitmentTrack.MAIN,
                    action = MariashTrumpCommitmentDecisionAction.DECLARE,
                    note = "DECLARER called HUNDRED",
                )
        }
        if (declaresSeven(action.variant)) {
            updatedPlayState = updatedPlayState.appendTrumpContractDecision(
                playerId = declarer.id,
                track = MariashTrumpCommitmentTrack.SEVEN,
                action = MariashTrumpCommitmentDecisionAction.DECLARE,
                note = "DECLARER called SEVEN",
            )
        }
        val defenseChoiceAction = MariashGameAction.TrumpGameDefenseChoice(
            id = GameActionInstanceId("trump-game-defense-choice"),
            playerId = firstDefense.id,
            variant = null,
            availableVariants = availableDefenseVariants(action.variant!!),
        )

        return state.copy(
            cards = updatedCards,
            customState = updatedPlayState,
            pendingActions = emptyList(),
            allowedActions = listOf(defenseChoiceAction),
            awaiting = AwaitingForPlayer(firstDefense.id, MariashGameActionKinds.TrumpGameDefenseChoice),
        )
    }

    private fun availableDefenseVariants(
        declaration: MariashGameAction.TrumpGameDeclarationVariants
    ): List<MariashGameAction.TrumpGameDefenseChoiceVariants> {
        val variants = mutableListOf(
            MariashGameAction.TrumpGameDefenseChoiceVariants.PASS,
            MariashGameAction.TrumpGameDefenseChoiceVariants.DOUBLE_GAME,
        )

        if (!declaresHundred(declaration) && !declaresSeven(declaration)) {
            variants += MariashGameAction.TrumpGameDefenseChoiceVariants.DECLARE_HUNDRED
            variants += MariashGameAction.TrumpGameDefenseChoiceVariants.DECLARE_SEVEN
            variants += MariashGameAction.TrumpGameDefenseChoiceVariants.DECLARE_HUNDRED_SEVEN
        } else {
            if (!declaresHundred(declaration)) variants += MariashGameAction.TrumpGameDefenseChoiceVariants.DECLARE_HUNDRED
            if (!declaresSeven(declaration)) variants += MariashGameAction.TrumpGameDefenseChoiceVariants.DECLARE_SEVEN
            if (declaresSeven(declaration)) {
                variants += MariashGameAction.TrumpGameDefenseChoiceVariants.DOUBLE_SEVEN
                variants += MariashGameAction.TrumpGameDefenseChoiceVariants.DOUBLE_BOTH
            }
        }

        return variants
    }

    private fun declaresHundred(variant: MariashGameAction.TrumpGameDeclarationVariants?) =
        variant == MariashGameAction.TrumpGameDeclarationVariants.HUNDRED ||
                variant == MariashGameAction.TrumpGameDeclarationVariants.HUNDRED_SEVEN

    private fun declaresSeven(variant: MariashGameAction.TrumpGameDeclarationVariants?) =
        variant == MariashGameAction.TrumpGameDeclarationVariants.SEVEN ||
                variant == MariashGameAction.TrumpGameDeclarationVariants.HUNDRED_SEVEN
}
