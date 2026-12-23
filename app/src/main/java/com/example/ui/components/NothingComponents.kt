package com.example.ui.components

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.system.NothingDevicePreset
import com.example.data.prefs.IslandPreferences
import com.example.domain.model.IslandStage
import com.example.domain.model.IslandState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.island.DotIslandCapsule
import com.example.ui.island.DotIslandMotion
import com.example.ui.island.DotMatrixEqualizer
import com.example.ui.island.DotMatrixLedPulse
import com.example.ui.island.IslandActionCallbacks
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalIslandAccent
import com.example.ui.theme.NothingBorder
import com.example.ui.theme.NothingCharcoal
import com.example.ui.theme.NothingEmerald
import com.example.ui.theme.NothingGrayLight
import com.example.ui.theme.NothingObsidian
import com.example.ui.theme.NothingPitchBlack
import com.example.ui.theme.NothingSurfaceElevated
import com.example.ui.theme.NothingSurfaceHigh
import com.example.ui.theme.NothingWhite
import java.util.Date
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

enum class IslandPreviewBezelMode {
    LIVE_CAPSULE,
    CALIBRATOR_DRAG,
    MOTION_PHYSICS,
}

@Composable
fun NothingSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
) {
    val accent = LocalIslandAccent.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    color = NothingGrayLight,
                    letterSpacing = 1.4.sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailing != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = NothingCharcoal,
                border = BorderStroke(0.8.dp, NothingBorder),
            ) {
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        color = NothingGrayLight,
                    ),
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
fun NothingCard(
    modifier: Modifier = Modifier,
    containerColor: Color = NothingCharcoal,
    borderColor: Color = NothingBorder,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
    }
}

@Composable
fun NothingSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
) {
    val accent = LocalIslandAccent.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(color = NothingWhite),
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(color = NothingGrayLight),
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (checked && accent == NothingWhite) NothingObsidian else NothingWhite,
                checkedTrackColor = accent,
                uncheckedThumbColor = NothingGrayLight,
                uncheckedTrackColor = NothingSurfaceElevated,
                uncheckedBorderColor = NothingBorder,
            ),
        )
    }
}

@Composable
fun NothingSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    sliderTestTag: String? = null,
) {
    val accent = LocalIslandAccent.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(color = NothingWhite),
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = NothingSurfaceElevated,
                border = BorderStroke(1.dp, NothingBorder),
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        color = accent,
                    ),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = if (sliderTestTag != null) Modifier.testTag(sliderTestTag) else Modifier,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = NothingWhite,
                activeTrackColor = accent,
                inactiveTrackColor = NothingSurfaceElevated,
            ),
        )
    }
}

@Composable
fun <T> NothingOptionChips(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalIslandAccent.current
    val reducedMotion = DotIslandMotion.rememberReducedMotion()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val bg by animateColorAsState(
                targetValue = if (isSelected) accent else NothingSurfaceElevated,
                animationSpec = if (reducedMotion) snap() else spring(),
                label = "chip_bg",
            )
            val textColor = if (isSelected && accent == NothingWhite) NothingObsidian else NothingWhite
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelect(option) },
                shape = RoundedCornerShape(50),
                color = bg,
                border = BorderStroke(1.dp, if (isSelected) accent else NothingBorder),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = labelOf(option),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = textColor,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
fun <T> UnifiedSearchFilterBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    clearCd: String,
    matchesCountText: String,
    modifier: Modifier = Modifier,
    searchTestTag: String = "unified_search_input",
    matchesCountTestTag: String = "unified_search_matches_count",
    filters: List<Pair<T, String>> = emptyList(),
    selectedFilter: T? = null,
    onSelectFilter: ((T) -> Unit)? = null,
    chipTagOf: ((T) -> String)? = null,
) {
    val accent = LocalIslandAccent.current
    val focusManager = LocalFocusManager.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .testTag(searchTestTag),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                placeholder = {
                    Text(
                        text = placeholder,
                        color = NothingGrayLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NothingGrayLight) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = clearCd, tint = NothingGrayLight)
                        }
                    }
                } else {
                    null
                },
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = NothingBorder,
                    focusedContainerColor = NothingCharcoal,
                    unfocusedContainerColor = NothingCharcoal,
                    focusedTextColor = NothingWhite,
                    unfocusedTextColor = NothingWhite,
                    cursorColor = accent,
                ),
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = NothingSurfaceElevated,
                border = BorderStroke(0.8.dp, NothingBorder),
                modifier = Modifier
                    .semantics(mergeDescendants = true) {}
                    .testTag(matchesCountTestTag),
            ) {
                Text(
                    text = matchesCountText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = accent,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        if (filters.isNotEmpty() && onSelectFilter != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                filters.forEach { (option, label) ->
                    val selected = option == selectedFilter
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectFilter(option) }
                            .then(
                                chipTagOf?.invoke(option)?.let { Modifier.testTag(it) } ?: Modifier,
                            ),
                        shape = RoundedCornerShape(50),
                        color = if (selected) accent else NothingSurfaceElevated,
                        border = BorderStroke(1.dp, if (selected) accent else NothingBorder),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (selected && accent == NothingWhite) NothingObsidian else NothingWhite,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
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

@Composable
private fun rememberLiveFormattedClock(): String {
    val context = LocalContext.current
    val formatter = remember(context) { DateFormat.getTimeFormat(context) }
    var timeText by remember(formatter) { mutableStateOf(formatter.format(Date())) }
    LaunchedEffect(formatter) {
        while (true) {
            timeText = formatter.format(Date())
            delay(30_000L)
        }
    }
    return timeText
}

@Composable
private fun PreviewScopedCallbacks(
    delegate: IslandActionCallbacks,
    currentStage: IslandStage,
    onSelectStage: (IslandStage) -> Unit,
): IslandActionCallbacks = remember(delegate, currentStage, onSelectStage) {
    object : IslandActionCallbacks by delegate {
        override fun onTap() {
            val next = when (currentStage) {
                IslandStage.COMPACT -> IslandStage.INTERACTIVE_EXPANDED
                IslandStage.AUTO_EXPANDED -> IslandStage.INTERACTIVE_EXPANDED
                IslandStage.INTERACTIVE_EXPANDED -> IslandStage.FULL_PANEL
                IslandStage.FULL_PANEL -> IslandStage.COMPACT
            }
            onSelectStage(next)
        }

        override fun onLongPress() {
            onSelectStage(
                if (currentStage == IslandStage.FULL_PANEL) IslandStage.COMPACT else IslandStage.FULL_PANEL,
            )
        }

        override fun onCollapse() {
            onSelectStage(IslandStage.COMPACT)
        }

        override fun onExpandNextStage() {
            val next = when (currentStage) {
                IslandStage.COMPACT -> IslandStage.AUTO_EXPANDED
                IslandStage.AUTO_EXPANDED -> IslandStage.INTERACTIVE_EXPANDED
                IslandStage.INTERACTIVE_EXPANDED, IslandStage.FULL_PANEL -> IslandStage.FULL_PANEL
            }
            onSelectStage(next)
        }
    }
}

private object NoOpPreviewCallbacks : IslandActionCallbacks {
    override fun onTap() = Unit
    override fun onLongPress() = Unit
    override fun onCollapse() = Unit
    override fun onSelectEvent(eventId: String) = Unit
    override fun onCycleNextEvent() = Unit
    override fun onCyclePreviousEvent() = Unit
    override fun onExpandNextStage() = Unit
    override fun onMuteNotificationApp(packageName: String) = Unit
    override fun onDismissEvent(eventId: String) = Unit
    override fun onOpenEventApp(event: com.example.domain.model.IslandEvent) = Unit
    override fun onMediaPlayPause() = Unit
    override fun onMediaNext() = Unit
    override fun onMediaPrevious() = Unit
    override fun onMediaSeekFraction(fraction: Float) = Unit
    override fun onTriggerNotificationAction(
        eventId: String,
        action: com.example.domain.model.NotificationActionItem,
    ) = Unit
    override fun onClearRecentNotifications() = Unit
    override fun onToggleFlashlight() = Unit
    override fun onCallAnswer(event: com.example.domain.model.IslandEvent.CallEvent) = Unit
    override fun onCallEnd(event: com.example.domain.model.IslandEvent.CallEvent) = Unit
    override fun onTimerToggle(event: com.example.domain.model.IslandEvent.TimerEvent) = Unit
    override fun onTimerStop(event: com.example.domain.model.IslandEvent.TimerEvent) = Unit
    override fun onTimerAddMinute(event: com.example.domain.model.IslandEvent.TimerEvent) = Unit
    override fun onStartQuickTimer(seconds: Long, label: String) = Unit
    override fun onToggleRecording() = Unit
    override fun onStopRecording() = Unit
    override fun onOpenAppSettings() = Unit
}

@Composable
fun UnifiedIslandPreviewBezel(
    mode: IslandPreviewBezelMode,
    prefs: IslandPreferences,
    modifier: Modifier = Modifier,
    state: IslandState = IslandState(),
    callbacks: IslandActionCallbacks = NoOpPreviewCallbacks,
    previewStage: IslandStage = state.stage,
    onSelectStage: (IslandStage) -> Unit = {},
    visualizerBandsFlow: StateFlow<List<Float>>? = null,
    dragX: Float = prefs.horizontalOffsetDp,
    dragY: Float = prefs.verticalOffsetDp,
    onDragOffset: (Float, Float) -> Unit = { _, _ -> },
    onDragCommit: (Float, Float) -> Unit = { _, _ -> },
    onDragCancelReset: () -> Unit = {},
    dragHandleText: String = "",
    unitDp: String = "dp",
    physicsLabel: String = "",
    highlightActive: Boolean = false,
    highlightBadgeText: String? = null,
) {
    val accent = LocalIslandAccent.current
    val appStrings = LocalAppStrings.current
    val homeStrings = appStrings.home
    val reducedMotion = DotIslandMotion.rememberReducedMotion()
    val density = LocalDensity.current
    val liveClockText = rememberLiveFormattedClock()
    val activeModelBadge = remember(prefs.deviceProfileId) {
        (NothingDevicePreset.fromId(prefs.deviceProfileId)
            ?: NothingDevicePreset.detectHardwareModel())
            .displayName
            .removePrefix("Nothing ")
            .uppercase()
    }
    val previewState = remember(state, previewStage) {
        if (state.stage == previewStage) state else state.copy(stage = previewStage)
    }
    val previewCallbacks = PreviewScopedCallbacks(
        delegate = callbacks,
        currentStage = previewStage,
        onSelectStage = onSelectStage,
    )
    val isExpandedBelowCamera = previewStage != IslandStage.COMPACT && prefs.expandBelowCamera
    val dpSpec = remember(prefs.animationProfile, prefs.animationSpeed, prefs.animationIntensity, reducedMotion) {
        DotIslandMotion.dpSpring(prefs, reducedMotion)
    }
    val cameraDropPadding by animateDpAsState(
        targetValue = if (isExpandedBelowCamera) 30.dp else 0.dp,
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.8f, stiffness = 420f),
        label = "preview_camera_drop",
    )
    val previewBorderColor by animateColorAsState(
        targetValue = when {
            highlightActive -> accent.copy(alpha = 0.92f)
            mode == IslandPreviewBezelMode.CALIBRATOR_DRAG -> accent.copy(alpha = 0.55f)
            else -> NothingBorder
        },
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 180),
        label = "preview_highlight_border_color",
    )
    val previewBorderWidth by animateDpAsState(
        targetValue = when {
            highlightActive -> 2.dp
            mode == IslandPreviewBezelMode.CALIBRATOR_DRAG -> 1.dp
            else -> 1.2.dp
        },
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 180),
        label = "preview_highlight_border_width",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("unified_preview_bezel"),
        shape = RoundedCornerShape(28.dp),
        color = NothingPitchBlack,
        border = BorderStroke(
            width = previewBorderWidth,
            color = previewBorderColor,
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(NothingObsidian, NothingPitchBlack),
                        ),
                    ),
            ) {
                if (mode == IslandPreviewBezelMode.CALIBRATOR_DRAG) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val centerX = size.width / 2f
                        val punchY = 58.dp.toPx()
                        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        drawLine(
                            color = NothingWhite.copy(alpha = 0.16f),
                            start = Offset(centerX, 0f),
                            end = Offset(centerX, size.height),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dash,
                        )
                        drawLine(
                            color = NothingWhite.copy(alpha = 0.16f),
                            start = Offset(0f, punchY),
                            end = Offset(size.width, punchY),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dash,
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = 12.dp,
                            bottom = if (mode == IslandPreviewBezelMode.CALIBRATOR_DRAG) 44.dp else 18.dp,
                            start = 12.dp,
                            end = 12.dp,
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val headerLeftLabel = when (mode) {
                            IslandPreviewBezelMode.LIVE_CAPSULE ->
                                if (isExpandedBelowCamera) homeStrings.previewBelowCameraActive else homeStrings.previewLiveBadge
                            IslandPreviewBezelMode.CALIBRATOR_DRAG -> appStrings.calibrator.badge.uppercase()
                            IslandPreviewBezelMode.MOTION_PHYSICS ->
                                physicsLabel.ifBlank { prefs.animationProfile.label(appStrings.language).uppercase() }
                        }
                        Text(
                            text = headerLeftLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = when {
                                    mode == IslandPreviewBezelMode.LIVE_CAPSULE && isExpandedBelowCamera -> NothingEmerald
                                    mode == IslandPreviewBezelMode.MOTION_PHYSICS -> accent
                                    else -> NothingGrayLight
                                },
                                fontSize = 9.sp,
                            ),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            DotMatrixLedPulse(
                                color = accent,
                                isPulsing = true,
                                showHalo = false,
                                modifier = Modifier.size(10.dp),
                            )
                            Text(
                                text = activeModelBadge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = DotoFontFamily,
                                    color = NothingGrayLight,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = liveClockText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = NothingGrayLight.copy(alpha = 0.72f),
                                ),
                            )
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(NothingPitchBlack)
                                    .border(
                                        width = 1.dp,
                                        color = if (mode == IslandPreviewBezelMode.CALIBRATOR_DRAG) {
                                            accent.copy(alpha = 0.8f)
                                        } else {
                                            NothingWhite.copy(alpha = 0.16f)
                                        },
                                        shape = CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(NothingSurfaceHigh),
                                )
                            }
                            Text(
                                text = "5G ${previewState.batteryLevel}%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = NothingGrayLight.copy(alpha = 0.72f),
                                ),
                            )
                        }

                        when (mode) {
                            IslandPreviewBezelMode.LIVE_CAPSULE -> {
                                val capsuleRingColor by animateColorAsState(
                                    targetValue = if (highlightActive) accent.copy(alpha = 0.72f) else Color.Transparent,
                                    animationSpec = if (reducedMotion) snap() else tween(durationMillis = 180),
                                    label = "preview_capsule_ring_color",
                                )
                                BoxWithConstraints(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            top = cameraDropPadding + (prefs.verticalOffsetDp.coerceAtLeast(0f) * 0.35f).dp,
                                            start = (prefs.horizontalOffsetDp.coerceAtLeast(0f) * 0.35f).dp,
                                            end = ((-prefs.horizontalOffsetDp).coerceAtLeast(0f) * 0.35f).dp,
                                        ),
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .border(
                                                width = if (highlightActive) 1.5.dp else 0.dp,
                                                color = capsuleRingColor,
                                                shape = RoundedCornerShape((prefs.cornerRadiusDp + 6f).dp),
                                            )
                                            .padding(if (highlightActive) 3.dp else 0.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        DotIslandCapsule(
                                            state = previewState,
                                            prefs = prefs,
                                            callbacks = previewCallbacks,
                                            showCameraCutoutHole = prefs.showCameraCutoutHole,
                                            maxAvailableWidthDp = this@BoxWithConstraints.maxWidth.value.coerceAtLeast(220f),
                                            maxAvailableHeightDp = 390f,
                                            visualizerBandsFlow = visualizerBandsFlow,
                                        )
                                    }
                                }
                            }

                            IslandPreviewBezelMode.CALIBRATOR_DRAG -> {
                                val currentDragX by androidx.compose.runtime.rememberUpdatedState(dragX)
                                val currentDragY by androidx.compose.runtime.rememberUpdatedState(dragY)
                                val currentOnDragOffset by androidx.compose.runtime.rememberUpdatedState(onDragOffset)
                                val currentOnDragCommit by androidx.compose.runtime.rememberUpdatedState(onDragCommit)
                                val currentOnDragCancelReset by androidx.compose.runtime.rememberUpdatedState(onDragCancelReset)
                                Surface(
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .offset {
                                            with(density) {
                                                IntOffset(dragX.dp.roundToPx(), dragY.dp.roundToPx())
                                            }
                                        }
                                        .width(prefs.compactWidthDp.dp)
                                        .height(prefs.compactHeightDp.dp)
                                        .pointerInput(Unit) {
                                            var pendingX = 0f
                                            var pendingY = 0f
                                            detectDragGestures(
                                                onDragStart = {
                                                    pendingX = currentDragX
                                                    pendingY = currentDragY
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    val dxDp = dragAmount.x / density.density
                                                    val dyDp = dragAmount.y / density.density
                                                    pendingX = (pendingX + dxDp).coerceIn(-60f, 60f)
                                                    pendingY = (pendingY + dyDp).coerceIn(-30f, 32f)
                                                    currentOnDragOffset(dxDp, dyDp)
                                                },
                                                onDragEnd = {
                                                    currentOnDragCommit(pendingX, pendingY)
                                                },
                                                onDragCancel = {
                                                    currentOnDragCancelReset()
                                                },
                                            )
                                        }
                                        .testTag("calibrator_draggable_pill"),
                                    shape = RoundedCornerShape((prefs.compactHeightDp / 2f).dp),
                                    color = NothingCharcoal.copy(alpha = 0.96f),
                                    border = BorderStroke(1.2.dp, accent),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        DotMatrixLedPulse(
                                            color = accent,
                                            isPulsing = true,
                                            showHalo = false,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = dragHandleText.ifBlank { appStrings.calibrator.dragHandleText },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 9.sp,
                                                color = NothingWhite,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }

                            IslandPreviewBezelMode.MOTION_PHYSICS -> {
                                val demoWidth by animateDpAsState(
                                    targetValue = when (previewStage) {
                                        IslandStage.COMPACT -> 156.dp
                                        IslandStage.AUTO_EXPANDED -> 270.dp
                                        IslandStage.INTERACTIVE_EXPANDED -> 320.dp
                                        IslandStage.FULL_PANEL -> 332.dp
                                    },
                                    animationSpec = dpSpec,
                                    label = "physics_demo_w",
                                )
                                val demoHeight by animateDpAsState(
                                    targetValue = when (previewStage) {
                                        IslandStage.COMPACT -> 34.dp
                                        IslandStage.AUTO_EXPANDED -> 64.dp
                                        IslandStage.INTERACTIVE_EXPANDED -> 108.dp
                                        IslandStage.FULL_PANEL -> 136.dp
                                    },
                                    animationSpec = dpSpec,
                                    label = "physics_demo_h",
                                )
                                val demoRadius by animateDpAsState(
                                    targetValue = when (previewStage) {
                                        IslandStage.COMPACT -> 24.dp
                                        IslandStage.AUTO_EXPANDED -> 28.dp
                                        else -> 32.dp
                                    },
                                    animationSpec = dpSpec,
                                    label = "physics_demo_r",
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp),
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .padding(top = cameraDropPadding)
                                            .widthIn(max = 332.dp)
                                            .width(demoWidth)
                                            .height(demoHeight)
                                            .clip(RoundedCornerShape(demoRadius))
                                            .clickable {
                                                val stages = IslandStage.entries
                                                onSelectStage(stages[(previewStage.ordinal + 1) % stages.size])
                                            },
                                        shape = RoundedCornerShape(demoRadius),
                                        color = NothingCharcoal,
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(accent),
                                            )
                                            if (previewStage != IslandStage.COMPACT) {
                                                Text(
                                                    text = "${previewStage.name.replace("_", " ")} • ${prefs.animationProfile.label(appStrings.language).uppercase()}",
                                                    style = MaterialTheme.typography.labelMedium.copy(color = NothingWhite),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(horizontal = 8.dp),
                                                )
                                            }
                                            DotMatrixEqualizer(
                                                isPlaying = prefs.enableMicroInteractions,
                                                accentColor = accent,
                                                modifier = Modifier.size(width = 24.dp, height = 16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (mode == IslandPreviewBezelMode.CALIBRATOR_DRAG) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(NothingSurfaceElevated.copy(alpha = 0.72f))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "X: ${if (dragX >= 0) "+" else ""}${dragX.roundToInt()}$unitDp  Y: ${if (dragY >= 0) "+" else ""}${dragY.roundToInt()}$unitDp",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = accent,
                            ),
                        )
                        Text(
                            text = "${prefs.compactWidthDp.roundToInt()}×${prefs.compactHeightDp.roundToInt()} • R${prefs.cornerRadiusDp.roundToInt()}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                color = NothingWhite,
                            ),
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = highlightActive && !highlightBadgeText.isNullOrBlank(),
                    enter = if (reducedMotion) EnterTransition.None else fadeIn(tween(150)),
                    exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(220)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp),
                ) {
                    Surface(
                        modifier = Modifier.testTag("appearance_preview_highlight_badge"),
                        shape = RoundedCornerShape(50),
                        color = NothingCharcoal.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.85f)),
                    ) {
                        Text(
                            text = highlightBadgeText.orEmpty(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            if (mode != IslandPreviewBezelMode.CALIBRATOR_DRAG) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(BorderStroke(0.8.dp, NothingBorder))
                        .background(NothingCharcoal)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val stages = listOf(
                        IslandStage.COMPACT to homeStrings.stageCompact,
                        IslandStage.AUTO_EXPANDED to homeStrings.stageAuto,
                        IslandStage.INTERACTIVE_EXPANDED to homeStrings.stageControls,
                        IslandStage.FULL_PANEL to homeStrings.stagePanel,
                    )
                    stages.forEach { (stage, label) ->
                        val selected = previewStage == stage
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { onSelectStage(stage) }
                                .testTag("preview_stage_${stage.name.lowercase()}"),
                            shape = RoundedCornerShape(50),
                            color = if (selected) accent else NothingSurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) accent else NothingBorder),
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (selected && accent == NothingWhite) NothingObsidian else NothingWhite,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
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

@Composable
fun LiveIslandPhoneBezelPreview(
    state: IslandState,
    prefs: IslandPreferences,
    callbacks: IslandActionCallbacks,
    onSelectStage: (IslandStage) -> Unit,
    modifier: Modifier = Modifier,
    previewStage: IslandStage = state.stage,
    visualizerBandsFlow: StateFlow<List<Float>>? = null,
    highlightActive: Boolean = false,
    highlightBadgeText: String? = null,
) {
    UnifiedIslandPreviewBezel(
        mode = IslandPreviewBezelMode.LIVE_CAPSULE,
        prefs = prefs,
        modifier = modifier,
        state = state,
        callbacks = callbacks,
        previewStage = previewStage,
        onSelectStage = onSelectStage,
        visualizerBandsFlow = visualizerBandsFlow,
        highlightActive = highlightActive,
        highlightBadgeText = highlightBadgeText,
    )
}

