package com.modiprincekr.thedialer.ghost.domain

object WorkProfileTrigger {

    enum class Action { TURN_ON, TURN_OFF, NONE }

    fun action(profilePaused: Boolean, isOn: Boolean, ownsMode: Boolean): Action = when {
        profilePaused && !isOn -> Action.TURN_ON
        !profilePaused && isOn && ownsMode -> Action.TURN_OFF
        else -> Action.NONE
    }
}
