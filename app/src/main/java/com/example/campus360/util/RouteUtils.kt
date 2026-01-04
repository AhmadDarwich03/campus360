package com.example.campus360.util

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
     * Simple data class to avoid dependency on Android LatLng in unit tests (and core logic).
     */
    data class NavPoint(val latitude: Double, val longitude: Double)

    fun generateInstructions(path: List<LatLng>): List<Instruction> {
        return generateInstructionsFromPoints(path.map { NavPoint(it.latitude, it.longitude) })
    }

    /**
     * Analyzes a list of points and returns a list of human-readable instructions.
     * Use this method for testing or with pure data classes.
     */
    fun generateInstructionsFromPoints(path: List<NavPoint>): List<Instruction> {
        if (path.size < 2) return emptyList()

        val instructions = mutableListOf<Instruction>()
        instructions.add(Instruction("Start navigation", 0, InstructionType.START))

        // We process the path in segments (3 points at a time to calculate angles)
        // Or simply distance accumulation for straight lines.

        var currentSegmentDist = 0.0

        for (i in 0 until path.size - 1) {
            val p1 = path[i]
            val p2 = path[i+1]

            val dist = calculateDistance(p1, p2)
            currentSegmentDist += dist

            // If this is the last point
            if (i == path.size - 2) {
                instructions.add(Instruction("Walk ${currentSegmentDist.toInt()}m to destination", currentSegmentDist.toInt(), InstructionType.ARRIVE))
                break
            }

            // Check for Turn (Need p3)
            if (i < path.size - 2) {
                val p3 = path[i+2]
                val turnType = getTurnType(p1, p2, p3)

                if (turnType != InstructionType.STRAIGHT) {
                    // We found a turn, so dump the accumulated "Straight" distance
                    instructions.add(Instruction("Go straight for ${currentSegmentDist.toInt()}m", currentSegmentDist.toInt(), InstructionType.STRAIGHT))

                    // Add the Turn instruction
                    val turnText = if (turnType == InstructionType.LEFT) "Turn Left" else "Turn Right"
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
        // Normalize to -180 to +180
        while (angleDiff > 180) angleDiff -= 360
        while (angleDiff < -180) angleDiff += 360

        // Thresholds for what counts as a "Turn" vs just a curved hallway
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