package cz.lbenda.games.marias.engine.rules.binding

import cz.lbenda.games.engine.model.AwaitingForPlayer
import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameAction
import cz.lbenda.games.engine.model.GameActionInstanceId
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.model.nextPlayer
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.action.MariashGameActionKinds
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.PlayerRole

/**
 * Fires when a player responds ACCEPT and the next player in order is the chooser —
 * all non-chooser players have accepted, so binding is complete.
 *
 * Assigns roles:
 * - responder → DEFENSE
 * - player before responder → DEFENSE
 * - player before-before responder → DECLARER
 *
 * For TRUMP_GAME asks DECLARER to choose declaration (nothing / 100 / 7 / 100+7),
 * then the trump card is revealed by [TrumpGameDeclarationRule].
 * otherwise generates a Doubling action for the player next to DECLARER.
 */
class BindingResponseAcceptFinalRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.Binding)

    override fun canApply(state: GameState): Boolean {
        val action = pendingAccept(state) ?: return false
        return isNextPlayerChooser(state, action)
    }

    override fun apply(state: GameState): GameState {
        val action = pendingAccept(state)!!
        val size = state.players.size
        val responderIdx = state.players.indexOfFirst { it.id == action.playerId }

        val defenseIdx1 = responderIdx
        val defenseIdx2 = (responderIdx - 1 + size) % size
        val declarerIdx = (responderIdx - 2 + size) % size

        val updatedPlayers = state.players.mapIndexed { idx, player ->
            player as MariashPlayer
            when (idx) {
                defenseIdx1, defenseIdx2 -> player.copy(playerRole = PlayerRole.DEFENSE)
                declarerIdx -> player.copy(playerRole = PlayerRole.DECLARER)
                else -> player
            }
        }

        var playState = state.customState as? MariashPlayState ?: MariashPlayState()
        val trumpZone = playState.trumpZone
        playState = if (playState.bindingVariant == MariashGameAction.BindingVariants.TRUMP_GAME) {
            val trumpCards = state.cardsInZone(trumpZone)
            playState.copy(trumpSuit = if (trumpCards.isNotEmpty()) trumpCards[0].suitId else null)
        } else {
            playState.copy(trumpSuit = null)
        }

        val declarer = updatedPlayers[declarerIdx] as MariashPlayer
        val nextAfterDeclarer = updatedPlayers[(declarerIdx + 1) % size]

        val (allowedActions, awaiting) =
            if (playState.bindingVariant == MariashGameAction.BindingVariants.TRUMP_GAME) {
                val declarationAction = MariashGameAction.TrumpGameDeclaration(
                    id = GameActionInstanceId("trump-game-declaration"),
                    playerId = declarer.id,
                    variant = null,
                    availableVariants = MariashGameAction.TrumpGameDeclarationVariants.entries
                )
                listOf<GameAction>(declarationAction) to AwaitingForPlayer(declarer.id, MariashGameActionKinds.TrumpGameDeclaration)
            } else {
                val doublingAction = MariashGameAction.Doubling(
                    id = GameActionInstanceId("doubling"),
                    playerId = nextAfterDeclarer.id,
                    variant = null,
                    availableVariants = listOf(
                        MariashGameAction.DoublingVariants.PASS,
                        MariashGameAction.DoublingVariants.DOUBLE,
                    ),
                )
                listOf<GameAction>(doublingAction) to AwaitingForPlayer(nextAfterDeclarer.id, MariashGameActionKinds.Doubling)
            }

        return state.copy(
            players = updatedPlayers,
            cards = state.cards,
            pendingActions = emptyList(),
            allowedActions = allowedActions,
            customState = playState,
            awaiting = awaiting,
        )
    }
}

private fun pendingAccept(state: GameState): MariashGameAction.BindingResponse? =
    state.pendingActions
        .filterIsInstance<MariashGameAction.BindingResponse>()
        .firstOrNull { it.variant == MariashGameAction.BindingResponseVariants.ACCEPT }

private fun isNextPlayerChooser(state: GameState, action: MariashGameAction.BindingResponse): Boolean {
    val next = state.players.nextPlayer(action.playerId) as MariashPlayer
    return next.playerRole == PlayerRole.CHOOSER
}
