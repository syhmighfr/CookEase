package com.practice.recipesapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProfileTest {
    @Test fun trimsAndValidatesNames() {
        assertEquals("Nur Aina", profileName("  Nur Aina  "))
        assertEquals("a".repeat(60), profileName("a".repeat(60)))
        assertNull(profileName("a".repeat(61)))
        assertNull(profileName("   "))
        assertNull(profileName("one\ntwo"))
    }

    @Test fun prefersSavedProfileAndFallsBackForExistingAccounts() {
        assertEquals("Aina", initialName("Aina", "Nur"))
        assertEquals("Nur", initialName(null, "Nur"))
        assertEquals("", initialName(null, null))
    }
}
