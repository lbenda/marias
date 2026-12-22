package cz.lbenda.games.marias.engine.rules.binding

import cz.lbenda.games.engine.model.*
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
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TrumpGameDeclarationRuleTest {

    private fun player(id: String, role: PlayerRole) = MariashPlayer(PlayerInstanceId(id), role)

    private fun card(id: String, suit: String, rank: String, zone: ZonePath, index: Int) = PlayCard(
        id = CardInstanceId(id),
        deckTypeId = DeckTypeId("french"),
        suitId = SuitId(suit),
        backSuitId = BackSuitId("blue"),
        rankId = RankId(rank),
        zone = zone,
        index = index,
    )

    @Test
    fun `BindingResponseAcceptFinalRule offers trump game declaration to declarer`() {
        val p1 = player("p1", PlayerRole.DEFENSE)
        val p2 = player("p2", PlayerRole.DEFENSE)
        val p3 = player("p3", PlayerRole.CHOOSER)
        val playState = MariashPlayState(bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME)

        val accept = MariashGameAction.BindingResponse(
            id = GameActionInstanceId("br1"),
            playerId = p2.id,
            variant = MariashGameAction.BindingResponseVariants.ACCEPT,
        )

        val state = GameState(
            id = GameInstanceId("g"),
            ruleSetId = RuleSetId("marias:three-player:v1"),
            config = CommonGameConfig(minPlayers = 3, maxPlayers = 3, deckSize = 32),
            phase = CommonGamePhase.Binding,
            players = listOf(p1, p2, p3),
            cards = listOf(card("trump", "hearts", "7", playState.trumpZone, 1)),
            pendingActions = listOf(accept),
            allowedActions = emptyList(),
            awaiting = null,
            customState = playState,
        )

        val rule = BindingResponseAcceptFinalRule()
        assertTrue(rule.canApply(state))

        val next = rule.apply(state)
        val declaration = assertInstanceOf(MariashGameAction.TrumpGameDeclaration::class.java, next.allowedActions.single())
        assertEquals(PlayerInstanceId("p3"), declaration.playerId)
        assertEquals(MariashGameActionKinds.TrumpGameDeclaration, (next.awaiting as AwaitingForPlayer).prompt)
        val nextPlayState = next.customState as MariashPlayState
        assertEquals(SuitId("hearts"), nextPlayState.trumpSuit)
        assertEquals(CardExposure.FaceDown, next.cards.single().cardExposure)
    }

    @Test
    fun `TrumpGameDeclarationRule stores declaration and offers defense trump choice`() {
        val declarer = player("p1", PlayerRole.DECLARER)
        val defense1 = player("p2", PlayerRole.DEFENSE)
        val defense2 = player("p3", PlayerRole.DEFENSE)

        val action = MariashGameAction.TrumpGameDeclaration(
            id = GameActionInstanceId("decl"),
            playerId = declarer.id,
            variant = MariashGameAction.TrumpGameDeclarationVariants.HUNDRED_SEVEN,
        )

        val state = GameState(
            id = GameInstanceId("g"),
            ruleSetId = RuleSetId("marias:three-player:v1"),
            config = CommonGameConfig(minPlayers = 3, maxPlayers = 3, deckSize = 32),
            phase = CommonGamePhase.Binding,
            players = listOf(declarer, defense1, defense2),
            cards = listOf(card("trump", "clubs", "K", MariashPlayState().trumpZone, 1)),
            pendingActions = listOf(action),
            allowedActions = emptyList(),
            awaiting = null,
            customState = MariashPlayState(bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME),
        )

        val rule = TrumpGameDeclarationRule()
        assertTrue(rule.canApply(state))

        val next = rule.apply(state)
        val nextPlayState = next.customState as MariashPlayState
        assertEquals(MariashGameAction.TrumpGameDeclarationVariants.HUNDRED_SEVEN, nextPlayState.trumpGameDeclaration)
        assertEquals(declarer.id, nextPlayState.trumpHundredCalledBy)
        assertEquals(declarer.id, nextPlayState.trumpSevenCalledBy)
        assertEquals(MariashTrumpMainCommitment.HUNDRED, nextPlayState.trumpContractState?.mainCommitment)
        assertTrue(nextPlayState.trumpContractState!!.decisions.any { it.track == MariashTrumpCommitmentTrack.MAIN && it.action == MariashTrumpCommitmentDecisionAction.DECLARE })
        assertTrue(nextPlayState.trumpContractState!!.decisions.any { it.track == MariashTrumpCommitmentTrack.SEVEN && it.action == MariashTrumpCommitmentDecisionAction.DECLARE })
        assertEquals(CardExposure.FaceUp, next.cards.single().cardExposure)

        val defenseChoice = assertInstanceOf(MariashGameAction.TrumpGameDefenseChoice::class.java, next.allowedActions.single())
        assertEquals(defense1.id, defenseChoice.playerId)
        assertTrue(defenseChoice.availableVariants.contains(MariashGameAction.TrumpGameDefenseChoiceVariants.DOUBLE_GAME))
        assertTrue(defenseChoice.availableVariants.contains(MariashGameAction.TrumpGameDefenseChoiceVariants.DOUBLE_SEVEN))
        assertEquals(MariashGameActionKinds.TrumpGameDefenseChoice, (next.awaiting as AwaitingForPlayer).prompt)
    }

    @Test
    fun `TrumpGameDeclarationRule allows defense to declare missing hundred and seven when declarer declared nothing`() {
        val declarer = player("p1", PlayerRole.DECLARER)
        val defense1 = player("p2", PlayerRole.DEFENSE)
        val defense2 = player("p3", PlayerRole.DEFENSE)

        val action = MariashGameAction.TrumpGameDeclaration(
            id = GameActionInstanceId("decl"),
            playerId = declarer.id,
            variant = MariashGameAction.TrumpGameDeclarationVariants.NOTHING,
        )

        val state = GameState(
            id = GameInstanceId("g"),
            ruleSetId = RuleSetId("marias:three-player:v1"),
            config = CommonGameConfig(minPlayers = 3, maxPlayers = 3, deckSize = 32),
            phase = CommonGamePhase.Binding,
            players = listOf(declarer, defense1, defense2),
            cards = listOf(card("trump", "spades", "A", MariashPlayState().trumpZone, 1)),
            pendingActions = listOf(action),
            allowedActions = emptyList(),
            awaiting = null,
            customState = MariashPlayState(bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME),
        )

        val next = TrumpGameDeclarationRule().apply(state)
        val defenseChoice = next.allowedActions.single() as MariashGameAction.TrumpGameDefenseChoice
        assertTrue(defenseChoice.availableVariants.contains(MariashGameAction.TrumpGameDefenseChoiceVariants.DECLARE_HUNDRED))
        assertTrue(defenseChoice.availableVariants.contains(MariashGameAction.TrumpGameDefenseChoiceVariants.DECLARE_SEVEN))
        assertTrue(defenseChoice.availableVariants.contains(MariashGameAction.TrumpGameDefenseChoiceVariants.DECLARE_HUNDRED_SEVEN))
    }

    @Test
    fun `TrumpGameDefenseChoiceRule stores defense seven caller and starts commitment negotiation`() {
        val declarer = player("p1", PlayerRole.DECLARER)
        val defense1 = player("p2", PlayerRole.DEFENSE)
        val defense2 = player("p3", PlayerRole.DEFENSE)

        val action = MariashGameAction.TrumpGameDefenseChoice(
            id = GameActionInstanceId("def-choice"),
            playerId = defense1.id,
            variant = MariashGameAction.TrumpGameDefenseChoiceVariants.DECLARE_SEVEN,
            availableVariants = listOf(
                MariashGameAction.TrumpGameDefenseChoiceVariants.PASS,
                MariashGameAction.TrumpGameDefenseChoiceVariants.DECLARE_SEVEN,
                MariashGameAction.TrumpGameDefenseChoiceVariants.DOUBLE_GAME,
            )
        )

        val state = GameState(
            id = GameInstanceId("g"),
            ruleSetId = RuleSetId("marias:three-player:v1"),
            config = CommonGameConfig(minPlayers = 3, maxPlayers = 3, deckSize = 32),
            phase = CommonGamePhase.Binding,
            players = listOf(declarer, defense1, defense2),
            cards = emptyList(),
            pendingActions = listOf(action),
            allowedActions = emptyList(),
            awaiting = null,
            customState = MariashPlayState(bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME),
        )

        val next = TrumpGameDefenseChoiceRule().apply(state)
        val nextPlayState = next.customState as MariashPlayState
        assertEquals(defense1.id, nextPlayState.trumpSevenCalledBy)
        assertTrue(nextPlayState.trumpContractState!!.decisions.any { it.playerId == defense1.id && it.track == MariashTrumpCommitmentTrack.SEVEN && it.action == MariashTrumpCommitmentDecisionAction.DECLARE })

        val commitment = assertInstanceOf(MariashGameAction.TrumpGameCommitmentChoice::class.java, next.allowedActions.single())
        assertEquals(defense1.id, commitment.playerId)
        assertTrue(commitment.availableVariants.contains(MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_MAIN))
        assertTrue(commitment.availableVariants.contains(MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_SEVEN))
        assertEquals(MariashGameActionKinds.TrumpGameCommitmentChoice, (next.awaiting as AwaitingForPlayer).prompt)
    }

    @Test
    fun `TrumpGameCommitmentChoiceRule lets second defense double remaining commitment`() {
        val declarer = player("p1", PlayerRole.DECLARER)
        val defense1 = player("p2", PlayerRole.DEFENSE)
        val defense2 = player("p3", PlayerRole.DEFENSE)

        val action = MariashGameAction.TrumpGameCommitmentChoice(
            id = GameActionInstanceId("commit"),
            playerId = defense1.id,
            variant = MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_MAIN,
            availableVariants = listOf(
                MariashGameAction.TrumpGameCommitmentChoiceVariants.PASS_ALL,
                MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_MAIN,
                MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_SEVEN,
                MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_BOTH,
                MariashGameAction.TrumpGameCommitmentChoiceVariants.PASS_MAIN_DOUBLE_SEVEN,
                MariashGameAction.TrumpGameCommitmentChoiceVariants.PASS_SEVEN_DOUBLE_MAIN,
            )
        )

        val state = GameState(
            id = GameInstanceId("g"),
            ruleSetId = RuleSetId("marias:three-player:v1"),
            config = CommonGameConfig(minPlayers = 3, maxPlayers = 3, deckSize = 32),
            phase = CommonGamePhase.Binding,
            players = listOf(declarer, defense1, defense2),
            cards = emptyList(),
            pendingActions = listOf(action),
            allowedActions = emptyList(),
            awaiting = null,
            customState = MariashPlayState(
                bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME,
                trumpSevenCalledBy = declarer.id,
                trumpNegotiationState = MariashTrumpNegotiationState(
                    openTracks = setOf(MariashTrumpCommitmentTrack.MAIN, MariashTrumpCommitmentTrack.SEVEN),
                    actorPlayerId = defense1.id,
                    side = MariashTrumpNegotiationSide.DEFENSE,
                    defenseStep = 1,
                )
            ),
        )

        val next = TrumpGameCommitmentChoiceRule().apply(state)
        val nextPlayState = next.customState as MariashPlayState
        assertEquals(MariashGameAction.DoublingVariants.DOUBLE, nextPlayState.doublingVariant)
        assertTrue(nextPlayState.trumpContractState!!.decisions.any {
            it.playerId == defense1.id &&
                it.track == MariashTrumpCommitmentTrack.MAIN &&
                it.action == MariashTrumpCommitmentDecisionAction.DOUBLE
        })

        val nextAction = assertInstanceOf(MariashGameAction.TrumpGameCommitmentChoice::class.java, next.allowedActions.single())
        assertEquals(defense2.id, nextAction.playerId)
        assertEquals(listOf(
            MariashGameAction.TrumpGameCommitmentChoiceVariants.PASS_ALL,
            MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_SEVEN,
        ), nextAction.availableVariants)
        assertEquals(MariashGameActionKinds.TrumpGameCommitmentChoice, (next.awaiting as AwaitingForPlayer).prompt)
    }
}
