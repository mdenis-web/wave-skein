package com.waveskein.data.playback

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.AacUtil
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorInput
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.TrackOutput
import androidx.media3.extractor.ts.AdtsExtractor
import java.io.EOFException

/**
 * Reads an AAC stream whose format changes on the way. Many stations play an advertisement first, and it often has
 * another sample rate. [AdtsExtractor] tells the player only about the first format, so after the advertisement
 * the decoder gives silence, and the player still says that it is playing.
 */
@OptIn(UnstableApi::class)
internal class LiveAdtsExtractor : Extractor {
    private val header = ByteArray(AdtsHeader.SIZE)
    private lateinit var track: TrackOutput
    private var current: AdtsHeader? = null
    private var timeUs = 0L

    /** False until a frame is found, and after damaged data. */
    private var isInSync = false

    override fun sniff(input: ExtractorInput): Boolean = AdtsExtractor().sniff(input)

    override fun init(output: ExtractorOutput) {
        track = output.track(0, C.TRACK_TYPE_AUDIO)
        output.endTracks()
        output.seekMap(SeekMap.Unseekable(C.TIME_UNSET))
    }

    override fun seek(position: Long, timeUs: Long) {
        this.timeUs = timeUs
        isInSync = false
    }

    override fun release() = Unit

    override fun read(input: ExtractorInput, seekPosition: PositionHolder): Int = try {
        val frame = peekFrame(input)
        input.resetPeekPosition()
        if (frame == null) {
            isInSync = false
            input.skipFully(1)
        } else {
            readFrame(input, frame)
        }
        Extractor.RESULT_CONTINUE
    } catch (_: EOFException) {
        // The server closed the connection, usually in the middle of a frame.
        Extractor.RESULT_END_OF_INPUT
    }

    private fun peekFrame(input: ExtractorInput): AdtsHeader? {
        input.peekFully(header, 0, header.size)
        return AdtsHeader.parse(header)?.takeIf { frame ->
            (isInSync && frame.hasFormatOf(current)) || isRepeatedAfter(frame, input)
        }
    }

    /** Sound data may look like a header by chance, so a new format has to repeat in the next frame. */
    private fun isRepeatedAfter(frame: AdtsHeader, input: ExtractorInput): Boolean {
        input.advancePeekPosition(frame.frameSize - header.size)
        input.peekFully(header, 0, header.size)
        return frame.hasFormatOf(AdtsHeader.parse(header))
    }

    private fun readFrame(input: ExtractorInput, frame: AdtsHeader) {
        if (!frame.hasFormatOf(current)) track.format(frame.toFormat())
        current = frame
        isInSync = true
        input.skipFully(frame.headerSize)
        val size = frame.frameSize - frame.headerSize
        var left = size
        while (left > 0) left -= track.sampleData(input, left, false)
        track.sampleMetadata(timeUs, C.BUFFER_FLAG_KEY_FRAME, size, 0, null)
        timeUs += frame.durationUs
    }

    companion object {
        /** The usual formats, but AAC is read by this class. */
        val Factory: ExtractorsFactory = object : ExtractorsFactory {
            private val usual = DefaultExtractorsFactory()

            override fun createExtractors() = usual.createExtractors().withLiveAdts()

            override fun createExtractors(uri: Uri, responseHeaders: Map<String, List<String>>) =
                usual.createExtractors(uri, responseHeaders).withLiveAdts()
        }

        private fun Array<Extractor>.withLiveAdts(): Array<Extractor> =
            map { if (it is AdtsExtractor) LiveAdtsExtractor() else it }.toTypedArray()
    }
}

/** The start of every AAC frame, ISO/IEC 13818-7, section 6.2. */
@OptIn(UnstableApi::class)
internal class AdtsHeader private constructor(
    private val sampleRateIndex: Int,
    private val channels: Int,
    val headerSize: Int,
    val frameSize: Int,
) {
    val durationUs: Long
        get() = C.MICROS_PER_SECOND * AacUtil.AAC_LC_AUDIO_SAMPLE_COUNT / SAMPLE_RATES[sampleRateIndex]

    fun hasFormatOf(other: AdtsHeader?): Boolean =
        other != null && sampleRateIndex == other.sampleRateIndex && channels == other.channels

    fun toFormat(): Format {
        // Some streams give a wrong object type, so it is always AAC LC, as in the usual extractor.
        val specificConfig =
            AacUtil.buildAudioSpecificConfig(AacUtil.AUDIO_OBJECT_TYPE_AAC_LC, sampleRateIndex, channels)
        val config = AacUtil.parseAudioSpecificConfig(specificConfig)
        return Format.Builder()
            .setContainerMimeType(MimeTypes.AUDIO_AAC)
            .setSampleMimeType(MimeTypes.AUDIO_AAC)
            .setCodecs(config.codecs)
            .setChannelCount(config.channelCount)
            .setSampleRate(config.sampleRateHz)
            .setInitializationData(listOf(specificConfig))
            .build()
    }

    @Suppress("MagicNumber") // Positions of the fields in the header.
    companion object {
        const val SIZE = 7
        private const val CHECKSUM_SIZE = 2
        private val SAMPLE_RATES = intArrayOf(
            96_000, 88_200, 64_000, 48_000, 44_100, 32_000, 24_000, 22_050, 16_000, 12_000, 11_025, 8_000, 7_350,
        )

        fun parse(bytes: ByteArray): AdtsHeader? {
            fun byte(index: Int) = bytes[index].toInt() and 0xFF
            val isHeader = byte(0) == 0xFF && byte(1) and 0xF6 == 0xF0
            val hasChecksum = byte(1) and 1 == 0
            val header = AdtsHeader(
                sampleRateIndex = byte(2) shr 2 and 0xF,
                channels = byte(2) and 1 shl 2 or (byte(3) shr 6),
                headerSize = if (hasChecksum) SIZE + CHECKSUM_SIZE else SIZE,
                frameSize = byte(3) and 3 shl 11 or (byte(4) shl 3) or (byte(5) shr 5),
            )
            val isValid = isHeader &&
                header.sampleRateIndex in SAMPLE_RATES.indices &&
                header.frameSize > header.headerSize
            return header.takeIf { isValid }
        }
    }
}
