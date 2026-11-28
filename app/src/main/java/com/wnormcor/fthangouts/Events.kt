package com.wnormcor.fthangouts

import android.os.Handler
import android.os.Looper

/** Tiny in-process bus so an open chat refreshes when an SMS arrives or changes status. */
object Events {
    private val listeners = mutableSetOf<(Long) -> Unit>()
    private val main = Handler(Looper.getMainLooper())

    fun listen(l: (Long) -> Unit) { listeners.add(l) }
    fun unlisten(l: (Long) -> Unit) { listeners.remove(l) }
    fun messagesChanged(contactId: Long) {
        main.post { listeners.toList().forEach { it(contactId) } }
    }
}
