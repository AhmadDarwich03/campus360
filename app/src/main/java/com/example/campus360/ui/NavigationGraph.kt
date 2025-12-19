package com.example.campus360.ui

import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.SphericalUtil
import com.google.maps.android.data.geojson.GeoJsonLayer
import com.google.maps.android.data.geojson.GeoJsonLineString
import java.util.PriorityQueue

class NavigationGraph {
    // Stores the graph: Node -> List of Neighbors
    private val adjacencyList = mutableMapOf<LatLng, MutableList<LatLng>>()

    // Snapping distance (in meters). If lines are within 2 meters, we connect them.
    private val SNAP_TOLERANCE_METERS = 2.0

    /**
     * Reads the GeoJSON paths and builds the graph
     */
    fun buildGraph(layer: GeoJsonLayer) {
        adjacencyList.clear()

        for (feature in layer.features) {
            // We only care about the LineStrings (The Paths you drew)
            if (feature.geometry is GeoJsonLineString) {
                val lineString = feature.geometry as GeoJsonLineString
                val coordinates = lineString.coordinates

                // Connect every point in the line to the next one
                for (i in 0 until coordinates.size - 1) {
                    val p1 = coordinates[i]
                    val p2 = coordinates[i + 1]
                    addEdge(p1, p2)
                }
            }
        }
    }

    private fun addEdge(a: LatLng, b: LatLng) {
        val nodeA = getOrAddNode(a)
        val nodeB = getOrAddNode(b)

        adjacencyList.putIfAbsent(nodeA, mutableListOf())
        adjacencyList.putIfAbsent(nodeB, mutableListOf())

        adjacencyList[nodeA]?.add(nodeB)
        adjacencyList[nodeB]?.add(nodeA)
    }

    private fun getOrAddNode(rawPoint: LatLng): LatLng {
        for (existingNode in adjacencyList.keys) {
            if (SphericalUtil.computeDistanceBetween(rawPoint, existingNode) < SNAP_TOLERANCE_METERS) {
                return existingNode
            }
        }
        return rawPoint
    }

    fun getNearestNode(target: LatLng): LatLng? {
        var closestNode: LatLng? = null
        var minDistance = Double.MAX_VALUE

        for (node in adjacencyList.keys) {
            val dist = SphericalUtil.computeDistanceBetween(target, node)
            if (dist < minDistance) {
                minDistance = dist
                closestNode = node
            }
        }
        // Only snap if reasonably close (within 10 meters)
        return if (minDistance < 10.0) closestNode else null
    }

    /**
     * Dijkstra's Algorithm for Shortest Path
     */
    fun findShortestPath(start: LatLng, end: LatLng): List<LatLng> {
        val startNode = getNearestNode(start) ?: return emptyList()
        val endNode = getNearestNode(end) ?: return emptyList()

        val distances = mutableMapOf<LatLng, Double>().withDefault { Double.MAX_VALUE }
        val previousNodes = mutableMapOf<LatLng, LatLng>()
        val queue = PriorityQueue<Pair<LatLng, Double>>(compareBy { it.second })

        distances[startNode] = 0.0
        queue.add(startNode to 0.0)

        while (queue.isNotEmpty()) {
            val (current, currentDist) = queue.poll()
            if (current == endNode) break

            adjacencyList[current]?.forEach { neighbor ->
                val dist = SphericalUtil.computeDistanceBetween(current, neighbor)
                val newDist = currentDist + dist
                if (newDist < distances.getValue(neighbor)) {
                    distances[neighbor] = newDist
                    previousNodes[neighbor] = current
                    queue.add(neighbor to newDist)
                }
            }
        }

        val path = mutableListOf<LatLng>()
        var curr: LatLng? = endNode
        while (curr != null) {
            path.add(curr)
            curr = previousNodes[curr]
        }
        return path.reversed()
    }
}