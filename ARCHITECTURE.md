# Architecture

This document provides a detailed overview of the Campus360 application's architecture.

## Overview

The application follows the Model-View-ViewModel (MVVM) architecture pattern, which separates the UI from the business logic and data. This separation of concerns makes the app more modular, testable, and maintainable.

The app is built using modern Android development technologies, including:

*   **UI:** Jetpack Compose for a declarative and modern UI.
*   **Architecture Components:** ViewModel for managing UI-related data.
*   **Data Layer:** Repositories for abstracting data sources.

## Architecture Diagram

```mermaid
graph TD
    subgraph "UI Layer"
        A[MainActivity.kt] --> B(CampusViewModel.kt)
        B -- "Exposes LiveData" --> A
    end

    subgraph "ViewModel Layer"
        B --> C{CampusRepository.kt}
    end

    subgraph "Data Layer"
        C --> D[CampusLocation.kt]
        C --> E[MockData.kt]
    end
```

## Runtime Interaction

The following sequence diagram illustrates the interaction between the different components of the app at runtime when fetching and displaying data.

```mermaid
sequenceDiagram
    participant View as MainActivity.kt
    participant ViewModel as CampusViewModel.kt
    participant Repository as CampusRepository.kt
    participant DataSource as MockData.kt

    View->>+ViewModel: User initiates data fetch (e.g., on-screen load)
    ViewModel->>+Repository: getCampusLocations()
    Repository->>+DataSource: fetchLocations()
    DataSource-->>-Repository: returns List<CampusLocation>
    Repository-->>-ViewModel: returns List<CampusLocation>
    ViewModel->>ViewModel: update state with new data
    Note right of ViewModel: (e.g., updates LiveData or StateFlow)
    ViewModel-->>-View: Notifies View of new data
    View->>View: Recomposes to display new data
```

## UI Layer

The UI layer is responsible for displaying the application's data to the user. It's built using Jetpack Compose, which allows for a more declarative and modern approach to building UIs.

*   `MainActivity.kt`: This is the main entry point of the application. It hosts the different screens of the app and observes the `CampusViewModel` for data changes.

## ViewModel Layer

The ViewModel layer acts as a bridge between the UI and the data layer. It holds and manages UI-related data in a lifecycle-conscious way.

*   `CampusViewModel.kt` (Placeholder): This ViewModel will be responsible for fetching campus location data from the `CampusRepository` and exposing it to the UI.

## Data Layer

The data layer is responsible for providing the application with data from various sources. It's composed of repositories and data models.

*   `CampusRepository.kt` (Placeholder): This repository will be responsible for fetching data from the appropriate data source. In the future, this could be a network API or a local database.
*   `model/CampusLocation.kt`: This is the data model that represents a location on campus.
*   `data/MockData.kt`: This file provides mock data for the application, which is useful for development and testing.
