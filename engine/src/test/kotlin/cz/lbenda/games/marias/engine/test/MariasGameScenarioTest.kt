package cz.lbenda.games.marias.engine.test

import cz.lbenda.games.engine.actions.CommonGameAction
import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.action.MariashGameActionKinds
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*

class MariasGameScenarioTest {

    // ── Basic flow tests ────────────────────────────────────────

    @Test
    fun `joinPlayers sets up 3 players and moves to PrepareTurn`() {
        val scenario = MariasGameScenario(seed = 42L)
        scenario.joinPlayers()
        scenario.assertPhase(CommonGamePhase.PrepareTurn)
        assertEquals(3, scenario.state.players.size)
    }

    @Test
    fun `cutDeckMiddle convenience progresses to trump selection`() {
        val scenario = MariasGameScenario(seed = 42L)
        scenario.joinPlayers()
        scenario.cutDeckMiddle()
        scenario.assertPhase(CommonGamePhase.PrepareTurn)
        assertNotNull(scenario.state.awaiting)
    }

    @Test
    fun `selectTrump progresses to binding phase`() {
        val scenario = MariasGameScenario(seed = 42L)
        scenario.joinPlayers()
        scenario.cutDeckMiddle()
        scenario.selectTrump { it.first() }
        scenario.assertPhase(CommonGamePhase.Binding)
    }

    @Test
    fun `full BDD game scenario`() {
        val scenario = MariasGameScenario(seed = 42L, verbose = true)

        // 1. Registers 3 players
        scenario.joinPlayers("p1", "p2", "p3")

        // 2. Cutter cuts OVER-BOTTOM
        scenario.cutDeck(MariashGameAction.CutDeckVariants.OVER_BOTTOM)

        // 3. Chooser selects spades as trump
        scenario.selectTrump { available ->
            available.firstOrNull { it.suitId.value == "spades" }
                ?: error("Spades not found in hand: ${available.map { "${it.rankId.value}${it.suitId.value}" }}")
        }

        // 4. Puts J and 8 of diamonds into the talon
        scenario.takeTrumpBack()
        scenario.selectTalon { hand ->
            println("[DEBUG_LOG] Hand: ${hand.map { it.id.value }}")
            val diamonds = hand.filter { it.suitId.value == "diamonds" }
            if (diamonds.size >= 2) {
                diamonds.take(2).map { it.id }
            } else {
                hand.take(2).map { it.id }
            }
        }

        // 5. Chooses the game (Trump Game)
        scenario.chooseTrumpGame()

        // 6. Both players accept the game (Accept)
        scenario.acceptBinding() // p2
        scenario.acceptBinding() // p3

        // 7. Declarer chooses TRUMP_GAME declaration (nothing / no 100, no 7)
        scenario.declareTrumpGame(MariashGameAction.TrumpGameDeclarationVariants.NOTHING)

        // 8. One of the defenders doubles the game
        scenario.double()

        // 9. Then declarer (p1) passes doubling
        scenario.passDoubling()

        // 10. Declarer selects the ten of spades to start the first trick
        scenario.assertPhase(CommonGamePhase.PlayTricks)
        val declarer = scenario.state.players.first { (it as MariashPlayer).playerRole == PlayerRole.DECLARER } as MariashPlayer
        val hand = scenario.state.cardsInZone(declarer.handZone)
        println("[DEBUG_LOG] Declarer hand: ${hand.map { it.id.value }}")
        val cardToPlay = hand.first().id.value
        scenario.playCard(cardToPlay)

        scenario.assertTricks(1)
        assertEquals(1, (scenario.state.customState as MariashPlayState).tricks)
    }

    @Test
    fun `trick resolution BDD scenario`() {
        val scenario = MariasGameScenario(seed = 42L, verbose = true)

        // 1. Setup up to PLAY_TRICKS phase
        scenario.quickSetup(toPhase = MariasGameScenario.SetupPhase.PLAY_TRICKS)

        // 2. Declarer plays the first card (automatically selected as the first legal one)
        val move1 = scenario.state.allowedActions.first { it is CommonGameAction.AtomicMoveCard } as CommonGameAction.AtomicMoveCard
        scenario.playCard(move1.availableCardIds.first().value)
        var playState = scenario.state.customState as MariashPlayState
        assertEquals(1, playState.tricks, "Should have 1 tricks (0 resolved)")

        // 3. Second player plays a card
        val move2 = scenario.state.allowedActions.first { it is CommonGameAction.AtomicMoveCard } as CommonGameAction.AtomicMoveCard
        scenario.playCard(move2.availableCardIds.first().value)
        playState = scenario.state.customState as MariashPlayState
        assertEquals(1, playState.tricks, "Should have 1 tricks (0 resolved)")

        // 4. Third player plays a card - this should trigger TrickResolutionRule
        val move3 = scenario.state.allowedActions.first { it is CommonGameAction.AtomicMoveCard } as CommonGameAction.AtomicMoveCard
        scenario.playCard(move3.availableCardIds.first().value)

        // 5. Verify that the trick was resolved
        playState = scenario.state.customState as MariashPlayState
        assertEquals(2, playState.tricks, "Should have 2 tricks (1 resolved)")

        // Cards should be in the winner's trick pile and not on the table
        val tableCards = scenario.state.cardsInZone(playState.tableZone)
        assertTrue(tableCards.isEmpty(), "Table should be empty after trick resolution")

        val winnerId = playState.fristCardInTrickPlayer!!
        val winner = scenario.state.players.first { it.id == winnerId } as MariashPlayer
        val winnerTrickPile = scenario.state.cardsInZone(winner.trickPileZone)
        assertEquals(3, winnerTrickPile.size, "Winner's trick pile should contain 3 cards")
    }

    // ── Step log tests ──────────────────────────────────────────

    @Test
    fun `steps log records every submit call`() {
        val scenario = MariasGameScenario(seed = 42L)
        assertEquals(0, scenario.steps.size)

        scenario.joinPlayers()  // 3 steps (one per player via submitAll)
        assertEquals(3, scenario.steps.size)
        assertEquals(3, scenario.stepCount)

        scenario.cutDeckMiddle()
        assertEquals(4, scenario.steps.size)
    }

    @Test
    fun `step records contain action summary and phase transitions`() {
        val scenario = MariasGameScenario(seed = 42L)
        scenario.joinPlayers()

        val lastStep = scenario.steps.last()
        assertTrue(lastStep.actionSummary.contains("JoinPlayer"))
        assertNotNull(lastStep.phaseAfter)
    }

    @Test
    fun `step log ring buffer caps at maxStepLogSize`() {
        val scenario = MariasGameScenario(seed = 42L, maxStepLogSize = 3)
        scenario.joinPlayers()  // 3 steps
        assertEquals(3, scenario.steps.size)

        scenario.cutDeckMiddle()  // 4th step pushes out the 1st
        assertEquals(3, scenario.steps.size)
        assertEquals(2, scenario.steps.first().step)  // oldest is step 2
    }

    // ── History tests ───────────────────────────────────────────

    @Test
    fun `history is null when captureHistory is false`() {
        val scenario = MariasGameScenario(seed = 42L, captureHistory = false)
        assertNull(scenario.history)
    }

    @Test
    fun `history captures all states when enabled`() {
        val scenario = MariasGameScenario(seed = 42L, captureHistory = true)
        assertEquals(1, scenario.history!!.size) // initial state

        scenario.joinPlayers()
        assertEquals(4, scenario.history!!.size) // initial + 3 join steps
    }

    // ── Invariant tests ─────────────────────────────────────────

    @Test
    fun `assertInvariants passes after join and cut`() {
        val scenario = MariasGameScenario(seed = 42L)
        scenario.joinPlayers()
        scenario.cutDeckMiddle()
        scenario.assertInvariants() // should not throw
    }

    @Test
    fun `checkInvariants mode runs automatically after every step`() {
        val scenario = MariasGameScenario(seed = 42L, checkInvariants = true)
        // If invariants were violated, this would throw during joinPlayers or cutDeck
        scenario.joinPlayers()
        scenario.cutDeckMiddle()
        scenario.selectTrump { it.first() }
    }

    // ── quickSetup with toPhase ─────────────────────────────────

    @Test
    fun `quickSetup toPhase JOINED stops after player join`() {
        val scenario = MariasGameScenario(seed = 42L)
        scenario.quickSetup(toPhase = MariasGameScenario.SetupPhase.JOINED)
        scenario.assertPhase(CommonGamePhase.PrepareTurn)
        assertEquals(3, scenario.state.players.size)
    }

    @Test
    fun `quickSetup toPhase DEALT stops after dealing`() {
        val scenario = MariasGameScenario(seed = 42L)
        scenario.quickSetup(toPhase = MariasGameScenario.SetupPhase.DEALT)
        scenario.assertPhase(CommonGamePhase.PrepareTurn)
        // Should be awaiting trump selection
        val awaiting = scenario.state.awaiting
        assertNotNull(awaiting)
    }

    @Test
    fun `quickSetup toPhase TRUMP_SELECTED stops in binding phase`() {
        val scenario = MariasGameScenario(seed = 42L)
        scenario.quickSetup(toPhase = MariasGameScenario.SetupPhase.TRUMP_SELECTED)
        scenario.assertPhase(CommonGamePhase.Binding)
    }

    @Test
    fun `quickSetup toPhase TALON_EXCHANGED stops after talon`() {
        val scenario = MariasGameScenario(seed = 42L)
        scenario.quickSetup(toPhase = MariasGameScenario.SetupPhase.TALON_EXCHANGED)
        scenario.assertPhase(CommonGamePhase.Binding)
        // Should have binding choice available
        assertTrue(
            scenario.state.allowedActions.any {
                it is MariashGameAction.BindingChoice
            },
            "Expected BindingChoice to be available after talon exchange"
        )
    }

    // ── Verbose / logSteps ──────────────────────────────────────

    @Test
    fun `verbose mode and logSteps do not crash`() {
        val scenario = MariasGameScenario(seed = 42L, verbose = true)
        scenario.joinPlayers()
        scenario.logState("After join")
        scenario.logSteps()
        // No assertion needed — validates output doesn't throw
    }

    // ── Convenience overload tests ──────────────────────────────

    @Test
    fun `cutDeckTop and cutDeckBottom work as convenience overloads`() {
        val scenario1 = MariasGameScenario(seed = 42L)
        scenario1.joinPlayers()
        scenario1.cutDeckTop()
        assertNotNull(scenario1.state.awaiting, "cutDeckTop should progress the game")

        val scenario2 = MariasGameScenario(seed = 42L)
        scenario2.joinPlayers()
        scenario2.cutDeckBottom()
        assertNotNull(scenario2.state.awaiting, "cutDeckBottom should progress the game")
    }
}
