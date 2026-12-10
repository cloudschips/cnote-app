package com.cnote.app.util

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class AudioVoiceManager(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var recordingStartMs: Long = 0L
    private var recordingFile: File? = null

    private val _playingAudioId = MutableStateFlow<String?>(null)
    val playingAudioId: StateFlow<String?> = _playingAudioId.asStateFlow()

    @Suppress("DEPRECATION")
    fun startRecording(outputFile: File) {
        stopPlayback()
        cancelRecording()

        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            MediaRecorder()
        }

        mr.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioSamplingRate(44100)
            setAudioEncodingBitRate(96000)
            setOutputFile(outputFile.absolutePath)
            prepare()
            start()
        }
        recorder = mr
        recordingFile = outputFile
        recordingStartMs = System.currentTimeMillis()
    }

    fun stopRecording(): Int {
        val elapsedSec = (((System.currentTimeMillis() - recordingStartMs) + 500L) / 1000L)
            .toInt()
            .coerceAtLeast(1)
        runCatching {
            recorder?.stop()
        }
        runCatching {
            recorder?.release()
        }
        recorder = null
        recordingFile = null
        return elapsedSec
    }

    fun cancelRecording() {
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        recordingFile?.let { if (it.exists()) it.delete() }
        recordingFile = null
    }

    fun togglePlay(audioId: String, file: File) {
        if (_playingAudioId.value == audioId) {
            stopPlayback()
            return
        }
        stopPlayback()
        if (!file.exists()) return

        val mp = MediaPlayer().apply {
            setDataSource(file.absolutePath)
            setOnCompletionListener {
                stopPlayback()
            }
            setOnErrorListener { _, _, _ ->
                stopPlayback()
                true
            }
            prepare()
            start()
        }
        player = mp
        _playingAudioId.value = audioId
    }

    fun stopPlayback() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        _playingAudioId.value = null
    }

    fun release() {
        cancelRecording()
        stopPlayback()
    }
}
