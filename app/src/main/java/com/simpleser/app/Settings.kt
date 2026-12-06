package com.simpleser.app

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Settings: which programmes to show, and how long to keep downloads. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: MainViewModel, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val all by vm.all.collectAsStateWithLifecycle()
    val enabled by vm.enabled.collectAsStateWithLifecycle()
    val keepDays by vm.keepDays.collectAsStateWithLifecycle()
    val downloads by vm.downloads.collectAsStateWithLifecycle()
    val continueMode by vm.continueMode.collectAsStateWithLifecycle()
    // The programme list is long: closed until tapped.
    var programmesOpen by rememberSaveable { mutableStateOf(false) }
    // The background cleanup may have deleted downloads since they were last read.
    LaunchedEffect(Unit) { vm.watchDownloads() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ajustes") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") }
                },
            )
        },
    ) { padding ->
        LazyColumn(contentPadding = padding, modifier = Modifier.fillMaxWidth()) {
            item {
                ProgrammesHeader(
                    picked = all.count { it.show.id in enabled },
                    total = all.size,
                    open = programmesOpen,
                    onClick = { programmesOpen = !programmesOpen },
                )
            }
            if (programmesOpen) items(all, key = { it.show.id }) { state ->
                val on = state.show.id in enabled
                Row(
                    Modifier.fillMaxWidth()
                        .clickable { vm.setEnabled(state.show.id, !on) }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = on, onCheckedChange = { vm.setEnabled(state.show.id, it) })
                    Text(state.show.title)
                }
            }
            item {
                SectionTitle("Al terminar un episodio")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                ) {
                    ContinueMode.entries.forEach { mode ->
                        FilterChip(
                            selected = mode == continueMode,
                            onClick = { vm.setContinueMode(mode) },
                            label = { Text(mode.label) },
                        )
                    }
                }
                Text(
                    "Sigue con el mismo programa, saltando los episodios ya escuchados (salvo si vuelves " +
                        "a escuchar uno ya terminado).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            item {
                SectionTitle("Eliminar descargas después de")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                ) {
                    Downloads.KEEP_DAYS.forEach { days ->
                        FilterChip(
                            selected = days == keepDays,
                            onClick = { vm.setKeepDays(days) },
                            label = { Text(if (days == 1) "1 día" else "$days días") },
                        )
                    }
                }
                val done = downloads.values.filterIsInstance<DownloadStatus.Done>()
                val mb = done.sumOf { it.file.length() } / 1_000_000
                Text(
                    when (done.size) {
                        0 -> "No hay episodios descargados."
                        1 -> "1 episodio descargado ($mb MB)."
                        else -> "${done.size} episodios descargados ($mb MB)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
                val context = LocalContext.current
                var noFilesApp by rememberSaveable { mutableStateOf(false) }
                OptionRow(
                    icon = { Icon(Icons.Filled.FolderOpen, contentDescription = null) },
                    title = "Abrir carpeta de descargas",
                    detail = if (noFilesApp) "No hay ninguna app de archivos que pueda abrirla."
                    else "En la app Archivos, como «simpleSER».",
                    onClick = { noFilesApp = !EpisodesProvider.open(context) },
                )
            }
            item { About() }
        }
    }
}

/** "Acerca de", laid out as About in yolibro and yoreader: version, build, commit, licence; link to the source; the unofficial-app note. */
@Composable
private fun About() {
    val context = LocalContext.current
    Column {
        HorizontalDivider(Modifier.padding(top = 8.dp))
        SectionTitle("Acerca de")
        OptionRow(
            icon = { Icon(Icons.Default.Info, contentDescription = null) },
            title = "simpleSER ${BuildConfig.VERSION_NAME}",
            detail = "Build ${BuildConfig.VERSION_CODE} · ${BuildConfig.GIT_COMMIT} · Licencia GPL-3.0",
        )
        OptionRow(
            icon = { Icon(Icons.Default.Code, contentDescription = null) },
            title = "Código fuente en GitHub",
            detail = REPO_URL.removePrefix("https://"),
            trailing = {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, Modifier.size(20.dp))
            },
            onClick = { openExternal(context, REPO_URL) },
        )
        Text(
            "App no oficial, sin relación con Cadena SER ni PRISA. El audio, los podcasts " +
                "y la marca SER son suyos.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

const val REPO_URL = "https://github.com/jorgonzalez/simpleSER"

/** An icon, a title and a detail line, optionally tappable (same as in yolibro and yoreader). */
@Composable
private fun OptionRow(
    icon: @Composable () -> Unit,
    title: String,
    detail: String,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        icon()
        Column(
            Modifier
                .weight(1f)
                .padding(start = 16.dp),
        ) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        trailing?.invoke()
    }
}

/** Opens [url] in the browser; does nothing if no app can open it. */
private fun openExternal(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: ActivityNotFoundException) {
        // No browser or app can handle it; nothing useful to do.
    }
}

/** "Programas" with how many are picked; tapping it opens or closes the list. */
@Composable
private fun ProgrammesHeader(picked: Int, total: Int, open: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            SectionTitle("Programas")
            Text(
                "$picked de $total elegidos",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, bottom = 8.dp),
            )
        }
        Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, if (open) "Cerrar" else "Abrir")
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp),
    )
}
