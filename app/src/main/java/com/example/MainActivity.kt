package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.solitaire.ui.SolitaireViewModel
import com.example.solitaire.ui.components.SolitaireTableScreen
import com.example.ui.theme.VelvetSolitaireTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            VelvetSolitaireTheme {
                val viewModel: SolitaireViewModel = viewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val lifecycleOwner = LocalLifecycleOwner.current

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_STOP) {
                            viewModel.onAppBackgrounded()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                SolitaireTableScreen(
                    state = state,
                    onStockTap = viewModel::onStockTap,
                    onCardTap = viewModel::onCardTap,
                    onDragDrop = viewModel::onDragDrop,
                    onNewDeal = { viewModel.startNewDeal() },
                    onReplayDeal = viewModel::replayCurrentDeal,
                    onUndo = viewModel::undo,
                    onHint = viewModel::showHint,
                    onAutoComplete = viewModel::startAutoComplete,
                    onToggleWinnableOnly = viewModel::toggleWinnableOnly,
                    onToggleDrawMode = viewModel::toggleDrawMode,
                    onOpenSolvabilityInfo = { viewModel.setSolvabilityDialogVisible(true) },
                    onCloseSolvabilityInfo = { viewModel.setSolvabilityDialogVisible(false) },
                    onOpenUpdates = { viewModel.setUpdateDialogVisible(true) },
                    onCloseUpdates = { viewModel.setUpdateDialogVisible(false) },
                    onCheckUpdates = viewModel::checkForUpdates,
                )
            }
        }
    }
}
