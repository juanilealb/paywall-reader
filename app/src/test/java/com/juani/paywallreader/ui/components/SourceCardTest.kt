package com.juani.paywallreader.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SourceCardTest {
    @Test
    fun `toDirectFaviconUrl uses same origin favicon without third party lookup`() {
        val result = "https://www.example.com/news/story?utm=1".toDirectFaviconUrl()

        assertEquals("https://www.example.com/favicon.ico", result)
    }

    @Test
    fun `toDirectFaviconUrl preserves explicit source port`() {
        val result = "http://localhost:8080/articles".toDirectFaviconUrl()

        assertEquals("http://localhost:8080/favicon.ico", result)
    }

    @Test
    fun `toDirectFaviconUrl ignores unsupported urls`() {
        val result = "file:///tmp/favicon.ico".toDirectFaviconUrl()

        assertNull(result)
    }
}
