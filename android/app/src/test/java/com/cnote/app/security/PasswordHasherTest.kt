package com.cnote.app.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {

    @Test
    fun hashAndVerifyPin_succeedsForMatchingPinAndFailsForWrongPin() {
        val hashed = PasswordHasher.hashSecret("2580")
        assertTrue(PasswordHasher.verifySecret("2580", hashed))
        assertFalse(PasswordHasher.verifySecret("2581", hashed))
        assertFalse(PasswordHasher.verifySecret("", hashed))
    }

    @Test
    fun hashSecret_usesUniqueSaltPerInvocation() {
        val h1 = PasswordHasher.hashSecret("0-1-2-5-8")
        val h2 = PasswordHasher.hashSecret("0-1-2-5-8")
        assertNotEquals(h1.saltBase64, h2.saltBase64)
        assertNotEquals(h1.hashBase64, h2.hashBase64)
        assertTrue(PasswordHasher.verifySecret("0-1-2-5-8", h1))
        assertTrue(PasswordHasher.verifySecret("0-1-2-5-8", h2))
    }

    @Test
    fun verifySecret_supportsUnicodeSecurityAnswers() {
        val hashed = PasswordHasher.hashSecret("橘猫小白")
        assertTrue(PasswordHasher.verifySecret("橘猫小白", hashed))
        assertFalse(PasswordHasher.verifySecret("橘猫小黑", hashed))
    }
}
