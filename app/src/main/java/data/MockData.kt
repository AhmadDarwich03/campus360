package com.example.campus360.data

import com.example.campus360.model.CampusLocation

object MockData {
    val locationList = listOf(
        CampusLocation(1, "Room E412", "Lecture Hall", "2nd Floor, Main Bldg"),
        CampusLocation(2, "Starbucks", "Food", "Near the library entrance"),
        CampusLocation(3, "Library", "Study", "Quiet zone open 24/7"),
        CampusLocation(4, "Staff Room B", "Meeting", "Faculty members only"),
        CampusLocation(5, "Gym", "Recreation", "Open 8am - 10pm"),
        CampusLocation(6, "Auditorium", "Event", "Main graduation hall")
    )
}