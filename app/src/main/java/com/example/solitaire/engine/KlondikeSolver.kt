package com.example.solitaire.engine

import com.example.solitaire.model.Card
import com.example.solitaire.model.DrawMode
import com.example.solitaire.model.SolitaireBoard
import com.example.solitaire.model.SolitaireMove
import kotlin.math.min

/**
 * Fast priority-guided DFS + dominance-pruning solver for Klondike Solitaire.
 * Determines whether a board state has a winning path and returns the first hint move.
 */
object KlondikeSolver {

    sealed class Result {
        data class Winnable(val firstMove: SolitaireMove?, val statesExplored: Int) : Result()
        data class Unwinnable(val exhausted: Boolean, val statesExplored: Int) : Result()
    }

    private data class SolverState(
        val foundations: IntArray, // indexed by Suit.ordinal (0..3), values 0..13
        val tableau: Array<IntArray>, // card IDs 0..51 per column
        val faceDownCounts: IntArray, // hidden cards at bottom of each column
        val stock: IntArray, // top is last
        val waste: IntArray, // top is last
        val drawCount: Int,
        val recyclesWithoutProgress: Int,
    ) {
        val isWon: Boolean
            get() = foundations[0] == 13 &&
                foundations[1] == 13 &&
                foundations[2] == 13 &&
                foundations[3] == 13

        fun stateHash(): Long {
            var h = 1125899906842597L
            for (i in 0 until 4) {
                h = h * 31L + foundations[i]
            }
            // Canonicalize tableau columns order-independently when bottom is empty? Keep order-sensitive
            // with strong mixing for speed & correctness
            for (col in 0 until 7) {
                h = h * 1315423911L + faceDownCounts[col]
                val arr = tableau[col]
                h = h * 31L + arr.size
                for (c in arr) {
                    h = h * 67L + (c + 1)
                }
            }
            h = h * 31L + stock.size
            for (c in stock) h = h * 37L + (c + 1)
            h = h * 31L + waste.size
            for (c in waste) h = h * 41L + (c + 1)
            h = h * 31L + recyclesWithoutProgress
            return h
        }
    }

    private data class BranchMove(
        val score: Int,
        val nextState: SolverState,
        val originalMove: SolitaireMove?,
    )

    fun analyze(
        board: SolitaireBoard,
        maxStates: Int = 140_000,
        timeBudgetMs: Long = 850L,
    ): Result {
        if (board.isWon) return Result.Winnable(firstMove = null, statesExplored = 0)

        val root = toSolverState(board)
        val visited = HashSet<Long>(min(maxStates, 65536))
        val deadline = System.currentTimeMillis() + timeBudgetMs
        var statesExplored = 0
        var hitBudget = false

        // Record the very first explicit user move along the winning branch
        fun dfs(state: SolverState, depth: Int): Pair<Boolean, SolitaireMove?> {
            if (state.isWon) return true to null
            if (statesExplored >= maxStates || (statesExplored and 1023 == 0 && System.currentTimeMillis() > deadline)) {
                hitBudget = true
                return false to null
            }

            // Apply strictly safe foundation moves automatically before hashing
            val (settled, firstAutoMove) = settleSafeFoundations(state, board)
            if (settled.isWon) {
                return true to firstAutoMove
            }

            val hash = settled.stateHash()
            if (!visited.add(hash)) return false to null
            statesExplored++

            if (depth > 400) return false to null

            val branches = generateOrderedBranches(settled, board, includeHintMove = depth == 0)
            for (branch in branches) {
                val (won, childMove) = dfs(branch.nextState, depth + 1)
                if (won) {
                    val chosen = firstAutoMove ?: branch.originalMove ?: childMove
                    return true to chosen
                }
                if (hitBudget) return false to null
            }
            return false to null
        }

        val (won, hint) = dfs(root, 0)
        return if (won) {
            Result.Winnable(firstMove = hint, statesExplored = statesExplored)
        } else {
            Result.Unwinnable(exhausted = !hitBudget, statesExplored = statesExplored)
        }
    }

    private fun toSolverState(board: SolitaireBoard): SolverState {
        val foundations = IntArray(4)
        for (pile in board.foundations) {
            val top = pile.lastOrNull() ?: continue
            foundations[top.suit.ordinal] = top.rank.value
        }
        val tableau = Array(7) { col ->
            board.tableau[col].map { it.id }.toIntArray()
        }
        val faceDownCounts = IntArray(7) { col ->
            board.tableau[col].count { !it.faceUp }
        }
        return SolverState(
            foundations = foundations,
            tableau = tableau,
            faceDownCounts = faceDownCounts,
            stock = board.stock.map { it.id }.toIntArray(),
            waste = board.waste.map { it.id }.toIntArray(),
            drawCount = board.drawMode.count,
            recyclesWithoutProgress = 0,
        )
    }

    private fun suitOf(cardId: Int): Int = cardId / 13
    private fun rankOf(cardId: Int): Int = (cardId % 13) + 1
    private fun isRed(cardId: Int): Boolean = (suitOf(cardId) and 1) == 1

    private fun canFoundation(cardId: Int, foundations: IntArray): Boolean =
        foundations[suitOf(cardId)] == rankOf(cardId) - 1

    private fun isSafeFoundationMove(cardId: Int, foundations: IntArray): Boolean {
        if (!canFoundation(cardId, foundations)) return false
        val r = rankOf(cardId)
        if (r <= 2) return true
        val oppMin = if (isRed(cardId)) {
            min(foundations[0], foundations[2])
        } else {
            min(foundations[1], foundations[3])
        }
        return oppMin >= r - 1
    }

    private fun settleSafeFoundations(
        initial: SolverState,
        originalBoard: SolitaireBoard,
    ): Pair<SolverState, SolitaireMove?> {
        var current = initial
        var firstMove: SolitaireMove? = null

        while (true) {
            var moved = false
            // Check waste top
            if (current.waste.isNotEmpty()) {
                val top = current.waste.last()
                if (isSafeFoundationMove(top, current.foundations)) {
                    if (firstMove == null && originalBoard.waste.lastOrNull()?.id == top) {
                        val fIdx = KlondikeEngine.findTargetFoundationIndex(originalBoard, Card.fromId(top, true))
                        if (fIdx != null) firstMove = SolitaireMove.WasteToFoundation(fIdx)
                    }
                    val nf = current.foundations.copyOf()
                    nf[suitOf(top)]++
                    current = current.copy(
                        foundations = nf,
                        waste = current.waste.copyOf(current.waste.size - 1),
                        recyclesWithoutProgress = 0,
                    )
                    moved = true
                }
            }
            if (moved) continue

            // Check tableau tops
            for (col in 0 until 7) {
                val arr = current.tableau[col]
                if (arr.isEmpty()) continue
                val top = arr.last()
                if (isSafeFoundationMove(top, current.foundations)) {
                    if (firstMove == null && originalBoard.tableau[col].lastOrNull()?.id == top) {
                        val fIdx = KlondikeEngine.findTargetFoundationIndex(originalBoard, Card.fromId(top, true))
                        if (fIdx != null) firstMove = SolitaireMove.TableauToFoundation(col, fIdx)
                    }
                    val nf = current.foundations.copyOf()
                    nf[suitOf(top)]++
                    val nt = current.tableau.copyOf()
                    val newCol = arr.copyOf(arr.size - 1)
                    nt[col] = newCol
                    val nfd = current.faceDownCounts.copyOf()
                    if (newCol.isNotEmpty() && nfd[col] == newCol.size) {
                        nfd[col] = newCol.size - 1
                    }
                    current = current.copy(
                        foundations = nf,
                        tableau = nt,
                        faceDownCounts = nfd,
                        recyclesWithoutProgress = 0,
                    )
                    moved = true
                    break
                }
            }
            if (!moved) break
        }
        return current to firstMove
    }

    private fun canPlaceTableau(cardId: Int, targetCol: IntArray): Boolean {
        return if (targetCol.isEmpty()) {
            rankOf(cardId) == 13
        } else {
            val top = targetCol.last()
            isRed(cardId) != isRed(top) && rankOf(cardId) == rankOf(top) - 1
        }
    }

    private fun generateOrderedBranches(
        state: SolverState,
        originalBoard: SolitaireBoard,
        includeHintMove: Boolean,
    ): List<BranchMove> {
        val branches = ArrayList<BranchMove>(16)

        // 1. Tableau -> Tableau moves (flipping face-down cards or clearing a column for a King)
        val hasKingWaiting = (state.waste.lastOrNull()?.let { rankOf(it) == 13 } == true) ||
            (0 until 7).any { c ->
                state.faceDownCounts[c] > 0 && state.tableau[c].getOrNull(state.faceDownCounts[c])?.let { rankOf(it) == 13 } == true
            }

        for (fromCol in 0 until 7) {
            val arr = state.tableau[fromCol]
            if (arr.isEmpty()) continue
            val fd = state.faceDownCounts[fromCol]

            for (startIdx in fd until arr.size) {
                val lead = arr[startIdx]
                val revealsHidden = startIdx == fd && fd > 0
                val clearsColumn = startIdx == 0 && fd == 0
                val exposesFoundationCard = startIdx > fd && canFoundation(arr[startIdx - 1], state.foundations)

                if (!revealsHidden && !clearsColumn && !exposesFoundationCard) continue

                for (toCol in 0 until 7) {
                    if (toCol == fromCol) continue
                    val target = state.tableau[toCol]
                    if (!canPlaceTableau(lead, target)) continue

                    // Never move a root King to another empty column
                    if (clearsColumn && rankOf(lead) == 13 && target.isEmpty()) continue
                    // Only clear a non-King column if a King is waiting or it exposes an immediate play
                    if (clearsColumn && target.isEmpty() && !hasKingWaiting && !exposesFoundationCard) continue

                    val nt = state.tableau.copyOf()
                    val nfd = state.faceDownCounts.copyOf()
                    val movedCount = arr.size - startIdx
                    val newFrom = arr.copyOf(startIdx)
                    if (newFrom.isNotEmpty() && nfd[fromCol] == newFrom.size) {
                        nfd[fromCol] = newFrom.size - 1
                    }
                    val newTo = IntArray(target.size + movedCount)
                    target.copyInto(newTo)
                    for (k in 0 until movedCount) {
                        newTo[target.size + k] = arr[startIdx + k]
                    }
                    nt[fromCol] = newFrom
                    nt[toCol] = newTo

                    val priority = when {
                        revealsHidden -> 100 + fd * 10
                        exposesFoundationCard -> 85
                        clearsColumn && hasKingWaiting -> 70
                        else -> 40
                    }
                    val move = if (includeHintMove) {
                        SolitaireMove.TableauToTableau(fromCol, startIdx, toCol)
                    } else null
                    branches.add(
                        BranchMove(
                            score = priority,
                            nextState = state.copy(
                                tableau = nt,
                                faceDownCounts = nfd,
                                recyclesWithoutProgress = if (revealsHidden) 0 else state.recyclesWithoutProgress,
                            ),
                            originalMove = move,
                        )
                    )
                }
            }
        }

        // 2. Non-safe foundation moves (tableau top & waste top)
        for (col in 0 until 7) {
            val arr = state.tableau[col]
            if (arr.isEmpty()) continue
            val top = arr.last()
            if (canFoundation(top, state.foundations)) {
                val nf = state.foundations.copyOf()
                nf[suitOf(top)]++
                val nt = state.tableau.copyOf()
                val nfd = state.faceDownCounts.copyOf()
                val newCol = arr.copyOf(arr.size - 1)
                nt[col] = newCol
                if (newCol.isNotEmpty() && nfd[col] == newCol.size) {
                    nfd[col] = newCol.size - 1
                }
                val move = if (includeHintMove) {
                    val fIdx = KlondikeEngine.findTargetFoundationIndex(originalBoard, Card.fromId(top, true))
                    fIdx?.let { SolitaireMove.TableauToFoundation(col, it) }
                } else null
                branches.add(
                    BranchMove(
                        score = 90 + if (nfd[col] < state.faceDownCounts[col]) 15 else 0,
                        nextState = state.copy(
                            foundations = nf,
                            tableau = nt,
                            faceDownCounts = nfd,
                            recyclesWithoutProgress = 0,
                        ),
                        originalMove = move,
                    )
                )
            }
        }

        if (state.waste.isNotEmpty()) {
            val wTop = state.waste.last()
            if (canFoundation(wTop, state.foundations)) {
                val nf = state.foundations.copyOf()
                nf[suitOf(wTop)]++
                val move = if (includeHintMove) {
                    val fIdx = KlondikeEngine.findTargetFoundationIndex(originalBoard, Card.fromId(wTop, true))
                    fIdx?.let { SolitaireMove.WasteToFoundation(it) }
                } else null
                branches.add(
                    BranchMove(
                        score = 88,
                        nextState = state.copy(
                            foundations = nf,
                            waste = state.waste.copyOf(state.waste.size - 1),
                            recyclesWithoutProgress = 0,
                        ),
                        originalMove = move,
                    )
                )
            }

            // 3. Waste -> Tableau
            for (toCol in 0 until 7) {
                val target = state.tableau[toCol]
                if (canPlaceTableau(wTop, target)) {
                    val nt = state.tableau.copyOf()
                    val newTo = IntArray(target.size + 1)
                    target.copyInto(newTo)
                    newTo[target.size] = wTop
                    nt[toCol] = newTo
                    val move = if (includeHintMove) SolitaireMove.WasteToTableau(toCol) else null
                    branches.add(
                        BranchMove(
                            score = 65,
                            nextState = state.copy(
                                tableau = nt,
                                waste = state.waste.copyOf(state.waste.size - 1),
                                recyclesWithoutProgress = 0,
                            ),
                            originalMove = move,
                        )
                    )
                }
            }
        }

        // 4. Stock draw / waste recycle (avoid infinite empty cycles)
        if (state.stock.isNotEmpty()) {
            val draw = min(state.drawCount, state.stock.size)
            val newStock = state.stock.copyOf(state.stock.size - draw)
            val newWaste = IntArray(state.waste.size + draw)
            state.waste.copyInto(newWaste)
            for (i in 0 until draw) {
                newWaste[state.waste.size + i] = state.stock[state.stock.size - 1 - i]
            }
            branches.add(
                BranchMove(
                    score = 30,
                    nextState = state.copy(stock = newStock, waste = newWaste),
                    originalMove = if (includeHintMove) SolitaireMove.DrawOrRecycleStock else null,
                )
            )
        } else if (state.waste.isNotEmpty() && state.recyclesWithoutProgress < 1) {
            val newStock = IntArray(state.waste.size)
            for (i in state.waste.indices) {
                newStock[i] = state.waste[state.waste.size - 1 - i]
            }
            branches.add(
                BranchMove(
                    score = 15,
                    nextState = state.copy(
                        stock = newStock,
                        waste = IntArray(0),
                        recyclesWithoutProgress = state.recyclesWithoutProgress + 1,
                    ),
                    originalMove = if (includeHintMove) SolitaireMove.DrawOrRecycleStock else null,
                )
            )
        }

        branches.sortByDescending { it.score }
        return branches
    }
}
