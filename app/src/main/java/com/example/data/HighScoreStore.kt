package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sugarPopDataStore by preferencesDataStore(name = "sugar_pop_prefs")

class HighScoreStore(private val context: Context) {

  private val bestScoreKey = intPreferencesKey("best_score")
  private val mutedKey = booleanPreferencesKey("is_muted")

  val bestScoreFlow: Flow<Int> =
    context.sugarPopDataStore.data.map { prefs -> prefs[bestScoreKey] ?: 0 }

  val isMutedFlow: Flow<Boolean> =
    context.sugarPopDataStore.data.map { prefs -> prefs[mutedKey] ?: false }

  suspend fun saveBestScore(score: Int) {
    context.sugarPopDataStore.edit { prefs ->
      val current = prefs[bestScoreKey] ?: 0
      if (score > current) {
        prefs[bestScoreKey] = score
      }
    }
  }

  suspend fun setMuted(muted: Boolean) {
    context.sugarPopDataStore.edit { prefs -> prefs[mutedKey] = muted }
  }
}
