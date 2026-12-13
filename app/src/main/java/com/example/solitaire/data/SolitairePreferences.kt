package com.example.solitaire.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.solitaire.model.DrawMode
import com.example.solitaire.model.GameStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.solitaireDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "velvet_solitaire_prefs"
)

data class UserPreferences(
    val winnableOnly: Boolean = false,
    val drawMode: DrawMode = DrawMode.DRAW_ONE,
    val stats: GameStats = GameStats(),
    val githubRepo: String = "",
)

class SolitairePreferencesRepository(private val context: Context) {

    private object Keys {
        val WINNABLE_ONLY = booleanPreferencesKey("winnable_only")
        val DRAW_MODE = stringPreferencesKey("draw_mode")
        val GAMES_PLAYED = intPreferencesKey("games_played")
        val GAMES_WON = intPreferencesKey("games_won")
        val BEST_SCORE = intPreferencesKey("best_score")
        val BEST_TIME = intPreferencesKey("best_time")
        val ACTIVE_SESSION = stringPreferencesKey("active_game_session_v1")
        val GITHUB_REPO = stringPreferencesKey("github_releases_repo")
    }

    val preferencesFlow: Flow<UserPreferences> = context.solitaireDataStore.data.map { prefs ->
        val drawMode = prefs[Keys.DRAW_MODE]?.let { name ->
            DrawMode.entries.firstOrNull { it.name == name }
        } ?: DrawMode.DRAW_ONE

        val bestTimeRaw = prefs[Keys.BEST_TIME] ?: -1

        UserPreferences(
            winnableOnly = prefs[Keys.WINNABLE_ONLY] ?: false,
            drawMode = drawMode,
            stats = GameStats(
                gamesPlayed = prefs[Keys.GAMES_PLAYED] ?: 0,
                gamesWon = prefs[Keys.GAMES_WON] ?: 0,
                bestScore = prefs[Keys.BEST_SCORE] ?: 0,
                bestTimeSeconds = if (bestTimeRaw >= 0) bestTimeRaw else null,
            ),
            githubRepo = prefs[Keys.GITHUB_REPO] ?: "",
        )
    }

    val activeSessionFlow: Flow<PersistedGameSession?> = context.solitaireDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_SESSION]?.let { ActiveSessionSerializer.decode(it) }
    }

    suspend fun saveActiveSession(session: PersistedGameSession) {
        val encoded = ActiveSessionSerializer.encode(session)
        context.solitaireDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_SESSION] = encoded
        }
    }

    suspend fun setWinnableOnly(enabled: Boolean) {
        context.solitaireDataStore.edit { it[Keys.WINNABLE_ONLY] = enabled }
    }

    suspend fun setDrawMode(mode: DrawMode) {
        context.solitaireDataStore.edit { it[Keys.DRAW_MODE] = mode.name }
    }

    suspend fun setGitHubRepo(repoSlug: String) {
        context.solitaireDataStore.edit { it[Keys.GITHUB_REPO] = repoSlug }
    }

    suspend fun recordGameResult(won: Boolean, score: Int, elapsedSeconds: Int) {
        context.solitaireDataStore.edit { prefs ->
            prefs[Keys.GAMES_PLAYED] = (prefs[Keys.GAMES_PLAYED] ?: 0) + 1
            if (won) {
                prefs[Keys.GAMES_WON] = (prefs[Keys.GAMES_WON] ?: 0) + 1
                val prevBestScore = prefs[Keys.BEST_SCORE] ?: 0
                if (score > prevBestScore) prefs[Keys.BEST_SCORE] = score
                val prevBestTime = prefs[Keys.BEST_TIME] ?: Int.MAX_VALUE
                if (elapsedSeconds < prevBestTime) prefs[Keys.BEST_TIME] = elapsedSeconds
            }
        }
    }
}
