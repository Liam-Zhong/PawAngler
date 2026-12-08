package org.chlzhong.pawangler

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.MultiChoiceSegmentedButtonRow
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.annotation.DrawableRes
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val WIDE_BREAKPOINT_DP = 840

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodexApp(vm: CodexViewModel) {
    val load by vm.load.collectAsStateWithLifecycle()
    val done by vm.done.collectAsStateWithLifecycle()
    val starred by vm.starred.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val filters by vm.filters.collectAsStateWithLifecycle()
    val pendingRestore by vm.pendingRestore.collectAsStateWithLifecycle()
    val live by vm.livePhase.collectAsStateWithLifecycle()

    val ctx = LocalContext.current
    val labels = rememberLabels()
    // The data (names, descriptions) follows the UI language. The first call loads it; later calls reload it quietly.
    val lang = rememberContentLang()
    LaunchedEffect(lang) { vm.setLanguage(lang) }

    // Live filter: while the app is visible, re-read the game clock at every whole minute (the phase and the countdown can only
    // change then). repeatOnLifecycle stops the loop in the background and restarts it, with an immediate refresh, on return.
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(settings.liveFilter) {
        if (!settings.liveFilter) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                vm.refreshLivePhase()
                delay(millisToNextMinute())
            }
        }
    }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // Scrolling down collapses the whole top bar, scrolling up brings it back at once (with a spring snap).
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val cs = MaterialTheme.colorScheme
    val wide = LocalConfiguration.current.screenWidthDp >= WIDE_BREAKPOINT_DP

    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var showShare by rememberSaveable { mutableStateOf(false) }
    var showReset by rememberSaveable { mutableStateOf(false) }
    var showStats by rememberSaveable { mutableStateOf(false) }
    var fabOpen by rememberSaveable { mutableStateOf(false) } // whether the bottom-right filter button is expanded
    var facet by rememberSaveable { mutableStateOf<String?>(null) } // the filter category panel that is open
    var sortOpen by remember { mutableStateOf(false) }
    var settingsPage by rememberSaveable { mutableStateOf<String?>(null) } // null = Settings closed
    // Search: tapping the magnifier turns the top bar into a search field; closing it clears the query.
    var searching by rememberSaveable { mutableStateOf(settings.startInSearch) }
    val searchFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val closeSearch: () -> Unit = {
        searching = false
        vm.setQuery("")
        focusManager.clearFocus()
    }
    BackHandler(enabled = searching) { closeSearch() }
    LaunchedEffect(searching) {
        if (searching) {
            delay(80)
            runCatching { searchFocus.requestFocus() }
        }
    }

    val fishList = (load as? LoadState.Ready)?.fish ?: emptyList()
    val gameTabs = (load as? LoadState.Ready)?.gameTabs ?: emptyList()
    // Swipe order of the detail cards: fixed when a card is opened, so changing the collection state while swiping
    // (e.g. completing a fish under the "incomplete" filter) does not shift the pages.
    var pagerIds by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    val ready = load is LoadState.Ready
    val selected = selectedId?.let { id -> fishList.firstOrNull { it.id == id } }
    // Per-fish progress bitmasks: each grid card only receives its own Int, so collecting one quality recomposes one card.
    val masks = remember(done) { progressMasks(done) }
    // One filtering + grouping pass, shared by the grid, the result counter and the detail pager's order.
    // Several picks inside one filter category are OR-ed, different categories are AND-ed.
    val shown = remember(fishList, done, starred, filters) { fishList.filter { filters.matches(it, done, starred) } }
    val sections = remember(shown, settings.sortMode, settings.fightDescending, gameTabs) {
        buildSections(shown, settings.sortMode, gameTabs, settings.fightDescending)
    }

    val undoLabel = stringResource(R.string.action_undo)

    /** Shows a snackbar; with [undo] it gets an "Undo" button. */
    fun notify(message: String, undo: (() -> Unit)? = null) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(
                message = message,
                actionLabel = if (undo != null) undoLabel else null,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) undo?.invoke()
        }
    }

    LaunchedEffect(Unit) {
        vm.messages.collect { m ->
            val reason = m.reason
            notify(if (reason != null) ctx.getString(m.res, ctx.getString(reason)) else ctx.getString(m.res))
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> if (uri != null) vm.exportTo(uri) }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) vm.prepareRestore(uri) }

    val actions = remember(vm) {
        FilterActions(
            setStatus = vm::setStatus,
            toggleSeason = vm::toggleSeason,
            toggleTime = vm::toggleTime,
            toggleWeather = vm::toggleWeather,
            toggleLocation = vm::toggleLocation,
            toggleRod = vm::toggleRod,
            toggleGear = vm::toggleGear,
            clear = vm::clearFilters,
        )
    }

    val onSetAll: (Fish, Boolean) -> Unit = { f, collected ->
        val before = done
        vm.setAll(f, collected)
        if (!wide) selectedId = null
        notify(
            ctx.getString(if (collected) R.string.msg_all_collected else R.string.msg_cleared, f.name),
        ) { vm.restore(before) }
    }

    // Not remembered on purpose: onReset reads the current `done`. It is only used while Settings is open.
    val settingsActions = SettingsActions(
        setThemeMode = vm::setThemeMode,
        setDynamicColor = vm::setDynamicColor,
        setPureBlack = vm::setPureBlack,
        setLanguage = AppLanguage::apply,
        setCardSize = vm::setCardSize,
        setShowQualityDots = vm::setShowQualityDots,
        setGrayscale = vm::setGrayscale,
        setSortMode = vm::setSortMode,
        setFightDescending = vm::setFightDescending,
        setStartInSearch = vm::setStartInSearch,
        setLiveFilter = vm::setLiveFilter,
        setLiveSeasons = vm::setLiveSeasons,
        setAlphabetIndex = vm::setAlphabetIndex,
        setHaptics = vm::setHaptics,
        onExport = {
            val date = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
            exportLauncher.launch("pawangler-backup-$date.json")
        },
        onImport = { importLauncher.launch(arrayOf("*/*")) },
        onShareCard = { showShare = true },
        onReset = { if (done.isEmpty()) notify(ctx.getString(R.string.msg_no_progress)) else showReset = true },
    )

    // The outer Box fills the whole window: the filter menu's scrim must cover the top bar and the system bars too,
    // not just the fish grid.
    Box(Modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = cs.background,
        snackbarHost = { SnackbarHost(snackbar, Modifier.padding(bottom = 72.dp)) }, // leave room for the filter button
        topBar = {
            if (searching) {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = closeSearch) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_exit_search))
                        }
                    },
                    title = { SearchTopField(filters.query, vm::setQuery, searchFocus) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = cs.surface,
                        scrolledContainerColor = cs.surfaceContainer,
                    ),
                    scrollBehavior = scrollBehavior,
                )
            } else {
            TopAppBar(
                title = {
                    // Tap the app name to open the collection stats.
                    Column(
                        Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable(enabled = ready && fishList.isNotEmpty(), onClickLabel = stringResource(R.string.cd_view_stats)) { showStats = true }
                            .padding(vertical = 4.dp),
                    ) {
                        // Keep the app brand on its own; collection progress lives in the stats sheet.
                        Text(stringResource(R.string.app_name), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = cs.surface,
                    scrolledContainerColor = cs.surfaceContainer,
                ),
                scrollBehavior = scrollBehavior,
                actions = {
                    IconButton(onClick = { searching = true }, enabled = ready) {
                        Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.cd_search))
                    }
                    Box {
                        IconButton(onClick = { sortOpen = true }, enabled = ready) {
                            Icon(SortIcon, contentDescription = stringResource(R.string.cd_sort))
                        }
                        DropdownMenu(expanded = sortOpen, onDismissRequest = { sortOpen = false }) {
                            SortMode.values().forEach { m ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(m.labelRes)) },
                                    leadingIcon = {
                                        if (m == settings.sortMode) Icon(Icons.Filled.Check, contentDescription = null)
                                    },
                                    onClick = { vm.setSortMode(m); sortOpen = false },
                                )
                            }
                            if (settings.sortMode == SortMode.FIGHT) {
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.sort_fight_desc)) },
                                    leadingIcon = {
                                        if (settings.fightDescending) Icon(Icons.Filled.Check, contentDescription = null)
                                    },
                                    onClick = { vm.setFightDescending(!settings.fightDescending); sortOpen = false },
                                )
                            }
                        }
                    }
                    IconButton(onClick = { settingsPage = SettingsPage.ROOT }) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.cd_settings))
                    }
                },
            )
            }
        },
    ) { padding ->
        when (val state = load) {
            is LoadState.Loading -> Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }

            is LoadState.Failed -> Column(
                Modifier.fillMaxSize().padding(padding).padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.load_failed), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = { vm.reload() }) { Text(stringResource(R.string.action_retry)) }
            }

            is LoadState.Ready -> Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    CodexContent(
                        sections = sections,
                        empty = shown.isEmpty(),
                        masks = masks,
                        starred = starred,
                        filters = filters,
                        cardMinDp = CARD_MIN_DP[settings.cardSize.coerceIn(0, CARD_MIN_DP.size - 1)],
                        sortMode = settings.sortMode,
                        fightDescending = settings.fightDescending,
                        showDots = settings.showQualityDots,
                        grayscale = settings.grayscaleUncollected,
                        alphabetIndex = settings.alphabetIndex,
                        haptics = settings.haptics,
                        timeLocked = settings.liveFilter,
                        seasonLocked = settings.liveFilter && settings.liveSeasons.isNotEmpty(),
                        padding = padding,
                        actions = actions,
                        onEditFilters = { fabOpen = true },
                        onOpen = { selectedId = it.id; pagerIds = pagerOrder(sections) },
                    )
                }
                // Large screens (tablet / unfolded foldable): the details stay in a pane on the right instead of a sheet.
                if (wide) {
                    DetailPane(
                        fish = selected,
                        done = done,
                        starred = starred,
                        grayscale = settings.grayscaleUncollected,
                        topPadding = padding.calculateTopPadding(),
                        onToggle = vm::toggle,
                        onSetAll = onSetAll,
                        onStar = vm::toggleStar,
                    )
                }
            }
        }
    }

    if (ready) {
        FilterFabMenu(
            open = fabOpen,
            onOpenChange = { fabOpen = it },
            filters = filters,
            haptics = settings.haptics,
            onFacet = { key -> facet = key; fabOpen = false },
            onClearAll = { actions.clear(); fabOpen = false },
            // On large screens a 400dp detail pane sits on the right; the button keeps clear of it.
            endInset = if (wide) DETAIL_PANE_WIDTH else 0.dp,
            modifier = Modifier.fillMaxSize(),
        )
    }

    // Settings sit on top of the (still composed) list, so the scroll position survives a visit to Settings.
    val sp = settingsPage
    var shownSettingsPage by remember { mutableStateOf(SettingsPage.ROOT) }
    if (sp != null && sp != shownSettingsPage) shownSettingsPage = sp
    AnimatedVisibility(
        visible = sp != null,
        enter = fadeIn() + slideInHorizontally(initialOffsetX = { it / 8 }),
        exit = fadeOut(),
    ) {
        SettingsHost(
            page = shownSettingsPage,
            onNavigate = { settingsPage = it },
            onBack = { settingsPage = SettingsPage.parent(shownSettingsPage) },
            settings = settings,
            actions = settingsActions,
            dataReady = ready,
        )
    }
    }

    // ---- panels and dialogs ----
    if (!wide && selected != null) {
        FishSheet(
            ids = pagerIds,
            initialId = selected.id,
            fishById = remember(fishList) { fishList.associateBy { it.id } },
            done = done,
            starred = starred,
            grayscale = settings.grayscaleUncollected,
            onPage = { id -> selectedId = id },
            onToggle = vm::toggle,
            onSetAll = onSetAll,
            onStar = vm::toggleStar,
            onDismiss = { selectedId = null },
        )
    }
    facet?.let { key ->
        if (ready) {
            FacetSheet(
                facet = key,
                filters = filters,
                matchCount = shown.size,
                actions = actions,
                live = if (settings.liveFilter) live else null,
                seasonLocked = settings.liveFilter && settings.liveSeasons.isNotEmpty(),
                onDismiss = { facet = null },
            )
        }
    }
    if (showStats && ready) {
        StatsSheet(
            fishList = fishList,
            done = done,
            onOpenFish = { f -> showStats = false; pagerIds = emptyList(); selectedId = f.id },
            onDismiss = { showStats = false },
        )
    }
    if (showShare && ready) ShareDialog(fishList, done) { showShare = false }
    pendingRestore?.let { pending ->
        RestoreDialog(
            pending = pending,
            currentCount = done.size,
            onConfirm = {
                val beforeDone = done
                val beforeStarred = starred
                vm.confirmRestore()
                notify(ctx.getString(R.string.msg_restored)) { vm.restoreAll(beforeDone, beforeStarred) }
            },
            onDismiss = vm::cancelRestore,
        )
    }
    if (showReset) {
        ResetDialog(
            total = fishList.size,
            onConfirm = {
                val before = done
                vm.resetAll()
                showReset = false
                notify(ctx.getString(R.string.msg_reset_done)) { vm.restore(before) }
            },
            onDismiss = { showReset = false },
        )
    }
}

/**
 * The detail bottom sheet on phones. Swipe left / right for the next / previous fish: the order is the one in the list
 * right now (current filters, search and sorting, row by row). HorizontalPager scrolling is driven by the system frame
 * scheduler, so it renders at 90/120Hz on such screens (MainActivity also asks for the highest refresh rate).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FishSheet(
    ids: List<String>,
    initialId: String,
    fishById: Map<String, Fish>,
    done: Set<String>,
    starred: Set<String>,
    grayscale: Boolean,
    onPage: (String) -> Unit,
    onToggle: (String, Int) -> Unit,
    onSetAll: (Fish, Boolean) -> Unit,
    onStar: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    // After the process is restored there is no saved order: show just this one fish
    val pages = remember(ids) { if (initialId in ids) ids else listOf(initialId) }
    val pagerState = rememberPagerState(initialPage = pages.indexOf(initialId).coerceAtLeast(0)) { pages.size }
    LaunchedEffect(pagerState, pages) {
        snapshotFlow { pagerState.settledPage }.collect { page -> pages.getOrNull(page)?.let(onPage) }
    }
    // The action buttons are pinned to the bottom of the sheet: long content scrolls on its own and never pushes
    // "Collect all" / "Source page" off the screen.
    val pagerHeight = (LocalConfiguration.current.screenHeightDp * 0.78f).dp
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth().height(pagerHeight),
            pageSpacing = 16.dp,
            beyondViewportPageCount = 1,
            key = { pages[it] },
        ) { page ->
            val fish = fishById[pages[page]]
            if (fish != null) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                    FishDetail(
                        fish = fish,
                        done = done,
                        starred = fish.id in starred,
                        grayscale = grayscale,
                        onToggle = { q -> onToggle(fish.id, q) },
                        onSetAll = { collected -> onSetAll(fish, collected) },
                        onStar = { onStar(fish.id) },
                        showActions = false,
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
        val currentFish = pages.getOrNull(pagerState.currentPage)?.let { fishById[it] }
        if (currentFish != null) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            FishDetailActions(
                fish = currentFish,
                done = done,
                onSetAll = { collected -> onSetAll(currentFish, collected) },
                modifier = Modifier.fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun DetailPane(
    fish: Fish?,
    done: Set<String>,
    starred: Set<String>,
    grayscale: Boolean,
    topPadding: Dp,
    onToggle: (String, Int) -> Unit,
    onSetAll: (Fish, Boolean) -> Unit,
    onStar: (String) -> Unit,
) {
    Surface(
        modifier = Modifier.width(DETAIL_PANE_WIDTH).fillMaxHeight().padding(top = topPadding),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        if (fish == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(R.string.detail_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
                FishDetail(
                    fish = fish,
                    done = done,
                    starred = fish.id in starred,
                    grayscale = grayscale,
                    onToggle = { q -> onToggle(fish.id, q) },
                    onSetAll = { collected -> onSetAll(fish, collected) },
                    onStar = { onStar(fish.id) },
                )
                Spacer(Modifier.height(24.dp).navigationBarsPadding())
            }
        }
    }
}

/** Width of the detail pane on large screens. */
private val DETAIL_PANE_WIDTH = 400.dp

private class FilterActions(
    val setStatus: (Int) -> Unit,
    val toggleSeason: (String) -> Unit,
    val toggleTime: (String) -> Unit,
    val toggleWeather: (String) -> Unit,
    val toggleLocation: (String) -> Unit,
    val toggleRod: (String) -> Unit,
    val toggleGear: (String) -> Unit,
    val clear: () -> Unit,
)

@Composable
private fun SectionLabel(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 14.dp, bottom = 8.dp),
    )
}

/**
 * A grid of equal-width option tiles, [columns] per row. Tiles in one row share the same height (IntrinsicSize.Min), the
 * last row is padded with empty cells so tiles never stretch, and the grid never wraps raggedly like a chip flow does.
 */
@Composable
private fun TileGrid(columns: Int, options: List<String>, tile: @Composable (String, Modifier) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(columns).forEach { rowItems ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { o -> tile(o, Modifier.weight(1f).fillMaxHeight()) }
                repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * One filter category as icon tiles: icon above text, filled container plus outline plus a check badge when selected
 * (the check keeps the state readable without relying on color).
 */
@Composable
private fun FilterSection(
    title: String?,
    category: String,
    options: List<String>,
    columns: Int,
    label: (String) -> String,
    isSelected: (String) -> Boolean,
    onToggle: (String) -> Unit,
    enabled: Boolean = true,
    banner: (@Composable () -> Unit)? = null,
) {
    Column {
        title?.let { SectionLabel(it) }
        if (banner != null) {
            banner()
            Spacer(Modifier.height(8.dp))
        }
        TileGrid(columns, options) { o, modifier ->
            OptionTile(label(o), conditionIcon(category, o), isSelected(o), modifier, enabled) { onToggle(o) }
        }
    }
}

/** Shown above the Time / Season tiles while the live filter locks them: which phase it is and when it changes, or which seasons are set. */
@Composable
private fun LiveBanner(text: String, @DrawableRes icon: Int?) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(cs.tertiaryContainer)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let {
            ConditionIcon(it, size = 22.dp, tint = cs.onTertiaryContainer)
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.bodySmall,
            color = cs.onTertiaryContainer,
            modifier = Modifier.weight(1f),
        )
        Icon(Icons.Filled.Lock, contentDescription = null, tint = cs.onTertiaryContainer, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun OptionTile(
    label: String,
    @DrawableRes icon: Int?,
    selected: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onToggle: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.large
    Box(
        modifier
            .clip(shape)
            .background(if (selected) cs.primaryContainer else cs.surfaceContainerHigh)
            .then(if (selected) Modifier.border(2.dp, cs.primary, shape) else Modifier)
            .toggleable(value = selected, enabled = enabled, role = Role.Checkbox, onValueChange = { onToggle() }),
        contentAlignment = Alignment.Center,
    ) {
        // A locked tile that is not the live phase is dimmed; the live phase keeps its full selected look.
        Column(
            Modifier.fillMaxWidth().alpha(if (enabled || selected) 1f else DISABLED_ALPHA).padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (icon != null) {
                ConditionIcon(icon, size = 28.dp, tint = if (selected) cs.onPrimaryContainer else cs.primary)
                Spacer(Modifier.height(6.dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) cs.onPrimaryContainer else cs.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
        if (selected) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(5.dp).size(16.dp).clip(CircleShape).background(cs.primary),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Check, contentDescription = null, tint = cs.onPrimary, modifier = Modifier.size(11.dp)) }
        }
    }
}

@Composable
private fun SectionTitle.label(): String = when (this) {
    is SectionTitle.Letter -> text
    is SectionTitle.Fight -> stringResource(R.string.section_fight, level)
    is SectionTitle.GameTab -> when (number) {
        GAME_TAB_FISH -> stringResource(R.string.section_tab_fish)
        GAME_TAB_OTHER -> stringResource(R.string.section_tab_other)
        else -> stringResource(R.string.section_tab, number)
    }
    SectionTitle.Other -> stringResource(R.string.section_other)
}

@Composable
private fun CodexContent(
    sections: List<Section>,
    empty: Boolean,
    masks: Map<String, Int>,
    starred: Set<String>,
    filters: Filters,
    cardMinDp: Int,
    sortMode: SortMode,
    fightDescending: Boolean,
    showDots: Boolean,
    grayscale: Boolean,
    alphabetIndex: Boolean,
    haptics: Boolean,
    timeLocked: Boolean,
    seasonLocked: Boolean,
    padding: PaddingValues,
    actions: FilterActions,
    onEditFilters: () -> Unit,
    onOpen: (Fish) -> Unit,
) {
    val keys = remember(sections) { sections.map { it.key } }
    val leading = if (filters.isActive) 1 else 0 // the "active filters" row that may appear on top
    // Grid position of every section header, for the side index to jump to.
    val headerIndex = remember(sections, leading) {
        var idx = leading
        val map = HashMap<String, Int>()
        sections.forEach { sec ->
            map[sec.key] = idx
            idx += 1 + sec.fish.size
        }
        map
    }
    val gridState = rememberLazyGridState()
    LaunchedEffect(filters, sortMode, fightDescending) { gridState.scrollToItem(0) }
    // "In-game order" is fixed at 3 per row; other sort modes adapt the column count to the card size.
    val columns = if (sortMode == SortMode.GAME) GridCells.Fixed(3) else GridCells.Adaptive(minSize = cardMinDp.dp)

    Box(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
        LazyVerticalGrid(
            state = gridState,
            columns = columns,
            // Symmetric margins: the side index only appears while scrolling and floats over the right edge.
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, top = 8.dp,
                bottom = padding.calculateBottomPadding() + 96.dp, // room for the bottom-right filter button
            ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (filters.isActive) {
                item(key = "filters", span = { GridItemSpan(maxLineSpan) }, contentType = "chips") {
                    ActiveFilterChips(filters, actions, timeLocked, seasonLocked, onEditFilters)
                }
            }
            sections.forEach { sec ->
                item(key = "header_${sec.key}", span = { GridItemSpan(maxLineSpan) }, contentType = "header") {
                    Text(
                        sec.title.label(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp, top = 8.dp).semantics { heading() },
                    )
                }
                // contentType lets Compose reuse card compositions across the whole grid instead of mixing them with headers.
                items(sec.fish, key = { it.id }, contentType = { "card" }) { f ->
                    FishCard(f, masks[f.id] ?: 0, f.id in starred, showDots, grayscale) { onOpen(f) }
                }
            }
            if (empty) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }, contentType = "empty") {
                    EmptyState(filters, actions.clear)
                }
            }
        }
        if (alphabetIndex) {
            AlphabetIndex(keys = keys, headerIndex = headerIndex, gridState = gridState, haptics = haptics)
        }
    }
}

/** The search field in the top bar (replaces the title after tapping the magnifier): a slim input row, results update as you type. */
@Composable
private fun SearchTopField(query: String, onQuery: (String) -> Unit, focusRequester: FocusRequester) {
    val cs = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(cs.surfaceContainerHigh)
            .padding(start = 16.dp, end = if (query.isEmpty()) 16.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.weight(1f).focusRequester(focusRequester),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onSurface),
            cursorBrush = SolidColor(cs.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            decorationBox = { inner ->
                Box(Modifier.heightIn(min = 40.dp), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(stringResource(R.string.search_hint), style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant)
                    }
                    inner()
                }
            },
        )
        if (query.isNotEmpty()) {
            IconButton(onClick = { onQuery("") }) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_clear_query))
            }
        }
    }
}

/** Active conditions: one removable chip each (tap to drop it); the leading "Filter" chip opens the bottom-right filter menu to add more. */
@Composable
private fun ActiveFilterChips(filters: Filters, actions: FilterActions, timeLocked: Boolean, seasonLocked: Boolean, onEdit: () -> Unit) {
    val labels = rememberLabels()
    val cs = MaterialTheme.colorScheme
    class ChipSpec(val label: String, @DrawableRes val icon: Int?, val locked: Boolean, val remove: () -> Unit)
    // Order of the groups, left to right: gear, rod, location, weather, time, season, status.
    val chips = buildList<ChipSpec> {
        GEAR_ORDER.filter { it in filters.gears }.forEach { k -> add(ChipSpec(labels.gear(k), conditionIcon(CAT_GEAR, k), false) { actions.toggleGear(k) }) }
        ROD_FILTER_ORDER.filter { it in filters.rods }.forEach { k -> add(ChipSpec(labels.rod(k), null, false) { actions.toggleRod(k) }) }
        LOC_ORDER.filter { it in filters.locations }.forEach { k -> add(ChipSpec(labels.location(k), conditionIcon(CAT_LOCATION, k), false) { actions.toggleLocation(k) }) }
        WEATHER_ORDER.filter { it in filters.weathers }.forEach { k -> add(ChipSpec(labels.weather(k), conditionIcon(CAT_WEATHER, k), false) { actions.toggleWeather(k) }) }
        // With the live filter on, the time chip follows the game clock and the season chips the seasons chosen in Settings;
        // neither can be removed by hand.
        TIME_ORDER.filter { it in filters.times }.forEach { k -> add(ChipSpec(labels.time(k), conditionIcon(CAT_TIME, k), timeLocked) { actions.toggleTime(k) }) }
        SEASON_ORDER.filter { it in filters.seasons }.forEach { k -> add(ChipSpec(labels.season(k), conditionIcon(CAT_SEASON, k), seasonLocked) { actions.toggleSeason(k) }) }
        if (filters.status in 1..3) add(ChipSpec(labels.status(filters.status), null, false) { actions.setStatus(0) })
    }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AssistChip(
            onClick = onEdit,
            label = { Text(stringResource(R.string.cd_filter)) },
            leadingIcon = { Icon(FilterListIcon, contentDescription = null, modifier = Modifier.size(AssistChipDefaults.IconSize)) },
        )
        chips.forEach { chip ->
            InputChip(
                selected = true,
                onClick = if (chip.locked) ({}) else chip.remove,
                label = { Text(chip.label) },
                colors = if (chip.locked) {
                    InputChipDefaults.inputChipColors(
                        selectedContainerColor = cs.tertiaryContainer,
                        selectedLabelColor = cs.onTertiaryContainer,
                        selectedLeadingIconColor = cs.onTertiaryContainer,
                        selectedTrailingIconColor = cs.onTertiaryContainer,
                    )
                } else {
                    InputChipDefaults.inputChipColors()
                },
                leadingIcon = chip.icon?.let { res ->
                    { Icon(painterResource(res), contentDescription = null, modifier = Modifier.size(InputChipDefaults.IconSize)) }
                },
                trailingIcon = {
                    if (chip.locked) {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(InputChipDefaults.IconSize))
                    } else {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_remove, chip.label), modifier = Modifier.size(InputChipDefaults.IconSize))
                    }
                },
            )
        }
        TextButton(onClick = actions.clear) { Text(stringResource(R.string.action_clear)) }
    }
}

/**
 * Side letter index (like a contacts app): completely hidden and taking no layout space by default;
 * it fades in as soon as the list scrolls and fades out about 1.2s after it stops. While visible you can press and
 * slide along the strip to jump quickly, with a bubble showing the current letter and a light haptic tick.
 * While hidden it intercepts no touches. Accessibility: the section headings are marked as headings, so TalkBack can
 * navigate by heading, and the strip itself is hidden from screen readers.
 */
@Composable
private fun AlphabetIndex(
    keys: List<String>,
    headerIndex: Map<String, Int>,
    gridState: LazyGridState,
    haptics: Boolean,
) {
    if (keys.size < 2) return
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val scrolling = gridState.isScrollInProgress
    var dragging by remember { mutableStateOf(false) }
    var show by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<String?>(null) }
    val scrollable = gridState.canScrollForward || gridState.canScrollBackward

    LaunchedEffect(scrolling, dragging) {
        if (scrolling || dragging) {
            show = true
        } else {
            delay(1200)
            show = false
        }
    }
    val currentLetter by remember(keys, headerIndex) {
        derivedStateOf {
            val first = gridState.firstVisibleItemIndex
            keys.lastOrNull { (headerIndex[it] ?: 0) <= first } ?: keys.first()
        }
    }
    val visible = show && scrollable
    val indexAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "indexAlpha",
    )

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val stripH = maxHeight * 0.7f
        val stripTop = (maxHeight - stripH) / 2

        val gesture = if (visible) {
            Modifier.pointerInput(keys) {
                val pick: (Float) -> Unit = { y ->
                    val idx = ((y / size.height) * keys.size).toInt().coerceIn(0, keys.size - 1)
                    val l = keys[idx]
                    if (l != selected) {
                        selected = l
                        if (haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        headerIndex[l]?.let { target -> scope.launch { gridState.scrollToItem(target) } }
                    }
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    dragging = true
                    pick(down.position.y)
                    var pressed = true
                    while (pressed) {
                        val event = awaitPointerEvent()
                        val change = event.changes.first()
                        pressed = change.pressed
                        if (pressed) {
                            pick(change.position.y)
                            change.consume()
                        }
                    }
                    dragging = false
                    selected = null
                }
            }
        } else {
            Modifier
        }

        Column(
            Modifier
                .align(Alignment.CenterEnd)
                .width(32.dp)
                .height(stripH)
                .graphicsLayer { this.alpha = indexAlpha }
                .clip(RoundedCornerShape(14.dp))
                .background(if (dragging) cs.surfaceContainerHigh else Color.Transparent)
                .then(gesture)
                .clearAndSetSemantics { },
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val highlight = selected ?: currentLetter
            keys.forEach { l ->
                Text(
                    l,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (l == highlight) FontWeight.Bold else FontWeight.Medium,
                    color = if (l == highlight) cs.primary else cs.onSurfaceVariant,
                )
            }
        }

        val sel = selected
        if (dragging && sel != null) {
            val idx = keys.indexOf(sel).coerceAtLeast(0)
            val cy = stripTop + stripH * ((idx + 0.5f) / keys.size)
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-48).dp, y = cy - 28.dp)
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(cs.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    sel,
                    style = MaterialTheme.typography.headlineSmall,
                    color = cs.onPrimaryContainer,
                )
            }
        }
    }
}

@Composable
private fun EmptyState(filters: Filters, onClear: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Filled.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            when {
                filters.query.isNotBlank() -> stringResource(R.string.empty_search, filters.query.trim())
                filters.activeCount > 0 -> stringResource(R.string.empty_filters)
                filters.status == 1 -> stringResource(R.string.empty_none_complete)
                filters.status == 2 -> stringResource(R.string.empty_all_complete)
                filters.status == 3 -> stringResource(R.string.empty_none_starred)
                else -> stringResource(R.string.empty_filters)
            },
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        if (filters.isActive) {
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.empty_relax),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            TextButton(onClick = onClear) { Text(stringResource(R.string.empty_clear)) }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// The bottom-right filter button (an expanding floating button, like Aegis / AntennaPod).
//
// There are 8 kinds of conditions and dozens of options, which is too heavy for one big panel. Instead "one category at a
// time" (the way Google Drive / Google Search filter bars handle several dimensions):
//   1. The expanded button shows 4 category pills; categories with conditions are highlighted with a count;
//   2. Tapping one opens a small panel for just that category; ticks apply at once and the title shows "Showing N";
//   3. When collapsed, a badge on the button shows the total number of conditions; when expanded, a "Clear all" pill appears.
// Categories are ordered by thumb distance: the most used one, "Status" (incomplete / followed), is closest to the button.
// ---------------------------------------------------------------------------------------------

private const val FACET_STATUS = "status"
private const val FACET_GEAR = "gear"
private const val FACET_LOCATION = "loc"
private const val FACET_CONDITION = "cond"

/** Display order, top to bottom. */
private val FACETS = listOf(
    FACET_CONDITION to R.string.facet_conditions,
    FACET_LOCATION to R.string.facet_location,
    FACET_GEAR to R.string.facet_gear,
    FACET_STATUS to R.string.facet_status,
)

private fun Filters.facetCount(facet: String): Int = when (facet) {
    FACET_STATUS -> if (status != 0) 1 else 0
    FACET_GEAR -> rods.size + gears.size
    FACET_LOCATION -> locations.size
    FACET_CONDITION -> seasons.size + times.size + weathers.size
    else -> 0
}

private const val CLEAR_KEY = "__clear"

/**
 * The filter floating button + its expanding menu.
 *
 * Expanding: the category pills "pop" out of the button one after another (nearest first, with a little bounce) and
 * shrink back quickly in turn. Two ways to use it:
 *  - Tap the button: expand / collapse, then tap a pill.
 *  - Long-press the button: after expanding, slide the finger (without lifting) onto a pill (it grows, highlights and
 *    ticks); release to open it. Releasing over no pill leaves the menu expanded as a normal tap would. (Like an iOS
 *    long-press quick menu.) The whole gesture runs inside the button's own pointer handling, so recompositions caused by
 *    the expanding menu do not interrupt it.
 */
@Composable
private fun FilterFabMenu(
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    filters: Filters,
    haptics: Boolean,
    onFacet: (String) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
    endInset: Dp = 0.dp,
) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val hapticsNow by rememberUpdatedState(haptics)
    val total = FACETS.sumOf { filters.facetCount(it.first) }
    val fabDescription = stringResource(if (open) R.string.cd_filter_close else R.string.cd_filter)
    BackHandler(enabled = open) { onOpenChange(false) }

    // The gesture needs the latest values but must not restart when they change
    val openNow by rememberUpdatedState(open)
    val onOpenChangeNow by rememberUpdatedState(onOpenChange)
    val onFacetNow by rememberUpdatedState(onFacet)
    val onClearAllNow by rememberUpdatedState(onClearAll)

    val bounds = remember { mutableMapOf<String, Rect>() } // on-screen position of every pill
    var fabCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var hovered by remember { mutableStateOf<String?>(null) }
    var pressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "fabPress",
    )

    Box(modifier) {
        AnimatedVisibility(visible = open, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier.fillMaxSize()
                    .background(cs.scrim.copy(alpha = 0.32f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        onOpenChange(false)
                    },
            )
        }
        Column(
            Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 16.dp + endInset, bottom = 16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(horizontalAlignment = Alignment.End) {
                val count = FACETS.size + if (total > 0) 1 else 0
                if (total > 0) {
                    PopIn(open, order = FACETS.size, count = count) {
                        DisposableEffect(Unit) { onDispose { bounds.remove(CLEAR_KEY) } }
                        FacetPill(
                            stringResource(R.string.facet_clear_all), 0, false, hovered == CLEAR_KEY,
                            Modifier.onGloballyPositioned { bounds[CLEAR_KEY] = it.boundsInRoot() },
                            onClick = onClearAll,
                        )
                    }
                }
                FACETS.forEachIndexed { i, (key, labelRes) ->
                    val n = filters.facetCount(key)
                    PopIn(open, order = FACETS.lastIndex - i, count = count) { // the closer to the button, the earlier it appears
                        DisposableEffect(key) { onDispose { bounds.remove(key) } }
                        FacetPill(
                            stringResource(labelRes), n, n > 0, hovered == key,
                            Modifier.onGloballyPositioned { bounds[key] = it.boundsInRoot() },
                            icon = { FacetIcon(key) },
                        ) { onFacet(key) }
                    }
                }
            }
            Surface(
                modifier = Modifier
                    .size(56.dp)
                    .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
                    .onGloballyPositioned { fabCoords = it }
                    .semantics {
                        role = Role.Button
                        contentDescription = fabDescription      
                        onClick { onOpenChange(!open); true }
                    }
                    .pointerInput(Unit) {
                        val vSlop = 5.dp.toPx()   // the gaps between pills count too, so a sliding finger never "falls through"
                        val hSlop = 56.dp.toPx()  // a finger slightly to the left still counts (the natural path of a right thumb)
                        fun pillAt(p: Offset): String? = bounds.entries.firstOrNull { (_, r) ->
                            p.y >= r.top - vSlop && p.y <= r.bottom + vSlop && p.x >= r.left - hSlop
                        }?.key
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            pressed = true
                            val longPress = awaitLongPressOrCancellation(down.id)
                            if (longPress == null) {
                                // no long press happened: lifting the finger is a plain tap
                                val ch = currentEvent.changes.firstOrNull { it.id == down.id }
                                pressed = false
                                if (ch != null && !ch.pressed) onOpenChangeNow(!openNow)
                                return@awaitEachGesture
                            }
                            if (hapticsNow) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenChangeNow(true)
                            hovered = null
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                val ch = event.changes.firstOrNull { it.id == down.id } ?: break
                                ch.consume()
                                val root = fabCoords?.takeIf { it.isAttached }?.localToRoot(ch.position)
                                val now = root?.let(::pillAt)
                                if (now != hovered) {
                                    hovered = now
                                    if (now != null && hapticsNow) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                if (!ch.pressed) break
                            }
                            pressed = false
                            val target = hovered
                            hovered = null
                            // no pill selected (target is null): the menu stays expanded and is used like a normal expand
                            target?.let { if (it == CLEAR_KEY) onClearAllNow() else onFacetNow(it) }
                        }
                    },
                shape = MaterialTheme.shapes.large,
                color = if (open) cs.primary else cs.primaryContainer,
                contentColor = if (open) cs.onPrimary else cs.onPrimaryContainer,
                shadowElevation = 6.dp,
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Crossfade(targetState = open, label = "fabIcon") { isOpen ->
                        if (isOpen) {
                            Icon(Icons.Filled.Close, contentDescription = null)
                        } else {
                            BadgedBox(badge = { if (total > 0) Badge(containerColor = cs.primary, contentColor = cs.onPrimary) { Text("$total") } }) {
                                Icon(FilterListIcon, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Appear / disappear animation of each pill in the expanded menu: scales, moves up and fades in from the button
 * (bottom right) with a little bounce; the nearest pill comes first (smaller order = earlier); collapsing reverses it, faster.
 */
@Composable
private fun PopIn(visible: Boolean, order: Int, count: Int, content: @Composable () -> Unit) {
    val p = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            delay(order * 30L)
            p.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow))
        } else {
            delay((count - 1 - order) * 18L)
            p.animateTo(0f, tween(durationMillis = 140))
        }
    }
    if (visible || p.value > 0.001f) {
        Box(
            Modifier
                .padding(top = 10.dp) // the spacing lives inside each item, so items that have not appeared take no room
                .graphicsLayer {
                    val v = p.value
                    alpha = v.coerceIn(0f, 1f)
                    val sc = 0.5f + 0.5f * v
                    scaleX = sc
                    scaleY = sc
                    translationY = (1f - v) * 28.dp.toPx()
                    transformOrigin = TransformOrigin(1f, 1f)
                },
        ) { content() }
    }
}

/** Leading icon of a facet pill; it takes the pill's content color. */
@Composable
private fun FacetIcon(key: String) {
    val modifier = Modifier.size(20.dp)
    when (key) {
        FACET_CONDITION -> Icon(painterResource(R.drawable.ic_weather_sunny), contentDescription = null, modifier = modifier)
        FACET_LOCATION -> Icon(painterResource(R.drawable.ic_loc_riverside), contentDescription = null, modifier = modifier)
        FACET_GEAR -> Icon(painterResource(R.drawable.ic_gear_heavy), contentDescription = null, modifier = modifier)
        FACET_STATUS -> Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = modifier)
    }
}

/** One category pill in the expanded menu; active categories are highlighted with a count, and a long-press slide over it enlarges it in the primary color. */
@Composable
private fun FacetPill(
    label: String,
    count: Int,
    active: Boolean,
    hovered: Boolean,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val scale by animateFloatAsState(
        targetValue = if (hovered) 1.1f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "pillScale",
    )
    val container by animateColorAsState(
        when {
            hovered -> cs.primary
            active -> cs.primaryContainer
            else -> cs.surfaceContainerHigh
        },
        label = "pillColor",
    )
    val content = if (hovered) cs.onPrimary else if (active) cs.onPrimaryContainer else cs.onSurface
    Surface(
        onClick = onClick,
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(1f, 0.5f) // grows to the left so it never leaves the right screen edge
        },
        shape = CircleShape,
        color = container,
        contentColor = content,
        shadowElevation = if (hovered) 8.dp else 3.dp,
    ) {
        Row(
            Modifier.heightIn(min = 48.dp).padding(start = if (icon != null) 16.dp else 20.dp, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                icon()
                Spacer(Modifier.width(8.dp))
            }
            Text(label, style = MaterialTheme.typography.labelLarge)
            if (count > 0) {
                Spacer(Modifier.width(8.dp))
                Text(
                    "$count",
                    style = MaterialTheme.typography.labelMedium.merge(TabularNums),
                    color = if (hovered) cs.primary else cs.onPrimary,
                    modifier = Modifier.clip(CircleShape)
                        .background(if (hovered) cs.onPrimary else cs.primary)
                        .padding(horizontal = 7.dp, vertical = 1.dp),
                )
            }
        }
    }
}

/** The small panel of one category: ticks apply at once and the title shows the result count live. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FacetSheet(
    facet: String,
    filters: Filters,
    matchCount: Int,
    actions: FilterActions,
    live: LivePhase?,
    seasonLocked: Boolean,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val labels = rememberLabels()
    val title = stringResource(FACETS.firstOrNull { it.first == facet }?.second ?: R.string.cd_filter)
    // The live-locked Time and Season conditions are not the user's to clear, so they do not count toward "Clear".
    val locked = if (facet == FACET_CONDITION) (if (live != null) filters.times.size else 0) + (if (seasonLocked) filters.seasons.size else 0) else 0
    val count = filters.facetCount(facet) - locked
    val clear: () -> Unit = {
        when (facet) {
            FACET_STATUS -> actions.setStatus(0)
            FACET_GEAR -> {
                filters.rods.toList().forEach(actions.toggleRod)
                filters.gears.toList().forEach(actions.toggleGear)
            }
            FACET_LOCATION -> filters.locations.toList().forEach(actions.toggleLocation)
            FACET_CONDITION -> {
                filters.seasons.toList().forEach(actions.toggleSeason)
                filters.times.toList().forEach(actions.toggleTime)
                filters.weathers.toList().forEach(actions.toggleWeather)
            }
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            // The title gets its own line (long titles such as "Season · Time · Weather" must never fight the buttons);
            // the live result count, Clear and Done share the second row.
            Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.filter_showing, matchCount),
                    style = MaterialTheme.typography.labelMedium.merge(TabularNums),
                    color = cs.onSecondaryContainer,
                    modifier = Modifier.clip(CircleShape).background(cs.secondaryContainer).padding(horizontal = 10.dp, vertical = 3.dp),
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = clear, enabled = count > 0) { Text(stringResource(R.string.action_clear)) }
                Button(onClick = onDismiss) { Text(stringResource(R.string.action_done)) }
            }
            when (facet) {
                FACET_STATUS -> {
                    Spacer(Modifier.height(12.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        (0..3).forEach { i ->
                            SegmentedButton(
                                selected = filters.status == i,
                                onClick = { actions.setStatus(i) },
                                shape = SegmentedButtonDefaults.itemShape(i, 4),
                                icon = {},
                            ) { Text(labels.status(i), maxLines = 1) }
                        }
                    }
                }
                FACET_GEAR -> {
                    SectionLabel(stringResource(R.string.info_rod))
                    MultiChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        ROD_FILTER_ORDER.forEachIndexed { i, k ->
                            val on = k in filters.rods
                            SegmentedButton(
                                checked = on,
                                onCheckedChange = { actions.toggleRod(k) },
                                shape = SegmentedButtonDefaults.itemShape(i, ROD_FILTER_ORDER.size),
                            ) { Text(labels.rod(k), maxLines = 1) }
                        }
                    }
                    SectionLabel(stringResource(R.string.info_gear))
                    TileGrid(2, GEAR_ORDER) { k, modifier ->
                        OptionTile(labels.gear(k), conditionIcon(CAT_GEAR, k), k in filters.gears, modifier) { actions.toggleGear(k) }
                    }
                }
                FACET_LOCATION -> {
                    Spacer(Modifier.height(12.dp))
                    FilterSection(null, CAT_LOCATION, LOC_ORDER, 4, labels::location, { it in filters.locations }, actions.toggleLocation)
                }
                FACET_CONDITION -> {
                    FilterSection(
                        title = stringResource(R.string.info_season),
                        category = CAT_SEASON,
                        options = SEASON_ORDER,
                        columns = 4,
                        label = labels::season,
                        isSelected = { it in filters.seasons },
                        onToggle = actions.toggleSeason,
                        enabled = !seasonLocked,
                        banner = if (seasonLocked) {
                            {
                                val names = SEASON_ORDER.filter { it in filters.seasons }.joinToString(stringResource(R.string.list_separator)) { labels.season(it) }
                                LiveBanner(
                                    stringResource(R.string.live_season_banner, names),
                                    SEASON_ORDER.firstOrNull { it in filters.seasons }?.let { conditionIcon(CAT_SEASON, it) },
                                )
                            }
                        } else null,
                    )
                    FilterSection(
                        title = stringResource(R.string.info_time),
                        category = CAT_TIME,
                        options = TIME_ORDER,
                        columns = 3,
                        label = labels::time,
                        isSelected = { it in filters.times },
                        onToggle = actions.toggleTime,
                        enabled = live == null,
                        banner = live?.let { { LiveBanner(stringResource(R.string.live_banner, labels.time(it.id), it.minutesLeft), conditionIcon(CAT_TIME, it.id)) } },
                    )
                    FilterSection(stringResource(R.string.info_weather), CAT_WEATHER, WEATHER_ORDER, 4, labels::weather, { it in filters.weathers }, actions.toggleWeather)
                    Text(
                        stringResource(R.string.filter_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }
            Spacer(Modifier.height(24.dp).navigationBarsPadding())
        }
    }
}
