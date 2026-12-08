package com.example.engine

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.MediaCodecList
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import com.example.model.CodecCapabilityInfo
import com.example.model.DeviceTelemetry

/**
 * Reads live hardware, battery, thermal, and MediaCodec encoder capabilities
 * using standard Android SDK APIs (no extra permissions required).
 */
class DeviceTelemetryProvider(private val context: Context) {

    fun collect(): DeviceTelemetry {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 0
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val batteryTempC = tempTenths / 10f
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val thermalCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            pm.currentThermalStatus
        } else {
            0
        }

        val encoders = scanVideoEncoders()
        val hasAv1 = encoders.any { it.mimeType.equals("video/av01", ignoreCase = true) }
        val hasHevcHw = encoders.any {
            it.mimeType.equals("video/hevc", ignoreCase = true) && it.isHardwareAccelerated
        }
        val hasAvcHw = encoders.any {
            it.mimeType.equals("video/avc", ignoreCase = true) && it.isHardwareAccelerated
        }

        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.ifBlank { Build.HARDWARE }
        } else {
            Build.HARDWARE
        }

        return DeviceTelemetry(
            model = Build.MODEL,
            manufacturer = Build.MANUFACTURER,
            socModel = soc,
            androidRelease = Build.VERSION.RELEASE,
            sdkInt = Build.VERSION.SDK_INT,
            supportedAbis = Build.SUPPORTED_ABIS.toList(),
            cpuCores = Runtime.getRuntime().availableProcessors(),
            totalRamMb = memInfo.totalMem / (1024L * 1024L),
            availableRamMb = memInfo.availMem / (1024L * 1024L),
            batteryPercent = batteryPct,
            batteryTempC = batteryTempC,
            isCharging = isCharging,
            thermalStatusCode = thermalCode,
            thermalStatusFa = thermalLabelFa(thermalCode),
            hasSystemAv1Encoder = hasAv1,
            hasHardwareHevcEncoder = hasHevcHw,
            hasHardwareAvcEncoder = hasAvcHw,
            nativeSvtAv1Loaded = SvtAv1NativeBridge.isAvailable,
            nativeSvtAv1Version = SvtAv1NativeBridge.loadedVersion,
            videoEncoders = encoders
        )
    }

    fun readThermalStatus(): Pair<Int, String> {
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            pm.currentThermalStatus
        } else {
            0
        }
        return code to thermalLabelFa(code)
    }

    private fun thermalLabelFa(code: Int): String = when (code) {
        0 -> "خنک و عادی"
        1 -> "گرمای خفیف"
        2 -> "گرمای متوسط (پیشنهاد کاهش LP)"
        3 -> "داغ · خطر افت سرعت"
        4 -> "بسیار داغ · بحرانی"
        5, 6 -> "اضطراری · توقف فوری"
        else -> "عادی"
    }

    private fun scanVideoEncoders(): List<CodecCapabilityInfo> {
        val targetMimes = setOf("video/av01", "video/hevc", "video/avc", "video/x-vnd.on2.vp9", "video/x-vnd.on2.vp8")
        val list = mutableListOf<CodecCapabilityInfo>()
        try {
            val codecList = MediaCodecList(MediaCodecList.ALL_CODECS)
            for (info in codecList.codecInfos) {
                if (!info.isEncoder) continue
                for (type in info.supportedTypes) {
                    val lower = type.lowercase()
                    if (lower !in targetMimes) continue
                    val isHw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        info.isHardwareAccelerated
                    } else {
                        !info.name.startsWith("OMX.google.", ignoreCase = true) &&
                            !info.name.startsWith("c2.android.", ignoreCase = true)
                    }
                    val isVendor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        info.isVendor
                    } else {
                        isHw
                    }
                    val isSw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        info.isSoftwareOnly
                    } else {
                        !isHw
                    }
                    list += CodecCapabilityInfo(
                        name = info.name,
                        mimeType = lower,
                        isHardwareAccelerated = isHw,
                        isVendor = isVendor,
                        isSoftwareOnly = isSw
                    )
                }
            }
        } catch (_: Exception) {
            // Gracefully handle restricted test environments
        }
        return list.sortedWith(
            compareByDescending<CodecCapabilityInfo> { it.mimeType == "video/av01" }
                .thenByDescending { it.isHardwareAccelerated }
                .thenBy { it.mimeType }
                .thenBy { it.name }
        )
    }
}
