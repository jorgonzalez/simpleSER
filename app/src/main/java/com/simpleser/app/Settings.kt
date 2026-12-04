package com.simpleser.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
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
                    "Sigue con el mismo programa, saltando los episodios ya escuchados.",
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
            }
            item { About() }
        }
    }
}

/** A separator, then name, version, build, commit and licence, and a link to the source. */
@Composable
private fun About() {
    val uriHandler = LocalUriHandler.current
    Column(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 24.dp)) {
        HorizontalDivider()
        Text(
            "simpleSER ${BuildConfig.VERSION_NAME} · build ${BuildConfig.VERSION_CODE} " +
                "(${BuildConfig.GIT_COMMIT}) · Licencia GPL-3.0",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp),
        )
        Text(
            "Código fuente: github.com/jorgonzalez/simpleSER",
            style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.Underline),
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
                .clickable { uriHandler.openUri(SOURCE_URL) }
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

private const val SOURCE_URL = "https://github.com/jorgonzalez/simpleSER"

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
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}
