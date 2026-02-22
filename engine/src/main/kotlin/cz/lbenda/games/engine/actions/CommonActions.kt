package cz.lbenda.games.engine.actions

import cz.lbenda.games.engine.model.ActionInteraction
import cz.lbenda.games.engine.model.BasicPlayer
import cz.lbenda.games.engine.model.CardExposure
import cz.lbenda.games.engine.model.CardInstanceId
import cz.lbenda.games.engine.model.GameAction
import cz.lbenda.games.engine.model.GameActionInstanceId
import cz.lbenda.games.engine.model.GameActionKind
import cz.lbenda.games.engine.model.Player
import cz.lbenda.games.engine.model.PlayerInstanceId
import cz.lbenda.games.engine.model.ValidationResult
import cz.lbenda.games.engine.model.ZonePath

/**
 * Interface for action which is done with a game card
 */
interface CardGameAction
{
    /**
     * Identifier of cards which is object of action.
     */
    val cardIds: List<CardInstanceId>;
}

/**
 * Interface for action which does something with zone
 */
interface AffectZoneGameAction
{
    /**
     * Identifier of the zone which is affected with action
     */
    val zone: ZonePath;
}

/**
 * Interface for action which does something with zone
 */
interface MovesToZoneGameAction
{
    /**
     * Identifier of zone to which is card moved with action
     */
    val toZone: ZonePath;
}

/**
 * Game action with multiple variants
 */
interface VariantsGameAction<V>
{
    /**
     * Identifier of zone to which is card moved with action
     */
    val variant: V;
}


/**
 * Definition of common game actions
 */
object CommonGameAction {
    /**
     * Representation of a move card in the game
     * @param id Unique identifier for the card instance
     * @param cardIds identifier of cards which is moved in the game
     * @param toZone the zone to which is card move
     * @param toIndex if card is move to index in zone
     * @param toSlot slot to which is card moved
     * @param exposure exposure of card after move
     */
    data class AtomicMoveCard(
        override val id: GameActionInstanceId,
        override val kind: GameActionKind = CommonGameActionKinds.MoveCard,
        override val playerId : PlayerInstanceId,
        override val cardIds: List<CardInstanceId>,
        override val toZone: ZonePath,
        val toIndex: Int? = null,
        val toSlot: ZonePath? = null,
        val exposure: CardExposure? = null,
        val availableCardIds: List<CardInstanceId> = emptyList(),
        val minCount: Int = 1,
        val maxCount: Int = 1,
    ) : GameAction, CardGameAction, MovesToZoneGameAction {
        override val interaction: ActionInteraction = ActionInteraction.ChooseCards
        override fun setParam(name: String, value: Any?): GameAction {
            if (name == "cardIds") {
                return when (value) {
                    is Iterable<*> -> copy(cardIds = value.map { CardInstanceId(it.toString()) })
                    null -> copy(cardIds = emptyList())
                    else -> copy(cardIds = listOf(CardInstanceId(value.toString())))
                }
            }

            val regex = Regex("""cardIds(?:\[(\d+)]|\.(\d+))""")
            val match = regex.matchEntire(name)
            if (match != null) {
                val index = (match.groupValues[1].ifEmpty { match.groupValues[2] }).toInt()
                val cardId = value?.let { CardInstanceId(it.toString()) } ?: return this
                val newCardIds = cardIds.toMutableList()
                while (newCardIds.size <= index) {
                    newCardIds.add(CardInstanceId(""))
                }
                newCardIds[index] = cardId
                return copy(cardIds = newCardIds)
            }
            return this
        }

        override fun getParam(name: String): Any? {
            val regex = Regex("""cardIds(?:\[(\d+)]|\.(\d+))""")
            val match = regex.matchEntire(name)
            if (match != null) {
                val index = (match.groupValues[1].ifEmpty { match.groupValues[2] }).toInt()
                return if (index < cardIds.size) cardIds[index].value else null
            }
            val availableRegex = Regex("""availableCardIds(?:\[(\d+)]|\.(\d+))""")
            val availableMatch = availableRegex.matchEntire(name)
            if (availableMatch != null) {
                val index = (availableMatch.groupValues[1].ifEmpty { availableMatch.groupValues[2] }).toInt()
                return if (index < availableCardIds.size) availableCardIds[index].value else null
            }
            return when (name) {
                "cardIds" -> cardIds.map { it.value }
                "availableCardIds" -> availableCardIds.map { it.value }
                "minCount" -> minCount
                "maxCount" -> maxCount
                "toZone" -> toZone.value
                else -> null
            }
        }

        override fun allParams(): Map<String, Any?> {
            return mapOf(
                "minCount" to minCount,
                "maxCount" to maxCount,
                "toZone" to toZone.value,
                "cardIds" to cardIds.map { it.value },
                "availableCardIds" to availableCardIds.map { it.value }
            )
        }

        override fun validate(): ValidationResult {
            if (cardIds.size < minCount) {
                return ValidationResult.error("tooFewCards", "Too few cards selected", mapOf("count" to cardIds.size, "min" to minCount))
            }
            if (cardIds.size > maxCount) {
                return ValidationResult.error("tooManyCards", "Too many cards selected", mapOf("count" to cardIds.size, "max" to maxCount))
            }
            if (cardIds.distinct().size != cardIds.size) {
                return ValidationResult.error("duplicateCards", "Some cards are selected multiple times")
            }
            if (availableCardIds.isNotEmpty() && !availableCardIds.containsAll(cardIds)) {
                return ValidationResult.error("invalidCards", "Some selected cards are not available")
            }
            return ValidationResult.OK
        }
    }

    /**
     * Representation deal of cards in game. It's multiple atomic move action evenly to all zoness defined by game rule
     */
    data class DealCadsEvenly(
        override val id: GameActionInstanceId,
        override val kind: GameActionKind = CommonGameActionKinds.MoveCard,
        override val playerId : PlayerInstanceId,
        override val cardIds: List<CardInstanceId>,
    ) : GameAction, CardGameAction {
        override val interaction: ActionInteraction = ActionInteraction.ExecuteOnly
        override fun getParam(name: String): Any? {
            return when (name) {
                "cardIds" -> cardIds.map { it.value }
                else -> null
            }
        }

        override fun allParams(): Map<String, Any?> {
            return mapOf("cardIds" to cardIds.map { it.value })
        }
    }

    /**
     * Representation of joining player to game
     */
    data class JoinPlayer(
        override val id: GameActionInstanceId,
        override val kind: GameActionKind = CommonGameActionKinds.JoinToGame,
        override val playerId : PlayerInstanceId? = null,
        val player: Player? = null,
    ) : GameAction {
        override val interaction: ActionInteraction = ActionInteraction.ExecuteOnly
        override fun setParam(name: String, value: Any?): GameAction {
            return when (name) {
                "playerId" -> {
                    val id = value?.let { PlayerInstanceId(it.toString()) } ?: return this
                    copy(playerId = id, player = BasicPlayer(id))
                }
                else -> this
            }
        }

        override fun getParam(name: String): Any? {
            return when (name) {
                "playerId" -> playerId?.value
                else -> null
            }
        }

        override fun allParams(): Map<String, Any?> {
            return mapOf("playerId" to playerId?.value)
        }
    }

    /**
     * Only change exposure of card without a move
     * @param cardIds identifier of cards which is moved in the game
     * @param exposure exposure of card after move
     */
    data class SetExposure(
        override val id: GameActionInstanceId,
        override val kind: GameActionKind = CommonGameActionKinds.MoveCard,
        override val playerId : PlayerInstanceId,
        override val cardIds: List<CardInstanceId>,
        val exposure: CardExposure,
    ) : GameAction, CardGameAction {
        override val interaction: ActionInteraction = ActionInteraction.ExecuteOnly
        override fun getParam(name: String): Any? {
            return when (name) {
                "cardIds" -> cardIds.map { it.value }
                "exposure" -> exposure.toString()
                else -> null
            }
        }

        override fun allParams(): Map<String, Any?> {
            return mapOf(
                "cardIds" to cardIds.map { it.value },
                "exposure" to exposure.toString()
            )
        }
    }

    /**
     * Shuffle zone in the game
     * @param zone the zone which is shuffled
     */
    data class ShuffleZone(
        override val id: GameActionInstanceId,
        override val kind: GameActionKind = CommonGameActionKinds.ShuffleDeck,
        override val playerId : PlayerInstanceId,
        override val zone: ZonePath,
    ) : GameAction, AffectZoneGameAction {
        override val interaction: ActionInteraction = ActionInteraction.ExecuteOnly
        override fun getParam(name: String): Any? {
            return when (name) {
                "zone" -> zone.value
                else -> null
            }
        }

        override fun allParams(): Map<String, Any?> {
            return mapOf("zone" to zone.value)
        }
    }
}

object CommonGameActionKinds {
    val CreteDeck = GameActionKind("common:createDeck")
    val DiscardCard = GameActionKind("common:discardCard")
    val DrawCard = GameActionKind("common:drawCard")
    val DealingCard = GameActionKind("common:dealingCard")
    val JoinToGame = GameActionKind("common:joinToGame")
    val MoveCard = GameActionKind("common:moveCard")
    val PlayCard = GameActionKind("common:playCard")
    val ReorderZone = GameActionKind("common:reorderZoe")
    val ShuffleDeck = GameActionKind("common:shuffleDeck")
}
