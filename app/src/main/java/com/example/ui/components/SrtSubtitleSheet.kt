package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.audio.SrtFormatter
import com.example.domain.model.SrtCue
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.WaveformCyan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SrtSubtitleSheet(
    cues: List<SrtCue>,
    rawSrtText: String,
    onCueTextChange: (Int, String) -> Unit,
    onRawSrtChange: (String) -> Unit,
    onDownloadSrt: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showRawMode by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "SRT সাবটাইটেল এডিটর",
                    style = MaterialTheme.typography.titleLarge,
                )
                TextButton(onClick = onDismiss) {
                    Text("বন্ধ করুন")
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = StudioSurfaceHigh,
                border = BorderStroke(1.dp, StudioOutline),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = WaveformCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "প্রতিটি অডিও অংশের প্রকৃত পরিমাপকৃত সময়কাল অনুযায়ী টাইমস্ট্যাম্প তৈরি হয়েছে। শব্দ-স্তরের ফোর্সড অ্যালাইনমেন্ট না থাকায় মনগড়া শব্দ-সময় যোগ করা হয়নি।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showRawMode,
                    onClick = { showRawMode = false },
                    label = { Text("কার্ড এডিটর") },
                )
                FilterChip(
                    selected = showRawMode,
                    onClick = { showRawMode = true },
                    label = { Text("কাঁচা .SRT টেক্সট") },
                )
            }

            if (showRawMode) {
                OutlinedTextField(
                    value = rawSrtText,
                    onValueChange = onRawSrtChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp, max = 340.dp)
                        .testTag("raw_srt_input"),
                    textStyle = MaterialTheme.typography.labelSmall,
                    label = { Text("সম্পাদনাযোগ্য SRT") },
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(cues) { index, cue ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, StudioOutline),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "#${index + 1}  •  ${SrtFormatter.formatTimestamp(cue.startMs)} --> ${SrtFormatter.formatTimestamp(cue.endMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WaveformCyan,
                                )
                                OutlinedTextField(
                                    value = cue.text,
                                    onValueChange = { onCueTextChange(index, it) },
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 1,
                                    maxLines = 4,
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onDownloadSrt,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("download_srt_file_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(".srt ফাইল ডাউনলোড করুন")
            }
        }
    }
}
