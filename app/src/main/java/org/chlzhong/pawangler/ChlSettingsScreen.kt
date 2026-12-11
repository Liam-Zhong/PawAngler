package org.chlzhong.pawangler

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date

/*
 * Settings, organized like Aegis Authenticator's: a list of sections (icon, title, one-line summary) that each open a page of
 * preferences grouped under small colored headings. Choices are made in dialogs and the current value is shown as the summary.
 * (Only the layout idea is borrowed; no Aegis code or resources are used.)
 */

const val AUTHOR_URL = "https://chlzhong.org"

/** Store page of the game the data, pictures and icons come from. */
const val PARTY_ANIMALS_STEAM_URL = "https://store.steampowered.com/app/1260320/Party_Animals/"

/** Durations of Settings as a whole sliding in from, and back out to, the end edge. */
internal const val SETTINGS_ENTER_MS = 300
internal const val SETTINGS_EXIT_MS = 250

/** Horizontal offset for Settings entering from / leaving to the end edge: right in LTR layouts, left in RTL. */
internal fun settingsSlide(fullWidth: Int, rtl: Boolean): Int = (fullWidth / 8).let { if (rtl) -it else it }

/** Material shared axis X between settings pages. */
private const val SHARED_AXIS_MS = 300
private const val SHARED_AXIS_FADE_OUT_MS = 90
private val SHARED_AXIS_SHIFT = 30.dp

/** How deep a page sits, so moving deeper and coming back slide in opposite directions. */
private fun settingsDepth(page: String): Int = when (page) {
    SettingsPage.ROOT -> 0
    SettingsPage.LICENSES -> 2
    else -> 1
}

object SettingsPage {
    const val ROOT = "root"
    const val APPEARANCE = "appearance"
    const val DISPLAY = "display"
    const val BEHAVIOR = "behavior"
    const val DATA = "data"
    const val ABOUT = "about"
    const val LICENSES = "licenses"

    /** The page a Back press goes to; null means "leave Settings". */
    fun parent(page: String): String? = when (page) {
        ROOT -> null
        LICENSES -> ABOUT
        else -> ROOT
    }
}

/** Everything the settings pages can do, so the pages stay free of ViewModel details. */
class SettingsActions(
    val setThemeMode: (ThemeMode) -> Unit,
    val setDynamicColor: (Boolean) -> Unit,
    val setPureBlack: (Boolean) -> Unit,
    val setLanguage: (String) -> Unit,
    val setCardSize: (Int) -> Unit,
    val setShowQualityDots: (Boolean) -> Unit,
    val setGrayscale: (Boolean) -> Unit,
    val setSortMode: (SortMode) -> Unit,
    val setFightDescending: (Boolean) -> Unit,
    val setStartInSearch: (Boolean) -> Unit,
    val setLiveFilter: (Boolean) -> Unit,
    val setLiveSeasons: (Set<String>) -> Unit,
    val setAlphabetIndex: (Boolean) -> Unit,
    val setHaptics: (Boolean) -> Unit,
    val onExport: () -> Unit,
    val onImport: () -> Unit,
    val onShareCard: () -> Unit,
    val onReset: () -> Unit,
)

fun openUrl(ctx: Context, url: String) {
    try {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: Exception) {
        // No app can open the link: ignore.
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsHost(
    page: String,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
    settings: AppSettings,
    actions: SettingsActions,
    dataReady: Boolean,
) {
    val cs = MaterialTheme.colorScheme
    BackHandler(onBack = onBack)
    val title = stringResource(
        when (page) {
            SettingsPage.APPEARANCE -> R.string.settings_appearance
            SettingsPage.DISPLAY -> R.string.settings_display
            SettingsPage.BEHAVIOR -> R.string.settings_behavior
            SettingsPage.DATA -> R.string.settings_data
            SettingsPage.ABOUT -> R.string.settings_about
            SettingsPage.LICENSES -> R.string.licenses_title
            else -> R.string.settings_title
        },
    )
    // Surface also swallows touches, so nothing underneath (the list) can be tapped through the settings screen.
    Surface(Modifier.fillMaxSize(), color = cs.background) {
        Scaffold(
            containerColor = cs.background,
            topBar = {
                TopAppBar(
                    title = { Text(title) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.surface, scrolledContainerColor = cs.surface),
                )
            },
        ) { padding ->
            // Material shared axis X: going deeper slides in from the end edge, Back slides the page out the way it came.
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            val axisShift = with(LocalDensity.current) { SHARED_AXIS_SHIFT.roundToPx() }
            AnimatedContent(
                targetState = page,
                label = "settingsPage",
                modifier = Modifier.padding(padding),
                transitionSpec = {
                    val forward = settingsDepth(targetState) >= settingsDepth(initialState)
                    val dir = (if (forward) 1 else -1) * (if (rtl) -1 else 1)
                    (
                        fadeIn(tween(SHARED_AXIS_MS - SHARED_AXIS_FADE_OUT_MS, delayMillis = SHARED_AXIS_FADE_OUT_MS, easing = LinearOutSlowInEasing)) +
                            slideInHorizontally(tween(SHARED_AXIS_MS, easing = FastOutSlowInEasing)) { dir * axisShift }
                        ) togetherWith (
                        fadeOut(tween(SHARED_AXIS_FADE_OUT_MS, easing = FastOutLinearInEasing)) +
                            slideOutHorizontally(tween(SHARED_AXIS_MS, easing = FastOutSlowInEasing)) { -dir * axisShift }
                        )
                },
            ) { p ->
                if (p == SettingsPage.LICENSES) {
                    LicensesPage()
                } else {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        when (p) {
                            SettingsPage.APPEARANCE -> AppearancePage(settings, actions)
                            SettingsPage.DISPLAY -> DisplayPage(settings, actions)
                            SettingsPage.BEHAVIOR -> BehaviorPage(settings, actions)
                            SettingsPage.DATA -> DataPage(settings, actions, dataReady)
                            SettingsPage.ABOUT -> AboutPage(onNavigate)
                            else -> RootPage(onNavigate)
                        }
                        Spacer(Modifier.height(24.dp).navigationBarsPadding())
                    }
                }
            }
        }
    }
}

// ---- building blocks ------------------------------------------------------------------------

@Composable
private fun CategoryHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp),
    )
}

/** A preference row: optional leading icon, title, optional summary, optional trailing content. */
@Composable
private fun PrefRow(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    titleColor: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val alpha = if (enabled) 1f else DISABLED_ALPHA
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = cs.primary.copy(alpha = alpha), modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (titleColor == Color.Unspecified) cs.onSurface.copy(alpha = alpha) else titleColor.copy(alpha = alpha),
            )
            if (summary != null) {
                Text(summary, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant.copy(alpha = alpha))
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
private fun SwitchRow(title: String, summary: String?, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    PrefRow(
        title = title,
        summary = summary,
        enabled = enabled,
        modifier = Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
        trailing = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
    )
}

/** Single-choice dialog; picking an entry applies it and closes the dialog (like Aegis' choice dialogs). */
@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { (value, label) ->
                    Row(
                        Modifier.fillMaxWidth()
                            .selectable(selected = value == selected, role = Role.RadioButton, onClick = { onSelect(value); onDismiss() })
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = value == selected, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/** Multi-choice dialog: nothing changes until OK; "Clear" empties the selection (the pref then means "no season"). */
@Composable
private fun <T> MultiChoiceDialog(
    title: String,
    message: String,
    options: List<Pair<T, String>>,
    selected: Set<T>,
    onConfirm: (Set<T>) -> Unit,
    onDismiss: () -> Unit,
) {
    var picked by remember { mutableStateOf(selected) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                options.forEach { (value, label) ->
                    val on = value in picked
                    Row(
                        Modifier.fillMaxWidth()
                            .toggleable(value = on, role = Role.Checkbox, onValueChange = { picked = if (on) picked - value else picked + value })
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = on, onCheckedChange = null)
                        Spacer(Modifier.width(12.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(picked); onDismiss() }) { Text(stringResource(R.string.action_done)) } },
        dismissButton = {
            Row {
                TextButton(onClick = { picked = emptySet() }, enabled = picked.isNotEmpty()) { Text(stringResource(R.string.action_clear)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
            }
        },
    )
}

// ---- pages --------------------------------------------------------------------------------

@Composable
private fun RootPage(onNavigate: (String) -> Unit) {
    PrefRow(stringResource(R.string.settings_appearance), summary = stringResource(R.string.settings_appearance_sum), icon = AppearanceIcon,
        onClick = { onNavigate(SettingsPage.APPEARANCE) })
    PrefRow(stringResource(R.string.settings_display), summary = stringResource(R.string.settings_display_sum), icon = DisplayIcon,
        onClick = { onNavigate(SettingsPage.DISPLAY) })
    PrefRow(stringResource(R.string.settings_behavior), summary = stringResource(R.string.settings_behavior_sum), icon = BehaviorIcon,
        onClick = { onNavigate(SettingsPage.BEHAVIOR) })
    PrefRow(stringResource(R.string.settings_data), summary = stringResource(R.string.settings_data_sum), icon = DataIcon,
        onClick = { onNavigate(SettingsPage.DATA) })
    PrefRow(stringResource(R.string.settings_about), summary = stringResource(R.string.settings_about_sum), icon = Icons.Filled.Info,
        onClick = { onNavigate(SettingsPage.ABOUT) })
}

@Composable
private fun AppearancePage(settings: AppSettings, actions: SettingsActions) {
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    val themeLabel = stringResource(settings.themeMode.labelRes)
    val currentLanguageText = languageLabel(AppLanguage.current())

    CategoryHeader(stringResource(R.string.cat_app))
    PrefRow(
        stringResource(R.string.pref_theme),
        summary = stringResource(R.string.pref_selected, themeLabel),
        onClick = { dialog = "theme" },
    )
    SwitchRow(
        stringResource(R.string.pref_pure_black), stringResource(R.string.pref_pure_black_sum),
        settings.pureBlack, onChange = actions.setPureBlack,
    )
    SwitchRow(
        stringResource(R.string.pref_dynamic),
        stringResource(if (DYNAMIC_COLOR_SUPPORTED) R.string.pref_dynamic_sum else R.string.pref_dynamic_unsupported),
        settings.dynamicColor && DYNAMIC_COLOR_SUPPORTED, enabled = DYNAMIC_COLOR_SUPPORTED, onChange = actions.setDynamicColor,
    )
    PrefRow(
        stringResource(R.string.pref_language),
        summary = stringResource(R.string.pref_selected, currentLanguageText),
        onClick = { dialog = "language" },
    )

    when (dialog) {
        "theme" -> ChoiceDialog(
            title = stringResource(R.string.dialog_choose_theme),
            options = ThemeMode.values().map { it to stringResource(it.labelRes) },
            selected = settings.themeMode,
            onSelect = actions.setThemeMode,
            onDismiss = { dialog = null },
        )
        "language" -> ChoiceDialog(
            title = stringResource(R.string.dialog_choose_language),
            options = AppLanguage.all.map { it to languageLabel(it) },
            selected = AppLanguage.current(),
            onSelect = actions.setLanguage,
            onDismiss = { dialog = null },
        )
    }
}

@Composable
private fun languageLabel(code: String): String = stringResource(
    when (code) {
        AppLanguage.EN -> R.string.lang_en
        AppLanguage.ZH -> R.string.lang_zh
        else -> R.string.lang_system
    },
)

@Composable
private fun DisplayPage(settings: AppSettings, actions: SettingsActions) {
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }

    CategoryHeader(stringResource(R.string.cat_cards))
    PrefRow(
        stringResource(R.string.pref_card_size),
        summary = stringResource(R.string.pref_selected, stringResource(CARD_SIZE_LABEL_RES[settings.cardSize])),
        onClick = { dialog = "card" },
    )
    SwitchRow(stringResource(R.string.pref_show_dots), stringResource(R.string.pref_show_dots_sum), settings.showQualityDots, onChange = actions.setShowQualityDots)
    SwitchRow(stringResource(R.string.pref_grayscale), stringResource(R.string.pref_grayscale_sum), settings.grayscaleUncollected, onChange = actions.setGrayscale)

    CategoryHeader(stringResource(R.string.cat_sorting))
    PrefRow(
        stringResource(R.string.pref_sort),
        summary = stringResource(R.string.pref_selected, stringResource(settings.sortMode.labelRes)),
        onClick = { dialog = "sort" },
    )
    SwitchRow(
        stringResource(R.string.pref_fight_desc), stringResource(R.string.pref_fight_desc_sum),
        settings.fightDescending, onChange = actions.setFightDescending,
    )

    when (dialog) {
        "card" -> ChoiceDialog(
            title = stringResource(R.string.dialog_choose_card_size),
            options = CARD_SIZE_LABEL_RES.mapIndexed { i, res -> i to stringResource(res) },
            selected = settings.cardSize,
            onSelect = actions.setCardSize,
            onDismiss = { dialog = null },
        )
        "sort" -> ChoiceDialog(
            title = stringResource(R.string.dialog_choose_sort),
            options = SortMode.values().map { it to stringResource(it.labelRes) },
            selected = settings.sortMode,
            onSelect = actions.setSortMode,
            onDismiss = { dialog = null },
        )
    }
}

@Composable
private fun BehaviorPage(settings: AppSettings, actions: SettingsActions) {
    var seasonDialog by rememberSaveable { mutableStateOf(false) }
    val labels = rememberLabels()
    CategoryHeader(stringResource(R.string.cat_filtering))
    SwitchRow(stringResource(R.string.pref_live_filter), stringResource(R.string.pref_live_filter_sum), settings.liveFilter, onChange = actions.setLiveFilter)
    val seasonText = if (settings.liveSeasons.isEmpty()) {
        stringResource(R.string.pref_season_none)
    } else {
        labels.list(SEASON_ORDER.filter { it in settings.liveSeasons }, labels::season)
    }
    PrefRow(
        stringResource(R.string.pref_live_season),
        summary = stringResource(R.string.pref_live_season_sum, seasonText),
        onClick = { seasonDialog = true },
    )
    if (seasonDialog) {
        MultiChoiceDialog(
            title = stringResource(R.string.dialog_choose_seasons),
            message = stringResource(R.string.dialog_choose_seasons_msg),
            options = SEASON_ORDER.map { it to labels.season(it) },
            selected = settings.liveSeasons,
            onConfirm = actions.setLiveSeasons,
            onDismiss = { seasonDialog = false },
        )
    }
    CategoryHeader(stringResource(R.string.cat_general))
    SwitchRow(stringResource(R.string.pref_start_search), stringResource(R.string.pref_start_search_sum), settings.startInSearch, onChange = actions.setStartInSearch)
    SwitchRow(stringResource(R.string.pref_alphabet_index), stringResource(R.string.pref_alphabet_index_sum), settings.alphabetIndex, onChange = actions.setAlphabetIndex)
    SwitchRow(stringResource(R.string.pref_haptics), stringResource(R.string.pref_haptics_sum), settings.haptics, onChange = actions.setHaptics)
}

@Composable
private fun DataPage(settings: AppSettings, actions: SettingsActions, dataReady: Boolean) {
    CategoryHeader(stringResource(R.string.cat_backup))
    PrefRow(stringResource(R.string.pref_export), summary = stringResource(R.string.pref_export_sum), enabled = dataReady, onClick = actions.onExport)
    PrefRow(stringResource(R.string.pref_restore), summary = stringResource(R.string.pref_restore_sum), enabled = dataReady, onClick = actions.onImport)
    PrefRow(
        if (settings.lastBackupAt > 0L) {
            stringResource(R.string.pref_last_backup, DateFormat.getDateTimeInstance().format(Date(settings.lastBackupAt)))
        } else {
            stringResource(R.string.pref_never_backup)
        },
        summary = stringResource(R.string.backup_privacy),
    )

    CategoryHeader(stringResource(R.string.cat_share))
    PrefRow(stringResource(R.string.pref_share_card), summary = stringResource(R.string.pref_share_card_sum), enabled = dataReady, onClick = actions.onShareCard)

    CategoryHeader(stringResource(R.string.cat_reset))
    PrefRow(
        stringResource(R.string.pref_reset),
        summary = stringResource(R.string.pref_reset_sum),
        enabled = dataReady,
        titleColor = MaterialTheme.colorScheme.error,
        onClick = actions.onReset,
    )
}

@Composable
private fun AboutPage(onNavigate: (String) -> Unit) {
    val ctx = LocalContext.current
    val version = BuildConfig.VERSION_NAME
    val cs = MaterialTheme.colorScheme

    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Hero: the launcher icon, the name, the version as a pill and a one-paragraph description, all centered.
        Column(
            Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                shadowElevation = 6.dp,
                color = cs.surfaceContainerHigh,
            ) {
                Image(
                    painter = painterResource(R.drawable.pawangler_about_icon),
                    contentDescription = null,
                    modifier = Modifier.size(96.dp).clip(RoundedCornerShape(28.dp)),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.about_version, version),
                style = MaterialTheme.typography.labelLarge,
                color = cs.onSecondaryContainer,
                modifier = Modifier.clip(CircleShape).background(cs.secondaryContainer).padding(horizontal = 12.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.about_description),
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }

        AboutGroup {
            AboutInfoRow(
                icon = Icons.Filled.Person,
                title = stringResource(R.string.about_author),
                summary = stringResource(R.string.about_author_sum),
                link = AUTHOR_URL.hostOf(),
                external = true,
                onClick = { openUrl(ctx, AUTHOR_URL) },
            )
            AboutDivider()
            AboutInfoRow(
                icon = Icons.Filled.PlayArrow,
                title = stringResource(R.string.about_credits),
                summary = stringResource(R.string.about_credits_sum),
                link = PARTY_ANIMALS_STEAM_URL.hostOf(),
                external = true,
                onClick = { openUrl(ctx, PARTY_ANIMALS_STEAM_URL) },
            )
            AboutDivider()
            AboutInfoRow(
                icon = DescriptionIcon,
                title = stringResource(R.string.about_licenses),
                summary = stringResource(R.string.about_licenses_sum),
                onClick = { onNavigate(SettingsPage.LICENSES) },
            )
        }

        AboutGroup {
            AboutInfoRow(
                icon = Icons.Filled.Lock,
                title = stringResource(R.string.about_privacy_title),
                summary = stringResource(R.string.about_privacy),
            )
            AboutDivider()
            AboutInfoRow(
                icon = Icons.Filled.Info,
                title = stringResource(R.string.about_disclaimer_title),
                summary = stringResource(R.string.about_disclaimer),
            )
        }
    }
}

private fun String.hostOf(): String = removePrefix("https://").removePrefix("http://").substringBefore('/')

/** A rounded container that groups related rows, like the cards of a modern settings screen. */
@Composable
private fun AboutGroup(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) { content() }
    }
}

/** Divider inset to line up with the row text (16 dp padding + 44 dp icon + 16 dp gap). */
@Composable
private fun AboutDivider() {
    HorizontalDivider(Modifier.padding(start = 76.dp, end = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
}

@Composable
private fun AboutInfoRow(
    icon: ImageVector,
    title: String,
    summary: String,
    onClick: (() -> Unit)? = null,
    /** Shown under the summary in the link color (the host of the page this row opens). */
    link: String? = null,
    /** The row opens a web page (trailing "open in new" icon) instead of another screen (chevron). */
    external: Boolean = false,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button) { onClick() } else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = if (onClick != null) Alignment.CenterVertically else Alignment.Top,
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(cs.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = cs.onSecondaryContainer, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(summary, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            if (link != null) {
                Text(link, style = MaterialTheme.typography.bodyMedium, color = cs.primary)
            }
        }
        if (onClick != null) {
            Spacer(Modifier.width(8.dp))
            if (external) Icon(OpenInNewIcon, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(20.dp))
            else Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = cs.onSurfaceVariant)
        }
    }
}

/** Searchable list of the libraries bundled in the app; tapping one opens its project page. */
@Composable
private fun LicensesPage() {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) OPEN_SOURCE_LIBS
        else OPEN_SOURCE_LIBS.filter { (it.name + " " + it.artifact + " " + it.license).lowercase().contains(q) }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            label = { Text(stringResource(R.string.licenses_search)) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
        if (shown.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.licenses_none), color = cs.onSurfaceVariant)
            }
        }
        shown.forEach { lib ->
            Column(
                Modifier.fillMaxWidth().clickable { openUrl(ctx, lib.url) }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(lib.name, style = MaterialTheme.typography.bodyLarge)
                Text("${lib.artifact}:${lib.version}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                Text(lib.license, style = MaterialTheme.typography.labelMedium, color = cs.primary)
            }
        }
        HorizontalDivider(color = cs.outlineVariant, modifier = Modifier.padding(top = 8.dp))
        Text(
            stringResource(R.string.licenses_footer),
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
        )
        Spacer(Modifier.height(16.dp).navigationBarsPadding())
    }
}
