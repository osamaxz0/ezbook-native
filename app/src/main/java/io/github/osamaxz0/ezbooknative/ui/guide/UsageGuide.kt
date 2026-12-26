package io.github.osamaxz0.ezbooknative.ui.guide

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.osamaxz0.ezbooknative.data.TokenStore
import io.github.osamaxz0.ezbooknative.data.Tx
import io.github.osamaxz0.ezbooknative.ui.components.CategoryBadge
import io.github.osamaxz0.ezbooknative.ui.components.TxRow
import io.github.osamaxz0.ezbooknative.ui.components.parseCategoryColor
import io.github.osamaxz0.ezbooknative.ui.stats.Donut
import io.github.osamaxz0.ezbooknative.ui.stats.StatSlice
import io.github.osamaxz0.ezbooknative.core.rememberMotionAllowed
import androidx.compose.animation.core.snap
import androidx.compose.ui.unit.IntOffset
import io.github.osamaxz0.ezbooknative.ui.components.SquishButton

/** Number of pages in the post-setup usage guide (0.96). */
internal const val USAGE_GUIDE_PAGE_COUNT = 8

/**
 * Post-wizard usage guide (U1, 0.96).
 *
 * Sits in AppRoot's outer overlay layer, above the tabs, below sheets. Shown
 * once when the setup wizard finishes and re-openable from Settings → About →
 * "How it works". Paged cards in short plain language; fully offline. Page 1's
 * "Add an account" opens the real [AccountEditorSheet] from AppRoot (this host
 * only requests it through [onOpenAddAccount]). The Details and Statistics
 * pages use the app's real components with sample data inside a clearly marked
 * "EXAMPLE" card — sample rows never touch the ledger.
 */
@Composable
internal fun UsageGuideHost(
    store: TokenStore,
    visible: Boolean,
    page: Int,
    onPageChange: (Int) -> Unit,
    onOpenAddAccount: () -> Unit,
    onDismiss: () -> Unit,
) {
    // 0.100.3: three-part gate (Effects Off / reduce-motion / TalkBack).
    val animate = rememberMotionAllowed()
    val guideSpatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val safePage = page.coerceIn(0, USAGE_GUIDE_PAGE_COUNT - 1)
    var dir by remember { mutableIntStateOf(1) }

    // Animate in even when opened in the same frame the wizard finishes: the
    // host starts hidden and flips after the first frame.
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(visible) { shown = visible }

    fun go(target: Int) {
        val t = target.coerceIn(0, USAGE_GUIDE_PAGE_COUNT - 1)
        dir = if (t >= safePage) 1 else -1
        onPageChange(t)
    }

    BackHandler(enabled = visible) {
        if (safePage > 0) go(safePage - 1) else onDismiss()
    }

    AnimatedVisibility(
        visible = shown,
        enter = if (animate) {
            fadeIn(tween(220)) + slideInVertically(guideSpatial) { it / 16 }
        } else {
            fadeIn(tween(200))
        },
        exit = if (animate) {
            fadeOut(tween(160)) + slideOutVertically(tween(180)) { it / 20 }
        } else {
            fadeOut(tween(200))
        },
        label = "usageGuide",
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "How it works · ${safePage + 1} of $USAGE_GUIDE_PAGE_COUNT",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (safePage < USAGE_GUIDE_PAGE_COUNT - 1) {
                        TextButton(onClick = onDismiss) { Text("Skip") }
                    }
                }

                AnimatedContent(
                    targetState = safePage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    transitionSpec = {
                        if (!animate) {
                            fadeIn(tween(200)) togetherWith fadeOut(tween(200))
                        } else {
                            val forward = dir >= 0
                            (slideInHorizontally(
                                animationSpec = guideSpatial,
                            ) { w -> if (forward) w else -w } + fadeIn(tween(220)))
                                .togetherWith(
                                    slideOutHorizontally(tween(180)) { w ->
                                        if (forward) -w / 4 else w / 4
                                    } + fadeOut(tween(160)),
                                )
                        }
                    },
                    label = "guidePage",
                ) { p ->
                    GuidePage(
                        page = p,
                        isLocal = store.isLocalConnection(),
                        animate = animate,
                        onOpenAddAccount = onOpenAddAccount,
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        repeat(USAGE_GUIDE_PAGE_COUNT) { i ->
                            val active = i == safePage
                            val width by animateDpAsState(
                                targetValue = if (active) 22.dp else 7.dp,
                                animationSpec = if (animate) tween(200) else snap(),
                                label = "guideDot",
                            )
                            val color by animateColorAsState(
                                targetValue = if (active) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                                },
                                animationSpec = if (animate) tween(200) else snap(),
                                label = "guideDotColor",
                            )
                            Box(
                                Modifier
                                    .padding(horizontal = 4.dp)
                                    .height(7.dp)
                                    .width(width)
                                    .clip(CircleShape)
                                    .background(color),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (safePage > 0) {
                            OutlinedButton(onClick = { go(safePage - 1) }) { Text("Back") }
                        }
                        Spacer(Modifier.weight(1f))
                        if (safePage < USAGE_GUIDE_PAGE_COUNT - 1) {
                            SquishButton(onClick = { go(safePage + 1) }) { Text("Next") }
                        } else {
                            SquishButton(onClick = onDismiss) { Text("Start using ezBookkeeping") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuidePage(
    page: Int,
    isLocal: Boolean,
    animate: Boolean,
    onOpenAddAccount: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            shape = MaterialTheme.shapes.extraLarge,
        ) {
            Column(
                Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (page) {
                    0 -> IntroPage(isLocal)
                    1 -> AccountPage(onOpenAddAccount)
                    2 -> CategoriesPage(isLocal)
                    3 -> AddTransactionPage(isLocal)
                    4 -> DetailsPage()
                    5 -> StatsPage(animate)
                    6 -> OfflinePage(isLocal)
                    else -> DonePage()
                }
            }
        }
    }
}

@Composable
private fun GuideTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineSmallEmphasized,
    )
}

@Composable
private fun GuideBody(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun GuideBullet(
    text: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier
                .padding(top = 7.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun ExampleBadge() {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            "EXAMPLE",
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@Composable
private fun IntroPage(isLocal: Boolean) {
    GuideTitle("A quick tour")
    GuideBody(
        "Here's how ezBookkeeping works and what changes offline. It takes " +
            "about a minute — skip it now and reopen it any time from Settings.",
    )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
    ) {
        Column(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                if (isLocal) "Your ledger is on this device" else "You're connected to your server",
                style = MaterialTheme.typography.titleSmallEmphasized,
            )
            Text(
                if (isLocal) {
                    "Everything lives on this phone only — no server, no sync. " +
                        "The same screens work with or without a network."
                } else {
                    "Your data syncs with the server. The app also keeps a copy " +
                        "on this phone so you can read and add changes offline."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    GuideBody("Accounts, categories, transactions, Details and Statistics are the same in both modes.")
}

@Composable
private fun AccountPage(onOpenAddAccount: () -> Unit) {
    GuideTitle("Start with an account")
    GuideBody(
        "Accounts are where money lives — cash, a bank account, a wallet, " +
            "a credit card. Every transaction belongs to one.",
    )
    GuideBullet("Cash, bank accounts and wallets are money you have.")
    GuideBullet("Credit cards and loans count as what you owe.")
    GuideBullet(
        "Find your accounts any time by tapping the Net assets card on Home, " +
            "or Settings → Manage accounts.",
    )
    SquishButton(
        onClick = onOpenAddAccount,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Add an account")
    }
    Text(
        "This opens the real Add account sheet. Save one and the tour moves " +
            "on — or tap Next to skip for now.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun CategoriesPage(isLocal: Boolean) {
    GuideTitle("Categories are ready")
    GuideBody(
        if (isLocal) {
            "New on-device ledgers start with the usual ezBookkeeping category " +
                "list — Food & Drink, Transport, Housing, and more for expenses, " +
                "income and transfers."
        } else {
            "Your server comes with its default categories — Food & Drink, " +
                "Transport, Housing, and more for expenses, income and transfers."
        },
    )
    GuideBullet("Edit, hide, recolor or add categories in Settings → Manage categories & tags.")
    GuideBullet("Each category belongs to one type: expense, income or transfer.")
    ExampleBadge()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        listOf(
            Triple("Food & Drink", "1", "ff6b22"),
            Triple("Transport", "300", "009688"),
            Triple("Clothing", "100", "673ab7"),
            Triple("Fun", "500", "ff2d55"),
        ).forEach { (label, icon, color) ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                CategoryBadge(
                    sampleTx(
                        id = icon.toLong(),
                        category = label,
                        iconId = icon,
                        color = color,
                    ),
                )
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun AddTransactionPage(isLocal: Boolean) {
    GuideTitle("Record a transaction")
    GuideBody(
        "Tap the + button on Home or Details to add an expense, income or " +
            "transfer between two accounts.",
    )
    if (isLocal) {
        GuideBullet("Entries save straight to this phone — nothing leaves it.")
    } else {
        GuideBullet(
            "Offline, the entry is saved on this phone with a waiting marker. " +
                "It goes to the server when you're back online.",
        )
    }
    GuideBullet("Add a note, tags or photos to any transaction.")
    GuideBullet("Tap a transaction to open it, or swipe it sideways to edit or delete.")
}

@Composable
private fun DetailsPage() {
    GuideTitle("See your month in Details")
    GuideBody("Details shows one month at a time, newest first.")
    GuideBullet("Use the Expense or Income cards to filter the month — the headline total updates.")
    GuideBullet("Swipe sideways or use the arrows to switch months.")
    GuideBullet("Search finds transactions in the months you've already opened on this phone.")
    GuideBullet("Tap a transaction for its full details, photos and tags.")
    ExampleBadge()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column {
            TxRow(
                tx = sampleTx(
                    id = 1,
                    category = "Food & Drink",
                    iconId = "1",
                    color = "ff6b22",
                    amount = 1250,
                    account = "Cash",
                    note = "Lunch",
                    type = Tx.TYPE_EXPENSE,
                ),
                decimalPlace = 2,
                currency = "USD",
                onClick = {},
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 18.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
            )
            TxRow(
                tx = sampleTx(
                    id = 2,
                    category = "Salary Income",
                    iconId = "2010",
                    color = "ff6b22",
                    amount = 350000,
                    account = "Bank",
                    note = "Monthly pay",
                    type = Tx.TYPE_INCOME,
                ),
                decimalPlace = 2,
                currency = "USD",
                onClick = {},
            )
        }
    }
}

@Composable
private fun StatsPage(animate: Boolean) {
    var selected by remember { mutableStateOf<String?>(null) }
    val primary = MaterialTheme.colorScheme.primary
    val slices = remember(primary) {
        listOf(
            StatSlice("food", "Food & Drink", 42000, parseCategoryColor("ff6b22") ?: primary),
            StatSlice("transport", "Transport", 18000, parseCategoryColor("009688") ?: primary),
            StatSlice("clothing", "Clothing", 12000, parseCategoryColor("673ab7") ?: primary),
            StatSlice("fun", "Fun", 8000, parseCategoryColor("ff2d55") ?: primary),
        )
    }
    GuideTitle("Statistics makes totals clear")
    GuideBody("The Statistics tab shows a donut of the month's spending by category.")
    GuideBullet("Tap a slice or swipe the chart to select a category; the list below follows it.")
    GuideBullet("Use the month switcher at the top, just like Details.")
    GuideBullet("Range totals adds up any date range — tap a row to open it in Details.")
    Row(verticalAlignment = Alignment.CenterVertically) {
        ExampleBadge()
        Spacer(Modifier.width(8.dp))
        Text(
            if (selected == null) "Tap a slice" else "Selected: ${slices.firstOrNull { it.key == selected }?.name ?: ""}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp),
        contentAlignment = Alignment.Center,
    ) {
        Donut(
            slices = slices,
            selectedKey = selected,
            animate = animate,
            onSliceTap = { key -> selected = if (selected == key) null else key },
            modifier = Modifier.size(190.dp),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "Total",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "800.00",
                style = MaterialTheme.typography.titleMediumEmphasized,
            )
        }
    }
}

@Composable
private fun OfflinePage(isLocal: Boolean) {
    if (isLocal) {
        GuideTitle("On this device")
        GuideBullet("No server and no sync: this ledger lives only on this phone, and works the same offline.")
        GuideBullet("One currency only, picked when you created it. It locks after your first transaction.")
        GuideBullet("Only one on-device ledger is supported. Delete it in Settings before creating another.")
        GuideBullet(
            "Deleting the ledger permanently wipes its data — there is no server copy. " +
                "Settings asks you to type its name first.",
        )
        GuideBullet("Photos you attach stay on this phone. Clearing the app cache never deletes a local ledger.")
        GuideBullet("To connect a server later, open Settings → Add instance.")
    } else {
        GuideTitle("Offline and sync")
        GuideBullet("Home, Details and Statistics read the last synced copy on this phone, so they still open offline.")
        GuideBullet(
            "Adds, edits and deletes made offline wait in a queue with a small marker, " +
                "then push when you're back online.",
        )
        GuideBullet(
            "If a transaction also changed on the server, the app keeps your row " +
                "and asks how to resolve the conflict.",
        )
        GuideBullet(
            "Categories and tags: pickers use the saved list. Manage shows saved data, " +
                "but changing it needs a connection.",
        )
        GuideBullet("Your profile and settings use the saved copy too, so Settings still opens offline.")
    }
}

@Composable
private fun DonePage() {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(28.dp),
        )
    }
    GuideTitle("That's the tour")
    GuideBody(
        "You're ready. Tap the + button to add your first transaction, or open " +
            "Settings to manage accounts, categories and appearance.",
    )
    GuideBullet("Reopen this guide any time in Settings → How it works.")
}

private fun sampleTx(
    id: Long,
    category: String,
    iconId: String,
    color: String,
    amount: Long = 0L,
    account: String = "Cash",
    note: String = "",
    type: Int = Tx.TYPE_EXPENSE,
): Tx = Tx(
    id = id,
    type = type,
    time = 1_766_000_000L + id,
    utcOffset = 0,
    sourceAmount = amount,
    destinationAmount = null,
    categoryId = id,
    categoryName = category,
    categoryColor = color,
    categoryIconId = iconId,
    categoryIconType = 0,
    accountName = account,
    destinationAccountName = null,
    comment = note,
    editable = true,
)
