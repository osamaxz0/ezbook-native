package io.github.osamaxz0.ezbooknative.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import io.github.osamaxz0.ezbooknative.ui.icons.ContentCopy
import io.github.osamaxz0.ezbooknative.ui.icons.DeleteSweep
import io.github.osamaxz0.ezbooknative.ui.icons.Download
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.focusable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.osamaxz0.ezbooknative.ui.theme.EzMono
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.osamaxz0.ezbooknative.core.Debug
import io.github.osamaxz0.ezbooknative.core.copyText
import io.github.osamaxz0.ezbooknative.core.shareText
import io.github.osamaxz0.ezbooknative.core.shareTextFile
import io.github.osamaxz0.ezbooknative.ui.components.AnchoredDialog
import io.github.osamaxz0.ezbooknative.ui.components.ReportDialog
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.onFocusChanged
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Full-screen log viewer.
 *
 * The old implementation was an AlertDialog holding a single huge Text, which
 * could not be scrolled to the end, filtered or searched. This is a proper
 * screen: live tail, tag filters, free-text search, follow/jump, copy, share,
 * clear — plus the crash reports written by [Debug] on this device, which used
 * to be invisible unless the last one happened to be surfaced at launch.
 *
 * Level chips, tag chips and the search field are independent: they combine.
 */
private data class LogEntry(
    val time: String,
    val tag: String,
    val message: String,
    val raw: String,
) {
    val isError: Boolean
        get() {
            val m = message.lowercase()
            return m.contains("error") || m.contains("fail") || m.contains("exception") ||
                m.contains("crash") || m.contains("fatal")
        }

    val isWarn: Boolean
        get() {
            val m = message.lowercase()
            return m.contains("warn") || m.contains("retry") || m.contains("timeout")
        }
}

private val LINE_RE = Regex("""^(\d{2}:\d{2}:\d{2}\.\d{3}) \[([^\]]+)] ?(.*)$""", RegexOption.DOT_MATCHES_ALL)

private fun parseLine(line: String): LogEntry {
    val m = LINE_RE.find(line)
    return if (m != null) {
        LogEntry(m.groupValues[1], m.groupValues[2], m.groupValues[3], line)
    } else {
        LogEntry("", "", line, line)
    }
}

/** File-safe timestamp for exported names, e.g. `2026-11-19-2315`. */
private fun stamp(): String =
    SimpleDateFormat("yyyy-MM-dd-HHmm", Locale.US).format(Date())

@Composable
fun LogScreen(onDismiss: () -> Unit, anchor: Rect? = null) {
    val ctx = LocalContext.current

    var tick by remember { mutableIntStateOf(0) }
    // The buffer keeps growing while this screen is open (polling, repo calls),
    // so sample it once a second rather than freezing at open time.
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            tick++
        }
    }

    var tab by remember { mutableIntStateOf(0) } // 0 = activity, 1 = crashes
    val crashes = remember(tick, tab) { if (tab == 1) Debug.crashFiles(ctx) else emptyList() }

    val titleFocus = remember { FocusRequester() }
    AnchoredDialog(
        onDismissRequest = onDismiss,
        anchor = anchor,
        fallbackOrigin = TransformOrigin(0.5f, 0.5f),
    ) { close ->
        LaunchedEffect(Unit) {
            withFrameNanos { }
            runCatching { titleFocus.requestFocus() }
        }
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { close { onDismiss() } }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            "App log",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier
                                .focusRequester(titleFocus)
                                .semantics { heading() }
                                .focusable(),
                        )
                    }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        label = { Text("Activity") },
                    )
                    FilterChip(
                        selected = tab == 1,
                        onClick = { tab = 1; tick++ },
                        label = {
                            Text(
                                if (crashes.isEmpty() && tab != 1) "Crashes"
                                else "Crashes · ${Debug.crashFiles(ctx).size}",
                            )
                        },
                    )
                }
                if (tab == 0) {
                    ActivityTab(tick)
                } else {
                    CrashTab(crashes, onChanged = { tick++ })
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.ActivityTab(tick: Int) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    val all = remember(tick) { Debug.snapshot().map(::parseLine) }
    var query by remember { mutableStateOf("") }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var selectedLevel by remember { mutableStateOf<String?>(null) } // null=All, error/warn/info
    var confirmClear by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<LogEntry?>(null) }

    val tags = remember(all) {
        all.map { it.tag }.filter { it.isNotBlank() }
            .groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }
            .take(10)
    }

    val filtered = remember(all, query, selectedTag, selectedLevel) {
        all.filter { e ->
            (selectedTag == null || e.tag == selectedTag) &&
                (selectedLevel == null ||
                    (selectedLevel == "error" && e.isError) ||
                    (selectedLevel == "warn" && e.isWarn && !e.isError) ||
                    (selectedLevel == "info" && !e.isError && !e.isWarn)) &&
                (query.isBlank() || e.raw.contains(query, ignoreCase = true))
        }
    }

    val listState = rememberLazyListState()
    var follow by remember { mutableStateOf(true) }
    val atBottom by remember { derivedStateOf { !listState.canScrollForward } }

    LaunchedEffect(filtered.size, follow) {
        if (follow && filtered.isNotEmpty()) listState.scrollToItem(filtered.lastIndex)
    }
    // Only a user drag pauses the tail; the programmatic scroll above must not.
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) follow = false
        }
    }
    LaunchedEffect(atBottom) {
        if (atBottom) follow = true
    }

    val visibleText = remember(filtered) { filtered.joinToString("\n") { it.raw } }

    // Header / actions row.
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            buildString {
                append("${all.size} ${if (all.size == 1) "entry" else "entries"}")
                if (filtered.size != all.size) append(" · ${filtered.size} shown")
                append(" · live")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = {
                if (copyText(ctx, "App log", visibleText)) {
                    android.widget.Toast
                        .makeText(ctx, "Log copied", android.widget.Toast.LENGTH_SHORT)
                        .show()
                }
            },
            enabled = filtered.isNotEmpty(),
        ) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy log")
        }
        IconButton(
            onClick = {
                val ok = shareTextFile(
                    ctx,
                    subject = "ezBookkeeping app log",
                    fileName = "ezbook-log-${stamp()}.txt",
                    text = visibleText,
                )
                if (!ok) shareText(ctx, "ezBookkeeping app log", visibleText)
            },
            enabled = filtered.isNotEmpty(),
        ) {
            Icon(Icons.Rounded.Download, contentDescription = "Export log file")
        }
        IconButton(
            onClick = { shareText(ctx, "ezBookkeeping app log", visibleText) },
            enabled = filtered.isNotEmpty(),
        ) {
            Icon(Icons.Rounded.Share, contentDescription = "Share log")
        }
        IconButton(
            onClick = { confirmClear = true },
            enabled = all.isNotEmpty(),
        ) {
            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear log")
        }
    }

    val biv1 = remember { BringIntoViewRequester() }
    val bivScope1 = rememberCoroutineScope()
    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        singleLine = true,
        placeholder = { Text("Filter log") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { query = "" }) {
                    Icon(Icons.Rounded.Clear, contentDescription = "Clear filter")
                }
            }
        },
        modifier = Modifier.bringIntoViewRequester(biv1)
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .onFocusChanged {
                if (it.isFocused) bivScope1.launch {
                    delay(300)
                    biv1.bringIntoView()
                }
            },
    )

    if (tags.isNotEmpty()) {
        // Wrap instead of scrolling (B-17): the horizontal scroll row cut the
        // last chip at the screen edge with no affordance saying more existed.
        FlowRow(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            FilterChip(
                selected = selectedTag == null && selectedLevel == null,
                onClick = { selectedTag = null; selectedLevel = null },
                label = { Text("All") },
            )
            FilterChip(
                selected = selectedLevel == "error",
                onClick = { selectedLevel = if (selectedLevel == "error") null else "error" },
                label = { Text("Errors") },
            )
            FilterChip(
                selected = selectedLevel == "warn",
                onClick = { selectedLevel = if (selectedLevel == "warn") null else "warn" },
                label = { Text("Warns") },
            )
            FilterChip(
                selected = selectedLevel == "info",
                onClick = { selectedLevel = if (selectedLevel == "info") null else "info" },
                label = { Text("Info") },
            )
            tags.forEach { (tag, count) ->
                FilterChip(
                    selected = selectedTag == tag,
                    onClick = { selectedTag = if (selectedTag == tag) null else tag },
                    label = { Text("$tag · $count", maxLines = 1) },
                )
            }
        }
    }

    HorizontalDivider(
        Modifier.padding(top = 8.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )

    Box(Modifier.fillMaxWidth().weight(1f)) {
        if (filtered.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    if (all.isEmpty()) "No log entries yet" else "Nothing matches that filter",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (all.isEmpty()) {
                        "Activity is recorded while the app runs."
                    } else {
                        "Try a different search or tag."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            // MARK: no SelectionContainer — mouse drag-selection here crashes
            // (IndexOutOfBoundsException in MultiSelectionLayout) when the ring
            // buffer evicts lines mid-gesture; header Copy/Share and the
            // per-row tap-to-open dialog cover the need.
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                itemsIndexed(filtered) { _, entry ->
                    LogRow(entry, onClick = { detail = entry })
                }
            }
        }

        if (!follow && filtered.isNotEmpty()) {
            SmallFloatingActionButton(
                onClick = {
                    scope.launch {
                        listState.animateScrollToItem(filtered.lastIndex)
                        follow = true
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Jump to latest")
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear the app log?") },
            text = { Text("Removes every line held in memory for this run. Stored crash reports are not touched.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        Debug.clear()
                        confirmClear = false
                        query = ""
                        selectedTag = null
                        selectedLevel = null
                    },
                ) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            },
        )
    }

    detail?.let { entry ->
        ReportDialog(
            title = if (entry.tag.isBlank()) "Log entry" else entry.tag,
            text = entry.raw,
            onDismiss = { detail = null },
            onCopy = {
                if (copyText(ctx, "Log entry", entry.raw)) {
                    android.widget.Toast
                        .makeText(ctx, "Line copied", android.widget.Toast.LENGTH_SHORT)
                        .show()
                }
            },
            onShare = { shareText(ctx, "ezBookkeeping log entry", entry.raw) },
        )
    }
}

@Composable
private fun CrashTab(crashes: List<File>, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    var open by remember { mutableStateOf<File?>(null) }
    var confirmDelete by remember { mutableStateOf<File?>(null) }

    if (crashes.isEmpty()) {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("No crash reports", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                "Crashes are captured automatically. Nothing has been recorded on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(crashes) { file ->
            CrashRow(
                file = file,
                onOpen = { open = file },
                onShare = { shareTextFile(ctx, "ezBookkeeping crash report", file.name, Debug.readCrash(file).orEmpty()) },
                onDelete = { confirmDelete = file },
            )
        }
    }

    open?.let { file ->
        val text = Debug.readCrash(file) ?: "The file could not be read."
        ReportDialog(
            title = file.name,
            text = text,
            onDismiss = { open = null },
            onCopy = {
                if (copyText(ctx, "ezBookkeeping crash report", text)) {
                    android.widget.Toast
                        .makeText(ctx, "Copied", android.widget.Toast.LENGTH_SHORT)
                        .show()
                }
            },
            onShare = { shareTextFile(ctx, "ezBookkeeping crash report", file.name, text) },
        )
    }

    confirmDelete?.let { file ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete this crash report?") },
            text = { Text(file.name) },
            confirmButton = {
                TextButton(
                    onClick = {
                        runCatching { file.delete() }
                        confirmDelete = null
                        onChanged()
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun CrashRow(
    file: File,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val when0 = remember(file) {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(file.lastModified()))
    }
    val size = remember(file) {
        val b = file.length()
        if (b < 1024) "$b B" else "${b / 1024} KB"
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth().clickable { onOpen() },
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    file.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = EzMono,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "$when0 · $size",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Rounded.Share, contentDescription = "Share crash report")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete crash report")
            }
        }
    }
}

@Composable
private fun LogRow(entry: LogEntry, onClick: () -> Unit) {
    val messageColor = when {
        entry.isError -> MaterialTheme.colorScheme.error
        entry.isWarn -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        color = if (entry.isError) {
            MaterialTheme.colorScheme.error.copy(alpha = 0.08f)
        } else {
            androidx.compose.ui.graphics.Color.Transparent
        },
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable { onClick() }
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            if (entry.time.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        entry.time,
                        fontFamily = EzMono,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        entry.tag,
                        fontFamily = EzMono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            // One line in the row (0.92.36, bughunt #20): a logged stack
            // trace is one entry with newlines, and it used to render in
            // full inline, ballooning the row. The tap-through single-entry
            // view carries the whole trace.
            Text(
                entry.message,
                fontFamily = EzMono,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = messageColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
