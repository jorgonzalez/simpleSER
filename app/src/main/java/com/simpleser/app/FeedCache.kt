package com.simpleser.app

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * The last list of each show, saved as `<dir>/<showId>.json`, so the lists (and the
 * downloaded episodes in them) show up at once and without internet. Call from a
 * background thread.
 */
class FeedCache(private val dir: File) {

    fun load(showId: String): Feed? = try {
        file(showId).takeIf { it.exists() }?.readText()?.let(::decode)
    } catch (e: Exception) {
        null // unreadable: act as if there were no saved list
    }

    fun save(showId: String, feed: Feed) {
        dir.mkdirs()
        val tmp = File(dir, "$showId.json.tmp")
        tmp.writeText(encode(feed))
        tmp.renameTo(file(showId)) // replace in one step, so a crash never leaves half a file
    }

    private fun file(showId: String) = File(dir, "$showId.json")

    companion object {
        fun encode(feed: Feed): String = JSONObject()
            .put("image", feed.imageUrl ?: JSONObject.NULL)
            .put("episodes", JSONArray(feed.episodes.map { e ->
                JSONObject()
                    .put("id", e.id)
                    .put("title", e.title)
                    .put("url", e.url)
                    .put("published", e.published ?: JSONObject.NULL)
                    .put("duration", e.durationSec ?: JSONObject.NULL)
                    .put("image", e.imageUrl ?: JSONObject.NULL)
            }))
            .toString()

        fun decode(text: String): Feed {
            val o = JSONObject(text)
            val list = o.getJSONArray("episodes")
            val episodes = (0 until list.length()).map { i ->
                val e = list.getJSONObject(i)
                Episode(
                    id = e.getString("id"),
                    title = e.getString("title"),
                    url = e.getString("url"),
                    published = e.longOrNull("published"),
                    durationSec = e.longOrNull("duration"),
                    imageUrl = e.stringOrNull("image"),
                )
            }
            return Feed(o.stringOrNull("image"), episodes)
        }

        private fun JSONObject.longOrNull(key: String) = if (isNull(key)) null else getLong(key)
        private fun JSONObject.stringOrNull(key: String) = if (isNull(key)) null else getString(key)
    }
}
