package cz.lbenda.games.marias.engine.rules

import cz.lbenda.games.marias.engine.action.GameAction
import cz.lbenda.games.marias.engine.model.Card
import cz.lbenda.games.marias.engine.model.Rank
import cz.lbenda.games.marias.engine.model.Suit
import cz.lbenda.games.marias.engine.state.ChooserDecisionType
import cz.lbenda.games.marias.engine.state.DealingPhase
import cz.lbenda.games.marias.engine.state.GamePhase
import cz.lbenda.games.marias.engine.state.GameState
import cz.lbenda.games.marias.engine.state.GameType
import cz.lbenda.games.marias.engine.state.Side

fun validate(state: GameState, action: GameAction): String? = when (action) {
    is GameAction.JoinGame -> when {
        state.phase != GamePhase.WAITING_FOR_PLAYERS -> "Game already started"
        state.players.size >= 3 -> "Game full"
        state.players.containsKey(action.playerId) -> "Already joined"
        action.playerName.isBlank() -> "Name required"
        else -> null
    }
    is GameAction.LeaveGame -> if (action.playerId !in state.players) "Not in game" else null
    is GameAction.StartGame -> when {
        state.phase != GamePhase.WAITING_FOR_PLAYERS -> "Already started"
        state.players.size != 3 -> "Need 3 players"
        else -> null
    }
    is GameAction.DealCards -> when {
        state.phase != GamePhase.DEALING -> "Not dealing phase"
        state.dealing.phase != DealingPhase.NOT_STARTED -> "Already dealing"
        action.pattern != null && action.pattern.validate() != null -> action.pattern.validate()
        else -> null
    }
    is GameAction.ChooseTrump -> when {
        state.phase != GamePhase.DEALING -> "Not dealing phase"
        state.dealing.decisionGate == null -> "No decision pending"
        action.playerId != state.dealing.decisionGate.playerId -> "Not chooser"
        !state.dealing.canMakeDecision(ChooserDecisionType.SELECT_TRUMP) -> "Trump selection not available"
        action.card !in (state.players[action.playerId]?.hand ?: emptyList()) -> "Card not in hand"
        else -> null
    }
    is GameAction.ChooserPass -> when {
        state.phase != GamePhase.DEALING -> "Not dealing phase"
        state.dealing.decisionGate == null -> "No decision pending"
        action.playerId != state.dealing.decisionGate.playerId -> "Not chooser"
        !state.dealing.canMakeDecision(ChooserDecisionType.PASS) -> "Pass not available"
        else -> null
    }
    is GameAction.PlaceBid -> when {
        state.phase != GamePhase.BIDDING -> "Not bidding phase"
        state.playerOrder[state.currentPlayerIndex] != action.playerId -> "Not your turn"
        action.playerId in state.bidding.passedPlayers -> "Already passed"
        state.bidding.currentBid != null && action.gameType.ordinal <= state.bidding.currentBid.ordinal -> "Bid too low"
        else -> null
    }
    is GameAction.Pass -> when {
        state.phase != GamePhase.BIDDING -> "Not bidding phase"
        state.playerOrder[state.currentPlayerIndex] != action.playerId -> "Not your turn"
        action.playerId in state.bidding.passedPlayers -> "Already passed"
        else -> null
    }
    is GameAction.ExchangeTalon -> when {
        state.phase != GamePhase.TALON_EXCHANGE -> "Not exchange phase"
        action.playerId != state.declarerId -> "Not declarer"
        action.cardsToDiscard.size != 2 -> "Must discard 2 cards"
        !isValidTalonDiscard(action.cardsToDiscard, state.gameType) -> "Cannot discard Ace or Ten to talon"
        else -> null
    }
    is GameAction.SelectTrump -> when {
        state.phase != GamePhase.TRUMP_SELECTION -> "Not trump selection phase"
        action.playerId != state.declarerId -> "Not declarer"
        !canAnnounceSevenVariant(state.gameType, action.trump, state.talon) -> "Cannot announce Seven - trump 7 was discarded"
        else -> null
    }
    is GameAction.AnnounceContract -> validateAnnounceContract(state, action)
    is GameAction.AcceptContracts -> validateAcceptContracts(state, action)
    is GameAction.DoubleCommitment -> validateDoubleCommitment(state, action)
    is GameAction.AnnounceDefenseContract -> validateAnnounceDefenseContract(state, action)
    is GameAction.DeclareOpenHand -> validateDeclareOpenHand(state, action)
    is GameAction.RespondToOpenHand -> validateRespondToOpenHand(state, action)
    is GameAction.PlayCard -> validatePlayCard(state, action)
    is GameAction.DeclareMarriage -> when {
        state.phase != GamePhase.PLAYING -> "Not playing phase"
        !hasMarriage(state.players[action.playerId]!!.hand, action.suit) -> "No marriage"
        else -> null
    }
    is GameAction.StartNewRound -> when {
        state.phase != GamePhase.SCORING && state.phase != GamePhase.FINISHED -> "Round not finished"
        else -> null
    }
    is GameAction.ReorderHand -> validateReorderHand(state, action)
}

private fun validateReorderHand(state: GameState, action: GameAction.ReorderHand): String? {
    val player = state.players[action.playerId] ?: return "Player not in game"
    val currentHand = player.hand
    val newOrder = action.cards

    if (newOrder.size != currentHand.size) return "Card count mismatch"
    if (newOrder.toSet() != currentHand.toSet()) return "Cards don't match current hand"

    return null
}

private fun validatePlayCard(state: GameState, action: GameAction.PlayCard): String? {
    if (state.phase != GamePhase.PLAYING) return "Not playing phase"
    if (state.playerOrder[state.currentPlayerIndex] != action.playerId) return "Not your turn"

    val hand = state.players[action.playerId]!!.hand
    if (action.card !in hand) return "Card not in hand"

    val leadSuit = state.trick.leadSuit
    if (leadSuit != null && action.card.suit != leadSuit) {
        if (hand.any { it.suit == leadSuit }) return "Must follow suit"
        if (state.trump != null && action.card.suit != state.trump && hand.any { it.suit == state.trump }) {
            return "Must trump"
        }
    }
    return null
}

fun validCards(state: GameState, playerId: String): List<Card> {
    if (state.phase != GamePhase.PLAYING) return emptyList()
    if (state.playerOrder[state.currentPlayerIndex] != playerId) return emptyList()

    val hand = state.players[playerId]!!.hand
    val leadSuit = state.trick.leadSuit ?: return hand

    val suitCards = hand.filter { it.suit == leadSuit }
    if (suitCards.isNotEmpty()) return suitCards

    if (state.trump != null) {
        val trumpCards = hand.filter { it.suit == state.trump }
        if (trumpCards.isNotEmpty()) return trumpCards
    }

    return hand
}

/**
 * Validates that cards can be discarded to talon.
 * Aces and Tens cannot be discarded, except in Misère and Slam contracts.
 */
fun isValidTalonDiscard(cards: List<Card>, gameType: GameType?): Boolean {
    // Misère and Slam allow any cards to be discarded
    if (gameType == GameType.MISERE || gameType == GameType.SLAM) {
        return true
    }

    // Check for Ace or Ten - not allowed in normal games
    return cards.none { it.rank == Rank.ACE || it.rank == Rank.TEN }
}

/**
 * Validates that Seven-variant game types can be announced.
 * If trump 7 was discarded to talon, Seven variants cannot be announced.
 */
// --- Contract Selection Validation ---

private fun validateAnnounceContract(state: GameState, action: GameAction.AnnounceContract): String? {
    if (state.phase != GamePhase.CONTRACT_SELECTION) return "Not contract selection phase"
    if (state.contractSelection.currentResponderId != action.playerId) return "Not your turn"
    if (action.playerId != state.declarerId) return "Only declarer can announce contract"
    if (state.contractSelection.declarerCommitment != null) return "Contract already announced"
    return null
}

private fun validateAcceptContracts(state: GameState, action: GameAction.AcceptContracts): String? {
    if (state.phase != GamePhase.CONTRACT_SELECTION) return "Not contract selection phase"
    if (state.contractSelection.currentResponderId != action.playerId) return "Not your turn"
    if (state.contractSelection.declarerCommitment == null) return "No commitment to accept"
    if (state.contractSelection.waitingForOpenHandResponse) return "Must respond to open hand first"
    return null
}

private fun validateDoubleCommitment(state: GameState, action: GameAction.DoubleCommitment): String? {
    if (state.phase != GamePhase.CONTRACT_SELECTION) return "Not contract selection phase"
    if (state.contractSelection.currentResponderId != action.playerId) return "Not your turn"
    if (state.contractSelection.waitingForOpenHandResponse) return "Must respond to open hand first"
    val cs = state.contractSelection
    val commitment = findCommitment(cs, action.commitmentId)
        ?: return "Commitment not found"
    if (commitment.doublingLevel >= 4) return "Maximum doubling level reached"
    val playerSide = state.sideOf(action.playerId) ?: return "Player not in game"
    if (commitment.doublingLevel == 0) {
        // First double: must be opposing side
        if (playerSide == commitment.ownerSide) return "Cannot double own commitment at level 0"
    } else {
        // Alternating: last doubled by side must be opposing
        if (commitment.lastDoubledBySide == playerSide) return "Opposing side must raise first"
    }
    return null
}

private fun validateAnnounceDefenseContract(state: GameState, action: GameAction.AnnounceDefenseContract): String? {
    if (state.phase != GamePhase.CONTRACT_SELECTION) return "Not contract selection phase"
    if (state.contractSelection.currentResponderId != action.playerId) return "Not your turn"
    if (state.contractSelection.waitingForOpenHandResponse) return "Must respond to open hand first"
    if (state.sideOf(action.playerId) != Side.DEFENSE) return "Only defense can announce defense contract"
    val cs = state.contractSelection
    if (cs.defenseCommitments.size >= 2) return "Maximum defense commitments reached"
    if (cs.defenseCommitments.any { it.ownerId == action.playerId }) return "Already announced a defense contract"
    if (cs.defenseCommitments.any { it.contractType == action.contractType }) return "Duplicate defense contract type"
    return null
}

private fun validateDeclareOpenHand(state: GameState, action: GameAction.DeclareOpenHand): String? {
    if (state.phase != GamePhase.CONTRACT_SELECTION) return "Not contract selection phase"
    if (state.contractSelection.currentResponderId != action.playerId) return "Not your turn"
    if (state.contractSelection.openHand != null) return "Open hand already declared"
    return null
}

private fun validateRespondToOpenHand(state: GameState, action: GameAction.RespondToOpenHand): String? {
    if (state.phase != GamePhase.CONTRACT_SELECTION) return "Not contract selection phase"
    if (state.contractSelection.currentResponderId != action.playerId) return "Not your turn"
    if (!state.contractSelection.waitingForOpenHandResponse) return "No open hand to respond to"
    if (state.sideOf(action.playerId) != Side.DEFENSE) return "Only defense can respond to open hand"
    val oh = state.contractSelection.openHand ?: return "No open hand declared"
    if (action.playerId in oh.defenseResponses) return "Already responded to open hand"
    return null
}

private fun findCommitment(cs: cz.lbenda.games.marias.engine.state.ContractSelectionState, id: String): cz.lbenda.games.marias.engine.state.Commitment? {
    if (cs.declarerCommitment?.id == id) return cs.declarerCommitment
    return cs.defenseCommitments.find { it.id == id }
}

fun canAnnounceSevenVariant(gameType: GameType?, trump: Suit, talon: List<Card>): Boolean {
    // Only check for Seven-variant game types
    val sevenVariants = setOf(GameType.SEVEN, GameType.HUNDRED_SEVEN, GameType.TWO_SEVENS)
    if (gameType == null || gameType !in sevenVariants) {
        return true
    }

    // Check if trump 7 is in talon - if so, cannot announce Seven variant
    val trump7 = Card(trump, Rank.SEVEN)
    return trump7 !in talon
}
