package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.QrLogDatabase
import com.example.data.local.ScanHistoryEntity
import com.example.data.model.CameraPreference
import com.example.data.model.ParsedQrResult
import com.example.data.model.QrKind
import com.example.data.model.QrSettings
import com.example.data.model.ScanSource
import com.example.data.model.UrlSafetyReport
import com.example.data.repository.ScanHistoryRepository
import com.example.data.repository.SettingsRepository
import com.example.util.ImageQrDecoder
import com.example.util.QrParser
import com.example.util.ScanFeedback
import com.example.util.UrlSafetyChecker
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ModalScanState(
    val activeResult: ParsedQrResult? = null,
    val activeSource: ScanSource? = null,
    val safetyReport: UrlSafetyReport? = null,
    val isCheckingSafety: Boolean = false,
    val pausedAfterScan: Boolean = false,
    val settingsOpen: Boolean = false,
    val historyOpen: Boolean = false,
    val isDecodingImage: Boolean = false,
    val snackbarMessage: String? = null
)

class QrLogViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val historyRepository = ScanHistoryRepository(
        QrLogDatabase.getInstance(application).scanHistoryDao()
    )

    val settings: StateFlow<QrSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = QrSettings()
        )

    val history: StateFlow<List<ScanHistoryEntity>> = historyRepository.history
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _uiState = MutableStateFlow(ModalScanState())
    val uiState: StateFlow<ModalScanState> = _uiState.asStateFlow()

    private var safetyCheckJob: Job? = null
    private var lastContinuousRaw: String? = null
    private var lastContinuousTimeMs: Long = 0L

    fun onQrDetected(rawContent: String, source: ScanSource) {
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) return

        val currentSettings = settings.value
        val currentUi = _uiState.value

        // Prevent duplicate storms while modal is open or in continuous mode cooldown
        if (source == ScanSource.CAMERA) {
            if (!currentSettings.continuousScan && (currentUi.pausedAfterScan || currentUi.activeResult != null)) {
                return
            }
            val now = System.currentTimeMillis()
            if (trimmed == lastContinuousRaw && now - lastContinuousTimeMs < 2500L) {
                return
            }
            lastContinuousRaw = trimmed
            lastContinuousTimeMs = now
        }

        val parsed = QrParser.parse(trimmed)

        if (currentSettings.soundEnabled) {
            ScanFeedback.playScanBeep()
        }
        if (currentSettings.vibrationEnabled) {
            ScanFeedback.triggerVibration(getApplication())
        }
        if (currentSettings.autoCopy) {
            val copied = ScanFeedback.copyToClipboard(getApplication(), trimmed)
            if (copied) {
                showSnackbar("Copiado al portapapeles")
            }
        }
        if (currentSettings.saveHistory) {
            viewModelScope.launch {
                historyRepository.recordScan(trimmed, source)
            }
        }

        presentResult(
            parsed = parsed,
            source = source,
            pauseScanner = source == ScanSource.CAMERA && !currentSettings.continuousScan
        )
    }

    fun onImageSelected(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDecodingImage = true) }
            val result = ImageQrDecoder.decodeQrFromUri(getApplication(), uri)
            _uiState.update { it.copy(isDecodingImage = false) }
            result.fold(
                onSuccess = { qrText ->
                    if (qrText != null) {
                        onQrDetected(qrText, ScanSource.IMAGE)
                    } else {
                        showSnackbar("No se encontró ningún código QR en la imagen seleccionada.")
                    }
                },
                onFailure = {
                    showSnackbar("No se pudo leer la imagen seleccionada. Prueba con otra foto.")
                }
            )
        }
    }

    fun onSelectHistoryItem(item: ScanHistoryEntity) {
        val source = ScanSource.entries.firstOrNull { it.name == item.source } ?: ScanSource.CAMERA
        val parsed = QrParser.parse(item.rawContent)
        _uiState.update { it.copy(historyOpen = false) }
        presentResult(parsed = parsed, source = source, pauseScanner = true)
    }

    private fun presentResult(
        parsed: ParsedQrResult,
        source: ScanSource,
        pauseScanner: Boolean
    ) {
        safetyCheckJob?.cancel()
        val shouldCheckOnline = settings.value.securityWarnings &&
            (parsed.kind == QrKind.URL || (parsed.kind == QrKind.VCARD && parsed.openUri != null))

        _uiState.update {
            it.copy(
                activeResult = parsed,
                activeSource = source,
                safetyReport = null,
                isCheckingSafety = shouldCheckOnline,
                pausedAfterScan = pauseScanner
            )
        }

        if (shouldCheckOnline || parsed.isBlockedScheme) {
            safetyCheckJob = viewModelScope.launch {
                val report = UrlSafetyChecker.checkHostSafety(
                    host = parsed.host,
                    isHttps = parsed.isHttps,
                    isBlockedScheme = parsed.isBlockedScheme,
                    localWarnings = parsed.localWarnings,
                    isOnline = ScanFeedback.isOnline(getApplication())
                )
                _uiState.update {
                    it.copy(
                        safetyReport = report,
                        isCheckingSafety = false
                    )
                }
            }
        }
    }

    fun dismissConfirmModal() {
        safetyCheckJob?.cancel()
        _uiState.update {
            it.copy(
                activeResult = null,
                activeSource = null,
                safetyReport = null,
                isCheckingSafety = false,
                pausedAfterScan = false
            )
        }
    }

    fun resumeScanning() {
        lastContinuousRaw = null
        _uiState.update { it.copy(pausedAfterScan = false) }
    }

    fun toggleSettingsSheet(open: Boolean) {
        _uiState.update { it.copy(settingsOpen = open) }
    }

    fun toggleHistorySheet(open: Boolean) {
        _uiState.update { it.copy(historyOpen = open) }
    }

    fun updateSettings(transform: (QrSettings) -> QrSettings) {
        val next = transform(settings.value)
        viewModelScope.launch {
            settingsRepository.updateSettings(next)
        }
    }

    fun switchCamera() {
        updateSettings { current ->
            val next = if (current.cameraPreference == CameraPreference.BACK) {
                CameraPreference.FRONT
            } else {
                CameraPreference.BACK
            }
            current.copy(cameraPreference = next)
        }
    }

    fun resetSettings() {
        viewModelScope.launch {
            settingsRepository.resetDefaults()
            showSnackbar("Configuración restablecida")
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            historyRepository.deleteItem(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            historyRepository.clearAll()
            showSnackbar("Historial borrado")
        }
    }

    fun copyText(text: String) {
        val copied = ScanFeedback.copyToClipboard(getApplication(), text)
        if (copied) {
            showSnackbar("Copiado al portapapeles")
        }
    }

    fun openExternalUri(uri: String) {
        val opened = ScanFeedback.openSafely(getApplication(), uri)
        if (!opened) {
            showSnackbar("No se encontró una aplicación para abrir este enlace.")
        }
    }

    fun showSnackbar(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        safetyCheckJob?.cancel()
    }
}
