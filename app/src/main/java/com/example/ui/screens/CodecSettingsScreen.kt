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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VideoSettings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.SvtAv1CommandBuilder
import com.example.model.AudioCodecOption
import com.example.model.BitDepth
import com.example.model.ContainerFormat
import com.example.model.DeviceTelemetry
import com.example.model.FilmGrainMode
import com.example.model.FpsCap
import com.example.model.PresetProfile
import com.example.model.RateControlMode
import com.example.model.ResolutionCap
import com.example.model.SvtAv1Config
import com.example.model.SvtTune
import com.example.model.TargetCodec
import com.example.ui.components.MonoBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioCard
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.MonoMetricStyle
import kotlin.math.roundToInt

@Composable
fun CodecSettingsScreen(
    config: SvtAv1Config,
    telemetry: DeviceTelemetry,
    customPresets: List<PresetProfile>,
    selectedVideoName: String,
    onUpdateConfig: ((SvtAv1Config) -> SvtAv1Config) -> Unit,
    onResetDefaults: () -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onApplyPreset: (PresetProfile) -> Unit,
    onCopyCli: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }
    var useEncAppCli by remember { mutableStateOf(false) }

    val cliCommand = remember(config, selectedVideoName, useEncAppCli) {
        if (useEncAppCli) {
            SvtAv1CommandBuilder.buildSvtEncAppCommand(config, selectedVideoName)
        } else {
            SvtAv1CommandBuilder.buildFfmpegCommand(config, selectedVideoName)
        }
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
            // Top actions: Save custom profile + Reset S20 FE defaults
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showSaveDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("save_profile_button")
                    ) {
                        Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.save_profile))
                    }
                    OutlinedButton(
                        onClick = onResetDefaults,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("reset_defaults_button")
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.reset_defaults), maxLines = 1)
                    }
                }
            }

            // User-saved custom presets strip (if any)
            if (customPresets.isNotEmpty()) {
                item {
                    StudioCard {
                        Text(
                            text = "پروفایل‌های شخصی شما",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            customPresets.forEach { preset ->
                                Surface(
                                    onClick = { onApplyPreset(preset) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(preset.nameFa, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                preset.subtitleFa,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteCustomPreset(preset.id) }) {
                                            Icon(
                                                Icons.Filled.DeleteOutline,
                                                contentDescription = "حذف پروفایل",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1. Engine & Output Codec
            item {
                StudioCard {
                    SectionHeader(
                        icon = Icons.Filled.VideoSettings,
                        title = stringResource(R.string.section_engine_title),
                        badge = config.targetCodec.shortCode
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TargetCodec.entries.forEach { codec ->
                            val disabledSystemAv1 = codec == TargetCodec.SYSTEM_AV1 && !telemetry.hasSystemAv1Encoder
                            FilterChip(
                                selected = config.targetCodec == codec,
                                onClick = {
                                    onUpdateConfig { it.copy(targetCodec = codec) }
                                },
                                label = {
                                    Text(
                                        if (disabledSystemAv1) "${codec.shortCode} (جایگزین HEVC)"
                                        else codec.labelFa
                                    )
                                },
                                modifier = Modifier.testTag("codec_chip_${codec.name.lowercase()}")
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = config.targetCodec.descriptionFa,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 2. Speed Preset & Quarter-Step CRF (SVT-AV1 4.3.1)
            item {
                StudioCard {
                    SectionHeader(
                        icon = Icons.Filled.Speed,
                        title = stringResource(R.string.section_rate_title),
                        badge = "P${config.preset}"
                    )
                    Spacer(Modifier.height(12.dp))

                    // Preset Slider (-1..13)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("سرعت انکود (--preset)", style = MaterialTheme.typography.labelLarge)
                        MonoBadge(text = "${config.preset} · -1..13")
                    }
                    Slider(
                        value = config.preset.toFloat(),
                        onValueChange = { v ->
                            onUpdateConfig { it.copy(preset = v.roundToInt().coerceIn(-1, 13)) }
                        },
                        valueRange = -1f..13f,
                        steps = 13,
                        modifier = Modifier.testTag("preset_slider")
                    )
                    Text(
                        text = config.presetSpeedLabelFa(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(Modifier.height(14.dp))
                    Text("حالت کنترل نرخ بیت (--rc)", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RateControlMode.entries.forEach { mode ->
                            FilterChip(
                                selected = config.rateControlMode == mode,
                                onClick = { onUpdateConfig { it.copy(rateControlMode = mode) } },
                                label = { Text(mode.labelFa) }
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    if (config.rateControlMode == RateControlMode.CRF) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("کیفیت CRF (گام ۰.۲۵ نسخه ۴.۳.۱)", style = MaterialTheme.typography.labelLarge)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        onUpdateConfig {
                                            it.copy(crf = (it.crf - 0.25f).coerceIn(16f, 63f))
                                        }
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("crf_minus_button")
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "کاهش CRF")
                                }
                                MonoBadge(text = "CRF ${config.formattedCrf}")
                                IconButton(
                                    onClick = {
                                        onUpdateConfig {
                                            it.copy(crf = (it.crf + 0.25f).coerceIn(16f, 63f))
                                        }
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("crf_plus_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "افزایش CRF")
                                }
                            }
                        }
                        Slider(
                            value = config.crf,
                            onValueChange = { v ->
                                val quarter = (v * 4f).roundToInt() / 4f
                                onUpdateConfig { it.copy(crf = quarter.coerceIn(16f, 63f)) }
                            },
                            valueRange = 16f..63f,
                            modifier = Modifier.testTag("crf_slider")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("۱۶ · کیفیت بسیار بالا", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("۶۳ · کمترین حجم", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("بیت‌ریت هدف (--tbr)", style = MaterialTheme.typography.labelLarge)
                            MonoBadge(text = "${config.targetBitrateKbps} kbps")
                        }
                        Slider(
                            value = config.targetBitrateKbps.toFloat(),
                            onValueChange = { v ->
                                val snapped = ((v / 250f).roundToInt() * 250).coerceIn(500, 20000)
                                onUpdateConfig { it.copy(targetBitrateKbps = snapped) }
                            },
                            valueRange = 500f..20000f,
                            modifier = Modifier.testTag("bitrate_slider")
                        )
                    }
                }
            }

            // 3. SVT-AV1 v4.3.1 Film Grain Synthesis
            item {
                StudioCard {
                    SectionHeader(
                        icon = Icons.Filled.Grain,
                        title = stringResource(R.string.section_fgs_title),
                        badge = "NEW 4.3.1",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilmGrainMode.entries.forEach { mode ->
                            FilterChip(
                                selected = config.filmGrainMode == mode,
                                onClick = { onUpdateConfig { it.copy(filmGrainMode = mode) } },
                                label = { Text(mode.labelFa) }
                            )
                        }
                    }

                    if (config.filmGrainMode == FilmGrainMode.AUTO_V431) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("ضریب دامنه گرین (--fgs-multiplier)", style = MaterialTheme.typography.labelLarge)
                            MonoBadge(
                                text = "%.2f×".format(config.fgsMultiplier),
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Slider(
                            value = config.fgsMultiplier,
                            onValueChange = { v ->
                                val snapped = (v * 20f).roundToInt() / 20f
                                onUpdateConfig { it.copy(fgsMultiplier = snapped.coerceIn(0f, 2f)) }
                            },
                            valueRange = 0f..2f
                        )
                    }

                    if (config.filmGrainMode == FilmGrainMode.MANUAL) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("شدت گرین (--film-grain)", style = MaterialTheme.typography.labelLarge)
                            MonoBadge(
                                text = "${config.filmGrainLevel}",
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Slider(
                            value = config.filmGrainLevel.toFloat(),
                            onValueChange = { v ->
                                onUpdateConfig { it.copy(filmGrainLevel = v.roundToInt().coerceIn(1, 50)) }
                            },
                            valueRange = 1f..50f
                        )
                    }

                    if (config.filmGrainMode != FilmGrainMode.OFF) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("حذف نویز قبل از گرین (--film-grain-denoise)", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "برای ویدیوهای کم‌نور موبایل مفید است اما کمی جزئیات را نرم می‌کند.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = config.filmGrainDenoise,
                                onCheckedChange = { checked ->
                                    onUpdateConfig { it.copy(filmGrainDenoise = checked) }
                                }
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("توالی ضدتکرار (--fgs-seed -1)", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = config.fgsSeed == -1,
                                onCheckedChange = { autoSeed ->
                                    onUpdateConfig { it.copy(fgsSeed = if (autoSeed) -1 else 42) }
                                }
                            )
                        }
                    }
                }
            }

            // 4. Video, Color, Tune, Resolution & FPS
            item {
                StudioCard {
                    SectionHeader(
                        icon = Icons.Filled.HighQuality,
                        title = stringResource(R.string.section_video_title),
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(Modifier.height(10.dp))

                    Text("عمق رنگ (--input-depth)", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BitDepth.entries.forEach { bd ->
                            FilterChip(
                                selected = config.bitDepth == bd,
                                onClick = { onUpdateConfig { it.copy(bitDepth = bd) } },
                                label = { Text(bd.labelFa) }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("معیار بهینه‌سازی (--tune)", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SvtTune.entries.forEach { tune ->
                            FilterChip(
                                selected = config.tune == tune,
                                onClick = { onUpdateConfig { it.copy(tune = tune) } },
                                label = { Text(tune.labelFa) }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("سقف رزولوشن خروجی", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ResolutionCap.entries.forEach { res ->
                            FilterChip(
                                selected = config.resolutionCap == res,
                                onClick = { onUpdateConfig { it.copy(resolutionCap = res) } },
                                label = { Text(res.shortLabel) }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("سقف نرخ فریم (FPS)", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FpsCap.entries.forEach { fps ->
                            FilterChip(
                                selected = config.fpsCap == fps,
                                onClick = { onUpdateConfig { it.copy(fpsCap = fps) } },
                                label = { Text(fps.labelFa) }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("فاصله کلیدفریم (--keyint)", style = MaterialTheme.typography.labelLarge)
                        MonoBadge(
                            text = if (config.keyintSeconds == 0) "Auto (-1)" else "${config.keyintSeconds}s",
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Slider(
                        value = config.keyintSeconds.toFloat(),
                        onValueChange = { v ->
                            onUpdateConfig { it.copy(keyintSeconds = v.roundToInt().coerceIn(0, 15)) }
                        },
                        valueRange = 0f..15f,
                        steps = 14
                    )
                }
            }

            // 5. Snapdragon 865 / Threading & Thermal Guard
            item {
                StudioCard {
                    SectionHeader(
                        icon = Icons.Filled.Memory,
                        title = stringResource(R.string.section_s865_title),
                        badge = "LP ${config.logicalProcessors}"
                    )
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("تعداد رشته‌های پردازشی (--lp)", style = MaterialTheme.typography.labelLarge)
                        MonoBadge(text = "${config.logicalProcessors} / 8 هسته")
                    }
                    Slider(
                        value = config.logicalProcessors.toFloat(),
                        onValueChange = { v ->
                            onUpdateConfig { it.copy(logicalProcessors = v.roundToInt().coerceIn(2, 8)) }
                        },
                        valueRange = 2f..8f,
                        steps = 5
                    )
                    Text(
                        text = "برای Galaxy S20 FE 5G (اسنپدراگون ۸۶۵) مقدار ۶ تعادل ایده‌آل بین سرعت و جلوگیری از داغ شدن است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("پخش سریع‌تر (--fast-decode)", style = MaterialTheme.typography.labelLarge)
                        MonoBadge(text = "${config.fastDecode}")
                    }
                    Slider(
                        value = config.fastDecode.toFloat(),
                        onValueChange = { v ->
                            onUpdateConfig { it.copy(fastDecode = v.roundToInt().coerceIn(0, 3)) }
                        },
                        valueRange = 0f..3f,
                        steps = 2
                    )

                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Tile Cols", style = MaterialTheme.typography.labelMedium)
                                Text("${config.tileCols}", style = MonoMetricStyle)
                            }
                            Slider(
                                value = config.tileCols.toFloat(),
                                onValueChange = { v ->
                                    onUpdateConfig { it.copy(tileCols = v.roundToInt().coerceIn(0, 3)) }
                                },
                                valueRange = 0f..3f,
                                steps = 2
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Tile Rows", style = MaterialTheme.typography.labelMedium)
                                Text("${config.tileRows}", style = MonoMetricStyle)
                            }
                            Slider(
                                value = config.tileRows.toFloat(),
                                onValueChange = { v ->
                                    onUpdateConfig { it.copy(tileRows = v.roundToInt().coerceIn(0, 3)) }
                                },
                                valueRange = 0f..3f,
                                steps = 2
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("پایشگر حرارتی اندروید ۱۳", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "نمایش هشدار زنده هنگام رسیدن دمای گوشی به سطح متوسط یا بالا",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = config.enableThermalGuard,
                            onCheckedChange = { checked ->
                                onUpdateConfig { it.copy(enableThermalGuard = checked) }
                            }
                        )
                    }
                }
            }

            // 6. Audio & Container
            item {
                StudioCard {
                    SectionHeader(
                        icon = Icons.Filled.Audiotrack,
                        title = stringResource(R.string.section_audio_title)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AudioCodecOption.entries.forEach { a ->
                            FilterChip(
                                selected = config.audioCodec == a,
                                onClick = { onUpdateConfig { it.copy(audioCodec = a) } },
                                label = { Text(a.labelFa) }
                            )
                        }
                    }

                    if (config.audioCodec == AudioCodecOption.AAC || config.audioCodec == AudioCodecOption.OPUS) {
                        Spacer(Modifier.height(10.dp))
                        Text("بیت‌ریت صدا (CLI / خروجی)", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(64, 96, 128, 192).forEach { kbps ->
                                FilterChip(
                                    selected = config.audioBitrateKbps == kbps,
                                    onClick = { onUpdateConfig { it.copy(audioBitrateKbps = kbps) } },
                                    label = { Text("${kbps}k") }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Text("فرمت کانتینر (برای دستور CLI)", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ContainerFormat.entries.forEach { c ->
                            FilterChip(
                                selected = config.container == c,
                                onClick = { onUpdateConfig { it.copy(container = c) } },
                                label = { Text(c.label) }
                            )
                        }
                    }
                }
            }

            // 7. Live SVT-AV1 v4.3.1 CLI Command Preview
            item {
                StudioCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) {
                    SectionHeader(
                        icon = Icons.Filled.Terminal,
                        title = stringResource(R.string.section_cli_title),
                        badge = "v4.3.1"
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !useEncAppCli,
                            onClick = { useEncAppCli = false },
                            label = { Text("FFmpeg (libsvtav1)") }
                        )
                        FilterChip(
                            selected = useEncAppCli,
                            onClick = { useEncAppCli = true },
                            label = { Text("SvtAv1EncApp") }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.background,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = cliCommand,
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
                        onClick = { onCopyCli(cliCommand) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("copy_full_cli_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_copy_cli))
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text(stringResource(R.string.save_profile)) },
            text = {
                OutlinedTextField(
                    value = presetNameInput,
                    onValueChange = { presetNameInput = it },
                    placeholder = { Text(stringResource(R.string.profile_name_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (presetNameInput.isNotBlank()) {
                            onSaveCustomPreset(presetNameInput)
                            presetNameInput = ""
                            showSaveDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_save_profile_button")
                ) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
