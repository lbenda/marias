package cz.lbenda.games.marias.engine.rules

import cz.lbenda.games.engine.model.CommonGameConfig
import cz.lbenda.games.engine.model.GameConfig
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.rules.CreatePlayerJoinActionRule
import cz.lbenda.games.engine.rules.EngineRuleSetProvider
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.marias.engine.rules.binding.*
import cz.lbenda.games.marias.engine.rules.payment.TrumpGameBindingPaymentRule
import cz.lbenda.games.marias.engine.rules.prepare.*
import cz.lbenda.games.marias.engine.rules.scoring.MoveToBindingPaymentPhaseRule
import cz.lbenda.games.marias.engine.rules.scoring.TrumpGameScoringRule
import cz.lbenda.games.marias.engine.rules.scoring.TrumpGameSevenWinnerRule
import cz.lbenda.games.marias.engine.rules.setup.*
import cz.lbenda.games.marias.engine.rules.trick.FirstCardInTrickRule
import cz.lbenda.games.marias.engine.rules.trick.GameTrickPlayRule
import cz.lbenda.games.marias.engine.rules.trick.MoveToScoringPhaseRule
import cz.lbenda.games.marias.engine.rules.trick.TrickResolutionRule

class MariasThreePlayerRuleSet : EngineRuleSetProvider {
    override val id: String = "marias:three-player:v1"
    override val config: GameConfig = CommonGameConfig(
        minPlayers = 3,
        maxPlayers = 3,
        deckSize = 32
    )
    override val rules: List<Rule<GameState>> = listOf(
        CreatePlayerJoinActionRule(),
        JoinPlayerRule(),
        CreateZonesRule(),
        CreateDeckRule(),
        MoveToTurnPreparePhase(),
        AddCutTheDeckActionRule(),
        CutTheDeckRule(),
        FirstHalfDealDeckRule(),
        TrumpSelectionAndFinishDealDeckRule(),
        MoveToBindingPhaseRule(),
        BindingPhaseRule(),
        TrumpBackToHandRule(),
        TalonSelectionDeckRule(),
        BindingChoiceRule(),
        BindingResponseAcceptContinueRule(),
        BindingResponseAcceptFinalRule(),
        TrumpGameDeclarationRule(),
        TrumpGameDefenseChoiceRule(),
        TrumpGameCommitmentChoiceRule(),
        BindingResponseDeclineRule(),
        DoublingPassRule(),
        DoublingActionRule(),
        MoveToTrickPhaseRule(),
        FirstCardInTrickRule(),
        GameTrickPlayRule(),
        TrickResolutionRule(),
        MoveToScoringPhaseRule(),
        TrumpGameScoringRule(),
        TrumpGameSevenWinnerRule(),
        MoveToBindingPaymentPhaseRule(),
        TrumpGameBindingPaymentRule(),
    )
}
