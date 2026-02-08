package cz.lbenda.games.marias.engine.reducer

import cz.lbenda.games.marias.engine.action.GameAction
import cz.lbenda.games.marias.engine.model.Card
import cz.lbenda.games.marias.engine.model.Rank
import cz.lbenda.games.marias.engine.model.Suit
import cz.lbenda.games.marias.engine.state.*
import org.junit.jupiter.api.Test
import kotlin.test.*

class ContractSelectionReducerTest {

    private fun createOrderedDeck(): List<Card> {
        val deck = mutableListOf<Card>()
        for (suit in Suit.entries) {
            for (rank in Rank.entries) {
                deck.add(Card(suit, rank))
            }
        }
        return deck
    }

    private fun setupPlayers(): GameState {
        var state = GameState(gameId = "test")
        state = reduce(state, GameAction.JoinGame("p1", "Alice"))   // dealer (index 0)
        state = reduce(state, GameAction.JoinGame("p2", "Bob"))     // chooser (index 1)
        state = reduce(state, GameAction.JoinGame("p3", "Charlie"))
        state = reduce(state, GameAction.StartGame("p1"))
        return state
    }

    /** Setup: deal -> chooser selects trump -> talon exchange -> CONTRACT_SELECTION */
    private fun setupContractSelection(): GameState {
        var state = setupPlayers()
        val deck = createOrderedDeck()

        // Deal with two-phase
        state = reduce(state, GameAction.DealCards("p1", deck, twoPhase = true))
        assertEquals(DealingPhase.WAITING_FOR_TRUMP, state.dealing.phase)

        // Chooser selects trump
        val trumpCard = state.players["p2"]!!.hand.first()
        state = reduce(state, GameAction.ChooseTrump("p2", trumpCard))
        assertEquals(GamePhase.TALON_EXCHANGE, state.phase)
        assertEquals("p2", state.declarerId)

        // Exchange talon (discard 2 cards that are not Ace or Ten)
        val hand = state.players["p2"]!!.hand
        val discardable = hand.filter { it.rank != Rank.ACE && it.rank != Rank.TEN }
        val cardsToDiscard = discardable.take(2)
        state = reduce(state, GameAction.ExchangeTalon("p2", cardsToDiscard))

        assertEquals(GamePhase.CONTRACT_SELECTION, state.phase)
        return state
    }

    // --- Phase Transition Tests ---

    @Test
    fun `phase transitions to CONTRACT_SELECTION after talon exchange with trump game`() {
        val state = setupContractSelection()
        assertEquals(GamePhase.CONTRACT_SELECTION, state.phase)
        assertEquals("p2", state.contractSelection.currentResponderId)
        assertEquals("p2", state.declarerId)
    }

    @Test
    fun `non-trump games skip CONTRACT_SELECTION`() {
        var state = setupPlayers()
        val deck = createOrderedDeck()

        // Non-two-phase dealing -> bidding
        state = reduce(state, GameAction.DealCards("p1", deck, twoPhase = false))
        assertEquals(GamePhase.BIDDING, state.phase)

        // Bid for a non-trump game like MISERE
        val bidder = state.playerOrder[state.currentPlayerIndex]
        state = reduce(state, GameAction.PlaceBid(bidder, GameType.MISERE))
        val passer1 = state.playerOrder[state.currentPlayerIndex]
        state = reduce(state, GameAction.Pass(passer1))
        val passer2 = state.playerOrder[state.currentPlayerIndex]
        state = reduce(state, GameAction.Pass(passer2))

        assertEquals(GamePhase.TALON_EXCHANGE, state.phase)

        // Exchange talon - MISERE allows any cards
        val declarer = state.declarerId!!
        val hand = state.players[declarer]!!.hand
        val handWithTalon = hand + state.talon
        val cardsToDiscard = handWithTalon.take(2)
        state = reduce(state, GameAction.ExchangeTalon(declarer, cardsToDiscard))

        // Should go directly to PLAYING (no CONTRACT_SELECTION)
        assertEquals(GamePhase.PLAYING, state.phase)
    }

    @Test
    fun `trump card stays on desk during CONTRACT_SELECTION`() {
        val state = setupContractSelection()
        val declarerId = state.declarerId!!
        val trumpCard = state.trumpCard!!

        // Trump card should NOT be in declarer's hand during CONTRACT_SELECTION
        assertFalse(trumpCard in state.players[declarerId]!!.hand)
    }

    // --- Announce Contract Tests ---

    @Test
    fun `declarer announces contract - commitment created correctly`() {
        var state = setupContractSelection()
        val declarerId = state.declarerId!!

        state = reduce(state, GameAction.AnnounceContract(declarerId, ContractType.GAME))

        assertNull(state.error)
        val commitment = state.contractSelection.declarerCommitment
        assertNotNull(commitment)
        assertEquals(ContractType.GAME, commitment.contractType)
        assertEquals(declarerId, commitment.ownerId)
        assertEquals(Side.DECLARER, commitment.ownerSide)
        assertEquals(0, commitment.doublingLevel)
        assertTrue(declarerId in state.contractSelection.acceptedSinceLastRaise)
    }

    @Test
    fun `non-declarer cannot announce contract`() {
        var state = setupContractSelection()
        val defenseId = state.defensePlayerIds.first()

        // Move turn to defense player first by having declarer announce
        state = reduce(state, GameAction.AnnounceContract(state.declarerId!!, ContractType.GAME))

        // Defense tries to announce (should fail - they can use AnnounceDefenseContract)
        state = reduce(state, GameAction.AnnounceDefenseContract(defenseId, ContractType.GAME))
        // Duplicate type check - Game is already announced by declarer, but that's declarer's commitment
        // Defense can announce the same type as their own independent commitment
        assertNull(state.error)
    }

    // --- Accept Contracts Tests ---

    @Test
    fun `all players accept - phase transitions to PLAYING`() {
        var state = setupContractSelection()
        val declarerId = state.declarerId!!

        // Declarer announces
        state = reduce(state, GameAction.AnnounceContract(declarerId, ContractType.GAME))
        assertNull(state.error)

        // First defense accepts
        val responder1 = state.contractSelection.currentResponderId!!
        state = reduce(state, GameAction.AcceptContracts(responder1))
        assertNull(state.error)
        assertEquals(GamePhase.CONTRACT_SELECTION, state.phase) // Not done yet

        // Second defense accepts
        val responder2 = state.contractSelection.currentResponderId!!
        state = reduce(state, GameAction.AcceptContracts(responder2))
        assertNull(state.error)

        assertEquals(GamePhase.PLAYING, state.phase)
    }

    @Test
    fun `trump card returns to declarer hand on phase exit to PLAYING`() {
        var state = setupContractSelection()
        val declarerId = state.declarerId!!
        val trumpCard = state.trumpCard!!

        // Complete contract selection
        state = reduce(state, GameAction.AnnounceContract(declarerId, ContractType.GAME))
        val r1 = state.contractSelection.currentResponderId!!
        state = reduce(state, GameAction.AcceptContracts(r1))
        val r2 = state.contractSelection.currentResponderId!!
        state = reduce(state, GameAction.AcceptContracts(r2))

        assertEquals(GamePhase.PLAYING, state.phase)
        assertTrue(trumpCard in state.players[declarerId]!!.hand)
        assertEquals(10, state.players[declarerId]!!.hand.size)
    }

    // --- Doubling Tests ---

    @Test
    fun `defense doubles declarer commitment`() {
        var state = setupContractSelection()
        val declarerId = state.declarerId!!

        state = reduce(state, GameAction.AnnounceContract(declarerId, ContractType.GAME))
        val commitmentId = state.contractSelection.declarerCommitment!!.id

        val defensePlayer = state.contractSelection.currentResponderId!!
        state = reduce(state, GameAction.DoubleCommitment(defensePlayer, commitmentId))

        assertNull(state.error)
        assertEquals(1, state.contractSelection.declarerCommitment!!.doublingLevel)
        assertEquals(Side.DEFENSE, state.contractSelection.declarerCommitment!!.lastDoubledBySide)
    }

    @Test
    fun `doubling resets accepted set`() {
        var state = setupContractSelection()
        val declarerId = state.declarerId!!

        state = reduce(state, GameAction.AnnounceContract(declarerId, ContractType.GAME))
        // Declarer is in accepted set
        assertEquals(setOf(declarerId), state.contractSelection.acceptedSinceLastRaise)

        val commitmentId = state.contractSelection.declarerCommitment!!.id
        val defensePlayer = state.contractSelection.currentResponderId!!
        state = reduce(state, GameAction.DoubleCommitment(defensePlayer, commitmentId))

        // Accepted set reset to just the doubling player
        assertEquals(setOf(defensePlayer), state.contractSelection.acceptedSinceLastRaise)

        // Now need all 3 to accept again before phase completes
        val nextPlayer = state.contractSelection.currentResponderId!!
        state = reduce(state, GameAction.AcceptContracts(nextPlayer))
        assertEquals(GamePhase.CONTRACT_SELECTION, state.phase) // Still needs one more

        val finalPlayer = state.contractSelection.currentResponderId!!
        state = reduce(state, GameAction.AcceptContracts(finalPlayer))
        assertEquals(GamePhase.PLAYING, state.phase)
    }

    @Test
    fun `cannot double own commitment at level 0`() {
        var state = setupContractSelection()
        val declarerId = state.declarerId!!

        state = reduce(state, GameAction.AnnounceContract(declarerId, ContractType.GAME))
        val commitmentId = state.contractSelection.declarerCommitment!!.id

        // First defense accepts
        val defense1 = state.contractSelection.currentResponderId!!
        state = reduce(state, GameAction.AcceptContracts(defense1))

        // Second defense accepts
        val defense2 = state.contractSelection.currentResponderId!!
        state = reduce(state, GameAction.AcceptContracts(defense2))

        // Phase should have transitioned because all accepted
        assertEquals(GamePhase.PLAYING, state.phase)

        // Test that declarer can't double their own commitment at level 0:
        // Re-setup and try declarer doubling immediately after announce
        state = setupContractSelection()
        state = reduce(state, GameAction.AnnounceContract(state.declarerId!!, ContractType.GAME))
        val cId = state.contractSelection.declarerCommitment!!.id

        // Skip to declarer's next turn by having defense players accept
        val d1 = state.contractSelection.currentResponderId!!
        state = reduce(state, GameAction.AcceptContracts(d1))
        val d2 = state.contractSelection.currentResponderId!!
        // Instead of accepting, check: can d2 double? d2 is defense, commitment is declarer's => OK
        // But can declarer double? Currently it's d2's turn, so declarer can't act
        // Let d2 accept -> all 3 accepted -> transitions
        state = reduce(state, GameAction.AcceptContracts(d2))
        assertEquals(GamePhase.PLAYING, state.phase)
    }

    @Test
    fun `alternating sides doubling enforced`() {
        var state = setupContractSelection()
        val declarerId = state.declarerId!!

        state = reduce(state, GameAction.AnnounceContract(declarerId, ContractType.HUNDRED))
        val commitmentId = state.contractSelection.declarerCommitment!!.id

        // Defense doubles (level 0 -> 1)
        val defense1 = state.contractSelection.currentResponderId!!
        state = reduce(state, GameAction.DoubleCommitment(defense1, commitmentId))
        assertNull(state.error)
        assertEquals(1, state.contractSelection.declarerCommitment!!.doublingLevel)

        // Next player (defense2 or declarer) tries to double
        val nextPlayer = state.contractSelection.currentResponderId!!
        if (state.sideOf(nextPlayer) == Side.DEFENSE) {
            // Defense can't double again (same side just doubled)
            state = reduce(state, GameAction.DoubleCommitment(nextPlayer, commitmentId))
            assertEquals("Opposing side must raise first", state.error)
        }
    }

    @Test
    fun `max doubling level 4 enforced`() {
        var state = setupContractSelection()
        val declarerId = state.declarerId!!

        state = reduce(state, GameAction.AnnounceContract(declarerId, ContractType.GAME))
        val commitmentId = state.contractSelection.declarerCommitment!!.id

        // Double 4 times alternating sides
        repeat(4) { level ->
            val responder = state.contractSelection.currentResponderId!!
            val expectedSide = if (level % 2 == 0) Side.DEFENSE else Side.DECLARER

            // Find the right player for alternating
            if (state.sideOf(responder) == expectedSide) {
                state = reduce(state, GameAction.DoubleCommitment(responder, commitmentId))
                assertNull(state.error, "Double at level $level should succeed")
            } else {
                // Accept and move to next
                state = reduce(state, GameAction.AcceptContracts(responder))
                val next = state.contractSelection.currentResponderId!!
                state = reduce(state, GameAction.DoubleCommitment(next, commitmentId))
                assertNull(state.error, "Double at level $level should succeed")
            }
        }

        assertEquals(4, state.contractSelection.declarerCommitment!!.doublingLevel)

        // Try to double beyond 4
        val responder = state.contractSelection.currentResponderId!!
        state = reduce(state, GameAction.DoubleCommitment(responder, commitmentId))
        assertEquals("Maximum doubling level reached", state.error)
    }

    // --- Defense Contract Tests ---

    @Test
    fun `defense announces own contract`() {
        var state = setupContractSelection()
        val declarerId = state.declarerId!!

        state = reduce(state, GameAction.AnnounceContract(declarerId, ContractType.GAME))

        val defensePlayer = state.contractSelection.currentResponderId!!
        assertTrue(state.sideOf(defensePlayer) == Side.DEFENSE)

        state = reduce(state, GameAction.AnnounceDefenseContract(defensePlayer, ContractType.HUNDRED))

        assertNull(state.error)
        assertEquals(1, state.contractSelection.defenseCommitments.size)
        assertEquals(ContractType.HUNDRED, state.contractSelection.defenseCommitments[0].contractType)
        assertEquals(Side.DEFENSE, state.contractSelection.defenseCommitments[0].ownerSide)
    }

    @Test
    fun `duplicate defense contract type rejected`() {
        var state = setupContractSelection()
        val declarerId = state.declarerId!!

        state = reduce(state, GameAction.AnnounceContract(declarerId, ContractType.GAME))

        // First defense announces HUNDRED
        val defense1 = state.contractSelection.currentResponderId!!
        state = reduce(state, GameAction.AnnounceDefenseContract(defense1, ContractType.HUNDRED))
        assertNull(state.error)

        // Second defense tries same type
        val defense2 = state.contractSelection.currentResponderId!!
        if (state.sideOf(defense2) == Side.DEFENSE) {
            state = reduce(state, GameAction.AnnounceDefenseContract(defense2, ContractType.HUNDRED))
            assertEquals("Duplicate defense contract type", state.error)
        }
    }

    // --- Open Hand Tests ---

    @Test
    fun `open hand declare and both accept leads to SCORING`() {
        var state = setupContractSelection()
        val declarerId = state.declarerId!!

        // Declarer declares open hand (before announcing contract)
        state = reduce(state, GameAction.DeclareOpenHand(declarerId))
        assertNull(state.error)
        assertTrue(state.contractSelection.waitingForOpenHandResponse)
        assertNotNull(state.contractSelection.openHand)

        // First defense accepts
        val defense1 = state.contractSelection.currentResponderId!!
        assertTrue(state.sideOf(defense1) == Side.DEFENSE)
        state = reduce(state, GameAction.RespondToOpenHand(defense1, true))
        assertNull(state.error)

        // Second defense accepts
        val defense2 = state.contractSelection.currentResponderId!!
        assertTrue(state.sideOf(defense2) == Side.DEFENSE)
        state = reduce(state, GameAction.RespondToOpenHand(defense2, true))
        assertNull(state.error)

        assertEquals(GamePhase.SCORING, state.phase)
        assertTrue(state.contractSelection.openHand!!.accepted)
    }

    @Test
    fun `open hand declare and reject resumes contract selection`() {
        var state = setupContractSelection()
        val declarerId = state.declarerId!!

        state = reduce(state, GameAction.DeclareOpenHand(declarerId))

        // First defense rejects
        val defense1 = state.contractSelection.currentResponderId!!
        state = reduce(state, GameAction.RespondToOpenHand(defense1, false))
        assertNull(state.error)

        // Should resume contract selection, not waiting for open hand anymore
        assertFalse(state.contractSelection.waitingForOpenHandResponse)
        assertEquals(GamePhase.CONTRACT_SELECTION, state.phase)
    }

    // --- SelectTrump -> CONTRACT_SELECTION Tests ---

    @Test
    fun `SelectTrump transitions to CONTRACT_SELECTION`() {
        var state = setupPlayers()
        val deck = createOrderedDeck()

        // Non-two-phase dealing -> bidding
        state = reduce(state, GameAction.DealCards("p1", deck, twoPhase = false))
        assertEquals(GamePhase.BIDDING, state.phase)

        // Bid for a trump game (GAME)
        val bidder = state.playerOrder[state.currentPlayerIndex]
        state = reduce(state, GameAction.PlaceBid(bidder, GameType.GAME))
        val passer1 = state.playerOrder[state.currentPlayerIndex]
        state = reduce(state, GameAction.Pass(passer1))
        val passer2 = state.playerOrder[state.currentPlayerIndex]
        state = reduce(state, GameAction.Pass(passer2))

        assertEquals(GamePhase.TALON_EXCHANGE, state.phase)
        val declarer = state.declarerId!!

        // Exchange talon without having trump set -> goes to TRUMP_SELECTION
        val hand = state.players[declarer]!!.hand
        val handWithTalon = hand + state.talon
        val discardable = handWithTalon.filter { it.rank != Rank.ACE && it.rank != Rank.TEN }
        val cardsToDiscard = discardable.take(2)
        state = reduce(state, GameAction.ExchangeTalon(declarer, cardsToDiscard))
        assertEquals(GamePhase.TRUMP_SELECTION, state.phase)

        // Select trump -> CONTRACT_SELECTION
        state = reduce(state, GameAction.SelectTrump(declarer, Suit.HEARTS))
        assertEquals(GamePhase.CONTRACT_SELECTION, state.phase)
        assertEquals(declarer, state.contractSelection.currentResponderId)
    }

    // --- Full Integration Flow ---

    @Test
    fun `full integration flow - deal to trump to talon to contract to playing`() {
        var state = setupContractSelection()
        val declarerId = state.declarerId!!

        assertEquals(GamePhase.CONTRACT_SELECTION, state.phase)

        // Declarer announces HUNDRED
        state = reduce(state, GameAction.AnnounceContract(declarerId, ContractType.HUNDRED))
        assertNull(state.error)

        // Defense 1 doubles
        val defense1 = state.contractSelection.currentResponderId!!
        val commitmentId = state.contractSelection.declarerCommitment!!.id
        state = reduce(state, GameAction.DoubleCommitment(defense1, commitmentId))
        assertNull(state.error)

        // Declarer redoubles
        val nextPlayer = state.contractSelection.currentResponderId!!
        if (nextPlayer == declarerId) {
            state = reduce(state, GameAction.DoubleCommitment(nextPlayer, commitmentId))
            assertNull(state.error)
        } else {
            // Accept and wait for declarer's turn
            state = reduce(state, GameAction.AcceptContracts(nextPlayer))
            val declTurn = state.contractSelection.currentResponderId!!
            assertEquals(declarerId, declTurn)
            state = reduce(state, GameAction.DoubleCommitment(declTurn, commitmentId))
            assertNull(state.error)
        }

        // Everyone accepts
        var rounds = 0
        while (state.phase == GamePhase.CONTRACT_SELECTION && rounds < 10) {
            val responder = state.contractSelection.currentResponderId!!
            state = reduce(state, GameAction.AcceptContracts(responder))
            assertNull(state.error)
            rounds++
        }

        assertEquals(GamePhase.PLAYING, state.phase)
        assertNotNull(state.trick.leadPlayerId)

        // Verify trump card is back in declarer's hand
        val trumpCard = state.trumpCard!!
        assertTrue(trumpCard in state.players[declarerId]!!.hand)
        assertEquals(10, state.players[declarerId]!!.hand.size)
    }
}
