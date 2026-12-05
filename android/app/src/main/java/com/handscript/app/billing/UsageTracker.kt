package com.handscript.app.billing

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.handscript.app.ai.model.SolutionDocument
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

private val Context.usageDataStore by preferencesDataStore("handscript_usage")

data class UsageSnapshot(
    val entitlement: String = "free",
    val monthlyAllowance: Int = 3,
    val pagesRemaining: Int = 3,
    val periodStartEpochMs: Long = 0L,
    val history: List<UsageEvent> = emptyList(),
)

@kotlinx.serialization.Serializable
data class UsageEvent(
    val timestampEpochMs: Long,
    val eventType: String,
    val pagesDelta: Int,
    val requestKey: String? = null,
    val detail: String = "",
)

/**
 * Local usage ledger used until server entitlements are wired.
 * Enforces atomic deduction + duplicate request protection in-process.
 */
@Singleton
class UsageTracker @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val mutex = Mutex()

    private val remainingKey = intPreferencesKey("pages_remaining")
    private val allowanceKey = intPreferencesKey("monthly_allowance")
    private val entitlementKey = stringPreferencesKey("entitlement")
    private val periodKey = longPreferencesKey("period_start")
    private val historyKey = stringPreferencesKey("history_json")
    private val successCacheKey = stringPreferencesKey("success_cache_json")

    private val _snapshot = MutableStateFlow(UsageSnapshot())
    val snapshot: StateFlow<UsageSnapshot> = _snapshot.asStateFlow()

    private var successCache: MutableMap<String, SolutionDocument> = mutableMapOf()

    suspend fun hydrate() = mutex.withLock {
        val prefs = context.usageDataStore.data.first()
        var periodStart = prefs[periodKey] ?: currentPeriodStart()
        var remaining = prefs[remainingKey]
        var allowance = prefs[allowanceKey] ?: FREE_MONTHLY_PAGES
        var entitlement = prefs[entitlementKey] ?: "free"
        if (remaining == null) remaining = allowance

        if (periodStart < currentPeriodStart()) {
            periodStart = currentPeriodStart()
            remaining = allowance
            persistLocked(entitlement, allowance, remaining, periodStart, emptyList())
        } else {
            val history = prefs[historyKey]?.let {
                runCatching { json.decodeFromString<List<UsageEvent>>(it) }.getOrDefault(emptyList())
            }.orEmpty()
            successCache = prefs[successCacheKey]?.let {
                runCatching { json.decodeFromString<Map<String, SolutionDocument>>(it) }
                    .getOrDefault(emptyMap())
            }?.toMutableMap() ?: mutableMapOf()
            _snapshot.value = UsageSnapshot(entitlement, allowance, remaining, periodStart, history)
        }
    }

    fun pagesRemaining(): Int = _snapshot.value.pagesRemaining

    fun canConsume(pages: Int): Boolean = _snapshot.value.pagesRemaining >= pages

    fun cachedSuccess(requestKey: String): SolutionDocument? = successCache[requestKey]

    suspend fun tryConsume(pages: Int, requestKey: String, document: SolutionDocument): Boolean =
        mutex.withLock {
            renewIfNeededLocked()
            if (successCache.containsKey(requestKey)) return true
            val snap = _snapshot.value
            if (snap.pagesRemaining < pages) return false
            val remaining = snap.pagesRemaining - pages
            val event = UsageEvent(
                timestampEpochMs = System.currentTimeMillis(),
                eventType = "ai_solve",
                pagesDelta = -pages,
                requestKey = requestKey,
                detail = document.documentId,
            )
            successCache[requestKey] = document
            // Keep cache bounded.
            if (successCache.size > 40) {
                val firstKey = successCache.keys.first()
                successCache.remove(firstKey)
            }
            persistLocked(
                entitlement = snap.entitlement,
                allowance = snap.monthlyAllowance,
                remaining = remaining,
                periodStart = snap.periodStartEpochMs,
                history = (listOf(event) + snap.history).take(100),
            )
            true
        }

    suspend fun recordFailure(requestKey: String, code: String) = mutex.withLock {
        val snap = _snapshot.value
        val event = UsageEvent(
            timestampEpochMs = System.currentTimeMillis(),
            eventType = "ai_solve_failed",
            pagesDelta = 0,
            requestKey = requestKey,
            detail = code,
        )
        persistLocked(
            entitlement = snap.entitlement,
            allowance = snap.monthlyAllowance,
            remaining = snap.pagesRemaining,
            periodStart = snap.periodStartEpochMs,
            history = (listOf(event) + snap.history).take(100),
        )
    }

    suspend fun applyPremiumEntitlement() = mutex.withLock {
        renewIfNeededLocked()
        persistLocked(
            entitlement = "premium",
            allowance = PREMIUM_MONTHLY_PAGES,
            remaining = PREMIUM_MONTHLY_PAGES,
            periodStart = currentPeriodStart(),
            history = _snapshot.value.history,
        )
    }

    suspend fun restoreFreeEntitlement() = mutex.withLock {
        persistLocked(
            entitlement = "free",
            allowance = FREE_MONTHLY_PAGES,
            remaining = FREE_MONTHLY_PAGES.coerceAtMost(_snapshot.value.pagesRemaining),
            periodStart = currentPeriodStart(),
            history = _snapshot.value.history,
        )
    }

    private suspend fun renewIfNeededLocked() {
        val snap = _snapshot.value
        if (snap.periodStartEpochMs < currentPeriodStart()) {
            persistLocked(
                entitlement = snap.entitlement,
                allowance = snap.monthlyAllowance,
                remaining = snap.monthlyAllowance,
                periodStart = currentPeriodStart(),
                history = snap.history,
            )
        }
    }

    private suspend fun persistLocked(
        entitlement: String,
        allowance: Int,
        remaining: Int,
        periodStart: Long,
        history: List<UsageEvent>,
    ) {
        context.usageDataStore.edit { prefs ->
            prefs[entitlementKey] = entitlement
            prefs[allowanceKey] = allowance
            prefs[remainingKey] = remaining
            prefs[periodKey] = periodStart
            prefs[historyKey] = json.encodeToString(history)
            prefs[successCacheKey] = json.encodeToString(successCache)
        }
        _snapshot.value = UsageSnapshot(entitlement, allowance, remaining, periodStart, history)
    }

    private fun currentPeriodStart(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    companion object {
        const val FREE_MONTHLY_PAGES = 3
        const val PREMIUM_MONTHLY_PAGES = 40
        const val PREMIUM_PRICE_EUR = 9.99
    }
}
