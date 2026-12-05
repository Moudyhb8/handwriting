package com.handscript.app.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.appDataStore by preferencesDataStore("handscript_prefs")

@Singleton
class AppPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val activeProfileKey = stringPreferencesKey("active_profile_id")

    val activeProfileId: Flow<String?> =
        context.appDataStore.data.map { it[activeProfileKey] }

    suspend fun setActiveProfileId(id: String?) {
        context.appDataStore.edit { prefs ->
            if (id.isNullOrBlank()) prefs.remove(activeProfileKey)
            else prefs[activeProfileKey] = id
        }
    }
}
