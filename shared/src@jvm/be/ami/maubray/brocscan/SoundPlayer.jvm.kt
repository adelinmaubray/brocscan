package be.ami.maubray.brocscan

import brocscan.shared.generated.resources.Res
import java.net.URI
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip

class JvmSoundPlayer : SoundPlayer {
    private var clip: Clip? = null

    override fun play(sound: Sound) {
        runCatching {
            val url = URI(Res.getUri(sound.path)).toURL()
            val nextClip = AudioSystem.getClip()
            try {
                AudioSystem.getAudioInputStream(url).use { audioStream ->
                    audioStream.toPcm16BitAudioInputStream().use(nextClip::open)
                }
                clip?.close()
                clip = nextClip
                nextClip.start()
            } catch (exception: Exception) {
                nextClip.close()
                throw exception
            }
        }
    }
}

internal fun AudioInputStream.toPcm16BitAudioInputStream(): AudioInputStream {
    val sourceFormat = format
    val pcmFormat = AudioFormat(
        AudioFormat.Encoding.PCM_SIGNED,
        sourceFormat.sampleRate,
        16,
        sourceFormat.channels,
        sourceFormat.channels * 2,
        sourceFormat.sampleRate,
        false,
    )
    return AudioSystem.getAudioInputStream(pcmFormat, this)
}

actual fun createSoundPlayer(): SoundPlayer = JvmSoundPlayer()
