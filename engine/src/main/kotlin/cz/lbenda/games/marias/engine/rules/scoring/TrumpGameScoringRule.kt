package cz.lbenda.games.marias.engine.rules.scoring

import cz.lbenda.games.engine.model.CardExposure
import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.model.PlayCard
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.action.MariashGameAction
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer
import cz.lbenda.games.marias.engine.model.MariashTrumpGameResult
import cz.lbenda.games.marias.engine.model.PlayerRole

/**
 * Calculates scoring for the TRUMP_GAME variant.
 *
 * Rules implemented:
 * - each A and 10 in a player's trick pile = 10 points
 * - winner of the last trick = +10 points
 * - face-up Q/K in trick pile (marriage marker):
 *   - trump suit = 40 points
 *   - non-trump suit = 20 points
 *
 * Team result:
 * - defense points are summed
 * - defense > declarer => defense win
 * - defense < declarer => declarer win
 * - defense == declarer => split
 */
class TrumpGameScoringRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.Scoring)

    override fun canApply(state: GameState): Boolean {
        val playState = state.customState as? MariashPlayState ?: return false
        if (state.pendingActions.isNotEmpty() || state.allowedActions.isNotEmpty()) return false
        if (playState.bindingVariant != MariashGameAction.BindingVariants.TRUMP_GAME) return false
        if (playState.pointsByPlayer.isNotEmpty() || playState.trumpGameResult != null) return false

        val players = state.players.filterIsInstance<MariashPlayer>()
        return players.count { it.playerRole == PlayerRole.DECLARER } == 1 &&
                players.count { it.playerRole == PlayerRole.DEFENSE } >= 1
    }

    override fun apply(state: GameState): GameState {
        val playState = state.customState as MariashPlayState
        val players = state.players.filterIsInstance<MariashPlayer>()
        val trumpSuit = playState.trumpSuit

        val points = players.associate { player ->
            player.id to calculatePlayerPoints(state.cardsInZone(player.trickPileZone), trumpSuit)
        }.toMutableMap()

        val lastTrickWinnerId = playState.fristCardInTrickPlayer
        if (lastTrickWinnerId != null && points.containsKey(lastTrickWinnerId)) {
            points[lastTrickWinnerId] = points.getValue(lastTrickWinnerId) + 10
        }

        val declarer = players.first { it.playerRole == PlayerRole.DECLARER }
        val defenses = players.filter { it.playerRole == PlayerRole.DEFENSE }

        val declarerTeamPoints = points[declarer.id] ?: 0
        val defenseTeamPoints = defenses.sumOf { points[it.id] ?: 0 }
        val result = when {
            defenseTeamPoints > declarerTeamPoints -> MariashTrumpGameResult.DEFENSE_WIN
            defenseTeamPoints < declarerTeamPoints -> MariashTrumpGameResult.DECLARER_WIN
            else -> MariashTrumpGameResult.SPLIT
        }

        return state.copy(
            customState = playState.copy(
                pointsByPlayer = points.toMap(),
                declarerTeamPoints = declarerTeamPoints,
                defenseTeamPoints = defenseTeamPoints,
                trumpGameResult = result,
            ),
            pendingActions = emptyList(),
            allowedActions = emptyList(),
            awaiting = null,
        )
    }

    private fun calculatePlayerPoints(cards: List<PlayCard>, trumpSuit: cz.lbenda.games.engine.model.SuitId?): Int {
        val aceAndTenPoints = cards.count { it.rankId.value == "A" || it.rankId.value == "10" } * 10
        val marriagePoints = cards
            .filter { it.cardExposure == CardExposure.FaceUp && (it.rankId.value == "Q" || it.rankId.value == "K") }
            .sumOf { if (trumpSuit != null && it.suitId == trumpSuit) 40 else 20 }
        return aceAndTenPoints + marriagePoints
    }
}
