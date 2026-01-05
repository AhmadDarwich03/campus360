# Campus360

**Campus360** is a comprehensive Android application designed to help students, staff, and visitors navigate university grounds and buildings. It features a hybrid indoor/outdoor navigation system, enabling seamless transitions between Google Maps for the outdoors and detailed custom floor plans for indoors.

---

## Table of Contents
- [Features](#features)
- [Architecture](#architecture)
  - [System Context](#system-context)
  - [High-Level Design](#high-level-design)
- [User Stories (Summary)](#user-stories-summary)
- [Getting Started](#getting-started)
  - [Prerequisites](#prerequisites)
  - [Installation](#installation)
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

![Architecture Diagram](Diagram.png)
---

## User Stories (Summary)

This is a simplified overview of the project user stories used during planning.

| ID  | As a…         | I want to…                                  | So that…                       | Status             |
| --- | ------------- | ------------------------------------------- | ------------------------------ |--------------------|
| US1 | User          | Search for a room by name/number            | I don’t get lost               | ✅ Implemented      |
| US2 | User          | Filter locations by type                    | I can quickly find what I need | ✅ Implemented      |
| US3 | User          | Get visual navigation instructions (arrows) | I know the direction clearly   | ✅ Implemented      |
| US4 | User          | Explore POIs (library, café, etc.)          | I can find campus services     | ✅ Implemented      |
| US5 | New student   | Do a “Getting Started” campus tour          | I learn key places fast        | 🟡 Not Implemented |
| US6 | User          | Save favorites                              | I can access locations quickly | ✅ Implemented      |
| US7 | Staff         | See room availability                       | I can find a free meeting room | ✅ Implemented      |
| US8 | User          | Toggle Dark Mode                            | It’s comfortable at night      | ✅ Implemented      |
| US9 | Intl. student | Switch language                             | I understand the UI better     | ✅ Implemented      |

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
