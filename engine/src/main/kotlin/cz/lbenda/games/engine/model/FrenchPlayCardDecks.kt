package cz.lbenda.games.engine.model

/**
 * French player card
 */
object FrenchPlayCardDecks {
    val id = DeckTypeId("FRENCH");

    object Ranks
    {
        val ONE = RankId("1");
        val TWO = RankId("2");
        val THREE = RankId("3");
        val FOUR = RankId("4");
        val FIvE = RankId("5");
        val SIX = RankId("6");
        val SEVEN = RankId("7");
        val EIGHT = RankId("8")
        val NINE = RankId("9");
        val TEN = RankId("10");
        val JACK = RankId("J");
        val QUEEN = RankId("Q");
        val KING = RankId("K");
        val ACE = RankId("A");
        val JOKER = RankId("JOKER");
        val standard = listOf(TWO, THREE, FOUR, FIvE, SIX, SEVEN, EIGHT, NINE, TEN, JACK, QUEEN, KING, ACE);
        val sixPlus36 = listOf(SIX, SEVEN, EIGHT, NINE, TEN, JACK, QUEEN, KING, ACE);
        val sevenPlus32 = listOf(SEVEN, EIGHT, NINE, TEN, JACK, QUEEN, KING, ACE);
    }

    object Suits
    {
        val SPADES = SuitId("spades");
        val CLUBS = SuitId("clubs");
        val DIAMONDS = SuitId("diamonds");
        val HEARTS = SuitId("hearts");
        val NO_SUIT = SuitId("blank");
        val standard = listOf(SPADES, CLUBS, DIAMONDS, HEARTS)
        val values = mapOf(
            SPADES to "♠",
            CLUBS to "♣",
            DIAMONDS to "♦",
            HEARTS to "♥",
            NO_SUIT to "",
        )
    }

    object BackSuits
    {
        val RED = BackSuitId("RED");
        val BLUE = BackSuitId("BLUE");
        val symbols = mapOf(
            RED to "R",
            BLUE to "B"
        )
        val values = listOf(RED, BLUE)
    }

    fun cardTypes(
        includeJokers: Int = 0,
        singleBackSuit: Boolean = true,
        from: Int = 1,
    ): List<CardType> {
        val ranks = if (from == 6) Ranks.sixPlus36 else if (from == 7) Ranks.sevenPlus32 else Ranks.standard
        val result = mutableListOf<CardType>()
        val backSuits = if (singleBackSuit) listOf(BackSuits.RED) else BackSuits.values
        for (backSuitId in backSuits) {
            for (s in Suits.standard) {
                for (r in ranks) {
                    result.add(CardType(
                        shortName = "${r.value}${Suits.values[s]}" + if (singleBackSuit) "" else BackSuits.symbols[backSuitId],
                        deckType = id,
                        suit = s,
                        rank = r,
                        backSuit = backSuitId))
                }
            }

            for (i in 1..includeJokers) {
                result += CardType(
                    shortName = "${Ranks.JOKER.value}$i" + if (singleBackSuit) "" else BackSuits.symbols[backSuitId],
                    deckType = id,
                    suit = Suits.NO_SUIT,
                    rank = Ranks.JOKER,
                    backSuit = backSuitId)
            }
        }
        return result
    }
}
