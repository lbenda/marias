package cz.lbenda.games.marias.engine.test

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

        // 1. Přihlásí 3 hráče
        scenario.joinPlayers("p1", "p2", "p3")

        // 2. Cutter přeloží OVER-BOTTOM
        scenario.cutDeck(MariashGameAction.CutDeckVariants.OVER_BOTTOM)

        // 3. Chooser vybere trumf spades
        scenario.selectTrump { available ->
            available.firstOrNull { it.suitId.value == "spades" }
                ?: error("Spades not found in hand: ${available.map { "${it.rankId.value}${it.suitId.value}" }}")
        }

        // 4. Do talonu J a 8 károvou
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

        // 5. Vybere hru (Trump Game)
        scenario.chooseTrumpGame()

        // 6. Oba mu hru odsouhlasí (Accept)
        scenario.acceptBinding() // p2
        scenario.acceptBinding() // p3

        // 7. Jeden double z defenderů
        scenario.double()

        // 8. Pak pass od declarer (p1)
        scenario.passDoubling()

        // 9. Declare vybere pikovou desítku, kterou začne první štych
        scenario.assertPhase(CommonGamePhase.PlayTricks)
        val declarer = scenario.state.players.first { (it as MariashPlayer).playerRole == PlayerRole.DECLARER } as MariashPlayer
        val hand = scenario.state.cardsInZone(declarer.handZone)
        println("[DEBUG_LOG] Declarer hand: ${hand.map { it.id.value }}")
        val cardToPlay = hand.first().id.value
        scenario.playCard(cardToPlay)

        scenario.assertTricks(1)
        assertEquals(1, (scenario.state.customState as MariashPlayState).tricks)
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

    // ── Crash dump tests ────────────────────────────────────────

    @Test
    fun `crash dump includes seed and step log`() {
        // Documents the known BindingResponseAcceptFinalRule bug.
        // When fixed, change this test to verify quickSetup completes.
        val scenario = MariasGameScenario(seed = 42L)
        val error = assertThrows(AssertionError::class.java) {
            scenario.quickSetup(
                toPhase = MariasGameScenario.SetupPhase.PLAY_TRICKS,
                bindingVariant = MariashGameAction.BindingVariants.TRUMP_GAME,
            )
        }
        val msg = error.message!!
        assertTrue(msg.contains("Seed: 42"), "Crash dump should contain seed")
        assertTrue(msg.contains("SCENARIO CRASH"), "Crash dump should contain header")
        assertTrue(msg.contains("Last"), "Crash dump should contain step log")
        assertTrue(msg.contains("#"), "Crash dump should contain step numbers")
        assertTrue(msg.contains("hand="), "Crash dump should contain player hands")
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
