package com.xtgxiso.guitartuner.audio

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder

/**
 * 麦克风采集封装：44.1kHz / 单声道 / PCM16。
 * 2048 采样窗口约 46ms，既覆盖 6 弦 E2 的 535 点周期，又保证弹响后 <80ms 出结果。
 */
class MicrophoneAudioSource {

    companion object {
        const val SAMPLE_RATE = 44100
        private const val CHANNEL = AudioFormat.CHANNEL_IN_MONO
        private const val ENCODING = AudioFormat.ENCODING_PCM_16BIT
        const val FRAME_SIZE = 2048
    }

    private var record: AudioRecord? = null
    private val rawBuffer = ShortArray(FRAME_SIZE)
    /** 归一化到 [-1, 1] 的浮点样本，直接供 YIN 使用 */
    val samples = FloatArray(FRAME_SIZE)

    /** 必须在主线程之外调用；权限由上层保证 */
    @Throws(SecurityException::class, IllegalStateException::class)
    fun start() {
        if (record != null) return
        val minBuffer = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL, ENCODING)
        if (minBuffer <= 0) throw IllegalStateException("设备不支持所需音频格式")
        val r = AudioRecord(
            MediaRecorder.AudioSource.MIC, SAMPLE_RATE, CHANNEL, ENCODING,
            maxOf(minBuffer, FRAME_SIZE * 2)
        )
        if (r.state != AudioRecord.STATE_INITIALIZED) {
            r.release()
            throw IllegalStateException("AudioRecord 初始化失败")
        }
        record = r
        r.startRecording()
    }

    /** 阻塞读取一帧并归一化，返回有效采样数（0 表示无数据） */
    fun readFrame(): Int {
        val r = record ?: return 0
        var read = 0
        while (read < FRAME_SIZE) {
            val got = r.read(rawBuffer, read, FRAME_SIZE - read)
            if (got <= 0) break
            read += got
        }
        if (read <= 0) return 0
        var i = 0
        while (i < read) {
            samples[i] = rawBuffer[i] / 32768f
            i++
        }
        return read
    }

    fun stop() {
        record?.let { r ->
            try { r.stop() } catch (_: IllegalStateException) {}
            r.release()
        }
        record = null
    }
}
