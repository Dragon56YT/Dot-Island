package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.system.GlyphSyncController
import com.example.core.system.InstalledAppInfo
import com.example.data.prefs.AppCapsuleProfile
import com.example.data.prefs.AppNotificationRule
import com.example.data.prefs.GlyphPatternStyle
import com.example.data.prefs.IslandPreferences
import com.example.data.prefs.StandbyShortcutCatalog
import com.example.ui.components.NothingCard
import com.example.ui.components.UnifiedSearchFilterBar
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppsStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.island.DotIslandMotion
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.LocalIslandAccent
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite

private enum class AppFilterTab {
    ALL,
    MESSAGING,
    CUSTOM,
    ISLAND_ONLY,
    ACTIVE,
    MUTED,
    AUTO_LAYOUT;

    fun label(strings: AppsStrings): String = when (this) {
        ALL -> strings.filterAll
        MESSAGING -> strings.filterMessaging
        CUSTOM -> strings.filterCustom
        ISLAND_ONLY -> strings.filterIslandOnly
        ACTIVE -> strings.filterActive
        MUTED -> strings.filterMuted
        AUTO_LAYOUT -> strings.filterAutoLayout
    }
}

private val MESSAGING_PACKAGE_TOKENS = listOf(
    "whatsapp",
    "telegram",
    "org.thoughtcrime.securesms",
    "signal",
    "discord",
    "slack",
    "facebook.orca",
    "facebook.mlite",
    "viber",
    "line.android",
    "jp.naver.line",
    "tencent.mm",
    "wechat",
    "skype",
    "instagram",
    "snapchat",
    "kakao",
    "threema",
    "im.vector",
    "apps.messaging",
    ".mms",
    ".sms",
    "messaging",
    "messenger",
)

private val MESSAGING_NAME_TOKENS = listOf(
    "whatsapp",
    "telegram",
    "signal",
    "discord",
    "messenger",
    "mensajes",
    "messages",
    "mensagens",
    "messagerie",
    "nachrichten",
    "messaggi",
    "wechat",
    "viber",
    "slack",
    "sms",
)

private fun isMessagingApp(app: InstalledAppInfo): Boolean {
    val pkg = app.packageName.lowercase()
    val name = app.appName.lowercase()
    return MESSAGING_PACKAGE_TOKENS.any { token -> pkg.contains(token) } ||
        MESSAGING_NAME_TOKENS.any { token -> name.contains(token) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppsScreen(
    apps: List<InstalledAppInfo>,
    isLoading: Boolean,
    prefs: IslandPreferences,
    onSetAppRule: (String, AppNotificationRule) -> Unit,
    onToggleEssentialPackage: (String) -> Unit = {},
    onAddKeywordFilter: (String) -> Unit = {},
    onRemoveKeywordFilter: (String) -> Unit = {},
    onClearCustomRules: () -> Unit,
    onBack: () -> Unit,
    contentPadding: PaddingValues,
    onSetAppCapsuleProfile: (String, AppCapsuleProfile) -> Unit = { _, _ -> },
    isExpandedLayout: Boolean = false,
    onSetAppGlyphPattern: (String, GlyphPatternStyle?) -> Unit = { _, _ -> },
) {
    BackHandler(onBack = onBack)

    val accent = LocalIslandAccent.current
    val focusManager = LocalFocusManager.current
    val appStrings = LocalAppStrings.current
    val lang = appStrings.language
    val strings = appStrings.apps
    var query by remember { mutableStateOf("") }
    var keywordDraft by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf(AppFilterTab.ALL) }

    val customRuleCount = remember(prefs.appNotificationRules, prefs.blockedNotificationPackages, prefs.appCapsuleProfiles, prefs.appGlyphPatterns) {
        val explicitNonDefault = prefs.appNotificationRules.count { it.value != AppNotificationRule.FOLLOW_GLOBAL }
        val legacyBlockedOnly = prefs.blockedNotificationPackages.count { it !in prefs.appNotificationRules }
        val customProfiles = prefs.appCapsuleProfiles.count { it.value != AppCapsuleProfile.FOLLOW_GLOBAL }
        val customGlyphs = prefs.appGlyphPatterns.size
        explicitNonDefault + legacyBlockedOnly + customProfiles + customGlyphs
    }

    val filtered = remember(
        apps,
        query,
        filterTab,
        prefs.appNotificationRules,
        prefs.blockedNotificationPackages,
        prefs.appCapsuleProfiles,
        prefs.appGlyphPatterns,
        prefs.essentialPackages,
    ) {
        apps.filter { app ->
            val matchesQuery = query.isBlank() ||
                app.appName.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            val rule = prefs.notificationRuleFor(app.packageName)
            val capsuleProfile = prefs.capsuleProfileFor(app.packageName)
            val hasCustomConfig = rule != AppNotificationRule.FOLLOW_GLOBAL ||
                capsuleProfile != AppCapsuleProfile.FOLLOW_GLOBAL ||
                app.packageName in prefs.appGlyphPatterns ||
                app.packageName in prefs.essentialPackages ||
                app.packageName in prefs.blockedNotificationPackages
            val matchesTab = when (filterTab) {
                AppFilterTab.ALL -> true
                AppFilterTab.MESSAGING -> isMessagingApp(app)
                AppFilterTab.CUSTOM -> hasCustomConfig
                AppFilterTab.ISLAND_ONLY -> rule == AppNotificationRule.ISLAND_ONLY
                AppFilterTab.ACTIVE -> rule != AppNotificationRule.BLOCKED
                AppFilterTab.MUTED -> rule == AppNotificationRule.BLOCKED
                AppFilterTab.AUTO_LAYOUT -> capsuleProfile != AppCapsuleProfile.FOLLOW_GLOBAL
            }
            matchesQuery && matchesTab
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NothingObsidian),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = if (isExpandedLayout) 1120.dp else 640.dp)
                .fillMaxSize()
                .padding(
                    top = contentPadding.calculateTopPadding() + 8.dp,
                    bottom = contentPadding.calculateBottomPadding(),
                    start = 16.dp,
                    end = 16.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.backCd, tint = NothingWhite)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.title,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = DotoFontFamily,
                            color = NothingWhite,
                        ),
                    )
                    Text(
                        text = strings.subtitleStats(filtered.size, apps.size, prefs.essentialPackages.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = NothingGrayLight,
                    )
                }
                if (customRuleCount > 0) {
                    TextButton(
                        onClick = onClearCustomRules,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(strings.resetCountBtn(customRuleCount), color = accent, maxLines = 1)
                    }
                }
            }

            UnifiedSearchFilterBar(
                query = query,
                onQueryChange = { query = it },
                placeholder = strings.searchPlaceholder,
                clearCd = strings.clearSearchCd,
                matchesCountText = strings.searchMatchesCount(filtered.size),
                searchTestTag = "apps_search_input",
                matchesCountTestTag = "apps_search_matches_count",
                filters = AppFilterTab.entries.map { it to it.label(strings) },
                selectedFilter = filterTab,
                onSelectFilter = { filterTab = it },
                chipTagOf = { "apps_filter_${it.name.lowercase()}" },
            )

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accent)
                }
            } else if (isExpandedLayout) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.38f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 24.dp),
                    ) {
                        KeywordFilterCard(
                            prefs = prefs,
                            lang = lang,
                            strings = strings,
                            accent = accent,
                            keywordDraft = keywordDraft,
                            onKeywordDraftChange = { keywordDraft = it },
                            onAddKeywordFilter = onAddKeywordFilter,
                            onRemoveKeywordFilter = onRemoveKeywordFilter,
                        )
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(0.62f)
                            .fillMaxHeight()
                            .testTag("apps_lazy_column"),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        if (filtered.isEmpty()) {
                            item(key = "apps_empty") {
                                AppsEmptyStateCard(
                                    emptyText = strings.emptyApps,
                                    canResetFilters = query.isNotBlank() || filterTab != AppFilterTab.ALL,
                                    resetLabel = strings.clearFiltersBtn,
                                    accent = accent,
                                    onResetFilters = {
                                        query = ""
                                        filterTab = AppFilterTab.ALL
                                    },
                                )
                            }
                        } else {
                            items(filtered, key = { it.packageName }) { app ->
                                AppRuleItemCard(
                                    app = app,
                                    prefs = prefs,
                                    lang = lang,
                                    strings = strings,
                                    accent = accent,
                                    onSetAppRule = onSetAppRule,
                                    onToggleEssentialPackage = onToggleEssentialPackage,
                                    onSetAppCapsuleProfile = onSetAppCapsuleProfile,
                                    onSetAppGlyphPattern = onSetAppGlyphPattern,
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("apps_lazy_column"),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    item(key = "keyword_filter_card") {
                        KeywordFilterCard(
                            prefs = prefs,
                            lang = lang,
                            strings = strings,
                            accent = accent,
                            keywordDraft = keywordDraft,
                            onKeywordDraftChange = { keywordDraft = it },
                            onAddKeywordFilter = onAddKeywordFilter,
                            onRemoveKeywordFilter = onRemoveKeywordFilter,
                        )
                    }

                    if (filtered.isEmpty()) {
                        item(key = "apps_empty") {
                            AppsEmptyStateCard(
                                emptyText = strings.emptyApps,
                                canResetFilters = query.isNotBlank() || filterTab != AppFilterTab.ALL,
                                resetLabel = strings.clearFiltersBtn,
                                accent = accent,
                                onResetFilters = {
                                    query = ""
                                    filterTab = AppFilterTab.ALL
                                },
                            )
                        }
                    } else {
                        items(filtered, key = { it.packageName }) { app ->
                            AppRuleItemCard(
                                app = app,
                                prefs = prefs,
                                lang = lang,
                                strings = strings,
                                accent = accent,
                                onSetAppRule = onSetAppRule,
                                onToggleEssentialPackage = onToggleEssentialPackage,
                                onSetAppCapsuleProfile = onSetAppCapsuleProfile,
                                onSetAppGlyphPattern = onSetAppGlyphPattern,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppsEmptyStateCard(
    emptyText: String,
    canResetFilters: Boolean,
    resetLabel: String,
    accent: Color,
    onResetFilters: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("apps_empty"),
        shape = RoundedCornerShape(20.dp),
        color = NothingCharcoal,
        border = BorderStroke(1.dp, NothingBorder),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = null,
                    tint = NothingGrayLight,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NothingGrayLight,
                )
            }
            if (canResetFilters) {
                OutlinedButton(
                    onClick = onResetFilters,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("apps_clear_search_filter_btn"),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                ) {
                    Text(resetLabel, color = NothingWhite)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KeywordFilterCard(
    prefs: IslandPreferences,
    lang: AppLanguage,
    strings: AppsStrings,
    accent: Color,
    keywordDraft: String,
    onKeywordDraftChange: (String) -> Unit,
    onAddKeywordFilter: (String) -> Unit,
    onRemoveKeywordFilter: (String) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    NothingCard(borderColor = accent.copy(alpha = 0.35f)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Rounded.FilterAlt, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.keywordTitle, style = MaterialTheme.typography.titleMedium, color = NothingWhite)
                Text(
                    text = strings.keywordDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = NothingGrayLight,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = keywordDraft,
                onValueChange = onKeywordDraftChange,
                modifier = Modifier
                    .weight(1f)
                    .testTag("keyword_filter_input"),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (keywordDraft.isNotBlank() && prefs.notificationKeywordFilters.size < 20) {
                            onAddKeywordFilter(keywordDraft)
                            onKeywordDraftChange("")
                        }
                        focusManager.clearFocus()
                    },
                ),
                placeholder = { Text(strings.keywordPlaceholder, color = NothingGrayLight) },
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = NothingBorder,
                    focusedContainerColor = NothingSurfaceElevated,
                    unfocusedContainerColor = NothingSurfaceElevated,
                    focusedTextColor = NothingWhite,
                    unfocusedTextColor = NothingWhite,
                ),
            )
            val canAddKeyword = prefs.notificationKeywordFilters.size < 20
            Surface(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(enabled = canAddKeyword) {
                        if (keywordDraft.isNotBlank()) {
                            onAddKeywordFilter(keywordDraft)
                            onKeywordDraftChange("")
                            focusManager.clearFocus()
                        }
                    }
                    .testTag("keyword_filter_add_button"),
                shape = RoundedCornerShape(50),
                color = if (canAddKeyword) accent else NothingSurfaceElevated,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = strings.keywordAddCd,
                        tint = if (!canAddKeyword) NothingGrayLight else if (accent == NothingWhite) NothingObsidian else NothingWhite,
                    )
                }
            }
        }
        if (prefs.notificationKeywordFilters.size >= 20) {
            Text(
                text = strings.keywordLimitReached(20),
                style = MaterialTheme.typography.labelSmall,
                color = NothingGrayLight,
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            prefs.notificationKeywordFilters.forEach { kw ->
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { onRemoveKeywordFilter(kw) }
                        .testTag("keyword_filter_chip_$kw"),
                    shape = RoundedCornerShape(50),
                    color = accent.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(kw, style = MaterialTheme.typography.labelSmall, color = NothingWhite)
                        Icon(Icons.Rounded.Close, contentDescription = strings.keywordRemoveCd, tint = accent, modifier = Modifier.size(12.dp))
                    }
                }
            }
            StandbyShortcutCatalog.keywordFilterPresets(lang)
                .filterNot { preset -> prefs.notificationKeywordFilters.any { it.equals(preset, ignoreCase = true) } }
                .forEach { preset ->
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onAddKeywordFilter(preset) },
                        shape = RoundedCornerShape(50),
                        color = NothingSurfaceElevated,
                        border = BorderStroke(1.dp, NothingBorder),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "+ $preset",
                                style = MaterialTheme.typography.labelSmall,
                                color = NothingGrayLight,
                            )
                        }
                    }
                }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppRuleItemCard(
    app: InstalledAppInfo,
    prefs: IslandPreferences,
    lang: AppLanguage,
    strings: AppsStrings,
    accent: Color,
    onSetAppRule: (String, AppNotificationRule) -> Unit,
    onToggleEssentialPackage: (String) -> Unit,
    onSetAppCapsuleProfile: (String, AppCapsuleProfile) -> Unit,
    onSetAppGlyphPattern: (String, GlyphPatternStyle?) -> Unit,
) {
    val rule = prefs.notificationRuleFor(app.packageName)
    val capsuleProfile = prefs.capsuleProfileFor(app.packageName)
    val glyphPattern = prefs.appGlyphPatterns[app.packageName]
    val reducedMotion = DotIslandMotion.rememberReducedMotion()
    var expanded by rememberSaveable(app.packageName) { mutableStateOf(false) }

    val ruleSummaryColor = when (rule) {
        AppNotificationRule.ISLAND_ONLY -> accent
        AppNotificationRule.BLOCKED -> NothingRed
        AppNotificationRule.SYSTEM_AND_ISLAND -> NothingEmerald
        else -> NothingGrayLight
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = NothingCharcoal,
        border = BorderStroke(
            width = 1.dp,
            color = when (rule) {
                AppNotificationRule.ISLAND_ONLY -> accent.copy(alpha = 0.6f)
                AppNotificationRule.BLOCKED -> NothingRed.copy(alpha = 0.45f)
                AppNotificationRule.SYSTEM_AND_ISLAND -> NothingEmerald.copy(alpha = 0.45f)
                else -> NothingBorder
            },
        ),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val iconBmp = app.icon?.takeIf { !it.isRecycled }
                if (iconBmp != null) {
                    Image(
                        bitmap = iconBmp.asImageBitmap(),
                        contentDescription = app.appName,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(NothingSurfaceElevated),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = NothingGrayLight)
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.titleMedium,
                        color = NothingWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ruleSummaryColor.copy(alpha = 0.14f),
                            border = BorderStroke(0.8.dp, ruleSummaryColor.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = rule.shortLabel(lang),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    color = ruleSummaryColor,
                                    fontWeight = FontWeight.Medium,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        if (capsuleProfile != AppCapsuleProfile.FOLLOW_GLOBAL) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = accent.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, accent.copy(alpha = 0.45f)),
                            ) {
                                Text(
                                    text = capsuleProfile.shortLabel(lang),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        color = accent,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        if (glyphPattern != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = NothingSurfaceElevated,
                                border = BorderStroke(0.8.dp, accent.copy(alpha = 0.45f)),
                            ) {
                                Text(
                                    text = glyphPattern.label(lang),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        color = accent,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
                val isVip = app.packageName in prefs.essentialPackages
                IconButton(
                    onClick = { onToggleEssentialPackage(app.packageName) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("app_vip_toggle_${app.packageName}"),
                ) {
                    Icon(
                        imageVector = if (isVip) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = if (isVip) strings.vipRemoveCd else strings.vipAddCd,
                        tint = if (isVip) accent else NothingGrayLight,
                    )
                }
                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("app_rule_expand_${app.packageName}"),
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) strings.collapseRuleCd else strings.expandRuleCd,
                        tint = NothingGrayLight,
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = if (reducedMotion) EnterTransition.None else fadeIn() + expandVertically(),
                exit = if (reducedMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = rule.description(lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = NothingGrayLight,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AppNotificationRule.entries.forEach { option ->
                            val selected = rule == option
                            val pillColor = when {
                                !selected -> NothingSurfaceElevated
                                option == AppNotificationRule.BLOCKED -> NothingRed
                                option == AppNotificationRule.SYSTEM_AND_ISLAND -> NothingEmerald
                                else -> accent
                            }
                            val textColor = when {
                                !selected -> NothingGrayLight
                                option == AppNotificationRule.SYSTEM_AND_ISLAND -> NothingObsidian
                                pillColor == NothingWhite -> NothingObsidian
                                else -> NothingWhite
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onSetAppRule(app.packageName, option) }
                                    .testTag("app_rule_${app.packageName}_${option.name.lowercase()}"),
                                shape = RoundedCornerShape(50),
                                color = pillColor,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (selected) pillColor else NothingBorder,
                                ),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 6.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = option.shortLabel(lang),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = textColor,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "${strings.capsuleProfileTitle}: ${capsuleProfile.label(lang)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                color = if (capsuleProfile != AppCapsuleProfile.FOLLOW_GLOBAL) accent else NothingGrayLight,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AppCapsuleProfile.entries.forEach { profile ->
                                val selected = capsuleProfile == profile
                                val chipBg = if (selected) accent.copy(alpha = 0.22f) else NothingSurfaceElevated
                                val chipText = if (selected) NothingWhite else NothingGrayLight
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onSetAppCapsuleProfile(app.packageName, profile) }
                                        .testTag("app_profile_${app.packageName}_${profile.name.lowercase()}"),
                                    shape = RoundedCornerShape(50),
                                    color = chipBg,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (selected) accent else NothingBorder,
                                    ),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .padding(horizontal = 6.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = profile.shortLabel(lang),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = chipText,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "${strings.glyphPatternTitle}: ${glyphPattern?.label(lang) ?: strings.glyphPatternAuto}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                color = if (glyphPattern != null) accent else NothingGrayLight,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val context = LocalContext.current
                        val view = LocalView.current
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val autoSelected = glyphPattern == null
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        GlyphSyncController.triggerPatternHapticPreview(context, view, null)
                                        onSetAppGlyphPattern(app.packageName, null)
                                    }
                                    .testTag("app_glyph_${app.packageName}_auto"),
                                shape = RoundedCornerShape(50),
                                color = if (autoSelected) accent.copy(alpha = 0.22f) else NothingSurfaceElevated,
                                border = BorderStroke(1.dp, if (autoSelected) accent else NothingBorder),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = strings.glyphPatternAuto,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = if (autoSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (autoSelected) NothingWhite else NothingGrayLight,
                                        ),
                                        maxLines = 1,
                                    )
                                }
                            }
                            GlyphPatternStyle.entries.forEach { style ->
                                val selected = glyphPattern == style
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            GlyphSyncController.triggerPatternHapticPreview(context, view, style)
                                            onSetAppGlyphPattern(app.packageName, style)
                                        }
                                        .testTag("app_glyph_${app.packageName}_${style.name.lowercase()}"),
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) accent.copy(alpha = 0.22f) else NothingSurfaceElevated,
                                    border = BorderStroke(1.dp, if (selected) accent else NothingBorder),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = style.label(lang),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) NothingWhite else NothingGrayLight,
                                            ),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
