package com.waveskein.data.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.DataReader
import androidx.media3.common.Format
import androidx.media3.common.util.ParsableByteArray
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.DefaultExtractorInput
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.PositionHolder
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.TrackOutput
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.ByteArrayInputStream
import java.io.EOFException
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

private const val RATE_44100 = 4
private const val RATE_22050 = 7
private const val PAYLOAD_SIZE = 100

@OptIn(UnstableApi::class)
@RunWith(AndroidJUnit4::class)
class LiveAdtsExtractorTest {
    private val track = RecordedTrack()

    @Test
    fun soundGoesOnAfterAnAdvertisementWithAnotherSampleRate() {
        read(frames(RATE_22050, count = 3) + frames(RATE_44100, count = 5))

        assertEquals(listOf(22_050, 44_100), track.sampleRates)
        // The last frame has nothing after it, and the stream is over anyway.
        assertEquals(8, track.sampleTimesUs.size)
        assertEquals(46_439L, track.sampleTimesUs[1])
        assertEquals(3 * 46_439L + 23_219L, track.sampleTimesUs[4])
    }

    @Test
    fun damagedDataIsSkippedAndDoesNotChangeTheFormat() {
        val strayHeader = frame(RATE_22050).copyOf(20)
        read(byteArrayOf(1, 2, 3) + frames(RATE_44100, count = 2) + strayHeader + frames(RATE_44100, count = 3))

        assertEquals(listOf(44_100), track.sampleRates)
        assertEquals(5, track.sampleTimesUs.size)
    }

    @Test
    fun streamCutInTheMiddleOfAFrameEndsWithoutAnError() {
        read(frames(RATE_44100, count = 2) + frame(RATE_44100).copyOf(50))

        assertEquals(2, track.sampleTimesUs.size)
    }

    private fun read(stream: ByteArray) {
        val source = ByteArrayInputStream(stream)
        val input = DefaultExtractorInput(DataReader(source::read), 0, stream.size.toLong())
        val extractor = LiveAdtsExtractor()
        extractor.init(OneTrack(track))
        extractor.seek(0, 0)
        while (extractor.read(input, PositionHolder()) == Extractor.RESULT_CONTINUE) Unit
    }

    private fun frames(rateIndex: Int, count: Int) = List(count) { frame(rateIndex) }.reduce(ByteArray::plus)

    /** A stereo frame without a checksum and with an empty body. */
    private fun frame(rateIndex: Int): ByteArray {
        val size = AdtsHeader.SIZE + PAYLOAD_SIZE
        val header =
            intArrayOf(0xFF, 0xF1, 0x40 or (rateIndex shl 2), 0x80, size shr 3, (size and 7 shl 5) or 0x1F, 0xFC)
        return ByteArray(size) { header.getOrElse(it) { 0 }.toByte() }
    }
}

@OptIn(UnstableApi::class)
private class OneTrack(private val track: TrackOutput) : ExtractorOutput {
    override fun track(id: Int, type: Int) = track

    override fun endTracks() = Unit

    override fun seekMap(seekMap: SeekMap) = Unit
}

@OptIn(UnstableApi::class)
private class RecordedTrack : TrackOutput {
    val sampleRates = mutableListOf<Int>()
    val sampleTimesUs = mutableListOf<Long>()

    override fun format(format: Format) {
        sampleRates += format.sampleRate
    }

    override fun sampleData(input: DataReader, length: Int, allowEndOfInput: Boolean, sampleDataPart: Int): Int =
        input.read(ByteArray(length), 0, length).also { if (it == C.RESULT_END_OF_INPUT) throw EOFException() }

    override fun sampleData(data: ParsableByteArray, length: Int, sampleDataPart: Int) = data.skipBytes(length)

    override fun sampleMetadata(timeUs: Long, flags: Int, size: Int, offset: Int, cryptoData: TrackOutput.CryptoData?) {
        sampleTimesUs += timeUs
    }
}
