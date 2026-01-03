# Architecture Documentation (arc42)

This document follows the [arc42](https://arc42.org/) architecture template to describe the **Campus360** Android application.

---

## 1. Introduction and Goals

**Campus360** is a comprehensive campus navigation and management application designed to help students and staff navigate university grounds and buildings.

### 1.1 Requirements Overview
*   **Interactive Map**: Switch between outdoor (Google Maps) and indoor (custom GeoJSON) views.
*   **Navigation**: Pathfinding between rooms and buildings.
*   **Search**: Find rooms, facilities, and staff offices.
*   **User Management**: Authentication, profile settings, and booking management.
*   **Favorites**: Save frequently visited locations.

### 1.2 Quality Goals
*   **Usability**: Intuitive interface for seamless switching between indoor and outdoor modes.
*   **Performance**: Fast map rendering and path calculation.
*   **Maintainability**: Clear separation of concerns using MVVM.

---

## 2. Architecture Constraints

| Constraint | Description |
| :--- | :--- |
| **Platform** | Android (Kotlin) |
| **Min SDK** | Android 8.0 (API 26) + |
| **UI Toolkit** | Hybrid: Android Views (XML) & Jetpack Compose |
| **Backend** | Firebase (Firestore, Authentication) |
| **Maps** | Google Maps SDK for Android |

---

## 3. Context and Scope

### 3.1 Context Diagram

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

---

## 4. Solution Strategy

The application adopts the **MVVM (Model-View-ViewModel)** architectural pattern to ensure separation of concerns and testability.

*   **UI Layer**: A hybrid approach.
    *   **Activities/Fragments**: `MainActivity` orchestrates navigation; `MapFragment` hosts the map.
    *   **Jetpack Compose**: Used for modern, reactive UI components (e.g., `HomeScreen`, `SearchScreen`, `IndoorMap` controls).
*   **ViewModel Layer**: Manages UI state and survives configuration changes (`MapViewModel`, `AuthViewModel`).
*   **Data Layer**: Follows the Repository pattern (`CampusRepository`) to abstract data sources (Firebase, Cache).

---

## 5. Building Block View

### 5.1 Level 1: Whitebox Overview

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

### 5.2 Level 2: Component Detail

#### UI Layer components
*   **MainActivity**: The single entry point. Manages bottom navigation and switches between the Map fragment and Compose screens.
*   **MapFragment**: Complex controller that handles the Google Map instance, GeoJSON indoor layers, and path rendering.
*   **Screens (Compose)**: `HomeScreen`, `SearchScreen`, `FavoritesScreen`, `SettingsScreen`, `LoginScreen`.

#### Logic & State
*   **MapViewModel**: Holds state for map mode (Indoor/Outdoor), selected floor, and location data.
*   **AuthViewModel**: Manages user authentication state using Firebase Auth.
*   **NavigationGraph**: A utility class responsible for calculating shortest paths (Dijkstra/BFS) on the indoor map graph.

#### Data Layer
*   **CampusRepository**: Singleton object.
    *   Functions as a Single Source of Truth.
    *   Caches data in-memory.
    *   Syncs with Firestore (`rooms` collection).
*   **FirebaseFirestore**: Remote database.

```mermaid
classDiagram
    class MainActivity {
        +BottomNavigationView bottomNav
        +switchScreen()
    }
    class MapFragment {
        +GoogleMap googleMap
        +GeoJsonLayer indoorLayer
        +drawPath()
    }
    class MapViewModel {
        +LiveData isIndoorMode
        +LiveData locations
        +toggleMapMode()
    }
    class CampusRepository {
        -List cache
        +getLocations()
        +refreshLocations()
    }

    MainActivity --> MapFragment : Hosts
    MapFragment --> MapViewModel : Observes
    MapViewModel --> CampusRepository : Uses
```

---

## 6. Runtime View

### 6.1 Scenario: User Navigation
When a user selects a destination and starts navigation:

```mermaid
sequenceDiagram
    participant User
    participant View as MapFragment
    participant Graph as NavigationGraph
    participant GMap as GoogleMap

    User->>View: Clicks "Start Navigation"
    View->>Graph: findShortestPath(start, end)
    Graph-->>View: Returns List<LatLng>
    View->>View: Generates Instructions
    View->>GMap: addPolyline(path)
    GMap-->>User: Shows Route on Map
```

### 6.2 Scenario: Data Loading
How data flows from the backend to the UI:

```mermaid
sequenceDiagram
    participant UI as HomeScreen
    participant VM as Auth/Map ViewModel
    participant Repo as CampusRepository
    participant Fire as Firestore

    UI->>VM: Request Data
    VM->>Repo: ensureLoaded()
    alt Data Cached
        Repo-->>VM: Return Cached List
    else Data Missing
        Repo->>Fire: get("rooms")
        Fire-->>Repo: Documents Snapshot
        Repo->>Repo: Parse & Cache
        Repo-->>VM: Return List
    end
    VM-->>UI: Update State (Composable Recomposition)
```

---

## 7. Deployment View

The application is packaged as a standard Android APK/AAB file.

*   **Client**: Android Smartphone (running Android 8.0+).
*   **Server**: Serverless architecture managed by Google Firebase.

---

## 8. Cross-cutting Concepts

### 8.1 Authentication
Authentication is handled via **Firebase Auth**. The `AuthViewModel` exposes the current user state (`user` Flow) which is observed by `MainActivity` to direct the user to the Login screen or protect specific routes (e.g., Bookings).

### 8.2 Location Services
The app uses **Google Play Services Location** (FusedLocationProvider) to get the user's real-time position. This is critical for the "Use My Location" feature in navigation. Permission handling is implemented in `MapFragment`.

### 8.3 Theming
The app supports Day/Night themes.
*   **Views**: Managed by `AppCompatDelegate`.
*   **Compose**: Managed by `Campus360Theme` wrapper.

---

## 9. Data Model (Glossary)

The core domain entity is `CampusLocation`.

| Field | Type | Description |
| :--- | :--- | :--- |
| `id` | Int | Unique identifier (often mapped from mockId). |
| `name` | String | Display name of the room/building. |
| `type` | String | Category (e.g., "Room", "Hallway", "Exit"). |
| `latitude` | Double | Geo-coordinate. |
| `longitude` | Double | Geo-coordinate. |
| `isFavorite` | Boolean | Local state for user favorites. |

---
