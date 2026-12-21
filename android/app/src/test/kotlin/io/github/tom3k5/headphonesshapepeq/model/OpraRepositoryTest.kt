package io.github.tom3k5.headphonesshapepeq.model

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.zip.GZIPOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class OpraRepositoryTest {
    private fun gzip(bytes: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(bytes) }
        return out.toByteArray()
    }

    @Test
    fun `decodeGzipLimited allows decompressed JSONL larger than MAX_GZ_BYTES up to MAX_JSONL_BYTES`() {
        val payload = ByteArray(5 * 1024 * 1024) { 'a'.code.toByte() }
        val gz = gzip(payload)
        assertTrue(gz.size < OpraRepository.MAX_GZ_BYTES)
        val decoded = OpraRepository.decodeGzipLimited(
            ByteArrayInputStream(gz),
            maxCompressedBytes = OpraRepository.MAX_GZ_BYTES,
            maxDecompressedBytes = OpraRepository.MAX_JSONL_BYTES,
        )
        assertEquals(payload.size, decoded.length)
    }

    @Test
    fun `decodeGzipLimited rejects oversized compressed or decompressed payloads`() {
        val sample = "hello".repeat(1000).toByteArray()
        val gz = gzip(sample)
        assertFailsWith<IOException> {
            OpraRepository.decodeGzipLimited(
                ByteArrayInputStream(gz),
                maxCompressedBytes = gz.size - 1,
                maxDecompressedBytes = sample.size + 100,
            )
        }
        assertFailsWith<IOException> {
            OpraRepository.decodeGzipLimited(
                ByteArrayInputStream(gz),
                maxCompressedBytes = gz.size + 100,
                maxDecompressedBytes = sample.size - 1,
            )
        }
    }

    @Test
    fun `mirror URL points to innovibe static gzip file`() {
        assertEquals("https://innovibe.pl/opra/database_v1.jsonl.gz", OpraRepository.MIRROR_GZ_URL)
    }
}
