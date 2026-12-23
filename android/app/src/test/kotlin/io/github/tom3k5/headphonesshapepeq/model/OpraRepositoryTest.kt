package io.github.tom3k5.headphonesshapepeq.model

import com.sun.net.httpserver.HttpServer
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.util.zip.GZIPOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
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

    @Test
    fun `downloadGzipMirror supports Last-Modified and If-Modified-Since 304 without ETag`() {
        val lastModified = "Mon, 21 Dec 2026 21:49:46 GMT"
        val bodyText = "{\"type\":\"vendor\",\"id\":\"v1\",\"name\":\"Test\"}\n"
        val gzBytes = gzip(bodyText.toByteArray(Charsets.UTF_8))
        var seenIfModifiedSince: String? = null
        var seenAcceptEncoding: String? = null

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/opra/database_v1.jsonl.gz") { ex ->
            seenAcceptEncoding = ex.requestHeaders.getFirst("Accept-Encoding")
            seenIfModifiedSince = ex.requestHeaders.getFirst("If-Modified-Since")
            ex.responseHeaders.add("Last-Modified", lastModified)
            ex.responseHeaders.add("Content-Type", "application/gzip")
            if (seenIfModifiedSince == lastModified) {
                ex.sendResponseHeaders(304, -1)
            } else {
                ex.sendResponseHeaders(200, gzBytes.size.toLong())
                ex.responseBody.use { it.write(gzBytes) }
            }
        }
        server.start()
        try {
            val url = "http://127.0.0.1:${server.address.port}/opra/database_v1.jsonl.gz"
            val first = OpraRepository.downloadGzipMirror(url)
            assertFalse(first.notModified)
            assertEquals(bodyText, first.text)
            assertNull(first.etag)
            assertEquals(lastModified, first.lastModified)
            assertEquals("identity", seenAcceptEncoding)

            val second = OpraRepository.downloadGzipMirror(url, etag = first.etag, lastModified = first.lastModified)
            assertTrue(second.notModified)
            assertNull(second.text)
            assertEquals(lastModified, seenIfModifiedSince)
            assertEquals(lastModified, second.lastModified)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `downloadGzipMirror supports ETag and If-None-Match 304`() {
        val etag = "\"abc123\""
        var seenIfNoneMatch: String? = null

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/opra/database_v1.jsonl.gz") { ex ->
            seenIfNoneMatch = ex.requestHeaders.getFirst("If-None-Match")
            ex.responseHeaders.add("ETag", etag)
            ex.sendResponseHeaders(304, -1)
        }
        server.start()
        try {
            val url = "http://127.0.0.1:${server.address.port}/opra/database_v1.jsonl.gz"
            val result = OpraRepository.downloadGzipMirror(url, etag = etag)
            assertTrue(result.notModified)
            assertNull(result.text)
            assertEquals(etag, seenIfNoneMatch)
            assertEquals(etag, result.etag)
        } finally {
            server.stop(0)
        }
    }
}
