package com.github.libretube.yolo

import org.junit.Assert.assertEquals
import org.junit.Test

class LinkCleanerTest {
    @Test
    fun `removes youtube share parameters but keeps the timestamp`() = assertEquals(
        "https://youtu.be/dQw4w9WgXcQ?t=42",
        LinkCleaner.clean("https://youtu.be/dQw4w9WgXcQ?si=abcdef&t=42")
    )

    @Test
    fun `removes trackers from other sites`() = assertEquals(
        "https://example.com/a?id=1",
        LinkCleaner.clean("https://example.com/a?id=1&utm_source=yt&fbclid=x")
    )

    @Test
    fun `keeps parameters that only track on youtube`() {
        val link = "https://example.com/?feature=a&si=b"
        assertEquals(link, LinkCleaner.clean(link))
    }

    @Test
    fun `unwraps youtube redirects`() = assertEquals(
        "https://example.com/page",
        LinkCleaner.clean("https://www.youtube.com/redirect?event=desc&q=https%3A%2F%2Fexample.com%2Fpage%3Futm_medium%3Dv")
    )

    @Test
    fun `does not touch clean or foreign links`() {
        listOf("https://example.com/a?b=c%20d", "mailto:a@example.com", "not a link").forEach {
            assertEquals(it, LinkCleaner.clean(it))
        }
    }

    @Test
    fun `does not treat lookalike domains as youtube`() {
        val link = "https://notyoutube.com/redirect?q=https://example.com"
        assertEquals(link, LinkCleaner.clean(link))
    }
}
