package com.juani.paywallreader.ui.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HeadlessCaptureCompletionTest {
    @Test
    fun `matching completion clears active capture url`() {
        assertTrue(
            shouldClearHeadlessCaptureUrl(
                activeCaptureUrl = "https://example.com/newer",
                completedUrl = "https://example.com/newer",
            ),
        )
    }

    @Test
    fun `stale completion does not clear newer active capture url`() {
        assertFalse(
            shouldClearHeadlessCaptureUrl(
                activeCaptureUrl = "https://example.com/newer",
                completedUrl = "https://example.com/older",
            ),
        )
    }

    @Test
    fun `blank completion does not clear active capture url`() {
        assertFalse(
            shouldClearHeadlessCaptureUrl(
                activeCaptureUrl = "https://example.com/newer",
                completedUrl = " ",
            ),
        )
    }
}
