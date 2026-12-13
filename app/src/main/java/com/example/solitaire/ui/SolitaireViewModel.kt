package com.example.solitaire.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.R
import com.example.solitaire.data.GitHubReleaseChecker
import com.example.solitaire.data.PersistedGameSession
import com.example.solitaire.data.ReleaseCheckResult
import com.example.solitaire.data.SolitairePreferencesRepository
import com.example.solitaire.data.UserPreferences
import com.example.solitaire.engine.KlondikeEngine
import com.example.solitaire.engine.KlondikeSolver
import com.example.solitaire.model.BoardSolvability
import com.example.solitaire.model.CardSelection
import com.example.solitaire.model.DealSolvability
import com.example.solitaire.model.DrawMode
import com.example.solitaire.model.PileLocation
import com.example.solitaire.model.SolitaireBoard
import com.example.solitaire.model.SolitaireMove
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

enum class GameOutcome {
    WON,
    LOST_NO_MOVES,
    LOST_SURRENDERED,
}

data class SolitaireUiState(
    val board: SolitaireBoard = KlondikeEngine.dealFromSeed(104729L, DrawMode.DRAW_ONE),
    val initialSeed: Long = 104729L,
    val dealGeneration: Int = 0,
    val dealSolvability: DealSolvability = DealSolvability.ANALYZING,
    val boardSolvability: BoardSolvability = BoardSolvability.ANALYZING,
    val hintMove: SolitaireMove? = null,
    val solverHintMove: SolitaireMove? = null,
    val elapsedSeconds: Int = 0,
    val canUndo: Boolean = false,
    val isAutoCompleting: Boolean = false,
    val lastMoveWasAuto: Boolean = false,
    val isGeneratingDeal: Boolean = false,
    val isRestoringSession: Boolean = true,
    val outcome: GameOutcome? = null,
    val preferences: UserPreferences = UserPreferences(),
    val showSolvabilityDialog: Boolean = false,
    val releaseCheck: ReleaseCheckResult = ReleaseCheckResult.Unconfigured,
    val showUpdateDialog: Boolean = false,
)

class SolitaireViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = SolitairePreferencesRepository(application)

    private val _uiState = MutableStateFlow(SolitaireUiState())
    val uiState: StateFlow<SolitaireUiState> = _uiState.asStateFlow()

    private val undoStack = ArrayDeque<SolitaireBoard>()
    private var dealSolverJob: Job? = null
    private var boardSolverJob: Job? = null
    private var autoCompleteJob: Job? = null
    private var timerJob: Job? = null
    private var updateCheckJob: Job? = null
    private var outcomeRecordedForCurrentDeal = false

    private val defaultBundledRepo: String by lazy {
        application.getString(R.string.github_releases_repo).trim()
    }

    init {
        viewModelScope.launch {
            val initialPrefs = prefsRepo.preferencesFlow.first()
            val savedSession = prefsRepo.activeSessionFlow.first()

            val effectiveRepo = initialPrefs.githubRepo.ifBlank { defaultBundledRepo }
            _uiState.update {
                it.copy(
                    preferences = if (initialPrefs.githubRepo.isBlank() && effectiveRepo.isNotBlank()) {
                        initialPrefs.copy(githubRepo = effectiveRepo)
                    } else {
                        initialPrefs
                    }
                )
            }

            if (effectiveRepo.isNotBlank()) {
                checkForUpdates(effectiveRepo, isStartupAutoCheck = true)
            }

            if (savedSession != null) {
                restoreSession(savedSession)
            } else {
                _uiState.update { it.copy(isRestoringSession = false) }
                startNewDeal(forceWinnable = initialPrefs.winnableOnly)
            }

            prefsRepo.preferencesFlow.collect { updated ->
                val resolvedRepo = updated.githubRepo.ifBlank { defaultBundledRepo }
                _uiState.update {
                    it.copy(
                        preferences = if (updated.githubRepo.isBlank() && resolvedRepo.isNotBlank()) {
                            updated.copy(githubRepo = resolvedRepo)
                        } else {
                            updated
                        }
                    )
                }
            }
        }
    }

    private fun restoreSession(session: PersistedGameSession) {
        undoStack.clear()
        undoStack.addAll(session.undoStack)
        outcomeRecordedForCurrentDeal = session.outcome != null

        _uiState.update {
            it.copy(
                board = session.board,
                initialSeed = session.initialSeed,
                dealGeneration = it.dealGeneration + 1,
                dealSolvability = session.dealSolvability,
                boardSolvability = session.boardSolvability,
                elapsedSeconds = session.elapsedSeconds,
                canUndo = undoStack.isNotEmpty(),
                isRestoringSession = false,
                isGeneratingDeal = false,
                outcome = session.outcome,
            )
        }
        startTimer()

        if (session.dealSolvability == DealSolvability.ANALYZING) {
            val initialBoard = KlondikeEngine.dealFromSeed(session.initialSeed, session.board.drawMode)
            analyzeInitialDeal(session.initialSeed, initialBoard)
        } else if (session.outcome == null && session.board.moves > 0) {
            analyzeCurrentBoardDebounced(session.board)
        }
    }

    private fun persistCurrentSession() {
        val state = _uiState.value
        if (state.isRestoringSession || state.isGeneratingDeal) return
        val snapshot = PersistedGameSession(
            initialSeed = state.initialSeed,
            dealSolvability = state.dealSolvability,
            boardSolvability = state.boardSolvability,
            elapsedSeconds = state.elapsedSeconds,
            outcome = state.outcome,
            board = state.board,
            undoStack = undoStack.toList(),
        )
        viewModelScope.launch(NonCancellable + Dispatchers.IO) {
            prefsRepo.saveActiveSession(snapshot)
        }
    }

    fun onAppBackgrounded() {
        persistCurrentSession()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val state = _uiState.value
                if (state.outcome == null && !state.isGeneratingDeal && !state.isRestoringSession && state.board.moves > 0) {
                    val nextSec = state.elapsedSeconds + 1
                    _uiState.update { it.copy(elapsedSeconds = nextSec) }
                    if (nextSec % 5 == 0) {
                        persistCurrentSession()
                    }
                }
            }
        }
    }

    fun startNewDeal(forceWinnable: Boolean = _uiState.value.preferences.winnableOnly) {
        dealSolverJob?.cancel()
        boardSolverJob?.cancel()
        autoCompleteJob?.cancel()
        undoStack.clear()
        outcomeRecordedForCurrentDeal = false

        val drawMode = _uiState.value.preferences.drawMode

        if (forceWinnable) {
            _uiState.update {
                it.copy(
                    isGeneratingDeal = true,
                    isRestoringSession = false,
                    hintMove = null,
                    solverHintMove = null,
                    outcome = null,
                    isAutoCompleting = false,
                    dealSolvability = DealSolvability.ANALYZING,
                    boardSolvability = BoardSolvability.ANALYZING,
                    canUndo = false,
                )
            }
            dealSolverJob = viewModelScope.launch {
                val (seed, board, firstHint) = withContext(Dispatchers.Default) {
                    findVerifiedWinnableDeal(drawMode)
                }
                _uiState.update {
                    it.copy(
                        board = board,
                        initialSeed = seed,
                        dealGeneration = it.dealGeneration + 1,
                        dealSolvability = DealSolvability.WINNABLE,
                        boardSolvability = BoardSolvability.STILL_WINNABLE,
                        solverHintMove = firstHint,
                        elapsedSeconds = 0,
                        canUndo = false,
                        isGeneratingDeal = false,
                        lastMoveWasAuto = false,
                        outcome = null,
                    )
                }
                persistCurrentSession()
                startTimer()
            }
        } else {
            val seed = Random.nextLong(1L, Long.MAX_VALUE)
            val board = KlondikeEngine.dealFromSeed(seed, drawMode)
            _uiState.update {
                it.copy(
                    board = board,
                    initialSeed = seed,
                    dealGeneration = it.dealGeneration + 1,
                    dealSolvability = DealSolvability.ANALYZING,
                    boardSolvability = BoardSolvability.ANALYZING,
                    hintMove = null,
                    solverHintMove = null,
                    elapsedSeconds = 0,
                    canUndo = false,
                    isGeneratingDeal = false,
                    isRestoringSession = false,
                    isAutoCompleting = false,
                    lastMoveWasAuto = false,
                    outcome = null,
                )
            }
            persistCurrentSession()
            startTimer()
            analyzeInitialDeal(seed, board)
        }
    }

    private fun findVerifiedWinnableDeal(drawMode: DrawMode): Triple<Long, SolitaireBoard, SolitaireMove?> {
        repeat(35) {
            val candidateSeed = Random.nextLong(1L, Long.MAX_VALUE)
            val candidateBoard = KlondikeEngine.dealFromSeed(candidateSeed, drawMode)
            val result = KlondikeSolver.analyze(candidateBoard, maxStates = 65_000, timeBudgetMs = 220L)
            if (result is KlondikeSolver.Result.Winnable) {
                return Triple(candidateSeed, candidateBoard, result.firstMove)
            }
        }
        repeat(40) {
            val candidateSeed = Random.nextLong(1L, Long.MAX_VALUE)
            val candidateBoard = KlondikeEngine.dealFromSeed(candidateSeed, drawMode)
            val result = KlondikeSolver.analyze(candidateBoard, maxStates = 140_000, timeBudgetMs = 500L)
            if (result is KlondikeSolver.Result.Winnable) {
                return Triple(candidateSeed, candidateBoard, result.firstMove)
            }
        }
        val curatedSeed = 42197L
        val curatedBoard = KlondikeEngine.dealFromSeed(curatedSeed, drawMode)
        val res = KlondikeSolver.analyze(curatedBoard, maxStates = 120_000, timeBudgetMs = 400L)
        return Triple(curatedSeed, curatedBoard, (res as? KlondikeSolver.Result.Winnable)?.firstMove)
    }

    private fun analyzeInitialDeal(seed: Long, initialBoard: SolitaireBoard) {
        dealSolverJob?.cancel()
        dealSolverJob = viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                KlondikeSolver.analyze(initialBoard, maxStates = 140_000, timeBudgetMs = 900L)
            }
            if (_uiState.value.initialSeed != seed) return@launch
            when (result) {
                is KlondikeSolver.Result.Winnable -> {
                    _uiState.update { state ->
                        state.copy(
                            dealSolvability = DealSolvability.WINNABLE,
                            boardSolvability = if (state.board.moves == 0) {
                                BoardSolvability.STILL_WINNABLE
                            } else {
                                state.boardSolvability
                            },
                            solverHintMove = if (state.board.moves == 0) result.firstMove else state.solverHintMove,
                        )
                    }
                    persistCurrentSession()
                    if (_uiState.value.board.moves > 0) {
                        analyzeCurrentBoardDebounced(_uiState.value.board)
                    }
                }
                is KlondikeSolver.Result.Unwinnable -> {
                    _uiState.update {
                        it.copy(
                            dealSolvability = DealSolvability.UNWINNABLE,
                            boardSolvability = BoardSolvability.DEAD_END,
                        )
                    }
                    persistCurrentSession()
                }
            }
        }
    }

    private fun analyzeCurrentBoardDebounced(board: SolitaireBoard) {
        boardSolverJob?.cancel()
        if (board.isWon) return
        if (_uiState.value.dealSolvability == DealSolvability.UNWINNABLE) {
            _uiState.update { it.copy(boardSolvability = BoardSolvability.DEAD_END) }
            return
        }
        boardSolverJob = viewModelScope.launch {
            delay(180L)
            val result = withContext(Dispatchers.Default) {
                KlondikeSolver.analyze(board, maxStates = 140_000, timeBudgetMs = 900L)
            }
            if (_uiState.value.board !== board) return@launch
            when (result) {
                is KlondikeSolver.Result.Winnable -> {
                    _uiState.update {
                        it.copy(
                            boardSolvability = BoardSolvability.STILL_WINNABLE,
                            solverHintMove = result.firstMove,
                            dealSolvability = DealSolvability.WINNABLE,
                        )
                    }
                    persistCurrentSession()
                }
                is KlondikeSolver.Result.Unwinnable -> {
                    if (_uiState.value.dealSolvability == DealSolvability.WINNABLE) {
                        val isProvenDeadEnd = result.exhausted || !KlondikeEngine.hasAnyProductivePlay(board)
                        _uiState.update {
                            it.copy(
                                boardSolvability = if (isProvenDeadEnd) {
                                    BoardSolvability.DEAD_END
                                } else {
                                    BoardSolvability.STILL_WINNABLE
                                },
                                solverHintMove = null,
                            )
                        }
                        persistCurrentSession()
                    }
                }
            }
        }
    }

    fun replayCurrentDeal() {
        val state = _uiState.value
        if (state.dealSolvability != DealSolvability.WINNABLE) return

        boardSolverJob?.cancel()
        autoCompleteJob?.cancel()
        undoStack.clear()
        outcomeRecordedForCurrentDeal = false

        val freshBoard = KlondikeEngine.dealFromSeed(state.initialSeed, state.board.drawMode)
        _uiState.update {
            it.copy(
                board = freshBoard,
                dealGeneration = it.dealGeneration + 1,
                hintMove = null,
                elapsedSeconds = 0,
                canUndo = false,
                isAutoCompleting = false,
                lastMoveWasAuto = false,
                outcome = null,
                boardSolvability = BoardSolvability.STILL_WINNABLE,
            )
        }
        persistCurrentSession()
        startTimer()
        analyzeCurrentBoardDebounced(freshBoard)
    }

    fun onStockTap() {
        val state = _uiState.value
        if (state.outcome != null || state.isAutoCompleting || state.isGeneratingDeal) return
        executeMove(SolitaireMove.DrawOrRecycleStock, isAutoMove = false)
    }

    fun onCardTap(location: PileLocation, cardIndex: Int) {
        val state = _uiState.value
        if (state.outcome != null || state.isAutoCompleting || state.isGeneratingDeal) return

        if (location is PileLocation.Stock) {
            onStockTap()
            return
        }

        val bestMove = KlondikeEngine.findBestMoveForSource(state.board, location, cardIndex)
        if (bestMove != null) {
            executeMove(bestMove, isAutoMove = true)
        }
    }

    fun onDragDrop(fromLocation: PileLocation, cardIndex: Int, toLocation: PileLocation): Boolean {
        val state = _uiState.value
        if (state.outcome != null || state.isAutoCompleting || state.isGeneratingDeal) return false
        val move = resolveMoveBetween(state.board, CardSelection(fromLocation, cardIndex), toLocation)
        return if (move != null) {
            executeMove(move, isAutoMove = false)
            true
        } else {
            false
        }
    }

    private fun resolveMoveBetween(
        board: SolitaireBoard,
        from: CardSelection,
        to: PileLocation,
    ): SolitaireMove? {
        val candidate = when (from.location) {
            PileLocation.Waste -> when (to) {
                is PileLocation.Foundation -> SolitaireMove.WasteToFoundation(to.index)
                is PileLocation.Tableau -> SolitaireMove.WasteToTableau(to.col)
                else -> null
            }
            is PileLocation.Tableau -> when (to) {
                is PileLocation.Foundation -> {
                    val colCards = board.tableau.getOrNull(from.location.col) ?: return null
                    if (from.cardIndex == colCards.lastIndex) {
                        SolitaireMove.TableauToFoundation(from.location.col, to.index)
                    } else null
                }
                is PileLocation.Tableau -> SolitaireMove.TableauToTableau(
                    fromCol = from.location.col,
                    startCardIndex = from.cardIndex,
                    toCol = to.col,
                )
                else -> null
            }
            is PileLocation.Foundation -> when (to) {
                is PileLocation.Tableau -> SolitaireMove.FoundationToTableau(from.location.index, to.col)
                else -> null
            }
            PileLocation.Stock -> null
        } ?: return null

        return if (KlondikeEngine.isMoveLegal(board, candidate)) candidate else null
    }

    private fun executeMove(move: SolitaireMove, isAutoMove: Boolean = false) {
        val current = _uiState.value.board
        val next = KlondikeEngine.applyMove(current, move) ?: return
        undoStack.addLast(current)

        val won = next.isWon
        val noMovesLeft = !won && !KlondikeEngine.hasAnyProductivePlay(next)
        val newOutcome = when {
            won -> GameOutcome.WON
            noMovesLeft -> GameOutcome.LOST_NO_MOVES
            else -> null
        }

        _uiState.update {
            it.copy(
                board = next,
                hintMove = null,
                canUndo = undoStack.isNotEmpty(),
                lastMoveWasAuto = isAutoMove,
                outcome = newOutcome,
            )
        }
        persistCurrentSession()

        if (newOutcome != null) {
            recordOutcomeOnce(won = newOutcome == GameOutcome.WON, board = next)
        } else {
            analyzeCurrentBoardDebounced(next)
        }
    }

    fun undo() {
        val state = _uiState.value
        if (state.isAutoCompleting || undoStack.isEmpty()) return
        val prev = undoStack.removeLast()
        _uiState.update {
            it.copy(
                board = prev,
                hintMove = null,
                canUndo = undoStack.isNotEmpty(),
                lastMoveWasAuto = false,
                outcome = null,
            )
        }
        persistCurrentSession()
        analyzeCurrentBoardDebounced(prev)
    }

    fun showHint() {
        val state = _uiState.value
        if (state.outcome != null || state.isAutoCompleting) return
        val candidate = state.solverHintMove?.takeIf { KlondikeEngine.isMoveLegal(state.board, it) }
            ?: KlondikeEngine.findHeuristicHint(state.board)

        if (candidate != null) {
            _uiState.update { it.copy(hintMove = candidate) }
        } else if (!KlondikeEngine.hasAnyProductivePlay(state.board)) {
            _uiState.update { it.copy(outcome = GameOutcome.LOST_NO_MOVES) }
            persistCurrentSession()
            recordOutcomeOnce(won = false, board = state.board)
        }
    }

    fun startAutoComplete() {
        val state = _uiState.value
        if (!state.board.canAutoComplete || state.isAutoCompleting) return

        _uiState.update { it.copy(isAutoCompleting = true, hintMove = null) }
        autoCompleteJob?.cancel()
        autoCompleteJob = viewModelScope.launch {
            while (isActive) {
                val currentBoard = _uiState.value.board
                if (currentBoard.isWon) break
                val nextMove = KlondikeEngine.nextAutoCompleteMove(currentBoard) ?: break
                val nextBoard = KlondikeEngine.applyMove(currentBoard, nextMove) ?: break
                undoStack.addLast(currentBoard)
                _uiState.update {
                    it.copy(
                        board = nextBoard,
                        canUndo = undoStack.isNotEmpty(),
                        lastMoveWasAuto = true,
                        outcome = if (nextBoard.isWon) GameOutcome.WON else null,
                    )
                }
                if (nextBoard.isWon) {
                    persistCurrentSession()
                    recordOutcomeOnce(won = true, board = nextBoard)
                    break
                }
                delay(48L)
            }
            _uiState.update { it.copy(isAutoCompleting = false) }
            persistCurrentSession()
        }
    }

    private fun recordOutcomeOnce(won: Boolean, board: SolitaireBoard) {
        if (outcomeRecordedForCurrentDeal) return
        outcomeRecordedForCurrentDeal = true
        val elapsed = _uiState.value.elapsedSeconds
        viewModelScope.launch {
            prefsRepo.recordGameResult(won = won, score = board.score, elapsedSeconds = elapsed)
        }
    }

    fun toggleWinnableOnly(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setWinnableOnly(enabled)
        }
        val state = _uiState.value
        if (enabled && state.dealSolvability == DealSolvability.UNWINNABLE && state.board.moves == 0) {
            startNewDeal(forceWinnable = true)
        }
    }

    fun toggleDrawMode() {
        val next = if (_uiState.value.preferences.drawMode == DrawMode.DRAW_ONE) {
            DrawMode.DRAW_THREE
        } else {
            DrawMode.DRAW_ONE
        }
        viewModelScope.launch {
            prefsRepo.setDrawMode(next)
            _uiState.update { it.copy(preferences = it.preferences.copy(drawMode = next)) }
            startNewDeal(forceWinnable = _uiState.value.preferences.winnableOnly)
        }
    }

    fun setSolvabilityDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showSolvabilityDialog = visible) }
    }

    fun setUpdateDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showUpdateDialog = visible) }
    }

    fun checkForUpdates(
        repoInputOverride: String? = null,
        isStartupAutoCheck: Boolean = false,
    ) {
        val rawInput = (repoInputOverride ?: _uiState.value.preferences.githubRepo).trim()
        updateCheckJob?.cancel()

        if (rawInput.isEmpty()) {
            viewModelScope.launch { prefsRepo.setGitHubRepo("") }
            _uiState.update {
                it.copy(
                    preferences = it.preferences.copy(githubRepo = ""),
                    releaseCheck = ReleaseCheckResult.Unconfigured,
                )
            }
            return
        }

        val normalized = GitHubReleaseChecker.normalizeRepoSlug(rawInput)
        if (normalized == null) {
            _uiState.update {
                it.copy(
                    releaseCheck = ReleaseCheckResult.Error(
                        "Enter a valid repository like owner/repo or a GitHub URL."
                    )
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                preferences = it.preferences.copy(githubRepo = normalized),
                releaseCheck = ReleaseCheckResult.Checking,
            )
        }
        updateCheckJob = viewModelScope.launch {
            prefsRepo.setGitHubRepo(normalized)
            val result = GitHubReleaseChecker.fetchLatestRelease(
                repoInput = normalized,
                currentVersionName = BuildConfig.VERSION_NAME,
                currentVersionCode = BuildConfig.VERSION_CODE,
            )
            _uiState.update { current ->
                val shouldOpenPrompt = isStartupAutoCheck &&
                    result is ReleaseCheckResult.UpdateAvailable &&
                    current.outcome == null
                current.copy(
                    releaseCheck = result,
                    showUpdateDialog = current.showUpdateDialog || shouldOpenPrompt,
                )
            }
        }
    }
}
