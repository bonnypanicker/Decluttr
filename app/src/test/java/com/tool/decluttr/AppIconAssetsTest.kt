package com.tool.decluttr

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Locks the launcher icon output of `tools/generate-app-icons.ps1`.
 *
 * The adaptive foreground is an empty 432px layer apart from the white mark; the
 * green comes from `@color/ic_launcher_background`. The generator refuses to write a
 * mark that leaves the 66dp safe zone of the 108dp layer, and this test keeps every
 * density's dimensions from drifting while the artwork is refreshed.
 */
class AppIconAssetsTest {

    private companion object {
        const val CANVAS = 432
        val LEGACY_SIZES = mapOf(
            "mipmap-mdpi" to 48,
            "mipmap-hdpi" to 72,
            "mipmap-xhdpi" to 96,
            "mipmap-xxhdpi" to 144,
            "mipmap-xxxhdpi" to 192
        )
    }

    @Test
    fun `adaptive foreground is a 432px layer`() {
        val (width, height) = readPngSize("drawable-nodpi/ic_launcher_foreground.png")
        assertEquals(CANVAS, width)
        assertEquals(CANVAS, height)
    }

    @Test
    fun `splash artwork is a 432px layer`() {
        val (width, height) = readPngSize("drawable-nodpi/ic_splash_foreground.png")
        assertEquals(CANVAS, width)
        assertEquals(CANVAS, height)
    }

    @Test
    fun `legacy mipmaps exist at every density`() {
        for ((bucket, size) in LEGACY_SIZES) {
            for (name in listOf("ic_launcher.png", "ic_launcher_round.png")) {
                val (width, height) = readPngSize("$bucket/$name")
                assertEquals("$bucket/$name width", size, width)
                assertEquals("$bucket/$name height", size, height)
            }
        }
    }

    /**
     * Reads width and height straight from the IHDR chunk, the first chunk after the
     * 8-byte signature. A JVM unit test cannot decode pixels here (the Android
     * classpath has no java.desktop), and these checks only need the canvas size.
     */
    private fun readPngSize(path: String): Pair<Int, Int> {
        val candidates = listOf(File("src/main/res/$path"), File("app/src/main/res/$path"))
        val file = candidates.firstOrNull { it.isFile }
            ?: error("Could not find res/$path from ${File(".").absolutePath}")
        val bytes = file.readBytes()

        assertTrue("$path is not a PNG", bytes.size > 24 &&
            bytes[0] == 0x89.toByte() && bytes[1] == 'P'.code.toByte() &&
            bytes[2] == 'N'.code.toByte() && bytes[3] == 'G'.code.toByte())
        assertEquals("$path must start with an IHDR chunk", "IHDR", String(bytes, 12, 4))

        return Pair(bytes.beInt(16), bytes.beInt(20))
    }

    private fun ByteArray.beInt(offset: Int): Int =
        ((this[offset].toInt() and 0xFF) shl 24) or
            ((this[offset + 1].toInt() and 0xFF) shl 16) or
            ((this[offset + 2].toInt() and 0xFF) shl 8) or
            (this[offset + 3].toInt() and 0xFF)
}
