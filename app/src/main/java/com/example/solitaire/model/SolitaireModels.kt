package com.example.solitaire.model

enum class Suit(
    val isRed: Boolean,
    val symbol: String,
    val displayName: String,
) {
    SPADES(isRed = false, symbol = "♠", displayName = "Spades"),
    HEARTS(isRed = true, symbol = "♥", displayName = "Hearts"),
    CLUBS(isRed = false, symbol = "♣", displayName = "Clubs"),
    DIAMONDS(isRed = true, symbol = "♦", displayName = "Diamonds"),
}

enum class Rank(
    val value: Int,
    val shortLabel: String,
    val displayName: String,
) {
    ACE(1, "A", "Ace"),
    TWO(2, "2", "Two"),
    THREE(3, "3", "Three"),
    FOUR(4, "4", "Four"),
    FIVE(5, "5", "Five"),
    SIX(6, "6", "Six"),
    SEVEN(7, "7", "Seven"),
    EIGHT(8, "8", "Eight"),
    NINE(9, "9", "Nine"),
    TEN(10, "10", "Ten"),
    JACK(11, "J", "Jack"),
    QUEEN(12, "Q", "Queen"),
    KING(13, "K", "King");

    companion object {
        fun fromValue(value: Int): Rank = entries[value - 1]
    }
}

data class Card(
    val suit: Suit,
    val rank: Rank,
    val faceUp: Boolean = false,
) {
    val id: Int get() = suit.ordinal * 13 + (rank.value - 1)
    val isRed: Boolean get() = suit.isRed
    val contentDescription: String
        get() = if (faceUp) "${rank.displayName} of ${suit.displayName}" else "Face-down playing card"

    companion object {
        fun fromId(id: Int, faceUp: Boolean = false): Card =
            Card(
                suit = Suit.entries[id / 13],
                rank = Rank.fromValue((id % 13) + 1),
                faceUp = faceUp,
            )
    }
}

enum class DrawMode(val count: Int, val label: String) {
    DRAW_ONE(1, "Draw 1"),
    DRAW_THREE(3, "Draw 3"),
}

enum class DealSolvability {
    ANALYZING,
    WINNABLE,
    UNWINNABLE,
}

enum class BoardSolvability {
    ANALYZING,
    STILL_WINNABLE,
    DEAD_END,
}

sealed class PileLocation {
    data object Stock : PileLocation()
    data object Waste : PileLocation()
    data class Foundation(val index: Int) : PileLocation()
    data class Tableau(val col: Int) : PileLocation()
}

data class CardSelection(
    val location: PileLocation,
    val cardIndex: Int,
)

sealed class SolitaireMove {
    data object DrawOrRecycleStock : SolitaireMove()
    data class WasteToFoundation(val foundationIndex: Int) : SolitaireMove()
    data class WasteToTableau(val toCol: Int) : SolitaireMove()
    data class TableauToFoundation(val fromCol: Int, val foundationIndex: Int) : SolitaireMove()
    data class TableauToTableau(val fromCol: Int, val startCardIndex: Int, val toCol: Int) : SolitaireMove()
    data class FoundationToTableau(val foundationIndex: Int, val toCol: Int) : SolitaireMove()
}

data class SolitaireBoard(
    val stock: List<Card>,
    val waste: List<Card>,
    val foundations: List<List<Card>>,
    val tableau: List<List<Card>>,
    val drawMode: DrawMode,
    val score: Int = 0,
    val moves: Int = 0,
    val recyclesSinceProgress: Int = 0,
) {
    val isWon: Boolean
        get() = foundations.sumOf { it.size } == 52

    val canAutoComplete: Boolean
        get() = !isWon &&
            stock.isEmpty() &&
            waste.isEmpty() &&
            tableau.all { col -> col.all { it.faceUp } }
}

data class GameStats(
    val gamesPlayed: Int = 0,
    val gamesWon: Int = 0,
    val bestScore: Int = 0,
    val bestTimeSeconds: Int? = null,
)
