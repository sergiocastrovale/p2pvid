package com.kp.p2pvid.rec

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log

/**
 * Mic capture for recording while the host is still alone in the call.
 *
 * WebRTC's audio module only starts capturing once a peer connection has negotiated,
 * so before the other device joins nothing feeds the recorder's audio clock. This tap
 * fills that gap. It must be stopped before negotiation starts: some devices refuse a
 * second concurrent capture, which would leave the call without a microphone.
 */
class MicTap(private val onPcm: (pcm: ByteArray, rate: Int, channels: Int) -> Unit) {
    @Volatile private var running = true
    private val thread = Thread(::loop, "mic-tap").apply { start() }

    @SuppressLint("MissingPermission") // RECORD_AUDIO is granted before any call starts
    private fun loop() {
        val min = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val record = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION, RATE,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min, CHUNK * 2) * 2,
            )
        }.getOrNull()
        if (record == null || record.state != AudioRecord.STATE_INITIALIZED) {
            Log.w(TAG, "mic unavailable")
            record?.release()
            return
        }
        try {
            record.startRecording()
            val buf = ByteArray(CHUNK * 2)
            while (running) {
                val n = record.read(buf, 0, buf.size)
                if (n > 0 && running) onPcm(buf.copyOf(n), RATE, 1)
            }
        } catch (e: Exception) {
            Log.w(TAG, "mic tap", e)
        } finally {
            runCatching { record.stop() }
            record.release()
        }
    }

    /** Stops capture and releases the mic before returning. */
    fun stop() {
        running = false
        runCatching { thread.join(1_000) }
    }

    private companion object {
        const val TAG = "MicTap"
        const val RATE = 48_000
        const val CHUNK = RATE / 100 // 10 ms
    }
}
