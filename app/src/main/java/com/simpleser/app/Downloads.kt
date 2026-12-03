package com.simpleser.app

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import java.io.File
import java.security.MessageDigest

/** Where an episode download stands. */
sealed interface DownloadStatus {
    /** [progress] is 0..1, or null while the size is unknown. */
    data class Running(val progress: Float?) : DownloadStatus
    /** [completedAt] is epoch millis. */
    data class Done(val file: File, val completedAt: Long) : DownloadStatus
    data object Failed : DownloadStatus
}

/**
 * Episode downloads, done by Android's DownloadManager: it keeps going in the background and
 * shows its own progress notification. Files go to the app's private external folder
 * "episodes" (removed with the app). The SharedPreferences file "downloads" maps
 * `dm:<episodeId>` to the DownloadManager id. Call from a background thread.
 */
class Downloads(context: Context) {
    private val app = context.applicationContext
    private val dm = app.getSystemService(DownloadManager::class.java)
    private val prefs = app.getSharedPreferences("downloads", Context.MODE_PRIVATE)
    private val dir: File? get() = app.getExternalFilesDir(DIR)

    fun start(episode: Episode, showTitle: String) {
        forget(episode.id) // a failed or old attempt
        val request = DownloadManager.Request(Uri.parse(episode.url))
            .setTitle(episode.title)
            .setDescription(showTitle)
            .setMimeType("audio/mpeg")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
            .setDestinationInExternalFilesDir(app, DIR, fileName(episode.id))
        prefs.edit().putLong(KEY + episode.id, dm.enqueue(request)).apply()
    }

    /** Cancels a running download or deletes a finished one. */
    fun delete(episodeId: String) = forget(episodeId)

    /** The status of every episode we know about, by episode id. */
    fun all(): Map<String, DownloadStatus> {
        val byDmId = prefs.all.mapNotNull { (k, v) ->
            if (k.startsWith(KEY) && v is Long) v to k.removePrefix(KEY) else null
        }.toMap()
        if (byDmId.isEmpty()) return emptyMap()

        val result = mutableMapOf<String, DownloadStatus>()
        dm.query(DownloadManager.Query().setFilterById(*byDmId.keys.toLongArray()))?.use { c ->
            val colId = c.getColumnIndexOrThrow(DownloadManager.COLUMN_ID)
            val colStatus = c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)
            val colDone = c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
            val colTotal = c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
            val colWhen = c.getColumnIndexOrThrow(DownloadManager.COLUMN_LAST_MODIFIED_TIMESTAMP)
            while (c.moveToNext()) {
                val episodeId = byDmId[c.getLong(colId)] ?: continue
                result[episodeId] = when (c.getInt(colStatus)) {
                    DownloadManager.STATUS_SUCCESSFUL -> {
                        val file = fileFor(episodeId)
                        if (file?.exists() == true) DownloadStatus.Done(file, c.getLong(colWhen))
                        else DownloadStatus.Failed
                    }
                    DownloadManager.STATUS_FAILED -> DownloadStatus.Failed
                    else -> {
                        val total = c.getLong(colTotal)
                        DownloadStatus.Running(if (total > 0) c.getLong(colDone).toFloat() / total else null)
                    }
                }
            }
        }
        // DownloadManager no longer knows these (its data was cleared): drop them.
        byDmId.values.filter { it !in result }.forEach(::forget)
        return result
    }

    /**
     * Deletes finished downloads older than [keepDays], except [keep] (the episode in the
     * player), and files no download points to. Returns how many episodes it deleted.
     */
    fun cleanUp(keepDays: Int, keep: String?, now: Long = System.currentTimeMillis()): Int {
        val statuses = all()
        val old = statuses.filter { (id, s) ->
            id != keep && s is DownloadStatus.Done && isExpired(s.completedAt, now, keepDays)
        }.keys
        old.forEach(::forget)
        val known = statuses.keys.map(::fileName).toSet()
        dir?.listFiles()?.filter { it.name !in known }?.forEach { it.delete() }
        return old.size
    }

    private fun forget(episodeId: String) {
        val dmId = prefs.getLong(KEY + episodeId, -1L)
        if (dmId >= 0) dm.remove(dmId) // also deletes the file
        fileFor(episodeId)?.delete()
        prefs.edit().remove(KEY + episodeId).apply()
    }

    private fun fileFor(episodeId: String): File? = dir?.let { File(it, fileName(episodeId)) }

    companion object {
        private const val DIR = "episodes"
        private const val KEY = "dm:"

        /** How long downloads are kept, in days: the choices in the settings. */
        val KEEP_DAYS = listOf(1, 3, 5, 7, 14)
        const val DEFAULT_KEEP_DAYS = 5

        private const val DAY_MS = 24 * 60 * 60 * 1000L

        fun isExpired(completedAt: Long, now: Long, keepDays: Int): Boolean =
            now - completedAt >= keepDays * DAY_MS

        /** Episode ids are URLs or GUIDs; hash them into a safe, stable file name. */
        fun fileName(episodeId: String): String =
            MessageDigest.getInstance("SHA-1").digest(episodeId.toByteArray())
                .joinToString("") { "%02x".format(it) } + ".mp3"
    }
}
