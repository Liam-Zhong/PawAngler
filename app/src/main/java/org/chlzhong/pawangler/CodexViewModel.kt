package org.chlzhong.pawangler

import android.app.Application
import android.net.Uri
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface LoadState {
    data object Loading : LoadState
    data class Ready(val fish: List<Fish>, val gameTabs: List<List<String>> = emptyList()) : LoadState
    data class Failed(val message: String) : LoadState
}

/**
 * Filters: search text + status (0 all / 1 complete / 2 incomplete / 3 followed) + season, time, weather, location,
 * rod and gear (light / heavy). Several picks inside one category are OR-ed, different categories are AND-ed.
 * Rods are derived from the fish's locations (pond / ice hole = pond rod, others = lure), see Fish.rodKinds.
 */
data class Filters(
    val query: String = "",
    val status: Int = 0,
    val seasons: Set<String> = emptySet(),
    val times: Set<String> = emptySet(),
    val weathers: Set<String> = emptySet(),
    val locations: Set<String> = emptySet(),
    val rods: Set<String> = emptySet(),
    val gears: Set<String> = emptySet(),
) {
    val activeCount: Int get() = seasons.size + times.size + weathers.size + locations.size + rods.size + gears.size

    /** Whether any filter-panel condition is active (the search text does not count: the search field is visible itself). */
    val isActive: Boolean get() = status != 0 || activeCount > 0
}

fun Filters.matches(f: Fish, done: Set<String>, starred: Set<String> = emptySet()): Boolean {
    val okStatus = when (status) {
        1 -> isComplete(f, done)
        2 -> !isComplete(f, done)
        3 -> f.id in starred
        else -> true
    }
    return okStatus &&
        f.matchesQuery(query) &&
        (seasons.isEmpty() || f.seasons.any { it in seasons }) &&
        (times.isEmpty() || f.times.any { it in times }) &&
        (weathers.isEmpty() || f.weather.any { it in weathers }) &&
        (locations.isEmpty() || f.locations.any { it in locations }) &&
        (rods.isEmpty() || f.rodKinds.any { it in rods }) &&
        (gears.isEmpty() || (f.gear != null && f.gear in gears))
}

/** One-shot snackbar message: string resources are resolved in the UI so they follow the current language. */
data class UiMessage(@StringRes val res: Int, @StringRes val reason: Int? = null)

/** A restore waiting for the user's confirmation. */
class PendingRestore(val data: BackupData, val ignored: Int)

private class Loaded(
    val fish: List<Fish>,
    val gameTabs: List<List<String>>,
    val done: Set<String>,
    val starred: Set<String>,
)

class CodexViewModel(app: Application) : AndroidViewModel(app) {
    private val progressStore = ProgressStore(app)
    private val settingsStore = SettingsStore(app)

    private val _load = MutableStateFlow<LoadState>(LoadState.Loading)
    val load: StateFlow<LoadState> = _load.asStateFlow()

    private val _done = MutableStateFlow<Set<String>>(emptySet())
    val done: StateFlow<Set<String>> = _done.asStateFlow()

    private val _starred = MutableStateFlow<Set<String>>(emptySet())
    val starred: StateFlow<Set<String>> = _starred.asStateFlow()

    private val _settings = MutableStateFlow(settingsStore.load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    // With the live filter on at start-up the Time filter is already locked to the current phase (and the Season filter to the
    // seasons chosen in Settings) and "Incomplete" is selected.
    private val _filters = MutableStateFlow(
        if (_settings.value.liveFilter) Filters().liveDefaults(livePhaseAt().id, _settings.value.liveSeasons) else Filters()
    )
    val filters: StateFlow<Filters> = _filters.asStateFlow()

    private val _pendingRestore = MutableStateFlow<PendingRestore?>(null)
    val pendingRestore: StateFlow<PendingRestore?> = _pendingRestore.asStateFlow()

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 4)

    /** One-shot messages (backup / restore results, ...) shown in a snackbar. */
    val messages: SharedFlow<UiMessage> = _messages.asSharedFlow()

    /** Content language (zh / en) the fish list is currently loaded for; empty until the UI reports it. */
    private var lang: String = ""

    /**
     * Called by the UI with the active language. The first call loads the data; later calls (the user switched
     * language) reload it quietly in the background so the list does not flash a spinner.
     */
    fun setLanguage(newLang: String) {
        if (newLang == lang && _load.value !is LoadState.Failed) return
        val firstLoad = lang.isEmpty()
        lang = newLang
        reload(showSpinner = firstLoad || _load.value !is LoadState.Ready)
    }

    /** Reads fish data and local progress on a background thread. */
    fun reload(showSpinner: Boolean = true) {
        if (lang.isEmpty()) return
        if (showSpinner) _load.value = LoadState.Loading
        val wanted = lang
        viewModelScope.launch {
            try {
                val ctx = getApplication<Application>()
                val loaded = withContext(Dispatchers.IO) {
                    bundledImages = ctx.assets.list("fish_images")?.toSet() ?: emptySet()
                    Loaded(loadFish(ctx, wanted), loadGameOrder(ctx), progressStore.load(), progressStore.loadStarred())
                }
                if (wanted != lang) return@launch // the language changed again while loading; the newer load wins
                _done.value = loaded.done
                _starred.value = loaded.starred
                _load.value = LoadState.Ready(loaded.fish, loaded.gameTabs)
            } catch (e: Exception) {
                _load.value = LoadState.Failed(e.message ?: e.javaClass.simpleName)
            }
        }
    }

    // ---- collection progress and follow list ----
    private fun commit(new: Set<String>) {
        _done.value = new
        progressStore.save(new)
    }

    private fun commitStarred(new: Set<String>) {
        _starred.value = new
        progressStore.saveStarred(new)
    }

    fun toggle(fishId: String, quality: Int) {
        val k = key(fishId, quality)
        val cur = _done.value
        commit(if (k in cur) cur - k else cur + k)
    }

    fun toggleStar(fishId: String) {
        val cur = _starred.value
        commitStarred(if (fishId in cur) cur - fishId else cur + fishId)
    }

    fun setAll(fish: Fish, collected: Boolean) {
        val keys = (0 until QUALITY_COUNT).map { key(fish.id, it) }
        val cur = _done.value
        commit(if (collected) cur + keys else cur - keys.toSet())
    }

    fun restore(snapshot: Set<String>) = commit(snapshot)

    fun restoreAll(progress: Set<String>, starred: Set<String>) {
        commit(progress)
        commitStarred(starred)
    }

    fun resetAll() = commit(emptySet())

    // ---- backup and restore ----
    fun exportTo(uri: Uri) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val text = Backup.encode(_done.value, _starred.value, now)
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val out = getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
                        ?: error("cannot write to the chosen location")
                    out.bufferedWriter(Charsets.UTF_8).use { it.write(text) }
                }.isSuccess
            }
            if (ok) {
                updateSettings { it.copy(lastBackupAt = now) }
                _messages.tryEmit(UiMessage(R.string.msg_backup_exported))
            } else {
                _messages.tryEmit(UiMessage(R.string.msg_export_failed))
            }
        }
    }

    /** Reads and validates a backup file; on success the UI asks the user to confirm. Nothing changes before that. */
    fun prepareRestore(uri: Uri) {
        viewModelScope.launch {
            val ids = (_load.value as? LoadState.Ready)?.fish?.map { it.id }?.toSet() ?: emptySet()
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val input = getApplication<Application>().contentResolver.openInputStream(uri)
                        ?: error("cannot read the chosen file")
                    val text = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    Backup.decode(text, ids).getOrThrow()
                }
            }
            result
                .onSuccess { _pendingRestore.value = PendingRestore(it.data, it.ignored) }
                .onFailure {
                    val reason = when ((it as? BackupException)?.reason) {
                        BackupException.Reason.NOT_BACKUP -> R.string.reason_not_backup
                        BackupException.Reason.UNSUPPORTED_VERSION -> R.string.reason_unsupported
                        null -> R.string.reason_unreadable
                    }
                    _messages.tryEmit(UiMessage(R.string.msg_restore_failed, reason))
                }
        }
    }

    fun confirmRestore() {
        val p = _pendingRestore.value ?: return
        restoreAll(p.data.progress, p.data.starred)
        _pendingRestore.value = null
    }

    fun cancelRestore() {
        _pendingRestore.value = null
    }

    // ---- filters ----
    fun setQuery(q: String) = _filters.update { it.copy(query = q) }
    fun setStatus(status: Int) = _filters.update { it.copy(status = status) }
    /** The Season filter cannot be changed by hand while the live filter holds the seasons chosen in Settings. */
    fun toggleSeason(s: String) {
        if (seasonsLocked()) return
        _filters.update { it.copy(seasons = it.seasons.toggled(s)) }
    }

    private fun seasonsLocked() = _settings.value.liveFilter && _settings.value.liveSeasons.isNotEmpty()
    /** The Time filter cannot be changed by hand while the live filter is on. */
    fun toggleTime(t: String) {
        if (_settings.value.liveFilter) return
        _filters.update { it.copy(times = it.times.toggled(t)) }
    }
    fun toggleWeather(w: String) = _filters.update { it.copy(weathers = it.weathers.toggled(w)) }
    fun toggleLocation(l: String) = _filters.update { it.copy(locations = it.locations.toggled(l)) }
    fun toggleRod(r: String) = _filters.update { it.copy(rods = it.rods.toggled(r)) }
    fun toggleGear(g: String) = _filters.update { it.copy(gears = it.gears.toggled(g)) }

    /** Clears the filter-panel conditions (the search text is kept). */
    fun clearFilters() = _filters.update {
        // With the live filter on, "clear" goes back to its defaults (time locked, "Incomplete"), never to an unlocked time.
        if (_settings.value.liveFilter) {
            Filters(query = it.query).liveDefaults(_livePhase.value.id, _settings.value.liveSeasons)
        } else {
            Filters(query = it.query)
        }
    }

    // ---- live filter ----
    private val _livePhase = MutableStateFlow(livePhaseAt())

    /** The current in-game phase and the minutes left in it; refreshed by [refreshLivePhase] once a minute while the app is visible. */
    val livePhase: StateFlow<LivePhase> = _livePhase.asStateFlow()

    private var savedTimes: Set<String> = emptySet()
    private var savedStatus: Int = 0

    /** The Season filter as it was before the live filter locked it; null while the seasons are not locked. */
    private var savedSeasons: Set<String>? = if (seasonsLocked()) emptySet() else null

    private fun lockSeasons(seasons: Set<String>) {
        if (savedSeasons == null) savedSeasons = _filters.value.seasons
        _filters.update { it.copy(seasons = seasons) }
    }

    private fun unlockSeasons() {
        savedSeasons?.let { saved -> _filters.update { it.copy(seasons = saved) } }
        savedSeasons = null
    }

    fun refreshLivePhase() {
        val now = livePhaseAt()
        if (now != _livePhase.value) _livePhase.value = now
        if (_settings.value.liveFilter) {
            _filters.update { if (it.times == setOf(now.id)) it else it.lockedToPhase(now.id) }
            if (seasonsLocked() && _filters.value.seasons != _settings.value.liveSeasons) lockSeasons(_settings.value.liveSeasons)
        }
    }

    fun setLiveFilter(enabled: Boolean) {
        if (enabled == _settings.value.liveFilter) return
        val now = livePhaseAt()
        _livePhase.value = now
        if (enabled) {
            // Remember what the user had so switching the live filter off puts it back.
            savedTimes = _filters.value.times
            savedStatus = _filters.value.status
            updateSettings { it.copy(liveFilter = true) }
            _filters.update { it.liveDefaults(now.id) }
            if (seasonsLocked()) lockSeasons(_settings.value.liveSeasons)
        } else {
            updateSettings { it.copy(liveFilter = false) }
            _filters.update { it.copy(times = savedTimes, status = savedStatus) }
            unlockSeasons()
            savedTimes = emptySet()
            savedStatus = 0
        }
    }

    /** The seasons chosen in Settings. With the live filter on they take effect at once (and none chosen releases the lock). */
    fun setLiveSeasons(seasons: Set<String>) {
        updateSettings { it.copy(liveSeasons = seasons) }
        if (!_settings.value.liveFilter) return
        if (seasons.isEmpty()) unlockSeasons() else lockSeasons(seasons)
    }

    // ---- settings ----
    fun setThemeMode(mode: ThemeMode) {
        updateSettings { it.copy(themeMode = mode) }
        AppCompatDelegate.setDefaultNightMode(mode.nightMode)
    }
    fun setDynamicColor(enabled: Boolean) = updateSettings { it.copy(dynamicColor = enabled) }
    fun setPureBlack(enabled: Boolean) = updateSettings { it.copy(pureBlack = enabled) }
    fun setShowQualityDots(enabled: Boolean) = updateSettings { it.copy(showQualityDots = enabled) }
    fun setGrayscale(enabled: Boolean) = updateSettings { it.copy(grayscaleUncollected = enabled) }
    fun setHaptics(enabled: Boolean) = updateSettings { it.copy(haptics = enabled) }
    fun setAlphabetIndex(enabled: Boolean) = updateSettings { it.copy(alphabetIndex = enabled) }
    fun setStartInSearch(enabled: Boolean) = updateSettings { it.copy(startInSearch = enabled) }
    fun setCardSize(size: Int) = updateSettings { it.copy(cardSize = size) }
    fun setSortMode(mode: SortMode) = updateSettings { it.copy(sortMode = mode) }
    fun setFightDescending(desc: Boolean) = updateSettings { it.copy(fightDescending = desc) }

    private fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val new = transform(_settings.value)
        _settings.value = new
        settingsStore.save(new)
    }

    private fun Set<String>.toggled(v: String): Set<String> = if (v in this) this - v else this + v
}

private inline fun <T> MutableStateFlow<T>.update(transform: (T) -> T) {
    value = transform(value)
}
