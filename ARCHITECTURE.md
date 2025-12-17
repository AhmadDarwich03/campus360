# Architecture
This document provides a detailed overview of the Campus360 application's architecture.

## Overview
The application follows the Model-View-ViewModel (MVVM) architecture pattern, which separates the UI from the business logic and data. This separation of concerns makes the app more modular, testable, and maintainable.

The app is built using a Hybrid UI approach, leveraging the best of both worlds:

*   **UI:** Standard Android Views (XML) for the main structure and Jetpack Compose for complex interactive components (Indoor Map).
*   **Architecture Components:** ViewModel and LiveData for managing UI-related state.
*   **Data Layer:** Repositories for abstracting data sources and separating them from the UI.

## Architecture Diagram
```mermaid
graph TD
    subgraph "UI Layer (View)"
        A[MapFragment.kt]
        style A fill:#e1f5fe
    end

    subgraph "ViewModel Layer"
        B(MapViewModel.kt)
        style B fill:#fff9c4
    end

    subgraph "Data Layer"
        C{CampusRepository.kt}
        D[CampusLocation.kt]
        E[MockData.kt]
        style C fill:#e8f5e9
        style D fill:#e8f5e9
        style E fill:#e8f5e9
    end

    A -- "Observes LiveData" --> B
    B -- "Requests Data" --> C
    C -- "Fetches from" --> E
    C -- "Returns List<CampusLocation>" --> B
```

## Runtime Interaction
The following sequence diagram illustrates the interaction between the different components of the app when the user opens the Map screen.

```mermaid
sequenceDiagram
    participant View as MapFragment.kt
    participant ViewModel as MapViewModel.kt
    participant Repository as CampusRepository.kt
    participant DataSource as MockData.kt

    View->>+ViewModel: onViewCreated() (Fragment Starts)
    ViewModel->>+Repository: getLocations()
    Repository->>+DataSource: Access static list
    DataSource-->>-Repository: returns List<CampusLocation>
    Repository-->>-ViewModel: returns List<CampusLocation>
    ViewModel->>ViewModel: _locations.value = data
    Note right of ViewModel: Updates LiveData State
    ViewModel-->>-View: Observer triggers (UI Update)
    View->>View: Renders Google Map Markers
```

## UI Layer
The UI layer is responsible for displaying the application's data to the user.

*   `MainActivity.kt`: The main container that handles navigation (BottomNavigationView) and hosts the fragments.
*   `MapFragment.kt`: The specific View for the mapping feature. It observes the MapViewModel and handles the switching between the Google Map (XML) and the Indoor Map (Jetpack Compose).

## ViewModel Layer
The ViewModel layer acts as a bridge between the UI and the data layer. It holds and manages UI-related data in a lifecycle-conscious way.

*   `MapViewModel.kt`: This class manages the state of the map screen, including:
    *   The list of CampusLocation objects.
    *   The toggle state between Indoor and Outdoor modes.
    *   The currently selected floor number for the indoor map.

## Data Layer
The data layer is responsible for providing the application with data from various sources.

*   `CampusRepository.kt`: The single source of truth for data. It abstracts where the data comes from, so the ViewModel doesn't need to know if it's mock data or a real API.
*   `model/CampusLocation.kt`: The data model representing a location (name, coordinates, type).
*   `data/MockData.kt`: A static data source used for prototyping and development.
