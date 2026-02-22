package cz.lbenda.games.engine.model

interface GameConfig {
    val minPlayers: Int
    val maxPlayers: Int
    val deckSize: Int
}

data class CommonGameConfig(
    override val minPlayers: Int = 0,
    override val maxPlayers: Int = 0,
    override val deckSize: Int = 0,
) : GameConfig
