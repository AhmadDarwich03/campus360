# Campus360

**Campus360** is a comprehensive Android application designed to help students, staff, and visitors navigate university grounds and buildings. It features a hybrid indoor/outdoor navigation system, enabling seamless transitions between Google Maps for the outdoors and detailed custom floor plans for indoors.

---

## Table of Contents
- [Features](#features)
- [Architecture](#architecture)
  - [System Context](#system-context)
  - [High-Level Design](#high-level-design)
  - [Domain Objects](#domain-objects)
- [User Stories (Summary)](#user-stories-summary)
- [Technology Stack](#technology-stack)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
  - [Prerequisites](#prerequisites)
  - [Installation](#installation)
  - [Configuration (Google Maps + Firebase)](#configuration-google-maps--firebase)
  - [Build / Run / Test](#build--run--test)
- [Contributing](#contributing)
- [License](#license)

---

## Features

- **Interactive Campus Map**
  - **Outdoor Mode**: Google Maps SDK.
  - **Indoor Mode**: Custom GeoJSON layers for building floor plans. :contentReference[oaicite:2]{index=2}

- **Navigation & Pathfinding**
  - Shortest path between two rooms/buildings.
  - “Use My Location” using GPS/FusedLocationProvider.
  - Step-by-step instructions. :contentReference[oaicite:3]{index=3}

- **Search & Discovery**
  - Search for rooms, lecture halls, offices, and facilities (toilets, exits, cafés).
  - Filter map icons by category. :contentReference[oaicite:4]{index=4}

- **User Features**
  - **Favorites**: Save your most-visited locations.
  - **Authentication**: Firebase Auth login.
  - **Dark Mode**: Fully supported system-wide dark theme. :contentReference[oaicite:5]{index=5}

---

## Architecture

Campus360 follows **Clean Architecture principles** + **MVVM** (Model–View–ViewModel) to keep UI, state, and data separated and easy to maintain. :contentReference[oaicite:6]{index=6}

### System Context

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
````



### High-Level Design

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



* **UI Layer**: Fragments (XML) + Jetpack Compose screens.
* **ViewModel Layer**: State management (example: `MapViewModel`).
* **Data Layer**: Repository pattern (example: `CampusRepository`) that talks to Firebase / local caches.

> If your repo contains an `ARCHITECTURE.md`, keep it as the deep-dive document:
>
> * Component diagrams
> * Runtime flows
> * Bigger design notes

### Domain Objects

Core “data objects” used across the app (examples):

* **CampusLocation**: Represents rooms/POIs (name, type, lat/lng, description, etc.).
* **FloorPlan**: Connects a building + floor to a floor plan resource / GeoJSON.
* **UserSettings** (conceptual): Stores preferences like dark mode and language.

---

## User Stories (Summary)

This is a simplified overview of the project user stories used during planning.

| ID  | As a…         | I want to…                                  | So that…                       | Status             |
| --- | ------------- | ------------------------------------------- | ------------------------------ |--------------------|
| US1 | User          | Search for a room by name/number            | I don’t get lost               | ✅ Implemented      |
| US2 | User          | Filter locations by type                    | I can quickly find what I need | ✅ Implemented      |
| US3 | User          | Get visual navigation instructions (arrows) | I know the direction clearly   | ✅ Implemented      |
| US4 | User          | Explore POIs (library, café, etc.)          | I can find campus services     | ✅ Implemented      |
| US5 | New student   | Do a “Getting Started” campus tour          | I learn key places fast        | ✅ Implemented       |
| US6 | User          | Save favorites                              | I can access locations quickly | ✅ Implemented      |
| US7 | Staff         | See room availability                       | I can find a free meeting room | ✅ Implemented         |
| US8 | User          | Toggle Dark Mode                            | It’s comfortable at night      | ✅ Implemented      |
| US9 | Intl. student | Switch language                             | I understand the UI better     | 🟡 Not Implemented |

---

## Technology Stack

* **Language**: Kotlin
* **Architecture**: MVVM (+ clean layering)
* **UI**

    * XML: Activity/Fragment hosting and Google Maps integration
    * Jetpack Compose: Home, Search, Favorites, Map controls
* **Backend**

    * Firebase Authentication
    * Cloud Firestore
* **Maps**

    * Google Maps SDK for Android
    * Google Maps Utils (GeoJSON rendering / geometry helpers)

---

## Project Structure

```mermaid
---
config:
  layout: elk
---
flowchart LR
 subgraph V["VIEW (UI)"]
    direction TB
        MA("MainActivity\nNavHost + Screen routing")
        HOME["HomeScreen"]
        SEARCH["SearchScreen"]
        DETAIL["LocationDetailScreen"]
        FAV["FavoritesScreen"]
        AUTHUI["Login/Register Screens"]
        MAPUI["MapFragment + NavigationControls"]
  end
 subgraph VM["VIEWMODEL (State + UI Logic)"]
    direction TB
        LVM["LocationViewModel\n(fetch + expose locations)"]
        MVM["MapViewModel\n(indoor/outdoor + map state)"]
        AVM["AuthViewModel\n(auth state)"]
  end
 subgraph M["MODEL (Data)"]
    direction TB
        CL["CampusLocation (data class)"]
        USER["User (data class)"]
  end
 subgraph DS["DATA SOURCES"]
    direction TB
        FS[("Firebase Firestore\n(locations, favorites, users)")]
        FA["Firebase Auth"]
        GEO{{"campus_geo.json (GeoJSON)\n(indoor map data)"}}
        GM["Google Maps SDK"]
        GPS["Location Services"]
  end
    MA --> HOME & SEARCH & DETAIL & FAV & AUTHUI & MAPUI
    HOME --> LVM
    SEARCH --> LVM
    DETAIL --> LVM
    FAV --> LVM
    AUTHUI --> AVM
    MAPUI --> MVM
    LVM --> FS & CL
    AVM --> FA & USER
    MVM --> GEO & GM & GPS
    CL -.-> HOME & SEARCH & DETAIL & FAV
    USER -.-> AUTHUI

     MA:::view
     HOME:::view
     SEARCH:::view
     DETAIL:::view
     FAV:::view
     AUTHUI:::view
     MAPUI:::view
     LVM:::vm
     MVM:::vm
     AVM:::vm
     CL:::model
     USER:::model
     FS:::data
     FA:::data
     GEO:::data
     GM:::data
     GPS:::data
    classDef view fill:#e1f5fe,stroke:#01579b,stroke-width:2px,color:#000
    classDef vm fill:#e8f5e9,stroke:#2e7d32,stroke-width:2px,color:#000
    classDef model fill:#fff3e0,stroke:#ef6c00,stroke-width:2px,color:#000
    classDef data fill:#f3e5f5,stroke:#7b1fa2,stroke-width:2px,color:#000
```

---

## Getting Started

### Prerequisites

* Android Studio (recent version)
* JDK 17+
* Android device/emulator on Android 8.0 (API 26) or higher

### Installation

1.  **Clone the repository**
    ```bash
    git clone https://github.com/bth-dipt-pa1469/h25-team23-campus360.git
    cd h25-team23-campus360
    ```



2.  **Configuration (Google Maps + Firebase)**
    
    This project requires secrets for Google Maps and Firebase.
* Download `google-services.json` from Firebase Console
* Put it inside:

```text
app/google-services.json
```

### Build / Run / Test

#### Build (APK)

```bash
./gradlew assembleDebug
```

APK output:

```text
app/build/outputs/apk/debug/
```

#### Run

1. Open the project in Android Studio
2. Sync Gradle
3. Run on an emulator or real device
4. Accept location permission (needed for GPS features)

#### Test

```bash
./gradlew test connectedAndroidTest
```

---

## Contributing

1. Fork the repo
2. Create a branch:

   ```bash
   git checkout -b feature/your-feature
   ```
3. Commit:

   ```bash
   git commit -m "Add: your feature"
   ```
4. Push:

   ```bash
   git push origin feature/your-feature
   ```
5. Open a Pull Request

---

## License

Copyright © 2025 Team 23 (Campus360). All Rights Reserved.
