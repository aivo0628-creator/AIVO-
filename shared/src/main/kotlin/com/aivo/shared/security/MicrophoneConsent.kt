package com.aivo.shared.security

/**
 * Models microphone consent without opening or activating an audio device.
 * A new app session always starts in OFF state.
 */
enum class MicrophoneState {
    OFF,
    LISTENING
}

data class MicrophoneConsent private constructor(
    val state: MicrophoneState
) {
    val isMicrophoneEnabled: Boolean
        get() = state == MicrophoneState.LISTENING

    fun enableAfterExplicitUserAction(userInitiated: Boolean): MicrophoneConsent {
        require(userInitiated) { "Microphone activation requires an explicit user action." }
        return MicrophoneConsent(MicrophoneState.LISTENING)
    }

    fun turnOff(): MicrophoneConsent = MicrophoneConsent(MicrophoneState.OFF)

    companion object {
        fun newSession(): MicrophoneConsent = MicrophoneConsent(MicrophoneState.OFF)
    }
}
