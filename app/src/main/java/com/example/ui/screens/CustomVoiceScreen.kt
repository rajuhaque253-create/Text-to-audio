package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AudioPlayerState
import com.example.audio.RecordingState
import com.example.data.local.CustomVoiceEntity
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.AzurePulse
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioWarning
import com.example.ui.theme.WaveformCyan

@Composable
fun CustomVoiceScreen(
    recordingState: RecordingState,
    playerState: AudioPlayerState,
    customVoices: List<CustomVoiceEntity>,
    hasMicPermission: () -> Boolean,
    onStartRecording: () -> Unit,
    onStopAndSaveRecording: (name: String, consentConfirmed: Boolean) -> Unit,
    onImportAudioUri: (android.net.Uri, name: String, consentConfirmed: Boolean) -> Unit,
    onPlaySample: (CustomVoiceEntity) -> Unit,
    onStopPlayback: () -> Unit,
    onDeleteSample: (CustomVoiceEntity) -> Unit,
) {
    var sampleName by remember { mutableStateOf("") }
    var consentConfirmed by remember { mutableStateOf(false) }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            permissionDeniedNote = false
            onStartRecording()
        } else {
            permissionDeniedNote = true
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportAudioUri(uri, sampleName, consentConfirmed)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    text = "কাস্টম ভয়েস স্টুডিও",
                    style = MaterialTheme.typography.headlineMedium,
                )
            }

            // Honest Voice Cloning API Setup Notice
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = StudioWarning.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, StudioWarning.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudOff,
                            contentDescription = null,
                            tint = StudioWarning,
                            modifier = Modifier.size(24.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "ভয়েস ক্লোনিং ব্যাকএন্ড কনফিগার করা নেই",
                                style = MaterialTheme.typography.titleMedium,
                                color = StudioWarning,
                            )
                            Text(
                                text = "আপনি এখানে নিজের কণ্ঠস্বর রেকর্ড বা আপলোড করে স্থানীয়ভাবে (Local Playback) শুনতে পারবেন। তবে আসল AI ভয়েস ক্লোনিং ব্যবহার করতে সম্মতি-ভিত্তিক ভয়েস ক্লোনিং API ও সার্ভার কনফিগারেশন প্রয়োজন। সাধারণ ভয়েসকে কখনোই ক্লোনড ভয়েস হিসেবে দেখানো হয় না।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // Consent + Sample Recording / Upload Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, StudioOutline),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = "ভয়েস স্যাম্পল যোগ করুন",
                            style = MaterialTheme.typography.titleLarge,
                        )

                        OutlinedTextField(
                            value = sampleName,
                            onValueChange = { sampleName = it },
                            label = { Text("ভয়েস স্যাম্পলের নাম") },
                            placeholder = { Text("যেমন: আমার স্টুডিও ভয়েস") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_voice_name_input"),
                        )

                        // Explicit Ownership & Consent Checkbox
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = StudioSurfaceHigh,
                            border = BorderStroke(1.dp, StudioOutline),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = consentConfirmed,
                                    onCheckedChange = { consentConfirmed = it },
                                    modifier = Modifier.testTag("voice_consent_checkbox"),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "আমি নিশ্চিত করছি যে এই ভয়েসটি আমার নিজের অথবা আমার কাছে এটি ব্যবহারের বৈধ অনুমতি ও সম্মতি রয়েছে।",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }

                        if (!consentConfirmed) {
                            Text(
                                text = "রেকর্ড বা আপলোড করতে উপরের মালিকানা ও সম্মতির ঘরে টিক দিন।",
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioWarning,
                            )
                        }

                        // Live Recording Meter
                        if (recordingState.isRecording) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "রেকর্ডিং চলছে...",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = StudioError,
                                    )
                                    Text(
                                        text = formatDurationMs(recordingState.elapsedMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WaveformCyan,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { recordingState.liveLevel },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp)),
                                    color = StudioError,
                                    trackColor = StudioOutline,
                                )
                            }
                        }

                        if (permissionDeniedNote) {
                            Text(
                                text = "মাইক্রোফোন অনুমতি প্রত্যাখ্যাত হয়েছে। রেকর্ড করতে ডিভাইস সেটিংস থেকে মাইক্রোফোন অনুমতি দিন অথবা অডিও ফাইল আপলোড করুন।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }

                        recordingState.errorMessageBn?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (recordingState.isRecording) {
                                Button(
                                    onClick = { onStopAndSaveRecording(sampleName, consentConfirmed) },
                                    colors = ButtonDefaults.buttonColors(containerColor = StudioError),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("stop_recording_button"),
                                ) {
                                    Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("থামান ও সেভ")
                                }
                            } else {
                                Button(
                                    onClick = {
                                        if (hasMicPermission()) {
                                            permissionDeniedNote = false
                                            onStartRecording()
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    enabled = consentConfirmed,
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("start_recording_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Mic,
                                        contentDescription = stringResource(R.string.cd_record_mic),
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("ভয়েস রেকর্ড")
                                }
                            }

                            OutlinedButton(
                                onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                enabled = consentConfirmed && !recordingState.isRecording,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("upload_voice_button"),
                            ) {
                                Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp), tint = AzurePulse)
                                Spacer(Modifier.width(6.dp))
                                Text("অডিও আপলোড")
                            }
                        }
                    }
                }
            }

            // Saved Local Voice Samples
            item {
                Text(
                    text = "সংরক্ষিত স্থানীয় স্যাম্পল (${customVoices.size})",
                    style = MaterialTheme.typography.titleLarge,
                )
            }

            if (customVoices.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, StudioOutline),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = ElectricViolet)
                            Text(
                                text = "এখনও কোনো ভয়েস স্যাম্পল রেকর্ড বা আপলোড করা হয়নি।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(customVoices, key = { it.id }) { sample ->
                    val isPlayingThis = playerState.isPlaying && playerState.activeFilePath == sample.filePath
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, StudioOutline),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(sample.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${if (sample.sourceType == "RECORDED") "মাইক্রোফোন রেকর্ডিং" else "আপলোডকৃত ফাইল"} • ${formatDurationMs(sample.durationMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WaveformCyan,
                                )
                                Text(
                                    text = "অবস্থা: স্থানীয় প্লেব্যাক প্রস্তুত (ক্লোনিং API যুক্ত নয়)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        if (isPlayingThis) onStopPlayback() else onPlaySample(sample)
                                    },
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingThis) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                        contentDescription = if (isPlayingThis) "থামান" else "শুনুন",
                                        tint = ElectricViolet,
                                    )
                                }
                                IconButton(onClick = { onDeleteSample(sample) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "মুছুন",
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
}
