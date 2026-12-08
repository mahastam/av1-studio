package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AudioCodecOption
import com.example.model.BitDepth
import com.example.model.CompressionJobRecord
import com.example.model.ContainerFormat
import com.example.model.FilmGrainMode
import com.example.model.FpsCap
import com.example.model.PresetProfile
import com.example.model.RateControlMode
import com.example.model.ResolutionCap
import com.example.model.SvtAv1Config
import com.example.model.SvtTune
import com.example.model.TargetCodec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "av1_studio_prefs"
)

/**
 * Device-local persistence backed by Jetpack DataStore Preferences.
 * Stores active SVT-AV1 v4.3.1 settings, user-created preset profiles,
 * compression history (derived local outputs), and dark/light theme choice.
 */
class StudioPreferencesRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_CONFIG = stringPreferencesKey("active_config_json")
        val CUSTOM_PRESETS = stringPreferencesKey("custom_presets_json")
        val JOB_HISTORY = stringPreferencesKey("job_history_json")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
    }

    val isDarkTheme: Flow<Boolean> = context.studioDataStore.data.map { prefs ->
        prefs[Keys.DARK_THEME] ?: true // Default AMOLED dark for Galaxy S20 FE 5G
    }

    val activeConfig: Flow<SvtAv1Config> = context.studioDataStore.data.map { prefs ->
        val raw = prefs[Keys.ACTIVE_CONFIG] ?: return@map SvtAv1Config()
        runCatching { decodeConfig(JSONObject(raw)) }.getOrDefault(SvtAv1Config())
    }

    val customPresets: Flow<List<PresetProfile>> = context.studioDataStore.data.map { prefs ->
        val raw = prefs[Keys.CUSTOM_PRESETS] ?: return@map emptyList()
        runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        PresetProfile(
                            id = obj.getString("id"),
                            nameFa = obj.getString("nameFa"),
                            badge = obj.optString("badge", "سفارشی"),
                            subtitleFa = obj.optString("subtitleFa", "پروفایل ذخیره شده کاربر"),
                            config = decodeConfig(obj.getJSONObject("config")),
                            isBuiltIn = false
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    val jobHistory: Flow<List<CompressionJobRecord>> = context.studioDataStore.data.map { prefs ->
        val raw = prefs[Keys.JOB_HISTORY] ?: return@map emptyList()
        runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        CompressionJobRecord(
                            id = o.getString("id"),
                            inputName = o.getString("inputName"),
                            outputName = o.getString("outputName"),
                            outputUriString = o.getString("outputUriString"),
                            inputSizeBytes = o.getLong("inputSizeBytes"),
                            outputSizeBytes = o.getLong("outputSizeBytes"),
                            durationMs = o.getLong("durationMs"),
                            elapsedMs = o.getLong("elapsedMs"),
                            codecLabel = o.getString("codecLabel"),
                            presetSummary = o.getString("presetSummary"),
                            resolutionLabel = o.optString("resolutionLabel", ""),
                            timestampMs = o.getLong("timestampMs")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.studioDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun saveActiveConfig(config: SvtAv1Config) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_CONFIG] = encodeConfig(config).toString()
        }
    }

    suspend fun saveCustomPresets(presets: List<PresetProfile>) {
        val arr = JSONArray()
        presets.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("nameFa", p.nameFa)
                    put("badge", p.badge)
                    put("subtitleFa", p.subtitleFa)
                    put("config", encodeConfig(p.config))
                }
            )
        }
        context.studioDataStore.edit { it[Keys.CUSTOM_PRESETS] = arr.toString() }
    }

    suspend fun addJobRecord(record: CompressionJobRecord, current: List<CompressionJobRecord>) {
        val updated = (listOf(record) + current).take(50)
        saveHistory(updated)
    }

    suspend fun deleteJobRecord(id: String, current: List<CompressionJobRecord>) {
        saveHistory(current.filterNot { it.id == id })
    }

    suspend fun clearHistory() {
        context.studioDataStore.edit { it.remove(Keys.JOB_HISTORY) }
    }

    private suspend fun saveHistory(list: List<CompressionJobRecord>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("inputName", r.inputName)
                    put("outputName", r.outputName)
                    put("outputUriString", r.outputUriString)
                    put("inputSizeBytes", r.inputSizeBytes)
                    put("outputSizeBytes", r.outputSizeBytes)
                    put("durationMs", r.durationMs)
                    put("elapsedMs", r.elapsedMs)
                    put("codecLabel", r.codecLabel)
                    put("presetSummary", r.presetSummary)
                    put("resolutionLabel", r.resolutionLabel)
                    put("timestampMs", r.timestampMs)
                }
            )
        }
        context.studioDataStore.edit { it[Keys.JOB_HISTORY] = arr.toString() }
    }

    private fun encodeConfig(c: SvtAv1Config): JSONObject = JSONObject().apply {
        put("targetCodec", c.targetCodec.name)
        put("preset", c.preset)
        put("rateControlMode", c.rateControlMode.name)
        put("crf", c.crf.toDouble())
        put("targetBitrateKbps", c.targetBitrateKbps)
        put("bitDepth", c.bitDepth.name)
        put("tune", c.tune.name)
        put("filmGrainMode", c.filmGrainMode.name)
        put("filmGrainLevel", c.filmGrainLevel)
        put("fgsMultiplier", c.fgsMultiplier.toDouble())
        put("fgsSeed", c.fgsSeed)
        put("filmGrainDenoise", c.filmGrainDenoise)
        put("resolutionCap", c.resolutionCap.name)
        put("fpsCap", c.fpsCap.name)
        put("keyintSeconds", c.keyintSeconds)
        put("logicalProcessors", c.logicalProcessors)
        put("tileRows", c.tileRows)
        put("tileCols", c.tileCols)
        put("fastDecode", c.fastDecode)
        put("enableThermalGuard", c.enableThermalGuard)
        put("audioCodec", c.audioCodec.name)
        put("audioBitrateKbps", c.audioBitrateKbps)
        put("container", c.container.name)
    }

    private fun decodeConfig(o: JSONObject): SvtAv1Config = SvtAv1Config(
        targetCodec = enumOrDefault(o.optString("targetCodec"), TargetCodec.AUTO_SVT_AV1),
        preset = o.optInt("preset", 8).coerceIn(-1, 13),
        rateControlMode = enumOrDefault(o.optString("rateControlMode"), RateControlMode.CRF),
        crf = o.optDouble("crf", 32.0).toFloat().coerceIn(16f, 63f),
        targetBitrateKbps = o.optInt("targetBitrateKbps", 2500).coerceIn(250, 50_000),
        bitDepth = enumOrDefault(o.optString("bitDepth"), BitDepth.BIT_8),
        tune = enumOrDefault(o.optString("tune"), SvtTune.VQ),
        filmGrainMode = enumOrDefault(o.optString("filmGrainMode"), FilmGrainMode.AUTO_V431),
        filmGrainLevel = o.optInt("filmGrainLevel", 8).coerceIn(1, 50),
        fgsMultiplier = o.optDouble("fgsMultiplier", 1.0).toFloat().coerceIn(0f, 2f),
        fgsSeed = o.optInt("fgsSeed", -1).coerceIn(-1, 255),
        filmGrainDenoise = o.optBoolean("filmGrainDenoise", false),
        resolutionCap = enumOrDefault(o.optString("resolutionCap"), ResolutionCap.ORIGINAL),
        fpsCap = enumOrDefault(o.optString("fpsCap"), FpsCap.ORIGINAL),
        keyintSeconds = o.optInt("keyintSeconds", 5).coerceIn(0, 30),
        logicalProcessors = o.optInt("logicalProcessors", 6).coerceIn(2, 8),
        tileRows = o.optInt("tileRows", 0).coerceIn(0, 3),
        tileCols = o.optInt("tileCols", 1).coerceIn(0, 3),
        fastDecode = o.optInt("fastDecode", 1).coerceIn(0, 3),
        enableThermalGuard = o.optBoolean("enableThermalGuard", true),
        audioCodec = enumOrDefault(o.optString("audioCodec"), AudioCodecOption.AAC),
        audioBitrateKbps = o.optInt("audioBitrateKbps", 128).coerceIn(48, 320),
        container = enumOrDefault(o.optString("container"), ContainerFormat.MP4)
    )

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String, default: T): T =
        runCatching { enumValueOf<T>(name) }.getOrDefault(default)
}
