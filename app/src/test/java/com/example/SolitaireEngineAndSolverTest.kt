package com.example

import com.example.solitaire.data.ActiveSessionSerializer
import com.example.solitaire.data.PersistedGameSession
import com.example.solitaire.engine.KlondikeEngine
import com.example.solitaire.engine.KlondikeSolver
import com.example.solitaire.model.BoardSolvability
import com.example.solitaire.model.Card
import com.example.solitaire.model.DealSolvability
import com.example.solitaire.model.DrawMode
import com.example.solitaire.model.PileLocation
import com.example.solitaire.model.Rank
import com.example.solitaire.model.SolitaireBoard
import com.example.solitaire.model.SolitaireMove
import com.example.solitaire.model.Suit
import com.example.solitaire.ui.GameOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SolitaireEngineAndSolverTest {

    @Test
    fun `dealFromSeed deals 52 unique cards deterministically`() {
        val b1 = KlondikeEngine.dealFromSeed(999L, DrawMode.DRAW_ONE)
        val b2 = KlondikeEngine.dealFromSeed(999L, DrawMode.DRAW_ONE)
        assertEquals(b1, b2)

        val allIds = (b1.stock + b1.tableau.flatten()).map { it.id }.toSet()
        assertEquals(52, allIds.size)
        assertEquals(24, b1.stock.size)
        for (col in 0 until 7) {
            assertEquals(col + 1, b1.tableau[col].size)
            assertTrue(b1.tableau[col].last().faceUp)
            assertEquals(col, b1.tableau[col].count { !it.faceUp })
        }
    }

    @Test
    fun `solver confirms nearly complete winnable board is winnable`() {
        val foundations = Suit.entries.map { suit ->
            val maxRank = if (suit == Suit.SPADES) 11 else 13
            (1..maxRank).map { r -> Card(suit, Rank.fromValue(r), faceUp = true) }
        }
        val tableau = MutableList(7) { emptyList<Card>() }
        tableau[0] = listOf(Card(Suit.SPADES, Rank.KING, faceUp = true))
        tableau[1] = listOf(Card(Suit.SPADES, Rank.QUEEN, faceUp = true))

        val board = SolitaireBoard(
            stock = emptyList(),
            waste = emptyList(),
            foundations = foundations,
            tableau = tableau,
            drawMode = DrawMode.DRAW_ONE,
        )

        val res = KlondikeSolver.analyze(board)
        assertTrue(res is KlondikeSolver.Result.Winnable)
        assertTrue(board.canAutoComplete)
        assertNotNull(KlondikeEngine.nextAutoCompleteMove(board))
    }

    @Test
    fun `solver detects provably unwinnable deadlocked board`() {
        val tableau = MutableList(7) { emptyList<Card>() }
        tableau[0] = listOf(
            Card(Suit.SPADES, Rank.ACE, faceUp = false),
            Card(Suit.SPADES, Rank.THREE, faceUp = true),
        )
        tableau[1] = listOf(
            Card(Suit.HEARTS, Rank.ACE, faceUp = false),
            Card(Suit.HEARTS, Rank.THREE, faceUp = true),
        )
        tableau[2] = listOf(
            Card(Suit.CLUBS, Rank.ACE, faceUp = false),
            Card(Suit.CLUBS, Rank.THREE, faceUp = true),
        )
        tableau[3] = listOf(
            Card(Suit.DIAMONDS, Rank.ACE, faceUp = false),
            Card(Suit.DIAMONDS, Rank.THREE, faceUp = true),
        )
        val board = SolitaireBoard(
            stock = emptyList(),
            waste = emptyList(),
            foundations = List(4) { emptyList() },
            tableau = tableau,
            drawMode = DrawMode.DRAW_ONE,
        )

        assertFalse(KlondikeEngine.hasAnyProductivePlay(board))
        val res = KlondikeSolver.analyze(board)
        assertTrue(res is KlondikeSolver.Result.Unwinnable)
    }

    @Test
    fun `legal tableau and foundation moves work correctly`() {
        val board = SolitaireBoard(
            stock = emptyList(),
            waste = listOf(Card(Suit.HEARTS, Rank.ACE, faceUp = true)),
            foundations = List(4) { emptyList() },
            tableau = List(7) { col ->
                when (col) {
                    0 -> listOf(Card(Suit.SPADES, Rank.SEVEN, faceUp = true))
                    1 -> listOf(Card(Suit.DIAMONDS, Rank.SIX, faceUp = true))
                    else -> emptyList()
                }
            },
            drawMode = DrawMode.DRAW_ONE,
        )

        val toFoundation = KlondikeEngine.applyMove(board, SolitaireMove.WasteToFoundation(0))
        assertNotNull(toFoundation)
        assertEquals(1, toFoundation!!.foundations[0].size)

        val toTableau = KlondikeEngine.applyMove(toFoundation, SolitaireMove.TableauToTableau(1, 0, 0))
        assertNotNull(toTableau)
        assertEquals(2, toTableau!!.tableau[0].size)
        assertTrue(toTableau.tableau[1].isEmpty())
    }

    @Test
    fun `draw 3 and waste recycle preserves exact deck order`() {
        var board = KlondikeEngine.dealFromSeed(12345L, DrawMode.DRAW_THREE)
        val initialStockTopIds = board.stock.takeLast(3).reversed().map { it.id }

        board = KlondikeEngine.applyMove(board, SolitaireMove.DrawOrRecycleStock)!!
        assertEquals(21, board.stock.size)
        assertEquals(3, board.waste.size)
        assertEquals(initialStockTopIds, board.waste.map { it.id })

        repeat(7) {
            board = KlondikeEngine.applyMove(board, SolitaireMove.DrawOrRecycleStock)!!
        }
        assertEquals(0, board.stock.size)
        assertEquals(24, board.waste.size)

        // Recycle back
        board = KlondikeEngine.applyMove(board, SolitaireMove.DrawOrRecycleStock)!!
        assertEquals(24, board.stock.size)
        assertEquals(0, board.waste.size)
        assertEquals(initialStockTopIds, board.stock.takeLast(3).reversed().map { it.id })
    }

    @Test
    fun `solver finds winnable deals quickly across seeds`() {
        var winnableFound = 0
        for (seed in 1L..15L) {
            val board = KlondikeEngine.dealFromSeed(seed, DrawMode.DRAW_ONE)
            val res = KlondikeSolver.analyze(board, maxStates = 60_000, timeBudgetMs = 250L)
            if (res is KlondikeSolver.Result.Winnable) {
                winnableFound++
            }
        }
        assertTrue("Expected multiple winnable deals in first 15 seeds, got $winnableFound", winnableFound >= 3)
    }

    @Test
    fun `quick tap best move prefers foundation for top card`() {
        val board = SolitaireBoard(
            stock = emptyList(),
            waste = emptyList(),
            foundations = List(4) { emptyList() },
            tableau = List(7) { col ->
                when (col) {
                    0 -> listOf(Card(Suit.SPADES, Rank.ACE, faceUp = true))
                    1 -> listOf(Card(Suit.HEARTS, Rank.TWO, faceUp = true))
                    else -> emptyList()
                }
            },
            drawMode = DrawMode.DRAW_ONE,
        )
        val best = KlondikeEngine.findBestMoveForSource(board, PileLocation.Tableau(0), 0)
        assertTrue(best is SolitaireMove.TableauToFoundation)
    }

    @Test
    fun `any ace can start in any of the four foundation slots`() {
        val board = SolitaireBoard(
            stock = emptyList(),
            waste = listOf(Card(Suit.DIAMONDS, Rank.ACE, faceUp = true)),
            foundations = List(4) { emptyList() },
            tableau = List(7) { emptyList() },
            drawMode = DrawMode.DRAW_ONE,
        )
        for (slot in 0..3) {
            val moved = KlondikeEngine.applyMove(board, SolitaireMove.WasteToFoundation(slot))
            assertNotNull("Expected Ace of Diamonds to fit in foundation slot $slot", moved)
            assertEquals(1, moved!!.foundations[slot].size)
        }
    }

    @Test
    fun `drawing from stock on first move of a winnable deal never proves unwinnable`() {
        var tested = 0
        var seed = 1L
        while (tested < 10 && seed < 100L) {
            val initial = KlondikeEngine.dealFromSeed(seed, DrawMode.DRAW_ONE)
            val initRes = KlondikeSolver.analyze(initial, maxStates = 65_000, timeBudgetMs = 250L)
            if (initRes is KlondikeSolver.Result.Winnable) {
                tested++
                val afterDraw = KlondikeEngine.applyMove(initial, SolitaireMove.DrawOrRecycleStock)!!
                val afterRes = KlondikeSolver.analyze(afterDraw, maxStates = 140_000, timeBudgetMs = 900L)
                val isFalseExhaustedDeadEnd = afterRes is KlondikeSolver.Result.Unwinnable && afterRes.exhausted
                assertFalse(
                    "Seed $seed falsely exhausted after drawing stock on move 1",
                    isFalseExhaustedDeadEnd,
                )
            }
            seed++
        }
        assertTrue("Expected at least 5 winnable seeds tested", tested >= 5)
    }

    @Test
    fun `active session serializer preserves board piles faceUp states and undo stack`() {
        val initial = KlondikeEngine.dealFromSeed(424242L, DrawMode.DRAW_THREE)
        val afterDraw = KlondikeEngine.applyMove(initial, SolitaireMove.DrawOrRecycleStock)!!
        val session = PersistedGameSession(
            initialSeed = 424242L,
            dealSolvability = DealSolvability.WINNABLE,
            boardSolvability = BoardSolvability.STILL_WINNABLE,
            elapsedSeconds = 137,
            outcome = null,
            board = afterDraw.copy(score = 45, moves = 3, recyclesSinceProgress = 1),
            undoStack = listOf(initial),
        )

        val encoded = ActiveSessionSerializer.encode(session)
        val decoded = ActiveSessionSerializer.decode(encoded)

        assertNotNull(decoded)
        assertEquals(session, decoded)

        val wonSession = session.copy(outcome = GameOutcome.WON)
        val wonDecoded = ActiveSessionSerializer.decode(ActiveSessionSerializer.encode(wonSession))
        assertEquals(GameOutcome.WON, wonDecoded?.outcome)

        assertNull(ActiveSessionSerializer.decode(""))
        assertNull(ActiveSessionSerializer.decode("corrupted_payload"))

        // Reject negative elapsedSeconds, excessive undoCount, and malformed board payloads
        val negativeTime = encoded.replace("|137|NONE", "|-5|NONE")
        assertNull(ActiveSessionSerializer.decode(negativeTime))

        val hugeUndo = encoded.replace("\n1\n", "\n999999\n")
        assertNull(ActiveSessionSerializer.decode(hugeUndo))

        val boardLine = encoded.lines()[2]
        val parts = boardLine.split('|').toMutableList()
        val stockCards = parts[4].split(',').toMutableList()
        stockCards[0] = stockCards[1]
        parts[4] = stockCards.joinToString(",")
        val duplicateCardPayload = encoded.replace(boardLine, parts.joinToString("|"))
        assertNull(ActiveSessionSerializer.decode(duplicateCardPayload))
    }
}
