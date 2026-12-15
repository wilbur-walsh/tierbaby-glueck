package de.tierbaby.app.ui.share

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedImageNameTest {

    @Test
    fun usesAnimalIdAndStamp() {
        assertEquals("tierbaby-kaetzchen-42.png", sharedImageName("kaetzchen", 42))
    }

    @Test
    fun eachShare_getsItsOwnName() {
        assertNotEquals(sharedImageName("welpi", 1_000), sharedImageName("welpi", 1_001))
    }

    @Test
    fun replacesUnsafeCharacters() {
        assertEquals("tierbaby-___etc_passwd-1.png", sharedImageName("../etc/passwd", 1))
        assertEquals("tierbaby-k_tzchen_1-1.png", sharedImageName("Kätzchen 1", 1))
    }

    @Test
    fun emptyId_getsFallback() {
        assertEquals("tierbaby-gruss-1.png", sharedImageName("", 1))
    }

    @Test
    fun longId_isShortened() {
        val name = sharedImageName("a".repeat(200), 1)
        assertTrue(name.length <= "tierbaby--1.png".length + 40)
    }

    @Test
    fun idOfOnlyUnsafeCharacters_isReplacedNotEmptied() {
        assertEquals("tierbaby-___-5.png", sharedImageName("!?*", 5))
    }

    @Test
    fun keepsLowercaseDigitsDashAndUnderscore_andLowercasesRest() {
        assertEquals("tierbaby-ab_c-9-7.png", sharedImageName("AB_c-9", 7))
    }

    @Test
    fun idOfExactlyFortyCharacters_isKeptWhole_longerIsCut() {
        assertEquals("tierbaby-${"a".repeat(40)}-1.png", sharedImageName("a".repeat(40), 1))
        assertEquals("tierbaby-${"a".repeat(40)}-1.png", sharedImageName("a".repeat(41), 1))
    }
}
