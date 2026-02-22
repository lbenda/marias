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

class TrumpSelectionAndFinishDealDeckRuleTest {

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
        customState: GameCustomState? = null,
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
            pendingActions = pendingActions,
            allowedActions = allowedActions,
            customState = customState
        )

    @Test
    fun trumpSelectionMovesTrumpToTalonAndRevealsHand() {
        val dealer = player("p1", PlayerRole.DEALER)
        val chooser = player("p2", PlayerRole.CHOOSER)
        val defense = player("p3", PlayerRole.DEFENSE)
        val playState = MariashPlayState()
        val dealt = FirstHalfDealDeckRule().apply(
            baseState(
                phase = CommonGamePhase.PrepareTurn,
                players = listOf(dealer, chooser, defense),
                cards = deckCards(),
                awaiting = AwaitingForPlayer(dealer.id, CommonGameActionKinds.DealingCard),
                customState = playState
            )
        )
        val trumpActionTemplate = dealt.allowedActions.first() as CommonGameAction.AtomicMoveCard
        val trumpAction = trumpActionTemplate.copy(cardIds = listOf(trumpActionTemplate.availableCardIds.first()))
        val state = dealt.copy(pendingActions = listOf(trumpAction))

        val newState = TrumpSelectionAndFinishDealDeckRule().apply(state)

        val chooserHand = ZonePath(chooser.id.value).createSubPath("hand")
        val trumpZone = playState.trumpZone
        val trumpCard = newState.cards.first { it.id == trumpAction.cardIds[0] }
        assertEquals(trumpZone, trumpCard.zone)
        assertEquals(CardExposure.RevealedTo(setOf(chooser.id)), trumpCard.cardExposure)
        assertTrue(newState.cards.filter { it.zone == chooserHand }.all { it.cardExposure is CardExposure.RevealedTo })
        assertTrue(newState.pendingActions.isEmpty())
        assertTrue(newState.allowedActions.isEmpty())
        assertNull(newState.awaiting)
    }
}
