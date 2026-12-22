package com.example.data.model

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM
}

enum class CameraPreference {
    BACK,
    FRONT
}

enum class ScanSource {
    CAMERA,
    IMAGE
}

data class QrSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val cameraPreference: CameraPreference = CameraPreference.BACK,
    val autoRotate: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val securityWarnings: Boolean = true,
    val saveHistory: Boolean = true,
    val autoCopy: Boolean = false,
    val continuousScan: Boolean = false
)

enum class QrKind {
    URL,
    WIFI,
    VCARD,
    EMAIL,
    PHONE,
    SMS,
    GEO,
    TEXT,
    UNSAFE
}

data class QrDetailField(
    val label: String,
    val value: String,
    val copyable: Boolean = false
)

data class ParsedQrResult(
    val raw: String,
    val kind: QrKind,
    val typeLabel: String,
    val primaryDisplay: String,
    val secondaryDisplay: String? = null,
    val openUri: String? = null,
    val host: String? = null,
    val scheme: String? = null,
    val isHttps: Boolean = false,
    val isBlockedScheme: Boolean = false,
    val wifiPassword: String? = null,
    val details: List<QrDetailField> = emptyList(),
    val localWarnings: List<String> = emptyList()
)

enum class SafetyLevel {
    SAFE,
    WARNING,
    DANGER,
    UNKNOWN
}

enum class SourceCheckStatus {
    CLEAN,
    FLAGGED,
    UNAVAILABLE
}

data class SafetySourceResult(
    val name: String,
    val status: SourceCheckStatus,
    val detail: String
)

data class UrlSafetyReport(
    val level: SafetyLevel,
    val sourcesQueried: Int,
    val sourcesClean: Int,
    val sources: List<SafetySourceResult>,
    val reasons: List<String>
)
