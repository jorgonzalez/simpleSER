package com.simpleser.app

import android.app.Application
import android.content.Context
import android.util.Xml
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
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

    /** Every show in the catalog, in the user's order. */
    private val _all = MutableStateFlow(savedOrder().map { ShowState(it) })
    val all: StateFlow<List<ShowState>> = _all

    /** Ids of the shows the user picked in the settings. */
    private val _enabled = MutableStateFlow(savedEnabled())
    val enabled: StateFlow<Set<String>> = _enabled

    /** The picked shows, in order: what the main list shows. */
    val shows: StateFlow<List<ShowState>> = combine(_all, _enabled) { all, on -> all.filter { it.show.id in on } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, _all.value.filter { it.show.id in _enabled.value })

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

    /**
     * Moves a show one place up (by = -1) or down (by = 1) among the shown ones, past any
     * hidden shows in between, and saves the order.
     */
    fun move(showId: String, by: Int) {
        val on = _enabled.value
        _all.update { list ->
            val from = list.indexOfFirst { it.show.id == showId }
            val range = if (by < 0) (from - 1 downTo 0) else (from + 1..list.lastIndex)
            val to = range.firstOrNull { list[it].show.id in on }
            if (from < 0 || to == null) list
            else list.toMutableList().apply { add(to, removeAt(from)) }
        }
        settings.edit().putString(KEY_ORDER, _all.value.joinToString(",") { it.show.id }).apply()
    }

    /** Shows or hides a show in the main list, and loads it if it wasn't loaded yet. */
    fun setEnabled(showId: String, on: Boolean) {
        _enabled.update { if (on) it + showId else it - showId }
        settings.edit().putString(KEY_SHOWS, _enabled.value.joinToString(",")).apply()
        val state = _all.value.firstOrNull { it.show.id == showId } ?: return
        if (on && state.feed == null && !state.loading) load(state.show)
    }

    /** The user's order; shows added to [Shows] later go at the end. */
    private fun savedOrder(): List<Show> {
        val saved = settings.getString(KEY_ORDER, null)?.split(",").orEmpty()
        val byId = Shows.catalog.associateBy { it.id }
        return saved.mapNotNull(byId::get) + Shows.catalog.filter { it.id !in saved }
    }

    /** The user's picked shows, or the default ones if they never changed them. */
    private fun savedEnabled(): Set<String> {
        val known = Shows.catalog.map { it.id }.toSet()
        return settings.getString(KEY_SHOWS, null)?.split(",")?.filter { it in known }?.toSet()
            ?: Shows.catalog.filter { it.defaultOn }.map { it.id }.toSet()
    }

    fun setFullOnly(value: Boolean) {
        _fullOnly.value = value
        settings.edit().putBoolean(KEY_FULL_ONLY, value).apply()
    }

    /** Reloads the shown shows; hidden ones load when they are turned on. */
    fun refresh() {
        _all.value.filter { it.show.id in _enabled.value }.forEach { load(it.show) }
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
        _all.update { list -> list.map { if (it.show.id == show.id) change(it) else it } }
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
        const val KEY_SHOWS = "shows"
    }
}
