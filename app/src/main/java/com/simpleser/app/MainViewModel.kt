package com.simpleser.app

import android.app.Application
import android.content.Context
import android.util.Xml
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class ShowState(
    val show: Show,
    val loading: Boolean = false,
    val error: String? = null,
    val feed: Feed? = null,
) {
    fun visibleEpisodes(fullOnly: Boolean): List<Episode> =
        feed?.episodes.orEmpty()
            .filter { !fullOnly || show.fullPattern?.containsMatchIn(it.title) ?: true }
            .take(show.maxEpisodes)
}

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val parser = FeedParser { Xml.newPullParser() }
    private val settings = app.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _shows = MutableStateFlow(savedOrder().map { ShowState(it) })
    val shows: StateFlow<List<ShowState>> = _shows

    private val _fullOnly = MutableStateFlow(settings.getBoolean(KEY_FULL_ONLY, true))
    val fullOnly: StateFlow<Boolean> = _fullOnly

    /** Playback speed for podcasts (live radio always plays at 1x). */
    private val _speed = MutableStateFlow(settings.getFloat(KEY_SPEED, 1f))
    val speed: StateFlow<Float> = _speed

    init {
        refresh()
    }

    fun setSpeed(value: Float) {
        _speed.value = value
        settings.edit().putFloat(KEY_SPEED, value).apply()
    }

    /** Moves a show [by] places up (negative) or down (positive) and saves the order. */
    fun move(showId: String, by: Int) {
        _shows.update { list ->
            val from = list.indexOfFirst { it.show.id == showId }
            val to = from + by
            if (from < 0 || to !in list.indices) list
            else list.toMutableList().apply { add(to, removeAt(from)) }
        }
        settings.edit().putString(KEY_ORDER, _shows.value.joinToString(",") { it.show.id }).apply()
    }

    /** The user's order; shows added to [Shows] later go at the end. */
    private fun savedOrder(): List<Show> {
        val saved = settings.getString(KEY_ORDER, null)?.split(",").orEmpty()
        val byId = Shows.podcasts.associateBy { it.id }
        return saved.mapNotNull(byId::get) + Shows.podcasts.filter { it.id !in saved }
    }

    fun setFullOnly(value: Boolean) {
        _fullOnly.value = value
        settings.edit().putBoolean(KEY_FULL_ONLY, value).apply()
    }

    fun refresh() {
        Shows.podcasts.forEach(::load)
    }

    private fun load(show: Show) {
        viewModelScope.launch {
            set(show) { it.copy(loading = true, error = null) }
            try {
                val feed = withContext(Dispatchers.IO) { fetch(show.feedUrl) }
                set(show) { it.copy(loading = false, feed = feed) }
            } catch (e: Exception) {
                set(show) { it.copy(loading = false, error = e.message ?: e.javaClass.simpleName) }
            }
        }
    }

    private fun set(show: Show, change: (ShowState) -> ShowState) {
        _shows.update { list -> list.map { if (it.show.id == show.id) change(it) else it } }
    }

    private fun fetch(url: String): Feed {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 15_000
        try {
            if (conn.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP ${conn.responseCode}")
            return conn.inputStream.use { parser.parse(it) }
        } finally {
            conn.disconnect()
        }
    }

    private companion object {
        const val KEY_FULL_ONLY = "fullOnly"
        const val KEY_ORDER = "order"
        const val KEY_SPEED = "speed"
    }
}
