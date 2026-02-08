package cz.lbenda.games.marias.engine.reducer

import cz.lbenda.games.marias.engine.action.GameAction
import cz.lbenda.games.marias.engine.model.Card
import cz.lbenda.games.marias.engine.model.createShuffledDeck
import cz.lbenda.games.marias.engine.rules.determineTrickWinner
import cz.lbenda.games.marias.engine.rules.validate
import cz.lbenda.games.marias.engine.state.*
import cz.lbenda.games.marias.engine.state.Commitment
import cz.lbenda.games.marias.engine.state.OpenHandState

fun reduce(state: GameState, action: GameAction): GameState {
    validate(state, action)?.let { return state.copy(error = it, version = state.version + 1) }

    val next = when (action) {
        is GameAction.JoinGame -> state.copy(
            players = state.players + (action.playerId to PlayerState(action.playerId, action.playerName)),
            playerOrder = state.playerOrder + action.playerId
        )
        is GameAction.LeaveGame -> state.copy(
            players = state.players - action.playerId,
            playerOrder = state.playerOrder - action.playerId,
            phase = if (state.players.size == 1) GamePhase.FINISHED else state.phase
        )
        is GameAction.StartGame -> state.copy(phase = GamePhase.DEALING)
        is GameAction.DealCards -> dealCardsReducer(state, action)
        is GameAction.ChooseTrump -> chooseTrumpReducer(state, action)
        is GameAction.ChooserPass -> chooserPassReducer(state, action)
        is GameAction.PlaceBid -> placeBidReducer(state, action)
        is GameAction.Pass -> passReducer(state, action)
        is GameAction.ExchangeTalon -> exchangeTalonReducer(state, action)
        is GameAction.SelectTrump -> selectTrumpReducer(state, action)
        is GameAction.AnnounceContract -> announceContractReducer(state, action)
        is GameAction.AcceptContracts -> acceptContractsReducer(state, action)
        is GameAction.DoubleCommitment -> doubleCommitmentReducer(state, action)
        is GameAction.AnnounceDefenseContract -> announceDefenseContractReducer(state, action)
        is GameAction.DeclareOpenHand -> declareOpenHandReducer(state, action)
        is GameAction.RespondToOpenHand -> respondToOpenHandReducer(state, action)
        is GameAction.PlayCard -> playCardReducer(state, action)
        is GameAction.DeclareMarriage -> state // TODO: track marriages
        is GameAction.StartNewRound -> state.copy(
            players = state.players.mapValues { it.value.copy(hand = emptyList(), wonCards = emptyList(), hasPassed = false, isDealer = false) },
            dealerIndex = (state.dealerIndex + 1) % 3,
            currentPlayerIndex = (state.dealerIndex + 2) % 3,
            talon = emptyList(),
            trump = null,
            trumpCard = null,
            gameType = null,
            declarerId = null,
            dealing = DealingState(),
            bidding = BiddingState(),
            contractSelection = ContractSelectionState(),
            trick = TrickState(),
            tricksPlayed = 0,
            phase = GamePhase.DEALING,
            roundNumber = state.roundNumber + 1
        )
        is GameAction.ReorderHand -> {
            val player = state.players[action.playerId]!!
            state.copy(
                players = state.players + (action.playerId to player.copy(hand = action.cards))
            )
        }
    }
    return next.copy(error = null, version = state.version + 1)
}

private fun dealCardsReducer(state: GameState, action: GameAction.DealCards): GameState {
    val deck = action.deck ?: createShuffledDeck()
    val pattern = action.pattern ?: if (action.twoPhase) DealPattern.TWO_PHASE else DealPattern.STANDARD
    val chooserId = state.playerOrder[(state.dealerIndex + 1) % 3]

    return executeDealingPhaseA(state, deck, pattern, chooserId, action.twoPhase)
}

/**
 * Execute dealing: deal all cards, but for two-phase mode, keep chooser's remaining
 * cards as pending (on table) until the chooser makes a decision.
 */
private fun executeDealingPhaseA(
    state: GameState,
    deck: List<Card>,
    pattern: DealPattern,
    chooserId: String,
    twoPhase: Boolean
): GameState {
    val hands = state.playerOrder.associateWith { mutableListOf<Card>() }
    val dealOrder = state.playerOrder.associateWith { mutableListOf<Card>() }
    val talon = mutableListOf<Card>()
    val pendingCards = mutableListOf<Card>()

    var deckPos = 0
    var chooserCardCount = 0

    // Execute all dealing steps
    for (step in pattern.steps) {
        val targetId = when (step.playerOffset) {
            -1 -> null // talon
            else -> state.playerOrder[(state.dealerIndex + step.playerOffset) % 3]
        }

        repeat(step.cardCount) {
            val card = deck[deckPos++]
            when {
                targetId == null -> talon.add(card)
                twoPhase && targetId == chooserId -> {
                    dealOrder[targetId]!!.add(card)
                    if (chooserCardCount < pattern.previewCardsForChooser) {
                        // First N cards go to hand
                        hands[targetId]!!.add(card)
                        chooserCardCount++
                    } else {
                        // Remaining cards go to pending (on table)
                        pendingCards.add(card)
                    }
                }
                else -> {
                    hands[targetId]!!.add(card)
                    dealOrder[targetId]!!.add(card)
                }
            }
        }
    }

    // For two-phase dealing, pause and wait for chooser decision
    if (twoPhase && pendingCards.isNotEmpty()) {
        return state.copy(
            players = state.players.mapValues { (id, p) ->
                p.copy(
                    hand = hands[id]!!.sorted(),
                    isDealer = state.playerOrder.indexOf(id) == state.dealerIndex
                )
            },
            talon = talon.toList(),
            dealing = DealingState(
                phase = DealingPhase.WAITING_FOR_TRUMP,
                pattern = pattern,
                currentStepIndex = pattern.steps.size,
                deckPosition = deckPos,
                deck = deck,
                chooserId = chooserId,
                pendingCards = pendingCards.toList(),
                dealOrder = dealOrder.mapValues { it.value.toList() },
                decisionGate = DecisionGate.trumpSelection(chooserId)
            ),
            currentPlayerIndex = state.playerOrder.indexOf(chooserId)
        )
    }

    // Complete dealing (non-two-phase or no pending cards)
    return state.copy(
        players = state.players.mapValues { (id, p) ->
            p.copy(
                hand = hands[id]!!.sorted(),
                isDealer = state.playerOrder.indexOf(id) == state.dealerIndex
            )
        },
        talon = talon.toList(),
        dealing = DealingState(
            phase = DealingPhase.COMPLETE,
            pattern = pattern,
            currentStepIndex = pattern.steps.size,
            deckPosition = deckPos,
            deck = deck,
            chooserId = chooserId,
            dealOrder = dealOrder.mapValues { it.value.toList() }
        ),
        phase = GamePhase.BIDDING,
        currentPlayerIndex = (state.dealerIndex + 1) % 3
    )
}

/**
 * Chooser selects trump by placing a card face-down on desk.
 * Per rules:
 * 1. Chooser has 7 cards, places trump → 6 in hand + 1 on desk
 * 2. Receives pending cards (3) + talon (2) = 5 more → 11 in hand + 1 on desk = 12 total
 * 3. Then goes to TALON_EXCHANGE to discard 2 cards
 * 4. Trump stays on desk until "Good" response (handled later)
 */
private fun chooseTrumpReducer(state: GameState, action: GameAction.ChooseTrump): GameState {
    val dealing = state.dealing
    val chooserId = dealing.chooserId!!
    val chooser = state.players[chooserId]!!
    val trumpCard = action.card

    // Remove trump card from hand (placed face-down on desk)
    // Chooser had 7 cards, now has 6 in hand + 1 on desk
    val handWithoutTrump = chooser.hand - trumpCard

    // Add pending cards (3) AND talon (2) to hand
    // Chooser now has: 6 + 3 + 2 = 11 in hand + 1 on desk = 12 total
    val newHand = handWithoutTrump + dealing.pendingCards + state.talon

    return state.copy(
        players = state.players + (chooserId to chooser.copy(hand = newHand)),
        trump = trumpCard.suit,
        trumpCard = trumpCard,
        gameType = GameType.GAME,
        declarerId = chooserId,
        talon = emptyList(), // Talon picked up, will be recreated by discard
        dealing = dealing.copy(
            phase = DealingPhase.PHASE_B,
            pendingCards = emptyList(),
            trumpCard = trumpCard,
            decisionGate = null
        ),
        phase = GamePhase.TALON_EXCHANGE,
        currentPlayerIndex = state.playerOrder.indexOf(chooserId)
    )
}

/**
 * Chooser passes during dealing pause.
 * Moves pending cards to chooser's hand and proceeds to normal bidding.
 */
private fun chooserPassReducer(state: GameState, action: GameAction.ChooserPass): GameState {
    // Move pending cards to chooser's hand
    val stateAfterDeal = movePendingCardsToHand(state)

    // Continue to bidding without setting trump
    return stateAfterDeal.copy(
        phase = GamePhase.BIDDING,
        currentPlayerIndex = (state.dealerIndex + 1) % 3
    )
}

/**
 * Move pending cards (on table) to chooser's hand.
 */
private fun movePendingCardsToHand(state: GameState): GameState {
    val dealing = state.dealing
    val chooserId = dealing.chooserId!!
    val chooser = state.players[chooserId]!!

    // Add pending cards to chooser's hand
    val newHand = (chooser.hand + dealing.pendingCards)
    return state.copy(
        players = state.players + (chooserId to chooser.copy(hand = newHand)),
        dealing = dealing.copy(
            phase = DealingPhase.COMPLETE,
            pendingCards = emptyList(),
            decisionGate = null // Decision made, clear gate
        )
    )
}

private fun placeBidReducer(state: GameState, action: GameAction.PlaceBid): GameState {
    val nextIndex = nextActiveBidder(state.playerOrder, state.currentPlayerIndex, state.bidding.passedPlayers)
    return state.copy(
        bidding = state.bidding.copy(currentBid = action.gameType, bidderId = action.playerId),
        currentPlayerIndex = nextIndex
    )
}

private fun passReducer(state: GameState, action: GameAction.Pass): GameState {
    val newPassed = state.bidding.passedPlayers + action.playerId
    val active = state.playerOrder.filter { it !in newPassed }

    // Bidding ends when only one active player remains
    if (active.size == 1) {
        val declarer = if (state.bidding.currentBid != null) active.first() else state.playerOrder[state.dealerIndex]
        val gameType = state.bidding.currentBid ?: GameType.GAME
        return state.copy(
            bidding = state.bidding.copy(passedPlayers = newPassed),
            declarerId = declarer,
            gameType = gameType,
            phase = GamePhase.TALON_EXCHANGE,
            currentPlayerIndex = state.playerOrder.indexOf(declarer)
        )
    }

    return state.copy(
        bidding = state.bidding.copy(passedPlayers = newPassed),
        currentPlayerIndex = nextActiveBidder(state.playerOrder, state.currentPlayerIndex, newPassed)
    )
}

private fun nextActiveBidder(order: List<String>, current: Int, passed: Set<String>): Int {
    var next = (current + 1) % order.size
    repeat(order.size) {
        if (order[next] !in passed) return next
        next = (next + 1) % order.size
    }
    return current
}

private fun exchangeTalonReducer(state: GameState, action: GameAction.ExchangeTalon): GameState {
    val declarer = state.players[action.playerId]!!

    // If talon is empty (chooser already picked it up), just discard from hand
    // If talon has cards (normal bidding flow), pick up talon first then discard
    val handWithTalon = declarer.hand + state.talon
    val newHand = handWithTalon.filterNot { it in action.cardsToDiscard }

    val nextPhase = when {
        state.gameType?.requiresTrump == true && state.trump == null -> GamePhase.TRUMP_SELECTION
        state.gameType?.requiresTrump == true && state.trump != null -> GamePhase.CONTRACT_SELECTION
        else -> GamePhase.PLAYING
    }

    // Trump card stays on desk during CONTRACT_SELECTION, returns to hand otherwise
    val finalHand = if (nextPhase != GamePhase.CONTRACT_SELECTION && state.trumpCard != null && state.trumpCard !in newHand) {
        newHand + state.trumpCard
    } else {
        newHand
    }

    val declarerId = state.declarerId!!
    val leadPlayerId = state.playerOrder[(state.dealerIndex + 1) % 3]
    return state.copy(
        players = state.players + (action.playerId to declarer.copy(hand = finalHand)),
        talon = action.cardsToDiscard,
        phase = nextPhase,
        contractSelection = if (nextPhase == GamePhase.CONTRACT_SELECTION) {
            ContractSelectionState(currentResponderId = declarerId)
        } else state.contractSelection,
        trick = if (nextPhase == GamePhase.PLAYING) TrickState(leadPlayerId = leadPlayerId) else state.trick,
        currentPlayerIndex = when (nextPhase) {
            GamePhase.CONTRACT_SELECTION -> state.playerOrder.indexOf(declarerId)
            GamePhase.PLAYING -> state.playerOrder.indexOf(leadPlayerId)
            else -> state.currentPlayerIndex
        }
    )
}

private fun selectTrumpReducer(state: GameState, action: GameAction.SelectTrump): GameState {
    val declarerId = state.declarerId!!
    return state.copy(
        trump = action.trump,
        phase = GamePhase.CONTRACT_SELECTION,
        currentPlayerIndex = state.playerOrder.indexOf(declarerId),
        contractSelection = ContractSelectionState(currentResponderId = declarerId)
    )
}

// --- Contract Selection Reducers ---

private fun announceContractReducer(state: GameState, action: GameAction.AnnounceContract): GameState {
    val cs = state.contractSelection
    val commitment = Commitment(
        id = "c${cs.nextCommitmentId}",
        contractType = action.contractType,
        ownerId = action.playerId,
        ownerSide = Side.DECLARER
    )
    val nextResponder = nextContractResponder(state, action.playerId)
    return state.copy(
        contractSelection = cs.copy(
            declarerCommitment = commitment,
            acceptedSinceLastRaise = setOf(action.playerId),
            currentResponderId = nextResponder,
            nextCommitmentId = cs.nextCommitmentId + 1
        ),
        currentPlayerIndex = state.playerOrder.indexOf(nextResponder)
    )
}

private fun acceptContractsReducer(state: GameState, action: GameAction.AcceptContracts): GameState {
    val cs = state.contractSelection
    val newAccepted = cs.acceptedSinceLastRaise + action.playerId
    if (newAccepted.size >= 3) {
        return transitionFromContractSelection(state.copy(
            contractSelection = cs.copy(acceptedSinceLastRaise = newAccepted)
        ))
    }
    val nextResponder = nextContractResponder(state, action.playerId)
    return state.copy(
        contractSelection = cs.copy(
            acceptedSinceLastRaise = newAccepted,
            currentResponderId = nextResponder
        ),
        currentPlayerIndex = state.playerOrder.indexOf(nextResponder)
    )
}

private fun doubleCommitmentReducer(state: GameState, action: GameAction.DoubleCommitment): GameState {
    val cs = state.contractSelection
    val playerSide = state.sideOf(action.playerId)!!
    val updatedCs = updateCommitment(cs, action.commitmentId) { c ->
        c.copy(doublingLevel = c.doublingLevel + 1, lastDoubledBySide = playerSide)
    }
    val nextResponder = nextContractResponder(state, action.playerId)
    return state.copy(
        contractSelection = updatedCs.copy(
            acceptedSinceLastRaise = setOf(action.playerId),
            currentResponderId = nextResponder
        ),
        currentPlayerIndex = state.playerOrder.indexOf(nextResponder)
    )
}

private fun announceDefenseContractReducer(state: GameState, action: GameAction.AnnounceDefenseContract): GameState {
    val cs = state.contractSelection
    val commitment = Commitment(
        id = "c${cs.nextCommitmentId}",
        contractType = action.contractType,
        ownerId = action.playerId,
        ownerSide = Side.DEFENSE
    )
    val nextResponder = nextContractResponder(state, action.playerId)
    return state.copy(
        contractSelection = cs.copy(
            defenseCommitments = cs.defenseCommitments + commitment,
            acceptedSinceLastRaise = setOf(action.playerId),
            currentResponderId = nextResponder,
            nextCommitmentId = cs.nextCommitmentId + 1
        ),
        currentPlayerIndex = state.playerOrder.indexOf(nextResponder)
    )
}

private fun declareOpenHandReducer(state: GameState, action: GameAction.DeclareOpenHand): GameState {
    val cs = state.contractSelection
    val defenseIds = state.defensePlayerIds
    val firstDefense = defenseIds.first()
    return state.copy(
        contractSelection = cs.copy(
            openHand = OpenHandState(declaringPlayerId = action.playerId),
            waitingForOpenHandResponse = true,
            currentResponderId = firstDefense
        ),
        currentPlayerIndex = state.playerOrder.indexOf(firstDefense)
    )
}

private fun respondToOpenHandReducer(state: GameState, action: GameAction.RespondToOpenHand): GameState {
    val cs = state.contractSelection
    val oh = cs.openHand!!
    val newResponses = oh.defenseResponses + (action.playerId to action.accept)
    val updatedOh = oh.copy(defenseResponses = newResponses)

    // If any defense rejects, resume contract flow
    if (!action.accept) {
        val nextResponder = nextContractResponder(state, action.playerId)
        return state.copy(
            contractSelection = cs.copy(
                openHand = updatedOh,
                waitingForOpenHandResponse = false,
                currentResponderId = nextResponder
            ),
            currentPlayerIndex = state.playerOrder.indexOf(nextResponder)
        )
    }

    // If both responded
    if (updatedOh.resolved) {
        return if (updatedOh.accepted) {
            // Both accept -> SCORING (auto-win)
            state.copy(
                contractSelection = cs.copy(openHand = updatedOh, waitingForOpenHandResponse = false),
                phase = GamePhase.SCORING
            )
        } else {
            // Should not reach here (rejection handled above), but just in case
            val nextResponder = nextContractResponder(state, action.playerId)
            state.copy(
                contractSelection = cs.copy(
                    openHand = updatedOh,
                    waitingForOpenHandResponse = false,
                    currentResponderId = nextResponder
                ),
                currentPlayerIndex = state.playerOrder.indexOf(nextResponder)
            )
        }
    }

    // First defense accepted, waiting for second
    val defenseIds = state.defensePlayerIds
    val nextDefense = defenseIds.first { it != action.playerId }
    return state.copy(
        contractSelection = cs.copy(
            openHand = updatedOh,
            currentResponderId = nextDefense
        ),
        currentPlayerIndex = state.playerOrder.indexOf(nextDefense)
    )
}

// --- Contract Selection Helpers ---

private fun nextContractResponder(state: GameState, currentPlayerId: String): String {
    val idx = state.playerOrder.indexOf(currentPlayerId)
    return state.playerOrder[(idx + 1) % state.playerOrder.size]
}

private fun transitionFromContractSelection(state: GameState): GameState {
    val declarerId = state.declarerId!!
    val declarer = state.players[declarerId]!!

    // Return trump card to declarer's hand
    val finalHand = if (state.trumpCard != null && state.trumpCard !in declarer.hand) {
        declarer.hand + state.trumpCard
    } else {
        declarer.hand
    }

    val leadPlayerId = state.playerOrder[(state.dealerIndex + 1) % state.playerOrder.size]
    return state.copy(
        players = state.players + (declarerId to declarer.copy(hand = finalHand)),
        phase = GamePhase.PLAYING,
        trick = TrickState(leadPlayerId = leadPlayerId),
        currentPlayerIndex = state.playerOrder.indexOf(leadPlayerId)
    )
}

private fun updateCommitment(
    cs: ContractSelectionState,
    commitmentId: String,
    transform: (Commitment) -> Commitment
): ContractSelectionState {
    if (cs.declarerCommitment?.id == commitmentId) {
        return cs.copy(declarerCommitment = transform(cs.declarerCommitment))
    }
    return cs.copy(
        defenseCommitments = cs.defenseCommitments.map {
            if (it.id == commitmentId) transform(it) else it
        }
    )
}

private fun playCardReducer(state: GameState, action: GameAction.PlayCard): GameState {
    val player = state.players[action.playerId]!!
    val newHand = player.hand - action.card
    val newTrick = state.trick.copy(
        cards = state.trick.cards + (action.playerId to action.card),
        leadPlayerId = state.trick.leadPlayerId ?: action.playerId
    )

    var newPlayers = state.players + (action.playerId to player.copy(hand = newHand))
    var trick = newTrick
    var tricksPlayed = state.tricksPlayed
    var nextPlayer = (state.currentPlayerIndex + 1) % 3
    var phase = state.phase

    // Trick complete
    if (newTrick.isComplete) {
        val winnerId = determineTrickWinner(newTrick, state.trump)
        val winner = newPlayers[winnerId]!!
        newPlayers = newPlayers + (winnerId to winner.copy(wonCards = winner.wonCards + newTrick.cards.map { it.second }))
        tricksPlayed++

        if (tricksPlayed == 10) {
            phase = GamePhase.SCORING
            trick = TrickState()
        } else {
            trick = TrickState(leadPlayerId = winnerId)
            nextPlayer = state.playerOrder.indexOf(winnerId)
        }
    }

    return state.copy(
        players = newPlayers,
        trick = trick,
        tricksPlayed = tricksPlayed,
        phase = phase,
        currentPlayerIndex = nextPlayer
    )
}
