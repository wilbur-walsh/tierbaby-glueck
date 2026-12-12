package de.tierbaby.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class LaunchRequestTest {
    @Test
    fun exposesAnimalId() {
        val requests: List<LaunchRequest> =
            listOf(LaunchRequest.NamePrompt("a"), LaunchRequest.ShowAnimal("a"))
        requests.forEach { assertEquals("a", it.animalId) }
    }

    @Test
    fun messageIsOptional() {
        assertEquals(null, LaunchRequest.ShowAnimal("a").message)
        assertEquals("Hallo", LaunchRequest.ShowAnimal("a", "Hallo").message)
    }

    @Test
    fun equalityDependsOnTypeAndId() {
        assertEquals(LaunchRequest.NamePrompt("a"), LaunchRequest.NamePrompt("a"))
        assertNotEquals(LaunchRequest.NamePrompt("a"), LaunchRequest.NamePrompt("b"))
        val prompt: LaunchRequest = LaunchRequest.NamePrompt("a")
        assertNotEquals(prompt, LaunchRequest.ShowAnimal("a"))
    }
}
