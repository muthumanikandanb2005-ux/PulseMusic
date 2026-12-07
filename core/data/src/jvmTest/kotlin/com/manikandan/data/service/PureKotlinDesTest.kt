package com.manikandan.data.service

import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class PureKotlinDesTest {
    @Test
    fun `matches javax crypto DES ECB PKCS5Padding across multiple plaintexts`() {
        val key = "38346591".encodeToByteArray()
        val cipher = Cipher.getInstance("DES/ECB/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "DES"))

        val samples =
            listOf(
                "https://aac.saavncdn.com/123/abcd_96.mp4",
                "12345678",
                "1234567",
                "a",
                "https://aac.saavncdn.com/999/long_track_identifier_with_multiple_blocks_320.mp4",
            )

        samples.forEach { sample ->
            val encrypted = cipher.doFinal(sample.encodeToByteArray())
            val decrypted = PureKotlinDes.decryptEcbPkcs5(encrypted, key)
            assertContentEquals(sample.encodeToByteArray(), decrypted)
            assertEquals(sample, decrypted.decodeToString())
        }
    }
}
