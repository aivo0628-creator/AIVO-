package com.aivo.shared.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MicrophoneConsentTest {
    @Test
    fun newSessionStartsWithMicrophoneOff() {
        val consent = MicrophoneConsent.newSession()
        assertEquals(MicrophoneState.OFF, consent.state)
        assertFalse(consent.isMicrophoneEnabled)
    }

    @Test
    fun explicitUserActionCanEnableMicrophone() {
        val consent = MicrophoneConsent.newSession()
            .enableAfterExplicitUserAction(userInitiated = true)
        assertEquals(MicrophoneState.LISTENING, consent.state)
        assertTrue(consent.isMicrophoneEnabled)
    }

    @Test(expected = IllegalArgumentException::class)
    fun activationWithoutExplicitUserActionIsRejected() {
        MicrophoneConsent.newSession()
            .enableAfterExplicitUserAction(userInitiated = false)
    }

    @Test
    fun microphoneCanAlwaysBeTurnedOff() {
        val consent = MicrophoneConsent.newSession()
            .enableAfterExplicitUserAction(userInitiated = true)
            .turnOff()
        assertEquals(MicrophoneState.OFF, consent.state)
        assertFalse(consent.isMicrophoneEnabled)
    }
}
