package dev.jcmonteiro.kanagate.ui.learn

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin

/** Efeitos curtos de acerto, erro e comemoração, gerados por código (sem arquivos de áudio). */
object Sfx {
    data class Note(val hz: Double, val ms: Int)

    enum class Sound(val notes: List<Note>) {
        RIGHT(listOf(Note(880.0, 70), Note(1175.0, 110))),
        WRONG(listOf(Note(260.0, 120), Note(196.0, 200))),
        CELEBRATE(listOf(Note(523.0, 90), Note(659.0, 90), Note(784.0, 90), Note(1047.0, 260))),
    }

    private const val RATE = 22050

    /** PCM 16 bits mono. Cada nota tem entrada e saída suaves para não estalar. */
    fun render(sound: Sound, rate: Int): ShortArray {
        val out = ArrayList<Short>()
        for (n in sound.notes) {
            val count = n.ms * rate / 1000
            val fade = (rate * 0.008).toInt().coerceAtMost(count / 2)
            for (i in 0 until count) {
                val env = minOf(1.0, i / fade.toDouble(), (count - 1 - i) / fade.toDouble())
                val v = sin(2 * PI * n.hz * i / rate) * env * 0.35
                out += (v * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return out.toShortArray()
    }

    private val cache = HashMap<Sound, ShortArray>()

    /** Toca no volume de mídia do sistema; falha de áudio nunca derruba a tela. */
    fun play(sound: Sound) = runCatching {
        val pcm = synchronized(cache) { cache.getOrPut(sound) { render(sound, RATE) } }
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
            )
            .setAudioFormat(
                AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(pcm.size * 2)
            .build()
        track.write(pcm, 0, pcm.size)
        track.setNotificationMarkerPosition(pcm.size - 1)
        track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
            override fun onMarkerReached(t: AudioTrack) = t.release()
            override fun onPeriodicNotification(t: AudioTrack) = Unit
        })
        track.play()
    }
}
