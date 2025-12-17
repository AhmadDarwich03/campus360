# Campus360

[![Android CI](https://github.com/bth-dipt-pa1469/h25-team23-campus360/actions/workflows/android.yml/badge.svg)](https://github.com/bth-dipt-pa1469/h25-team23-campus360/actions/workflows/android.yml)

## Introduction

**Campus360** is a modern, hybrid Android application designed to help students, staff, and visitors navigate the complex layouts of university campuses. Unlike standard GPS apps that stop at the front door, Campus360 provides detailed **indoor navigation**, allowing users to find specific lecture halls, meeting rooms, and amenities (like cafés or libraries) with ease.

The app addresses common challenges such as getting lost in large buildings, finding available meeting spaces, and accessing campus resources quickly.

**Key Features:**
* **Indoor & Outdoor Navigation:** Seamlessly switch between Google Maps (Outdoor) and custom Floor Plans (Indoor).
* **Smart Search:** Quickly find rooms by name ("E412") or category ("Café").
* **Personalization:** Save favorite locations, switch languages, and toggle Dark Mode.
* **Role-Based Features:** Specific tools for students (finding classes) and staff (finding meeting rooms).

## Architecture Overview

Campus360 utilizes a **Hybrid Architecture** that combines the stability of standard Android Views (XML) with the modern interactivity of **Jetpack Compose**. The project follows the **Model-View-ViewModel (MVVM)** design pattern to ensure clean separation of concerns and testability.

### High-Level Architecture
1.  **View (UI):**
    * **XML/Fragments:** Handles the main navigation container (`MainActivity`, `BottomNavigationView`) and the Google Maps SDK integration.
    * **Jetpack Compose:** Handles the interactive indoor floor plans and dynamic overlays.
2.  **ViewModel (Logic):** Manages the app state (e.g., `isIndoorMode`, `selectedFloor`) and handles business logic.
3.  **Model (Data):**
    * **Repository:** The single source of truth for app data.
    * **Domain Objects:** Structured data classes (e.g., `CampusLocation`) that define rooms and POIs.

```mermaid
classDiagram
    direction LR
    %% UI Layer
    class MainActivity {
        +UI Container (XML)
        +MapFragment
    }
    
    %% Logic Layer
    class MapViewModel {
        +StateFlow uiState
        +toggleMapMode()
    }

    %% Data Layer
    class CampusRepository {
        +getLocations()
    }
    class MockData {
        +List~CampusLocation~
    }

    MainActivity --> MapViewModel : Observes State
    MapViewModel --> CampusRepository : Requests Data
    CampusRepository --> MockData : Fetches
```
## User Stories
| # | As a... | I want to... | So that... | Acceptance Criteria |
|---|---|---|---|---|
| US1 | User | Search for a lecture room by name or number | I can arrive on time without confusion. | 1. Input accepts room name/number.<br>2. Displays matching results.<br>3. Selecting result shows map route. |
| US2 | User | Filter locations based on their type | I have an overview of all specific rooms (e.g., meeting rooms). | 1. Filters available (Classroom, Café, etc.).<br>2. Map updates instantly on selection.<br>3. Only relevant pins displayed. |
| US3 | User | Get visual navigation instructions | I know exactly which direction to go. | 1. On-screen arrow shows direction.<br>2. Step-by-step text/image instructions.<br>3. Route updates if user goes off track. |
| US4 | User | Explore points of interest (POIs) | I can experience campus life (Library, Cafeteria). | 1. List of POIs displayed.<br>2. POI details (hours, function) shown.<br>3. "Navigate Here" button works. |
| US5 | New Student | See a "Getting Started" campus tour | I can learn where the most important places are. | 1. Tour highlights 5+ key locations.<br>2. User can Start/Pause/End tour.<br>3. Map updates automatically between stops. |
| US6 | User | Bookmark favorite rooms or locations | I can access them quickly later. | 1. "Add to Favorites" button on room details.<br>2. Favorites list viewable/editable.<br>3. Favorites appear at top of search. |
| US7 | Staff | Access room availability | I can find a free meeting room quickly. | 1. Calendar shows Available/Occupied status.<br>2. Filter for "Available Now".<br>3. Direct navigation to free room. |
| US8 | User | Toggle "Dark Mode" | The app is comfortable to use at night. | 1. Settings toggle available.<br>2. UI colors invert (Dark BG/Light Text).<br>3. Preference persists on restart. |
| US9 | Intl. Student | Switch app language | I can understand the interface better. | 1. Language selector in Settings.<br>2. Supports English & Local Language.<br>3. Text updates immediately. |

## Development Status
[x] US1 (Search)
[x] US2 (Filtering)
[ ] US3 (Visual Navigation/Arrows)
[x] US4 (Explore POIs)
[ ] US5 (Campus Tour)
[x] US6 (Favorites)
[ ] US7 (Staff Availability)
[x] US8 (Dark Mode)
[x] US9 (Language Switch)

## How to Use
### Build
To build the application APK, run the following command in your terminal:

```bash
./gradlew assembleDebug
```
The output APK will be located in `app/build/outputs/apk/debug/`.

### Test
To run the automated Unit and Instrumented tests:

```bash
./gradlew test connectedAndroidTest
```

### Run
1. Open the project in Android Studio.
2. Select an emulator (Pixel 6 API 30+ recommended) or connect a physical Android device.
3. Click the **Run** button (Green Play Icon) or press `Shift + F10`.
4. Ensure **Location Permissions** are granted for the GPS features to work.

## License
Copyright © 2025 Team 23 (Campus360). All Rights Reserved.
