package com.pebblify.youtube.data.account

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/**
 * Re-reads the account when the reader moves between screens.
 *
 * The app keeps a local copy of what YouTube holds, so without this a change made on youtube.com only
 * arrived on a cold start. Throttled, because a forced sync per tab tap would ask YouTube far more
 * often than it changes.
 */
@HiltViewModel
class AccountSyncViewModel
    @Inject
    constructor(
        private val accountLibrary: AccountLibrary,
    ) : ViewModel() {
        private var lastSyncAt = 0L

        init {
            // A write asks for a read, so its knock-on effect lands without the reader doing anything.
            viewModelScope.launch {
                AccountSyncSignal.requests.collect {
                    lastSyncAt = 0L
                    syncNow()
                }
            }
        }

        fun syncNow() {
            if (!accountLibrary.hasSession()) return
            val now = System.currentTimeMillis()
            if (now - lastSyncAt < MIN_INTERVAL_MS) return
            lastSyncAt = now
            viewModelScope.launch {
                runCatching { accountLibrary.sync(force = true) }
                    .onFailure { Log.w("PebbleTube", "screen sync failed: ${it.javaClass.simpleName}") }
            }
        }

        private companion object {

            /** Long enough that moving between tabs does not re-ask on every tap. */
            const val MIN_INTERVAL_MS = 15_000L
        }
    }
