package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ParsedQrResult
import com.example.data.model.QrKind
import com.example.data.model.SafetyLevel
import com.example.data.model.SafetySourceResult
import com.example.data.model.ScanSource
import com.example.data.model.SourceCheckStatus
import com.example.data.model.UrlSafetyReport
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalSafetyColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkConfirmSheet(
    parsed: ParsedQrResult,
    source: ScanSource?,
    safetyReport: UrlSafetyReport?,
    isCheckingSafety: Boolean,
    securityWarningsEnabled: Boolean,
    onCopy: (String) -> Unit,
    onOpenUri: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val safetyColors = LocalSafetyColors.current

    val titleRes = when (parsed.kind) {
        QrKind.URL -> R.string.confirm_title_url
        QrKind.WIFI -> R.string.confirm_title_wifi
        QrKind.EMAIL -> R.string.confirm_title_email
        QrKind.PHONE -> R.string.confirm_title_phone
        QrKind.SMS -> R.string.confirm_title_sms
        QrKind.VCARD -> R.string.confirm_title_vcard
        QrKind.GEO -> R.string.confirm_title_geo
        QrKind.TEXT -> R.string.confirm_title_text
        QrKind.UNSAFE -> R.string.confirm_title_unsafe
    }

    val isDanger = safetyReport?.level == SafetyLevel.DANGER || parsed.isBlockedScheme
    val isWarning = safetyReport?.level == SafetyLevel.WARNING
    val sourceLabel = when (source) {
        ScanSource.CAMERA -> stringResource(R.string.source_camera)
        ScanSource.IMAGE -> stringResource(R.string.source_image)
        null -> null
    }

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
                .padding(horizontal = 24.dp)
                .padding(top = 18.dp, bottom = 20.dp)
                .navigationBarsPadding()
        ) {
            // Top metadata row + close button (48dp touch target)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = buildString {
                        append(parsed.typeLabel)
                        if (sourceLabel != null) {
                            append(" · ")
                            append(sourceLabel)
                        }
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("confirm_close_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.confirm_action_close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Bold headline
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Destination block
            Text(
                text = stringResource(
                    if (parsed.kind == QrKind.URL || parsed.kind == QrKind.GEO) {
                        R.string.confirm_destination_label
                    } else {
                        R.string.confirm_content_label
                    }
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = parsed.primaryDisplay,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = if (parsed.kind == QrKind.URL) 22.sp else 19.sp
                ),
                color = if (parsed.isBlockedScheme) safetyColors.dangerAccent else MaterialTheme.colorScheme.onSurface
            )
            if (!parsed.secondaryDisplay.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = parsed.secondaryDisplay,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Structured fields for Wi-Fi / vCard / Email / SMS / Phone / Geo
            if (parsed.details.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        parsed.details.forEachIndexed { index, field ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = if (field.copyable) 4.dp else 14.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = field.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = field.value,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (field.copyable) {
                                    IconButton(onClick = { onCopy(field.value) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "Copiar ${field.label}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            if (index < parsed.details.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Security Verification Card
            val showSafetyCard = parsed.isBlockedScheme ||
                (securityWarningsEnabled && (parsed.kind == QrKind.URL || (parsed.kind == QrKind.VCARD && parsed.openUri != null)))
            if (showSafetyCard) {
                Spacer(modifier = Modifier.height(16.dp))
                SafetyVerificationCard(
                    isChecking = isCheckingSafety,
                    report = safetyReport,
                    isBlockedScheme = parsed.isBlockedScheme,
                    fallbackWarnings = parsed.localWarnings
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Monospace raw payload preview box
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = parsed.raw,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }

            // Browser/system hint
            if (!parsed.openUri.isNullOrBlank() && !parsed.isBlockedScheme) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(
                        if (parsed.kind == QrKind.URL) {
                            R.string.confirm_open_browser_hint
                        } else {
                            R.string.confirm_open_system_hint
                        }
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary action button
            when {
                !parsed.openUri.isNullOrBlank() && !parsed.isBlockedScheme -> {
                    val primaryColor = when {
                        isDanger -> safetyColors.dangerAccent
                        isWarning -> safetyColors.warnAccent
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Button(
                        onClick = { onOpenUri(parsed.openUri) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryColor,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("confirm_open_button")
                    ) {
                        Text(
                            text = stringResource(
                                if (isDanger || isWarning) {
                                    R.string.confirm_action_open_risky
                                } else {
                                    R.string.confirm_action_open
                                }
                            ),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                !parsed.wifiPassword.isNullOrBlank() -> {
                    Button(
                        onClick = { onCopy(parsed.wifiPassword) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("confirm_copy_wifi_button")
                    ) {
                        Text(
                            text = stringResource(R.string.confirm_action_copy_password),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Secondary action row: Copiar · Cancelar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { onCopy(parsed.raw) },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("confirm_copy_button")
                ) {
                    Text(
                        text = stringResource(R.string.confirm_action_copy),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("confirm_cancel_button")
                ) {
                    Text(
                        text = stringResource(R.string.confirm_action_cancel),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun SafetyVerificationCard(
    isChecking: Boolean,
    report: UrlSafetyReport?,
    isBlockedScheme: Boolean,
    fallbackWarnings: List<String>
) {
    val safetyColors = LocalSafetyColors.current

    if (isChecking) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(26.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = stringResource(R.string.safety_checking_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.safety_checking_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    val effectiveLevel = when {
        isBlockedScheme -> SafetyLevel.DANGER
        report != null -> report.level
        fallbackWarnings.isNotEmpty() -> SafetyLevel.WARNING
        else -> SafetyLevel.UNKNOWN
    }

    val (bgColor, borderColor, accentColor, icon, titleText, subtitleText) = when (effectiveLevel) {
        SafetyLevel.SAFE -> SafetyCardStyle(
            bg = safetyColors.safeBg,
            border = safetyColors.safeBorder,
            accent = safetyColors.safeAccent,
            icon = Icons.Rounded.VerifiedUser,
            title = stringResource(R.string.safety_safe_title),
            subtitle = stringResource(
                R.string.safety_safe_subtitle,
                report?.sourcesClean ?: 0,
                report?.sourcesQueried ?: 0
            )
        )
        SafetyLevel.WARNING -> SafetyCardStyle(
            bg = safetyColors.warnBg,
            border = safetyColors.warnBorder,
            accent = safetyColors.warnAccent,
            icon = Icons.Rounded.WarningAmber,
            title = stringResource(R.string.safety_warning_title),
            subtitle = (report?.reasons ?: fallbackWarnings).firstOrNull()
                ?: stringResource(R.string.safety_unknown_subtitle)
        )
        SafetyLevel.DANGER -> SafetyCardStyle(
            bg = safetyColors.dangerBg,
            border = safetyColors.dangerBorder,
            accent = safetyColors.dangerAccent,
            icon = Icons.Rounded.Block,
            title = stringResource(R.string.safety_danger_title),
            subtitle = (report?.reasons ?: fallbackWarnings).firstOrNull()
                ?: "Este enlace presenta indicadores de riesgo."
        )
        SafetyLevel.UNKNOWN -> SafetyCardStyle(
            bg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            border = MaterialTheme.colorScheme.outline,
            accent = MaterialTheme.colorScheme.onSurfaceVariant,
            icon = Icons.Rounded.Shield,
            title = stringResource(R.string.safety_unknown_title),
            subtitle = stringResource(R.string.safety_unknown_subtitle)
        )
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("safety_report_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = titleText,
                    tint = accentColor,
                    modifier = Modifier.size(34.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                    )
                }
            }

            // Extra warning reasons when more than 1
            val extraReasons = (report?.reasons ?: fallbackWarnings).drop(1)
            if (extraReasons.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                extraReasons.forEach { reason ->
                    Text(
                        text = "• $reason",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                    )
                }
            }

            // Source rows (Cloudflare Security DNS, Quad9 Threat Protection)
            val sources = report?.sources.orEmpty()
            if (sources.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = borderColor)
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    sources.forEachIndexed { idx, src ->
                        SafetySourceRow(source = src, useCloudIcon = idx == 0)
                    }
                }
            }
        }
    }
}

@Composable
private fun SafetySourceRow(
    source: SafetySourceResult,
    useCloudIcon: Boolean
) {
    val safetyColors = LocalSafetyColors.current
    val statusColor = when (source.status) {
        SourceCheckStatus.CLEAN -> MaterialTheme.colorScheme.onSurface
        SourceCheckStatus.FLAGGED -> safetyColors.dangerAccent
        SourceCheckStatus.UNAVAILABLE -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = if (useCloudIcon) Icons.Outlined.Cloud else Icons.Outlined.Security,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "${source.name} — ${source.detail}",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
            color = statusColor
        )
    }
}

private data class SafetyCardStyle(
    val bg: Color,
    val border: Color,
    val accent: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val subtitle: String
)
