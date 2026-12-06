package com.simpleser.app

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.Player
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Same colours as the app icon: dark yellow on black.
private val Yellow = Color(0xFFD9A400)
private val Black = Color(0xFF111111)

@Composable
fun SimpleSerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Yellow,
            onPrimary = Black,
            secondaryContainer = Color(0xFF3A2F00), // selected filter chip
            onSecondaryContainer = Yellow,
            background = Color(0xFF121212),
            surface = Color(0xFF121212),
        ),
        content = content,
    )
}

/** What the player is doing, as Compose state. */
class PlayerUi {
    var currentId by mutableStateOf<String?>(null)
    var title by mutableStateOf("")
    var artist by mutableStateOf("")
    var isPlaying by mutableStateOf(false)
    var isBuffering by mutableStateOf(false)
    var position by mutableLongStateOf(0L)
    var duration by mutableLongStateOf(0L)
    var error by mutableStateOf<String?>(null)
    var speed by mutableFloatStateOf(1f)

    val isLive get() = currentId == Shows.LIVE_ID

    fun sync(p: Player) {
        val item = p.currentMediaItem
        currentId = item?.mediaId
        title = item?.mediaMetadata?.title?.toString().orEmpty()
        artist = item?.mediaMetadata?.artist?.toString().orEmpty()
        isPlaying = p.isPlaying
        isBuffering = p.playWhenReady && p.playbackState == Player.STATE_BUFFERING
        position = p.currentPosition
        duration = p.duration.takeIf { it != C.TIME_UNSET } ?: 0L
        speed = p.playbackParameters.speed
        error = p.playerError?.let { "No se pudo reproducir (${it.errorCodeName})" }
    }
}

@Composable
fun rememberPlayerUi(player: Player?): PlayerUi {
    val ui = remember { PlayerUi() }
    DisposableEffect(player) {
        if (player == null) return@DisposableEffect onDispose {}
        val listener = object : Player.Listener {
            override fun onEvents(p: Player, events: Player.Events) = ui.sync(p)
        }
        ui.sync(player)
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(player, ui.isPlaying) {
        while (player != null && ui.isPlaying) {
            ui.position = player.currentPosition
            delay(500)
        }
    }
    return ui
}

private fun playLive(player: Player, ui: PlayerUi) {
    if (ui.isLive && player.playWhenReady && ui.error == null) {
        player.pause()
        return
    }
    // Always start fresh, so resuming jumps to what is on air now, not where you paused.
    player.setMediaItem(liveItem())
    player.setPlaybackSpeed(1f)
    player.prepare()
    player.play()
}

/**
 * Plays [episode] from where it was left. Depending on [mode], the rest of the programme's
 * [shown] list follows in a queue, so the player goes on to the next episode by itself.
 */
private fun playEpisode(
    player: Player,
    ui: PlayerUi,
    positions: Positions,
    episode: Episode,
    state: ShowState,
    shown: List<Episode>,
    mode: ContinueMode,
    speed: Float,
    downloads: Map<String, DownloadStatus>,
) {
    if (ui.currentId == episode.id && ui.error == null) {
        if (player.playWhenReady) player.pause() else player.play()
        return
    }
    val queue = playQueue(shown, episode.id, mode, positions::isDone).ifEmpty { listOf(episode) }
    val items = queue.map {
        // A file deleted since the list was read: stream it instead.
        val file = (downloads[it.id] as? DownloadStatus.Done)?.file?.takeIf(File::exists)
        it.toMediaItem(state.show, state.feed?.imageUrl, file)
    }
    player.setMediaItems(items, 0, positions.get(episode.id))
    player.setPlaybackSpeed(speed)
    player.prepare()
    player.play()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(vm: MainViewModel, player: Player?, positions: Positions) {
    val shows by vm.shows.collectAsStateWithLifecycle()
    val fullOnly by vm.fullOnly.collectAsStateWithLifecycle()
    val speed by vm.speed.collectAsStateWithLifecycle()
    val downloads by vm.downloads.collectAsStateWithLifecycle()
    val offline by vm.offline.collectAsStateWithLifecycle()
    val continueMode by vm.continueMode.collectAsStateWithLifecycle()
    val ui = rememberPlayerUi(player)
    // Every time the app comes to the screen, update the feeds if there is internet.
    LifecycleStartEffect(vm) {
        vm.refreshIfOnline()
        vm.watchDownloads()
        onStopOrDispose {}
    }
    // All shows start closed; "" means none is open.
    var expanded by rememberSaveable { mutableStateOf("") }
    var reordering by rememberSaveable { mutableStateOf(false) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    // Re-read downloads when a programme opens: the background cleanup may have deleted some.
    LaunchedEffect(expanded) { vm.watchDownloads() }

    if (settingsOpen) {
        SettingsScreen(vm) { settingsOpen = false }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("simpleSER") },
                actions = {
                    IconButton(onClick = { reordering = !reordering }) {
                        if (reordering) Icon(Icons.Filled.Check, "Hecho")
                        else Icon(Icons.Filled.SwapVert, "Ordenar")
                    }
                    IconButton(onClick = vm::refreshIfOnline) { Icon(Icons.Filled.Refresh, "Actualizar") }
                    IconButton(onClick = { settingsOpen = true }) { Icon(Icons.Filled.Settings, "Ajustes") }
                },
            )
        },
        bottomBar = {
            // Always on screen: the mini player (while something is loaded) and the version line.
            Surface(tonalElevation = if (ui.currentId != null) 6.dp else 0.dp) {
                Column(Modifier.navigationBarsPadding()) {
                    if (ui.currentId != null && player != null) {
                        MiniPlayer(ui, player) {
                            val next = nextSpeed(ui.speed)
                            player.setPlaybackSpeed(next)
                            vm.setSpeed(next)
                        }
                    }
                    VersionLine()
                }
            }
        },
    ) { padding ->
        LazyColumn(contentPadding = padding, modifier = Modifier.fillMaxWidth()) {
            item {
                LiveCard(ui) { player?.let { playLive(it, ui) } }
            }
            if (offline) {
                item { Hint("Sin conexión: las listas no se han actualizado.") }
            }
            if (shows.isEmpty()) {
                item { Hint("No hay programas elegidos. Elígelos en Ajustes (la rueda de arriba).") }
            }
            item {
                FilterChip(
                    selected = fullOnly,
                    onClick = { vm.setFullOnly(!fullOnly) },
                    label = { Text("Solo programas completos") },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            shows.forEachIndexed { index, state ->
                val open = !reordering && expanded == state.show.id
                item(key = state.show.id) {
                    ShowHeader(
                        state = state,
                        open = open,
                        reordering = reordering,
                        canMoveUp = index > 0,
                        canMoveDown = index < shows.lastIndex,
                        onMove = { by -> vm.move(state.show.id, by) },
                        onClick = { expanded = if (open) "" else state.show.id },
                    )
                }
                if (open) {
                    val episodes = state.visibleEpisodes(fullOnly)
                    if (!state.loading && state.error == null && episodes.isEmpty()) {
                        item { Hint("No hay episodios") }
                    }
                    items(episodes, key = { state.show.id + "/" + it.id }) { episode ->
                        val download = downloads[episode.id]
                        EpisodeRow(
                            episode, state.show.title, ui, positions, download,
                            onDownload = { vm.download(episode, state.show) },
                            onDeleteDownload = { vm.deleteDownload(episode.id) },
                        ) {
                            player?.let {
                                playEpisode(it, ui, positions, episode, state, episodes, continueMode, speed, downloads)
                            }
                        }
                    }
                }
            }
            item { HorizontalDivider() }
        }
    }
}

@Composable
private fun LiveCard(ui: PlayerUi, onClick: () -> Unit) {
    val active = ui.isLive && (ui.isPlaying || ui.isBuffering)
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = Yellow, contentColor = Black),
        modifier = Modifier.fillMaxWidth().padding(16.dp),
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Radio, null, Modifier.size(40.dp))
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("Cadena SER", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(if (active) "Sonando en directo" else "Escuchar en directo")
                if (ui.isLive && ui.error != null) Text(ui.error!!, style = MaterialTheme.typography.bodySmall)
            }
            PlayPauseIcon(playing = active, buffering = ui.isLive && ui.isBuffering, size = 48)
        }
    }
}

@Composable
private fun ShowHeader(
    state: ShowState,
    open: Boolean,
    reordering: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMove: (Int) -> Unit,
    onClick: () -> Unit,
) {
    Column {
        HorizontalDivider()
        Row(
            Modifier.fillMaxWidth()
                .clickable(enabled = !reordering, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = if (reordering) 4.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(state.show.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (reordering) {
                IconButton(onClick = { onMove(-1) }, enabled = canMoveUp) {
                    Icon(Icons.Filled.ArrowUpward, "Subir")
                }
                IconButton(onClick = { onMove(1) }, enabled = canMoveDown) {
                    Icon(Icons.Filled.ArrowDownward, "Bajar")
                }
            } else {
                if (state.loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null)
            }
        }
        if (open && state.error != null) Hint("No se pudo cargar: ${state.error}")
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EpisodeRow(
    episode: Episode,
    showTitle: String,
    ui: PlayerUi,
    positions: Positions,
    download: DownloadStatus?,
    onDownload: () -> Unit,
    onDeleteDownload: () -> Unit,
    onClick: () -> Unit,
) {
    val current = ui.currentId == episode.id
    // Re-read the saved position when this row's playback state changes; the menu changes them too.
    var saved by remember(episode.id, current, ui.isPlaying) { mutableLongStateOf(positions.get(episode.id)) }
    var done by remember(episode.id, current, ui.isPlaying) { mutableStateOf(positions.isDone(episode.id)) }
    var menuOpen by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val position = if (current) ui.position else saved
    val details = listOfNotNull(
        episode.published?.let { DATE.format(Date(it)) },
        episode.durationSec?.let { formatDuration(it * 1000) },
        when {
            current && ui.error != null -> ui.error
            done && !current -> "escuchado"
            position > 0 && episode.durationSec != null ->
                "quedan " + formatDuration(episode.durationSec * 1000 - position)
            else -> null
        },
        when (download) {
            is DownloadStatus.Done -> "descargado"
            is DownloadStatus.Running -> "descargando" + (download.progress?.let { " ${(it * 100).toInt()} %" } ?: "")
            DownloadStatus.Failed -> "falló la descarga"
            null -> null
        },
    ).joinToString(" · ")

    // Long press (or a tap on the "escuchado" mark): a menu to share it or mark it as heard or not.
    Box {
        Row(
            Modifier.fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuOpen = true
                    },
                    onLongClickLabel = "Más opciones",
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                ScrollingText(
                    shortTitle(episode.title, showTitle),
                    color = if (current) Yellow else Color.Unspecified,
                    fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
                )
                Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            DownloadButton(episode.title, download, onDownload, onDeleteDownload)
            if (done && !current) {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.CheckCircle, "Escuchado", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                PlayPauseIcon(playing = current && ui.isPlaying, buffering = current && ui.isBuffering, size = 28)
            }
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text("Compartir enlace") },
                onClick = {
                    menuOpen = false
                    shareEpisode(context, episode)
                },
            )
            // The episode in the player keeps saving its position, so it can't be marked heard.
            if (done && !current) {
                DropdownMenuItem(
                    text = { Text("Marcar como no escuchado") },
                    onClick = {
                        positions.markNotDone(episode.id)
                        done = false
                        saved = 0L
                        menuOpen = false
                    },
                )
            } else if (!current) {
                DropdownMenuItem(
                    text = { Text("Marcar como escuchado") },
                    onClick = {
                        positions.markDone(episode.id)
                        done = true
                        saved = 0L
                        menuOpen = false
                    },
                )
            }
        }
    }
}

/**
 * Opens Android's share sheet with the episode's title and the address of its MP3, which
 * plays in any browser or podcast app. The feeds have no web page per episode.
 */
private fun shareEpisode(context: Context, episode: Episode) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_SUBJECT, episode.title)
        .putExtra(Intent.EXTRA_TEXT, episode.title + "\n" + episode.url)
    context.startActivity(Intent.createChooser(send, "Compartir episodio"))
}

/** Download, cancel (while running) or delete (when finished, after asking). */
@Composable
private fun DownloadButton(
    title: String,
    download: DownloadStatus?,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
) {
    var confirm by remember { mutableStateOf(false) }
    when (download) {
        null, DownloadStatus.Failed -> IconButton(onClick = onDownload) {
            Icon(Icons.Filled.Download, "Descargar", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        is DownloadStatus.Running -> IconButton(onClick = onDelete) {
            val progress = download.progress
            if (progress == null) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else CircularProgressIndicator({ progress }, Modifier.size(20.dp), strokeWidth = 2.dp)
        }
        is DownloadStatus.Done -> IconButton(onClick = { confirm = true }) {
            Icon(Icons.Filled.DownloadDone, "Descargado", tint = Yellow)
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("¿Eliminar la descarga?") },
            text = { Text(title) },
            confirmButton = { TextButton(onClick = { confirm = false; onDelete() }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun VersionLine() {
    Text(
        "simpleSER ${BuildConfig.VERSION_NAME} · build ${BuildConfig.VERSION_CODE} (${BuildConfig.GIT_COMMIT})",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    )
}

@Composable
private fun MiniPlayer(ui: PlayerUi, player: Player, onSpeedClick: () -> Unit) {
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)) {
        if (!ui.isLive && ui.duration > 0) {
            var dragging by remember { mutableStateOf(false) }
            var dragValue by remember { mutableFloatStateOf(0f) }
            Slider(
                value = if (dragging) dragValue else ui.position.toFloat().coerceIn(0f, ui.duration.toFloat()),
                valueRange = 0f..ui.duration.toFloat(),
                onValueChange = { dragging = true; dragValue = it },
                onValueChangeFinished = {
                    player.seekTo(dragValue.toLong())
                    ui.position = dragValue.toLong()
                    dragging = false
                },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                val shown = if (dragging) dragValue.toLong() else ui.position
                Text(formatClock(shown), style = MaterialTheme.typography.labelSmall)
                Text("-" + formatClock(ui.duration - shown), style = MaterialTheme.typography.labelSmall)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                ScrollingText(shortTitle(ui.title, ui.artist), fontWeight = FontWeight.SemiBold)
                Text(
                    ui.error ?: ui.artist,
                    maxLines = 1,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!ui.isLive) {
                TextButton(onClick = onSpeedClick) { Text(formatSpeed(ui.speed)) }
                IconButton(onClick = player::seekBack) { SkipIcon(forward = false, "Atrás 15 s") }
            }
            IconButton(onClick = {
                when {
                    ui.isLive -> playLive(player, ui)
                    ui.error != null -> { player.prepare(); player.play() }
                    player.playWhenReady -> player.pause()
                    else -> player.play()
                }
            }) {
                PlayPauseIcon(playing = ui.isPlaying, buffering = ui.isBuffering, size = 32)
            }
            if (!ui.isLive) {
                IconButton(onClick = player::seekForward) { SkipIcon(forward = true, "Adelante 15 s") }
            }
        }
    }
}

/** One line of text that scrolls continuously when it is too long to fit, so it can be read. */
/**
 * The circular arrow with "15" inside, like Material's Replay10 and Forward30 (there is no
 * 15 version). [forward] mirrors the arrow, not the number.
 */
@Composable
private fun SkipIcon(forward: Boolean, description: String) {
    Box(contentAlignment = Alignment.Center) {
        Icon(
            Icons.Filled.Replay, description,
            if (forward) Modifier.scale(scaleX = -1f, scaleY = 1f) else Modifier,
        )
        Text(
            "15",
            fontSize = 7.sp,
            lineHeight = 7.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 3.dp),
        )
    }
}

@Composable
private fun ScrollingText(
    text: String,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight = FontWeight.Normal,
) {
    Text(
        text,
        maxLines = 1,
        color = color,
        fontWeight = fontWeight,
        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
    )
}

@Composable
private fun PlayPauseIcon(playing: Boolean, buffering: Boolean, size: Int) {
    Box(Modifier.size(size.dp), contentAlignment = Alignment.Center) {
        when {
            buffering -> CircularProgressIndicator(Modifier.size((size * 0.7).dp), strokeWidth = 2.dp, color = LocalContentColor.current)
            playing -> Icon(Icons.Filled.Pause, "Pausa", Modifier.size(size.dp))
            else -> Icon(Icons.Filled.PlayArrow, "Reproducir", Modifier.size(size.dp))
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

private val DATE = SimpleDateFormat("EEE d MMM", Locale.forLanguageTag("es-ES"))

val SPEEDS = listOf(1f, 1.25f, 1.5f, 2f)

/** The next speed in [SPEEDS], back to 1x after the last. */
fun nextSpeed(current: Float): Float = SPEEDS.firstOrNull { it > current + 0.01f } ?: SPEEDS.first()

/** A saved speed that is no longer offered (x2,25, x2,50) becomes the fastest one left. */
fun offeredSpeed(saved: Float): Float = SPEEDS.lastOrNull { it <= saved + 0.01f } ?: SPEEDS.first()

/** "x1", "x1,25", "x1,50", "x2". */
fun formatSpeed(speed: Float): String =
    if (speed % 1f == 0f) "x" + speed.toInt()
    else "x" + String.format(Locale.forLanguageTag("es-ES"), "%.2f", speed)

/** "2 h 28 min", "45 min", "<1 min". */
fun formatDuration(ms: Long): String {
    val minutes = (ms / 60_000).coerceAtLeast(0)
    return when {
        minutes == 0L -> "<1 min"
        minutes < 60 -> "$minutes min"
        else -> "${minutes / 60} h ${minutes % 60} min"
    }
}

/** "1:02:03" or "2:03". */
fun formatClock(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
}
