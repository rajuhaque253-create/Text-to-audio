package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AudioPlayerState
import com.example.audio.TextChunker
import com.example.domain.model.AudioQuality
import com.example.domain.model.ExportFormat
import com.example.domain.model.SpeechLanguage
import com.example.domain.model.SpeechStyle
import com.example.domain.model.StudioVoiceCatalog
import com.example.domain.model.VoiceGender
import com.example.domain.model.VoiceProfile
import com.example.ui.components.StudioAudioPlayerCard
import com.example.ui.theme.AzurePulse
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSuccess
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioWarning
import com.example.ui.theme.WaveformCyan
import com.example.ui.viewmodel.GenerationUiState
import com.example.ui.viewmodel.StudioEditorState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioDashboardScreen(
    editorState: StudioEditorState,
    generationState: GenerationUiState,
    playerState: AudioPlayerState,
    historyCount: Int,
    isLiveAiConfigured: Boolean,
    aiStatusNoticeBn: String,
    onTitleChange: (String) -> Unit,
    onInputTextChange: (String) -> Unit,
    onPasteClick: () -> Unit,
    onSampleClick: () -> Unit,
    onClearClick: () -> Unit,
    onLanguageSelect: (SpeechLanguage) -> Unit,
    onGenderFilterSelect: (VoiceGender) -> Unit,
    onVoiceSelect: (VoiceProfile) -> Unit,
    onPreviewVoice: (VoiceProfile) -> Unit,
    onStyleSelect: (SpeechStyle) -> Unit,
    onQualitySelect: (AudioQuality) -> Unit,
    onFormatSelect: (ExportFormat) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onGenerateClick: () -> Unit,
    onCancelGenerateClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onStopAudio: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onDownloadMp3: (String, String) -> Unit,
    onOpenSrt: () -> Unit,
    onDismissBanners: () -> Unit,
) {
    val chunkCount = remember(editorState.inputText) {
        TextChunker.splitPreservingParagraphs(editorState.inputText).size
    }
    val wordCount = remember(editorState.inputText) {
        TextChunker.countWords(editorState.inputText)
    }
    val paragraphCount = remember(editorState.inputText) {
        TextChunker.countParagraphs(editorState.inputText)
    }
    val filteredVoices = remember(editorState.selectedGenderFilter) {
        when (editorState.selectedGenderFilter) {
            VoiceGender.ALL -> StudioVoiceCatalog.voices
            else -> StudioVoiceCatalog.voices.filter { it.gender == editorState.selectedGenderFilter }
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
            // 1. Studio Hero Banner
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, StudioOutline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_studio_hero_1797514516872),
                            contentDescription = stringResource(R.string.cd_hero_banner),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            StudioObsidian.copy(alpha = 0.92f),
                                            StudioObsidian.copy(alpha = 0.65f),
                                            Color.Transparent,
                                        )
                                    )
                                )
                                .padding(18.dp),
                        ) {
                            Column(
                                modifier = Modifier.align(Alignment.CenterStart),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ElectricViolet.copy(alpha = 0.25f),
                                    border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.6f)),
                                ) {
                                    Text(
                                        text = "বাংলা অডিও স্টুডিও",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = WaveformCyan,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                Text(
                                    text = "AI Text to Audio Studio",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Text(
                                    text = "স্বাভাবিক ভয়েস • MP3 এক্সপোর্ট • সিঙ্কড SRT • মোট ইতিহাস: $historyCount",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // 2. Firebase / Placeholder AI Notice Banner (Required when Firebase is declined)
            if (!isLiveAiConfigured) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = StudioWarning.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, StudioWarning.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = StudioWarning,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = aiStatusNoticeBn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = StudioWarning,
                            )
                        }
                    }
                }
            }

            // Status or Error Banner
            item {
                AnimatedVisibility(visible = editorState.errorBannerBn != null || editorState.statusBannerBn != null) {
                    val isError = editorState.errorBannerBn != null
                    val bannerText = editorState.errorBannerBn ?: editorState.statusBannerBn.orEmpty()
                    val accent = if (isError) MaterialTheme.colorScheme.error else StudioSuccess
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = bannerText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = accent,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = onDismissBanners) {
                                Text("ঠিক আছে", color = accent)
                            }
                        }
                    }
                }
            }

            // 3. Large Text Input Editor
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
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "টেক্সট এডিটর",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = "$wordCount শব্দ • $paragraphCount অনুচ্ছেদ",
                                style = MaterialTheme.typography.labelSmall,
                                color = WaveformCyan,
                            )
                        }

                        OutlinedTextField(
                            value = editorState.title,
                            onValueChange = onTitleChange,
                            label = { Text("প্রজেক্ট শিরোনাম (ঐচ্ছিক)") },
                            placeholder = { Text("যেমন: বাংলা পডকাস্ট ইন্ট্রো") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("project_title_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricViolet,
                                unfocusedBorderColor = StudioOutline,
                            ),
                        )

                        OutlinedTextField(
                            value = editorState.inputText,
                            onValueChange = onInputTextChange,
                            label = { Text("এখানে আপনার লেখা লিখুন বা পেস্ট করুন") },
                            placeholder = { Text("বাংলা, ইংরেজি, হিন্দি বা যেকোনো ভাষায় আপনার স্ক্রিপ্ট লিখুন...") },
                            minLines = 6,
                            maxLines = 12,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("main_text_editor"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricViolet,
                                unfocusedBorderColor = StudioOutline,
                            ),
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutlinedButton(
                                onClick = onPasteClick,
                                modifier = Modifier.testTag("paste_text_button"),
                            ) {
                                Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("পেস্ট করুন")
                            }
                            OutlinedButton(
                                onClick = onSampleClick,
                                modifier = Modifier.testTag("sample_text_button"),
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("নমুনা লেখা")
                            }
                            OutlinedButton(
                                onClick = onClearClick,
                                modifier = Modifier.testTag("clear_text_button"),
                            ) {
                                Icon(Icons.Filled.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("পরিষ্কার")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "অক্ষর: ${editorState.inputText.length}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = if (chunkCount > 1) {
                                    "দীর্ঘ লেখা: ${chunkCount}টি অংশে ধারাবাহিকভাবে তৈরি হবে"
                                } else {
                                    "অংশ সংখ্যা: $chunkCount"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (chunkCount > 1) WaveformCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // 4. Language & Voice Selection Panel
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
                            Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = ElectricViolet)
                            Text("ভাষা ও ভয়েস নির্বাচন", style = MaterialTheme.typography.titleLarge)
                        }

                        Text(
                            text = "উচ্চারণের ভাষা নির্বাচন করুন",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(SpeechLanguage.entries) { lang ->
                                val selected = editorState.selectedLanguage == lang
                                FilterChip(
                                    selected = selected,
                                    onClick = { onLanguageSelect(lang) },
                                    label = { Text(lang.labelBn) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ElectricViolet.copy(alpha = 0.28f),
                                        selectedLabelColor = WaveformCyan,
                                    ),
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            VoiceGender.entries.forEach { gender ->
                                FilterChip(
                                    selected = editorState.selectedGenderFilter == gender,
                                    onClick = { onGenderFilterSelect(gender) },
                                    label = { Text(gender.labelBn) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AzurePulse.copy(alpha = 0.28f),
                                        selectedLabelColor = MaterialTheme.colorScheme.onBackground,
                                    ),
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            filteredVoices.forEach { voice ->
                                val isSelected = editorState.selectedVoice.id == voice.id
                                val isPreviewing = editorState.previewingVoiceId == voice.id
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = if (isSelected) ElectricViolet.copy(alpha = 0.16f) else StudioSurfaceHigh,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) ElectricViolet else StudioOutline,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.medium)
                                        .clickable { onVoiceSelect(voice) }
                                        .testTag("voice_card_${voice.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = voice.displayNameBn,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Filled.CheckCircle,
                                                        contentDescription = "নির্বাচিত",
                                                        tint = WaveformCyan,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${voice.gender.labelBn} • ${voice.badgeBn}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = WaveformCyan,
                                            )
                                            Text(
                                                text = voice.descriptionBn,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }

                                        Spacer(Modifier.width(8.dp))

                                        IconButton(
                                            onClick = { onPreviewVoice(voice) },
                                            enabled = !isPreviewing,
                                            modifier = Modifier.testTag("preview_voice_${voice.id}"),
                                        ) {
                                            if (isPreviewing) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(20.dp),
                                                    strokeWidth = 2.dp,
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Filled.PlayArrow,
                                                    contentDescription = "ভয়েস প্রিভিউ",
                                                    tint = WaveformCyan,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Audio Settings Panel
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
                            Icon(Icons.Filled.Tune, contentDescription = null, tint = AzurePulse)
                            Text("অডিও সেটিংস", style = MaterialTheme.typography.titleLarge)
                        }

                        Text(
                            text = "কথার ধরন (Speech Style)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SpeechStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = editorState.selectedStyle == style,
                                    onClick = { onStyleSelect(style) },
                                    label = { Text(style.labelBn) },
                                )
                            }
                        }

                        Text(
                            text = "অডিওর মান ও ফরম্যাট",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AudioQuality.entries.forEach { q ->
                                FilterChip(
                                    selected = editorState.selectedQuality == q,
                                    onClick = { onQualitySelect(q) },
                                    label = { Text(q.labelBn) },
                                )
                            }
                            ExportFormat.entries.forEach { fmt ->
                                FilterChip(
                                    selected = editorState.selectedFormat == fmt,
                                    onClick = { onFormatSelect(fmt) },
                                    label = { Text(fmt.labelBn) },
                                )
                            }
                        }

                        // Speed Control 0.5x to 2.0x
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("গতি (Speed)", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    text = "${((editorState.speed * 100).roundToInt() / 100f)}x",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WaveformCyan,
                                )
                            }
                            Slider(
                                value = editorState.speed,
                                onValueChange = onSpeedChange,
                                valueRange = 0.5f..2.0f,
                                colors = SliderDefaults.colors(
                                    thumbColor = WaveformCyan,
                                    activeTrackColor = ElectricViolet,
                                ),
                            )
                        }

                        // Volume Control
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("ভলিউম (Volume)", style = MaterialTheme.typography.labelMedium)
                                }
                                Text(
                                    text = "${(editorState.volume * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WaveformCyan,
                                )
                            }
                            Slider(
                                value = editorState.volume,
                                onValueChange = onVolumeChange,
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = AzurePulse,
                                    activeTrackColor = AzurePulse,
                                ),
                            )
                        }
                    }
                }
            }

            // 6. Generate Audio Button & Long Text Progress
            item {
                val isGenerating = generationState is GenerationUiState.Generating
                if (isGenerating) {
                    val progress = (generationState as GenerationUiState.Generating).progress
                    val ratio = if (progress.totalChunks > 0) {
                        progress.currentChunk.toFloat() / progress.totalChunks.toFloat()
                    } else 0f

                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, ElectricViolet),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = progress.statusTextBn,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = onCancelGenerateClick) {
                                    Text("বাতিল", color = MaterialTheme.colorScheme.error)
                                }
                            }
                            LinearProgressIndicator(
                                progress = { ratio.coerceIn(0.05f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = WaveformCyan,
                                trackColor = StudioOutline,
                            )
                            if (progress.currentChunkPreview.isNotBlank()) {
                                Text(
                                    text = "\"${progress.currentChunkPreview}...\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = onGenerateClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("generate_audio_button"),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricViolet,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "অডিও তৈরি করুন",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }

            // 7. Audio Player Card (when generated or previewing)
            val activeResult = (generationState as? GenerationUiState.Success)?.result
            if (activeResult != null || playerState.isPrepared) {
                item {
                    StudioAudioPlayerCard(
                        audioResult = activeResult,
                        playerState = playerState,
                        onTogglePlayPause = onTogglePlayPause,
                        onStop = onStopAudio,
                        onSeekTo = onSeekTo,
                        onSpeedChange = onSpeedChange,
                        onVolumeChange = onVolumeChange,
                        onDownloadMp3 = {
                            if (activeResult != null) {
                                onDownloadMp3(activeResult.mp3FilePath, activeResult.title)
                            }
                        },
                        onOpenSrt = onOpenSrt,
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
