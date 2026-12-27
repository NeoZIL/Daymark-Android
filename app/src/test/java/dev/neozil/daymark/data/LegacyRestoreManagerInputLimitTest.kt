package dev.neozil.daymark.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException

class LegacyRestoreManagerInputLimitTest {
    @Test
    fun boundedCopyAcceptsAnInputExactlyAtTheLimit() {
        val source = ByteArray(32) { it.toByte() }
        val output = ByteArrayOutputStream()

        val copied = LegacyRestoreManager.copyBounded(
            ByteArrayInputStream(source),
            output,
            source.size.toLong(),
            "Test archive"
        )

        assertEquals(source.size.toLong(), copied)
        assertArrayEquals(source, output.toByteArray())
    }

    @Test
    fun boundedCopyRejectsAnOversizedInputBeforeWritingPastTheLimit() {
        val output = ByteArrayOutputStream()

        val error = runCatching {
            LegacyRestoreManager.copyBounded(
                ByteArrayInputStream(ByteArray(64)),
                output,
                16L,
                "Test archive"
            )
        }.exceptionOrNull()

        assertTrue(error is IOException)
        assertTrue(output.size() <= 16)
    }
}
