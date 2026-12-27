package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.imStudyDataStore: DataStore<Preferences> by preferencesDataStore(name = "im_study_prefs")

class AppPreferences(private val context: Context) {
    private val lastLearningSectionKey = intPreferencesKey("last_learning_section")

    val lastLearningSection: Flow<Int> = context.imStudyDataStore.data.map { prefs ->
        (prefs[lastLearningSectionKey] ?: 0).coerceIn(0, 1)
    }

    suspend fun setLastLearningSection(index: Int) {
        context.imStudyDataStore.edit { prefs ->
            prefs[lastLearningSectionKey] = index.coerceIn(0, 1)
        }
    }
}
