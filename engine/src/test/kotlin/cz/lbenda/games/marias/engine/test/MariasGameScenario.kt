package cz.lbenda.games.marias.engine.test

import cz.lbenda.games.engine.actions.CommonGameAction
import cz.lbenda.games.engine.actions.CommonGameActionKinds
import cz.lbenda.games.engine.model.*
import cz.lbenda.games.engine.rules.RuleEngine
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.action.MariashGameActionKinds
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.rules.MariasThreePlayerRuleSet
import org.junit.jupiter.api.Assertions

/**
 * BDD-style scenario runner for Marias three-player game.
 *
 * Wraps the [RuleEngine] and provides three levels of API:
 *
 * **Low-level**: [submit] / [submitFromAllowed] — raw action submission + engine run.
 *
 * **High-level**: [joinPlayers] / [cutDeck] / [selectTrump] / [playCard] / … —
 * convenience methods that find the matching allowed action, apply a selector, and submit.
 *
 * **Quick setup**: [quickSetup] — fast-forward through join/cut/deal/bid/doubling
 * with configurable stop point via [SetupPhase].
 *
 * ## Debugging features
 *
 * - **Step log**: Every [submit] records a [StepRecord] in a ring buffer ([steps],
 *   last [maxStepLogSize] entries). On crash, the last N steps are printed.
 * - **Dump on failure**: [submit] catches exceptions and wraps them with full context:
 *   seed, phase, awaiting, hands, table, talon, trump, last step records.
 * - **Invariant checks**: [assertInvariants] verifies card uniqueness, zone totals,
 *   and allowed-action validity. Runs automatically after every step when
 *   [checkInvariants] is true.
 * - **Verbose mode**: When [verbose] is true, prints a state snapshot after every step.
 *
 * ## Example usage
 *
 * ```kotlin
 * val scenario = MariasGameScenario(seed = 42L, verbose = true, checkInvariants = true)
 * scenario.quickSetup(toPhase = SetupPhase.PLAY_TRICKS)
 * scenario.playCard { it.first() }
 * scenario.logState("After first card")
 * ```
 *
 * @param seed deterministic seed for deck shuffling
 * @param verbose if true, prints state summary after every step
 * @param checkInvariants if true, runs [assertInvariants] after every step
 * @param captureHistory if true, stores full [GameState] objects in [history] (memory-heavy)
 * @param maxStepLogSize maximum number of [StepRecord] entries to keep in the ring buffer
 */
class MariasGameScenario(
    val seed: Long = 42L,
    val verbose: Boolean = false,
    val checkInvariants: Boolean = false,
    val captureHistory: Boolean = false,
    val maxStepLogSize: Int = 50,
) {
    private val ruleSetProvider = MariasThreePlayerRuleSet()
    private val engine = RuleEngine(
        ruleset = ruleSetProvider.rules,
        makeTrigger = ::makeTrigger
    )

    private var _state: GameState = GameState(
        id = GameInstanceId("scenario-$seed"),
        ruleSetId = RuleSetId(ruleSetProvider.id),
        config = ruleSetProvider.config,
        phase = CommonGamePhase.WaitForPlayerToJoin,
        gameSeed = seed,
    )

    /** Current game state (read-only). */
    val state: GameState get() = _state

    /** Step counter, incremented on every [submit] call. */
    var stepCount: Int = 0
        private set

    // ── Step log (ring buffer) ──────────────────────────────────

    private val _steps = ArrayDeque<StepRecord>(maxStepLogSize + 1)

    /** Last [maxStepLogSize] step records (most recent last). */
    val steps: List<StepRecord> get() = _steps.toList()

    // ── Full history (optional) ─────────────────────────────────

    private val _history = if (captureHistory) mutableListOf(_state) else null

    /**
     * Full [GameState] history (only populated when [captureHistory] is true).
     * Returns null when history capture is disabled.
     */
    val history: List<GameState>? get() = _history?.toList()

    // ── Trigger function (matches MariasRuleSetFlowTest) ────────

    private fun makeTrigger(state: GameState): Trigger {
        val awaitingPrompt = (state.awaiting as? AwaitingForPlayer)?.prompt
        if (state.pendingActions.isEmpty()) {
            if (awaitingPrompt == CommonGameActionKinds.ShuffleDeck ||
                awaitingPrompt == MariashGameActionKinds.TrumpSelection
            ) {
                return Trigger.ActionKind(awaitingPrompt)
            }
            if (state.phase == CommonGamePhase.PlayTricks && state.cardsInZone(ZonePath("table")).size == 3) {
                return Trigger.Phase(state.phase)
            }
        }
        return Trigger.Phase(state.phase)
    }

    // ═══════════════════════════════════════════════════════════
    //  LOW-LEVEL API
    // ═══════════════════════════════════════════════════════════

    /**
     * Submit a single action as pendingAction and run the engine.
     *
     * This is the fundamental operation — all high-level methods use this.
     * Each call is one "step" in the step log.
     *
     * On engine exception, wraps it in [AssertionError] with full debug context
     * including seed, phase, hands, table, and the last N step records.
     */
    fun submit(action: GameAction): GameState {
        stepCount++
        val label = "Step $stepCount"
        val beforePhase = _state.phase
        val beforeAwaiting = _state.awaiting

        val record = StepRecord(
            step = stepCount,
            label = label,
            actionSummary = "${action::class.simpleName}(${action.kind.value}, player=${action.playerId?.value})",
            phaseBefore = beforePhase.toString(),
            awaitingBefore = beforeAwaiting?.toString(),
            allowedBefore = _state.allowedActions.map { formatAction(it) },
        )

        try {
            _state = engine.run(_state.copy(pendingActions = listOf(action)))
            val completedRecord = record.copy(
                phaseAfter = _state.phase.toString(),
                awaitingAfter = _state.awaiting?.toString(),
            )
            addStepRecord(completedRecord)
            _history?.add(_state)

            if (checkInvariants) {
                assertInvariants()
            }
            if (verbose) {
                logState(label)
            }
            return _state
        } catch (e: Exception) {
            addStepRecord(record.copy(error = e.message))
            throw AssertionError(buildCrashDump(label, action, beforePhase, beforeAwaiting, e), e)
        }
    }

    /**
     * Submit multiple actions in sequence, each as its own step.
     *
     * Internally calls [submit] for each action, so every action gets its own
     * step record, invariant check, and verbose output.
     */
    fun submitAll(vararg actions: GameAction): GameState {
        actions.forEach { submit(it) }
        return _state
    }

    /**
     * Pick an action from allowedActions using a selector, then [submit] it.
     */
    fun submitFromAllowed(selector: (List<GameAction>) -> GameAction): GameState {
        val allowed = _state.allowedActions
        check(allowed.isNotEmpty()) {
            "No allowed actions at step $stepCount. Phase=${_state.phase}, awaiting=${_state.awaiting}"
        }
        return submit(selector(allowed))
    }

    // ═══════════════════════════════════════════════════════════
    //  INSPECTION & ASSERTIONS
    // ═══════════════════════════════════════════════════════════

    /** Run an inspection function on the current state (for side effects like logging). */
    fun inspect(block: (GameState) -> Unit) {
        block(_state)
    }

    /** Print a human-readable state summary with an optional label. */
    fun logState(label: String = "State") {
        println(_state.toDebugString().prependIndent("[$label] "))
    }

    /** Print the last N step records to stdout. */
    fun logSteps(last: Int = maxStepLogSize) {
        val records = _steps.takeLast(last)
        println("=== Last ${records.size} steps (seed=$seed) ===")
        records.forEach { println(it) }
    }

    fun assertPhase(expected: GamePhase) {
        Assertions.assertEquals(expected, _state.phase,
            "Expected phase $expected but was ${_state.phase} at step $stepCount")
    }

    fun assertAwaitingPlayer(playerId: String) {
        val awaiting = _state.awaiting as? AwaitingForPlayer
        Assertions.assertNotNull(awaiting, "Expected AwaitingForPlayer but was ${_state.awaiting}")
        Assertions.assertEquals(PlayerInstanceId(playerId), awaiting!!.playerId,
            "Expected awaiting player $playerId but was ${awaiting.playerId.value}")
    }

    fun assertTricks(expected: Int) {
        val ps = _state.customState as? MariashPlayState
        Assertions.assertNotNull(ps, "No MariashPlayState")
        Assertions.assertEquals(expected, ps!!.tricks,
            "Expected $expected tricks but was ${ps.tricks}")
    }

    /**
     * Verify core state invariants. Throws [AssertionError] on the first violation.
     *
     * Checks performed:
     * 1. Every card appears in exactly one zone (no duplicates, no orphans).
     * 2. Total card count equals the configured deck size (after deck is created).
     * 3. Every allowed AtomicMoveCard action only references cards that are actually
     *    in the acting player's hand (detects state corruption before it causes a crash).
     */
    fun assertInvariants() {
        val cards = _state.cards

        // 1) No card appears twice
        val duplicates = cards.groupBy { it.id }.filter { it.value.size > 1 }
        if (duplicates.isNotEmpty()) {
            val detail = duplicates.map { (id, copies) ->
                "${id.value} in zones: ${copies.map { it.zone.value }}"
            }
            Assertions.fail<Unit>("Card(s) appear in multiple zones: $detail")
        }

        // 2) Total card count matches deck size (only check after deck is created)
        if (cards.isNotEmpty()) {
            Assertions.assertEquals(_state.config.deckSize, cards.size,
                "Total card count ${cards.size} does not match deck size ${_state.config.deckSize}")
        }

        // 3) Every allowed action only references cards that exist in the game
        val allCardIds = cards.map { it.id }.toSet()
        _state.allowedActions
            .filterIsInstance<CommonGameAction.AtomicMoveCard>()
            .forEach { action ->
                val missingCards = action.availableCardIds.filter { it !in allCardIds }
                if (missingCards.isNotEmpty()) {
                    Assertions.fail<Unit>(
                        "Allowed action ${action.kind.value} for ${action.playerId.value} " +
                            "references non-existent cards: ${missingCards.map { it.value }}"
                    )
                }
            }

        // 4) Trick-play MoveCard actions only reference cards in the player's hand
        _state.allowedActions
            .filterIsInstance<CommonGameAction.AtomicMoveCard>()
            .filter { it.kind == CommonGameActionKinds.MoveCard }
            .forEach { action ->
                val player = _state.players.firstOrNull { it.id == action.playerId } as? MariashPlayer
                if (player != null) {
                    val handCardIds = _state.cardsInZone(player.handZone).map { it.id }.toSet()
                    val invalidCards = action.availableCardIds.filter { it !in handCardIds }
                    if (invalidCards.isNotEmpty()) {
                        Assertions.fail<Unit>(
                            "Trick-play action for ${player.id.value} " +
                                "references cards not in hand: ${invalidCards.map { it.value }}. " +
                                "Hand contains: ${handCardIds.map { it.value }}"
                        )
                    }
                }
            }
    }

    // ═══════════════════════════════════════════════════════════
    //  HIGH-LEVEL API — SETUP
    // ═══════════════════════════════════════════════════════════

    /** Join 3 players and run the engine. */
    fun joinPlayers(
        p1: String = "p1",
        p2: String = "p2",
        p3: String = "p3",
    ): GameState = submitAll(
        joinAction(p1),
        joinAction(p2),
        joinAction(p3),
    )

    /** Cut the deck with the given variant. */
    fun cutDeck(variant: MariashGameAction.CutDeckVariants): GameState {
        val template = _state.allowedActions
            .filterIsInstance<MariashGameAction.CutDeck>()
            .firstOrNull()
            ?: error("No CutDeck action available. Phase=${_state.phase}, allowed=${_state.allowedActions.map { it::class.simpleName }}")
        return submit(template.copy(variant = variant))
    }

    // ── Cut deck convenience overloads ──

    fun cutDeckTop(): GameState = cutDeck(MariashGameAction.CutDeckVariants.TOP)
    fun cutDeckMiddle(): GameState = cutDeck(MariashGameAction.CutDeckVariants.MIDDLE)
    fun cutDeckBottom(): GameState = cutDeck(MariashGameAction.CutDeckVariants.BOTTOM)

    // ═══════════════════════════════════════════════════════════
    //  HIGH-LEVEL API — TRUMP & TALON
    // ═══════════════════════════════════════════════════════════

    /**
     * Select a trump card from the chooser's hand.
     * @param selector given available cards, return the one to select as trump
     */
    fun selectTrump(selector: (List<PlayCard>) -> PlayCard): GameState {
        val action = _state.allowedActions
            .filterIsInstance<CommonGameAction.AtomicMoveCard>()
            .firstOrNull { it.kind == MariashGameActionKinds.TrumpSelection }
            ?: error("No TrumpSelection action available. Phase=${_state.phase}")
        val available = action.availableCardIds.mapNotNull { _state.findCard(it) }
        val chosen = selector(available)
        return submit(action.copy(cardIds = listOf(chosen.id)))
    }

    /**
     * Take the trump card back from the trump zone to hand.
     * Returns null if no DrawCard action is available (e.g. trump already in hand).
     */
    fun takeTrumpBack(): GameState? {
        val drawAction = _state.allowedActions
            .filterIsInstance<CommonGameAction.AtomicMoveCard>()
            .firstOrNull { it.kind == CommonGameActionKinds.DrawCard }
            ?: return null
        val cardId = drawAction.availableCardIds.first()
        return submit(drawAction.copy(cardIds = listOf(cardId)))
    }

    /**
     * Select 2 cards from the chooser's hand for the talon.
     * @param selector given available cards as PlayCards, return 2 CardInstanceIds to discard
     */
    fun selectTalon(selector: (List<PlayCard>) -> List<CardInstanceId>): GameState {
        val action = _state.allowedActions
            .filterIsInstance<CommonGameAction.AtomicMoveCard>()
            .firstOrNull { it.kind == MariashGameActionKinds.TalonSelection }
            ?: error("No TalonSelection action available. Phase=${_state.phase}")
        val available = action.availableCardIds.mapNotNull { _state.findCard(it) }
        val chosen = selector(available)
        check(chosen.size == 2) { "Must select exactly 2 cards for talon, got ${chosen.size}" }
        return submit(action.copy(cardIds = chosen))
    }

    // ═══════════════════════════════════════════════════════════
    //  HIGH-LEVEL API — BINDING & DOUBLING
    // ═══════════════════════════════════════════════════════════

    fun chooseBinding(variant: MariashGameAction.BindingVariants): GameState {
        val action = _state.allowedActions
            .filterIsInstance<MariashGameAction.BindingChoice>()
            .firstOrNull()
            ?: error("No BindingChoice action available. Phase=${_state.phase}")
        return submit(action.copy(variant = variant))
    }

    fun respondToBinding(variant: MariashGameAction.BindingResponseVariants): GameState {
        val action = _state.allowedActions
            .filterIsInstance<MariashGameAction.BindingResponse>()
            .firstOrNull()
            ?: error("No BindingResponse action available. Phase=${_state.phase}")
        return submit(action.copy(variant = variant))
    }

    fun doubling(variant: MariashGameAction.DoublingVariants): GameState {
        val action = _state.allowedActions
            .filterIsInstance<MariashGameAction.Doubling>()
            .firstOrNull()
            ?: error("No Doubling action available. Phase=${_state.phase}")
        return submit(action.copy(variant = variant))
    }

    fun trumpGameCommitmentChoice(variant: MariashGameAction.TrumpGameCommitmentChoiceVariants): GameState {
        val action = _state.allowedActions
            .filterIsInstance<MariashGameAction.TrumpGameCommitmentChoice>()
            .firstOrNull()
            ?: error("No TrumpGameCommitmentChoice action available. Phase=${_state.phase}")
        return submit(action.copy(variant = variant))
    }

    fun trumpGameDeclaration(variant: MariashGameAction.TrumpGameDeclarationVariants): GameState {
        val action = _state.allowedActions
            .filterIsInstance<MariashGameAction.TrumpGameDeclaration>()
            .firstOrNull()
            ?: error("No TrumpGameDeclaration action available. Phase=${_state.phase}")
        return submit(action.copy(variant = variant))
    }

    fun trumpGameDefenseChoice(variant: MariashGameAction.TrumpGameDefenseChoiceVariants): GameState {
        val action = _state.allowedActions
            .filterIsInstance<MariashGameAction.TrumpGameDefenseChoice>()
            .firstOrNull()
            ?: error("No TrumpGameDefenseChoice action available. Phase=${_state.phase}")
        return submit(action.copy(variant = variant))
    }

    // ── Binding & doubling convenience overloads ──

    fun chooseTrumpGame(): GameState = chooseBinding(MariashGameAction.BindingVariants.TRUMP_GAME)
    fun chooseBetl(): GameState = chooseBinding(MariashGameAction.BindingVariants.MISERE)
    fun chooseDurch(): GameState = chooseBinding(MariashGameAction.BindingVariants.SLAM)

    fun acceptBinding(): GameState = respondToBinding(MariashGameAction.BindingResponseVariants.ACCEPT)
    fun declineBinding(): GameState = respondToBinding(MariashGameAction.BindingResponseVariants.DECLINE)

    fun passDoubling(): GameState = when {
        _state.allowedActions.any { it is MariashGameAction.TrumpGameCommitmentChoice } ->
            trumpGameCommitmentChoice(MariashGameAction.TrumpGameCommitmentChoiceVariants.PASS_ALL)
        else -> doubling(MariashGameAction.DoublingVariants.PASS)
    }
    fun double(): GameState {
        return when {
            _state.allowedActions.any { it is MariashGameAction.TrumpGameCommitmentChoice } -> {
                val a = _state.allowedActions.filterIsInstance<MariashGameAction.TrumpGameCommitmentChoice>().first()
                val pick = when {
                    a.availableVariants.contains(MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_BOTH) ->
                        MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_BOTH
                    a.availableVariants.contains(MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_MAIN) ->
                        MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_MAIN
                    a.availableVariants.contains(MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_SEVEN) ->
                        MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_SEVEN
                    else -> error("No double variant available in commitment choice: ${a.availableVariants}")
                }
                trumpGameCommitmentChoice(pick)
            }
            _state.allowedActions.any { it is MariashGameAction.TrumpGameDefenseChoice } ->
                trumpGameDefenseChoice(MariashGameAction.TrumpGameDefenseChoiceVariants.DOUBLE_GAME)
            else -> doubling(MariashGameAction.DoublingVariants.DOUBLE)
        }
    }

    fun passBindingDefenseChoice(): GameState =
        trumpGameDefenseChoice(MariashGameAction.TrumpGameDefenseChoiceVariants.PASS)

    fun declareTrumpGame(variant: MariashGameAction.TrumpGameDeclarationVariants): GameState =
        trumpGameDeclaration(variant)

    fun passTrumpCommitments(): GameState = when {
        _state.allowedActions.any { it is MariashGameAction.TrumpGameCommitmentChoice } ->
            trumpGameCommitmentChoice(MariashGameAction.TrumpGameCommitmentChoiceVariants.PASS_ALL)
        _state.allowedActions.any { it is MariashGameAction.TrumpGameDefenseChoice } ->
            trumpGameDefenseChoice(MariashGameAction.TrumpGameDefenseChoiceVariants.PASS)
        else -> passDoubling()
    }

    // ═══════════════════════════════════════════════════════════
    //  HIGH-LEVEL API — TRICK PLAY
    // ═══════════════════════════════════════════════════════════

    /**
     * Play a single card in the current trick.
     * @param selector given available cards, return the one to play
     */
    fun playCard(selector: (List<PlayCard>) -> PlayCard): GameState {
        val action = _state.allowedActions
            .filterIsInstance<CommonGameAction.AtomicMoveCard>()
            .firstOrNull { it.kind == CommonGameActionKinds.MoveCard }
            ?: error(
                "No MoveCard action available. Phase=${_state.phase}, " +
                    "awaiting=${_state.awaiting}, " +
                    "allowed=${_state.allowedActions.map { formatAction(it) }}"
            )
        val available = action.availableCardIds.mapNotNull { _state.findCard(it) }
        check(available.isNotEmpty()) { "MoveCard action has no available cards" }
        val chosen = selector(available)
        return submit(action.copy(cardIds = listOf(chosen.id)))
    }

    /**
     * Play a specific card by its short name (e.g., "10♠").
     */
    fun playCard(shortName: String): GameState {
        return playCard { available ->
            available.firstOrNull { it.id.value == shortName }
                ?: error("Card with shortName '$shortName' not found in available cards: ${available.map { it.id.value }}")
        }
    }

    /**
     * Play a full trick (3 cards). Each player picks using the selector.
     * @param selector card selection strategy; defaults to picking the first available card
     */
    fun playTrick(selector: (List<PlayCard>) -> PlayCard = { it.first() }): GameState {
        repeat(3) { playCard(selector) }
        return _state
    }

    // ═══════════════════════════════════════════════════════════
    //  QUICK SETUP
    // ═══════════════════════════════════════════════════════════

    /**
     * Phases at which [quickSetup] can stop. Each phase includes all preceding phases.
     */
    enum class SetupPhase {
        /** Stop after 3 players have joined (phase = PrepareTurn). */
        JOINED,
        /** Stop after deck is cut and dealt, awaiting trump selection. */
        DEALT,
        /** Stop after trump card is selected (phase = Binding). */
        TRUMP_SELECTED,
        /** Stop after talon exchange (trump back to hand + 2 cards to talon). */
        TALON_EXCHANGED,
        /** Stop after binding choice is made (TRUMP_GAME / MISERE / SLAM). */
        BINDING_CHOSEN,
        /** Stop after all binding responses are resolved. */
        BINDING_RESPONDED,
        /** Run through all setup including doubling (phase = PlayTricks). */
        PLAY_TRICKS,
    }

    /** Fast-forward the game from initial state to the requested [toPhase]. */
    fun quickSetup(
        toPhase: SetupPhase = SetupPhase.PLAY_TRICKS,
        players: Triple<String, String, String> = Triple("p1", "p2", "p3"),
        cutVariant: MariashGameAction.CutDeckVariants = MariashGameAction.CutDeckVariants.MIDDLE,
        bindingVariant: MariashGameAction.BindingVariants = MariashGameAction.BindingVariants.TRUMP_GAME,
        trumpSelector: (List<PlayCard>) -> PlayCard = { it.first() },
        talonSelector: (List<PlayCard>) -> List<CardInstanceId> = { hand -> hand.take(2).map { it.id } },
    ): GameState {
        joinPlayers(players.first, players.second, players.third)
        if (toPhase == SetupPhase.JOINED) return _state

        cutDeck(cutVariant)
        if (toPhase == SetupPhase.DEALT) return _state

        selectTrump(trumpSelector)
        if (toPhase == SetupPhase.TRUMP_SELECTED) return _state

        takeTrumpBack()
        selectTalon(talonSelector)
        if (toPhase == SetupPhase.TALON_EXCHANGED) return _state

        // BindingChoice may already be consumed by rules for certain flows
        while (_state.allowedActions.any { it is MariashGameAction.BindingChoice }) {
            chooseBinding(bindingVariant)
        }
        if (toPhase == SetupPhase.BINDING_CHOSEN) return _state

        while (_state.allowedActions.any { it is MariashGameAction.BindingResponse }) {
            respondToBinding(MariashGameAction.BindingResponseVariants.ACCEPT)
        }
        if (toPhase == SetupPhase.BINDING_RESPONDED) return _state

        while (_state.allowedActions.any { it is MariashGameAction.TrumpGameDeclaration }) {
            trumpGameDeclaration(MariashGameAction.TrumpGameDeclarationVariants.NOTHING)
        }

        while (_state.allowedActions.any { it is MariashGameAction.TrumpGameDefenseChoice }) {
            trumpGameDefenseChoice(MariashGameAction.TrumpGameDefenseChoiceVariants.PASS)
        }

        while (_state.allowedActions.any { it is MariashGameAction.TrumpGameCommitmentChoice }) {
            trumpGameCommitmentChoice(MariashGameAction.TrumpGameCommitmentChoiceVariants.PASS_ALL)
        }

        while (_state.allowedActions.any { it is MariashGameAction.Doubling }) {
            doubling(MariashGameAction.DoublingVariants.PASS)
        }

        return _state
    }

    // ═══════════════════════════════════════════════════════════
    //  PRIVATE HELPERS
    // ═══════════════════════════════════════════════════════════

    private fun joinAction(name: String) = CommonGameAction.JoinPlayer(
        id = GameActionInstanceId("join-$name"),
        playerId = PlayerInstanceId(name),
        player = BasicPlayer(PlayerInstanceId(name))
    )

    private fun addStepRecord(record: StepRecord) {
        _steps.addLast(record)
        if (_steps.size > maxStepLogSize) {
            _steps.removeFirst()
        }
    }

    private fun formatAction(action: GameAction): String =
        "${action::class.simpleName}(${action.kind.value}, player=${action.playerId?.value})"

    private fun buildCrashDump(
        label: String,
        action: GameAction,
        beforePhase: GamePhase,
        beforeAwaiting: AwaitingAction?,
        exception: Exception,
    ): String = buildString {
        appendLine("=== SCENARIO CRASH at $label ===")
        appendLine("Seed: $seed")
        appendLine()

        appendLine("── Context ──")
        appendLine("Phase before: $beforePhase")
        appendLine("Awaiting before: $beforeAwaiting")
        appendLine("Submitted action: ${formatAction(action)}")
        appendLine("AllowedActions: ${_state.allowedActions.map { formatAction(it) }}")
        appendLine()

        appendLine("── Players ──")
        _state.players.forEach { p ->
            val mp = p as? MariashPlayer ?: return@forEach
            val hand = _state.cardsInZone(mp.handZone)
            appendLine("  ${mp.id.value} (${mp.playerRole}): hand=[${hand.joinToString { "${it.rankId.value}${it.suitId.value}" }}]")
        }
        appendLine()

        val ps = _state.customState as? MariashPlayState
        if (ps != null) {
            appendLine("── Game state ──")
            appendLine("  binding=${ps.bindingVariant}, doubling=${ps.doublingVariant}")
            appendLine("  trumpSuit=${ps.trumpSuit?.value}, tricks=${ps.tricks}")
            appendLine("  firstCardPlayer=${ps.fristCardInTrickPlayer?.value}")
            val table = _state.cardsInZone(ps.tableZone)
            val talon = _state.cardsInZone(ps.talonZone)
            val trump = _state.cardsInZone(ps.trumpZone)
            appendLine("  table=[${table.joinToString { "${it.rankId.value}${it.suitId.value}" }}]")
            appendLine("  talon=[${talon.joinToString { "${it.rankId.value}${it.suitId.value}" }}]")
            appendLine("  trump=[${trump.joinToString { "${it.rankId.value}${it.suitId.value}" }}]")
            appendLine()
        }

        val recentSteps = _steps.takeLast(20)
        if (recentSteps.isNotEmpty()) {
            appendLine("── Last ${recentSteps.size} steps ──")
            recentSteps.forEach { appendLine("  $it") }
            appendLine()
        }

        appendLine("Exception: ${exception.message}")
    }
}

/**
 * Record of a single scenario step, stored in the step log ring buffer.
 *
 * Contains a snapshot of what happened (action, phase transitions, allowed actions)
 * without storing the full [GameState] object.
 */
data class StepRecord(
    val step: Int,
    val label: String,
    val actionSummary: String,
    val phaseBefore: String,
    val phaseAfter: String? = null,
    val awaitingBefore: String? = null,
    val awaitingAfter: String? = null,
    val allowedBefore: List<String> = emptyList(),
    val error: String? = null,
) {
    override fun toString(): String = buildString {
        append("#$step $actionSummary")
        if (phaseBefore != phaseAfter) append(" | phase: $phaseBefore -> $phaseAfter")
        else append(" | phase: $phaseBefore")
        if (error != null) append(" | ERROR: $error")
    }
}
