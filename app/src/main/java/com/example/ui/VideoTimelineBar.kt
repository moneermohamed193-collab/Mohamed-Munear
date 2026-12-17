package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.theme.*

@Composable
fun VideoTimelineBar(
    timeline: VideoTimeline,
    playheadMs: Long,
    isPlaying: Boolean,
    selectedClipId: String?,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onSelectClip: (String) -> Unit,
    onAddClipPhoto: () -> Unit,
    onSplitAtPlayhead: () -> Unit,
    onMergeNext: (String) -> Unit,
    onAddSubtitle: (String) -> Unit,
    onDeleteSubtitle: (String) -> Unit,
    onAddAudio: () -> Unit,
    onToggleAudioMute: (String) -> Unit,
    onUpdateClip: (String, (VideoClip) -> VideoClip) -> Unit,
    onDeleteClip: (String) -> Unit
) {
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var subtitleInput by remember { mutableStateOf("") }
    var showClipEditor by remember { mutableStateOf(false) }

    val totalMs = timeline.totalDurationMs.coerceAtLeast(1000L)
    val selectedClip = timeline.clips.find { it.id == selectedClipId } ?: timeline.clips.firstOrNull()

    Surface(
        color = StudioSurface,
        border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Transport + Timeline Toolbar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier.testTag("video_play_pause")
                    ) {
                        Icon(
                            if (isPlaying) Icons.Filled.PauseCircle else Icons.Filled.PlayCircle,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = StudioPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Text(
                        text = "${formatMs(playheadMs)} / ${formatMs(totalMs)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioTertiary
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        AssistChip(
                            onClick = onAddClipPhoto,
                            label = { Text("+ Scene") },
                            leadingIcon = { Icon(Icons.Outlined.AddPhotoAlternate, null, Modifier.size(16.dp)) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onSplitAtPlayhead,
                            label = { Text("Split") },
                            leadingIcon = { Icon(Icons.Outlined.ContentCut, null, Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("video_split_button")
                        )
                    }
                    if (selectedClip != null && timeline.clips.size > 1) {
                        item {
                            AssistChip(
                                onClick = { onMergeNext(selectedClip.id) },
                                label = { Text("Merge") },
                                leadingIcon = { Icon(Icons.Outlined.MergeType, null, Modifier.size(16.dp)) }
                            )
                        }
                    }
                    item {
                        AssistChip(
                            onClick = { showSubtitleDialog = true },
                            label = { Text("+ Text") },
                            leadingIcon = { Icon(Icons.Outlined.Subtitles, null, Modifier.size(16.dp)) }
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onAddAudio,
                            label = { Text("+ Audio") },
                            leadingIcon = { Icon(Icons.Outlined.Audiotrack, null, Modifier.size(16.dp)) }
                        )
                    }
                    if (selectedClip != null) {
                        item {
                            AssistChip(
                                onClick = { showClipEditor = !showClipEditor },
                                label = { Text("Clip FX") },
                                leadingIcon = { Icon(Icons.Outlined.Tune, null, Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }

            // Scrubbable Playhead Slider
            Slider(
                value = playheadMs.toFloat(),
                onValueChange = { onSeek(it.toLong()) },
                valueRange = 0f..totalMs.toFloat(),
                modifier = Modifier.fillMaxWidth().height(26.dp)
            )

            // Track 1: Video Clips
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("VIDEO", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted, modifier = Modifier.width(42.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    itemsIndexed(timeline.clips) { _, clip ->
                        val isSel = clip.id == selectedClip?.id
                        val widthDp = (((clip.durationMs / clip.speed) / 1000f) * 48f).coerceIn(74f, 180f).dp
                        Surface(
                            onClick = { onSelectClip(clip.id) },
                            color = Color(clip.backgroundColorHex),
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                if (isSel) 2.dp else 1.dp,
                                if (isSel) StudioTertiary else Color(clip.accentColorHex)
                            ),
                            modifier = Modifier.width(widthDp).height(48.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = clip.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${clip.speed}x • ${clip.transition.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioTertiary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Track 2: Subtitles / Text
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("TEXT", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted, modifier = Modifier.width(42.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    if (timeline.subtitles.isEmpty()) {
                        item {
                            Text("Tap '+ Text' to add timed subtitles", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                        }
                    } else {
                        itemsIndexed(timeline.subtitles) { _, sub ->
                            InputChip(
                                selected = playheadMs in sub.startMs..sub.endMs,
                                onClick = { onSeek(sub.startMs) },
                                label = { Text(sub.text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                trailingIcon = {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Delete subtitle",
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { onDeleteSubtitle(sub.id) }
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Track 3: Audio
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("AUDIO", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted, modifier = Modifier.width(42.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    itemsIndexed(timeline.audioClips) { _, audio ->
                        FilterChip(
                            selected = !audio.isMuted,
                            onClick = { onToggleAudioMute(audio.id) },
                            leadingIcon = {
                                Icon(
                                    if (audio.isMuted) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(audio.title, maxLines = 1) }
                        )
                    }
                }
            }

            // Clip FX Quick Panel
            if (showClipEditor && selectedClip != null) {
                Surface(
                    color = StudioSurfaceHighest,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = selectedClip.overlayHeadline,
                            onValueChange = { txt ->
                                onUpdateClip(selectedClip.id) { it.copy(overlayHeadline = txt) }
                            },
                            label = { Text("Scene Headline Overlay") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0.5f, 1.0f, 1.5f, 2.0f).forEach { sp ->
                                FilterChip(
                                    selected = selectedClip.speed == sp,
                                    onClick = { onUpdateClip(selectedClip.id) { it.copy(speed = sp) } },
                                    label = { Text("${sp}x") }
                                )
                            }
                            if (timeline.clips.size > 1) {
                                IconButton(onClick = { onDeleteClip(selectedClip.id) }) {
                                    Icon(Icons.Outlined.Delete, "Delete clip", tint = StudioError)
                                }
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            itemsIndexed(VideoTransition.entries) { _, tr ->
                                FilterChip(
                                    selected = selectedClip.transition == tr,
                                    onClick = { onUpdateClip(selectedClip.id) { it.copy(transition = tr) } },
                                    label = { Text(tr.label) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSubtitleDialog) {
        AlertDialog(
            onDismissRequest = { showSubtitleDialog = false },
            title = { Text("Add Subtitle at ${formatMs(playheadMs)}") },
            text = {
                OutlinedTextField(
                    value = subtitleInput,
                    onValueChange = { subtitleInput = it },
                    label = { Text("Subtitle text") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onAddSubtitle(subtitleInput)
                    subtitleInput = ""
                    showSubtitleDialog = false
                }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showSubtitleDialog = false }) { Text("Cancel") }
            }
        )
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = ms / 1000
    val mins = totalSec / 60
    val secs = totalSec % 60
    val tenths = (ms % 1000) / 100
    return String.format("%02d:%02d.%d", mins, secs, tenths)
}
