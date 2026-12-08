package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.StudioPreferencesRepository
import com.example.engine.DeviceTelemetryProvider
import com.example.engine.Media3CompressionEngine
import com.example.engine.SvtAv1CommandBuilder
import com.example.engine.VideoMetadataExtractor
import com.example.model.CompressionEstimate
import com.example.model.CompressionJobRecord
import com.example.model.CompressionState
import com.example.model.DefaultS20FePresets
import com.example.model.DeviceTelemetry
import com.example.model.PresetProfile
import com.example.model.SvtAv1Config
import com.example.model.VideoMetadata
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = StudioPreferencesRepository(application)
    private val telemetryProvider = DeviceTelemetryProvider(application)
    private val metadataExtractor = VideoMetadataExtractor(application)
    private val compressionEngine = Media3CompressionEngine(application, telemetryProvider)

    val isDarkTheme: StateFlow<Boolean> = repository.isDarkTheme
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val config: StateFlow<SvtAv1Config> = repository.activeConfig
        .stateIn(viewModelScope, SharingStarted.Eagerly, SvtAv1Config())

    val customPresets: StateFlow<List<PresetProfile>> = repository.customPresets
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val jobHistory: StateFlow<List<CompressionJobRecord>> = repository.jobHistory
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val compressionState: StateFlow<CompressionState> = compressionEngine.state

    private val _selectedVideo = MutableStateFlow<VideoMetadata?>(null)
    val selectedVideo: StateFlow<VideoMetadata?> = _selectedVideo.asStateFlow()

    private val _isProbingVideo = MutableStateFlow(false)
    val isProbingVideo: StateFlow<Boolean> = _isProbingVideo.asStateFlow()

    private val _probeError = MutableStateFlow<String?>(null)
    val probeError: StateFlow<String?> = _probeError.asStateFlow()

    private val _activePresetId = MutableStateFlow<String?>(DefaultS20FePresets.balanced.id)
    val activePresetId: StateFlow<String?> = _activePresetId.asStateFlow()

    private val _telemetry = MutableStateFlow(telemetryProvider.collect())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    val estimate: StateFlow<CompressionEstimate?> = combine(
        _selectedVideo,
        config,
        _telemetry
    ) { video, cfg, tel ->
        if (video == null) null
        else SvtAv1CommandBuilder.estimateOutput(
            metadata = video,
            config = cfg,
            hasSystemAv1 = tel.hasSystemAv1Encoder,
            hasNativeSvt = tel.nativeSvtAv1Loaded
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun toggleTheme() {
        viewModelScope.launch {
            repository.setDarkTheme(!isDarkTheme.value)
        }
    }

    fun refreshTelemetry() {
        _telemetry.value = telemetryProvider.collect()
    }

    fun onVideoPicked(uri: Uri) {
        viewModelScope.launch {
            _isProbingVideo.value = true
            _probeError.value = null
            compressionEngine.resetState()
            val result = metadataExtractor.extract(uri)
            result.onSuccess { meta ->
                _selectedVideo.value = meta
            }.onFailure { err ->
                _probeError.value = "امکان خواندن اطلاعات ویدیو نبود: ${err.localizedMessage ?: "خطای ناشناخته"}"
            }
            _isProbingVideo.value = false
        }
    }

    fun clearSelectedVideo() {
        if (compressionState.value is CompressionState.Running) return
        _selectedVideo.value = null
        _probeError.value = null
        compressionEngine.resetState()
    }

    fun updateConfig(transform: (SvtAv1Config) -> SvtAv1Config) {
        val updated = transform(config.value)
        _activePresetId.value = null
        viewModelScope.launch {
            repository.saveActiveConfig(updated)
        }
    }

    fun applyPreset(profile: PresetProfile) {
        _activePresetId.value = profile.id
        viewModelScope.launch {
            repository.saveActiveConfig(profile.config)
        }
    }

    fun resetToS20FeDefaults() {
        applyPreset(DefaultS20FePresets.balanced)
    }

    fun saveCurrentAsPreset(nameFa: String) {
        val cleanName = nameFa.trim()
        if (cleanName.isEmpty()) return
        val cfg = config.value
        val newProfile = PresetProfile(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            nameFa = cleanName,
            badge = "P${cfg.preset} · CRF ${cfg.formattedCrf}",
            subtitleFa = "${cfg.bitDepth.bits}-bit · LP ${cfg.logicalProcessors} · ${cfg.resolutionCap.shortLabel}",
            config = cfg,
            isBuiltIn = false
        )
        _activePresetId.value = newProfile.id
        viewModelScope.launch {
            repository.saveCustomPresets(listOf(newProfile) + customPresets.value)
        }
    }

    fun deleteCustomPreset(id: String) {
        viewModelScope.launch {
            repository.saveCustomPresets(customPresets.value.filterNot { it.id == id })
            if (_activePresetId.value == id) _activePresetId.value = null
        }
    }

    fun startCompression() {
        val video = _selectedVideo.value ?: return
        val tel = telemetryProvider.collect().also { _telemetry.value = it }
        compressionEngine.startCompression(
            scope = viewModelScope,
            metadata = video,
            config = config.value,
            hasSystemAv1 = tel.hasSystemAv1Encoder,
            hasNativeSvt = tel.nativeSvtAv1Loaded,
            onCompleted = { record ->
                viewModelScope.launch {
                    repository.addJobRecord(record, jobHistory.value)
                    refreshTelemetry()
                }
            }
        )
    }

    fun cancelCompression() {
        compressionEngine.cancel()
        refreshTelemetry()
    }

    fun dismissCompressionResult() {
        compressionEngine.resetState()
    }

    fun deleteHistoryItem(id: String) {
        viewModelScope.launch {
            repository.deleteJobRecord(id, jobHistory.value)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }
}
