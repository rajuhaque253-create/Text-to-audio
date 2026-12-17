package com.example.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class AudioPlayerState(
    val activeFilePath: String? = null,
    val activeTitle: String = "",
    val isPlaying: Boolean = false,
    val isPrepared: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val volume: Float = 1.0f,
    val errorMessageBn: String? = null,
)

class StudioAudioPlayer(
    private val scope: CoroutineScope,
) {
    private var mediaPlayer: MediaPlayer? = null
    private var tickerJob: Job? = null

    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    fun loadAndPlay(filePath: String, title: String, speed: Float, volume: Float) {
        val file = File(filePath)
        if (!file.exists() || file.length() == 0L) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isPrepared = false,
                    errorMessageBn = "অডিও ফাইলটি খুঁজে পাওয়া যায়নি বা খালি।",
                )
            }
            return
        }

        stopInternal(clearFile = false)

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                prepare()
                setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
                applySpeedSafely(this, speed)
                setOnCompletionListener {
                    tickerJob?.cancel()
                    _state.update { cur ->
                        cur.copy(
                            isPlaying = false,
                            currentPositionMs = cur.durationMs,
                        )
                    }
                }
                setOnErrorListener { _, _, _ ->
                    tickerJob?.cancel()
                    _state.update { cur ->
                        cur.copy(
                            isPlaying = false,
                            errorMessageBn = "অডিও প্লে করতে সমস্যা হয়েছে।",
                        )
                    }
                    true
                }
                start()
            }

            mediaPlayer = player
            _state.value = AudioPlayerState(
                activeFilePath = filePath,
                activeTitle = title,
                isPlaying = true,
                isPrepared = true,
                currentPositionMs = 0L,
                durationMs = player.duration.toLong().coerceAtLeast(0L),
                playbackSpeed = speed.coerceIn(0.5f, 2.0f),
                volume = volume.coerceIn(0f, 1f),
                errorMessageBn = null,
            )
            startTicker()
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isPrepared = false,
                    errorMessageBn = "অডিও চালু করা যায়নি: ${e.localizedMessage ?: "অজানা ত্রুটি"}",
                )
            }
        }
    }

    fun togglePlayPause() {
        val player = mediaPlayer ?: return
        if (!_state.value.isPrepared) return
        try {
            if (player.isPlaying) {
                player.pause()
                tickerJob?.cancel()
                _state.update { it.copy(isPlaying = false) }
            } else {
                if (_state.value.currentPositionMs >= (_state.value.durationMs - 80L).coerceAtLeast(0L)) {
                    player.seekTo(0)
                }
                applySpeedSafely(player, _state.value.playbackSpeed)
                player.start()
                _state.update { it.copy(isPlaying = true, errorMessageBn = null) }
                startTicker()
            }
        } catch (_: Exception) {
            _state.update { it.copy(errorMessageBn = "প্লেব্যাক নিয়ন্ত্রণে সমস্যা হয়েছে।") }
        }
    }

    fun stop() {
        val player = mediaPlayer ?: return
        try {
            tickerJob?.cancel()
            if (player.isPlaying) {
                player.pause()
            }
            player.seekTo(0)
            _state.update { it.copy(isPlaying = false, currentPositionMs = 0L) }
        } catch (_: Exception) {
            stopInternal(clearFile = false)
        }
    }

    fun seekTo(positionMs: Long) {
        val player = mediaPlayer ?: return
        if (!_state.value.isPrepared) return
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(0L))
        try {
            player.seekTo(clamped.toInt())
            _state.update { it.copy(currentPositionMs = clamped) }
        } catch (_: Exception) {
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _state.update { it.copy(playbackSpeed = clamped) }
        mediaPlayer?.let { player ->
            if (_state.value.isPrepared) {
                applySpeedSafely(player, clamped)
            }
        }
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _state.update { it.copy(volume = clamped) }
        try {
            mediaPlayer?.setVolume(clamped, clamped)
        } catch (_: Exception) {
        }
    }

    fun release() {
        stopInternal(clearFile = true)
    }

    private fun stopInternal(clearFile: Boolean) {
        tickerJob?.cancel()
        tickerJob = null
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        if (clearFile) {
            _state.value = AudioPlayerState()
        }
    }

    private fun applySpeedSafely(player: MediaPlayer, speed: Float) {
        try {
            val wasPlaying = player.isPlaying
            val params: PlaybackParams = player.playbackParams ?: PlaybackParams()
            params.speed = speed.coerceIn(0.5f, 2.0f)
            player.playbackParams = params
            if (!wasPlaying && player.isPlaying) {
                player.pause()
            }
        } catch (_: Exception) {
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                val player = mediaPlayer ?: break
                try {
                    if (player.isPlaying) {
                        val pos = player.currentPosition.toLong().coerceAtLeast(0L)
                        val dur = player.duration.toLong().coerceAtLeast(_state.value.durationMs)
                        _state.update { it.copy(currentPositionMs = pos, durationMs = dur) }
                    } else {
                        break
                    }
                } catch (_: Exception) {
                    break
                }
                delay(60L)
            }
        }
    }
}
