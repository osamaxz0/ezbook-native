package io.github.osamaxz0.ezbooknative.ui.quickadd

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import io.github.osamaxz0.ezbooknative.ui.icons.ExpandMore
import io.github.osamaxz0.ezbooknative.ui.icons.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.osamaxz0.ezbooknative.ui.components.parseCategoryColor
import io.github.osamaxz0.ezbooknative.ui.icons.ServerIcon
import io.github.osamaxz0.ezbooknative.ui.icons.ServerIconKind
import io.github.osamaxz0.ezbooknative.ui.theme.ezExtra
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import io.github.osamaxz0.ezbooknative.ui.theme.SheetMotion
import io.github.osamaxz0.ezbooknative.ui.components.panelAccessibility
import io.github.osamaxz0.ezbooknative.ui.components.rememberPanelFocus

/**
 * Category field.
 *
 * A read-only [OutlinedTextField] keeps it pixel-identical to every other form
 * row, and a transparent [Box] on top swallows the tap — a text field would
 * otherwise just take focus instead of opening the picker.
 */
@Composable
fun CategoryField(
    cats: List<CatItem>,
    selected: Long?,
    onOpen: () -> Unit,
) {
    val item = cats.firstOrNull { it.id == selected }
    Box(Modifier.fillMaxWidth()) {
        EllipsizedOutlinedField(
            value = item?.displayName ?: "",
            label = { Text("Category") },
            leadingIcon = if (item != null) {
                {
                    ServerIcon(
                        iconId = item.iconId,
                        iconType = item.iconType,
                        customUrl = item.iconUrl,
                        kind = ServerIconKind.Category,
                        tint = parseCategoryColor(item.color) ?: MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            } else null,
            trailingIcon = { Icon(Icons.Rounded.UnfoldMore, contentDescription = null) },
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics { },
        )
        Box(
            Modifier
                .matchParentSize()
                .clickable(
                    onClickLabel = "Select category",
                    role = Role.Button,
                    onClick = onOpen,
                )
                // The clickable node carries the announcement; the read-only
                // field below is cleared so nothing double-speaks.
                .semantics { contentDescription = "Category: ${item?.displayName ?: "none"}" },
        )
    }
}

private data class CatGroup(
    val parent: String?,
    val color: String?,
    val iconId: String?,
    val iconType: Int,
    val iconUrl: String?,
    val items: List<CatItem>,
)

/** Consecutive items sharing a parent become one group, keeping server order. */
private fun groupCategories(cats: List<CatItem>): List<CatGroup> {
    val out = mutableListOf<CatGroup>()
    for (c in cats) {
        val last = out.lastOrNull()
        if (c.parent == null) {
            out.add(CatGroup(null, c.color, c.iconId, c.iconType, c.iconUrl, listOf(c)))
        } else if (last != null && last.parent == c.parent) {
            out[out.lastIndex] = last.copy(items = last.items + c)
        } else {
            out.add(CatGroup(c.parent, c.parentColor ?: c.color, c.parentIconId, c.parentIconType, c.parentIconUrl, listOf(c)))
        }
    }
    return out
}

/**
 * Category picker.
 *
 * Deliberately **not** a `ModalBottomSheet`: it is an in-composition overlay
 * drawn on top of the still-composed quick-add form (blurred + scrimmed by the
 * caller), so it reads as a popup menu rather than another screen — no dialog
 * window and no sheet anchor state to fall over on. It stays shorter than the
 * screen and groups the subcategories under their main category, like the web
 * mobile picker.
 */
@Composable
fun CategoryPicker(
    cats: List<CatItem>,
    selected: Long?,
    onSelect: (Long) -> Unit,
    onClose: () -> Unit,
    onOpenManage: (() -> Unit)? = null,
    onRefresh: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var visible by remember { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    val motionAllowed = rememberMotionAllowed()
    val scrim by animateColorAsState(
        targetValue = if (visible) Color.Black.copy(alpha = 0.32f) else Color.Transparent,
        animationSpec = tween(220),
        label = "categoryScrim",
    )
    val panelFocus = rememberPanelFocus(visible)

    LaunchedEffect(Unit) {
        visible = true
        // A bottom-sheet picker opened from a text field inherits the IME that
        // field raised, which leaves the list half covered and the field itself
        // hidden behind the sheet. Drop both the keyboard and the focus as soon
        // as the sheet appears; tapping a field again brings the IME back.
        keyboard?.hide()
        focusManager.clearFocus()
    }

    fun close() {
        if (closing) return
        closing = true
        visible = false
        scope.launch {
            delay(230)
            onClose()
        }
    }

    BackHandler(enabled = true) { close() }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Resolved here: inside the panel's Column the BoxWithConstraintsScope
        // receiver is shadowed by ColumnScope, so maxHeight is not reachable.
        val panelMaxHeight = maxHeight * 0.60f
        Box(
            Modifier
                .fillMaxSize()
                .background(scrim)
                .clickable(
                    onClickLabel = "Dismiss",
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { close() },
        )

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            enter = SheetMotion.enter(motionAllowed),
                exit = SheetMotion.exit(motionAllowed),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().panelAccessibility("Category", panelFocus),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 18.dp,
            ) {
                Column {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 22.dp, end = 10.dp, top = 14.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Category",
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            modifier = Modifier.weight(1f),
                        )
                        // Always available (not only on the empty list): a
                        // populated list can be just as out of date.
                        if (onRefresh != null) {
                            IconButton(onClick = onRefresh) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh categories")
                            }
                        }
                        IconButton(onClick = { close() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                    }
                    HorizontalDivider(color = ezExtra.cardBorder)

                    if (cats.isEmpty()) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("No categories yet", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Create one from Manage categories, then refresh.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { onRefresh?.invoke() }) {
                                    Text("Refresh")
                                }
                                TextButton(onClick = { onOpenManage?.invoke() }) {
                                    Text("Manage categories")
                                }
                            }
                        }
                    } else {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(max = panelMaxHeight)
                                .verticalScroll(rememberScrollState())
                                .padding(top = 6.dp),
                        ) {
                            val groups = remember(cats) { groupCategories(cats) }
                            // Subcategories start folded so the picker stays a short
                            // list of main categories. Only the group holding the
                            // current selection opens, so the chosen row is visible.
                            var expandedGroups by remember(cats) {
                                mutableStateOf(
                                    cats.firstOrNull { it.id == selected }?.parent
                                        ?.let { setOf(it) } ?: emptySet(),
                                )
                            }
                            groups.forEachIndexed { index, group ->
                                if (group.parent != null) {
                                    val open = group.parent in expandedGroups
                                    GroupHeader(
                                        name = group.parent,
                                        color = group.color,
                                        iconId = group.iconId,
                                        iconType = group.iconType,
                                        iconUrl = group.iconUrl,
                                        expanded = open,
                                        selectedChild = group.items.firstOrNull { it.id == selected }?.name,
                                        topPadding = if (index == 0) 8.dp else 6.dp,
                                        onToggle = {
                                            expandedGroups = if (open) {
                                                expandedGroups - group.parent
                                            } else {
                                                expandedGroups + group.parent
                                            }
                                        },
                                    )
                                    AnimatedVisibility(
                                        visible = open,
                                        enter = if (motionAllowed) {
                                            expandVertically(
                                                animationSpec = spring(dampingRatio = 0.85f, stiffness = 520f),
                                                expandFrom = Alignment.Top,
                                            ) + fadeIn(tween(160))
                                        } else {
                                            fadeIn(tween(200))
                                        },
                                        exit = if (motionAllowed) {
                                            shrinkVertically(tween(180)) + fadeOut(tween(120))
                                        } else {
                                            fadeOut(tween(200))
                                        },
                                    ) {
                                        Column(Modifier.fillMaxWidth()) {
                                            group.items.forEach { item ->
                                                CategoryRow(
                                                    item = item,
                                                    selected = selected,
                                                    startPadding = 38.dp,
                                                    onClick = { onSelect(it); close() },
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    group.items.forEach { item ->
                                        CategoryRow(
                                            item = item,
                                            selected = selected,
                                            startPadding = 22.dp,
                                            topLevel = true,
                                            onClick = { onSelect(it); close() },
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * A main category that owns subcategories. Tapping it folds/unfolds its
 * children instead of selecting anything — parents are not valid categories in
 * ezBookkeeping, only leaves are.
 */
@Composable
private fun GroupHeader(
    name: String,
    color: String?,
    iconId: String?,
    iconType: Int,
    iconUrl: String?,
    expanded: Boolean,
    selectedChild: String?,
    topPadding: Dp,
    onToggle: () -> Unit,
) {
    val motionAllowed = rememberMotionAllowed()
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (motionAllowed) tween(200) else snap(),
        label = "groupChevron",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = topPadding)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                onClickLabel = if (expanded) "Collapse $name" else "Expand $name",
                role = Role.Button,
                onClick = onToggle,
            )
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val tint = parseCategoryColor(color) ?: MaterialTheme.colorScheme.primary
        Surface(
            modifier = Modifier.size(28.dp),
            shape = CircleShape,
            color = tint.copy(alpha = 0.14f),
        ) {
            ServerIcon(
                iconId = iconId,
                iconType = iconType,
                customUrl = iconUrl,
                kind = ServerIconKind.Category,
                tint = tint,
                modifier = Modifier.fillMaxSize().padding(6.dp),
            )
        }
        Text(
            name,
            style = MaterialTheme.typography.labelLargeEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        // Folded, the header still tells you what is currently chosen in it.
        if (!expanded && selectedChild != null) {
            Text(
                selectedChild,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            Icons.Rounded.ExpandMore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(18.dp)
                .rotate(rotation),
        )
    }
}

@Composable
private fun CategoryRow(
    item: CatItem,
    selected: Long?,
    startPadding: Dp,
    topLevel: Boolean = false,
    onClick: (Long) -> Unit,
) {
    val active = item.id == selected
    val bg by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent,
        animationSpec = tween(180),
        label = "categoryRowBg",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(role = Role.RadioButton) { onClick(item.id) }
            .padding(start = startPadding, end = 14.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val tint = parseCategoryColor(item.color) ?: MaterialTheme.colorScheme.primary
        Surface(
            modifier = Modifier.size(32.dp),
            shape = CircleShape,
            color = tint.copy(alpha = 0.14f),
        ) {
            ServerIcon(
                iconId = item.iconId,
                iconType = item.iconType,
                customUrl = item.iconUrl,
                kind = ServerIconKind.Category,
                tint = tint,
                modifier = Modifier.fillMaxSize().padding(7.dp),
            )
        }
        Text(
            item.name,
            style = MaterialTheme.typography.bodyLargeEmphasized,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        AnimatedVisibility(
            visible = active,
            enter = SheetMotion.popEnter(rememberMotionAllowed()),
            exit = SheetMotion.popExit(rememberMotionAllowed()),
        ) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
