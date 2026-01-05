package com.example.campus360.util

import android.content.Context
import com.example.campus360.R
import com.google.android.gms.maps.model.LatLng
import kotlin.math.*

object RouteUtils {

    data class Instruction(
        val text: String,
        val distanceMeters: Int,
        val iconType: InstructionType
    )

    enum class InstructionType { STRAIGHT, LEFT, RIGHT, ARRIVE, START }

    /**
     * Simple data class to avoid dependency on Android LatLng in unit tests.
     */
    data class NavPoint(val latitude: Double, val longitude: Double)

    // CHANGED: Added 'context' parameter
    fun generateInstructions(context: Context, path: List<LatLng>): List<Instruction> {
        return generateInstructionsFromPoints(context, path.map { NavPoint(it.latitude, it.longitude) })
    }

    /**
     * Analyzes a list of points and returns a list of human-readable instructions.
     */
    // CHANGED: Added 'context' parameter
    fun generateInstructionsFromPoints(context: Context, path: List<NavPoint>): List<Instruction> {
        if (path.size < 2) return emptyList()

        val instructions = mutableListOf<Instruction>()

        // FIX: Use String Resource for "Start navigation"
        instructions.add(Instruction(context.getString(R.string.nav_instruction_start), 0, InstructionType.START))

        var currentSegmentDist = 0.0

        for (i in 0 until path.size - 1) {
            val p1 = path[i]
            val p2 = path[i+1]

            val dist = calculateDistance(p1, p2)
            currentSegmentDist += dist

            // If this is the last point
            if (i == path.size - 2) {
                // FIX: Use String Resource for "Walk Xm to destination"
                val text = "${context.getString(R.string.nav_instruction_walk)} ${currentSegmentDist.toInt()}m ${context.getString(R.string.nav_instruction_arrive)}"
                instructions.add(Instruction(text, currentSegmentDist.toInt(), InstructionType.ARRIVE))
                break
            }

            // Check for Turn (Need p3)
            if (i < path.size - 2) {
                val p3 = path[i+2]
                val turnType = getTurnType(p1, p2, p3)

                if (turnType != InstructionType.STRAIGHT) {
                    // We found a turn, so dump the accumulated "Straight" distance
                    // FIX: Use String Resource for "Go straight"
                    val straightText = "${context.getString(R.string.nav_instruction_straight)} ${currentSegmentDist.toInt()}m"
                    instructions.add(Instruction(straightText, currentSegmentDist.toInt(), InstructionType.STRAIGHT))

                    // Add the Turn instruction
                    // FIX: Use String Resources for Turns
                    val turnText = if (turnType == InstructionType.LEFT)
                        context.getString(R.string.nav_instruction_left)
                    else
                        context.getString(R.string.nav_instruction_right)

                    instructions.add(Instruction(turnText, 0, turnType))

                    // Reset distance for next segment
                    currentSegmentDist = 0.0
                }
            }
        }

        return instructions
    }

    // --- GEOMETRY MATH ---

    private fun calculateDistance(p1: NavPoint, p2: NavPoint): Double {
        val R = 6371e3 // Earth radius in meters
        val lat1 = Math.toRadians(p1.latitude)
        val lat2 = Math.toRadians(p2.latitude)
        val dLat = Math.toRadians(p2.latitude - p1.latitude)
        val dLon = Math.toRadians(p2.longitude - p1.longitude)

        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(lat1) * cos(lat2) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return R * c
    }

    private fun getTurnType(p1: NavPoint, p2: NavPoint, p3: NavPoint): InstructionType {
        val bearing1 = calculateBearing(p1, p2)
        val bearing2 = calculateBearing(p2, p3)

        var angleDiff = bearing2 - bearing1
        while (angleDiff > 180) angleDiff -= 360
        while (angleDiff < -180) angleDiff += 360

        return when {
            angleDiff < -45 -> InstructionType.LEFT
            angleDiff > 45 -> InstructionType.RIGHT
            else -> InstructionType.STRAIGHT
        }
    }

    private fun calculateBearing(p1: NavPoint, p2: NavPoint): Double {
        val lat1 = Math.toRadians(p1.latitude)
        val lat2 = Math.toRadians(p2.latitude)
        val dLon = Math.toRadians(p2.longitude - p1.longitude)

        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        return Math.toDegrees(atan2(y, x))
    }
}