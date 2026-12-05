package com.simpleser.app

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Xml
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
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
    private val cache = FeedCache(File(app.filesDir, "feeds"))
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

    /** What to play when an episode ends. */
    private val _continueMode = MutableStateFlow(ContinueMode.fromKey(settings.getString(KEY_CONTINUE, null)))
    val continueMode: StateFlow<ContinueMode> = _continueMode

    fun setContinueMode(mode: ContinueMode) {
        _continueMode.value = mode
        settings.edit().putString(KEY_CONTINUE, mode.key).apply()
    }

    /** Playback speed for podcasts (live radio always plays at 1x). */
    private val _speed = MutableStateFlow(offeredSpeed(settings.getFloat(KEY_SPEED, 1f)))
    val speed: StateFlow<Float> = _speed

    private val downloadsStore = Downloads(app)

    /** Episode downloads by episode id. */
    private val _downloads = MutableStateFlow<Map<String, DownloadStatus>>(emptyMap())
    val downloads: StateFlow<Map<String, DownloadStatus>> = _downloads

    /** Days to keep a finished download, one of [Downloads.KEEP_DAYS]. */
    private val _keepDays = MutableStateFlow(settings.getInt(Downloads.KEY_KEEP_DAYS, Downloads.DEFAULT_KEEP_DAYS))
    val keepDays: StateFlow<Int> = _keepDays

    private var watcher: Job? = null

    /** True when the app opened without internet, so the lists couldn't be updated. */
    private val _offline = MutableStateFlow(false)
    val offline: StateFlow<Boolean> = _offline

    init {
        _all.value.filter { it.show.id in _enabled.value }.forEach { showCached(it.show) }
        watchDownloads()
    }

    /** Shows the saved list of [show], unless a fresh one is already there. */
    private fun showCached(show: Show) {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) { cache.load(show.id) } ?: return@launch
            set(show) { if (it.feed == null) it.copy(feed = saved) else it }
        }
    }

    /**
     * Called each time the app comes to the screen: updates the feeds if the phone is online.
     * Offline, it keeps what is shown and says so.
     */
    fun refreshIfOnline() {
        _offline.value = !isOnline()
        if (!_offline.value) refresh()
    }

    private fun isOnline(): Boolean {
        val cm = getApplication<Application>().getSystemService(ConnectivityManager::class.java)
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun download(episode: Episode, show: Show) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { downloadsStore.start(episode, show.title) }
            watchDownloads()
        }
    }

    /** Cancels or deletes the download of an episode. */
    fun deleteDownload(episodeId: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { downloadsStore.delete(episodeId) }
            watchDownloads()
        }
    }

    /** Days to keep downloads; [CleanupWorker] deletes them after that, in the background. */
    fun setKeepDays(days: Int) {
        _keepDays.value = days
        settings.edit().putInt(Downloads.KEY_KEEP_DAYS, days).apply()
    }

    /**
     * Reads the download states (the background cleanup may have deleted some), and keeps
     * reading them every second while any is running.
     */
    fun watchDownloads() {
        watcher?.cancel()
        watcher = viewModelScope.launch {
            while (true) {
                val all = withContext(Dispatchers.IO) { downloadsStore.all() }
                _downloads.value = all
                if (all.values.none { it is DownloadStatus.Running }) break
                delay(1_000)
            }
        }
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
        if (on && state.feed == null && !state.loading) {
            showCached(state.show)
            load(state.show)
        }
    }

    /** The user's order; shows added to [Shows] later go at the end. */
    private fun savedOrder(): List<Show> {
        val saved = settings.getString(KEY_ORDER, null)?.split(",").orEmpty()
        val byId = Shows.catalog.associateBy { it.id }
        return saved.mapNotNull(byId::get) + Shows.catalog.filter { it.id !in saved }
    }

    /**
     * The user's picked shows, or the default ones if they never changed them. Shows added
     * to the catalog since the last start are turned on if they are [Show.defaultOn].
     */
    private fun savedEnabled(): Set<String> {
        val catalog = Shows.catalog.map { it.id }
        val defaults = Shows.catalog.filter { it.defaultOn }.map { it.id }.toSet()
        val saved = settings.getString(KEY_SHOWS, null)?.split(",")
        val seen = settings.getString(KEY_SEEN, null)?.split(",")?.toSet()
        val enabled = enabledShows(catalog, defaults, saved, seen)
        settings.edit().apply {
            putString(KEY_SEEN, catalog.joinToString(","))
            // Save the shows turned on just now too: from now on they count as seen, and
            // only the saved list keeps them on at the next start.
            if (saved != null) putString(KEY_SHOWS, enabled.joinToString(","))
        }.apply()
        return enabled
    }

    fun setFullOnly(value: Boolean) {
        _fullOnly.value = value
        settings.edit().putBoolean(KEY_FULL_ONLY, value).apply()
    }

    /** Reloads the shown shows (skipping ones already loading); hidden ones load when turned on. */
    fun refresh() {
        _all.value.filter { it.show.id in _enabled.value && !it.loading }.forEach { load(it.show) }
    }

    private fun load(show: Show) {
        viewModelScope.launch {
            set(show) { it.copy(loading = true, error = null) }
            try {
                val feed = withContext(Dispatchers.IO) { fetch(show.feedUrl).also { cache.save(show.id, it) } }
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
        const val KEY_SEEN = "seenShows"
        const val KEY_CONTINUE = "continue"
    }
}

/**
 * Which shows to list. [saved]: the user's picks (null if never changed). [seen]: the catalog
 * ids at the last start (null before this was recorded: then every saved or default show
 * counts as seen). New default shows are added to the user's picks.
 */
fun enabledShows(
    catalog: List<String>,
    defaults: Set<String>,
    saved: List<String>?,
    seen: Set<String>?,
): Set<String> {
    if (saved == null) return defaults
    val picked = saved.filter { it in catalog }.toSet()
    val known = seen ?: (picked + defaults.filter { it in KNOWN_BEFORE_SEEN })
    return picked + defaults.filter { it !in known }
}

/** The default shows that existed before "seenShows" was recorded. */
private val KNOWN_BEFORE_SEEN = setOf(
    "hoy_por_hoy", "la_ventana", "hora_25", "boletines",
    "cualquier_tiempo_pasado_fue_anterior", "todo_concostrina", "sastre_y_maldonado",
)
