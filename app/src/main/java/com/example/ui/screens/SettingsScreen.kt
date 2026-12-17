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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.example.data.preferences.StudioSettings
import com.example.domain.model.AudioQuality
import com.example.domain.model.ExportFormat
import com.example.domain.model.SpeechLanguage
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioWarning
import com.example.ui.theme.WaveformCyan
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: StudioSettings,
    historyCount: Int,
    isLiveAiConfigured: Boolean,
    onDefaultLanguageChange: (SpeechLanguage) -> Unit,
    onDefaultQualityChange: (AudioQuality) -> Unit,
    onDefaultFormatChange: (ExportFormat) -> Unit,
    onDefaultSpeedChange: (Float) -> Unit,
    onAutoSrtChange: (Boolean) -> Unit,
    onClearAllHistory: () -> Unit,
) {
    var confirmClear by remember { mutableStateOf(false) }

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
                    text = "সেটিংস ও কনফিগারেশন",
                    style = MaterialTheme.typography.headlineMedium,
                )
            }

            // Default Studio Preferences (persisted via DataStore)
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = null, tint = ElectricViolet)
                            Text("ডিফল্ট স্টুডিও সেটিংস", style = MaterialTheme.typography.titleLarge)
                        }

                        Text("ডিফল্ট ভাষা", style = MaterialTheme.typography.labelMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                SpeechLanguage.BN_BD,
                                SpeechLanguage.BN_IN,
                                SpeechLanguage.EN_US,
                                SpeechLanguage.HI_IN,
                                SpeechLanguage.AR_SA,
                            ).forEach { lang ->
                                FilterChip(
                                    selected = settings.defaultLanguage == lang,
                                    onClick = { onDefaultLanguageChange(lang) },
                                    label = { Text(lang.labelBn) },
                                )
                            }
                        }

                        Text("ডিফল্ট অডিওর মান", style = MaterialTheme.typography.labelMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AudioQuality.entries.forEach { q ->
                                FilterChip(
                                    selected = settings.defaultQuality == q,
                                    onClick = { onDefaultQualityChange(q) },
                                    label = { Text(q.labelBn) },
                                )
                            }
                        }

                        Text("ডিফল্ট এক্সপোর্ট ফরম্যাট", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExportFormat.entries.forEach { fmt ->
                                FilterChip(
                                    selected = settings.defaultFormat == fmt,
                                    onClick = { onDefaultFormatChange(fmt) },
                                    label = { Text(fmt.labelBn) },
                                )
                            }
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("ডিফল্ট প্লেব্যাক গতি", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    text = "${((settings.defaultSpeed * 100).roundToInt() / 100f)}x",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WaveformCyan,
                                )
                            }
                            Slider(
                                value = settings.defaultSpeed,
                                onValueChange = onDefaultSpeedChange,
                                valueRange = 0.5f..2.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = WaveformCyan,
                                    activeTrackColor = ElectricViolet,
                                ),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("স্বয়ংক্রিয় SRT সাবটাইটেল তৈরি", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "অডিও তৈরির সাথে সাথেই প্রকৃত অংশ-সময়কাল অনুযায়ী SRT প্রস্তুত রাখবে।",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = settings.autoGenerateSrt,
                                onCheckedChange = onAutoSrtChange,
                                modifier = Modifier.testTag("auto_srt_switch"),
                            )
                        }
                    }
                }
            }

            // Security, Firebase AI Logic & Custom Voice API Setup Guide
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, StudioOutline),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = WaveformCyan)
                            Text("নিরাপত্তা ও API সেটআপ গাইড", style = MaterialTheme.typography.titleLarge)
                        }

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = StudioSurfaceHigh,
                            border = BorderStroke(1.dp, StudioOutline),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (isLiveAiConfigured) {
                                        "Firebase AI Logic সক্রিয় রয়েছে"
                                    } else {
                                        "Firebase AI Logic সংযুক্ত নয় (নমুনা/প্লেসহোল্ডার মোড)"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StudioWarning,
                                )
                                Text(
                                    text = "• AI Studio অ্যান্ড্রয়েড অ্যাপে Gemini ভয়েস জেনারেশন ব্যবহারের জন্য Firebase AI Logic ও App Check প্রয়োজন — কোনো API Key সরাসরি অ্যাপের ভেতর রাখা হয় না।\n" +
                                        "• Firebase সক্রিয় করলে gemini-3.1-flash-tts-preview মডেলের মাধ্যমে সরাসরি প্রাকৃতিক AI ভয়েস পাওয়া যাবে।\n" +
                                        "• কাস্টম ভয়েস ক্লোনিংয়ের জন্য একটি অনুমোদিত সার্ভার-সাইড এনভায়রনমেন্ট ভেরিয়েবল (যেমন VOICE_CLONE_API_URL ও VOICE_CLONE_API_KEY) সার্ভার প্রক্সিতে সেট করা আবশ্যক।",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Storage & History Management
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, StudioOutline),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("স্থানীয় স্টোরেজ ও ইতিহাস", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "বর্তমানে ডিভাইসের Room ডেটাবেজে $historyCount টি অডিও রেকর্ড সংরক্ষিত রয়েছে।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = { confirmClear = true },
                            enabled = historyCount > 0,
                            modifier = Modifier.testTag("clear_all_history_button"),
                        ) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(8.dp))
                            Text("সব ইতিহাস মুছে ফেলুন", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("সব অডিও ইতিহাস মুছবেন?") },
            text = { Text("ডিভাইসে সংরক্ষিত সব তৈরি করা অডিও ও ইতিহাস স্থায়ীভাবে মুছে যাবে।") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllHistory()
                        confirmClear = false
                    }
                ) {
                    Text("সব মুছুন", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text("বাতিল")
                }
            },
        )
    }
}
