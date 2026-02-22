package cz.lbenda.games.marias.engine.rules.setup

import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.FrenchPlayCardDecks
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.model.MariashPlayState
import kotlin.random.Random

class CreateDeckRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.NotStarted)
    override fun canApply(state: GameState): Boolean = state.cards.isEmpty() && state.zones.isNotEmpty()
    override fun apply(state: GameState): GameState {
        val playState = state.customState as? MariashPlayState ?: MariashPlayState()
        val cardTypes = FrenchPlayCardDecks.cardTypes(from = 7);
        val shuffled = cardTypes.shuffled(Random(state.gameSeed))
        val pile = shuffled.mapIndexed { index, it -> it.createFromCardType(playState.deckZone, index + 1) }
        return state.copy(cards = pile);
    }
}
