package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AudioPlayerState
import com.example.domain.model.GeneratedAudioResult
import com.example.ui.components.StudioAudioPlayerCard
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.AzurePulse
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioWarning
import com.example.ui.theme.WaveformCyan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    items: List<GeneratedAudioResult>,
    playerState: AudioPlayerState,
    activeAudioResult: GeneratedAudioResult?,
    onPlayItem: (GeneratedAudioResult) -> Unit,
    onTogglePlayPause: () -> Unit,
    onStopAudio: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onDownloadMp3: (GeneratedAudioResult) -> Unit,
    onOpenSrt: (GeneratedAudioResult) -> Unit,
    onDeleteItem: (GeneratedAudioResult) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<GeneratedAudioResult?>(null) }

    val filtered = remember(items, searchQuery) {
        if (searchQuery.isBlank()) items
        else items.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.sourceText.contains(searchQuery, ignoreCase = true) ||
                it.voiceNameBn.contains(searchQuery, ignoreCase = true) ||
                it.languageLabelBn.contains(searchQuery, ignoreCase = true)
        }
    }

    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    text = "অডিও ইতিহাস",
                    style = MaterialTheme.typography.headlineMedium,
                )
            }

            if (activeAudioResult != null && playerState.isPrepared) {
                item {
                    StudioAudioPlayerCard(
                        audioResult = activeAudioResult,
                        playerState = playerState,
                        onTogglePlayPause = onTogglePlayPause,
                        onStop = onStopAudio,
                        onSeekTo = onSeekTo,
                        onSpeedChange = onSpeedChange,
                        onVolumeChange = onVolumeChange,
                        onDownloadMp3 = { onDownloadMp3(activeAudioResult) },
                        onOpenSrt = { onOpenSrt(activeAudioResult) },
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    label = { Text("শিরোনাম, ভাষা বা ভয়েস খুঁজুন") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input"),
                )
            }

            if (filtered.isEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, StudioOutline),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = ElectricViolet,
                                modifier = Modifier.size(44.dp),
                            )
                            Text(
                                text = "এখনও কোনো অডিও সংরক্ষিত নেই",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "স্টুডিও ট্যাব থেকে লেখা দিয়ে অডিও তৈরি করলে সেটি স্বয়ংক্রিয়ভাবে এখানে সংরক্ষিত হবে।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, StudioOutline),
                        modifier = Modifier.testTag("history_item_${item.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${item.languageLabelBn} • ${item.voiceNameBn}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = WaveformCyan,
                                    )
                                    Text(
                                        text = "${dateFormatter.format(Date(item.createdAt))} • সময়কাল: ${formatDurationMs(item.durationMs)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (item.isPlaceholderDemo) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = StudioWarning.copy(alpha = 0.16f),
                                    ) {
                                        Text(
                                            text = "নমুনা",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StudioWarning,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }

                            Text(
                                text = item.sourceText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Button(
                                    onClick = { onPlayItem(item) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("চালান")
                                }
                                OutlinedButton(onClick = { onDownloadMp3(item) }) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp), tint = AzurePulse)
                                    Spacer(Modifier.width(4.dp))
                                    Text("MP3")
                                }
                                OutlinedButton(onClick = { onOpenSrt(item) }) {
                                    Icon(Icons.Filled.Subtitles, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("SRT")
                                }
                                IconButton(
                                    onClick = { pendingDelete = item },
                                    modifier = Modifier.testTag("delete_history_${item.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = stringResource(R.string.cd_delete_item),
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("ইতিহাস মুছে ফেলবেন?") },
            text = { Text("\"${target.title}\" এবং এর অডিও ফাইল স্থায়ীভাবে মুছে যাবে।") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteItem(target)
                        pendingDelete = null
                    }
                ) {
                    Text("মুছে ফেলুন", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("বাতিল")
                }
            },
        )
    }
}
