package org.chlzhong.pawangler

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ripple
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics

/** Wide windows (tablets, unfolded foldables) show the details in a side pane instead of a bottom sheet. */
private const val WIDE_BREAKPOINT_DP = 840

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionScreen(vm: CollectionViewModel) {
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
    var showStats by rememberSaveable { mutableStateOf(false) } // the stats top sheet (opened by tapping the app name)
    var showFilters by rememberSaveable { mutableStateOf(false) } // the filter top sheet (top bar button or the "Filter" chip)
    // Stats burst out of the title (and fold back into it); filters unroll from under the top bar like a menu.
    // The title and the bar move on every scroll frame, so their positions go into plain probes (no recomposition) and
    // are copied into state only when a sheet opens.
    val titleProbe = remember { LayoutProbe(SheetAnchor.Unspecified) }
    val barBottomProbe = remember { LayoutProbe(0f) } // px, root coordinates
    var statsAnchor by remember { mutableStateOf(SheetAnchor.Unspecified) }
    var filterTop by remember { mutableFloatStateOf(0f) } // px: where the filter menu hangs from
    val statsMotion = remember { SheetMotion(showStats) }
    val filterMotion = remember { SheetMotion(showFilters) }
    var filterTab by rememberSaveable { mutableIntStateOf(0) } // the filter tab used last: the panel reopens on it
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
    val stats = remember(fishList, done) { computeStats(fishList, done) }
    val statsReady = ready && fishList.isNotEmpty()
    val openStats: () -> Unit = {
        focusManager.clearFocus()
        showFilters = false
        statsAnchor = titleProbe.value
        showStats = true
    }
    val openFilters: () -> Unit = {
        focusManager.clearFocus()
        filterTop = barBottomProbe.value
        showFilters = true
    }
    // Title + subtitle in the top bar: grows with the system font size so neither line is ever clipped (64dp at 100%).
    val typography = MaterialTheme.typography
    val titleBarHeight = with(LocalDensity.current) {
        typography.titleLarge.lineHeight.toDp() + typography.labelMedium.lineHeight.toDp()
    }.plus(20.dp).coerceAtLeast(TopAppBarDefaults.TopAppBarExpandedHeight)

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

    // The outer Box fills the whole window: the stats sheet's scrim must cover the top bar and the system bars too.
    Box(Modifier.fillMaxSize()) {
    Scaffold(
        // While the stats sheet is open, the whole screen behind it is blurred and hidden from TalkBack (as a modal
        // sheet's own window would be). The filter menu only covers the content, so the top bar stays usable.
        modifier = Modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .sheetBackdrop(statsMotion)
            .then(if (showStats) Modifier.clearAndSetSemantics {} else Modifier),
        containerColor = cs.background,
        snackbarHost = { SnackbarHost(snackbar) },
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
                    modifier = Modifier.onGloballyPositioned { barBottomProbe.value = it.boundsInRoot().bottom },
                )
            } else {
            TopAppBar(
                modifier = Modifier.onGloballyPositioned { barBottomProbe.value = it.boundsInRoot().bottom },
                title = {
                    AppTitle(
                        subtitle = if (statsReady) {
                            stringResource(R.string.header_progress, stats.qualitiesCaught, stats.qualitiesTotal, stats.speciesComplete, stats.speciesTotal)
                        } else null,
                        enabled = statsReady,
                        onClick = openStats,
                        open = { statsMotion.fraction },
                        onAnchor = { titleProbe.value = it },
                    )
                },
                expandedHeight = titleBarHeight,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = cs.surface,
                    scrolledContainerColor = cs.surfaceContainer,
                ),
                scrollBehavior = scrollBehavior,
                actions = {
                    IconButton(onClick = { showFilters = false; searching = true }, enabled = ready) {
                        Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.cd_search))
                    }
                    // A classic menu button: ≡ opens the filter menu below the bar and morphs into ✕, which closes it.
                    IconButton(
                        onClick = { if (showFilters) showFilters = false else openFilters() },
                        enabled = ready,
                    ) {
                        BadgedBox(badge = {
                            val n = filters.totalCount()
                            if (n > 0 && !showFilters) Badge(containerColor = cs.primary, contentColor = cs.onPrimary) { Text("$n") }
                        }) {
                            MenuCloseIcon(
                                progress = { filterMotion.fraction },
                                contentDescription = stringResource(if (showFilters) R.string.cd_close_panel else R.string.cd_filter),
                            )
                        }
                    }
                    IconButton(onClick = { showFilters = false; settingsPage = SettingsPage.ROOT }) {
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

            is LoadState.Ready -> Row(
                Modifier
                    .fillMaxSize()
                    // Behind the filter menu: blurred with it, and hidden from TalkBack while it is open.
                    .sheetBackdrop(filterMotion)
                    .then(if (showFilters) Modifier.clearAndSetSemantics {} else Modifier),
            ) {
                Box(Modifier.weight(1f)) {
                    FishGrid(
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
                        onEditFilters = openFilters,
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

    // Settings sit on top of the (still composed) list, so the scroll position survives a visit to Settings.
    val sp = settingsPage
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var shownSettingsPage by remember { mutableStateOf(SettingsPage.ROOT) }
    if (sp != null && sp != shownSettingsPage) shownSettingsPage = sp
    AnimatedVisibility(
        visible = sp != null,
        // Settings come in from the end edge and go back out the same way (mirrored for right-to-left layouts).
        enter = fadeIn(tween(SETTINGS_ENTER_MS, easing = LinearOutSlowInEasing)) +
            slideInHorizontally(tween(SETTINGS_ENTER_MS, easing = FastOutSlowInEasing)) { settingsSlide(it, rtl) },
        exit = fadeOut(tween(SETTINGS_EXIT_MS, easing = FastOutLinearInEasing)) +
            slideOutHorizontally(tween(SETTINGS_EXIT_MS, easing = FastOutSlowInEasing)) { settingsSlide(it, rtl) },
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

    // Stats: bursts out of the title over the top bar and status bar, and folds back into it.
    // Filters: a menu that unrolls from under the top bar (the ≡ / ✕ button stays usable) and rolls back up.
    TopSheet(
        visible = showStats && statsReady,
        title = stringResource(R.string.stats_title),
        motion = statsMotion,
        anchor = statsAnchor,
        onDismiss = { showStats = false },
    ) {
        StatsPanel(
            fishList = fishList,
            done = done,
            onOpenFish = { f -> showStats = false; pagerIds = emptyList(); selectedId = f.id },
            modifier = Modifier.weight(1f, fill = false),
        )
    }
    TopSheet(
        visible = showFilters && ready,
        title = stringResource(R.string.cd_filter),
        motion = filterMotion,
        top = with(LocalDensity.current) { filterTop.toDp() },
        onDismiss = { showFilters = false },
    ) {
        FilterPanel(
            filters = filters,
            matchCount = shown.size,
            tab = filterTab.coerceIn(0, FILTER_TAB_COUNT - 1),
            onTab = { filterTab = it },
            sortMode = settings.sortMode,
            fightDescending = settings.fightDescending,
            onSortMode = vm::setSortMode,
            onFightDescending = vm::setFightDescending,
            actions = actions,
            live = if (settings.liveFilter) live else null,
            seasonLocked = settings.liveFilter && settings.liveSeasons.isNotEmpty(),
            onDone = { showFilters = false },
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

/** Corner of the app title's ripple; the M3 medium shape (12dp), also the start shape of the stats panel's transform. */
private val APP_TITLE_CORNER = 12.dp

/** How far the pressed title sinks (scale 1 → 0.96). */
private const val TITLE_PRESS_SINK = 0.04f

/** Width of the detail pane on large screens. */
private val DETAIL_PANE_WIDTH = 400.dp

/**
 * The top bar's title: the app name with a small expand arrow, and under it a Material 3 subtitle line (labelMedium,
 * onSurfaceVariant) with the collection progress. The whole block is one button that opens the stats panel; TalkBack reads
 * both lines and "View collection stats" as the action.
 */
@Composable
private fun AppTitle(
    subtitle: String?,
    enabled: Boolean,
    onClick: () -> Unit,
    open: () -> Float,
    onAnchor: (SheetAnchor) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val lit = cs.secondaryContainer
    // Press feedback for the whole title rectangle: it lights up and sinks slightly under the finger; the stats panel
    // then bursts out of that lit rectangle, starting in the same colour.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "titlePress",
    )
    Column(
        modifier
            // The text stays on the bar's 16dp keyline; the ripple gets 8dp of room around it.
            .offset(x = (-8).dp)
            // Measured after the offset and before the press scale: the exact rectangle the panel grows from.
            .onGloballyPositioned { onAnchor(SheetAnchor(it.boundsInRoot(), APP_TITLE_CORNER, lit)) }
            .graphicsLayer {
                val scale = 1f - TITLE_PRESS_SINK * press
                scaleX = scale
                scaleY = scale
            }
            .drawBehind {
                if (press > 0f) drawRoundRect(lit.copy(alpha = lit.alpha * press), cornerRadius = CornerRadius(APP_TITLE_CORNER.toPx()))
            }
            .clip(RoundedCornerShape(APP_TITLE_CORNER))
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                enabled = enabled,
                onClickLabel = stringResource(R.string.cd_view_stats),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.app_name),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (enabled) {
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant,
                    // Points up while the panel is open, turning with it.
                    modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = 180f * open() },
                )
            }
        }
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.labelMedium.merge(TabularNums),
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * The filter menu button: a classic ≡ that morphs into ✕ as the menu opens, drawn from [progress] (0..1) in the draw
 * phase only. Top and bottom bars swing ±45° onto the centre, the middle one fades.
 */
@Composable
private fun MenuCloseIcon(progress: () -> Float, contentDescription: String, modifier: Modifier = Modifier) {
    val color = LocalContentColor.current
    Canvas(
        modifier
            .size(24.dp)
            .semantics { this.contentDescription = contentDescription; role = Role.Image },
    ) {
        val t = progress()
        val unit = size.minDimension / 24f
        val half = 8f * unit // bars are 16dp wide (x 4..20)
        val gap = 5f * unit // at rest at y = 7, 12, 17
        val stroke = 2f * unit
        val c = center
        fun bar(dy: Float, degrees: Float, alpha: Float = 1f) = rotate(degrees, pivot = c) {
            drawLine(color.copy(alpha = color.alpha * alpha), Offset(c.x - half, c.y + dy), Offset(c.x + half, c.y + dy), stroke, StrokeCap.Round)
        }
        bar(-gap * (1f - t), 45f * t)
        if (t < 1f) bar(0f, 0f, 1f - t)
        bar(gap * (1f - t), -45f * t)
    }
}
