package com.pulse.music.extension

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class PulseZipCodecTest {
    @Test
    fun `reads both stored zips and java ZipOutputStream deflate backups`() {
        val samplePayload =
            ("PulseMusic backup verification text repeated to trigger dynamic Huffman compression. " +
                "0123456789abcdef\n").repeat(64).encodeToByteArray()
        val storedInput =
            mapOf(
                "settings.preferences_pb" to byteArrayOf(1, 2, 3, 4, 5),
                "pulse.db" to samplePayload,
            )

        val storedZip = PulseZipCodec.writeStoredZip(storedInput)
        val storedOut = PulseZipCodec.readZipEntries(storedZip)
        assertEquals(storedInput.keys, storedOut.keys)
        storedInput.forEach { (k, v) -> assertContentEquals(v, storedOut[k]) }

        val deflateBytes =
            ByteArrayOutputStream().use { baos ->
                ZipOutputStream(baos).use { zos ->
                    storedInput.forEach { (name, data) ->
                        zos.putNextEntry(ZipEntry(name))
                        zos.write(data)
                        zos.closeEntry()
                    }
                }
                baos.toByteArray()
            }
        val deflateOut = PulseZipCodec.readZipEntries(deflateBytes)
        assertEquals(storedInput.keys, deflateOut.keys)
        storedInput.forEach { (k, v) -> assertContentEquals(v, deflateOut[k]) }
    }
}
