package com.example.model

import android.graphics.Bitmap
import android.net.Uri
import kotlin.math.roundToInt

enum class TargetCodec(
    val labelFa: String,
    val shortCode: String,
    val mimeType: String,
    val descriptionFa: String
) {
    AUTO_SVT_AV1(
        labelFa = "خودکار (SVT-AV1 4.3.1 / HEVC)",
        shortCode = "AV1→HEVC",
        mimeType = "video/av01",
        descriptionFa = "در صورت وجود کتابخانه بومی از SVT-AV1 4.3.1 و در غیر این صورت از AV1 سیستمی یا HEVC سخت‌افزاری کوالکام استفاده می‌کند."
    ),
    SYSTEM_AV1(
        labelFa = "AV1 سیستمی (MediaCodec)",
        shortCode = "AV1",
        mimeType = "video/av01",
        descriptionFa = "انکود مستقیم AV1 با انکودر داخلی اندروید (در اندروید ۱۴+ یا گوشی‌های دارای شتاب‌دهنده AV1)."
    ),
    HEVC_HW(
        labelFa = "HEVC / H.265 سخت‌افزاری",
        shortCode = "HEVC",
        mimeType = "video/hevc",
        descriptionFa = "پیشنهادی برای S20 FE 5G (اندروید ۱۳): سرعت بالا، مصرف باتری کم و فشرده‌سازی عالی با چیپ اسنپدراگون ۸۶۵."
    ),
    AVC_HW(
        labelFa = "AVC / H.264 سخت‌افزاری",
        shortCode = "H.264",
        mimeType = "video/avc",
        descriptionFa = "بیشترین سازگاری با تمام دستگاه‌ها و پیام‌رسان‌ها با سرعت انکود بسیار بالا."
    )
}

enum class RateControlMode(val labelFa: String, val svtFlag: Int) {
    CRF("CRF (کیفیت ثابت)", 0),
    VBR("VBR (بیت‌ریت متغیر)", 1),
    CBR("CBR (بیت‌ریت ثابت)", 2)
}

enum class BitDepth(val bits: Int, val labelFa: String) {
    BIT_8(8, "8-bit (سریع · Mobile Build)"),
    BIT_10(10, "10-bit (رنگ غنی · کاهش Banding)")
}

enum class SvtTune(val code: Int, val labelFa: String, val shortLabel: String) {
    VQ(0, "VQ · کیفیت بصری", "VQ"),
    PSNR(1, "PSNR · وفاداری پیکسل", "PSNR"),
    SSIM(2, "SSIM · ساختار تصویر", "SSIM"),
    IQ(3, "IQ · ادراک چشمی (4.x)", "IQ")
}

enum class FilmGrainMode(val labelFa: String) {
    OFF("خاموش (0)"),
    AUTO_V431("خودکار v4.3.1 (-1)"),
    MANUAL("دستی (1–50)")
}

enum class ResolutionCap(val heightPx: Int, val labelFa: String, val shortLabel: String) {
    ORIGINAL(0, "بدون تغییر (اصلی)", "اصلی"),
    UHD_2160(2160, "4K · 2160p", "2160p"),
    FHD_1080(1080, "Full HD · 1080p", "1080p"),
    HD_720(720, "HD · 720p", "720p"),
    SD_480(480, "SD · 480p", "480p")
}

enum class FpsCap(val fps: Int, val labelFa: String) {
    ORIGINAL(0, "اصلی"),
    FPS_60(60, "60 fps"),
    FPS_30(30, "30 fps"),
    FPS_24(24, "24 fps")
}

enum class AudioCodecOption(val labelFa: String, val ffmpegArg: String, val mimeType: String?) {
    AAC("AAC (سازگار MP4)", "aac", "audio/mp4a-latm"),
    OPUS("Opus (بهینه AV1)", "libopus", "audio/opus"),
    COPY("کپی بدون تغییر", "copy", null),
    MUTE("حذف صدا (بی‌صدا)", "none", null)
}

enum class ContainerFormat(val ext: String, val label: String) {
    MP4("mp4", "MP4"),
    MKV("mkv", "MKV"),
    WEBM("webm", "WebM")
}

/**
 * Full configuration for SVT-AV1 v4.3.1 & Media3 on-device compression,
 * with defaults tuned for Samsung Galaxy S20 FE 5G (Snapdragon 865, Android 13).
 */
data class SvtAv1Config(
    val targetCodec: TargetCodec = TargetCodec.AUTO_SVT_AV1,
    val preset: Int = 8, // -1..13 (8 is sweet spot on Snapdragon 865)
    val rateControlMode: RateControlMode = RateControlMode.CRF,
    val crf: Float = 32.0f, // 16.0..63.0 quarter-step (0.25) supported in SVT-AV1 4.3.1
    val targetBitrateKbps: Int = 2500, // used for VBR / CBR
    val bitDepth: BitDepth = BitDepth.BIT_8,
    val tune: SvtTune = SvtTune.VQ,
    // SVT-AV1 v4.3.1 Film Grain Synthesis
    val filmGrainMode: FilmGrainMode = FilmGrainMode.AUTO_V431,
    val filmGrainLevel: Int = 8, // 1..50 when MANUAL
    val fgsMultiplier: Float = 1.0f, // 0.0..2.0 (--fgs-multiplier)
    val fgsSeed: Int = -1, // -1 = optimized non-repeating sequence in v4.3.1
    val filmGrainDenoise: Boolean = false,
    // Video geometry & GOP
    val resolutionCap: ResolutionCap = ResolutionCap.ORIGINAL,
    val fpsCap: FpsCap = FpsCap.ORIGINAL,
    val keyintSeconds: Int = 5, // 0 = auto (-1)
    // Snapdragon 865 threading & thermal
    val logicalProcessors: Int = 6, // 2..8 (6 avoids throttling 8-core SD865)
    val tileRows: Int = 0, // 0..3 (log2)
    val tileCols: Int = 1, // 0..3 (log2 -> 2 cols for 1080p)
    val fastDecode: Int = 1, // 0..3
    val enableThermalGuard: Boolean = true,
    // Audio & container
    val audioCodec: AudioCodecOption = AudioCodecOption.AAC,
    val audioBitrateKbps: Int = 128,
    val container: ContainerFormat = ContainerFormat.MP4
) {
    val formattedCrf: String
        get() {
            val rounded = (crf * 4f).roundToInt() / 4f
            return if (rounded % 1f == 0f) {
                "%.0f".format(rounded)
            } else if ((rounded * 2f) % 1f == 0f) {
                "%.1f".format(rounded)
            } else {
                "%.2f".format(rounded)
            }
        }

    fun presetSpeedLabelFa(): String = when {
        preset <= 1 -> "فوق‌العاده آهسته (مرجع)"
        preset in 2..4 -> "آهسته · فشرده‌سازی حداکثری"
        preset in 5..6 -> "آرشیو باکیفیت"
        preset in 7..8 -> "متعادل · پیشنهادی S20 FE"
        preset in 9..10 -> "سریع · کم‌مصرف"
        else -> "خیلی سریع · پیش‌نمایش/وب"
    }
}

data class PresetProfile(
    val id: String,
    val nameFa: String,
    val badge: String,
    val subtitleFa: String,
    val config: SvtAv1Config,
    val isBuiltIn: Boolean = true
)

object DefaultS20FePresets {
    val balanced = PresetProfile(
        id = "s20fe_balanced",
        nameFa = "متعادل S20 FE",
        badge = "P8 · CRF 32",
        subtitleFa = "تعادل سرعت، دما و کیفیت برای Snapdragon 865",
        config = SvtAv1Config(
            preset = 8,
            crf = 32.0f,
            bitDepth = BitDepth.BIT_8,
            filmGrainMode = FilmGrainMode.AUTO_V431,
            fgsMultiplier = 1.0f,
            logicalProcessors = 6,
            fastDecode = 1,
            tileCols = 1,
            audioCodec = AudioCodecOption.AAC,
            audioBitrateKbps = 128
        )
    )

    val fastCool = PresetProfile(
        id = "s20fe_fast",
        nameFa = "سریع و خنک",
        badge = "P10 · CRF 35",
        subtitleFa = "حداقل داغ شدن گوشی و مصرف باتری کم",
        config = SvtAv1Config(
            preset = 10,
            crf = 35.0f,
            bitDepth = BitDepth.BIT_8,
            filmGrainMode = FilmGrainMode.OFF,
            logicalProcessors = 4,
            fastDecode = 2,
            tileCols = 1,
            audioCodec = AudioCodecOption.AAC,
            audioBitrateKbps = 96
        )
    )

    val archive10Bit = PresetProfile(
        id = "s20fe_archive",
        nameFa = "آرشیو ۱۰ بیتی",
        badge = "P6 · 10-bit",
        subtitleFa = "کیفیت سینمایی با فیلم‌گرین خودکار v4.3.1",
        config = SvtAv1Config(
            preset = 6,
            crf = 26.5f,
            bitDepth = BitDepth.BIT_10,
            tune = SvtTune.IQ,
            filmGrainMode = FilmGrainMode.AUTO_V431,
            fgsMultiplier = 1.1f,
            logicalProcessors = 6,
            fastDecode = 0,
            keyintSeconds = 10,
            audioCodec = AudioCodecOption.OPUS,
            audioBitrateKbps = 128,
            container = ContainerFormat.MKV
        )
    )

    val socialShare = PresetProfile(
        id = "s20fe_social",
        nameFa = "تلگرام و وب",
        badge = "720p · سبک",
        subtitleFa = "حجم کم و ارسال سریع با سازگاری کامل",
        config = SvtAv1Config(
            preset = 9,
            crf = 34.0f,
            bitDepth = BitDepth.BIT_8,
            resolutionCap = ResolutionCap.HD_720,
            fpsCap = FpsCap.FPS_30,
            filmGrainMode = FilmGrainMode.OFF,
            logicalProcessors = 6,
            fastDecode = 2,
            audioCodec = AudioCodecOption.AAC,
            audioBitrateKbps = 96,
            container = ContainerFormat.MP4
        )
    )

    val maxCompression = PresetProfile(
        id = "s20fe_max",
        nameFa = "حداکثر فشرده‌سازی",
        badge = "P4 · CRF 30",
        subtitleFa = "کمترین حجم ممکن (زمان‌بر، مناسب شارژر)",
        config = SvtAv1Config(
            preset = 4,
            crf = 30.0f,
            bitDepth = BitDepth.BIT_10,
            tune = SvtTune.VQ,
            filmGrainMode = FilmGrainMode.AUTO_V431,
            fgsMultiplier = 0.9f,
            logicalProcessors = 4,
            fastDecode = 0,
            keyintSeconds = 10,
            audioCodec = AudioCodecOption.OPUS,
            audioBitrateKbps = 96,
            container = ContainerFormat.MKV
        )
    )

    val all: List<PresetProfile> = listOf(
        balanced, fastCool, archive10Bit, socialShare, maxCompression
    )
}

data class VideoMetadata(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val rotation: Int,
    val bitrateBps: Long,
    val frameRate: Float,
    val mimeType: String,
    val thumbnail: Bitmap?
) {
    val effectiveWidth: Int get() = if (rotation == 90 || rotation == 270) height else width
    val effectiveHeight: Int get() = if (rotation == 90 || rotation == 270) width else height
    val resolutionLabel: String get() = if (effectiveWidth > 0 && effectiveHeight > 0) "${effectiveWidth}×${effectiveHeight}" else "نامشخص"
}

data class CompressionEstimate(
    val estimatedVideoBitrateKbps: Int,
    val estimatedAudioBitrateKbps: Int,
    val estimatedOutputBytes: Long,
    val estimatedSavingsPercent: Int
)

sealed interface CompressionState {
    data object Idle : CompressionState
    data object Preparing : CompressionState
    data class Running(
        val progress: Float, // 0f..1f
        val elapsedMs: Long,
        val etaMs: Long?,
        val activeEngineLabel: String,
        val activeCodecMime: String,
        val thermalWarningFa: String? = null
    ) : CompressionState

    data class Completed(
        val record: CompressionJobRecord
    ) : CompressionState

    data class Error(
        val messageFa: String
    ) : CompressionState

    data object Cancelled : CompressionState
}

data class CompressionJobRecord(
    val id: String,
    val inputName: String,
    val outputName: String,
    val outputUriString: String,
    val inputSizeBytes: Long,
    val outputSizeBytes: Long,
    val durationMs: Long,
    val elapsedMs: Long,
    val codecLabel: String,
    val presetSummary: String,
    val resolutionLabel: String,
    val timestampMs: Long
) {
    val savedBytes: Long get() = (inputSizeBytes - outputSizeBytes).coerceAtLeast(0L)
    val savingsPercent: Int
        get() = if (inputSizeBytes > 0L) {
            (((inputSizeBytes - outputSizeBytes).toDouble() / inputSizeBytes.toDouble()) * 100.0)
                .roundToInt()
                .coerceIn(-99, 99)
        } else 0
}

data class CodecCapabilityInfo(
    val name: String,
    val mimeType: String,
    val isHardwareAccelerated: Boolean,
    val isVendor: Boolean,
    val isSoftwareOnly: Boolean
)

data class DeviceTelemetry(
    val model: String,
    val manufacturer: String,
    val socModel: String,
    val androidRelease: String,
    val sdkInt: Int,
    val supportedAbis: List<String>,
    val cpuCores: Int,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val batteryPercent: Int,
    val batteryTempC: Float,
    val isCharging: Boolean,
    val thermalStatusCode: Int,
    val thermalStatusFa: String,
    val hasSystemAv1Encoder: Boolean,
    val hasHardwareHevcEncoder: Boolean,
    val hasHardwareAvcEncoder: Boolean,
    val nativeSvtAv1Loaded: Boolean,
    val nativeSvtAv1Version: String?,
    val videoEncoders: List<CodecCapabilityInfo>
) {
    val isLikelyS20Fe5G: Boolean
        get() = model.contains("SM-G781", ignoreCase = true) ||
            model.contains("S20 FE", ignoreCase = true) ||
            socModel.contains("SM8250", ignoreCase = true)
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return "%.0f KB".format(kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return "%.1f MB".format(mb)
    val gb = mb / 1024.0
    return "%.2f GB".format(gb)
}

fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, mins, secs)
    } else {
        "%02d:%02d".format(mins, secs)
    }
}
