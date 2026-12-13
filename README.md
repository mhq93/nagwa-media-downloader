# Nagwa Media Downloader

A small Android app that:

- Lists videos and books (PDFs) from a local JSON catalog
- Lets the user download **one file at a time**
- Shows live percentage progress
- Marks items that are downloading or already downloaded
- Opens finished downloads in whichever app handles them

## Screenshot

<img src="docs/screenshots/app-screenshot.jpg" alt="Nagwa Media Downloader showing a downloaded item, a failed item and a download in progress" width="300">

## Requirements

- Android 10 (API 29) or newer. MediaStore Downloads lets the app save files without a storage permission.
- JDK 25. The Gradle toolchain setup (`gradle/gradle-daemon-jvm.properties`) should download it on the first build.

## Architecture

**Clean Architecture + MVI**, Kotlin, Jetpack Compose & Coroutines/Flow.

```text
ui  ──▶    presentation  ──▶  domain  ◀──  data     ──▶    datasource
(Compose)  (MVI: state,        (models,      (repository     (MediaStore,
           intents,            use cases,    impl, mappers)  Ktor, assets)
           effects, VM)        repository
                               interface)
```

| Layer          | Responsibility                                                                           | Knows about          |
|----------------|------------------------------------------------------------------------------------------|----------------------|
| `domain`       | `MediaItem`, `DownloadProgress`, `DownloadError`, use cases, `MediaRepository` interface | nothing else         |
| `data`         | `MediaRepositoryImpl`, DTO mapping, exception → `DownloadError` mapping                  | domain, datasource   |
| `datasource`   | asset JSON, MediaStore storage, Ktor streaming                                           | Android / Ktor only  |
| `presentation` | `MediaUiState`, `MediaIntent`, `MediaEffect`/`MediaMessage`, `MediaViewModel`            | domain               |
| `ui`           | Compose screens/components, string resources, wording and file opening (`ui/util/`)      | presentation, domain |

### MVI
- **State**: `MediaUiState` holds only the catalog (with each item's download state), the selected
  filter and the load status. Counters, the active download and the visible list are *derived*.
- **Intents**: `LoadMedia`, `RefreshDownloads`, `SelectFilter`, `DownloadItem`, `OpenItem`, `CancelActiveDownload`.
- **Effects**: one-off `MediaMessage`s (typed events) and `OpenFile`; the UI layer words the messages and launches the viewer.

## Decisions

- **Koin instead of Dagger/Hilt.** The brief asks for Dagger2 or Hilt; I deliberately used Koin for its
  small, Kotlin-first setup. The dependency graph is explicit in `di/AppModules.kt`, and dispatchers
  are injected so the data sources are testable.
- **Downloads go to `Downloads/Nagwa/` through MediaStore** (no storage permission needed).
  The file is streamed straight into a pending MediaStore entry, which is only published when the
  download is complete and verified (non-empty, and the byte count matches `Content-Length` when the
  server provides it). Cancelling or failing discards the partial file.
- **Storage is the source of truth.** On launch and on every resume the app re-checks MediaStore:
  a file the user deleted becomes downloadable again.
- **Only one active download**, enforced in the ViewModel; other items are disabled in the UI.
- **No text in the logic layers.** The ViewModel emits typed messages and errors; `ui/util/DisplayText.kt`
  turns them into text from string resources.

## Known limitations

- Downloads run in the ViewModel scope: they stop if the app process is killed. A production app
  would move them to WorkManager / a foreground service and support resuming via HTTP Range.
- The UI is English only. Everything is in `strings.xml`, so adding a translation means adding a
  `values-xx/strings.xml` file.
- The Compose UI has no automated tests; unit tests cover the domain, data and presentation logic.
- If the app is killed mid-download, an unfinished entry can remain until that item is downloaded
  again, when it is replaced.
- Verified on: Android 12+ (instrumented tests and manual checks) and an Android 10/11 emulator (instrumented tests).

## Tests

- `./gradlew testDebugUnitTest`: mapper, error mapping, repository (download / failure / cancellation /
  state refresh) and ViewModel behavior, all as plain JVM tests with fakes.
- `./gradlew connectedDebugAndroidTest`: instrumented tests for the MediaStore storage data source
  (commit, abort, replacement, leftover pending entries, deletion). Needs a running emulator or device.