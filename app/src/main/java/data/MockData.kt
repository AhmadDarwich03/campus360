package com.example.campus360.data

import com.example.campus360.model.CampusLocation

object MockData {
    val locationList = listOf(
        // --- 8 CLASSROOMS (Derived from your GeoJSON) ---
        CampusLocation(
            id = 1,
            name = "Room J1610",
            type = "Classroom",
            description = "J-Wing, Upper Hallway",
            latitude = 56.183300,
            longitude = 15.590600
        ),
        CampusLocation(
            id = 2,
            name = "Room J1620",
            type = "Classroom",
            description = "J-Wing, Upper Hallway",
            latitude = 56.183200,
            longitude = 15.590650
        ),
        CampusLocation(
            id = 3,
            name = "Room J1630",
            type = "Classroom",
            description = "J-Wing, Mid Hallway",
            latitude = 56.183100,
            longitude = 15.590700
        ),
        CampusLocation(
            id = 4,
            name = "Room J1640",
            type = "Classroom",
            description = "J-Wing, Mid Hallway",
            latitude = 56.183000,
            longitude = 15.590750
        ),
        CampusLocation(
            id = 5,
            name = "Room J1650",
            type = "Classroom",
            description = "J-Wing, Lower Hallway",
            latitude = 56.182950,
            longitude = 15.590850
        ),
        CampusLocation(
            id = 6,
            name = "Room J1360",
            type = "Classroom",
            description = "Inner Corridor, Near Cafeteria",
            latitude = 56.182900,
            longitude = 15.590700
        ),
        CampusLocation(
            id = 7,
            name = "Room J1270",
            type = "Classroom",
            description = "Ground Floor, South Wing",
            latitude = 56.182800,
            longitude = 15.590450
        ),
        CampusLocation(
            id = 8,
            name = "Room J1280",
            type = "Classroom",
            description = "Ground Floor, South Wing",
            latitude = 56.182700,
            longitude = 15.590500
        ),

        // --- SPECIAL ROOMS ---
        CampusLocation(
            id = 9,
            name = "MultiSalen (J1504)",
            type = "Auditorium",
            description = "Large Lecture Hall",
            latitude = 56.183350,
            longitude = 15.590100
        ),

        // --- AMENITIES ---
        CampusLocation(
            id = 10,
            name = "Cafeteria",
            type = "Food",
            description = "Coffee, Snacks & Lunch",
            latitude = 56.182880,
            longitude = 15.590400
        ),
        CampusLocation(
            id = 11,
            name = "Dining Area",
            type = "Food",
            description = "Seating Area",
            latitude = 56.182900,
            longitude = 15.590200
        ),
        CampusLocation(
            id = 12,
            name = "Toilets",
            type = "Amenity",
            description = "Restrooms (Ground Floor)",
            latitude = 56.182650,
            longitude = 15.590550
        ),

        // --- EXITS ---
        CampusLocation(
            id = 13,
            name = "Main Exit",
            type = "Exit",
            description = "South Emergency Exit",
            latitude = 56.182548,
            longitude = 15.590482
        ),
        CampusLocation(
            id = 14,
            name = "Rear Exit",
            type = "Exit",
            description = "North Parking Access",
            latitude = 56.183236,
            longitude = 15.590186
        )
    )
}