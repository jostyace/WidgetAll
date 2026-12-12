package com.jostyace.widgetall.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {

    @Test
    fun `defaults son JSON valido`() {
        val actions = decodeActionFile(Defaults.json)
        assertTrue("deberia haber acciones de ejemplo", actions.size >= 5)
        assertNotNull(actions.firstOrNull { it.id == "freeze_freefire" })
        assertNotNull(actions.firstOrNull { it.id == "toggle_server" })
    }

    @Test
    fun `round trip conserva pasos y tipo`() {
        val original = decodeActionFile(Defaults.json)
        val encoded = encodeActionFile(original)
        val decoded = decodeActionFile(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun `pasos shell sobreviven la serializacion`() {
        val steps = decodeSteps("""[{"type":"shell","cmd":"echo hola"}]""")
        assertEquals(1, steps.size)
        val shell = steps.first() as Step.Shell
        assertEquals("echo hola", shell.cmd)
    }

    @Test
    fun `toggle devuelve on y off`() {
        val toggle = decodeActionFile(Defaults.json).first { it.id == "toggle_server" }
        assertEquals(Action.Kind.TOGGLE, toggle.type)
        assertTrue(toggle.stepsFor(true).isNotEmpty())
        assertTrue(toggle.stepsFor(false).isNotEmpty())
        assertTrue(toggle.stepsFor(null).isNotEmpty())
    }
}
