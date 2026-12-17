package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AudioPlayerState
import com.example.domain.model.GeneratedAudioResult
import com.example.ui.theme.AzurePulse
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioWarning
import com.example.ui.theme.WaveformCyan
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioAudioPlayerCard(
    audioResult: GeneratedAudioResult?,
    playerState: AudioPlayerState,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onDownloadMp3: () -> Unit,
    onOpenSrt: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalMs = playerState.durationMs.takeIf { it > 0L } ?: audioResult?.durationMs ?: 0L
    val currentMs = playerState.currentPositionMs.coerceIn(0L, totalMs.coerceAtLeast(1L))
    val progress = if (totalMs > 0L) (currentMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) else 0f
    val peaks = audioResult?.waveformPeaks ?: List(48) { 0.25f }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, StudioOutline),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playerState.activeTitle.ifBlank { audioResult?.title ?: "অডিও প্লেয়ার" },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (audioResult != null) {
                        Text(
                            text = "${audioResult.voiceNameBn} • ${audioResult.languageLabelBn}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (audioResult?.isPlaceholderDemo == true) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StudioWarning.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, StudioWarning.copy(alpha = 0.4f)),
                    ) {
                        Text(
                            text = "নমুনা মোড",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioWarning,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (audioResult?.isPlaceholderDemo == true) {
                Text(
                    text = audioResult.demoNoticeBn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioWarning,
                )
            }

            // Interactive Waveform Visualization
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioSurfaceHigh)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                val activeBrush = Brush.verticalGradient(listOf(WaveformCyan, ElectricViolet))
                val inactiveColor = StudioOutline
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .pointerInput(totalMs) {
                            detectTapGestures { offset ->
                                if (totalMs > 0L && size.width > 0) {
                                    val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    onSeekTo((fraction * totalMs).toLong())
                                }
                            }
                        },
                ) {
                    val count = peaks.size.coerceAtLeast(1)
                    val slotWidth = size.width / count
                    val barWidth = (slotWidth * 0.58f).coerceAtLeast(2f)
                    val centerY = size.height / 2f
                    peaks.forEachIndexed { idx, amp ->
                        val barFraction = idx.toFloat() / count.toFloat()
                        val barHeight = (amp * size.height).coerceAtLeast(6f)
                        val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                        val y = centerY - barHeight / 2f
                        if (barFraction <= progress) {
                            drawRoundRect(
                                brush = activeBrush,
                                topLeft = Offset(x, y),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                            )
                        } else {
                            drawRoundRect(
                                color = inactiveColor,
                                topLeft = Offset(x, y),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                            )
                        }
                    }
                }
            }

            // Seek Slider & Timecodes
            Column {
                Slider(
                    value = progress,
                    onValueChange = { frac ->
                        if (totalMs > 0L) onSeekTo((frac * totalMs).toLong())
                    },
                    enabled = playerState.isPrepared,
                    colors = SliderDefaults.colors(
                        thumbColor = WaveformCyan,
                        activeTrackColor = ElectricViolet,
                        inactiveTrackColor = StudioOutline,
                    ),
                    modifier = Modifier.testTag("audio_seek_slider"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatDurationMs(currentMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatDurationMs(totalMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Transport Controls (48dp+ touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onTogglePlayPause,
                        enabled = playerState.isPrepared,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = ElectricViolet,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .testTag("play_pause_button"),
                    ) {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(
                                if (playerState.isPlaying) R.string.cd_pause_audio else R.string.cd_play_audio
                            ),
                            modifier = Modifier.size(26.dp),
                        )
                    }

                    IconButton(
                        onClick = onStop,
                        enabled = playerState.isPrepared,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = StudioSurfaceHigh,
                        ),
                        modifier = Modifier.testTag("stop_audio_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = stringResource(R.string.cd_stop_audio),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                // Volume Control
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.width(150.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "ভলিউম",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Slider(
                        value = playerState.volume,
                        onValueChange = onVolumeChange,
                        colors = SliderDefaults.colors(
                            thumbColor = AzurePulse,
                            activeTrackColor = AzurePulse,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Playback Speed Chips (0.5x to 2.0x)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speedOption ->
                    val selected = kotlin.math.abs(playerState.playbackSpeed - speedOption) < 0.04f
                    FilterChip(
                        selected = selected,
                        onClick = { onSpeedChange(speedOption) },
                        label = {
                            Text(
                                text = "${speedOption}x",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricViolet.copy(alpha = 0.28f),
                            selectedLabelColor = WaveformCyan,
                        ),
                    )
                }
            }

            // Download MP3 & Generate SRT Actions
            if (audioResult != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onDownloadMp3,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("download_mp3_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = AzurePulse),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = stringResource(R.string.cd_download_mp3),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("MP3 ডাউনলোড")
                    }

                    OutlinedButton(
                        onClick = onOpenSrt,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("generate_srt_button"),
                        border = BorderStroke(1.dp, ElectricViolet),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Subtitles,
                            contentDescription = stringResource(R.string.cd_generate_srt),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("SRT সাবটাইটেল")
                    }
                }
            }

            playerState.errorMessageBn?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", min, sec)
}
