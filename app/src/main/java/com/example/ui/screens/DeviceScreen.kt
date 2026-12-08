package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.SvtAv1NativeBridge
import com.example.model.DeviceTelemetry
import com.example.ui.components.MetricPill
import com.example.ui.components.MonoBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusDot
import com.example.ui.components.StudioCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.MonoMetricStyle

@Composable
fun DeviceScreen(
    telemetry: DeviceTelemetry,
    onRefresh: () -> Unit,
    onCopyNdkCommand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val thermalColor = when {
        telemetry.thermalStatusCode >= 3 -> MaterialTheme.colorScheme.error
        telemetry.thermalStatusCode == 2 -> MaterialTheme.colorScheme.secondary
        else -> EmeraldSuccess
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Hardware Summary
            item {
                StudioCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SectionHeader(
                            icon = Icons.Filled.PhoneAndroid,
                            title = stringResource(R.string.device_hardware_title),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = onRefresh,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("refresh_telemetry_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.refresh_telemetry), style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    InfoRow("مدل دستگاه", "${telemetry.manufacturer} ${telemetry.model}")
                    InfoRow("تراشه (SoC)", telemetry.socModel)
                    InfoRow("نسخه اندروید", "Android ${telemetry.androidRelease} (API ${telemetry.sdkInt})")
                    InfoRow("معماری ABI", telemetry.supportedAbis.joinToString(", "))
                    InfoRow("هسته‌های CPU", "${telemetry.cpuCores} هسته")
                    InfoRow(
                        "حافظه RAM",
                        "${telemetry.availableRamMb} MB آزاد / ${telemetry.totalRamMb} MB کل"
                    )
                    if (telemetry.isLikelyS20Fe5G) {
                        Spacer(Modifier.height(8.dp))
                        MonoBadge(
                            text = "✓ Galaxy S20 FE 5G / SD865 Detected",
                            color = EmeraldSuccess
                        )
                    }
                }
            }

            // 2. Thermal & Battery
            item {
                StudioCard {
                    SectionHeader(
                        icon = Icons.Filled.Thermostat,
                        title = stringResource(R.string.device_thermal_title),
                        tint = thermalColor
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricPill(
                            label = "دمای باتری",
                            value = "${"%.1f".format(telemetry.batteryTempC)}°C",
                            valueColor = thermalColor,
                            modifier = Modifier.weight(1f)
                        )
                        MetricPill(
                            label = "شارژ باتری",
                            value = "${telemetry.batteryPercent}%${if (telemetry.isCharging) " ⚡" else ""}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusDot(color = thermalColor)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "وضعیت حرارتی اندروید: ${telemetry.thermalStatusFa}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = thermalColor
                        )
                    }
                }
            }

            // 3. SVT-AV1 v4.3.1 NDK Activation Card
            item {
                val svtTint = if (telemetry.nativeSvtAv1Loaded) EmeraldSuccess else MaterialTheme.colorScheme.secondary
                StudioCard(borderColor = svtTint.copy(alpha = 0.45f)) {
                    SectionHeader(
                        icon = Icons.Filled.Build,
                        title = stringResource(R.string.device_ndk_title),
                        badge = if (telemetry.nativeSvtAv1Loaded) {
                            telemetry.nativeSvtAv1Version ?: "4.3.1"
                        } else {
                            "NDK Ready"
                        },
                        tint = svtTint
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (telemetry.nativeSvtAv1Loaded) {
                            "کتابخانه بومی libsvtav1_jni.so با موفقیت بارگذاری شده است (نسخه ${telemetry.nativeSvtAv1Version})."
                        } else {
                            "فایل‌های CMakeLists.txt و svtav1_jni.cpp (با بهینه‌سازی MOBILE_BUILD و پرچم‌های armv8.2-a+dotprod+fp16 برای اسنپدراگون ۸۶۵) داخل پروژه قرار دارند. پس از خروجی گرفتن پروژه (Export ZIP)، با اجرای دو دستور زیر کتابخانه بومی SVT-AV1 4.3.1 کامپایل و به‌طور خودکار فعال می‌شود:"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = SvtAv1NativeBridge.ndkCloneCommand,
                                style = MonoCodeStyle,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .padding(12.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onCopyNdkCommand(SvtAv1NativeBridge.ndkCloneCommand) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("copy_ndk_command_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("کپی دستورات کامپایل NDK")
                    }
                }
            }

            // 4. Real MediaCodecList Video Encoders
            item {
                StudioCard {
                    SectionHeader(
                        icon = Icons.Filled.DeveloperBoard,
                        title = stringResource(R.string.device_codecs_title),
                        badge = "${telemetry.videoEncoders.size}",
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(Modifier.height(10.dp))
                    if (telemetry.videoEncoders.isEmpty()) {
                        Text(
                            text = "انکودری در این محیط گزارش نشد.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            telemetry.videoEncoders.forEachIndexed { idx, codec ->
                                if (idx > 0) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = codec.name,
                                                style = MonoMetricStyle.copy(fontSize = 12.sp),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = codec.mimeType,
                                                style = MonoMetricStyle.copy(
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Normal
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    MonoBadge(
                                        text = if (codec.isHardwareAccelerated) "HW" else "SW",
                                        color = if (codec.isHardwareAccelerated) EmeraldSuccess
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(12.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                text = value,
                style = MonoMetricStyle.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
