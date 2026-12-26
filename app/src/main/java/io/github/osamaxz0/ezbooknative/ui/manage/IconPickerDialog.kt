package io.github.osamaxz0.ezbooknative.ui.manage

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.osamaxz0.ezbooknative.ui.icons.ACCOUNT_ICONS
import io.github.osamaxz0.ezbooknative.ui.icons.ACCOUNT_ICON_DESCRIPTIONS
import io.github.osamaxz0.ezbooknative.ui.icons.CATEGORY_ICONS
import io.github.osamaxz0.ezbooknative.ui.icons.CATEGORY_ICON_DESCRIPTIONS
import io.github.osamaxz0.ezbooknative.ui.icons.ServerIcon
import io.github.osamaxz0.ezbooknative.ui.icons.ServerIconKind
import io.github.osamaxz0.ezbooknative.ui.icons.filterIconIds
import io.github.osamaxz0.ezbooknative.ui.icons.iconDescription
import io.github.osamaxz0.ezbooknative.ui.components.AnchoredDialog
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.focus.onFocusChanged
import kotlinx.coroutines.launch

/**
 * Full-screen, searchable replacement for the inline grid that used to render
 * all 236 upstream glyphs at once (and scrolled the form out from under the
 * user). One 8-column grid, no grouping — the upstream icon ids already
 * cluster related glyphs in list order.
 *
 * Search matches the glyph's human description ([filterIconIds], from
 * `IconDescriptions.kt`) or its numeric id, case-insensitively; the
 * description also renders as a small label under each glyph.
 */
@Composable
internal fun IconPickerDialog(
    currentId: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
    // Account and category glyph namespaces differ (0.92.37): the picker
    // must offer + render the same map the save will be interpreted with.
    kind: ServerIconKind = ServerIconKind.Category,
    anchor: Rect? = null,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val iconMap = if (kind == ServerIconKind.Account) ACCOUNT_ICONS else CATEGORY_ICONS
    val descriptions =
        if (kind == ServerIconKind.Account) ACCOUNT_ICON_DESCRIPTIONS else CATEGORY_ICON_DESCRIPTIONS
    val allIds = remember(kind) { iconMap.keys.toList() }
    val trimmedQuery = query.trim()
    // Name-or-number search (`filterIconIds`); empty shows everything.
    val shown = filterIconIds(allIds, descriptions, trimmedQuery)
    val searchFocus = remember { FocusRequester() }

    AnchoredDialog(
        onDismissRequest = onDismiss,
        anchor = anchor,
        fallbackOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.5f),
    ) { close ->
        LaunchedEffect(Unit) {
            withFrameNanos { }
            runCatching { searchFocus.requestFocus() }
        }
        Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().imePadding()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 44.dp, start = 6.dp, end = 6.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { close { onDismiss() } }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Pick an icon", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${iconMap.size} glyphs · search by name or number",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                val biv1 = remember { BringIntoViewRequester() }

                val bivScope1 = rememberCoroutineScope()
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search") },
                    placeholder = { Text("e.g. wallet, plane or 51") },
                    singleLine = true,
                    modifier = Modifier.focusRequester(searchFocus)
                        .bringIntoViewRequester(biv1)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .onFocusChanged { if (it.isFocused) bivScope1.launch {
                kotlinx.coroutines.delay(300)
                biv1.bringIntoView()
            } },
                )

                if (shown.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            "no icon matches \"$trimmedQuery\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        // Adaptive, not Fixed(8): eight fixed columns in a
                        // 360 dp window minus padding/spacing leaves ~31 dp
                        // per cell, so the 40 dp circles overlapped and read
                        // as "crushed". A minimum cell size lets the grid
                        // pick 4-6 columns per screen width.
                        columns = GridCells.Adaptive(minSize = 64.dp),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(shown, key = { it }) { id ->
                            val isSel = id == currentId
                            val description = iconDescription(descriptions, id)
                            // Whole cell (glyph + label) is the tap target; the
                            // merged semantics name it for TalkBack. Pick/dismiss
                            // behaviour is unchanged from the circle-only cell.
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = description
                                    }
                                    .clickable(
                                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                    ) {
                                        close {
                                            onPick(id)
                                            onDismiss()
                                        }
                                    }
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (isSel) {
                                                Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                            } else {
                                                Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ServerIcon(
                                        iconId = id,
                                        iconType = 0,
                                        customUrl = null,
                                        kind = kind,
                                        modifier = Modifier.size(30.dp),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Text(
                                    description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(start = 2.dp, top = 3.dp, end = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
