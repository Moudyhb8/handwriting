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
    private fun activeKey(scope: String) = stringPreferencesKey("active_profile_id" + scope)

    fun activeProfile(scope: String) = context.appDataStore.data.map { it[activeKey(scope)] }

    val activeProfileId: Flow<String?> =
        activeProfile("")

    suspend fun setActiveProfileId(id: String?, scope: String = "") {
        val activeProfileKey = activeKey(scope)
        context.appDataStore.edit { prefs ->
            if (id.isNullOrBlank()) prefs.remove(activeProfileKey)
            else prefs[activeProfileKey] = id
        }
    }
}
