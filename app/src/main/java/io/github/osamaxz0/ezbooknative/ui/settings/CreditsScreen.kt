package io.github.osamaxz0.ezbooknative.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import androidx.compose.ui.draw.rotate
import io.github.osamaxz0.ezbooknative.ui.icons.ExpandMore
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.osamaxz0.ezbooknative.R
import io.github.osamaxz0.ezbooknative.core.openUrl
import io.github.osamaxz0.ezbooknative.ui.components.CookieAvatar
import io.github.osamaxz0.ezbooknative.ui.components.EzCard
import io.github.osamaxz0.ezbooknative.ui.components.SectionHeader
import io.github.osamaxz0.ezbooknative.ui.components.accentColorFromImage
import io.github.osamaxz0.ezbooknative.ui.icons.ChevronLeft
import io.github.osamaxz0.ezbooknative.ui.icons.ChevronRight
import io.github.osamaxz0.ezbooknative.ui.icons.Dns
import io.github.osamaxz0.ezbooknative.ui.icons.Image
import io.github.osamaxz0.ezbooknative.ui.icons.PhoneAndroid
import io.github.osamaxz0.ezbooknative.ui.icons.TextFields
import io.github.osamaxz0.ezbooknative.ui.theme.ezExtra

private const val URL_UPSTREAM = "https://github.com/mayswind/ezbookkeeping"
private const val URL_ASTRA = "https://github.com/WollyDev24/Astra"
private const val URL_WOLLY = "https://github.com/WollyDev24/"
private const val URL_PROPLUSK = "https://www.tiktok.com/@pro.plus.k"
private const val URL_OSAMA = "https://laptoo.dev/osama"
private const val URL_OPENCODE_MOBILE = "https://github.com/anomalyco/opencode-mobile"

/** MIT notice carried alongside the ported photo viewer (see THIRD_PARTY_NOTICES.md). */
private const val MIT_OPENCODE_MOBILE =
    "MIT License\n\nCopyright (c) 2026 Anomaly\n\n" +
        "Permission is hereby granted, free of charge, to any person obtaining a copy " +
        "of this software and associated documentation files (the \"Software\"), to deal " +
        "in the Software without restriction, including without limitation the rights " +
        "to use, copy, modify, merge, publish, distribute, sublicense, and/or sell " +
        "copies of the Software, and to permit persons to whom the Software is " +
        "furnished to do so, subject to the following conditions:\n\n" +
        "The above copyright notice and this permission notice shall be included in all " +
        "copies or substantial portions of the Software.\n\n" +
        "THE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR " +
        "IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, " +
        "FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE " +
        "AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER " +
        "LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, " +
        "OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE " +
        "SOFTWARE."

/** A Credits link waiting for the "where are you going" confirmation dialog. */
private data class CreditLink(
    val title: String,
    val url: String,
    val notice: String? = null,
)

/**
 * Credits as a full screen (0.94.3, owner: "an actual screen not a popup"),
 * restructured in 0.98.0: app logo in a floating circle ring, what the app
 * is (Server / Serverless), what it is built with, and the people behind it.
 */
@Composable
internal fun CreditsScreen(version: String, onBack: () -> Unit) {
    BackHandler { onBack() }
    val ctx = LocalContext.current
    val linkColor = MaterialTheme.colorScheme.primary
    var pendingLink by remember { mutableStateOf<CreditLink?>(null) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 4.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Back")
                }
                Text("Credits", style = MaterialTheme.typography.headlineSmallEmphasized)
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // ── header ──────────────────────────────────────────────
                EzCard {
                    Column(
                        Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AppLogoBadge()
                        Spacer(Modifier.height(12.dp))
                        Text("ezBookkeeping Native", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Version $version",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "An unofficial client for the ezBookkeeping server, with offline serverless (ledger) support.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Not affiliated with the upstream project.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // ── maintainer ──────────────────────────────────────────
                SectionHeader(
                    title = "Maintainer",
                    icon = Icons.Rounded.AccountCircle,
                    description = "The one and only.",
                )
                EzCard {
                    PersonRow(
                        seed = "osama",
                        photoRes = R.drawable.credit_osama,
                        name = "Osama",
                        description = AnnotatedString("Main maintainer"),
                        onClick = { pendingLink = CreditLink("Osama", URL_OSAMA) },
                    )
                }

                // ── how it works ────────────────────────────────────────
                SectionHeader(
                    title = "How it works",
                    icon = Icons.Rounded.Info,
                    description = "Two ways to keep your ledger.",
                )
                EzCard {
                    SettingRow(
                        icon = Icons.Rounded.Dns,
                        title = "Server",
                        subtitle = "Self-hosted mode \u2014 talks to your own ezBookkeeping server",
                        onClick = { pendingLink = CreditLink("ezBookkeeping server", URL_UPSTREAM) },
                    )
                    HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
                    SettingRow(
                        icon = Icons.Rounded.PhoneAndroid,
                        title = "Serverless",
                        subtitle = "Local mode \u2014 the ledger lives on this device, no server needed",
                    )
                }

                // ── built with ──────────────────────────────────────────
                SectionHeader(
                    title = "Built with",
                    icon = Icons.Rounded.Build,
                    description = "Libraries, fonts and icons.",
                )
                EzCard {
                    ExpandableSettingRow(
                        icon = Icons.Rounded.Build,
                        title = "Libraries",
                        onOpenLink = { link -> pendingLink = link },
                        entries = listOf(
                            LibraryEntry("Material 3 Expressive", "Style, motion and themes adapted from Astra", URL_ASTRA),
                            LibraryEntry("AndroidX / Compose Material 3", "The UI toolkit the whole app is built on"),
                            LibraryEntry("Coil", "Async image loading for receipts, photos and avatars"),
                            LibraryEntry("Room", "Local database for the cached mirror and serverless ledgers"),
                            LibraryEntry("Kotlin coroutines", "Concurrency for sync, the offline queue and everything async"),
                        ),
                    )
                    HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
                    ExpandableSettingRow(
                        icon = Icons.Rounded.TextFields,
                        title = "Type & icons",
                        onOpenLink = { link -> pendingLink = link },
                        entries = listOf(
                            LibraryEntry("Google Sans Flex", "The app typeface (variable, ROND axis)"),
                            LibraryEntry("IBM Plex Sans Arabic", "Arabic glyph fallback, merged into the Flex typeface"),
                            LibraryEntry("JetBrains Mono", "Monospace for logs and crash reports"),
                            LibraryEntry("Line Awesome", "Bundled icon subsets for accounts and categories"),
                        ),
                    )
                    HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
                    SettingRow(
                        icon = Icons.Rounded.Image,
                        title = "Photo Viewer",
                        subtitle = "Ported from opencode-mobile (MIT)",
                        onClick = {
                            pendingLink = CreditLink(
                                title = "Photo Viewer",
                                url = URL_OPENCODE_MOBILE,
                                notice = MIT_OPENCODE_MOBILE,
                            )
                        },
                    )
                }

                // ── thanks ──────────────────────────────────────────────
                SectionHeader(
                    title = "Thank you",
                    icon = Icons.Rounded.Favorite,
                    description = "The people who helped make this.",
                )
                EzCard {
                    PersonRow(
                        seed = "wolly",
                        photoRes = R.drawable.credit_wolly,
                        name = "Wolly",
                        description = linkedText(
                            plain = "M3E style and themes, from Astra",
                            linkWord = "Astra",
                            url = URL_ASTRA,
                            linkColor = linkColor,
                            onOpen = { pendingLink = CreditLink("Astra", URL_ASTRA) },
                        ),
                        onClick = { pendingLink = CreditLink("Wolly", URL_WOLLY) },
                    )
                    HorizontalDivider(color = ezExtra.cardBorder.copy(alpha = 0.5f))
                    PersonRow(
                        seed = "proplusk",
                        photoRes = R.drawable.credit_proplusk,
                        name = "ProPlusK",
                        description = AnnotatedString("Tester"),
                        onClick = { pendingLink = CreditLink("ProPlusK", URL_PROPLUSK) },
                    )
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }

    pendingLink?.let { link ->
        CreditLinkDialog(
            link = link,
            onDismiss = { pendingLink = null },
            onOpen = {
                pendingLink = null
                openUrl(ctx, link.url)
            },
        )
    }
}

/**
 * Confirm-where-you-are-going dialog for every Credits link (0.105.2): names
 * the destination before leaving the app, and carries the third-party notice
 * for entries that adapt someone else's code (Photo Viewer / MIT).
 */
@Composable
private fun CreditLinkDialog(
    link: CreditLink,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(link.title) },
        text = {
            Column(
                Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (link.notice != null) {
                    Text(
                        link.notice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                } else {
                    Text(
                        "You're about to leave the app and open this link in your browser:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                }
                Text(
                    link.url,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onOpen) { Text("Open link") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

/** Builds a description with one clickable word, styled in the theme primary. */
private fun linkedText(
    plain: String,
    linkWord: String,
    url: String,
    linkColor: Color,
    onOpen: () -> Unit,
): AnnotatedString {
    val start = plain.indexOf(linkWord)
    if (start < 0) return AnnotatedString(plain)
    return buildAnnotatedString {
        append(plain.substring(0, start))
        withLink(
            LinkAnnotation.Clickable(
                tag = url,
                styles = TextLinkStyles(
                    style = SpanStyle(color = linkColor, fontWeight = FontWeight.SemiBold),
                ),
                linkInteractionListener = { onOpen() },
            ),
        ) {
            append(linkWord)
        }
        append(plain.substring(start + linkWord.length))
    }
}

/**
 * The colored app logo in a circle tile with a floating 2 dp primary ring —
 * the same Play-style outline as [CookieAvatar], plain circle instead of a
 * cookie. The ring never touches the art.
 */
@Composable
private fun AppLogoBadge() {
    val ring = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .size(76.dp)
            .semantics { contentDescription = "ezBookkeeping Native app logo" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .drawBehind {
                    drawCircle(
                        color = ring,
                        radius = size.minDimension / 2f - 1.dp.toPx(),
                        style = Stroke(width = 2.dp.toPx()),
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            // 62 dp tile inside the 72 dp ring box: the ring floats 3 dp clear.
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFFE3A06A), Color(0xFFB5602B))),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                // The adaptive foreground PNG carries the launcher's safe-zone
                // padding (~40% of the canvas is empty), so it is scaled up to
                // let the receipt art fill the circular tile.
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { scaleX = 1.45f; scaleY = 1.45f },
                )
            }
        }
    }
}

/**
 * A person row in the Credits screen: a [CookieAvatar] circle photo with the
 * rotating cookie ring, name, and a description that may carry a linked word.
 */
@Composable
private fun PersonRow(
    seed: String,
    photoRes: Int,
    name: String,
    description: AnnotatedString,
    onClick: (() -> Unit)? = null,
) {
    var accent by remember(photoRes) { mutableStateOf<Color?>(null) }
    val content: @Composable () -> Unit = {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CookieAvatar(
                seed = seed,
                modifier = Modifier.size(48.dp),
                outlineColor = accent,
            ) {
                AsyncImage(
                    model = photoRes,
                    contentDescription = "$name's profile picture",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    onSuccess = { accent = accentColorFromImage(it.result.image) },
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onClick != null) {
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    if (onClick != null) {
        Surface(onClick = onClick, color = Color.Transparent) { content() }
    } else {
        content()
    }
}


/** One entry inside an [ExpandableSettingRow]'s expanded list. */
private data class LibraryEntry(
    val name: String,
    val description: String,
    val url: String? = null,
)

/**
 * A settings row that has no subtitle and expands to show its entries as
 * compact subrows (0.98.0, owner: "one Libraries row, expandable"). The chevron
 * turns 180 degrees; motion gate OFF snaps.
 */
@Composable
private fun ExpandableSettingRow(
    icon: ImageVector,
    title: String,
    entries: List<LibraryEntry>,
    onOpenLink: (CreditLink) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val motionAllowed = rememberMotionAllowed()
    val chevron by animateFloatAsState(
        if (open) 180f else 0f,
        animationSpec = if (motionAllowed) spring(visibilityThreshold = 0.01f) else snap(),
        label = "creditsChevron",
    )
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { open = !open }
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(38.dp),
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(9.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            Icon(
                Icons.Rounded.ExpandMore,
                contentDescription = if (open) "Collapse $title" else "Expand $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.rotate(chevron),
            )
        }
        AnimatedVisibility(
            visible = open,
            enter = if (motionAllowed) {
                expandVertically(expandFrom = Alignment.Top) + fadeIn()
            } else {
                fadeIn(tween(200))
            },
            exit = if (motionAllowed) {
                shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
            } else {
                fadeOut(tween(200))
            },
        ) {
            Column(Modifier.padding(bottom = 6.dp)) {
                entries.forEach { entry ->
                    val rowMod = Modifier
                        .fillMaxWidth()
                        .then(
                            if (entry.url != null) {
                                Modifier.clickable(role = Role.Button) {
                                    onOpenLink(CreditLink(entry.name, entry.url))
                                }
                            } else Modifier
                        )
                        .padding(start = 70.dp, end = 18.dp, top = 6.dp, bottom = 6.dp)
                    Column(rowMod) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                entry.name,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            if (entry.url != null) {
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Text(
                            entry.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val content: @Composable (Modifier) -> Unit = { rowModifier ->
        Row(
            rowModifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(38.dp),
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(9.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onClick != null) {
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    if (onClick != null) {
        Surface(onClick = onClick, color = Color.Transparent, modifier = modifier) { content(Modifier) }
    } else {
        content(modifier)
    }
}
