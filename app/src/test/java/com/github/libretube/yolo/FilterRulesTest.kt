package com.github.libretube.yolo

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterRulesTest {
    private val rules = FilterRules(listOf(" Спойлер ", "", "drama"), setOf("UC1"), hideShorts = true)

    @Test
    fun `hides matching titles regardless of the case`() {
        assertFalse(rules.allows("СПОЙЛЕРЫ сериала", "UC2", false))
        assertFalse(rules.allows("The DRAMA", null, false))
    }

    @Test
    fun `hides channels and shorts`() {
        assertFalse(rules.allows("Video", "UC1", false))
        assertFalse(rules.allows("Video", "UC2", true))
        assertFalse(rules.allows("Video #Shorts", "UC2", false))
    }

    @Test
    fun `allows everything else`() {
        assertTrue(rules.allows("Video", "UC2", false))
        assertTrue(rules.allows(null, null, false))
    }

    @Test
    fun `blank keywords do not count as filters`() {
        assertTrue(FilterRules(listOf("", "  "), emptySet(), false).isEmpty)
    }
}
