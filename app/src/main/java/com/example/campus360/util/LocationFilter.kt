package com.example.campus360.util

import com.example.campus360.model.CampusLocation

object LocationFilter {
    fun filterLocations(list: List<CampusLocation>, query: String): List<CampusLocation> {
        val q = query.trim()
        if (q.isEmpty()) return list

        return list.filter { loc ->
            loc.name.contains(q, ignoreCase = true) ||
                    loc.type.contains(q, ignoreCase = true)
        }
    }
}
