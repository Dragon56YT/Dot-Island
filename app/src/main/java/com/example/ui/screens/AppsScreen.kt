package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.system.InstalledAppInfo
import com.example.data.prefs.AppNotificationRule
import com.example.data.prefs.IslandPreferences
import com.example.ui.components.NothingOptionChips
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.LocalIslandAccent
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGray
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingRed
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingWhite

private enum class AppFilterTab(val label: String) {
    ALL("Todas"),
    ISLAND_ONLY("Solo Isla"),
    ACTIVE("Activas"),
    MUTED("Silenciadas"),
}

@Composable
fun AppsScreen(
    apps: List<InstalledAppInfo>,
    isLoading: Boolean,
    prefs: IslandPreferences,
    onSetAppRule: (String, AppNotificationRule) -> Unit,
    onClearCustomRules: () -> Unit,
    onBack: () -> Unit,
    contentPadding: PaddingValues,
) {
    BackHandler(onBack = onBack)

    val accent = LocalIslandAccent.current
    var query by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf(AppFilterTab.ALL) }

    val customRuleCount = remember(prefs.appNotificationRules, prefs.blockedNotificationPackages) {
        val explicitNonDefault = prefs.appNotificationRules.count { it.value != AppNotificationRule.FOLLOW_GLOBAL }
        val legacyBlockedOnly = prefs.blockedNotificationPackages.count { it !in prefs.appNotificationRules }
        explicitNonDefault + legacyBlockedOnly
    }

    val filtered = remember(apps, query, filterTab, prefs.appNotificationRules, prefs.blockedNotificationPackages) {
        apps.filter { app ->
            val matchesQuery = query.isBlank() ||
                app.appName.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            val rule = prefs.notificationRuleFor(app.packageName)
            val matchesTab = when (filterTab) {
                AppFilterTab.ALL -> true
                AppFilterTab.ISLAND_ONLY -> rule == AppNotificationRule.ISLAND_ONLY
                AppFilterTab.ACTIVE -> rule != AppNotificationRule.BLOCKED
                AppFilterTab.MUTED -> rule == AppNotificationRule.BLOCKED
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
                .widthIn(max = 640.dp)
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver", tint = NothingWhite)
                }
                Column {
                    Text(
                        text = "REGLAS POR APP",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = DotoFontFamily,
                            color = NothingWhite,
                        ),
                    )
                    Text(
                        text = "${filtered.size} de ${apps.size} aplicaciones • Solo Isla o Silencio por app",
                        style = MaterialTheme.typography.bodySmall,
                        color = NothingGrayLight,
                    )
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Buscar aplicación o paquete...", color = NothingGray) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NothingGrayLight) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpiar búsqueda", tint = NothingGrayLight)
                        }
                    }
                },
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = NothingBorder,
                    focusedContainerColor = NothingCharcoal,
                    unfocusedContainerColor = NothingCharcoal,
                    focusedTextColor = NothingWhite,
                    unfocusedTextColor = NothingWhite,
                ),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NothingOptionChips(
                    options = AppFilterTab.entries,
                    selected = filterTab,
                    labelOf = { it.label },
                    onSelect = { filterTab = it },
                    modifier = Modifier.weight(1f),
                )
                if (customRuleCount > 0) {
                    TextButton(onClick = onClearCustomRules) {
                        Text("Reset ($customRuleCount)", color = accent, maxLines = 1)
                    }
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accent)
                }
            } else if (filtered.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No se encontraron aplicaciones", color = NothingGrayLight)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val rule = prefs.notificationRuleFor(app.packageName)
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
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    if (app.icon != null) {
                                        Image(
                                            bitmap = app.icon.asImageBitmap(),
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.appName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = NothingWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = rule.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NothingGrayLight,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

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
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = option.shortLabel,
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
                            }
                        }
                    }
                }
            }
        }
    }
}
