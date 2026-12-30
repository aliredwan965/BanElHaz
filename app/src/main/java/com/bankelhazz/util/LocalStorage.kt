package com.bankelhazz.util

import android.content.Context
import com.bankelhazz.model.GameSettings
import com.bankelhazz.model.GameState
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Persists full GameState and GameSettings locally via SharedPreferences
 * so players can resume their Bank El-Hazz match anytime.
 */
class LocalStorage(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun saveGame(state: GameState) {
        runCatching {
            val serialized = json.encodeToString(state)
            prefs.edit().putString(KEY_SAVED_GAME, serialized).apply()
        }
    }

    fun loadGame(): GameState? {
        val raw = prefs.getString(KEY_SAVED_GAME, null) ?: return null
        val loaded = runCatching { json.decodeFromString<GameState>(raw) }.getOrNull() ?: return null
        val normalizedPlayers = loaded.players.map { p ->
            val ai = p.isAi || p.type == com.bankelhazz.model.PlayerType.AI
            p.copy(
                isAi = ai,
                type = if (ai) com.bankelhazz.model.PlayerType.AI else com.bankelhazz.model.PlayerType.HUMAN
            )
        }
        return loaded.copy(players = normalizedPlayers)
    }

    fun hasSavedGame(): Boolean {
        val saved = loadGame() ?: return false
        return saved.winnerId == null
    }

    fun clearSavedGame() {
        prefs.edit().remove(KEY_SAVED_GAME).apply()
    }

    fun saveSettings(settings: GameSettings) {
        runCatching {
            prefs.edit().putString(KEY_SETTINGS, json.encodeToString(settings)).apply()
        }
    }

    fun loadSettings(): GameSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return GameSettings()
        return runCatching { json.decodeFromString<GameSettings>(raw) }.getOrDefault(GameSettings())
    }

    companion object {
        private const val PREFS_NAME = "bank_el_hazz_storage"
        private const val KEY_SAVED_GAME = "saved_game_state_v4_authentic"
        private const val KEY_SETTINGS = "game_settings_v2_authentic"
    }
}
