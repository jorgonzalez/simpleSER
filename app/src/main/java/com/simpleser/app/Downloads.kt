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
 * Episode downloads. Android's DownloadManager does the downloading (in the background, with
 * its own progress notification) into the app's private external folder "episodes", as
 * `<hash>.download`. When it finishes, the file is renamed to `<hash>.mp3` and handed over
 * from DownloadManager to us, so its housekeeping can't delete it; from then on only
 * [cleanUp] (run by [CleanupWorker]) or the user deletes it.
 *
 * SharedPreferences "downloads": `dm:<episodeId>` = DownloadManager id while running or
 * failed, `at:<episodeId>` = when a finished download completed, `title:<episodeId>` = the
 * episode's title (for [EpisodesProvider]), and `playing` = the episode in the player, which
 * [cleanUp] spares. Call from a background thread.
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
            .setDestinationInExternalFilesDir(app, DIR, partName(episode.id))
        prefs.edit().putLong(DM + episode.id, dm.enqueue(request)).putString(TITLE + episode.id, episode.title).apply()
    }

    /** Cancels a running download or deletes a finished one. */
    fun delete(episodeId: String) = forget(episodeId)

    /** The episode loaded in the player, or null. Set by PlaybackService. */
    var playing: String?
        get() = prefs.getString(PLAYING, null)
        set(value) = prefs.edit().putString(PLAYING, value).apply()

    /** The status of every episode we know about, by episode id. */
    fun all(): Map<String, DownloadStatus> {
        val result = mutableMapOf<String, DownloadStatus>()

        // Finished downloads: ours.
        prefs.all.forEach { (k, v) ->
            if (!k.startsWith(AT) || v !is Long) return@forEach
            val id = k.removePrefix(AT)
            val file = finalFile(id)
            if (file?.exists() == true) result[id] = DownloadStatus.Done(file, v)
            else prefs.edit().remove(k).remove(TITLE + id).apply() // deleted from outside the app
        }

        // Running or failed ones: DownloadManager's.
        val byDmId = prefs.all.mapNotNull { (k, v) ->
            if (k.startsWith(DM) && v is Long) v to k.removePrefix(DM) else null
        }.toMap()
        if (byDmId.isEmpty()) return result
        val seen = mutableSetOf<String>()
        dm.query(DownloadManager.Query().setFilterById(*byDmId.keys.toLongArray()))?.use { c ->
            val colId = c.getColumnIndexOrThrow(DownloadManager.COLUMN_ID)
            val colStatus = c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)
            val colDone = c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
            val colTotal = c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
            val colWhen = c.getColumnIndexOrThrow(DownloadManager.COLUMN_LAST_MODIFIED_TIMESTAMP)
            val colUri = c.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI)
            while (c.moveToNext()) {
                val dmId = c.getLong(colId)
                val id = byDmId[dmId] ?: continue
                seen += id
                result[id] = when (c.getInt(colStatus)) {
                    DownloadManager.STATUS_SUCCESSFUL -> {
                        val path = c.getString(colUri)?.let { Uri.parse(it).path }
                        take(id, dmId, path?.let(::File), c.getLong(colWhen))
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
        byDmId.values.filter { it !in seen }.forEach(::forget)
        return result
    }

    /** Episode titles by file name ([fileName]), for the downloads that saved one. */
    fun titlesByFile(): Map<String, String> = prefs.all.mapNotNull { (k, v) ->
        if (k.startsWith(TITLE) && v is String) fileName(k.removePrefix(TITLE)) to v else null
    }.toMap()

    /**
     * Deletes finished downloads older than [keepDays], except the one in the player, and
     * files no download points to. Returns how many episodes it deleted.
     */
    fun cleanUp(keepDays: Int, now: Long = System.currentTimeMillis()): Int {
        val statuses = all()
        val keep = playing
        val old = statuses.filter { (id, s) ->
            id != keep && s is DownloadStatus.Done && isExpired(s.completedAt, now, keepDays)
        }.keys
        old.forEach(::forget)
        val known = (statuses.keys - old).flatMap { listOf(fileName(it), partName(it)) }.toSet()
        dir?.listFiles()?.filter { it.name !in known }?.forEach { it.delete() }
        return old.size
    }

    /**
     * Takes a download DownloadManager finished: moves the file to its final name and drops
     * DownloadManager's record of it (via a temporary name, so removing the record, which
     * deletes the file it points to, can't touch ours).
     */
    private fun take(id: String, dmId: Long, dmFile: File?, completedAt: Long): DownloadStatus {
        val final = finalFile(id) ?: return DownloadStatus.Failed
        val tmp = File(final.parentFile, final.name + ".tmp")
        if (dmFile == null || !dmFile.renameTo(tmp)) return DownloadStatus.Failed
        dm.remove(dmId)
        if (!tmp.renameTo(final)) return DownloadStatus.Failed
        prefs.edit().remove(DM + id).putLong(AT + id, completedAt).apply()
        return DownloadStatus.Done(final, completedAt)
    }

    private fun forget(episodeId: String) {
        val dmId = prefs.getLong(DM + episodeId, -1L)
        if (dmId >= 0) dm.remove(dmId) // also deletes its file
        dir?.let { d ->
            File(d, fileName(episodeId)).delete()
            File(d, partName(episodeId)).delete()
        }
        prefs.edit().remove(DM + episodeId).remove(AT + episodeId).remove(TITLE + episodeId).apply()
    }

    private fun finalFile(episodeId: String): File? = dir?.let { File(it, fileName(episodeId)) }

    companion object {
        /** The folder in the app's external files, also shown by [EpisodesProvider]. */
        const val DIR = "episodes"
        private const val DM = "dm:"
        private const val AT = "at:"
        private const val TITLE = "title:"
        private const val PLAYING = "playing"

        /** How long downloads are kept, in days: the choices in the settings. */
        val KEEP_DAYS = listOf(1, 3, 5, 7, 14, 30)
        const val DEFAULT_KEEP_DAYS = 5
        /** The key of the chosen days in the "settings" SharedPreferences. */
        const val KEY_KEEP_DAYS = "keepDays"

        private const val DAY_MS = 24 * 60 * 60 * 1000L

        fun isExpired(completedAt: Long, now: Long, keepDays: Int): Boolean =
            now - completedAt >= keepDays * DAY_MS

        /** Episode ids are URLs or GUIDs; hash them into a safe, stable file name. */
        fun fileName(episodeId: String): String = hash(episodeId) + ".mp3"

        /** The name while DownloadManager is still downloading it. */
        fun partName(episodeId: String): String = hash(episodeId) + ".download"

        private fun hash(text: String): String =
            MessageDigest.getInstance("SHA-1").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
    }
}
