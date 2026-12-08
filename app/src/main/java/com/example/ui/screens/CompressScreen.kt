package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.SvtAv1CommandBuilder
import com.example.model.CompressionEstimate
import com.example.model.CompressionJobRecord
import com.example.model.CompressionState
import com.example.model.DefaultS20FePresets
import com.example.model.DeviceTelemetry
import com.example.model.PresetProfile
import com.example.model.SvtAv1Config
import com.example.model.VideoMetadata
import com.example.model.formatBytes
import com.example.model.formatDuration
import com.example.ui.components.MetricPill
import com.example.ui.components.MonoBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusDot
import com.example.ui.components.StudioCard
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoMetricStyle
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CompressScreen(
    telemetry: DeviceTelemetry,
    config: SvtAv1Config,
    customPresets: List<PresetProfile>,
    activePresetId: String?,
    selectedVideo: VideoMetadata?,
    isProbing: Boolean,
    probeError: String?,
    estimate: CompressionEstimate?,
    compressionState: CompressionState,
    onPickVideo: () -> Unit,
    onClearVideo: () -> Unit,
    onSelectPreset: (PresetProfile) -> Unit,
    onStartCompression: () -> Unit,
    onCancelCompression: () -> Unit,
    onDismissResult: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDeviceTab: () -> Unit,
    onCopyCli: (String) -> Unit,
    onPlayUri: (String) -> Unit,
    onShareUri: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isRunning = compressionState is CompressionState.Running ||
        compressionState is CompressionState.Preparing

    val allPresets = remember(customPresets) { customPresets + DefaultS20FePresets.all }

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
            // 1. Engine & Device Status Strip
            item {
                EngineStatusBanner(
                    telemetry = telemetry,
                    onClick = onOpenDeviceTab
                )
            }

            // 2. Video Picker / Selected Video Card
            item {
                if (selectedVideo == null) {
                    EmptyVideoDropCard(
                        isProbing = isProbing,
                        probeError = probeError,
                        onPickVideo = onPickVideo
                    )
                } else {
                    SelectedVideoCard(
                        video = selectedVideo,
                        estimate = estimate,
                        config = config,
                        telemetry = telemetry,
                        isRunning = isRunning,
                        onChangeVideo = onPickVideo,
                        onClearVideo = onClearVideo
                    )
                }
            }

            // 3. Active Compression Progress / Completed / Error State
            item {
                AnimatedVisibility(
                    visible = compressionState !is CompressionState.Idle,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    when (compressionState) {
                        is CompressionState.Preparing -> PreparingCard(onCancel = onCancelCompression)
                        is CompressionState.Running -> RunningProgressCard(
                            state = compressionState,
                            onCancel = onCancelCompression
                        )
                        is CompressionState.Completed -> CompletedResultCard(
                            record = compressionState.record,
                            onPlay = { onPlayUri(compressionState.record.outputUriString) },
                            onShare = {
                                onShareUri(
                                    compressionState.record.outputUriString,
                                    compressionState.record.outputName
                                )
                            },
                            onDismiss = onDismissResult
                        )
                        is CompressionState.Error -> ErrorStatusCard(
                            message = compressionState.messageFa,
                            onDismiss = onDismissResult
                        )
                        is CompressionState.Cancelled -> ErrorStatusCard(
                            message = "عملیات فشرده‌سازی توسط کاربر لغو شد.",
                            isWarning = true,
                            onDismiss = onDismissResult
                        )
                        is CompressionState.Idle -> Unit
                    }
                }
            }

            // 4. Quick Presets tuned for Snapdragon 865 / S20 FE 5G
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        icon = Icons.Outlined.Memory,
                        title = stringResource(R.string.quick_presets_title),
                        badge = "v4.3.1"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        allPresets.forEach { profile ->
                            PresetQuickCard(
                                profile = profile,
                                selected = profile.id == activePresetId,
                                enabled = !isRunning,
                                onClick = { onSelectPreset(profile) }
                            )
                        }
                    }
                }
            }

            // 5. Active Codec Summary & Fast Actions
            item {
                ActiveConfigSummaryCard(
                    config = config,
                    telemetry = telemetry,
                    selectedVideoName = selectedVideo?.displayName ?: "input.mp4",
                    onOpenSettings = onOpenSettings,
                    onCopyCli = onCopyCli
                )
            }

            // 6. Primary Start Button
            item {
                Button(
                    onClick = onStartCompression,
                    enabled = selectedVideo != null && !isRunning && !isProbing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("start_compress_button"),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Compress,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (isRunning) {
                            stringResource(R.string.compressing_title)
                        } else {
                            stringResource(R.string.start_compress)
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun EngineStatusBanner(
    telemetry: DeviceTelemetry,
    onClick: () -> Unit
) {
    val accent = when {
        telemetry.nativeSvtAv1Loaded -> EmeraldSuccess
        telemetry.hasSystemAv1Encoder -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.secondary
    }
    val thermalColor = when {
        telemetry.thermalStatusCode >= 3 -> MaterialTheme.colorScheme.error
        telemetry.thermalStatusCode == 2 -> MaterialTheme.colorScheme.secondary
        else -> EmeraldSuccess
    }
    val title = when {
        telemetry.nativeSvtAv1Loaded -> stringResource(R.string.engine_native_ready)
        telemetry.hasSystemAv1Encoder -> stringResource(R.string.engine_av1_system)
        else -> stringResource(R.string.engine_media3_fallback)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag("engine_status_banner"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            accent.copy(alpha = 0.12f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    StatusDot(color = accent)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Thermostat,
                        contentDescription = null,
                        tint = thermalColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "${"%.0f".format(telemetry.batteryTempC)}°C",
                            style = MonoMetricStyle.copy(fontSize = 12.sp),
                            color = thermalColor
                        )
                    }
                }
            }

            if (!telemetry.nativeSvtAv1Loaded && !telemetry.hasSystemAv1Encoder) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.engine_s20fe_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyVideoDropCard(
    isProbing: Boolean,
    probeError: String?,
    onPickVideo: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .clickable(enabled = !isProbing, onClick = onPickVideo)
            .testTag("pick_video_card"),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, primary.copy(alpha = 0.35f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
        ) {
            // Subtle atmospheric signal waveform canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val barCount = 34
                val step = size.width / barCount
                val midY = size.height * 0.56f
                for (i in 0 until barCount) {
                    val norm = i.toFloat() / barCount
                    val amp = (0.2f + 0.8f * kotlin.math.abs(sin(norm * Math.PI * 3.0).toFloat())) *
                        (1f - kotlin.math.abs(norm - 0.5f) * 1.4f).coerceAtLeast(0.15f)
                    val h = size.height * 0.34f * amp
                    val color = when {
                        i % 9 == 0 -> secondary.copy(alpha = 0.14f)
                        i % 3 == 0 -> tertiary.copy(alpha = 0.10f)
                        else -> primary.copy(alpha = 0.10f)
                    }
                    drawLine(
                        color = color,
                        start = Offset(i * step + step / 2f, midY - h),
                        end = Offset(i * step + step / 2f, midY + h),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(22.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    primary.copy(alpha = 0.24f),
                                    tertiary.copy(alpha = 0.16f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isProbing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.5.dp,
                            color = primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.VideoLibrary,
                            contentDescription = stringResource(R.string.pick_video_button),
                            tint = primary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.pick_video_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = probeError ?: stringResource(R.string.pick_video_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (probeError != null) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
                Spacer(Modifier.height(14.dp))
                FilledTonalButton(
                    onClick = onPickVideo,
                    enabled = !isProbing,
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("pick_video_button")
                ) {
                    Icon(Icons.Filled.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.pick_video_button))
                }
            }
        }
    }
}

@Composable
private fun SelectedVideoCard(
    video: VideoMetadata,
    estimate: CompressionEstimate?,
    config: SvtAv1Config,
    telemetry: DeviceTelemetry,
    isRunning: Boolean,
    onChangeVideo: () -> Unit,
    onClearVideo: () -> Unit
) {
    val effectiveMime = SvtAv1CommandBuilder.resolveEffectiveMime(
        target = config.targetCodec,
        hasSystemAv1 = telemetry.hasSystemAv1Encoder,
        hasNativeSvt = telemetry.nativeSvtAv1Loaded
    )
    val codecShort = when (effectiveMime) {
        "video/av01" -> "AV1"
        "video/hevc" -> "HEVC"
        else -> "H.264"
    }

    StudioCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(108.dp)
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (video.thumbnail != null) {
                    Image(
                        bitmap = video.thumbnail.asImageBitmap(),
                        contentDescription = video.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.VideoFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.75f)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = formatDuration(video.durationMs),
                            style = MonoMetricStyle.copy(fontSize = 10.sp),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = "${video.resolutionLabel} · ${"%.0f".format(video.frameRate)} fps · ${video.mimeType.substringAfter('/')}",
                        style = MonoMetricStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Normal),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MonoBadge(text = formatBytes(video.sizeBytes), color = MaterialTheme.colorScheme.tertiary)
                    MonoBadge(text = "→ $codecShort", color = MaterialTheme.colorScheme.primary)
                }
            }

            if (!isRunning) {
                IconButton(
                    onClick = onClearVideo,
                    modifier = Modifier.testTag("clear_video_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "حذف ویدیو انتخاب‌شده",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (estimate != null) {
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricPill(
                    label = stringResource(R.string.estimated_output),
                    value = formatBytes(estimate.estimatedOutputBytes),
                    valueColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = stringResource(R.string.estimated_savings),
                    value = if (estimate.estimatedSavingsPercent >= 0) {
                        "-${estimate.estimatedSavingsPercent}%"
                    } else {
                        "+${-estimate.estimatedSavingsPercent}%"
                    },
                    valueColor = if (estimate.estimatedSavingsPercent > 0) EmeraldSuccess
                    else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = "بیت‌ریت هدف",
                    value = "${estimate.estimatedVideoBitrateKbps}k",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (!isRunning) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onChangeVideo,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .testTag("change_video_button"),
                shape = MaterialTheme.shapes.small
            ) {
                Icon(Icons.Outlined.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.change_video_button))
            }
        }
    }
}

@Composable
private fun PreparingCard(onCancel: () -> Unit) {
    StudioCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "در حال آماده‌سازی انکودر و بررسی ترک‌ها…",
                    style = MaterialTheme.typography.titleSmall
                )
            }
            IconButton(onClick = onCancel, modifier = Modifier.testTag("cancel_prepare_button")) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cancel_compress))
            }
        }
    }
}

@Composable
private fun RunningProgressCard(
    state: CompressionState.Running,
    onCancel: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = state.progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "compress_progress"
    )
    val pct = (animatedProgress * 100f).roundToInt()

    StudioCard(
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.compressing_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = state.activeEngineLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = "$pct%",
                    style = MonoMetricStyle.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(99.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricPill(
                label = "زمان سپری‌شده",
                value = formatDuration(state.elapsedMs),
                modifier = Modifier.weight(1f)
            )
            MetricPill(
                label = "زمان باقی‌مانده",
                value = state.etaMs?.let { formatDuration(it) } ?: "--:--",
                modifier = Modifier.weight(1f)
            )
        }

        if (state.thermalWarningFa != null) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Thermostat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = state.thermalWarningFa,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = onCancel,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .testTag("cancel_compress_button"),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
        ) {
            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.cancel_compress))
        }
    }
}

@Composable
private fun CompletedResultCard(
    record: CompressionJobRecord,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    StudioCard(
        containerColor = EmeraldSuccess.copy(alpha = 0.10f),
        borderColor = EmeraldSuccess.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = EmeraldSuccess,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.compression_done),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldSuccess
                    )
                    Text(
                        text = stringResource(R.string.saved_to_gallery),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "بستن")
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricPill(
                label = "حجم قبل",
                value = formatBytes(record.inputSizeBytes),
                modifier = Modifier.weight(1f)
            )
            MetricPill(
                label = "حجم بعد",
                value = formatBytes(record.outputSizeBytes),
                valueColor = EmeraldSuccess,
                modifier = Modifier.weight(1f)
            )
            MetricPill(
                label = "کاهش حجم",
                value = if (record.savingsPercent >= 0) "-${record.savingsPercent}%" else "+${-record.savingsPercent}%",
                valueColor = EmeraldSuccess,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onPlay,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("play_result_button"),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess, contentColor = Color.Black)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_play))
            }
            OutlinedButton(
                onClick = onShare,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("share_result_button")
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_share))
            }
        }
    }
}

@Composable
private fun ErrorStatusCard(
    message: String,
    isWarning: Boolean = false,
    onDismiss: () -> Unit
) {
    val tint = if (isWarning) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
    StudioCard(
        containerColor = tint.copy(alpha = 0.10f),
        borderColor = tint.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = tint)
            Spacer(Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "بستن")
            }
        }
    }
}

@Composable
private fun PresetQuickCard(
    profile: PresetProfile,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val border = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    else MaterialTheme.colorScheme.surface

    Surface(
        modifier = Modifier
            .width(164.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("preset_card_${profile.id}"),
        shape = MaterialTheme.shapes.medium,
        color = bg,
        border = BorderStroke(if (selected) 1.6.dp else 1.dp, border)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MonoBadge(
                    text = profile.badge,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                )
                if (!profile.isBuiltIn) {
                    Text(
                        text = "شخصی",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = profile.nameFa,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = profile.subtitleFa,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActiveConfigSummaryCard(
    config: SvtAv1Config,
    telemetry: DeviceTelemetry,
    selectedVideoName: String,
    onOpenSettings: () -> Unit,
    onCopyCli: (String) -> Unit
) {
    val fgsLabel = when (config.filmGrainMode) {
        com.example.model.FilmGrainMode.OFF -> "Off"
        com.example.model.FilmGrainMode.AUTO_V431 -> "Auto(-1)"
        com.example.model.FilmGrainMode.MANUAL -> "Lvl ${config.filmGrainLevel}"
    }
    StudioCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SectionHeader(
                icon = Icons.Filled.Tune,
                title = "تنظیمات فعال SVT-AV1",
                modifier = Modifier.weight(1f)
            )
            MonoBadge(
                text = if (telemetry.nativeSvtAv1Loaded) "JNI 4.3.1" else config.targetCodec.shortCode,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricPill(label = "Preset", value = "${config.preset}", modifier = Modifier.weight(1f))
            MetricPill(label = "CRF", value = config.formattedCrf, modifier = Modifier.weight(1f))
            MetricPill(label = "عمق رنگ", value = "${config.bitDepth.bits}b", modifier = Modifier.weight(1f))
            MetricPill(label = "Grain", value = fgsLabel, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("open_codec_settings_button")
            ) {
                Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("تنظیمات کامل")
            }
            OutlinedButton(
                onClick = {
                    val cmd = SvtAv1CommandBuilder.buildFfmpegCommand(config, selectedVideoName)
                    onCopyCli(cmd)
                },
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("copy_cli_quick_button")
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_copy_cli))
            }
        }
    }
}
