package cz.lbenda.games.marias.engine.rules.binding

import cz.lbenda.games.engine.model.AwaitingForPlayer
import cz.lbenda.games.engine.model.CardExposure
import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameActionInstanceId
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.model.moveCardToZone
import cz.lbenda.games.engine.model.nextPlayer
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.action.MariashGameActionKinds
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.MariashTrumpCommitmentDecisionAction
import cz.lbenda.games.marias.engine.model.MariashTrumpCommitmentTrack
import cz.lbenda.games.marias.engine.model.MariashTrumpNegotiationSide
import cz.lbenda.games.marias.engine.model.MariashTrumpNegotiationState
import cz.lbenda.games.marias.engine.model.PlayerRole
import cz.lbenda.games.marias.engine.model.appendTrumpContractDecision

/**
 * Negotiates doubling / passing independently for TRUMP_GAME commitments:
 * - MAIN (GAME or HUNDRED, depending who called hundred)
 * - SEVEN (if called by any side)
 *
 * Defense has two responders. First defense may double/pass per track, then second defense
 * may act on the remaining (not doubled yet) tracks. Doubled tracks are then offered to the
 * declarer, who may pass/double per track. This repeats until all tracks are passed.
 */
class TrumpGameCommitmentChoiceRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.Binding)

    override fun canApply(state: GameState): Boolean {
        val action = state.pendingActions.firstOrNull { it.kind == MariashGameActionKinds.TrumpGameCommitmentChoice }
            as? MariashGameAction.TrumpGameCommitmentChoice ?: return false
        val playState = state.customState as? MariashPlayState ?: return false
        val negotiation = playState.trumpNegotiationState ?: return false
        return action.variant != null &&
                negotiation.actorPlayerId == action.playerId &&
                playState.bindingVariant == MariashGameAction.BindingVariants.TRUMP_GAME
    }

    override fun apply(state: GameState): GameState {
        val action = state.pendingActions.first { it.kind == MariashGameActionKinds.TrumpGameCommitmentChoice } as MariashGameAction.TrumpGameCommitmentChoice
        val actor = state.players.first { it.id == action.playerId } as MariashPlayer
        val playState = state.customState as MariashPlayState
        val negotiation = playState.trumpNegotiationState!!

        val (doubledTracks, passedTracks) = splitTracksByChoice(negotiation.openTracks, action.variant!!)

        var updatedPlayState = playState
        doubledTracks.forEach { track ->
            val nextDoubling = nextDoublingVariant(currentDoublingForTrack(updatedPlayState, track))
            updatedPlayState = when (track) {
                MariashTrumpCommitmentTrack.MAIN -> updatedPlayState.copy(doublingVariant = nextDoubling)
                MariashTrumpCommitmentTrack.SEVEN -> updatedPlayState.copy(trumpSevenDoublingVariant = nextDoubling)
            }.appendTrumpContractDecision(
                playerId = actor.id,
                track = track,
                action = MariashTrumpCommitmentDecisionAction.DOUBLE,
                doublingVariant = nextDoubling,
                note = "TRUMP commitment double/redouble",
            )
        }
        passedTracks.forEach { track ->
            updatedPlayState = updatedPlayState.appendTrumpContractDecision(
                playerId = actor.id,
                track = track,
                action = MariashTrumpCommitmentDecisionAction.PASS,
                note = "TRUMP commitment pass",
            )
        }

        return when (negotiation.side) {
            MariashTrumpNegotiationSide.DEFENSE -> handleDefenseTransition(state, updatedPlayState, actor, negotiation, doubledTracks, passedTracks)
            MariashTrumpNegotiationSide.DECLARER -> handleDeclarerTransition(state, updatedPlayState, doubledTracks)
        }
    }

    private fun handleDefenseTransition(
        state: GameState,
        playState: MariashPlayState,
        actor: MariashPlayer,
        negotiation: MariashTrumpNegotiationState,
        doubledTracksNow: Set<MariashTrumpCommitmentTrack>,
        passedTracksNow: Set<MariashTrumpCommitmentTrack>,
    ): GameState {
        val previouslyDoubled = negotiation.firstDefenseRoundDoubledTracks
        val totalDefenseDoubled = previouslyDoubled + doubledTracksNow

        if (negotiation.defenseStep == 1 && passedTracksNow.isNotEmpty()) {
            val secondDefense = nextDefenseAfter(state, actor.id)
            if (secondDefense != null) {
                return offerCommitmentChoice(
                    state = state,
                    playState = playState.copy(
                        trumpNegotiationState = negotiation.copy(
                            openTracks = passedTracksNow,
                            actorPlayerId = secondDefense.id,
                            side = MariashTrumpNegotiationSide.DEFENSE,
                            defenseStep = 2,
                            firstDefenseRoundDoubledTracks = doubledTracksNow,
                        )
                    ),
                    actorId = secondDefense.id,
                    openTracks = passedTracksNow,
                )
            }
        }

        return if (totalDefenseDoubled.isNotEmpty()) {
            val declarer = state.players.first { (it as MariashPlayer).playerRole == PlayerRole.DECLARER } as MariashPlayer
            offerCommitmentChoice(
                state = state,
                playState = playState.copy(
                    trumpNegotiationState = MariashTrumpNegotiationState(
                        openTracks = totalDefenseDoubled,
                        actorPlayerId = declarer.id,
                        side = MariashTrumpNegotiationSide.DECLARER,
                        defenseStep = 1,
                        firstDefenseRoundDoubledTracks = emptySet(),
                    )
                ),
                actorId = declarer.id,
                openTracks = totalDefenseDoubled,
            )
        } else {
            finishTrumpNegotiation(state, playState)
        }
    }

    private fun handleDeclarerTransition(
        state: GameState,
        playState: MariashPlayState,
        doubledTracksNow: Set<MariashTrumpCommitmentTrack>,
    ): GameState {
        if (doubledTracksNow.isEmpty()) {
            return finishTrumpNegotiation(state, playState)
        }

        val declarer = state.players.first { (it as MariashPlayer).playerRole == PlayerRole.DECLARER } as MariashPlayer
        val firstDefense = nextDefenseAfter(state, declarer.id)
            ?: return finishTrumpNegotiation(state, playState)

        return offerCommitmentChoice(
            state = state,
            playState = playState.copy(
                trumpNegotiationState = MariashTrumpNegotiationState(
                    openTracks = doubledTracksNow,
                    actorPlayerId = firstDefense.id,
                    side = MariashTrumpNegotiationSide.DEFENSE,
                    defenseStep = 1,
                    firstDefenseRoundDoubledTracks = emptySet(),
                )
            ),
            actorId = firstDefense.id,
            openTracks = doubledTracksNow,
        )
    }

    private fun offerCommitmentChoice(
        state: GameState,
        playState: MariashPlayState,
        actorId: cz.lbenda.games.engine.model.PlayerInstanceId,
        openTracks: Set<MariashTrumpCommitmentTrack>,
    ): GameState {
        val action = MariashGameAction.TrumpGameCommitmentChoice(
            id = GameActionInstanceId("trump-game-commitment-choice"),
            playerId = actorId,
            variant = null,
            availableVariants = availableVariants(openTracks, playState),
        )
        return state.copy(
            customState = playState,
            pendingActions = emptyList(),
            allowedActions = listOf(action),
            awaiting = AwaitingForPlayer(actorId, MariashGameActionKinds.TrumpGameCommitmentChoice),
        )
    }

    private fun finishTrumpNegotiation(state: GameState, playState: MariashPlayState): GameState {
        val declarer = state.players.first { (it as MariashPlayer).playerRole == PlayerRole.DECLARER } as MariashPlayer
        val trumpCard = state.cardsInZone(playState.trumpZone).firstOrNull()
        val cards = if (trumpCard != null) {
            state.cards.moveCardToZone(declarer.handZone, trumpCard.id, CardExposure.RevealedTo(setOf(declarer.id)))
        } else state.cards

        return state.copy(
            cards = cards,
            customState = playState.copy(
                trumpNegotiationState = null,
                doublingVariant = playState.doublingVariant ?: MariashGameAction.DoublingVariants.PASS,
            ),
            pendingActions = emptyList(),
            allowedActions = emptyList(),
            awaiting = null,
        )
    }

    private fun splitTracksByChoice(
        openTracks: Set<MariashTrumpCommitmentTrack>,
        variant: MariashGameAction.TrumpGameCommitmentChoiceVariants,
    ): Pair<Set<MariashTrumpCommitmentTrack>, Set<MariashTrumpCommitmentTrack>> {
        val hasMain = MariashTrumpCommitmentTrack.MAIN in openTracks
        val hasSeven = MariashTrumpCommitmentTrack.SEVEN in openTracks
        val doubled = when (variant) {
            MariashGameAction.TrumpGameCommitmentChoiceVariants.PASS_ALL -> emptySet()
            MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_MAIN -> setOfNotNull(if (hasMain) MariashTrumpCommitmentTrack.MAIN else null)
            MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_SEVEN -> setOfNotNull(if (hasSeven) MariashTrumpCommitmentTrack.SEVEN else null)
            MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_BOTH -> openTracks
            MariashGameAction.TrumpGameCommitmentChoiceVariants.PASS_MAIN_DOUBLE_SEVEN -> setOfNotNull(if (hasSeven) MariashTrumpCommitmentTrack.SEVEN else null)
            MariashGameAction.TrumpGameCommitmentChoiceVariants.PASS_SEVEN_DOUBLE_MAIN -> setOfNotNull(if (hasMain) MariashTrumpCommitmentTrack.MAIN else null)
        }
        return doubled to (openTracks - doubled)
    }

    private fun availableVariants(
        openTracks: Set<MariashTrumpCommitmentTrack>,
        playState: MariashPlayState,
    ): List<MariashGameAction.TrumpGameCommitmentChoiceVariants> {
        val canDoubleMain = MariashTrumpCommitmentTrack.MAIN in openTracks && nextDoublingVariant(currentDoublingForTrack(playState, MariashTrumpCommitmentTrack.MAIN)) != null
        val canDoubleSeven = MariashTrumpCommitmentTrack.SEVEN in openTracks && nextDoublingVariant(currentDoublingForTrack(playState, MariashTrumpCommitmentTrack.SEVEN)) != null

        val variants = mutableListOf(MariashGameAction.TrumpGameCommitmentChoiceVariants.PASS_ALL)
        if (canDoubleMain) variants += MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_MAIN
        if (canDoubleSeven) variants += MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_SEVEN
        if (canDoubleMain && canDoubleSeven) {
            variants += MariashGameAction.TrumpGameCommitmentChoiceVariants.DOUBLE_BOTH
            variants += MariashGameAction.TrumpGameCommitmentChoiceVariants.PASS_MAIN_DOUBLE_SEVEN
            variants += MariashGameAction.TrumpGameCommitmentChoiceVariants.PASS_SEVEN_DOUBLE_MAIN
        }
        return variants
    }

    private fun nextDefenseAfter(state: GameState, currentId: cz.lbenda.games.engine.model.PlayerInstanceId): MariashPlayer? {
        val next = state.players.nextPlayer(currentId) as MariashPlayer
        return when (next.playerRole) {
            PlayerRole.DEFENSE -> next
            else -> {
                val next2 = state.players.nextPlayer(next.id) as MariashPlayer
                if (next2.playerRole == PlayerRole.DEFENSE) next2 else null
            }
        }
    }

    private fun currentDoublingForTrack(playState: MariashPlayState, track: MariashTrumpCommitmentTrack): MariashGameAction.DoublingVariants? =
        when (track) {
            MariashTrumpCommitmentTrack.MAIN -> playState.doublingVariant
            MariashTrumpCommitmentTrack.SEVEN -> playState.trumpSevenDoublingVariant
        }

    private fun nextDoublingVariant(current: MariashGameAction.DoublingVariants?): MariashGameAction.DoublingVariants? {
        return when (current) {
            null, MariashGameAction.DoublingVariants.PASS -> MariashGameAction.DoublingVariants.DOUBLE
            else -> {
                val entries = MariashGameAction.DoublingVariants.entries
                val nextIdx = entries.indexOf(current) + 1
                if (nextIdx < entries.size) entries[nextIdx] else null
            }
        }
    }
}
