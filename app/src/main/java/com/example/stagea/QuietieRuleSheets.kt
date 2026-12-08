package com.example.stagea

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalQuietieColors
import com.example.ui.theme.ceramicPuck

/**
 * APP-01 (p.6) — Add Apps Sheet (Suggested for you + Other installed apps + EX-01 link)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAppsSheet(
    existingIds: Set<String>,
    onOpenUsageRationale: () -> Unit,
    onAddSelected: (List<PreviewAppRule>) -> Unit,
    onDismiss: () -> Unit,
    discoveredApps: List<PreviewAppRule> = emptyList(),
) {
    val extra = LocalQuietieColors.current
    var query by remember { mutableStateOf("") }
    var pickedIds by remember { mutableStateOf(setOf<String>()) }
    val sourceApps = if (discoveredApps.isNotEmpty()) discoveredApps else QuietiePreviewFixtures.suggestedAddApps
    val candidates = sourceApps.filter {
        it.id !in existingIds && (query.isBlank() || it.name.contains(query, ignoreCase = true))
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            Text("Add apps", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search installed apps") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Suggested for you", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onOpenUsageRationale) {
                    Text("Improve suggestions ›", style = MaterialTheme.typography.labelMedium, color = extra.primaryButtonBg)
                }
            }
            if (candidates.isEmpty()) {
                Text(
                    text = "No matching apps left to add.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    candidates.forEach { app ->
                        val chosen = app.id in pickedIds
                        QuietieCard(
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            onClick = {
                                pickedIds = if (chosen) pickedIds - app.id else pickedIds + app.id
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column {
                                    Text(app.name, style = MaterialTheme.typography.bodyLarge)
                                    Text("Installed app", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                QuietieCheckbox(checked = chosen)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            QuietiePillButton(
                text = if (pickedIds.isEmpty()) "Done" else "Add selected · ${pickedIds.size}",
                onClick = {
                    if (pickedIds.isNotEmpty()) {
                        onAddSelected(candidates.filter { it.id in pickedIds })
                    }
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "app01_add_selected",
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * APP-02 (p.6) — App Detail Sheet with 4 Stacked Radio Cards + AU-01 / HP-01 / CF-02 links
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailSheet(
    app: PreviewAppRule,
    duplicateSoundApps: List<String>,
    strings: QuietieStrings,
    onUpdateBehavior: (AlertBehavior) -> Unit,
    onOpenSoundPicker: () -> Unit,
    onOpenHapticPicker: () -> Unit,
    onPreviewBlocked: () -> Unit,
    onTogglePin: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
    onOpenAndroidChannelSettings: (() -> Unit)? = null,
) {
    val extra = LocalQuietieColors.current
    val options = listOf(
        Triple(AlertBehavior.RING, strings.behaviorRing, "Sound, optional vibration"),
        Triple(AlertBehavior.VIBRATE, strings.behaviorVibrate, "No sound"),
        Triple(AlertBehavior.SILENT, strings.behaviorSilent, "Keep notification"),
        Triple(AlertBehavior.DEFAULT, strings.systemDefault, "Do not override"),
    )

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            Text(app.name, style = MaterialTheme.typography.titleLarge)
            Text("Alert behavior", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { (mode, title, desc) ->
                    val selected = app.behavior == mode
                    QuietieCard(
                        cornerRadius = 14.dp,
                        containerColor = if (selected) extra.checkboxFill else MaterialTheme.colorScheme.surface,
                        borderStroke = if (selected) BorderStroke(1.dp, extra.primaryButtonBg.copy(alpha = 0.5f)) else null,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                        onClick = { onUpdateBehavior(mode) },
                        modifier = Modifier.fillMaxWidth().testTag("app02_${mode.name.lowercase()}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                                Text(desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            QuietieCheckbox(checked = selected)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                QuietieCard(
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                    onClick = onOpenSoundPicker,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Notification sound", style = MaterialTheme.typography.bodyMedium)
                            Text("${app.soundName} ›", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (duplicateSoundApps.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Also used by ${duplicateSoundApps.joinToString(", ")}.",
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.primaryButtonBg,
                            )
                        }
                    }
                }
                QuietieCard(
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                    onClick = onOpenHapticPicker,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Vibration", style = MaterialTheme.typography.bodyMedium)
                        Text("${app.hapticName} ›", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (onOpenAndroidChannelSettings != null) {
                    QuietieCard(
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                        onClick = onOpenAndroidChannelSettings,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Android notification channels", style = MaterialTheme.typography.bodyMedium)
                            Text("System ›", style = MaterialTheme.typography.bodySmall, color = extra.primaryButtonBg)
                        }
                    }
                }
                QuietieCard(
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                    onClick = onTogglePin,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(if (app.pinned) "Unpin from top" else "Pin to top", style = MaterialTheme.typography.bodyMedium)
                        Text("›", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                QuietieCard(
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                    onClick = onPreviewBlocked,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Android rule restriction info", style = MaterialTheme.typography.bodyMedium)
                        Text("›", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                QuietieCard(
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                    onClick = {
                        onRemove()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Remove from ${strings.myApps}", style = MaterialTheme.typography.bodyMedium, color = extra.warningText)
                        Text("›", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "To avoid double sounds, adjust native channel sound in Android notification channels. Quietie never cancels or reposts notifications.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(14.dp))
            QuietiePillButton(text = strings.done, onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * PE-01 (p.7) — Add People Sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPeopleSheet(
    existingIds: Set<String>,
    onAddSelected: (List<PreviewPersonRule>) -> Unit,
    onDismiss: () -> Unit,
    onLaunchSystemContactPicker: (() -> Unit)? = null,
) {
    val extra = LocalQuietieColors.current
    var picked by remember { mutableStateOf(setOf<String>()) }
    val suggestions = QuietiePreviewFixtures.suggestedContacts.filter { it.id !in existingIds }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            Text("Add people", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "System contact picker requires zero upfront Contacts permission.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(14.dp))
            QuietiePillButton(
                text = "Open contacts",
                onClick = {
                    if (onLaunchSystemContactPicker != null) {
                        onLaunchSystemContactPicker()
                    } else {
                        val first = suggestions.firstOrNull()
                        if (first != null) onAddSelected(listOf(first))
                    }
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "pe01_open_contacts",
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text("Suggested favorites · if authorised", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            suggestions.forEach { person ->
                val chosen = person.id in picked
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .clickable {
                            picked = if (chosen) picked - person.id else picked + person.id
                        },
                ) {
                    Text(person.name, style = MaterialTheme.typography.bodyLarge)
                    if (chosen) Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = extra.primaryButtonBg)
                    else Text("+", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            }
            Spacer(modifier = Modifier.height(14.dp))
            QuietiePillButton(
                text = if (picked.isEmpty()) "Not now" else "Add selected · ${picked.size}",
                style = if (picked.isEmpty()) QuietieButtonStyle.OUTLINED else QuietieButtonStyle.SECONDARY,
                onClick = {
                    if (picked.isNotEmpty()) onAddSelected(suggestions.filter { it.id in picked })
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * PE-02 — Tactile Contact Detail Sheet matching video frames `00:04`–`00:06`:
 * - Translucent warm porcelain sheet with centered portrait avatar + green status badge
 * - Name + phone number subtitle
 * - `Allow Emergency Calls` & `Override Sound Settings` sage green switches
 * - Interactive tactile `Priority Level` slider (`High` -> `Max`) updating the contact row live
 * - Collapsible `More alert options` section preserving full ringtone/channel/conflict/remove controls
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactDetailSheet(
    person: PreviewPersonRule,
    strings: QuietieStrings,
    onToggleVip: () -> Unit,
    onUpdateBehavior: (AlertBehavior) -> Unit,
    onOpenRingtonePicker: () -> Unit,
    onOpenPersonalChannels: () -> Unit,
    onPreviewConflict: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
    onToggleOverrideSound: () -> Unit = {},
    onUpdatePriorityLevel: (Float) -> Unit = {},
    onPriorityTick: () -> Unit = {},
    callScreeningRoleHeld: Boolean = true,
    onRequestCallScreeningRole: () -> Unit = {},
) {
    val extra = LocalQuietieColors.current
    var sliderValue by remember(person.id, person.priorityLevel) {
        mutableFloatStateOf(person.priorityLevel)
    }
    var lastDetent by remember(person.id) {
        mutableIntStateOf((person.priorityLevel * 4f).toInt())
    }
    var showMoreOptions by remember { mutableStateOf(false) }

    val sageSwitchColors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = extra.primaryButtonBg,
        checkedBorderColor = Color.Transparent,
        uncheckedThumbColor = Color.White,
        uncheckedTrackColor = extra.trackBg,
        uncheckedBorderColor = Color.Transparent,
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        scrimColor = Color.Black.copy(alpha = 0.24f),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 4.dp),
        ) {
            // Header row: centered portrait avatar + top-right 1-tap Remove icon button
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.align(Alignment.Center)) {
                    ContactAvatar(
                        person = person,
                        size = 72.dp,
                        showStatusDot = person.hasActiveIndicator || person.isVip,
                    )
                }
                IconButton(
                    onClick = {
                        onRemove()
                        onDismiss()
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("contact_quick_remove_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "${strings.removeAction} ${person.name}",
                        tint = extra.warningText,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = person.name,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (person.phoneNumber.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = person.phoneNumber,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            Spacer(modifier = Modifier.height(8.dp))

            // Row 1: Allow Emergency Calls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
                    .clickable(onClick = onToggleVip)
                    .testTag("contact_allow_emergency_calls"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Call,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f),
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = strings.allowEmergencyCalls,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Switch(
                    checked = person.isVip,
                    onCheckedChange = { onToggleVip() },
                    colors = sageSwitchColors,
                )
            }

            // Row 2: Override Sound Settings
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
                    .clickable(onClick = onToggleOverrideSound)
                    .testTag("contact_override_sound_settings"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f),
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = strings.overrideSoundSettings,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Switch(
                    checked = person.overrideSoundSettings,
                    onCheckedChange = { onToggleOverrideSound() },
                    colors = sageSwitchColors,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Row 3: Priority Level (High -> Max) tactile porcelain slider
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp),
            ) {
                Text(
                    text = strings.priorityLevel,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                        contentDescription = strings.priorityLevel,
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Slider(
                        value = sliderValue,
                        onValueChange = { next ->
                            sliderValue = next
                            val detent = (next * 4f).toInt()
                            if (detent != lastDetent) {
                                lastDetent = detent
                                onPriorityTick()
                            }
                            onUpdatePriorityLevel(next)
                        },
                        valueRange = 0f..1f,
                        thumb = {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .ceramicPuck(cornerRadius = null),
                            )
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = extra.primaryButtonBg,
                            inactiveTrackColor = extra.trackBg,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("contact_priority_slider"),
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 34.dp, end = 4.dp),
                ) {
                    Text(
                        text = "High",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (sliderValue < 0.72f) FontWeight.Medium else FontWeight.Normal,
                        ),
                        color = if (sliderValue < 0.72f) {
                            MaterialTheme.colorScheme.onBackground
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    Text(
                        text = "Max",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (sliderValue >= 0.72f) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = if (sliderValue >= 0.72f) {
                            extra.primaryButtonBg
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            // If Vibrate or Silent is set and Call Screening role isn't granted yet, offer 1-tap enable
            if (!callScreeningRoleHeld &&
                (person.behavior == AlertBehavior.VIBRATE || person.behavior == AlertBehavior.SILENT)
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    onClick = onRequestCallScreeningRole,
                    shape = RoundedCornerShape(14.dp),
                    color = extra.warningBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_enable_call_screening_pill"),
                ) {
                    Text(
                        text = strings.enableCallerControlHint,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = extra.warningText,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }

            // Discreet collapsible secondary options to keep the sheet clean like the video
            TextButton(
                onClick = { showMoreOptions = !showMoreOptions },
                modifier = Modifier.testTag("contact_more_options_toggle"),
            ) {
                Text(
                    text = if (showMoreOptions) strings.hideAlertOptions else strings.moreAlertOptions,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AnimatedVisibility(visible = showMoreOptions) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp),
                    ) {
                        Text(
                            text = "Quiet · Phone calls",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        InlineAlertSegmentedControl(
                            itemName = person.name,
                            current = person.behavior,
                            muted = false,
                            onSelect = onUpdateBehavior,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    RuleSheetRow("Ringtone", "${person.ringtoneName} ›", onClick = onOpenRingtonePicker)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    RuleSheetRow("Personal alert settings", "Boundaries ›", onClick = onOpenPersonalChannels)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    RuleSheetRow("Preview conflict", "›", onClick = onPreviewConflict)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    RuleSheetRow("${strings.removeAction} · ${person.name}", "›") {
                        onRemove()
                        onDismiss()
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

/**
 * PE-03 (p.7) — Personal Alert Settings Capability Boundaries (Strictly Read-Only for Unverified Channels)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalAlertChannelsSheet(
    personName: String,
    onDismiss: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Text("Personal alert settings · $personName", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(12.dp), color = extra.warningBg, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Quietie never exposes interactive toggles for unverified channels.",
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.warningText,
                    modifier = Modifier.padding(12.dp),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            RuleSheetRow("Phone calls · Ordinary cellular calls", "Ring · Supported") {}
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            RuleSheetRow("Text messages (SMS)", "Unavailable · Not verified") {}
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            RuleSheetRow("WhatsApp (per-person)", "Unavailable · Not verified") {}
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            RuleSheetRow("WeChat (per-person)", "Unavailable · Not verified") {}
            Spacer(modifier = Modifier.height(16.dp))
            QuietiePillButton(text = "Done", style = QuietieButtonStyle.SECONDARY, onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * RL-01 (p.8) — Other Apps & Callers Default Policy
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtherRulesSheet(
    otherApps: OtherRulePolicy,
    otherCallers: OtherRulePolicy,
    onSave: (OtherRulePolicy, OtherRulePolicy) -> Unit,
    onDismiss: () -> Unit,
) {
    var appsChoice by remember { mutableStateOf(otherApps) }
    var callersChoice by remember { mutableStateOf(otherCallers) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Text("Other apps & callers", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(14.dp))
            PolicyChoiceSection("Other apps", appsChoice) { appsChoice = it }
            Spacer(modifier = Modifier.height(14.dp))
            PolicyChoiceSection("Other callers", callersChoice) { callersChoice = it }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Actual behaviour depends on Android support. Review before applying.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            QuietiePillButton(
                text = "Save",
                onClick = {
                    onSave(appsChoice, callersChoice)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "rl01_save",
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PolicyChoiceSection(
    title: String,
    current: OtherRulePolicy,
    onSelect: (OtherRulePolicy) -> Unit,
) {
    val extra = LocalQuietieColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                OtherRulePolicy.SYSTEM_DEFAULT to "System default",
                OtherRulePolicy.SILENT to "Silent",
            ).forEach { (policy, label) ->
                val selected = current == policy
                Surface(
                    onClick = { onSelect(policy) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) extra.pillButtonBg else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (selected) extra.primaryButtonBg else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

/**
 * CF-01 (p.8) & BS-01 (p.20) — Conflict Resolution Sheet with 2 Stacked Rule Cards
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResolveConflictSheet(
    appName: String,
    personName: String,
    strings: QuietieStrings,
    onResolve: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Text("Two rules overlap.", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(10.dp))
            QuietieCard(contentPadding = PaddingValues(12.dp), modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("$appName · App rule", style = MaterialTheme.typography.bodyMedium)
                    Text("Silent", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            QuietieCard(contentPadding = PaddingValues(12.dp), modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("$personName · Personal rule", style = MaterialTheme.typography.bodyMedium)
                    Text("Ring", style = MaterialTheme.typography.labelMedium, color = LocalQuietieColors.current.primaryButtonBg)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text("Let $personName through?", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(14.dp))
            QuietiePillButton(
                text = "Allow $personName",
                onClick = onResolve,
                modifier = Modifier.fillMaxWidth(),
                testTag = "conflict_allow_person",
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(
                text = "Keep $appName silent",
                style = QuietieButtonStyle.SECONDARY,
                onClick = onResolve,
                modifier = Modifier.fillMaxWidth(),
                testTag = "conflict_keep_silent",
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Applies to this profile only. Sender-level filtering requires Notification access.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(strings.cancel, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

/**
 * CF-02 (p.8) — Cannot Apply Rule / Android Restriction Sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RuleRestrictedSheet(
    ruleTitle: String,
    onReviewSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = extra.warningText, modifier = Modifier.size(30.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text("Cannot apply this rule", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Android currently restricts $ruleTitle. Quietie cannot guarantee it will ring.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            RuleSheetRow("Notification access", "Open ›", onClick = onReviewSettings)
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            RuleSheetRow("System DND", "Open ›", onClick = onReviewSettings)
            Spacer(modifier = Modifier.height(16.dp))
            QuietiePillButton(text = "Review Android settings", onClick = onReviewSettings, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(text = "Keep previous rule", style = QuietieButtonStyle.OUTLINED, onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * BS-02 (p.20) — One-Time Contextual Sound Guidance ("Make it recognisable.")
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundGuidanceSheet(
    targetName: String,
    onChooseSound: () -> Unit,
    onKeepSystemSound: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onKeepSystemSound, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = LocalQuietieColors.current.primaryButtonBg, modifier = Modifier.size(30.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text("Make it recognisable.", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Give $targetName a calm, distinct tone so you know who is reaching you without looking.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(18.dp))
            QuietiePillButton(text = "Choose a sound", onClick = onChooseSound, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(text = "Keep system sound", style = QuietieButtonStyle.OUTLINED, onClick = onKeepSystemSound, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * BS-03 (p.20 Compact) & QQ-01 (p.10 Full 5-Option Duration List)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickQuietSheet(
    initialExpanded: Boolean,
    onStart: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    var expanded by remember { mutableStateOf(initialExpanded) }
    var selected by remember { mutableStateOf("30 minutes") }
    val durations = if (expanded) {
        listOf("15 minutes", "30 minutes", "1 hour", "2 hours", "Until turned off")
    } else {
        listOf("30 minutes", "1 hour")
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Text("Quick Quiet", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                durations.forEach { d ->
                    val active = selected == d
                    QuietieCard(
                        cornerRadius = 14.dp,
                        containerColor = if (active) extra.checkboxFill else MaterialTheme.colorScheme.surface,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        onClick = { selected = d },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(d, style = MaterialTheme.typography.bodyLarge)
                            QuietieCheckbox(checked = active)
                        }
                    }
                }
            }
            if (!expanded) {
                TextButton(onClick = { expanded = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("More durations", color = extra.primaryButtonBg)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            QuietiePillButton(
                text = "Start quiet",
                onClick = { onStart(selected) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "quick_quiet_start",
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun RuleSheetRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable(onClick = onClick),
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.width(8.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
