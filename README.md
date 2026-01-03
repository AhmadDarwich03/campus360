# Campus360

**Campus360** is a comprehensive Android application designed to help students, staff, and visitors navigate university grounds and buildings. It features a hybrid indoor/outdoor navigation system, enabling seamless transitions between Google Maps for the outdoors and detailed custom floor plans for indoors.

---

## Features

*   **Interactive Campus Map**:
    *   **Outdoor Mode**: Powered by Google Maps SDK.
    *   **Indoor Mode**: Custom GeoJSON layers for detailed building floor plans.
*   **Navigation & Pathfinding**:
    *   Find the shortest path between any two rooms or buildings.
    *   "Use My Location" feature using GPS/FusedLocationProvider.
    *   Step-by-step instructions.
*   **Search & Discovery**:
    *   Search for rooms, lecture halls, staff offices, and facilities (toilets, exits, cafes).
    *   Filter map icons by category.
*   **User Features**:
    *   **Favorites**: Save your most-visited locations for quick access.
    *   **Authentication**: Secure login via Firebase Auth.
    *   **Dark Mode**: Fully supported system-wide dark theme.

---

## Architecture

This project follows the **Clean Architecture** principles and **MVVM** pattern.

### System Context

The following diagram illustrates how the Campus360 application interacts with its users and external systems.

```mermaid
C4Context
    title System Context Diagram for Campus360

    Person(user, "User", "Student or Staff member using the app")
    System(app, "Campus360 App", "Android Application for campus navigation")

    System_Ext(firebase, "Firebase", "Auth & Database (Firestore)")
    System_Ext(gmaps, "Google Maps Platform", "Map tiles and location services")
    System_Ext(gps, "GPS/Location Services", "Device location provider")

    Rel(user, app, "Uses", "Touch Interface")
    Rel(app, firebase, "Reads/Writes Data", "HTTPS")
    Rel(app, gmaps, "Requests Map Tiles", "API")
    Rel(app, gps, "Gets Current Location", "System API")
```

### High-Level Design

The app is structured into three main layers: UI, ViewModel, and Data.

```mermaid
graph TD
    subgraph "Android Device"
        UI[UI Layer]
        VM[ViewModel Layer]
        Data[Data Layer]
    end

    UI -->|Observes State| VM
    VM -->|Requests Data| Data
    Data -->|Fetches| Cloud[Firebase / Remote]
```

*   **UI Layer**: Fragments (XML) and Composable functions (Jetpack Compose).
*   **ViewModel Layer**: `MapViewModel` for state management.
*   **Data Layer**: `CampusRepository` handling data from Firestore and local caches.

For a detailed deep-dive into the system architecture, component diagrams, and runtime views, please refer to the [ARCHITECTURE.md](ARCHITECTURE.md) file.

---

## Technology Stack

*   **Language**: Kotlin
*   **Architecture**: MVVM (Model-View-ViewModel)
*   **UI Toolkit**:
    *   **XML**: Activity layouts and MapFragment hosting.
    *   **Jetpack Compose**: Modern UI for Home, Search, Favorites, and Map Controls.
*   **Backend & Cloud**:
    *   **Firebase Authentication**: User identity management.
    *   **Cloud Firestore**: Real-time database for room data and campus metadata.
*   **Maps**:
    *   **Google Maps SDK for Android**: Core mapping engine.
    *   **Google Maps Utils Library**: GeoJSON rendering and geometry handling.

---

## Getting Started

### Prerequisites
*   Android Studio Ladybug (or newer)
*   JDK 17+
*   Android Device or Emulator running Android 8.0 (API 26) or higher.

### Installation

1.  **Clone the repository**
    ```bash
    git clone https://github.com/bth-dipt-pa1469/h25-team23-campus360.git
    cd h25-team23-campus360
    ```

2.  **Configuration Files**
    This project requires secret keys for Google Maps and Firebase.
    *   **Google Maps API Key**:
        *   Create `local.properties` or `app/src/debug/res/values/google_maps_api.xml`.
        *   Add your API key with the `maps_api_key` string resource.
    *   **Firebase**:
        *   Add your `google-services.json` file to the `app/` directory.

3.  **Build and Run**
    *   Open the project in Android Studio.
    *   Sync Gradle files.
    *   Run on an emulator or physical device.

---

## Contributing

1.  Fork the Project
2.  Create your Feature Branch (`git checkout -b feature/AmazingFeature`)
3.  Commit your Changes (`git commit -m 'Add some AmazingFeature'`)
4.  Push to the Branch (`git push origin feature/AmazingFeature`)
5.  Open a Pull Request

---

## License

Distributed under the MIT License. See `LICENSE` for more information.
