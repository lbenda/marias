package cz.lbenda.games.marias.engine.rules.setup

import cz.lbenda.games.engine.model.CommonGamePhase
import cz.lbenda.games.engine.model.ContainerKind
import cz.lbenda.games.engine.model.GameState
import cz.lbenda.games.engine.model.ZoneDef
import cz.lbenda.games.engine.rules.Rule
import cz.lbenda.games.engine.rules.Trigger
import cz.lbenda.games.marias.engine.model.MariashPlayState
import cz.lbenda.games.marias.engine.model.MariashPlayer

class CreateZonesRule : Rule<GameState> {
    override val trigger: Trigger = Trigger.Phase(CommonGamePhase.NotStarted)
    override fun canApply(state: GameState): Boolean = state.zones.isEmpty()
    override fun apply(state: GameState): GameState {
        val playState = MariashPlayState()
        val zones = mutableListOf<ZoneDef>(
            ZoneDef(playState.deckZone, ContainerKind.STACK, playState.tableZone, 32, null),
            ZoneDef(playState.trumpZone, ContainerKind.LIST, playState.tableZone, 1, null),
            ZoneDef(playState.tableZone, ContainerKind.LIST, null, 3, null),
            ZoneDef(playState.talonZone, ContainerKind.LIST, playState.tableZone, 2, null),
        )
        for (player in state.players) {
            zones += ZoneDef((player as MariashPlayer).handZone, ContainerKind.LIST, (player as MariashPlayer).path, 12, null)
            zones += ZoneDef((player as MariashPlayer).trickPileZone, ContainerKind.LIST, (player as MariashPlayer).path, 30, null)
            zones += ZoneDef((player as MariashPlayer).marriageZone, ContainerKind.LIST, playState.tableZone, 1, null)
        }
        return state.copy(zones = zones)
    }
}
