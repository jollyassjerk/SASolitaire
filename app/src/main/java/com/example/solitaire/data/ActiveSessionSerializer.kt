package com.example.solitaire.data

import com.example.solitaire.model.BoardSolvability
import com.example.solitaire.model.Card
import com.example.solitaire.model.DealSolvability
import com.example.solitaire.model.DrawMode
import com.example.solitaire.model.SolitaireBoard
import com.example.solitaire.ui.GameOutcome
import kotlin.math.abs

data class PersistedGameSession(
    val initialSeed: Long,
    val dealSolvability: DealSolvability,
    val boardSolvability: BoardSolvability,
    val elapsedSeconds: Int,
    val outcome: GameOutcome?,
    val board: SolitaireBoard,
    val undoStack: List<SolitaireBoard>,
)

/**
 * Pure-Kotlin versioned serializer for active Solitaire hands.
 * Zero dependency on Android org.json stubs so it runs cleanly in both runtime and JVM tests.
 */
object ActiveSessionSerializer {

    private const val MAGIC = "VS1"
    private const val MAX_PERSISTED_UNDO = 120

    fun encode(session: PersistedGameSession): String {
        val sb = StringBuilder(2048)
        sb.append(MAGIC).append('\n')
        sb.append(session.initialSeed).append('|')
            .append(session.dealSolvability.name).append('|')
            .append(session.boardSolvability.name).append('|')
            .append(session.elapsedSeconds).append('|')
            .append(session.outcome?.name ?: "NONE").append('\n')

        appendBoard(sb, session.board)
        sb.append('\n')

        val trimmedUndo = if (session.undoStack.size > MAX_PERSISTED_UNDO) {
            session.undoStack.takeLast(MAX_PERSISTED_UNDO)
        } else {
            session.undoStack
        }
        sb.append(trimmedUndo.size)
        for (b in trimmedUndo) {
            sb.append('\n')
            appendBoard(sb, b)
        }
        return sb.toString()
    }

    fun decode(raw: String): PersistedGameSession? {
        if (raw.isBlank()) return null
        return runCatching {
            val lines = raw.split('\n')
            if (lines.size < 4 || lines[0] != MAGIC) return null

            val meta = lines[1].split('|')
            if (meta.size != 5) return null
            val initialSeed = meta[0].toLong()
            val dealSolvability = DealSolvability.valueOf(meta[1])
            val boardSolvability = BoardSolvability.valueOf(meta[2])
            val elapsedSeconds = meta[3].toInt()
            if (elapsedSeconds < 0) return null
            val outcome = if (meta[4] == "NONE") null else GameOutcome.valueOf(meta[4])

            val board = parseBoard(lines[2]) ?: return null
            val undoCount = lines[3].toInt()
            if (undoCount !in 0..MAX_PERSISTED_UNDO || lines.size < 4 + undoCount) return null
            val undoStack = ArrayList<SolitaireBoard>(undoCount)
            for (i in 0 until undoCount) {
                val undoBoard = parseBoard(lines[4 + i]) ?: return null
                undoStack.add(undoBoard)
            }

            PersistedGameSession(
                initialSeed = initialSeed,
                dealSolvability = dealSolvability,
                boardSolvability = boardSolvability,
                elapsedSeconds = elapsedSeconds,
                outcome = outcome,
                board = board,
                undoStack = undoStack,
            )
        }.getOrNull()
    }

    private fun appendBoard(sb: StringBuilder, board: SolitaireBoard) {
        sb.append(board.drawMode.name).append('|')
            .append(board.score).append('|')
            .append(board.moves).append('|')
            .append(board.recyclesSinceProgress).append('|')

        appendCardList(sb, board.stock)
        sb.append('|')
        appendCardList(sb, board.waste)
        sb.append('|')

        board.foundations.forEachIndexed { idx, pile ->
            if (idx > 0) sb.append(';')
            appendCardList(sb, pile)
        }
        sb.append('|')

        board.tableau.forEachIndexed { idx, col ->
            if (idx > 0) sb.append(';')
            appendCardList(sb, col)
        }
    }

    private fun parseBoard(line: String): SolitaireBoard? {
        val parts = line.split('|')
        if (parts.size != 8) return null

        val drawMode = DrawMode.valueOf(parts[0])
        val score = parts[1].toInt()
        val moves = parts[2].toInt()
        val recycles = parts[3].toInt()
        if (score < 0 || moves < 0 || recycles < 0) return null

        val stock = parseCardList(parts[4]) ?: return null
        val waste = parseCardList(parts[5]) ?: return null

        val foundParts = parts[6].split(';')
        if (foundParts.size != 4) return null
        val foundations = foundParts.map { parseCardList(it) ?: return null }

        val tabParts = parts[7].split(';')
        if (tabParts.size != 7) return null
        val tableau = tabParts.map { parseCardList(it) ?: return null }

        // Ensure standard 52-card deck integrity with no duplicate cards
        val seenIds = BooleanArray(52)
        var totalCards = 0
        val allLists = buildList {
            add(stock)
            add(waste)
            addAll(foundations)
            addAll(tableau)
        }
        for (pile in allLists) {
            for (card in pile) {
                if (seenIds[card.id]) return null
                seenIds[card.id] = true
                totalCards++
            }
        }
        if (totalCards != 52) return null

        return SolitaireBoard(
            stock = stock,
            waste = waste,
            foundations = foundations,
            tableau = tableau,
            drawMode = drawMode,
            score = score,
            moves = moves,
            recyclesSinceProgress = recycles,
        )
    }

    private fun appendCardList(sb: StringBuilder, cards: List<Card>) {
        cards.forEachIndexed { idx, c ->
            if (idx > 0) sb.append(',')
            val signed = if (c.faceUp) c.id + 1 else -(c.id + 1)
            sb.append(signed)
        }
    }

    private fun parseCardList(token: String): List<Card>? {
        if (token.isEmpty()) return emptyList()
        val items = token.split(',')
        return items.map { item ->
            val v = item.toInt()
            if (v == 0) return null
            val faceUp = v > 0
            val id = abs(v) - 1
            if (id !in 0..51) return null
            Card.fromId(id, faceUp = faceUp)
        }
    }
}
