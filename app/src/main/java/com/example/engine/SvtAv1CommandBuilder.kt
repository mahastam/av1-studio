package com.example.engine

import com.example.model.AudioCodecOption
import com.example.model.BitDepth
import com.example.model.CompressionEstimate
import com.example.model.FilmGrainMode
import com.example.model.RateControlMode
import com.example.model.ResolutionCap
import com.example.model.SvtAv1Config
import com.example.model.TargetCodec
import com.example.model.VideoMetadata
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Generates exact SVT-AV1 v4.3.1 CLI commands (for `ffmpeg -c:v libsvtav1` and `SvtAv1EncApp`)
 * and calculates realistic target bitrates / output size estimates.
 */
object SvtAv1CommandBuilder {

    fun buildFfmpegCommand(
        config: SvtAv1Config,
        inputName: String = "input.mp4"
    ): String {
        val base = inputName.substringBeforeLast('.').ifBlank { "output" }
        val outFile = "${base}_av1_p${config.preset}_crf${config.formattedCrf}.${config.container.ext}"
        val parts = mutableListOf<String>()
        parts += "ffmpeg -i \"$inputName\""

        val filters = mutableListOf<String>()
        if (config.resolutionCap != ResolutionCap.ORIGINAL) {
            filters += "scale=-2:${config.resolutionCap.heightPx}"
        }
        if (config.fpsCap.fps > 0) {
            filters += "fps=${config.fpsCap.fps}"
        }
        if (filters.isNotEmpty()) {
            parts += "-vf \"${filters.joinToString(",")}\""
        }

        parts += "-c:v libsvtav1"
        parts += "-preset ${config.preset}"

        when (config.rateControlMode) {
            RateControlMode.CRF -> parts += "-crf ${config.formattedCrf}"
            RateControlMode.VBR -> parts += "-b:v ${config.targetBitrateKbps}k"
            RateControlMode.CBR -> parts += "-b:v ${config.targetBitrateKbps}k -maxrate ${config.targetBitrateKbps}k -bufsize ${config.targetBitrateKbps * 2}k"
        }

        val pixFmt = if (config.bitDepth == BitDepth.BIT_10) "yuv420p10le" else "yuv420p"
        parts += "-pix_fmt $pixFmt"

        if (config.keyintSeconds > 0) {
            parts += "-g ${config.keyintSeconds}s"
        }

        val svtParams = buildList {
            add("tune=${config.tune.code}")
            add("rc=${config.rateControlMode.svtFlag}")
            when (config.filmGrainMode) {
                FilmGrainMode.OFF -> add("film-grain=0")
                FilmGrainMode.AUTO_V431 -> {
                    add("film-grain=-1")
                    add("fgs-multiplier=${"%.2f".format(config.fgsMultiplier)}")
                    add("fgs-seed=${config.fgsSeed}")
                }
                FilmGrainMode.MANUAL -> {
                    add("film-grain=${config.filmGrainLevel}")
                    add("fgs-seed=${config.fgsSeed}")
                }
            }
            if (config.filmGrainMode != FilmGrainMode.OFF) {
                add("film-grain-denoise=${if (config.filmGrainDenoise) 1 else 0}")
            }
            add("lp=${config.logicalProcessors}")
            add("tile-rows=${config.tileRows}")
            add("tile-columns=${config.tileCols}")
            if (config.fastDecode > 0) {
                add("fast-decode=${config.fastDecode}")
            }
        }
        parts += "-svtav1-params \"${svtParams.joinToString(":")}\""

        when (config.audioCodec) {
            AudioCodecOption.MUTE -> parts += "-an"
            AudioCodecOption.COPY -> parts += "-c:a copy"
            AudioCodecOption.AAC -> parts += "-c:a aac -b:a ${config.audioBitrateKbps}k"
            AudioCodecOption.OPUS -> parts += "-c:a libopus -b:a ${config.audioBitrateKbps}k"
        }

        parts += "\"$outFile\""
        return parts.joinToString(" \\\n  ")
    }

    fun buildSvtEncAppCommand(
        config: SvtAv1Config,
        inputName: String = "input.y4m"
    ): String {
        val base = inputName.substringBeforeLast('.').ifBlank { "output" }
        val parts = mutableListOf(
            "SvtAv1EncApp -i \"$inputName\"",
            "--preset ${config.preset}",
            "--rc ${config.rateControlMode.svtFlag}",
            "--input-depth ${config.bitDepth.bits}",
            "--tune ${config.tune.code}"
        )

        when (config.rateControlMode) {
            RateControlMode.CRF -> parts += "--crf ${config.formattedCrf}"
            RateControlMode.VBR, RateControlMode.CBR -> parts += "--tbr ${config.targetBitrateKbps}"
        }

        when (config.filmGrainMode) {
            FilmGrainMode.OFF -> parts += "--film-grain 0"
            FilmGrainMode.AUTO_V431 -> {
                parts += "--film-grain -1"
                parts += "--fgs-multiplier ${"%.2f".format(config.fgsMultiplier)}"
                parts += "--fgs-seed ${config.fgsSeed}"
            }
            FilmGrainMode.MANUAL -> {
                parts += "--film-grain ${config.filmGrainLevel}"
                parts += "--fgs-seed ${config.fgsSeed}"
            }
        }
        if (config.filmGrainMode != FilmGrainMode.OFF) {
            parts += "--film-grain-denoise ${if (config.filmGrainDenoise) 1 else 0}"
        }

        if (config.keyintSeconds > 0) {
            parts += "--keyint ${config.keyintSeconds}s"
        } else {
            parts += "--keyint -1"
        }

        parts += "--lp ${config.logicalProcessors}"
        parts += "--tile-rows ${config.tileRows}"
        parts += "--tile-columns ${config.tileCols}"
        if (config.fastDecode > 0) {
            parts += "--fast-decode ${config.fastDecode}"
        }
        parts += "-b \"${base}_svt431.ivf\""

        return parts.joinToString(" \\\n  ")
    }

    /**
     * Maps SVT-AV1 CRF + resolution + FPS + target codec into a realistic target video bitrate
     * (in kbps) for both Media3 Transformer hardware encoding and output size preview.
     */
    fun computeTargetVideoBitrateKbps(
        metadata: VideoMetadata,
        config: SvtAv1Config,
        effectiveCodecMime: String
    ): Int {
        if (config.rateControlMode != RateControlMode.CRF) {
            return config.targetBitrateKbps.coerceIn(250, 50_000)
        }

        val srcW = metadata.effectiveWidth.coerceAtLeast(320)
        val srcH = metadata.effectiveHeight.coerceAtLeast(240)
        val targetH = if (config.resolutionCap != ResolutionCap.ORIGINAL && config.resolutionCap.heightPx < srcH) {
            config.resolutionCap.heightPx
        } else {
            srcH
        }
        val scaleRatio = targetH.toDouble() / srcH.toDouble()
        val targetW = (srcW * scaleRatio).roundToInt().coerceAtLeast(240)

        val srcFps = if (metadata.frameRate in 5f..120f) metadata.frameRate else 30f
        val targetFps = if (config.fpsCap.fps > 0 && config.fpsCap.fps < srcFps) {
            config.fpsCap.fps.toFloat()
        } else {
            srcFps
        }

        // Reference bitrate at 1080p @ 30fps, CRF 32:
        // AV1 ~ 1,650 kbps | HEVC ~ 2,150 kbps | AVC ~ 3,400 kbps
        val pixelFactor = (targetW.toDouble() * targetH.toDouble()) / (1920.0 * 1080.0)
        val fpsFactor = (targetFps / 30.0).pow(0.65)
        val baseCodecKbps = when (effectiveCodecMime) {
            "video/av01" -> 1650.0
            "video/hevc" -> 2150.0
            else -> 3400.0
        }

        // Exponential CRF curve: roughly doubles every ~6.5 CRF steps lower
        val crfFactor = 2.0.pow((32.0 - config.crf.toDouble()) / 6.5)

        // Slower presets save a bit more bitrate at equal visual quality
        val presetFactor = when {
            config.preset <= 4 -> 0.88
            config.preset <= 6 -> 0.94
            config.preset <= 8 -> 1.0
            config.preset <= 10 -> 1.08
            else -> 1.18
        }

        val estimated = (baseCodecKbps * pixelFactor.pow(0.82) * fpsFactor * crfFactor * presetFactor)
            .roundToInt()

        // Never inflate wildly beyond source bitrate if source bitrate is known
        val srcKbps = (metadata.bitrateBps / 1000L).toInt()
        val maxReasonable = if (srcKbps > 400) max(350, (srcKbps * 0.92).roundToInt()) else 35_000
        return min(estimated, maxReasonable).coerceIn(250, 45_000)
    }

    fun estimateOutput(
        metadata: VideoMetadata,
        config: SvtAv1Config,
        hasSystemAv1: Boolean,
        hasNativeSvt: Boolean
    ): CompressionEstimate {
        val effectiveMime = resolveEffectiveMime(config.targetCodec, hasSystemAv1, hasNativeSvt)
        val videoKbps = computeTargetVideoBitrateKbps(metadata, config, effectiveMime)
        val audioKbps = when (config.audioCodec) {
            AudioCodecOption.MUTE -> 0
            AudioCodecOption.COPY -> 128
            AudioCodecOption.AAC, AudioCodecOption.OPUS -> config.audioBitrateKbps
        }
        val durationSec = (metadata.durationMs / 1000.0).coerceAtLeast(1.0)
        // Add ~2% container overhead
        val totalBytes = ((videoKbps + audioKbps) * 1000.0 / 8.0 * durationSec * 1.02).toLong()
        val savings = if (metadata.sizeBytes > 0L) {
            (((metadata.sizeBytes - totalBytes).toDouble() / metadata.sizeBytes.toDouble()) * 100.0)
                .roundToInt()
                .coerceIn(-99, 98)
        } else 0
        return CompressionEstimate(
            estimatedVideoBitrateKbps = videoKbps,
            estimatedAudioBitrateKbps = audioKbps,
            estimatedOutputBytes = totalBytes.coerceAtLeast(1024L),
            estimatedSavingsPercent = savings
        )
    }

    fun resolveEffectiveMime(
        target: TargetCodec,
        hasSystemAv1: Boolean,
        hasNativeSvt: Boolean
    ): String = when (target) {
        TargetCodec.AUTO_SVT_AV1 -> if (hasNativeSvt || hasSystemAv1) "video/av01" else "video/hevc"
        TargetCodec.SYSTEM_AV1 -> if (hasSystemAv1) "video/av01" else "video/hevc"
        TargetCodec.HEVC_HW -> "video/hevc"
        TargetCodec.AVC_HW -> "video/avc"
    }
}
