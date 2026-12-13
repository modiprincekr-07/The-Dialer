package com.modiprincekr.thedialer.ghost.system

import android.util.Log
import java.io.IOException

data class SimCard(val carrier: String?, val isEmpty: Boolean)

object SimCarriers {

    private const val TAG = "GhostSimCarriers"
    private const val PROPERTY_CARRIER = "gsm.sim.operator.alpha"
    private const val PROPERTY_STATE = "gsm.sim.state"
    private const val STATE_ABSENT = "ABSENT"

    fun read(): List<SimCard> = parse(getprop(PROPERTY_CARRIER), getprop(PROPERTY_STATE))

    fun parse(carriers: String?, states: String?): List<SimCard> {
        val names = split(carriers)
        val slotStates = split(states)
        return List(maxOf(names.size, slotStates.size)) { slot ->
            val empty = slotStates.getOrNull(slot).equals(STATE_ABSENT, ignoreCase = true)
            SimCard(carrier = if (empty) null else names.getOrNull(slot)?.ifEmpty { null }, isEmpty = empty)
        }
    }

    fun isSlotEmpty(slot: Int, cards: List<SimCard>): Boolean =
        cards.isNotEmpty() && (cards.getOrNull(slot)?.isEmpty ?: true)

    fun insertedCount(cards: List<SimCard>): Int? = if (cards.isEmpty()) null else cards.count { !it.isEmpty }

    private fun split(value: String?): List<String> =
        if (value.isNullOrBlank()) emptyList() else value.trim().split(",").map { it.trim() }

    private fun getprop(name: String): String? = try {
        ProcessBuilder("getprop", name).redirectErrorStream(true).start()
            .inputStream.bufferedReader().use { it.readText() }
    } catch (error: IOException) {
        Log.w(TAG, "Could not read $name", error)
        null
    }
}
