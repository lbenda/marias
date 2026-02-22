package cz.lbenda.games.marias.engine.rules.prepare

import cz.lbenda.games.engine.actions.CommonGameAction
import cz.lbenda.games.engine.actions.CommonGameActionKinds
import cz.lbenda.games.engine.model.*
import cz.lbenda.games.marias.engine.action.MariashGameActionKinds
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class FirstHalfDealDeckRuleTest {

    private val gameId = GameInstanceId("game-1")
    private val ruleSetId = RuleSetId("marias:three-player:v1")
    private val seed = 1234L

    private fun player(id: String, role: PlayerRole) =
        MariashPlayer(PlayerInstanceId(id), role)

    private fun deckCards(zone: ZonePath = ZonePath("table/deck")): List<PlayCard> =
        FrenchPlayCardDecks.cardTypes(from = 7)
            .mapIndexed { index, type -> type.createFromCardType(zone, index + 1) }

    private fun baseState(
        phase: GamePhase,
        players: List<MariashPlayer> = emptyList(),
        zones: List<ZoneDef> = emptyList(),
        cards: List<PlayCard> = emptyList(),
        pendingActions: List<cz.lbenda.games.engine.model.GameAction> = emptyList(),
        allowedActions: List<cz.lbenda.games.engine.model.GameAction> = emptyList(),
        awaiting: AwaitingForPlayer? = null,
    ): GameState =
        GameState(
            id = gameId,
            ruleSetId = ruleSetId,
            config = CommonGameConfig(minPlayers = 3, maxPlayers = 3, deckSize = 32),
            players = players,
            zones = zones,
            cards = cards,
            phase = phase,
            awaiting = awaiting,
            gameSeed = seed,
            customState = MariashPlayState(),
            pendingActions = pendingActions,
            allowedActions = allowedActions
        )

    @Test
    fun firstHalfDealRuleDistributesCardsAndAwaitsTrumpSelection() {
        val dealer = player("p1", PlayerRole.DEALER)
        val chooser = player("p2", PlayerRole.CHOOSER)
        val defense = player("p3", PlayerRole.DEFENSE)
        val state = baseState(
            phase = CommonGamePhase.PrepareTurn,
            players = listOf(dealer, chooser, defense),
            cards = deckCards(),
            awaiting = AwaitingForPlayer(dealer.id, CommonGameActionKinds.DealingCard)
        )

        val newState = FirstHalfDealDeckRule().apply(state)

        val chooserHand = ZonePath(chooser.id.value).createSubPath("hand")
        val defenseHand = ZonePath(defense.id.value).createSubPath("hand")
        val dealerHand = ZonePath(dealer.id.value).createSubPath("hand")
        val chooserCards = newState.cards.filter { it.zone == chooserHand }
        val defenseCards = newState.cards.filter { it.zone == defenseHand }
        val dealerCards = newState.cards.filter { it.zone == dealerHand }

        assertEquals(12, chooserCards.size)
        assertEquals(10, defenseCards.size)
        assertEquals(10, dealerCards.size)
        assertEquals(5, chooserCards.count { it.cardExposure == CardExposure.FaceDown })

        assertEquals(1, newState.allowedActions.size)
        val action = newState.allowedActions.first() as CommonGameAction.AtomicMoveCard
        assertEquals(MariashGameActionKinds.TrumpSelection, action.kind)
        assertEquals(7, action.availableCardIds.size)
        assertEquals(1, action.minCount)
        assertEquals(1, action.maxCount)
        val awaiting = newState.awaiting as AwaitingForPlayer
        assertEquals(chooser.id, awaiting.playerId)
        assertEquals(MariashGameActionKinds.TrumpSelection, awaiting.prompt)
    }
}
