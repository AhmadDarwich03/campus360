package com.example.campus360.data

import com.example.campus360.model.CampusLocation

object MockData {
    val locationList = listOf(
        CampusLocation(
            id = 1,
            name = "Room E412",
            type = "Lecture Hall",
            description = "2nd Floor, Main Bldg",
            latitude = 56.181200,
            longitude = 15.590100
        ),
        CampusLocation(
            id = 2,
            name = "Starbucks",
            type = "Food",
            description = "Near the library entrance",
            latitude = 56.181350,
            longitude = 15.589900
        ),
        CampusLocation(
            id = 3,
            name = "Library",
            type = "Study",
            description = "Quiet zone open 24/7",
            latitude = 56.181500,
            longitude = 15.590300
        ),
        CampusLocation(1, "Room E412", "Lecture Hall", "2nd Floor, Main Bldg", false),
        CampusLocation(2, "Starbucks", "Food", "Near the library entrance", false),
        CampusLocation(3, "Library", "Study", "Quiet zone open 24/7", false),
        CampusLocation(4, "Staff Room B", "Meeting", "Faculty members only", true),
        CampusLocation(5, "Gym", "Recreation", "Open 8am - 10pm", true),
        CampusLocation(6, "Auditorium", "Event", "Main graduation hall", true)
    )
}