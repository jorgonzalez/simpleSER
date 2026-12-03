package com.simpleser.app

import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale

data class Episode(
    val id: String,
    val title: String,
    val url: String,
    /** Epoch millis, or null if the date can't be read. */
    val published: Long?,
    val durationSec: Long?,
    val imageUrl: String?,
)

data class Feed(val imageUrl: String?, val episodes: List<Episode>)

/**
 * Reads a podcast RSS feed. The SER feeds hold ~600 items (about 1 MB); we stop after
 * [limit] items, so only the start of the download is read.
 */
class FeedParser(private val newParser: () -> XmlPullParser) {

    fun parse(input: InputStream, limit: Int = 150): Feed {
        val p = newParser()
        p.setInput(input, null)

        var channelImage: String? = null
        val episodes = mutableListOf<Episode>()
        var inItem = false
        var title = ""
        var url: String? = null
        var guid: String? = null
        var published: Long? = null
        var duration: Long? = null
        var image: String? = null

        loop@ while (true) {
            when (p.next()) {
                XmlPullParser.END_DOCUMENT -> break@loop
                XmlPullParser.START_TAG -> when (p.name) {
                    "item" -> {
                        inItem = true
                        title = ""; url = null; guid = null; published = null; duration = null; image = null
                    }
                    "title" -> if (inItem) title = p.nextText().trim()
                    "guid" -> if (inItem) guid = p.nextText().trim()
                    "pubDate" -> if (inItem) published = parseDate(p.nextText())
                    "itunes:duration" -> if (inItem) duration = parseDuration(p.nextText())
                    "enclosure" -> if (inItem) url = p.getAttributeValue(null, "url")
                    "itunes:image" -> {
                        val href = p.getAttributeValue(null, "href")
                        if (inItem) image = href else if (channelImage == null) channelImage = href
                    }
                }
                XmlPullParser.END_TAG -> if (p.name == "item") {
                    inItem = false
                    val u = url
                    if (u != null) {
                        episodes += Episode(guid ?: u, title, u, published, duration, image)
                        if (episodes.size >= limit) break@loop
                    }
                }
            }
        }
        return Feed(channelImage, episodes)
    }

    companion object {
        fun parseDate(text: String): Long? = try {
            SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.US).parse(text.trim())?.time
        } catch (e: Exception) {
            null
        }

        /** "02:28:23", "28:23" or plain seconds. */
        fun parseDuration(text: String): Long? {
            val parts = text.trim().split(":").map { it.toLongOrNull() ?: return null }
            return parts.fold(0L) { acc, n -> acc * 60 + n }.takeIf { parts.isNotEmpty() }
        }
    }
}
