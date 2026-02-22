package cz.lbenda.games.engine.model

/**
 * Marker interface for game-specific play state stored inside [GameState].
 * Rules and reducers cast this to the concrete type they expect.
 */
interface GameCustomState {
    /**
     * Get parameter value by name. Default: null.
     */
    fun getParam(name: String): Any? = null

    /**
     * Get all parameters of custom state. Default: empty map.
     */
    fun allParams(): Map<String, Any?> = emptyMap()

    /**
     * Get all public parameters of custom state. Default: empty map.
     */
    fun getPublicParams(): Map<String, Any?> = allParams()
}

/**
 * Representation of the current state of the game. It contains all information about players, zones, cards and pending/allowed actions in game.
 * It's used by the client to render the game and by ruleset to determine which actions are allowed in game.
 * @param id Unique identifier of the game instance
 * @param ruleSetId Identifiers of rule sets
 * @param players list of players in the game
 * @param zones list of zones in the game
 * @param cards list of cards in game
 * @param phase status of game flow
 * @param awaiting information about what is waitin for in game
 * @param gameSeed seed for shuffle deck
 * @param customState game-specific state set by rules (e.g. binding variant, trick count)
 * @param pendingActions list of actions which are pending in the game. These actions are not yet applied to game state, but are expected to be applied in near future. These actions can be used by the client to render pending actions in game (e.g. animation of card move) and by ruleset to determine which actions are allowed in game (e.g. if there is pending action of move card to zone, then player cannot move card to this zone until pending action is applied).
 * @param allowedActions list of actions which are allowed in the game. These actions are determined by ruleset based
 */
data class GameState(
    val id : GameInstanceId,
    val ruleSetId: RuleSetId,
    val config: GameConfig = CommonGameConfig(),
    val players: List<Player> = emptyList(),
    val zones: List<ZoneDef> = emptyList(),
    val cards: List<PlayCard> = emptyList(),
    val phase: GamePhase = CommonGamePhase.WaitForPlayerToJoin,
    val awaiting: AwaitingAction? = null,
    val gameSeed: Long = System.currentTimeMillis(),
    val customState: GameCustomState? = null,
    val pendingActions: List<GameAction> = emptyList(),
    val allowedActions: List<GameAction> = emptyList(),
    val version: Long = 0,
)
{
    fun findZone(zonePath: ZonePath) : ZoneDef?
    {
        return zones.find { it.path == zonePath }
    }

    fun cardsInZone(zonePath: ZonePath) : List<PlayCard>
    {
        return cards.filter { it.zone == zonePath }
    }

    fun findCard(cardId: CardInstanceId) : PlayCard?
    {
        return cards.firstOrNull { it.id == cardId }
    }

    /**
     * Get all public parameters of custom state.
     */
    fun getPublicParams(): Map<String, Any?> = customState?.getPublicParams() ?: emptyMap()
}

/**
 * Common state for trick games
 */
data class CommonTrickState(
    val currentPlayer: PlayerInstanceId,
    val trickIndex: Int,
    val tricksWon: Map<PlayerInstanceId, Int> = emptyMap(),
)

/**
 * Representation of a player in a game
 */
interface Player {
    /** Unique identifier for the player instance in the game */
    val id: PlayerInstanceId;
}

/**
 * Basic implementation of player
 */
data class BasicPlayer(
    override val id : PlayerInstanceId,
) : Player

/**
 * Returns the player that follows [currentId] in the cyclic player order.
 * If [currentId] is not found, returns the first player.
 */
fun List<Player>.nextPlayer(currentId: PlayerInstanceId): Player {
    val idx = indexOfFirst { it.id == currentId }
    return this[(idx + 1) % size]
}

/**
 * Representation of game settings which are defined by ruleset and can be used by client to render game settings in UI and by ruleset to determine which actions are allowed in game (e.g. if max players is 4, then player cannot join game if there are already 4 players in game).
 * @param maxPlayers maximum number of players allowed in the game
 * @param minPlayers minimum number of players required to start the game
 * @param allowSpectators whether spectators are allowed in the game
 */
data class GameSettings(
    val maxPlayers: Int,
    val minPlayers: Int,
    val allowSpectators: Boolean,
)

/**
 * Result of action validation
 */
data class ValidationResult(
    val isValid: Boolean,
    val code: String? = null,
    val message: String? = null,
    val parameters: Map<String, Any> = emptyMap(),
) {
    companion object {
        val OK = ValidationResult(true)
        fun error(code: String, message: String? = null, parameters: Map<String, Any> = emptyMap()) =
            ValidationResult(false, code, message, parameters)
    }
}

/**
 * Representation of actions in the game
 */
interface GameAction {
    /** Identifier of action */
    val id: GameActionInstanceId;
    /** Each game can define different kinds of actions */
    val kind: GameActionKind;
    /** Player which can execute the action */
    val playerId : PlayerInstanceId?;

    /** Optional parameter injection for actions. Default: no-op. */
    fun setParam(name: String, value: Any?): GameAction = this

    /**
     * Get parameter value by name. Default: null.
     */
    fun getParam(name: String): Any? = null

    /**
     * Get all parameters of action. Default: empty map.
     */
    fun allParams(): Map<String, Any?> = emptyMap()

    /**
     * Validate action itself.
     */
    fun validate(): ValidationResult = ValidationResult.OK

    /**
     * Inform client what to do in action
     */
    val interaction: ActionInteraction
}

/**
 * Inform client what to do in action
 */
enum class ActionInteraction {
    /** The action is executed without any further user interaction */
    ExecuteOnly,
    /** The action need to choose one or more cards */
    ChooseCards,
    /** The action need to choose one variant */
    ChooseVariant,
    /** Specific interaction which is not covered by common types and need specific UI implementation */
    GameSpecific,
}

/**
 * Action for which is awaiting
 */
sealed interface AwaitingAction {
    /**
     * Game action kind which is awaiting
     */
    val prompt: GameActionKind
}

/**
 * Representation of a player awaiting action in the game
 * @param prompt kind of action which the player should play
 */
data class AwaitingNoPlayer(
    override val prompt: GameActionKind,
) : AwaitingAction

/**
 * Representation of a player awaiting action in the game
 * @param playerId player which is waiting for action
 * @param prompt kind of action which the player should play
 * @param details some detail information
 */
data class AwaitingForPlayer(
    val playerId: PlayerInstanceId,
    override val prompt: GameActionKind,
    val details: String? = null,
) : AwaitingAction

/**
 * Represents the status of a game's flow. The flow status indicates the current state or action required within the game's progression.
 *
 * This interface serves as a sealed hierarchy, allowing for specific implementations of flow states to represent various scenarios
 * in the game, such as a player awaiting an action or other game-specific flow statuses.
 */
sealed interface GamePhase

object CommonGamePhase {
    /**
     * Binding in game
     */
    data object Binding : GamePhase

    /**
     * Payment settlement for the selected binding/game contract.
     */
    data object BindingPayment : GamePhase

    /**
     * The game was finished
     */
    data object Dealing : GamePhase

    /**
     * The game was finished
     */
    data object Finished : GamePhase

    /**
     * Trick play is complete; scoring can be resolved.
     */
    data object Scoring : GamePhase

    /**
     * Gme do not start yet
     */
    data object PlayTricks : GamePhase

    /**
     * Prepare turn
     */
    data object PrepareTurn : GamePhase

    /**
     * Gme do not start yet
     */
    data object NotStarted : GamePhase

    /**
     * Waiting for player to join the game
     */
    data object WaitForPlayerToJoin : GamePhase
}

/**
 * Kind of action
 */
@JvmInline value class GameActionKind(val value: String)

/**
 * Representation of a game action instance in a game
 */
@JvmInline value class GameActionInstanceId(val value: String)

/**
 * Representation of a game instance in a game
 */
@JvmInline value class GameInstanceId(val value: String)

/**
 * Representation of a player instance in a game
 */
@JvmInline value class PlayerInstanceId(val value: String)

/**
 * Identification of ruleset used for game
 */
@JvmInline value class RuleSetId(val value: String)
