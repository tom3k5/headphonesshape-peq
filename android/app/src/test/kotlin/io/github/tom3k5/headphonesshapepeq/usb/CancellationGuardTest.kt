package io.github.tom3k5.headphonesshapepeq.usb

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Structured concurrency guard for [DeviceController]: a generic catch (e: Exception) must not swallow a coroutine's
 * CancellationException. Each such block either rethrows it (directly or after clearing what the DAC is known to
 * hold), ends by rethrowing e, or sits behind an earlier catch (e: CancellationException) of the same try.
 * The controller needs a USB host, so this checks the source instead of running it.
 */
class CancellationGuardTest {
    private val source = File("src/main/kotlin/io/github/tom3k5/headphonesshapepeq/usb/DeviceController.kt")

    @Test
    fun `every generic catch in DeviceController lets cancellation through`() {
        assertTrue(source.isFile, "run from the app module: ${source.absolutePath}")
        val text = source.readText()
        val catches = Regex("""catch \(e: Exception\) \{""").findAll(text).toList()
        assertTrue(catches.size >= 20, "found only ${catches.size} catches; did the file move?")
        val unguarded = catches.filterNot { m ->
            val open = m.range.last
            var depth = 0
            var end = open
            while (end < text.length) {
                when (text[end]) {
                    '{' -> depth++
                    '}' -> if (--depth == 0) break
                }
                end++
            }
            val block = text.substring(open + 1, end)
            val last = block.lines().map { it.trim() }.lastOrNull { it.isNotEmpty() }
            "CancellationException" in block || last == "throw e" ||
                "catch (e: CancellationException)" in text.substring(maxOf(0, m.range.first - 600), m.range.first)
        }.map { m -> text.substring(0, m.range.first).count { it == '\n' } + 1 }
        assertTrue(unguarded.isEmpty(), "catch (e: Exception) without a CancellationException rethrow at DeviceController.kt lines $unguarded")
    }
}
