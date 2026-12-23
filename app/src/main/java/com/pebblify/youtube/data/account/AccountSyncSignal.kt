package com.pebblify.youtube.data.account

import kotlinx.coroutines.flow.MutableSharedFlow

/**
 * Asks for the account to be read again after a write.
 *
 * A subscription lands on YouTube at once, but its videos only reach the feed when the account is
 * next read. The repositories cannot depend on [AccountLibrary] without a cycle, so they raise this
 * and the screen-level sync picks it up.
 */
object AccountSyncSignal {
    private val _requests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val requests = _requests

    fun request() {
        _requests.tryEmit(Unit)
    }
}
