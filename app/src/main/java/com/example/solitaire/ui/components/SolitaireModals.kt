package com.example.solitaire.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.BuildConfig
import com.example.R
import com.example.solitaire.data.GitHubReleaseChecker
import com.example.solitaire.data.ReleaseCheckResult
import com.example.solitaire.model.BoardSolvability
import com.example.solitaire.model.DealSolvability
import com.example.solitaire.model.GameStats
import com.example.solitaire.ui.GameOutcome
import com.example.ui.theme.AmanoIvoryTop
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldBright
import com.example.ui.theme.CrimsonRuby
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldStroke
import com.example.ui.theme.EmeraldSurface
import com.example.ui.theme.EmeraldSurfaceElevated
import com.example.ui.theme.EmeraldWinnable
import com.example.ui.theme.EmeraldWinnableBg
import com.example.ui.theme.RoseUnwinnable
import com.example.ui.theme.RoseUnwinnableBg
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun OutcomeDialog(
    outcome: GameOutcome,
    dealSolvability: DealSolvability,
    score: Int,
    moves: Int,
    elapsedSeconds: Int,
    canUndo: Boolean,
    winnableOnlyEnabled: Boolean,
    onReplayDeal: () -> Unit,
    onNewDeal: () -> Unit,
    onUndo: () -> Unit,
    onEnableWinnableOnlyAndDeal: () -> Unit,
) {
    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = EmeraldSurface,
            border = BorderStroke(
                1.4.dp,
                when (outcome) {
                    GameOutcome.WON -> ChampagneGoldBright
                    else -> if (dealSolvability == DealSolvability.WINNABLE) EmeraldWinnable else RoseUnwinnable
                },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("outcome_dialog"),
        ) {
            Box {
                if (outcome == GameOutcome.WON) {
                    VictoryConfettiOverlay()
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    when (outcome) {
                        GameOutcome.WON -> {
                            Image(
                                painter = painterResource(id = R.drawable.img_sa_signature_gold),
                                contentDescription = "SA Solitaire signature",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(56.dp),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.win_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = ChampagneGoldBright,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.win_subtitle),
                                style = MaterialTheme.typography.bodyLarge,
                                color = AmanoIvoryTop.copy(alpha = 0.9f),
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            StatsRow(score = score, moves = moves, elapsedSeconds = elapsedSeconds)
                            Spacer(modifier = Modifier.height(22.dp))
                            Button(
                                onClick = onNewDeal,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("win_new_deal_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ChampagneGold,
                                    contentColor = EmeraldDeep,
                                ),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    stringResource(R.string.action_new_deal),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        GameOutcome.LOST_NO_MOVES, GameOutcome.LOST_SURRENDERED -> {
                            val isWinnableDeal = dealSolvability == DealSolvability.WINNABLE
                            val badgeColor = if (isWinnableDeal) EmeraldWinnable else RoseUnwinnable
                            val badgeBg = if (isWinnableDeal) EmeraldWinnableBg else RoseUnwinnableBg

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = badgeBg,
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.75f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isWinnableDeal) Icons.Rounded.CheckCircle else Icons.Rounded.Dangerous,
                                        contentDescription = null,
                                        tint = badgeColor,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = if (isWinnableDeal) "Winnable Deal" else "Unwinnable Deal",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = badgeColor,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = stringResource(
                                    if (isWinnableDeal) R.string.loss_title_winnable else R.string.loss_title_unwinnable
                                ),
                                style = MaterialTheme.typography.headlineMedium,
                                color = AmanoIvoryTop,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(
                                    if (isWinnableDeal) R.string.loss_body_winnable else R.string.loss_body_unwinnable
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = AmanoIvoryTop.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            StatsRow(score = score, moves = moves, elapsedSeconds = elapsedSeconds)
                            Spacer(modifier = Modifier.height(20.dp))

                            if (isWinnableDeal) {
                                Button(
                                    onClick = onReplayDeal,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("replay_deal_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ChampagneGold,
                                        contentColor = EmeraldDeep,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        stringResource(R.string.action_replay_deal),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    if (canUndo) {
                                        OutlinedButton(
                                            onClick = onUndo,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("loss_undo_button"),
                                            border = BorderStroke(1.dp, EmeraldStroke),
                                            shape = RoundedCornerShape(14.dp),
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.Undo,
                                                contentDescription = null,
                                                tint = AmanoIvoryTop,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Undo", color = AmanoIvoryTop, style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = onNewDeal,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("loss_new_deal_button"),
                                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.65f)),
                                        shape = RoundedCornerShape(14.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Shuffle,
                                            contentDescription = null,
                                            tint = ChampagneGold,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            stringResource(R.string.action_new_deal),
                                            color = ChampagneGold,
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }
                                }
                            } else {
                                Button(
                                    onClick = onNewDeal,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("loss_new_deal_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ChampagneGold,
                                        contentColor = EmeraldDeep,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        stringResource(R.string.action_new_deal),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                if (!winnableOnlyEnabled) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    OutlinedButton(
                                        onClick = onEnableWinnableOnlyAndDeal,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("enable_winnable_only_deal_button"),
                                        border = BorderStroke(1.dp, EmeraldWinnable.copy(alpha = 0.65f)),
                                        shape = RoundedCornerShape(14.dp),
                                    ) {
                                        Text(
                                            "Play Winnable Hands Only",
                                            color = EmeraldWinnable,
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsRow(score: Int, moves: Int, elapsedSeconds: Int) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = EmeraldSurfaceElevated,
        border = BorderStroke(1.dp, EmeraldStroke),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            StatCell("SCORE", score.toString())
            StatCell("MOVES", moves.toString())
            StatCell("TIME", formatElapsed(elapsedSeconds))
        }
    }
}

@Composable
private fun StatCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = ChampagneGold.copy(alpha = 0.8f),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = AmanoIvoryTop,
        )
    }
}

@Composable
private fun VictoryConfettiOverlay() {
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            phase += 0.03f
            delay(24L)
        }
    }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
    ) {
        val colors = listOf(ChampagneGoldBright, CrimsonRuby, EmeraldWinnable, ChampagneGold)
        for (i in 0 until 24) {
            val angle = i * 0.65f + phase * (1f + (i % 3) * 0.25f)
            val x = (size.width * ((i * 37) % 100) / 100f) + cos(angle) * 14f
            val y = ((i * 29f + phase * 80f) % size.height) + sin(angle) * 6f
            drawCircle(
                color = colors[i % colors.size].copy(alpha = 0.55f),
                radius = (2.5f + (i % 3) * 1.4f).dp.toPx(),
                center = Offset(x, y),
            )
        }
    }
}

@Composable
fun SolvabilityInfoDialog(
    dealSolvability: DealSolvability,
    boardSolvability: BoardSolvability,
    winnableOnly: Boolean,
    stats: GameStats,
    onDismiss: () -> Unit,
    onToggleWinnableOnly: (Boolean) -> Unit,
) {
    BackHandler { onDismiss() }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = EmeraldSurface,
            border = BorderStroke(1.2.dp, ChampagneGold.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_sa_signature_gold),
                            contentDescription = "SA Solitaire signature",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(30.dp),
                        )
                        Text(
                            text = "SA Solitaire",
                            style = MaterialTheme.typography.titleLarge,
                            color = ChampagneGoldBright,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = AmanoIvoryTop)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                val dealText = when (dealSolvability) {
                    DealSolvability.ANALYZING -> "Analyzing card layout…"
                    DealSolvability.WINNABLE -> "Initial deal is WINNABLE. If you lose, you can replay this exact deal from move 0."
                    DealSolvability.UNWINNABLE -> "Initial deal is UNWINNABLE. Replay is disabled on loss for unwinnable hands."
                }
                val boardText = when (boardSolvability) {
                    BoardSolvability.ANALYZING -> "Checking current board state…"
                    BoardSolvability.STILL_WINNABLE -> "Current board still has a winning path."
                    BoardSolvability.DEAD_END -> if (dealSolvability == DealSolvability.WINNABLE) {
                        "Current board hit a dead end. Tap Undo or Redeal to retry this hand."
                    } else {
                        "Current board has no winning path."
                    }
                }
                Text(dealText, style = MaterialTheme.typography.bodyLarge, color = AmanoIvoryTop)
                Spacer(modifier = Modifier.height(8.dp))
                Text(boardText, style = MaterialTheme.typography.bodyMedium, color = ChampagneGold)
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldSurfaceElevated,
                    border = BorderStroke(1.dp, EmeraldStroke),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Winnable Hands Only",
                                style = MaterialTheme.typography.titleMedium,
                                color = AmanoIvoryTop,
                            )
                            Text(
                                "Verify every new deal is solvable",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AmanoIvoryTop.copy(alpha = 0.78f),
                            )
                        }
                        Switch(
                            checked = winnableOnly,
                            onCheckedChange = onToggleWinnableOnly,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = EmeraldDeep,
                                checkedTrackColor = EmeraldWinnable,
                            ),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                val winRate = if (stats.gamesPlayed > 0) "${(stats.gamesWon * 100) / stats.gamesPlayed}%" else "—"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    StatCell("PLAYED", stats.gamesPlayed.toString())
                    StatCell("WON", stats.gamesWon.toString())
                    StatCell("WIN %", winRate)
                    StatCell("BEST", stats.bestTimeSeconds?.let { formatElapsed(it) } ?: "—")
                }
            }
        }
    }
}

@Composable
fun GitHubUpdatesDialog(
    configuredRepo: String,
    releaseCheck: ReleaseCheckResult,
    onCheckUpdates: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler { onDismiss() }
    val context = LocalContext.current
    var repoInput by remember(configuredRepo) { mutableStateOf(configuredRepo) }

    fun openBrowserUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = EmeraldSurface,
            border = BorderStroke(1.2.dp, ChampagneGold.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("github_updates_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdateAlt,
                            contentDescription = null,
                            tint = ChampagneGoldBright,
                            modifier = Modifier.size(24.dp),
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.updates_dialog_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = ChampagneGoldBright,
                            )
                            Text(
                                text = "Installed: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmanoIvoryTop.copy(alpha = 0.72f),
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = AmanoIvoryTop)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldSurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        when (releaseCheck) {
                            is ReleaseCheckResult.UpdateAvailable -> ChampagneGoldBright
                            is ReleaseCheckResult.UpToDate -> EmeraldWinnable.copy(alpha = 0.7f)
                            is ReleaseCheckResult.Error -> RoseUnwinnable.copy(alpha = 0.7f)
                            else -> EmeraldStroke
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        when (releaseCheck) {
                            ReleaseCheckResult.Unconfigured -> {
                                Text(
                                    text = "Connect GitHub Releases",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AmanoIvoryTop,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Push this project to GitHub, publish a Release (tag e.g. v1.1 with your signed APK), and enter owner/repo below.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AmanoIvoryTop.copy(alpha = 0.8f),
                                )
                            }

                            ReleaseCheckResult.Checking -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CircularProgressIndicator(
                                        color = ChampagneGoldBright,
                                        strokeWidth = 2.2.dp,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = "Checking GitHub Releases…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = AmanoIvoryTop,
                                    )
                                }
                            }

                            is ReleaseCheckResult.UpToDate -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldWinnable,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = "Up to date (${releaseCheck.latestVersion})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EmeraldWinnable,
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { openBrowserUrl(releaseCheck.releasePageUrl) },
                                    border = BorderStroke(1.dp, EmeraldStroke),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = AmanoIvoryTop,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("View Release Page", color = AmanoIvoryTop)
                                }
                            }

                            is ReleaseCheckResult.UpdateAvailable -> {
                                Text(
                                    text = "Update Available: ${releaseCheck.latestVersion}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChampagneGoldBright,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (releaseCheck.releaseTitle.isNotBlank() &&
                                    releaseCheck.releaseTitle != releaseCheck.latestVersion
                                ) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = releaseCheck.releaseTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = AmanoIvoryTop,
                                    )
                                }
                                if (releaseCheck.releaseNotes.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = releaseCheck.releaseNotes,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = AmanoIvoryTop.copy(alpha = 0.85f),
                                        maxLines = 6,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        openBrowserUrl(releaseCheck.apkDownloadUrl ?: releaseCheck.releasePageUrl)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ChampagneGold,
                                        contentColor = EmeraldDeep,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("download_github_release_button"),
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (releaseCheck.apkDownloadUrl != null) {
                                            "Download APK (${releaseCheck.latestVersion})"
                                        } else {
                                            "View Release on GitHub"
                                        },
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                if (releaseCheck.apkDownloadUrl != null) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = { openBrowserUrl(releaseCheck.releasePageUrl) },
                                        border = BorderStroke(1.dp, EmeraldStroke),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text("Open Release Notes", color = AmanoIvoryTop)
                                    }
                                }
                            }

                            is ReleaseCheckResult.Error -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = RoseUnwinnable,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = releaseCheck.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = AmanoIvoryTop,
                                    )
                                }
                                GitHubReleaseChecker.normalizeRepoSlug(repoInput)?.let { slug ->
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedButton(
                                        onClick = { openBrowserUrl(GitHubReleaseChecker.releasesPageUrl(slug)) },
                                        border = BorderStroke(1.dp, EmeraldStroke),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text("Open Releases in Browser", color = AmanoIvoryTop)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = repoInput,
                    onValueChange = { repoInput = it },
                    label = { Text(stringResource(R.string.updates_repo_label)) },
                    placeholder = { Text(stringResource(R.string.updates_repo_hint)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = AmanoIvoryTop,
                        unfocusedTextColor = AmanoIvoryTop,
                        focusedBorderColor = ChampagneGoldBright,
                        unfocusedBorderColor = EmeraldStroke,
                        focusedLabelColor = ChampagneGoldBright,
                        unfocusedLabelColor = AmanoIvoryTop.copy(alpha = 0.72f),
                        cursorColor = ChampagneGoldBright,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("github_repo_input"),
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = { onCheckUpdates(repoInput) },
                    enabled = releaseCheck !is ReleaseCheckResult.Checking,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldSurfaceElevated,
                        contentColor = ChampagneGoldBright,
                    ),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("check_updates_button"),
                ) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_check_updates),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

fun formatElapsed(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return "%02d:%02d".format(mins, secs)
}
