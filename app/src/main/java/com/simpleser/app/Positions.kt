package com.simpleser.app

import android.content.Context

/** Where you left each episode, and which ones you finished. Keyed by media id. */
class Positions(context: Context) {
    private val prefs = context.getSharedPreferences("positions", Context.MODE_PRIVATE)

    fun get(id: String): Long = prefs.getLong("pos:$id", 0L)

    fun isDone(id: String): Boolean = prefs.getBoolean("done:$id", false)

    fun save(id: String, positionMs: Long) {
        if (id == Shows.LIVE_ID) return
        prefs.edit().putLong("pos:$id", positionMs).apply()
    }

    fun markDone(id: String) {
        if (id == Shows.LIVE_ID) return
        prefs.edit().remove("pos:$id").putBoolean("done:$id", true).apply()
    }

    /** Forgets that [id] was finished, so it plays from the start and the queue doesn't skip it. */
    fun markNotDone(id: String) {
        prefs.edit().remove("pos:$id").remove("done:$id").apply()
    }
}
