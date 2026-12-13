package com.example.solitaire.engine

import com.example.solitaire.model.Card
import com.example.solitaire.model.DrawMode
import com.example.solitaire.model.PileLocation
import com.example.solitaire.model.Rank
import com.example.solitaire.model.SolitaireBoard
import com.example.solitaire.model.SolitaireMove
import com.example.solitaire.model.Suit
import kotlin.random.Random

object KlondikeEngine {

    fun dealFromSeed(seed: Long, drawMode: DrawMode): SolitaireBoard {
        val deck = buildList {
            for (suit in Suit.entries) {
                for (rank in Rank.entries) {
                    add(Card(suit = suit, rank = rank, faceUp = false))
                }
            }
        }.toMutableList()

        val rng = Random(seed)
        for (i in deck.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = deck[i]
            deck[i] = deck[j]
            deck[j] = tmp
        }

        val tableau = MutableList(7) { mutableListOf<Card>() }
        var idx = 0
        for (col in 0 until 7) {
            for (row in 0..col) {
                val card = deck[idx++]
                tableau[col].add(card.copy(faceUp = row == col))
            }
        }

        val stock = deck.subList(idx, deck.size).map { it.copy(faceUp = false) }

        return SolitaireBoard(
            stock = stock,
            waste = emptyList(),
            foundations = List(4) { emptyList() },
            tableau = tableau.map { it.toList() },
            drawMode = drawMode,
            score = 0,
            moves = 0,
            recyclesSinceProgress = 0,
        )
    }

    fun canPlaceOnFoundation(card: Card, foundationPile: List<Card>): Boolean {
        if (!card.faceUp) return false
        val top = foundationPile.lastOrNull()
        return if (top == null) {
            card.rank == Rank.ACE
        } else {
            top.suit == card.suit && card.rank.value == top.rank.value + 1
        }
    }

    fun canPlaceOnTableau(bottomCard: Card, targetColumn: List<Card>): Boolean {
        if (!bottomCard.faceUp) return false
        val top = targetColumn.lastOrNull()
        return if (top == null) {
            bottomCard.rank == Rank.KING
        } else {
            top.faceUp && top.isRed != bottomCard.isRed && bottomCard.rank.value == top.rank.value - 1
        }
    }

    fun isMoveLegal(board: SolitaireBoard, move: SolitaireMove): Boolean {
        return when (move) {
            SolitaireMove.DrawOrRecycleStock -> board.stock.isNotEmpty() || board.waste.isNotEmpty()
            is SolitaireMove.WasteToFoundation -> {
                val card = board.waste.lastOrNull() ?: return false
                val fIdx = move.foundationIndex
                fIdx in 0..3 && canPlaceOnFoundation(card, board.foundations[fIdx])
            }
            is SolitaireMove.WasteToTableau -> {
                val card = board.waste.lastOrNull() ?: return false
                val col = move.toCol
                col in 0..6 && canPlaceOnTableau(card, board.tableau[col])
            }
            is SolitaireMove.TableauToFoundation -> {
                val col = move.fromCol
                val fIdx = move.foundationIndex
                if (col !in 0..6 || fIdx !in 0..3) return false
                val card = board.tableau[col].lastOrNull() ?: return false
                canPlaceOnFoundation(card, board.foundations[fIdx])
            }
            is SolitaireMove.TableauToTableau -> {
                val fromCol = move.fromCol
                val toCol = move.toCol
                if (fromCol !in 0..6 || toCol !in 0..6 || fromCol == toCol) return false
                val colCards = board.tableau[fromCol]
                if (move.startCardIndex !in colCards.indices) return false
                val leadCard = colCards[move.startCardIndex]
                if (!leadCard.faceUp) return false
                canPlaceOnTableau(leadCard, board.tableau[toCol])
            }
            is SolitaireMove.FoundationToTableau -> {
                val fIdx = move.foundationIndex
                val toCol = move.toCol
                if (fIdx !in 0..3 || toCol !in 0..6) return false
                val card = board.foundations[fIdx].lastOrNull() ?: return false
                canPlaceOnTableau(card, board.tableau[toCol])
            }
        }
    }

    fun applyMove(board: SolitaireBoard, move: SolitaireMove): SolitaireBoard? {
        if (!isMoveLegal(board, move)) return null

        return when (move) {
            SolitaireMove.DrawOrRecycleStock -> {
                if (board.stock.isNotEmpty()) {
                    val drawCount = minOf(board.drawMode.count, board.stock.size)
                    val drawn = board.stock.takeLast(drawCount).reversed().map { it.copy(faceUp = true) }
                    val remainingStock = board.stock.dropLast(drawCount)
                    board.copy(
                        stock = remainingStock,
                        waste = board.waste + drawn,
                        moves = board.moves + 1,
                    )
                } else {
                    val recycled = board.waste.reversed().map { it.copy(faceUp = false) }
                    val penalty = if (board.drawMode == DrawMode.DRAW_ONE) 20 else 0
                    board.copy(
                        stock = recycled,
                        waste = emptyList(),
                        score = (board.score - penalty).coerceAtLeast(0),
                        moves = board.moves + 1,
                        recyclesSinceProgress = board.recyclesSinceProgress + 1,
                    )
                }
            }

            is SolitaireMove.WasteToFoundation -> {
                val card = board.waste.last()
                val newFoundations = board.foundations.toMutableList()
                newFoundations[move.foundationIndex] = newFoundations[move.foundationIndex] + card
                board.copy(
                    waste = board.waste.dropLast(1),
                    foundations = newFoundations,
                    score = board.score + 10,
                    moves = board.moves + 1,
                    recyclesSinceProgress = 0,
                )
            }

            is SolitaireMove.WasteToTableau -> {
                val card = board.waste.last()
                val newTableau = board.tableau.toMutableList()
                newTableau[move.toCol] = newTableau[move.toCol] + card
                board.copy(
                    waste = board.waste.dropLast(1),
                    tableau = newTableau,
                    score = board.score + 5,
                    moves = board.moves + 1,
                    recyclesSinceProgress = 0,
                )
            }

            is SolitaireMove.TableauToFoundation -> {
                val fromCards = board.tableau[move.fromCol]
                val card = fromCards.last()
                val remaining = fromCards.dropLast(1).toMutableList()
                var bonus = 10
                if (remaining.isNotEmpty() && !remaining.last().faceUp) {
                    remaining[remaining.lastIndex] = remaining.last().copy(faceUp = true)
                    bonus += 5
                }
                val newTableau = board.tableau.toMutableList()
                newTableau[move.fromCol] = remaining
                val newFoundations = board.foundations.toMutableList()
                newFoundations[move.foundationIndex] = newFoundations[move.foundationIndex] + card
                board.copy(
                    foundations = newFoundations,
                    tableau = newTableau,
                    score = board.score + bonus,
                    moves = board.moves + 1,
                    recyclesSinceProgress = 0,
                )
            }

            is SolitaireMove.TableauToTableau -> {
                val fromCards = board.tableau[move.fromCol]
                val movingStack = fromCards.subList(move.startCardIndex, fromCards.size)
                val remaining = fromCards.subList(0, move.startCardIndex).toMutableList()
                var bonus = 0
                if (remaining.isNotEmpty() && !remaining.last().faceUp) {
                    remaining[remaining.lastIndex] = remaining.last().copy(faceUp = true)
                    bonus = 5
                }
                val newTableau = board.tableau.toMutableList()
                newTableau[move.fromCol] = remaining
                newTableau[move.toCol] = newTableau[move.toCol] + movingStack
                board.copy(
                    tableau = newTableau,
                    score = board.score + bonus,
                    moves = board.moves + 1,
                    recyclesSinceProgress = if (bonus > 0) 0 else board.recyclesSinceProgress,
                )
            }

            is SolitaireMove.FoundationToTableau -> {
                val fromPile = board.foundations[move.foundationIndex]
                val card = fromPile.last()
                val newFoundations = board.foundations.toMutableList()
                newFoundations[move.foundationIndex] = fromPile.dropLast(1)
                val newTableau = board.tableau.toMutableList()
                newTableau[move.toCol] = newTableau[move.toCol] + card
                board.copy(
                    foundations = newFoundations,
                    tableau = newTableau,
                    score = (board.score - 15).coerceAtLeast(0),
                    moves = board.moves + 1,
                )
            }
        }
    }

    /**
     * Finds the best quick-tap move for a specific card or stack.
     */
    fun findBestMoveForSource(
        board: SolitaireBoard,
        location: PileLocation,
        cardIndex: Int,
    ): SolitaireMove? {
        return when (location) {
            PileLocation.Stock -> SolitaireMove.DrawOrRecycleStock
            PileLocation.Waste -> {
                val card = board.waste.lastOrNull() ?: return null
                // Prefer matching non-empty foundation or first empty foundation
                val fIdx = findTargetFoundationIndex(board, card)
                if (fIdx != null) return SolitaireMove.WasteToFoundation(fIdx)
                for (col in 0 until 7) {
                    if (canPlaceOnTableau(card, board.tableau[col])) {
                        return SolitaireMove.WasteToTableau(col)
                    }
                }
                null
            }
            is PileLocation.Tableau -> {
                val colCards = board.tableau.getOrNull(location.col) ?: return null
                if (cardIndex !in colCards.indices) return null
                val clickedCard = colCards[cardIndex]
                if (!clickedCard.faceUp) return null

                // If top card of column, check foundation first
                if (cardIndex == colCards.lastIndex) {
                    val fIdx = findTargetFoundationIndex(board, clickedCard)
                    if (fIdx != null) {
                        return SolitaireMove.TableauToFoundation(location.col, fIdx)
                    }
                }

                // Otherwise try moving stack to another tableau column
                for (toCol in 0 until 7) {
                    if (toCol != location.col && canPlaceOnTableau(clickedCard, board.tableau[toCol])) {
                        // Avoid pointless King shuffle from empty-bottom column to empty column
                        if (clickedCard.rank == Rank.KING && cardIndex == 0 && board.tableau[toCol].isEmpty()) {
                            continue
                        }
                        return SolitaireMove.TableauToTableau(location.col, cardIndex, toCol)
                    }
                }
                null
            }
            is PileLocation.Foundation -> {
                val card = board.foundations.getOrNull(location.index)?.lastOrNull() ?: return null
                for (toCol in 0 until 7) {
                    if (canPlaceOnTableau(card, board.tableau[toCol])) {
                        return SolitaireMove.FoundationToTableau(location.index, toCol)
                    }
                }
                null
            }
        }
    }

    fun findTargetFoundationIndex(board: SolitaireBoard, card: Card): Int? {
        // First try a foundation that already holds this suit
        for (i in 0 until 4) {
            val pile = board.foundations[i]
            if (pile.isNotEmpty() && canPlaceOnFoundation(card, pile)) return i
        }
        // Otherwise an empty foundation for an Ace
        for (i in 0 until 4) {
            if (board.foundations[i].isEmpty() && canPlaceOnFoundation(card, board.foundations[i])) return i
        }
        return null
    }

    /**
     * Checks whether ANY productive (non-looping) move exists on the board or reachable via stock/waste.
     * Used to detect a genuine dead-end loss where no further progress is possible.
     */
    fun hasAnyProductivePlay(board: SolitaireBoard): Boolean {
        if (board.isWon) return true

        // 1. Check direct waste -> foundation or tableau
        board.waste.lastOrNull()?.let { w ->
            if (findTargetFoundationIndex(board, w) != null) return true
            if (board.tableau.any { canPlaceOnTableau(w, it) }) return true
        }

        // 2. Check tableau -> foundation
        for (col in 0 until 7) {
            val top = board.tableau[col].lastOrNull() ?: continue
            if (findTargetFoundationIndex(board, top) != null) return true
        }

        // 3. Check meaningful tableau -> tableau moves
        for (fromCol in 0 until 7) {
            val colCards = board.tableau[fromCol]
            val firstFaceUp = colCards.indexOfFirst { it.faceUp }
            if (firstFaceUp == -1) continue
            for (idx in firstFaceUp until colCards.size) {
                val lead = colCards[idx]
                // Only consider full face-up root move or splitting when card below can hit foundation
                val exposesHidden = idx > 0 && !colCards[idx - 1].faceUp
                val freesEmpty = idx == 0
                val exposesFoundationCard = idx > firstFaceUp &&
                    findTargetFoundationIndex(board, colCards[idx - 1]) != null
                if (!exposesHidden && !freesEmpty && !exposesFoundationCard) continue

                for (toCol in 0 until 7) {
                    if (toCol == fromCol) continue
                    if (canPlaceOnTableau(lead, board.tableau[toCol])) {
                        // Moving a root King to another empty column achieves nothing
                        if (freesEmpty && lead.rank == Rank.KING && board.tableau[toCol].isEmpty()) {
                            continue
                        }
                        return true
                    }
                }
            }
        }

        // 4. Simulate drawing through entire stock + waste cycle to see if any stock/waste card can play
        if (board.stock.isNotEmpty() || board.waste.isNotEmpty()) {
            val reachableWasteCards = collectAllReachableWasteTops(board)
            for (card in reachableWasteCards) {
                if (findTargetFoundationIndex(board, card) != null) return true
                if (board.tableau.any { canPlaceOnTableau(card, it) }) return true
            }
        }

        return false
    }

    private fun collectAllReachableWasteTops(board: SolitaireBoard): List<Card> {
        val result = mutableListOf<Card>()
        var sim = board
        val seen = HashSet<Pair<List<Int>, List<Int>>>()
        while (true) {
            sim.waste.lastOrNull()?.let { result.add(it) }
            val key = sim.stock.map { it.id } to sim.waste.map { it.id }
            if (!seen.add(key)) break
            sim = applyMove(sim, SolitaireMove.DrawOrRecycleStock) ?: break
        }
        return result
    }

    fun nextAutoCompleteMove(board: SolitaireBoard): SolitaireMove? {
        if (!board.canAutoComplete) return null
        // Pick lowest-rank available top card that can move to foundation
        var bestCol = -1
        var bestFoundation = -1
        var lowestRank = 99
        for (col in 0 until 7) {
            val card = board.tableau[col].lastOrNull() ?: continue
            val fIdx = findTargetFoundationIndex(board, card) ?: continue
            if (card.rank.value < lowestRank) {
                lowestRank = card.rank.value
                bestCol = col
                bestFoundation = fIdx
            }
        }
        return if (bestCol >= 0) {
            SolitaireMove.TableauToFoundation(bestCol, bestFoundation)
        } else {
            null
        }
    }

    fun findHeuristicHint(board: SolitaireBoard): SolitaireMove? {
        // 1. Safe or immediate Ace/Two or foundation move from tableau
        for (col in 0 until 7) {
            val top = board.tableau[col].lastOrNull() ?: continue
            val fIdx = findTargetFoundationIndex(board, top)
            if (fIdx != null && (top.rank.value <= 2 || col == 0 || board.tableau[col].count { !it.faceUp } > 0)) {
                return SolitaireMove.TableauToFoundation(col, fIdx)
            }
        }
        // 2. Tableau move that reveals a face-down card
        for (fromCol in 0 until 7) {
            val cards = board.tableau[fromCol]
            val firstFaceUp = cards.indexOfFirst { it.faceUp }
            if (firstFaceUp > 0) {
                val lead = cards[firstFaceUp]
                for (toCol in 0 until 7) {
                    if (toCol != fromCol && canPlaceOnTableau(lead, board.tableau[toCol])) {
                        return SolitaireMove.TableauToTableau(fromCol, firstFaceUp, toCol)
                    }
                }
            }
        }
        // 3. Any tableau to foundation
        for (col in 0 until 7) {
            val top = board.tableau[col].lastOrNull() ?: continue
            val fIdx = findTargetFoundationIndex(board, top)
            if (fIdx != null) return SolitaireMove.TableauToFoundation(col, fIdx)
        }
        // 4. Waste to foundation
        board.waste.lastOrNull()?.let { w ->
            val fIdx = findTargetFoundationIndex(board, w)
            if (fIdx != null) return SolitaireMove.WasteToFoundation(fIdx)
            for (toCol in 0 until 7) {
                if (canPlaceOnTableau(w, board.tableau[toCol])) {
                    return SolitaireMove.WasteToTableau(toCol)
                }
            }
        }
        // 5. Draw from stock if anything is reachable
        if (board.stock.isNotEmpty() || board.waste.isNotEmpty()) {
            val reachable = collectAllReachableWasteTops(board)
            val anyPlayable = reachable.any { card ->
                findTargetFoundationIndex(board, card) != null ||
                    board.tableau.any { canPlaceOnTableau(card, it) }
            }
            if (anyPlayable) return SolitaireMove.DrawOrRecycleStock
        }
        // 6. Tableau move that frees an empty column when we have a King ready
        val hasWaitingKing = board.waste.lastOrNull()?.rank == Rank.KING ||
            board.tableau.any { col -> col.indexOfFirst { it.faceUp } > 0 && col[col.indexOfFirst { it.faceUp }].rank == Rank.KING }
        if (hasWaitingKing) {
            for (fromCol in 0 until 7) {
                val cards = board.tableau[fromCol]
                if (cards.isNotEmpty() && cards.first().faceUp && cards.first().rank != Rank.KING) {
                    for (toCol in 0 until 7) {
                        if (toCol != fromCol && canPlaceOnTableau(cards.first(), board.tableau[toCol])) {
                            return SolitaireMove.TableauToTableau(fromCol, 0, toCol)
                        }
                    }
                }
            }
        }
        return null
    }
}
