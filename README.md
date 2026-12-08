# Nagwa Media Downloader

A native Android media downloader application built with **Kotlin**, **Jetpack Compose (Material 3)**, **MVI**, **Ktor**, and **Koin** to browse and download educational video and PDF study resources for offline access.

## Features

- **Media Catalog & Filtering:**
  - Loads study items from `assets/media_response.json`
  - Filters between **All Resources**, **Videos**, and **Books & PDFs**
- **Streaming Downloads with Progress:**
  - Downloads files over HTTP/HTTPS using Ktor with real-time percentage progress and retries on failure
- **Single Active Download Enforcement:** 
  - Ensures only one download runs at a time, with support for cancelling the active download and user feedback via `Snackbar` effects
- **Safe Local Storage & URL Sanitization:**
  - Sanitizes malformed asset URLs, writes to a temporary `.tmp` file during transfer
  - Persists completed files in internal app storage (`filesDir/nagwa_downloads`) so previously downloaded items are detected on reload
- **Orientation & Window-Inset Support:**
  - Adapts spacing for compact heights
  - Respects `WindowInsets.safeDrawing` across portrait and landscape orientations
  - Uses an adaptive grid (`GridCells.Adaptive`) for wider screens

## Architecture

The project follows Clean Architecture separation across layers with an **MVI** presentation pattern:

- **`domain/`**:
  - Core models (`MediaItem`, `MediaType`, `DownloadProgress`)
  - A `MediaRepository` interface
  - Use cases (`GetMediaItemsUseCase`, `DownloadMediaFileUseCase`)
- **`data/` & `datasource/`**:
  - DTOs (`MediaItemDto`), `MediaMapper`, `MediaRepositoryImpl`
  - Local asset/file data sources
  - Ktor-backed remote download data source
- **`presentation/`**:
  - MVI contract (`MediaUiState`, `MediaContentState`, `MediaIntent`, `MediaEffect`, `MediaFilter`)
  - `MediaViewModel` exposing `StateFlow` state and `Channel`-backed one-off effects
- **`ui/`**:
  - Compose screen container (`MediaScreenContainer`)
  - Screen states (`MediaScreenContent`, `MediaSuccessContent`, `MediaLoadingContent`, `MediaEmptyContent`, `MediaErrorContent`)
  - Reusable components (`MediaHeader`, `MediaFilterChips`, `MediaItemCard`, `StatusBadge`)
  - Material 3 theme
- **`di/`**:
  - Koin modules (`networkModule`, `dataSourceModule`, `dataModule`, `domainModule`, `presentationModule`) initialized in `NagwaApp`.

## Tech Stack

- **Language & UI:**
  - Kotlin, Jetpack Compose, Material 3, Material Icons Extended
- **Architecture & Async:**
  - MVI, ViewModel, Kotlin Coroutines, `StateFlow`, `Channel`
- **Networking & Serialization:**
  - Ktor Client (`ktor-client-core`, `ktor-client-okhttp`, `ktor-client-logging`), Kotlinx Serialization
- **Dependency Injection:**
  - Koin for Android & Compose

## Getting Started

1. Clone the repository and open it in **Android Studio**.
2. Ensure `INTERNET` and `ACCESS_NETWORK_STATE` permissions are enabled (already configured in `app/src/main/AndroidManifest.xml`).
3. Sync Gradle and run the `app` configuration on an emulator or physical device (`minSdk 24`, `targetSdk 37`).