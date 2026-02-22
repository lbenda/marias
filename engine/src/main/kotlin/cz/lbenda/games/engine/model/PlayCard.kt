package cz.lbenda.games.engine.model

/**
 * Represents game card. The card has multiple properties which define not only value but also physical position in game
 * Part of the Universal Card Model.
 * @param id identifier of card in a model, it should be unique for each card instance in the game, it allows us to track the same card as it moves between zones and changes state during gameplay
 * @param deckTypeId type of deck from which cards comes from. This allows us to support games with multiple decks or different types of cards (e.g., standard playing cards, tarot cards, custom game cards) and to apply specific rules based on the deck type.
 * @param suitId the suit of card like "hearts", "clubs", "diamonds", "spades"
 * @param backSuitId the back suit of a card like "blue", "red" in some game it's no difference between back suits, in some games it can be important information for players
 * @param rankId the rank of card like "2", "3", ..., "10",
 * @param zone the place (e.g., "hand", "talon", "table", "discard")
 * @param index for LIST/STACK/QUEUE, null u SLOTS/BAG
 * @param slot for SLOTS (např. "slot2"), elsewhere null
 * @param cardExposure the visibility of card for players (e.g., "nobody", "everyone", "only player1, player2")
 * @param extensions additional properties of card which are not defined in the standard model, this allows us to support custom game rules and mechanics without changing the core model. For example, a card might have an "isJoker" extension that indicates whether it is a joker card, or a "color" extension that specifies the color of the card for games that use colored cards.
 */
data class PlayCard(
    val id: CardInstanceId,
    val deckTypeId: DeckTypeId,
    val suitId: SuitId,
    val backSuitId: BackSuitId,
    val rankId: RankId,
    val zone: ZonePath,
    val index: Int = 0,
    val slot: ZonePath? = null,
    val cardExposure: CardExposure = CardExposure.FaceDown,
    val extensions: CardExtensions = CardExtensions()
)

/**
 * Describe the exposure state of a card in the game. This determines how the card is presented to players during gameplay.
 * - FaceDown: The card is face down, and its properties (suit, rank, etc.) are hidden from all players.
 * - FaceUp: The card is face up, and its properties are visible to all players.
 * - RevealedTo: The card is revealed to specific players (identified by their player IDs), allowing only those players to see the card's properties while keeping it hidden from others.
 */
sealed interface CardExposure {
    data object FaceDown : CardExposure
    data object FaceUp : CardExposure
    data class RevealedTo(val playerIds: Set<PlayerInstanceId>) : CardExposure
}

/**
 * Defines the type of container for cards in a zone. This affects how cards are added, removed, and accessed.
 * - STACK: Last-In-First-Out (LIFO) behavior, like a stack of cards. New cards are added on top, and only the top card can be removed.
 * - QUEUE: First-In-First-Out (FIFO) behavior, like a queue. New cards are added at the end, and only the front card can be removed.
 * - LIST: Ordered collection where cards can be added or removed at any position. The index property of PlayCard is used to determine the position of each card in the list.
 * - SLOTS: A fixed number of named slots (e.g., "slot1", "slot2"). Each slot can hold at most one card. The slot property of PlayCard is used to determine which slot a card occupies.
 * - BAG: An unordered collection where the order of cards does not matter. Cards can be added or removed without any positional constraints. The index and slot properties of PlayCard are ignored for this container type.
 */
enum class ContainerKind { STACK, QUEUE, LIST, SLOTS, BAG }

/**
 * Represents a zone in the game where cards can be placed. Each zone has a specific path (e.g., "player1/hand", "table/zone1"),
 * a container kind that defines how cards are organized within the zone, an optional parent zone for hierarchical organization,
 * and an optional capacity that limits the number of cards that can be placed in the zone.
 */
data class ZoneDef(
    val path: ZonePath,
    val kind: ContainerKind,
    val parent: ZonePath? = null,
    val capacity: Int? = null,
    val slots: List<ZonePath>? = null
)

/**
 * Represents a zone path in game. A zone path is a string that identifies a specific zone in the game, such as
 * "player1/hand" or "table/zone1". It is used to specify where cards are located and how they can be moved during gameplay.
 */
@JvmInline value class ZonePath(val value: String)
{
    fun createSubPath(subPath : String) = ZonePath("$value/$subPath")
}

/**
 * Represents a unique identifier for a specific instance of a card in the game. This allows us to track individual cards as they move between zones and change state during gameplay.
 */
@JvmInline value class CardInstanceId(val value: String)

/**
 * Definition of card deck
 */
@JvmInline value class DeckTypeId(val value: String)

/**
 * Represents the suit of a card, such as "hearts", "clubs", "diamonds", or "spades". This is used to define the properties of a card and how it interacts with game rules.
 */
@JvmInline value class SuitId(val value: String)

/**
 * Represents the back decoration/suit of a card. This can be used to differentiate between different decks or to
 * provide a visual design for the back of the card. It can affect gameplay. Some rules may allow players to see the
 * back suit of cards in certain zones (e.g., cards in the talon) while keeping the front properties hidden until revealed.
 *
 * For example, Canasta game has 2 back suits: "red" and "blue". If a player knows the red 7 hearts was already played, and the opponent
 * hasn't any blue card, he can't have any 7 in hearts. This adds an interesting layer of strategy and deduction to the game,
 * as players can infer information about hidden cards based on the back suit and the cards that have already been played.
 */
@JvmInline value class BackSuitId(val value: String)

/**
 * Represents the rank of a card, such as "2", "3", ..., "10", "J", "Q", "K", "A". This is used to define the properties of a card and how it interacts with game rules.
 */
@JvmInline value class RankId(val value: String)

/**
 * A flexible structure for storing additional properties of a card that are not defined in the standard model. This allows us to support custom game rules and mechanics without changing the core model.
 * For example, a card might have an "isJoker" extension that indicates whether it is a joker card, or a "color" extension that specifies the color of the card for games that use colored cards.
 * The extensions are stored as a map where the key is the class type of the extension and the value is the extension data. This allows for type-safe access to extensions while still providing flexibility for different types of extensions.
 */
class CardExtensions(
    val data: MutableMap<Class<*>, Any> = mutableMapOf()
) {
    inline fun <reified T : Any> get(): T? =
        data[T::class.java] as? T

    inline fun <reified T : Any> set(value: T) {
        data[T::class.java] = value
    }

    inline fun <reified T : Any> remove() {
        data.remove(T::class.java)
    }
}

/**
 * Returns a new list in which every card has a 1-based index that is unique within its zone.
 * The relative order of cards within a zone is preserved — only the index values are normalized.
 *
 * Example: a zone containing cards at indices [5, 8, 3] produces indices [1, 2, 3]
 * (sorted by original index, then renumbered).
 */
fun List<PlayCard>.reindexed(): List<PlayCard> =
    groupBy { it.zone }
        .flatMap { (_, zoneCards) ->
            zoneCards.sortedBy { it.index }
                .mapIndexed { i, card -> card.copy(index = i + 1) }
        }

/**
 * Returns a new list where the cards identified by [cardIds] have been moved to [targetZone]
 * and placed at the end of that zone with sequential indices, preserving the order of [cardIds].
 *
 * Only the [zone] and [index] fields of the matching cards are changed; all other properties
 * (exposure, suit, rank, …) remain as they were.
 *
 * Example: targetZone already has cards at indices [1, 2, 3, 4]; moving two cards (in that order)
 * produces indices 5 and 6 for them.
 */
fun List<PlayCard>.moveCardsToZone(targetZone: ZonePath, cardIds: List<CardInstanceId>, cardExposure: CardExposure): List<PlayCard> {
    val movedIdSet = cardIds.toSet()
    // Base index = highest index of cards that are staying in the target zone.
    val baseIndex = filter { it.zone == targetZone && it.id !in movedIdSet }
        .maxOfOrNull { it.index } ?: 0
    // Map each card ID to its new sequential index, in the order supplied by the caller.
    val newIndexById = cardIds.mapIndexed { i, id -> id to (baseIndex + i + 1) }.toMap()
    return map { card ->
        if (card.id in movedIdSet) card.copy(zone = targetZone, index = newIndexById[card.id]!!, cardExposure = cardExposure)
        else card
    }
}

/** Single-card convenience overload of [moveCardsToZone]. */
fun List<PlayCard>.moveCardToZone(targetZone: ZonePath, cardId: CardInstanceId, cardExposure: CardExposure): List<PlayCard> =
    moveCardsToZone(targetZone, listOf(cardId), cardExposure)

/**
 * Card type
 */
data class CardType(
    val shortName: String,
    val deckType: DeckTypeId,
    val suit: SuitId,
    val rank: RankId,
    val backSuit: BackSuitId,
)
{
    fun createFromCardType(zone: ZonePath, index: Int) : PlayCard
    {
        return PlayCard(
            id = CardInstanceId(shortName),
            deckTypeId = deckType,
            suitId = suit,
            backSuitId = backSuit,
            rankId = rank,
            zone = zone,
            index = index,
        )
    }
}
