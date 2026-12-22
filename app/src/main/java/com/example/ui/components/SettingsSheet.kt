package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CameraPreference
import com.example.data.model.QrSettings
import com.example.data.model.ThemeMode
import com.example.ui.theme.LocalSafetyColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: QrSettings,
    historyCount: Int,
    onUpdateSettings: ((QrSettings) -> QrSettings) -> Unit,
    onClearHistory: () -> Unit,
    onResetSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val safetyColors = LocalSafetyColors.current
    var cameraMenuExpanded by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 16.dp)
                .navigationBarsPadding()
        ) {
            // Header row: close icon left + centered title
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .testTag("settings_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.confirm_action_close),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Apariencia segmented selector
            Text(
                text = stringResource(R.string.settings_appearance),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            ThemeSegmentedControl(
                selected = settings.themeMode,
                onSelect = { mode -> onUpdateSettings { it.copy(themeMode = mode) } }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Cámara preferida dropdown
            Text(
                text = stringResource(R.string.settings_camera_label),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            ExposedDropdownMenuBox(
                expanded = cameraMenuExpanded,
                onExpandedChange = { cameraMenuExpanded = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                val cameraLabel = if (settings.cameraPreference == CameraPreference.BACK) {
                    stringResource(R.string.settings_camera_back)
                } else {
                    stringResource(R.string.settings_camera_front)
                }
                OutlinedTextField(
                    value = cameraLabel,
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = cameraMenuExpanded)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .testTag("settings_camera_dropdown")
                )

                ExposedDropdownMenu(
                    expanded = cameraMenuExpanded,
                    onDismissRequest = { cameraMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.settings_camera_back)) },
                        onClick = {
                            onUpdateSettings { it.copy(cameraPreference = CameraPreference.BACK) }
                            cameraMenuExpanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.settings_camera_front)) },
                        onClick = {
                            onUpdateSettings { it.copy(cameraPreference = CameraPreference.FRONT) }
                            cameraMenuExpanded = false
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Grouped toggle list matching screenshot aesthetic
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SettingsToggleRow(
                        title = stringResource(R.string.settings_auto_rotate),
                        checked = settings.autoRotate,
                        testTag = "switch_auto_rotate",
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(autoRotate = checked) }
                        }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.8f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsToggleRow(
                        title = stringResource(R.string.settings_sound),
                        checked = settings.soundEnabled,
                        testTag = "switch_sound",
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(soundEnabled = checked) }
                        }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.8f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsToggleRow(
                        title = stringResource(R.string.settings_vibration),
                        checked = settings.vibrationEnabled,
                        testTag = "switch_vibration",
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(vibrationEnabled = checked) }
                        }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.8f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsToggleRow(
                        title = stringResource(R.string.settings_security_warnings),
                        checked = settings.securityWarnings,
                        testTag = "switch_security",
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(securityWarnings = checked) }
                        }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.8f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsToggleRow(
                        title = stringResource(R.string.settings_save_history),
                        checked = settings.saveHistory,
                        testTag = "switch_save_history",
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(saveHistory = checked) }
                        }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.8f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsToggleRow(
                        title = stringResource(R.string.settings_auto_copy),
                        checked = settings.autoCopy,
                        testTag = "switch_auto_copy",
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(autoCopy = checked) }
                        }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.8f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsToggleRow(
                        title = stringResource(R.string.settings_continuous_scan),
                        checked = settings.continuousScan,
                        testTag = "switch_continuous_scan",
                        onCheckedChange = { checked ->
                            onUpdateSettings { it.copy(continuousScan = checked) }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Footer actions: Borrar historial · Restablecer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onClearHistory,
                    enabled = historyCount > 0,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("settings_clear_history_button")
                ) {
                    Text(
                        text = stringResource(R.string.settings_clear_history),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (historyCount > 0) {
                            safetyColors.dangerAccent
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        }
                    )
                }

                TextButton(
                    onClick = onResetSettings,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("settings_reset_button")
                ) {
                    Text(
                        text = stringResource(R.string.settings_reset),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeSegmentedControl(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit
) {
    val items = listOf(
        ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
        ThemeMode.DARK to stringResource(R.string.settings_theme_dark),
        ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system)
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items.forEach { (mode, label) ->
                val isSelected = selected == mode
                val containerColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                    label = "segment_bg"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(containerColor)
                        .clickable { onSelect(mode) }
                        .testTag("theme_option_${mode.name.lowercase()}")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = MaterialTheme.typography.bodyMedium.fontSize
                        ),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
