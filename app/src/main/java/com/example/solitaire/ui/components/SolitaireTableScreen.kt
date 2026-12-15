package com.example.solitaire.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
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
import com.example.solitaire.ui.SolitaireUiState
import com.example.ui.theme.AmanoIvoryTop
import com.example.ui.theme.AmberAnalyzing
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.CrimsonRuby
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldFeltCenter
import com.example.ui.theme.EmeraldFeltEdge
import com.example.ui.theme.EmeraldStroke
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.EmeraldSurfaceElevated
import com.example.ui.theme.EmeraldWinnable
import com.example.ui.theme.EmeraldWinnableBg
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.RoseUnwinnable
import com.example.ui.theme.RoseUnwinnableBg
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private data class DragSession(
    val fromLocation: PileLocation,
    val cardIndex: Int,
    val cards: List<Card>,
    val originInRoot: Offset,
    val dragOffset: Offset,
    val cardWidth: Dp,
    val cardHeight: Dp,
)

private data class CardSnapshot(
    val location: PileLocation,
    val faceUp: Boolean,
)

private data class FlightAnimationState(
    val card: Card,
    val orderIndex: Long,
    val startOffsetInRoot: Offset,
    val targetOffsetInRoot: MutableState<Offset?> = mutableStateOf(null),
    val fromFaceUp: Boolean,
    val cardWidth: Dp,
    val cardHeight: Dp,
    val durationMs: Int,
    val arcLiftDp: Float,
    val startDelayMs: Long = 0L,
    val initialTiltDeg: Float = 0f,
    val hasStarted: MutableState<Boolean> = mutableStateOf(startDelayMs == 0L),
    val progress: Animatable<Float, *> = Animatable(0f),
)

private data class FlightStepPlan(
    val clearAllExisting: Boolean,
    val staleIdsToRemove: Set<Int>,
    val newFlights: List<FlightAnimationState>,
    val newIds: Set<Int>,
)

@Composable
fun SolitaireTableScreen(
    state: SolitaireUiState,
    onStockTap: () -> Unit,
    onCardTap: (PileLocation, Int) -> Unit,
    onDragDrop: (PileLocation, Int, PileLocation) -> Boolean,
    onNewDeal: () -> Unit,
    onReplayDeal: () -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onAutoComplete: () -> Unit,
    onToggleWinnableOnly: (Boolean) -> Unit,
    onToggleDrawMode: () -> Unit,
    onOpenSolvabilityInfo: () -> Unit,
    onCloseSolvabilityInfo: () -> Unit,
    onOpenAbout: () -> Unit,
    onCloseAbout: () -> Unit,
) {
    val foundationBounds = remember { mutableStateMapOf<Int, Rect>() }
    val tableauBounds = remember { mutableStateMapOf<Int, Rect>() }
    var activeDrag by remember { mutableStateOf<DragSession?>(null) }
    LaunchedEffect(state.dealGeneration) {
        activeDrag = null
    }
    var rootOffset by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current

    // Card tracking for fluid flight animations
    val lastCardPosInRoot = remember { HashMap<Int, Offset>() }
    val dragDropOriginById = remember { HashMap<Int, Offset>() }
    val stockOriginInRoot = remember { mutableStateOf<Offset?>(null) }
    val wasteOriginInRoot = remember { mutableStateOf<Offset?>(null) }
    val previousBoardSnapshots = remember { HashMap<Int, CardSnapshot>() }
    val previousWasteSnapshot = remember { mutableStateOf<List<Card>>(emptyList()) }
    val underlayWasteCards = remember { mutableStateOf<List<Card>>(emptyList()) }
    val previousDealGen = remember { mutableStateOf(state.dealGeneration) }
    val activeFlights = remember { mutableStateMapOf<Int, FlightAnimationState>() }
    var committedStepPlan by remember { mutableStateOf<FlightStepPlan?>(null) }
    val nextFlightOrder = remember { mutableLongStateOf(0L) }
    var currentCardWidth by remember { mutableStateOf(48.dp) }
    var currentCardHeight by remember { mutableStateOf(67.dp) }
    var currentWasteFanFraction by remember { mutableFloatStateOf(0.42f) }

    // Victory celebration delay so the bouncing card waterfall shines before showing stats
    var showWinDialog by remember(state.dealGeneration) { mutableStateOf(false) }
    LaunchedEffect(state.outcome, state.dealGeneration) {
        if (state.outcome == GameOutcome.WON) {
            showWinDialog = false
            delay(1750L)
            showWinDialog = true
        } else {
            showWinDialog = false
        }
    }

    // Deal cascade animation when starting a fresh deal or replaying
    val dealCascadeAnim = remember { Animatable(1f) }
    LaunchedEffect(state.dealGeneration) {
        if (state.dealGeneration > 0) {
            dealCascadeAnim.snapTo(0f)
            dealCascadeAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
            )
        }
    }

    // Compute newly moved cards purely during composition so WasteSlot / Tableau hide them on Frame 0 (zero flash)
    val currentSnapshots = remember(state.board) { buildBoardSnapshotMap(state.board) }
    val stepPlan = remember(state.board, state.dealGeneration) {
        val visibleWasteCount = if (state.board.drawMode.count == 3) {
            minOf(3, state.board.waste.size)
        } else {
            minOf(1, state.board.waste.size)
        }
        val wasteStartIdx = (state.board.waste.size - visibleWasteCount).coerceAtLeast(0)
        val visibleWasteList = if (state.board.waste.isEmpty()) {
            emptyList()
        } else {
            state.board.waste.subList(wasteStartIdx, state.board.waste.size)
        }
        val visibleWasteIds = visibleWasteList.map { it.id }.toHashSet()

        val plan = if (previousDealGen.value != state.dealGeneration) {
            previousDealGen.value = state.dealGeneration
            underlayWasteCards.value = emptyList()
            FlightStepPlan(
                clearAllExisting = true,
                staleIdsToRemove = emptySet(),
                newFlights = emptyList(),
                newIds = emptySet(),
            )
        } else if (previousBoardSnapshots.isNotEmpty()) {
            val staleIds = activeFlights.keys.filterTo(HashSet()) { id ->
                val loc = currentSnapshots[id]?.location
                loc == null || loc == PileLocation.Stock || (loc == PileLocation.Waste && id !in visibleWasteIds)
            }

            val movedIds = ArrayList<Int>()
            for ((id, newSnap) in currentSnapshots) {
                val oldSnap = previousBoardSnapshots[id] ?: continue
                if (oldSnap.location != newSnap.location && newSnap.location != PileLocation.Stock) {
                    if (newSnap.location == PileLocation.Waste && id !in visibleWasteIds) continue
                    movedIds.add(id)
                }
            }

            if (movedIds.size > 14) {
                underlayWasteCards.value = emptyList()
                FlightStepPlan(
                    clearAllExisting = true,
                    staleIdsToRemove = staleIds,
                    newFlights = emptyList(),
                    newIds = emptySet(),
                )
            } else {
                val isFastAuto = state.isAutoCompleting || state.lastMoveWasAuto
                val stdDurationMs = when {
                    state.isAutoCompleting -> 75
                    state.lastMoveWasAuto -> 90
                    else -> 150
                }
                val stdArcLiftDp = if (isFastAuto) 9f else 13f

                // Separate Stock -> Waste draws so we can stagger Draw-3 realistically
                val stockToWasteMoves = movedIds.filter { id ->
                    previousBoardSnapshots[id]?.location == PileLocation.Stock &&
                        currentSnapshots[id]?.location == PileLocation.Waste
                }.sortedBy { id ->
                    state.board.waste.indexOfFirst { it.id == id }
                }
                val otherMoves = movedIds.filter { it !in stockToWasteMoves }

                if (stockToWasteMoves.isNotEmpty()) {
                    underlayWasteCards.value = previousWasteSnapshot.value
                } else if (visibleWasteList != previousWasteSnapshot.value) {
                    underlayWasteCards.value = emptyList()
                }

                val newFlights = ArrayList<FlightAnimationState>(movedIds.size)
                val fanOffsetPx = with(density) { (currentCardWidth * currentWasteFanFraction).toPx() }
                val stockStart = stockOriginInRoot.value
                val wasteOrigin = wasteOriginInRoot.value

                stockToWasteMoves.forEachIndexed { idx, id ->
                    val oldSnap = previousBoardSnapshots[id] ?: return@forEachIndexed
                    val cardObj = findCardById(state.board, id) ?: return@forEachIndexed
                    val wasteIdx = state.board.waste.indexOfFirst { it.id == id }
                    val slotInFan = (wasteIdx - wasteStartIdx).coerceAtLeast(0)
                    val preTarget = wasteOrigin?.let { it + Offset(fanOffsetPx * slotInFan, 0f) }
                    if (stockStart != null) {
                        val isMultiDraw = stockToWasteMoves.size > 1
                        newFlights.add(
                            FlightAnimationState(
                                card = cardObj,
                                orderIndex = nextFlightOrder.longValue++,
                                startOffsetInRoot = stockStart,
                                targetOffsetInRoot = mutableStateOf(preTarget),
                                fromFaceUp = oldSnap.faceUp,
                                cardWidth = currentCardWidth,
                                cardHeight = currentCardHeight,
                                durationMs = if (isMultiDraw) 195 else 160,
                                arcLiftDp = if (isMultiDraw) 11f else 13f,
                                startDelayMs = if (isMultiDraw) idx * 45L else 0L,
                                initialTiltDeg = if (isMultiDraw) (-6.5f + idx * 2.5f) else -3f,
                            )
                        )
                    }
                }

                for (id in otherMoves) {
                    val oldSnap = previousBoardSnapshots[id] ?: continue
                    val startOffset = dragDropOriginById.remove(id) ?: lastCardPosInRoot[id]
                    if (startOffset != null) {
                        val cardObj = findCardById(state.board, id)
                        if (cardObj != null) {
                            newFlights.add(
                                FlightAnimationState(
                                    card = cardObj,
                                    orderIndex = nextFlightOrder.longValue++,
                                    startOffsetInRoot = startOffset,
                                    fromFaceUp = oldSnap.faceUp,
                                    cardWidth = currentCardWidth,
                                    cardHeight = currentCardHeight,
                                    durationMs = stdDurationMs,
                                    arcLiftDp = stdArcLiftDp,
                                )
                            )
                        }
                    }
                }

                FlightStepPlan(
                    clearAllExisting = false,
                    staleIdsToRemove = staleIds,
                    newFlights = newFlights,
                    newIds = newFlights.map { it.card.id }.toSet(),
                )
            }
        } else {
            FlightStepPlan(
                clearAllExisting = false,
                staleIdsToRemove = emptySet(),
                newFlights = emptyList(),
                newIds = emptySet(),
            )
        }

        previousBoardSnapshots.clear()
        previousBoardSnapshots.putAll(currentSnapshots)
        previousWasteSnapshot.value = visibleWasteList
        plan
    }

    // Commit newly scheduled flights into activeFlights post-composition
    LaunchedEffect(stepPlan) {
        if (stepPlan.clearAllExisting) {
            activeFlights.clear()
        } else {
            for (staleId in stepPlan.staleIdsToRemove) {
                activeFlights.remove(staleId)
            }
        }
        for (flight in stepPlan.newFlights) {
            activeFlights[flight.card.id] = flight
        }
        committedStepPlan = stepPlan
    }

    // Include pending newIds on Frame 0 before LaunchedEffect(stepPlan) commits, then track activeFlights only
    val effectiveFlyingIds = if (committedStepPlan !== stepPlan) {
        if (stepPlan.clearAllExisting) {
            emptySet()
        } else {
            (activeFlights.keys - stepPlan.staleIdsToRemove + stepPlan.newIds).toSet()
        }
    } else {
        activeFlights.keys.toSet()
    }

    // Drive each active flight animation cleanly with key(cardId, flight) + try/finally cleanup
    val orderedFlights = activeFlights.values.sortedBy { it.orderIndex }
    for (flight in orderedFlights) {
        val cardId = flight.card.id
        key(cardId, flight.orderIndex) {
            LaunchedEffect(cardId, flight.orderIndex) {
                try {
                    if (flight.startDelayMs > 0L) {
                        delay(flight.startDelayMs)
                    }
                    flight.hasStarted.value = true
                    val target = flight.targetOffsetInRoot.value ?: withTimeoutOrNull(120L) {
                        snapshotFlow { flight.targetOffsetInRoot.value }.first { it != null }
                    }
                    if (target != null && (target - flight.startOffsetInRoot).getDistance() >= 6f) {
                        flight.progress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = flight.durationMs,
                                easing = CubicBezierEasing(0.18f, 0.92f, 0.28f, 1.0f),
                            ),
                        )
                    }
                } finally {
                    if (activeFlights[cardId] === flight) {
                        activeFlights.remove(cardId)
                    }
                }
            }
        }
    }

    fun reportCardPosition(cardId: Int, rootPos: Offset) {
        lastCardPosInRoot[cardId] = rootPos
        val flight = activeFlights[cardId]
        if (flight != null && flight.targetOffsetInRoot.value == null) {
            flight.targetOffsetInRoot.value = rootPos
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootOffset = it.positionInRoot() }
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(EmeraldFeltCenter, EmeraldFeltEdge),
                        center = Offset(size.width * 0.5f, size.height * 0.35f),
                        radius = maxOf(size.width, size.height) * 0.9f,
                    )
                )
            }
    ) {
        // Large runic Final Fantasy-inspired SA Crest printed into the emerald felt
        FeltRunicEmblem(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 90.dp),
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
        ) {
            val isLandscape = maxWidth > maxHeight
            val horizontalSpacing = if (isLandscape) 6.dp else 3.dp

            Column(modifier = Modifier.fillMaxSize()) {
                // Unified Top Menu Bar (no End button, all controls visible at top)
                TopUnifiedMenu(
                    state = state,
                    isLandscape = isLandscape,
                    onNewDeal = onNewDeal,
                    onUndo = onUndo,
                    onHint = onHint,
                    onAutoComplete = onAutoComplete,
                    onToggleWinnableOnly = onToggleWinnableOnly,
                    onToggleDrawMode = onToggleDrawMode,
                    onOpenSolvabilityInfo = onOpenSolvabilityInfo,
                    onOpenAbout = onOpenAbout,
                )

                // Dead-end alert with direct Undo and Redeal Same Hand buttons
                AnimatedVisibility(
                    visible = state.dealSolvability == DealSolvability.WINNABLE &&
                        state.boardSolvability == BoardSolvability.DEAD_END &&
                        state.board.moves > 0,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RoseUnwinnableBg.copy(alpha = 0.95f),
                        border = BorderStroke(1.dp, RoseUnwinnable.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("dead_end_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = RoseUnwinnable,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Dead end — winnable deal",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AmanoIvoryTop,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (state.canUndo) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = EmeraldSurfaceElevated,
                                        border = BorderStroke(1.dp, EmeraldStroke),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(onClick = onUndo)
                                            .testTag("dead_end_undo_button"),
                                    ) {
                                        Text(
                                            text = "Undo",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = AmanoIvoryTop,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ChampagneGold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onReplayDeal)
                                        .testTag("dead_end_redeal_button"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Replay,
                                            contentDescription = null,
                                            tint = EmeraldDeep,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "Redeal",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = EmeraldDeep,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Playing Table Area
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = if (isLandscape) 8.dp else 4.dp, vertical = 4.dp)
                ) {
                    val tableMaxW = this@BoxWithConstraints.maxWidth
                    val tableMaxH = this@BoxWithConstraints.maxHeight

                    val onEndDragHandler = {
                        val drag = activeDrag
                        activeDrag = null
                        if (drag != null) {
                            val currentDropPos = drag.originInRoot + drag.dragOffset
                            val cardWpx = with(density) { drag.cardWidth.toPx() }
                            val cardHpx = with(density) { drag.cardHeight.toPx() }
                            val stepPx = with(density) { (drag.cardHeight * 0.38f).toPx() }
                            val dropRect = Rect(
                                offset = currentDropPos,
                                size = androidx.compose.ui.geometry.Size(cardWpx, cardHpx),
                            )
                            val target = findBestDropTarget(
                                dropRect = dropRect,
                                fromLocation = drag.fromLocation,
                                foundationBounds = foundationBounds,
                                tableauBounds = tableauBounds,
                            )
                            if (target != null) {
                                drag.cards.forEachIndexed { idx, c ->
                                    dragDropOriginById[c.id] = currentDropPos + Offset(0f, idx * stepPx)
                                }
                                val moved = onDragDrop(drag.fromLocation, drag.cardIndex, target)
                                if (!moved) {
                                    drag.cards.forEach { dragDropOriginById.remove(it.id) }
                                }
                            }
                        }
                    }

                    if (!isLandscape) {
                        val wasteFanFraction = 0.42f
                        val cardWidth = ((tableMaxW - horizontalSpacing * 6) / 7f).coerceAtMost(92.dp)
                        val cardHeight = cardWidth / 0.714f
                        currentCardWidth = cardWidth
                        currentCardHeight = cardHeight
                        currentWasteFanFraction = wasteFanFraction

                        Column(modifier = Modifier.fillMaxSize()) {
                            TopPilesRow(
                                board = state.board,
                                hintMove = state.hintMove,
                                cardWidth = cardWidth,
                                cardHeight = cardHeight,
                                horizontalSpacing = horizontalSpacing,
                                wasteFanFraction = wasteFanFraction,
                                activeDrag = activeDrag,
                                flyingIds = effectiveFlyingIds,
                                underlayWasteCards = underlayWasteCards.value,
                                onStockPositioned = { stockOriginInRoot.value = it },
                                onWastePositioned = { wasteOriginInRoot.value = it },
                                onCardPositioned = ::reportCardPosition,
                                onStockTap = onStockTap,
                                onCardTap = onCardTap,
                                onFoundationPositioned = { idx, rect -> foundationBounds[idx] = rect },
                                onStartDrag = { session -> activeDrag = session },
                                onUpdateDrag = { delta ->
                                    activeDrag = activeDrag?.let { it.copy(dragOffset = it.dragOffset + delta) }
                                },
                                onEndDrag = onEndDragHandler,
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .navigationBarsPadding()
                                    .padding(bottom = 12.dp)
                            ) {
                                TableauColumnsRow(
                                    board = state.board,
                                    hintMove = state.hintMove,
                                    cardWidth = cardWidth,
                                    cardHeight = cardHeight,
                                    horizontalSpacing = horizontalSpacing,
                                    dealCascadeProgress = dealCascadeAnim.value,
                                    activeDrag = activeDrag,
                                    flyingIds = effectiveFlyingIds,
                                    onCardPositioned = ::reportCardPosition,
                                    onTableauPositioned = { col, rect -> tableauBounds[col] = rect },
                                    onCardTap = onCardTap,
                                    onStartDrag = { session -> activeDrag = session },
                                    onUpdateDrag = { delta ->
                                        activeDrag = activeDrag?.let { it.copy(dragOffset = it.dragOffset + delta) }
                                    },
                                    onEndDrag = onEndDragHandler,
                                )
                            }
                        }
                    } else {
                        val dockSpacing = 6.dp
                        val wasteFanFraction = 0.38f
                        val dockExtraUnits = if (state.board.drawMode == DrawMode.DRAW_THREE) wasteFanFraction * 2f else 0f
                        val maxCardFromHeight = ((tableMaxH - dockSpacing * 2 - 8.dp) / 3f) * 0.714f
                        val maxCardFromWidth = (tableMaxW - horizontalSpacing * 6 - dockSpacing - 20.dp) / (9f + dockExtraUnits)
                        val cardWidth = minOf(maxCardFromHeight, maxCardFromWidth).coerceIn(42.dp, 88.dp)
                        val cardHeight = cardWidth / 0.714f
                        currentCardWidth = cardWidth
                        currentCardHeight = cardHeight
                        currentWasteFanFraction = wasteFanFraction

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            LandscapeLeftDock(
                                board = state.board,
                                hintMove = state.hintMove,
                                cardWidth = cardWidth,
                                cardHeight = cardHeight,
                                spacing = dockSpacing,
                                wasteFanFraction = wasteFanFraction,
                                activeDrag = activeDrag,
                                flyingIds = effectiveFlyingIds,
                                underlayWasteCards = underlayWasteCards.value,
                                onStockPositioned = { stockOriginInRoot.value = it },
                                onWastePositioned = { wasteOriginInRoot.value = it },
                                onCardPositioned = ::reportCardPosition,
                                onStockTap = onStockTap,
                                onCardTap = onCardTap,
                                onFoundationPositioned = { idx, rect -> foundationBounds[idx] = rect },
                                onStartDrag = { session -> activeDrag = session },
                                onUpdateDrag = { delta ->
                                    activeDrag = activeDrag?.let { it.copy(dragOffset = it.dragOffset + delta) }
                                },
                                onEndDrag = onEndDragHandler,
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                                    .padding(bottom = 10.dp)
                            ) {
                                TableauColumnsRow(
                                    board = state.board,
                                    hintMove = state.hintMove,
                                    cardWidth = cardWidth,
                                    cardHeight = cardHeight,
                                    horizontalSpacing = horizontalSpacing,
                                    dealCascadeProgress = dealCascadeAnim.value,
                                    activeDrag = activeDrag,
                                    flyingIds = effectiveFlyingIds,
                                    onCardPositioned = ::reportCardPosition,
                                    onTableauPositioned = { col, rect -> tableauBounds[col] = rect },
                                    onCardTap = onCardTap,
                                    onStartDrag = { session -> activeDrag = session },
                                    onUpdateDrag = { delta ->
                                        activeDrag = activeDrag?.let { it.copy(dragOffset = it.dragOffset + delta) }
                                    },
                                    onEndDrag = onEndDragHandler,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Flying card overlay (strict peel Z-order + parabolic arc + tilt + mid-air flip)
        for (flight in orderedFlights) {
            if (!flight.hasStarted.value) continue
            val targetRoot = flight.targetOffsetInRoot.value ?: continue
            key(flight.card.id, flight.orderIndex) {
                val t = flight.progress.value
                val startRel = flight.startOffsetInRoot - rootOffset
                val endRel = targetRoot - rootOffset
                val arcLiftPx = with(density) { (sin(t * PI).toFloat() * flight.arcLiftDp).dp.toPx() }
                val currentOffset = Offset(
                    x = startRel.x + (endRel.x - startRel.x) * t,
                    y = startRel.y + (endRel.y - startRel.y) * t - arcLiftPx,
                )
                val flightScale = 1f + sin(t * PI).toFloat() * 0.055f
                val flipRotation = when {
                    !flight.fromFaceUp && flight.card.faceUp -> 180f * (1f - t)
                    flight.fromFaceUp && !flight.card.faceUp -> 180f * t
                    flight.card.faceUp -> 0f
                    else -> 180f
                }
                val tiltZ = flight.initialTiltDeg * (1f - t)

                PlayingCardView(
                    card = flight.card,
                    cardWidth = flight.cardWidth,
                    isElevated = true,
                    overrideRotationY = flipRotation,
                    modifier = Modifier
                        .offset { IntOffset(currentOffset.x.roundToInt(), currentOffset.y.roundToInt()) }
                        .graphicsLayer {
                            scaleX = flightScale
                            scaleY = flightScale
                            rotationZ = tiltZ
                        }
                        .width(flight.cardWidth)
                        .height(flight.cardHeight),
                )
            }
        }

        // Dragging overlay card stack
        activeDrag?.let { drag ->
            val relOffset = drag.originInRoot - rootOffset + drag.dragOffset
            val stepPx = with(density) { (drag.cardHeight * 0.38f).toPx() }
            Box(
                modifier = Modifier.offset {
                    IntOffset(relOffset.x.roundToInt(), relOffset.y.roundToInt())
                }
            ) {
                drag.cards.forEachIndexed { idx, card ->
                    PlayingCardView(
                        card = card,
                        cardWidth = drag.cardWidth,
                        isElevated = true,
                        modifier = Modifier
                            .offset { IntOffset(0, (idx * stepPx).roundToInt()) }
                            .width(drag.cardWidth)
                            .height(drag.cardHeight),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = state.isGeneratingDeal,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(EmeraldDeep.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = EmeraldSurface,
                    border = BorderStroke(1.2.dp, ChampagneGold.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        CircularProgressIndicator(
                            color = ChampagneGoldBright,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = "Finding winnable hand…",
                            style = MaterialTheme.typography.titleMedium,
                            color = AmanoIvoryTop,
                        )
                    }
                }
            }
        }
        // Victory Waterfall & Gold Fireworks Celebration
        if (state.outcome == GameOutcome.WON) {
            VictoryCelebrationOverlay(
                foundationBounds = foundationBounds,
                rootOffset = rootOffset,
                cardWidth = currentCardWidth,
                cardHeight = currentCardHeight,
                showBanner = !showWinDialog,
                onTapToFinish = { showWinDialog = true },
            )
        }
    }

    val shouldShowOutcomeDialog = when (state.outcome) {
        null -> false
        GameOutcome.WON -> showWinDialog
        else -> true
    }

    if (shouldShowOutcomeDialog && state.outcome != null) {
        OutcomeDialog(
            outcome = state.outcome,
            dealSolvability = state.dealSolvability,
            score = state.board.score,
            moves = state.board.moves,
            elapsedSeconds = state.elapsedSeconds,
            canUndo = state.canUndo,
            winnableOnlyEnabled = state.preferences.winnableOnly,
            onReplayDeal = onReplayDeal,
            onNewDeal = onNewDeal,
            onUndo = onUndo,
            onEnableWinnableOnlyAndDeal = {
                onToggleWinnableOnly(true)
                onNewDeal()
            },
        )
    }

    if (state.showSolvabilityDialog) {
        SolvabilityInfoDialog(
            dealSolvability = state.dealSolvability,
            boardSolvability = state.boardSolvability,
            winnableOnly = state.preferences.winnableOnly,
            stats = state.preferences.stats,
            onDismiss = onCloseSolvabilityInfo,
            onToggleWinnableOnly = onToggleWinnableOnly,
        )
    }

    if (state.showAboutDialog) {
        AboutDialog(
            onDismiss = onCloseAbout,
        )
    }
}

@Composable
private fun TopUnifiedMenu(
    state: SolitaireUiState,
    isLandscape: Boolean,
    onNewDeal: () -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onAutoComplete: () -> Unit,
    onToggleWinnableOnly: (Boolean) -> Unit,
    onToggleDrawMode: () -> Unit,
    onOpenSolvabilityInfo: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val dealStatus = state.dealSolvability
    val (statusText, statusColor, statusBg, statusIcon) = when (dealStatus) {
        DealSolvability.ANALYZING -> Quad(
            stringResource(R.string.status_analyzing),
            AmberAnalyzing,
            EmeraldSurface,
            Icons.Rounded.AutoAwesome,
        )
        DealSolvability.WINNABLE -> Quad(
            stringResource(R.string.status_winnable),
            EmeraldWinnable,
            EmeraldWinnableBg,
            Icons.Rounded.CheckCircle,
        )
        DealSolvability.UNWINNABLE -> Quad(
            stringResource(R.string.status_unwinnable),
            RoseUnwinnable,
            RoseUnwinnableBg,
            Icons.Rounded.Dangerous,
        )
    }

    Surface(
        color = EmeraldDeep.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, EmeraldStroke.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("top_menu_bar"),
    ) {
        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SaSignatureBrandChip(onClick = onOpenAbout)
                SolvabilityPill(statusText, statusColor, statusBg, statusIcon, onOpenSolvabilityInfo)
                MetricBadge("${state.board.score} pts · ${state.board.moves} mv · ${formatElapsed(state.elapsedSeconds)}")
                TopMenuButton(
                    icon = Icons.Rounded.Shuffle,
                    label = stringResource(R.string.action_new_deal),
                    enabled = !state.isAutoCompleting,
                    tint = ChampagneGoldBright,
                    testTag = "new_deal_button",
                    onClick = onNewDeal,
                )
                TopMenuButton(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    label = stringResource(R.string.action_undo),
                    enabled = state.canUndo && !state.isAutoCompleting,
                    tint = AmanoIvoryTop,
                    testTag = "undo_button",
                    onClick = onUndo,
                )
                TopMenuButton(
                    icon = Icons.Rounded.Lightbulb,
                    label = stringResource(R.string.action_hint),
                    enabled = !state.isAutoCompleting,
                    tint = AmanoIvoryTop,
                    testTag = "hint_button",
                    onClick = onHint,
                )
                if (state.board.canAutoComplete) {
                    TopMenuButton(
                        icon = Icons.Rounded.AutoAwesome,
                        label = stringResource(R.string.action_auto_complete),
                        enabled = !state.isAutoCompleting,
                        tint = ChampagneGoldBright,
                        highlighted = true,
                        testTag = "auto_complete_button",
                        onClick = onAutoComplete,
                    )
                }
                DrawModePill(state.preferences.drawMode, onToggleDrawMode)
                WinnableOnlyPill(state.preferences.winnableOnly, onToggleWinnableOnly)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SaSignatureBrandChip(onClick = onOpenAbout)
                    MetricBadge(
                        text = "${state.board.score} pts · ${state.board.moves} mv · ${formatElapsed(state.elapsedSeconds)}"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TopMenuButton(
                        icon = Icons.Rounded.Shuffle,
                        label = "New Deal",
                        enabled = !state.isAutoCompleting,
                        tint = ChampagneGoldBright,
                        testTag = "new_deal_button",
                        modifier = Modifier.weight(1f),
                        onClick = onNewDeal,
                    )
                    TopMenuButton(
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        label = "Undo",
                        enabled = state.canUndo && !state.isAutoCompleting,
                        tint = AmanoIvoryTop,
                        testTag = "undo_button",
                        modifier = Modifier.weight(1f),
                        onClick = onUndo,
                    )
                    TopMenuButton(
                        icon = Icons.Rounded.Lightbulb,
                        label = "Hint",
                        enabled = !state.isAutoCompleting,
                        tint = AmanoIvoryTop,
                        testTag = "hint_button",
                        modifier = Modifier.weight(1f),
                        onClick = onHint,
                    )
                    if (state.board.canAutoComplete) {
                        TopMenuButton(
                            icon = Icons.Rounded.AutoAwesome,
                            label = "Finish",
                            enabled = !state.isAutoCompleting,
                            tint = ChampagneGoldBright,
                            highlighted = true,
                            testTag = "auto_complete_button",
                            modifier = Modifier.weight(1f),
                            onClick = onAutoComplete,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SolvabilityPill(statusText, statusColor, statusBg, statusIcon, onOpenSolvabilityInfo)
                    DrawModePill(
                        drawMode = state.preferences.drawMode,
                        onToggle = onToggleDrawMode,
                    )
                    WinnableOnlyPill(
                        enabled = state.preferences.winnableOnly,
                        onToggle = onToggleWinnableOnly,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SaSignatureBrandChip(onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = EmeraldSurfaceElevated.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.42f)),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag("about_button"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("sa_brand_header"),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_sa_signature_gold),
                contentDescription = "SA signature",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = "Solitaire",
                fontFamily = PlayfairDisplayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = ChampagneGoldBright,
                maxLines = 1,
            )
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = stringResource(R.string.action_about),
                tint = ChampagneGold.copy(alpha = 0.85f),
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun SolvabilityPill(
    text: String,
    color: Color,
    bg: Color,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.2.dp, color.copy(alpha = 0.8f)),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag("solvability_badge"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, contentDescription = text, tint = color, modifier = Modifier.size(15.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MetricBadge(text: String) {
    Text(
        text = text,
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        color = AmanoIvoryTop.copy(alpha = 0.92f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun TopMenuButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    tint: Color,
    highlighted: Boolean = false,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val contentColor = if (enabled) tint else AmanoIvoryTop.copy(alpha = 0.32f)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) ChampagneGold.copy(alpha = 0.22f) else EmeraldSurfaceElevated,
        border = BorderStroke(
            1.dp,
            if (highlighted) ChampagneGoldBright else EmeraldStroke.copy(alpha = 0.85f),
        ),
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DrawModePill(
    drawMode: DrawMode,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = EmeraldSurfaceElevated,
        border = BorderStroke(1.dp, EmeraldStroke),
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .minimumInteractiveComponentSize()
            .testTag("draw_mode_toggle"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = drawMode.label,
                style = MaterialTheme.typography.labelMedium,
                color = ChampagneGoldBright,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun WinnableOnlyPill(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (enabled) EmeraldWinnableBg else EmeraldSurfaceElevated,
        border = BorderStroke(1.2.dp, if (enabled) EmeraldWinnable else EmeraldStroke),
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onToggle(!enabled) }
            .minimumInteractiveComponentSize()
            .testTag("winnable_only_toggle"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = if (enabled) EmeraldWinnable else AmanoIvoryTop.copy(alpha = 0.68f),
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (enabled) "Winnable Only: ON" else "Winnable Only: OFF",
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) EmeraldWinnable else AmanoIvoryTop.copy(alpha = 0.88f),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun TopPilesRow(
    board: SolitaireBoard,
    hintMove: SolitaireMove?,
    cardWidth: Dp,
    cardHeight: Dp,
    horizontalSpacing: Dp,
    wasteFanFraction: Float,
    activeDrag: DragSession?,
    flyingIds: Set<Int>,
    underlayWasteCards: List<Card>,
    onStockPositioned: (Offset) -> Unit,
    onWastePositioned: (Offset) -> Unit,
    onCardPositioned: (Int, Offset) -> Unit,
    onStockTap: () -> Unit,
    onCardTap: (PileLocation, Int) -> Unit,
    onFoundationPositioned: (Int, Rect) -> Unit,
    onStartDrag: (DragSession) -> Unit,
    onUpdateDrag: (Offset) -> Unit,
    onEndDrag: () -> Unit,
) {
    val wasteExtraWidth = if (board.drawMode == DrawMode.DRAW_THREE) {
        cardWidth * (wasteFanFraction * 2f)
    } else {
        0.dp
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Top,
    ) {
        StockSlot(board, hintMove, cardWidth, cardHeight, onStockPositioned, onStockTap)
        WasteSlot(
            board, hintMove, cardWidth, cardHeight, wasteFanFraction, activeDrag, flyingIds, underlayWasteCards,
            onWastePositioned, onCardPositioned, onCardTap, onStartDrag, onUpdateDrag, onEndDrag,
        )
        Spacer(modifier = Modifier.width((cardWidth - wasteExtraWidth).coerceAtLeast(0.dp)))
        for (fIdx in 0 until 4) {
            FoundationSlot(
                fIdx = fIdx,
                board = board,
                hintMove = hintMove,
                cardWidth = cardWidth,
                cardHeight = cardHeight,
                activeDrag = activeDrag,
                flyingIds = flyingIds,
                onCardPositioned = onCardPositioned,
                onPositioned = { rect -> onFoundationPositioned(fIdx, rect) },
                onCardTap = onCardTap,
                onStartDrag = onStartDrag,
                onUpdateDrag = onUpdateDrag,
                onEndDrag = onEndDrag,
            )
        }
    }
}

@Composable
private fun LandscapeLeftDock(
    board: SolitaireBoard,
    hintMove: SolitaireMove?,
    cardWidth: Dp,
    cardHeight: Dp,
    spacing: Dp,
    wasteFanFraction: Float,
    activeDrag: DragSession?,
    flyingIds: Set<Int>,
    underlayWasteCards: List<Card>,
    onStockPositioned: (Offset) -> Unit,
    onWastePositioned: (Offset) -> Unit,
    onCardPositioned: (Int, Offset) -> Unit,
    onStockTap: () -> Unit,
    onCardTap: (PileLocation, Int) -> Unit,
    onFoundationPositioned: (Int, Rect) -> Unit,
    onStartDrag: (DragSession) -> Unit,
    onUpdateDrag: (Offset) -> Unit,
    onEndDrag: () -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
            StockSlot(board, hintMove, cardWidth, cardHeight, onStockPositioned, onStockTap)
            WasteSlot(
                board, hintMove, cardWidth, cardHeight, wasteFanFraction, activeDrag, flyingIds, underlayWasteCards,
                onWastePositioned, onCardPositioned, onCardTap, onStartDrag, onUpdateDrag, onEndDrag,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
            for (fIdx in 0..1) {
                FoundationSlot(
                    fIdx = fIdx,
                    board = board,
                    hintMove = hintMove,
                    cardWidth = cardWidth,
                    cardHeight = cardHeight,
                    activeDrag = activeDrag,
                    flyingIds = flyingIds,
                    onCardPositioned = onCardPositioned,
                    onPositioned = { rect -> onFoundationPositioned(fIdx, rect) },
                    onCardTap = onCardTap,
                    onStartDrag = onStartDrag,
                    onUpdateDrag = onUpdateDrag,
                    onEndDrag = onEndDrag,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
            for (fIdx in 2..3) {
                FoundationSlot(
                    fIdx = fIdx,
                    board = board,
                    hintMove = hintMove,
                    cardWidth = cardWidth,
                    cardHeight = cardHeight,
                    activeDrag = activeDrag,
                    flyingIds = flyingIds,
                    onCardPositioned = onCardPositioned,
                    onPositioned = { rect -> onFoundationPositioned(fIdx, rect) },
                    onCardTap = onCardTap,
                    onStartDrag = onStartDrag,
                    onUpdateDrag = onUpdateDrag,
                    onEndDrag = onEndDrag,
                )
            }
        }
    }
}

@Composable
private fun StockSlot(
    board: SolitaireBoard,
    hintMove: SolitaireMove?,
    cardWidth: Dp,
    cardHeight: Dp,
    onStockPositioned: (Offset) -> Unit,
    onStockTap: () -> Unit,
) {
    val isHintStock = hintMove is SolitaireMove.DrawOrRecycleStock
    Box(
        modifier = Modifier
            .width(cardWidth)
            .height(cardHeight)
            .onGloballyPositioned { onStockPositioned(it.positionInRoot()) }
            .clickable(onClick = onStockTap)
            .testTag("stock_pile"),
    ) {
        if (board.stock.isEmpty()) {
            EmptySlotView(
                isStockEmpty = true,
                isHighlightedTarget = isHintStock,
                cardWidth = cardWidth,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            PlayingCardView(
                card = board.stock.last().copy(faceUp = false),
                cardWidth = cardWidth,
                isHinted = isHintStock,
                overrideRotationY = 180f,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(EmeraldDeep.copy(alpha = 0.9f))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = board.stock.size.toString(),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = ChampagneGoldBright,
                )
            }
        }
    }
}

@Composable
private fun WasteSlot(
    board: SolitaireBoard,
    hintMove: SolitaireMove?,
    cardWidth: Dp,
    cardHeight: Dp,
    fanFraction: Float,
    activeDrag: DragSession?,
    flyingIds: Set<Int>,
    underlayWasteCards: List<Card>,
    onWastePositioned: (Offset) -> Unit,
    onCardPositioned: (Int, Offset) -> Unit,
    onCardTap: (PileLocation, Int) -> Unit,
    onStartDrag: (DragSession) -> Unit,
    onUpdateDrag: (Offset) -> Unit,
    onEndDrag: () -> Unit,
) {
    val isHintWaste = hintMove is SolitaireMove.WasteToFoundation || hintMove is SolitaireMove.WasteToTableau
    val fanOffset = cardWidth * fanFraction
    val slotReservedWidth = if (board.drawMode == DrawMode.DRAW_THREE) {
        cardWidth + fanOffset * 2
    } else {
        cardWidth
    }

    Box(
        modifier = Modifier
            .width(slotReservedWidth)
            .height(cardHeight)
            .onGloballyPositioned { onWastePositioned(it.positionInRoot()) }
            .testTag("waste_pile"),
    ) {
        if (board.waste.isEmpty()) {
            EmptySlotView(
                cardWidth = cardWidth,
                modifier = Modifier
                    .width(cardWidth)
                    .height(cardHeight)
                    .align(Alignment.TopStart),
            )
        } else {
            val visibleCount = if (board.drawMode == DrawMode.DRAW_THREE) minOf(3, board.waste.size) else 1
            val startIdx = board.waste.size - visibleCount
            val anyVisibleFlying = (startIdx until board.waste.size).any { board.waste[it].id in flyingIds }
            val topWasteCard = board.waste.lastOrNull()
            val isTopAway = topWasteCard != null && (
                (activeDrag?.fromLocation == PileLocation.Waste && activeDrag.cardIndex == board.waste.lastIndex) ||
                    topWasteCard.id in flyingIds
                )

            // Keep the previous visible waste pile rendered quietly underneath while new drawn cards fly in
            if (anyVisibleFlying && underlayWasteCards.isNotEmpty()) {
                underlayWasteCards.forEachIndexed { uIdx, uCard ->
                    if (uCard.id !in flyingIds) {
                        val isCoveredUnderlay = board.drawMode == DrawMode.DRAW_THREE && uIdx < underlayWasteCards.lastIndex
                        PlayingCardView(
                            card = uCard,
                            cardWidth = cardWidth,
                            sideFanExposedFraction = if (isCoveredUnderlay) fanFraction else null,
                            overrideRotationY = 0f,
                            modifier = Modifier
                                .offset(x = fanOffset * uIdx)
                                .width(cardWidth)
                                .height(cardHeight),
                        )
                    }
                }
            }

            for (i in startIdx until board.waste.size) {
                val card = board.waste[i]
                key(card.id) {
                    val isTop = i == board.waste.lastIndex
                    val isBeingDragged = isTop &&
                        activeDrag?.fromLocation == PileLocation.Waste &&
                        activeDrag.cardIndex == i
                    val isFlying = card.id in flyingIds
                    val offsetX = fanOffset * (i - startIdx)
                    val isCoveredInFan = board.drawMode == DrawMode.DRAW_THREE &&
                        !isTop &&
                        !(i == board.waste.lastIndex - 1 && isTopAway)

                    var cardOriginInRoot by remember { mutableStateOf(Offset.Zero) }
                    val cardModifier = Modifier
                        .offset(x = offsetX)
                        .width(cardWidth)
                        .height(cardHeight)
                        .alpha(if (isBeingDragged || isFlying) 0f else 1f)
                        .onGloballyPositioned {
                            val pos = it.positionInRoot()
                            cardOriginInRoot = pos
                            onCardPositioned(card.id, pos)
                        }
                        .then(
                            if (isTop) {
                                Modifier
                                    .pointerInput(card.id, i, board.waste.size) {
                                        detectTapGestures(
                                            onTap = { onCardTap(PileLocation.Waste, i) },
                                        )
                                    }
                                    .pointerInput(card.id, i, board.waste.size) {
                                        detectDragGestures(
                                            onDragStart = {
                                                onStartDrag(
                                                    DragSession(
                                                        fromLocation = PileLocation.Waste,
                                                        cardIndex = i,
                                                        cards = listOf(card),
                                                        originInRoot = cardOriginInRoot,
                                                        dragOffset = Offset.Zero,
                                                        cardWidth = cardWidth,
                                                        cardHeight = cardHeight,
                                                    )
                                                )
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                onUpdateDrag(dragAmount)
                                            },
                                            onDragEnd = onEndDrag,
                                            onDragCancel = onEndDrag,
                                        )
                                    }
                            } else Modifier
                        )

                    PlayingCardView(
                        card = card,
                        cardWidth = cardWidth,
                        isHinted = isTop && isHintWaste,
                        sideFanExposedFraction = if (isCoveredInFan) fanFraction else null,
                        overrideRotationY = 0f,
                        modifier = cardModifier,
                    )
                }
            }
        }
    }
}

@Composable
private fun FoundationSlot(
    fIdx: Int,
    board: SolitaireBoard,
    hintMove: SolitaireMove?,
    cardWidth: Dp,
    cardHeight: Dp,
    activeDrag: DragSession?,
    flyingIds: Set<Int>,
    onCardPositioned: (Int, Offset) -> Unit,
    onPositioned: (Rect) -> Unit,
    onCardTap: (PileLocation, Int) -> Unit,
    onStartDrag: (DragSession) -> Unit,
    onUpdateDrag: (Offset) -> Unit,
    onEndDrag: () -> Unit,
) {
    val pile = board.foundations[fIdx]
    val isHintTarget = (hintMove as? SolitaireMove.WasteToFoundation)?.foundationIndex == fIdx ||
        (hintMove as? SolitaireMove.TableauToFoundation)?.foundationIndex == fIdx

    Box(
        modifier = Modifier
            .width(cardWidth)
            .height(cardHeight)
            .onGloballyPositioned { onPositioned(it.boundsInRoot()) }
            .testTag("foundation_pile_$fIdx"),
    ) {
        if (pile.isEmpty()) {
            EmptySlotView(
                isFoundationAceSlot = true,
                isHighlightedTarget = isHintTarget,
                cardWidth = cardWidth,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val topIdx = pile.lastIndex
            val topCard = pile[topIdx]
            val isBeingDragged = activeDrag?.fromLocation == PileLocation.Foundation(fIdx)
            val isTopFlying = topCard.id in flyingIds

            // Show underlying card if top card is currently flying or being dragged
            val underlyingCard = if ((isBeingDragged || isTopFlying) && pile.size > 1) pile[topIdx - 1] else null

            if ((isBeingDragged || isTopFlying) && underlyingCard == null) {
                EmptySlotView(
                    isFoundationAceSlot = true,
                    isHighlightedTarget = isHintTarget,
                    cardWidth = cardWidth,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (underlyingCard != null) {
                PlayingCardView(
                    card = underlyingCard,
                    cardWidth = cardWidth,
                    overrideRotationY = 0f,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            var originInRoot by remember(topCard.id) { mutableStateOf(Offset.Zero) }
            PlayingCardView(
                card = topCard,
                cardWidth = cardWidth,
                isHinted = isHintTarget,
                overrideRotationY = 0f,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (isBeingDragged || isTopFlying) 0f else 1f)
                    .onGloballyPositioned {
                        val pos = it.positionInRoot()
                        originInRoot = pos
                        onCardPositioned(topCard.id, pos)
                    }
                    .pointerInput(topCard.id, pile.size) {
                        detectTapGestures(
                            onTap = { onCardTap(PileLocation.Foundation(fIdx), topIdx) },
                        )
                    }
                    .pointerInput(topCard.id, pile.size) {
                        detectDragGestures(
                            onDragStart = {
                                onStartDrag(
                                    DragSession(
                                        fromLocation = PileLocation.Foundation(fIdx),
                                        cardIndex = topIdx,
                                        cards = listOf(topCard),
                                        originInRoot = originInRoot,
                                        dragOffset = Offset.Zero,
                                        cardWidth = cardWidth,
                                        cardHeight = cardHeight,
                                    )
                                )
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onUpdateDrag(dragAmount)
                            },
                            onDragEnd = onEndDrag,
                            onDragCancel = onEndDrag,
                        )
                    },
            )
        }
    }
}

@Composable
private fun TableauColumnsRow(
    board: SolitaireBoard,
    hintMove: SolitaireMove?,
    cardWidth: Dp,
    cardHeight: Dp,
    horizontalSpacing: Dp,
    dealCascadeProgress: Float,
    activeDrag: DragSession?,
    flyingIds: Set<Int>,
    onCardPositioned: (Int, Offset) -> Unit,
    onTableauPositioned: (Int, Rect) -> Unit,
    onCardTap: (PileLocation, Int) -> Unit,
    onStartDrag: (DragSession) -> Unit,
    onUpdateDrag: (Offset) -> Unit,
    onEndDrag: () -> Unit,
) {
    val downStep = (cardHeight * 0.14f).coerceAtLeast(9.dp)
    val upStep = (cardHeight * 0.41f).coerceAtLeast(28.dp)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Top,
    ) {
        for (col in 0 until 7) {
            val cards = board.tableau[col]
            val isHintTarget = (hintMove as? SolitaireMove.WasteToTableau)?.toCol == col ||
                (hintMove as? SolitaireMove.TableauToTableau)?.toCol == col

            val offsets = remember(cards, downStep, upStep) {
                if (cards.isEmpty()) emptyList()
                else {
                    val list = ArrayList<Dp>(cards.size)
                    var y = 0.dp
                    for (i in cards.indices) {
                        list.add(y)
                        if (i < cards.lastIndex) {
                            y += if (cards[i].faceUp) upStep else downStep
                        }
                    }
                    list
                }
            }

            val totalColHeight = if (offsets.isEmpty()) cardHeight else offsets.last() + cardHeight

            Box(
                modifier = Modifier
                    .width(cardWidth)
                    .height(totalColHeight)
                    .onGloballyPositioned { onTableauPositioned(col, it.boundsInRoot()) }
                    .testTag("tableau_col_$col"),
            ) {
                if (cards.isEmpty()) {
                    EmptySlotView(
                        label = "K",
                        isHighlightedTarget = isHintTarget,
                        cardWidth = cardWidth,
                        modifier = Modifier
                            .width(cardWidth)
                            .height(cardHeight),
                    )
                } else {
                    cards.forEachIndexed { idx, card ->
                        key(card.id) {
                            val isDraggedCard = activeDrag?.fromLocation == PileLocation.Tableau(col) &&
                                idx >= activeDrag.cardIndex
                            val isFlying = card.id in flyingIds
                            val isHintSource = when (hintMove) {
                                is SolitaireMove.TableauToFoundation -> hintMove.fromCol == col && idx == cards.lastIndex
                                is SolitaireMove.TableauToTableau -> hintMove.fromCol == col && idx >= hintMove.startCardIndex
                                else -> false
                            }
                            val isTopHintTarget = idx == cards.lastIndex && isHintTarget

                            // Staggered deal cascade entrance
                            val colFraction = ((dealCascadeProgress - col * 0.05f) / 0.65f).coerceIn(0f, 1f)
                            val cascadeOffsetY = (-18f * (1f - colFraction)).dp

                            var originInRoot by remember { mutableStateOf(Offset.Zero) }
                            val interactiveModifier = if (card.faceUp) {
                                Modifier
                                    .pointerInput(col, idx, cards.size) {
                                        detectTapGestures(
                                            onTap = { onCardTap(PileLocation.Tableau(col), idx) },
                                        )
                                    }
                                    .pointerInput(col, idx, cards.size) {
                                        detectDragGestures(
                                            onDragStart = {
                                                onStartDrag(
                                                    DragSession(
                                                        fromLocation = PileLocation.Tableau(col),
                                                        cardIndex = idx,
                                                        cards = cards.subList(idx, cards.size),
                                                        originInRoot = originInRoot,
                                                        dragOffset = Offset.Zero,
                                                        cardWidth = cardWidth,
                                                        cardHeight = cardHeight,
                                                    )
                                                )
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                onUpdateDrag(dragAmount)
                                            },
                                            onDragEnd = onEndDrag,
                                            onDragCancel = onEndDrag,
                                        )
                                    }
                            } else Modifier

                            PlayingCardView(
                                card = card,
                                cardWidth = cardWidth,
                                isHinted = isHintSource || isTopHintTarget,
                                isCompactHeaderOnly = card.faceUp && idx < cards.lastIndex,
                                modifier = Modifier
                                    .offset(y = offsets[idx] + cascadeOffsetY)
                                    .width(cardWidth)
                                    .height(cardHeight)
                                    .alpha(if (isDraggedCard || isFlying) 0f else colFraction)
                                    .onGloballyPositioned {
                                        val pos = it.positionInRoot()
                                        originInRoot = pos
                                        onCardPositioned(card.id, pos)
                                    }
                                    .then(interactiveModifier),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildBoardSnapshotMap(board: SolitaireBoard): HashMap<Int, CardSnapshot> {
    val map = HashMap<Int, CardSnapshot>(52)
    for (c in board.stock) map[c.id] = CardSnapshot(PileLocation.Stock, c.faceUp)
    for (c in board.waste) map[c.id] = CardSnapshot(PileLocation.Waste, c.faceUp)
    board.foundations.forEachIndexed { idx, pile ->
        for (c in pile) map[c.id] = CardSnapshot(PileLocation.Foundation(idx), c.faceUp)
    }
    board.tableau.forEachIndexed { col, pile ->
        for (c in pile) map[c.id] = CardSnapshot(PileLocation.Tableau(col), c.faceUp)
    }
    return map
}

private fun findCardById(board: SolitaireBoard, id: Int): Card? {
    board.waste.firstOrNull { it.id == id }?.let { return it }
    board.stock.firstOrNull { it.id == id }?.let { return it }
    for (pile in board.foundations) {
        pile.firstOrNull { it.id == id }?.let { return it }
    }
    for (col in board.tableau) {
        col.firstOrNull { it.id == id }?.let { return it }
    }
    return null
}

private fun findBestDropTarget(
    dropRect: Rect,
    fromLocation: PileLocation,
    foundationBounds: Map<Int, Rect>,
    tableauBounds: Map<Int, Rect>,
): PileLocation? {
    var bestArea = 0f
    var bestTarget: PileLocation? = null

    for ((idx, rect) in foundationBounds) {
        val target = PileLocation.Foundation(idx)
        if (target == fromLocation) continue
        val area = overlapArea(dropRect, rect)
        if (area > bestArea) {
            bestArea = area
            bestTarget = target
        }
    }

    for ((col, rect) in tableauBounds) {
        val target = PileLocation.Tableau(col)
        if (target == fromLocation) continue
        val area = overlapArea(dropRect, rect)
        if (area > bestArea) {
            bestArea = area
            bestTarget = target
        }
    }

    return if (bestArea > 0f) bestTarget else null
}

private fun overlapArea(a: Rect, b: Rect): Float {
    val left = maxOf(a.left, b.left)
    val right = minOf(a.right, b.right)
    val top = maxOf(a.top, b.top)
    val bottom = minOf(a.bottom, b.bottom)
    val w = (right - left).coerceAtLeast(0f)
    val h = (bottom - top).coerceAtLeast(0f)
    return w * h
}

private data class CascadingCard(
    val card: Card,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var rotation: Float,
    var angularVel: Float,
)

private data class CardTrailGhost(
    val x: Float,
    val y: Float,
    val isRed: Boolean,
    var life: Float,
)

private data class StarSparkle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var color: Color,
    var life: Float,
)

@Composable
private fun VictoryCelebrationOverlay(
    foundationBounds: Map<Int, Rect>,
    rootOffset: Offset,
    cardWidth: Dp,
    cardHeight: Dp,
    showBanner: Boolean,
    onTapToFinish: () -> Unit,
) {
    val density = LocalDensity.current
    val cardWpx = with(density) { cardWidth.toPx() }
    val cardHpx = with(density) { cardHeight.toPx() }

    val cascadingCards = remember { mutableStateListOf<CascadingCard>() }
    val trailGhosts = remember { mutableStateListOf<CardTrailGhost>() }
    val sparkles = remember { mutableStateListOf<StarSparkle>() }
    var arenaSize by remember { mutableStateOf(androidx.compose.ui.geometry.Size(1080f, 1920f)) }
    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        val suits = Suit.entries
        val ranks = listOf(
            Rank.KING, Rank.QUEEN, Rank.JACK, Rank.TEN, Rank.NINE,
            Rank.EIGHT, Rank.SEVEN, Rank.SIX, Rank.FIVE, Rank.FOUR,
            Rank.THREE, Rank.TWO, Rank.ACE,
        )
        var spawnIndex = 0
        var lastNanos = 0L
        var spawnCooldown = 0f
        var trailTick = 0f

        while (true) {
            withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
                lastNanos = nanos

                val w = arenaSize.width.coerceAtLeast(300f)
                val h = arenaSize.height.coerceAtLeast(400f)

                spawnCooldown -= dt
                if (spawnCooldown <= 0f && cascadingCards.size < 14) {
                    val slotIdx = spawnIndex % 4
                    val fRect = foundationBounds[slotIdx]
                    val startX = if (fRect != null) {
                        fRect.left - rootOffset.x
                    } else {
                        w * (0.38f + slotIdx * 0.14f)
                    }
                    val startY = if (fRect != null) {
                        fRect.top - rootOffset.y
                    } else {
                        h * 0.18f
                    }
                    val suit = suits[(spawnIndex / 1) % 4]
                    val rank = ranks[(spawnIndex / 4) % ranks.size]
                    val dir = if (spawnIndex % 2 == 0) -1f else 1f
                    val speedX = dir * (220f + Random.nextFloat() * 340f)
                    val speedY = -(160f + Random.nextFloat() * 240f)

                    cascadingCards.add(
                        CascadingCard(
                            card = Card(suit, rank, faceUp = true),
                            x = startX,
                            y = startY,
                            vx = speedX,
                            vy = speedY,
                            rotation = Random.nextFloat() * 14f - 7f,
                            angularVel = dir * (35f + Random.nextFloat() * 65f),
                        )
                    )

                    // Burst gold sparkles on launch
                    repeat(6) {
                        val angle = Random.nextFloat() * (2f * PI.toFloat())
                        val sp = 120f + Random.nextFloat() * 260f
                        sparkles.add(
                            StarSparkle(
                                x = startX + cardWpx * 0.5f,
                                y = startY + cardHpx * 0.5f,
                                vx = cos(angle) * sp,
                                vy = sin(angle) * sp,
                                radius = 3.5f + Random.nextFloat() * 5f,
                                color = if (it % 2 == 0) ChampagneGoldBright else EmeraldWinnable,
                                life = 1f,
                            )
                        )
                    }
                    spawnIndex++
                    spawnCooldown = 0.085f
                }

                trailTick += dt
                val emitTrail = trailTick >= 0.032f
                if (emitTrail) trailTick = 0f

                val gravity = 2150f
                val iterator = cascadingCards.listIterator()
                while (iterator.hasNext()) {
                    val c = iterator.next()
                    if (emitTrail && trailGhosts.size < 90) {
                        trailGhosts.add(
                            CardTrailGhost(
                                x = c.x,
                                y = c.y,
                                isRed = c.card.isRed,
                                life = 0.72f,
                            )
                        )
                    }
                    c.vy += gravity * dt
                    c.x += c.vx * dt
                    c.y += c.vy * dt
                    c.rotation += c.angularVel * dt

                    if (c.y + cardHpx >= h - 12f && c.vy > 0f) {
                        c.y = h - 12f - cardHpx
                        c.vy = -c.vy * 0.78f
                        c.angularVel *= 0.85f
                        if (sparkles.size < 90) {
                            repeat(4) {
                                val ang = -PI.toFloat() * Random.nextFloat()
                                val sp = 90f + Random.nextFloat() * 200f
                                sparkles.add(
                                    StarSparkle(
                                        x = c.x + cardWpx * 0.5f,
                                        y = h - 14f,
                                        vx = cos(ang) * sp,
                                        vy = sin(ang) * sp,
                                        radius = 3f + Random.nextFloat() * 4f,
                                        color = if (c.card.isRed) CrimsonRuby else ChampagneGoldBright,
                                        life = 0.9f,
                                    )
                                )
                            }
                        }
                    }

                    if (c.x < -cardWpx * 1.4f || c.x > w + cardWpx * 0.6f) {
                        iterator.remove()
                    }
                }

                // Fade trail ghosts
                val tIter = trailGhosts.listIterator()
                while (tIter.hasNext()) {
                    val g = tIter.next()
                    g.life -= dt * 1.65f
                    if (g.life <= 0f) tIter.remove()
                }

                // Update sparkles
                val sIter = sparkles.listIterator()
                while (sIter.hasNext()) {
                    val s = sIter.next()
                    s.vy += 420f * dt
                    s.x += s.vx * dt
                    s.y += s.vy * dt
                    s.life -= dt * 1.25f
                    if (s.life <= 0f) sIter.remove()
                }
                frameTick = nanos
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned {
                arenaSize = androidx.compose.ui.geometry.Size(
                    it.size.width.toFloat(),
                    it.size.height.toFloat(),
                )
            }
            .pointerInput(showBanner) {
                if (showBanner) {
                    detectTapGestures(onTap = { onTapToFinish() })
                }
            }
    ) {
        // Shimmering card trails + golden sparkles canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTick
            val ghostSize = androidx.compose.ui.geometry.Size(cardWpx, cardHpx)
            val corner = androidx.compose.ui.geometry.CornerRadius(14f, 14f)
            for (g in trailGhosts) {
                val baseColor = if (g.isRed) CrimsonRuby else ChampagneGoldBright
                drawRoundRect(
                    color = baseColor.copy(alpha = (g.life * 0.24f).coerceIn(0f, 0.28f)),
                    topLeft = Offset(g.x, g.y),
                    size = ghostSize,
                    cornerRadius = corner,
                )
            }
            for (s in sparkles) {
                drawCircle(
                    color = s.color.copy(alpha = s.life.coerceIn(0f, 1f)),
                    radius = s.radius * s.life.coerceIn(0.2f, 1f),
                    center = Offset(s.x, s.y),
                )
            }
        }

        // Bouncing playing cards waterfall
        for (c in cascadingCards) {
            PlayingCardView(
                card = c.card,
                cardWidth = cardWidth,
                isElevated = true,
                overrideRotationY = 0f,
                modifier = Modifier
                    .offset {
                        @Suppress("UNUSED_VARIABLE")
                        val tick = frameTick
                        IntOffset(c.x.roundToInt(), c.y.roundToInt())
                    }
                    .graphicsLayer {
                        @Suppress("UNUSED_VARIABLE")
                        val tick = frameTick
                        rotationZ = c.rotation
                    }
                    .width(cardWidth)
                    .height(cardHeight),
            )
        }

        // Radiant SA Signature victory crest banner before stats modal opens
        AnimatedVisibility(
            visible = showBanner,
            enter = fadeIn(tween(240)),
            exit = fadeOut(tween(220)),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = EmeraldDeep.copy(alpha = 0.88f),
                border = BorderStroke(1.6.dp, ChampagneGoldBright),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_sa_signature_gold),
                        contentDescription = "SA Solitaire signature",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(64.dp),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "VICTORY",
                        fontFamily = PlayfairDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        letterSpacing = 3.sp,
                        color = ChampagneGoldBright,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Tap anywhere for summary",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmanoIvoryTop.copy(alpha = 0.78f),
                    )
                }
            }
        }
    }
}

@Composable
private fun FeltRunicEmblem(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(316.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val r = minOf(size.width, size.height) * 0.45f
            val goldPrint = ChampagneGold.copy(alpha = 0.21f)
            val palePrint = ChampagneGoldBright.copy(alpha = 0.12f)
            val shadowPrint = EmeraldDeep.copy(alpha = 0.42f)

            // Outer celestial astrolabe ring & secondary runic track
            drawCircle(
                color = shadowPrint,
                radius = r,
                center = Offset(cx + 1.5f, cy + 1.5f),
                style = Stroke(width = 2.2.dp.toPx()),
            )
            drawCircle(
                color = goldPrint,
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 1.6.dp.toPx()),
            )
            drawCircle(
                color = goldPrint,
                radius = r * 0.87f,
                center = Offset(cx, cy),
                style = Stroke(width = 0.9.dp.toPx()),
            )
            drawCircle(
                color = palePrint,
                radius = r * 0.75f,
                center = Offset(cx, cy),
                style = Stroke(width = 0.8.dp.toPx()),
            )

            // Sweeping Final Fantasy / Amano-inspired winged side filigree
            for (side in listOf(-1f, 1f)) {
                val wing = Path().apply {
                    moveTo(cx + side * r * 0.76f, cy - r * 0.14f)
                    cubicTo(
                        cx + side * r * 1.02f, cy - r * 0.28f,
                        cx + side * r * 1.18f, cy - r * 0.14f,
                        cx + side * r * 1.24f, cy,
                    )
                    cubicTo(
                        cx + side * r * 1.10f, cy + r * 0.04f,
                        cx + side * r * 0.98f, cy + r * 0.10f,
                        cx + side * r * 0.78f, cy + r * 0.05f,
                    )
                }
                drawPath(wing, color = goldPrint, style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round))

                val lowerArc = Path().apply {
                    moveTo(cx + side * r * 0.74f, cy + r * 0.15f)
                    cubicTo(
                        cx + side * r * 0.98f, cy + r * 0.22f,
                        cx + side * r * 1.08f, cy + r * 0.14f,
                        cx + side * r * 1.14f, cy + r * 0.08f,
                    )
                }
                drawPath(lowerArc, color = palePrint, style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round))
            }

            // 16 runic glyph ticks & diamond star-points around the outer ring
            for (i in 0 until 16) {
                val angle = (i * (2.0 * PI / 16.0)).toFloat()
                val cosA = cos(angle)
                val sinA = sin(angle)
                val innerR = r * 0.78f
                val outerR = r * 0.86f
                val p1 = Offset(cx + cosA * innerR, cy + sinA * innerR)
                val p2 = Offset(cx + cosA * outerR, cy + sinA * outerR)

                if (i % 4 == 0) {
                    // Cardinal Final Fantasy diamond rune
                    val tipR = r * 1.08f
                    val baseR = r * 0.91f
                    val perpX = -sinA * (r * 0.045f)
                    val perpY = cosA * (r * 0.045f)
                    val midR = (tipR + baseR) * 0.5f
                    val diamond = Path().apply {
                        moveTo(cx + cosA * tipR, cy + sinA * tipR)
                        lineTo(cx + cosA * midR + perpX, cy + sinA * midR + perpY)
                        lineTo(cx + cosA * baseR, cy + sinA * baseR)
                        lineTo(cx + cosA * midR - perpX, cy + sinA * midR - perpY)
                        close()
                    }
                    drawPath(diamond, color = goldPrint, style = Stroke(width = 1.2.dp.toPx()))
                } else {
                    // Angular runic glyph stroke between rings
                    drawLine(
                        color = goldPrint,
                        start = p1,
                        end = p2,
                        strokeWidth = 1.1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    val notchX = -sinA * (r * 0.032f)
                    val notchY = cosA * (r * 0.032f)
                    val mid = Offset(cx + cosA * ((innerR + outerR) * 0.5f), cy + sinA * ((innerR + outerR) * 0.5f))
                    drawLine(
                        color = palePrint,
                        start = mid,
                        end = Offset(
                            cx + cosA * outerR + (if (i % 2 == 0) notchX else -notchX),
                            cy + sinA * outerR + (if (i % 2 == 0) notchY else -notchY),
                        ),
                        strokeWidth = 0.9.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }

            // Subtle central star-diamond frame behind the SA signature
            val starDiamond = Path().apply {
                moveTo(cx, cy - r * 0.66f)
                lineTo(cx + r * 0.56f, cy)
                lineTo(cx, cy + r * 0.66f)
                lineTo(cx - r * 0.56f, cy)
                close()
            }
            drawPath(starDiamond, color = palePrint, style = Stroke(width = 1.dp.toPx()))
        }

        // Offset the 204.dp artwork so the S-A stroke intersection (~41% x, ~39% y) sits at the crest center
        Box(
            modifier = Modifier
                .offset(x = 18.dp, y = 5.dp)
                .size(204.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Embossed deep shadow behind printed SA signature
            Image(
                painter = painterResource(id = R.drawable.img_sa_signature_ink),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(EmeraldDeep.copy(alpha = 0.45f)),
                modifier = Modifier
                    .offset(x = 2.dp, y = 2.dp)
                    .fillMaxSize(),
            )
            // Printed pale gold SA signature anchored by the S-A intersection at the runic center
            Image(
                painter = painterResource(id = R.drawable.img_sa_signature_gold),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(ChampagneGoldBright.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

