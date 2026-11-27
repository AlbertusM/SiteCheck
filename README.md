# SiteCheck — Offline-First Field Inspection & Audit App

**SiteCheck** is a native Android field inspection and safety audit application built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room**, **CameraX**, **Android `PdfDocument`**, and **WorkManager**. Designed for safety inspectors and property managers working in basements, industrial sites, or remote facilities with zero connectivity, SiteCheck treats local storage as the single source of truth and synchronizes completed audits asynchronously when network connectivity returns.

---

## Core Features

- **Offline-First Inspection Management:** Create, review, and delete site inspections stored locally in Room (`sitecheck.db`) with live `PENDING` / `SYNCED` state tracking.
- **Interactive Audit Checklists:** Toggle `PASS`, `FAIL`, and `N/A` states per inspection item with real-time tally counters and persistent observation/defect notes.
- **CameraX Defect Photo Capture:** Capture site photos directly inside the app with EXIF orientation normalization, automatic downscaling (`1280px` max edge), and JPEG compression (`quality = 80`) stored in internal app storage.
- **Touch Canvas Signature Pad:** Capture inspector sign-off on a Jetpack Compose `Canvas` and export crisp PNG signatures (`files/signatures/`).
- **Offline A4 PDF Report Generation & Sharing:** Generate paginated multi-section PDF reports (site metadata, pass/fail tallies, notes, photo thumbnails, and signature) via Android's native `PdfDocument` API and share securely via `FileProvider`.
- **Constrained Background Sync Queue:** Enqueue background uploads via WorkManager (`CoroutineWorker`) with `NetworkType.CONNECTED` constraints and exponential retry backoff.

---

## Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Language & Async** | Kotlin 2.1, Coroutines (`Dispatchers.IO`, `viewModelScope`), `StateFlow` |
| **UI & Navigation** | Jetpack Compose, Material 3, Edge-to-Edge (`enableEdgeToEdge()`, `Scaffold` `WindowInsets`), Navigation Compose |
| **Architecture** | MVVM + Clean Architecture (`UI -> ViewModel -> Repository -> Room DAO / File Storage`) |
| **Local Database** | Room (`@Entity`, `@Relation`, `@TypeConverter`, cascading foreign keys, KSP) |
| **Camera & Imaging** | CameraX (`ProcessCameraProvider`, `PreviewView`, `ImageCapture`), Coil (`AsyncImage`), Compose `Canvas` |
| **PDF & Sharing** | Android `PdfDocument`, `androidx.core.content.FileProvider` |
| **Background Work** | WorkManager (`CoroutineWorker`, `NetworkType.CONNECTED`, `BackoffPolicy.EXPONENTIAL`) |
| **SDK Targets** | `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`, JVM 17 |

---

## Architecture Overview

SiteCheck follows **Unidirectional Data Flow (UDF)** backed by Room as the single source of truth:

```text
Jetpack Compose UI (Dashboard / NewInspection / InspectionDetail / CameraCapture)
       │  Events (callbacks)                    ▲  StateFlow<UiState>
       ▼                                        │
ViewModels (InspectionViewModel / InspectionDetailViewModel)
       │  Suspend calls                         ▲  Flow<List<InspectionWithItems>>
       ▼                                        │
InspectionRepository
       ├──► Room Database (InspectionDao -> sitecheck.db)
       ├──► Internal File Storage (files/photos/, files/signatures/, files/reports/)
       └──► WorkManager (InspectionSyncWorker -> NetworkType.CONNECTED)

app/src/main/java/com/sitecheck/app/
├── MainActivity.kt
├── SiteCheckApplication.kt
├── data/
│   ├── local/
│   │   ├── InspectionModels.kt       # Room entities, relations, enums & TypeConverters
│   │   ├── InspectionDao.kt          # Reactive Flow queries & CRUD mutations
│   │   └── SiteCheckDatabase.kt      # Singleton Room database builder
│   ├── pdf/
│   │   └── InspectionPdfGenerator.kt # Off-thread A4 PdfDocument builder & FileProvider URI
│   ├── repository/
│   │   └── InspectionRepository.kt   # Domain data operations & default safety checklist
│   └── sync/
│       └── InspectionSyncWorker.kt   # WorkManager CoroutineWorker with network constraints
└── ui/
    ├── camera/
    │   └── CameraCaptureScreen.kt    # CameraX preview, permission flow & JPEG compressor
    ├── dashboard/
    │   ├── DashboardScreen.kt        # Metrics, sync queue controls & inspection list
    │   └── DashboardUiState.kt       # Immutable UI & form state models
    ├── detail/
    │   ├── InspectionDetailScreen.kt # Pass/Fail/NA chips, notes, photos & PDF export trigger
    │   ├── InspectionDetailViewModel.kt
    │   └── SignaturePad.kt           # Touch Canvas signature capture & PNG exporter
    ├── inspection/
    │   ├── InspectionViewModel.kt    # Dashboard state, validation & WorkInfo observer
    │   └── NewInspectionScreen.kt    # Offline inspection creation form
    ├── navigation/
    │   ├── Screen.kt                 # Type-safe route definitions
    │   └── SiteCheckNavHost.kt       # NavHost & SavedStateHandle photo result bridge
    └── theme/
        └── Theme.kt                  # High-contrast industrial Material 3 color schemes
---

Getting Started
Prerequisites
Android Studio: Ladybug Feature Drop or newer

JDK: Java 17

Android SDK: API 36 (compileSdk = 36, targetSdk = 36, minSdk = 26)

Setup & Run
Clone the repository:

git clone [https://github.com/](https://github.com/)<your-username>/SiteCheck.git
cd SiteCheck

Open the project in Android Studio and allow Gradle to sync dependencies via gradle/libs.versions.toml.

Ensure gradle.properties includes:

android.useAndroidX=true
android.nonTransitiveRClass=true

Select an Android emulator or physical device (API 26+) and click Run (app).

Phased Build Summary
SiteCheck was engineered incrementally across six self-contained vertical slices:

Phase 1 — Project Foundation & Navigation: Configured Gradle Kotlin DSL version catalog (targetSdk = 36), Edge-to-Edge Material 3 industrial theme, Navigation Compose routes, and the Dashboard scaffold.

Phase 2 — Room Database & CRUD Inspections: Implemented Inspection and ChecklistItem entities, InspectionDao, InspectionRepository, and reactive inspection creation, listing, and deletion.

Phase 3 — Interactive Audit Checklist & Touch Signature: Added PASS/FAIL/N/A filter chips, persistent defect notes, and a Jetpack Compose Canvas signature pad exporting PNG files.

Phase 4 — CameraX Photo Evidence: Integrated ProcessCameraProvider and ImageCapture with runtime permission handling, EXIF rotation correction, and compressed local JPEG attachments.

Phase 5 — Offline PDF Report Generator: Built an off-thread PdfDocument report generator with automatic page breaks, image downsampling, and FileProvider sharing.

Phase 6 — WorkManager Background Sync Simulation: Implemented InspectionSyncWorker constrained to NetworkType.CONNECTED with exponential backoff to upload PENDING audits and flip status to SYNCED in real time.

License
This project is open-source and available under the MIT License.

<ElicitationsGroup message="Continue polishing your SiteCheck repository:">
  <Elicitation label="Add Room DAO instrumented tests" query="Write AndroidJUnit4 Room database tests for InspectionDao covering cascade delete, checklist updates, and pending sync queries."/>
  <Elicitation label="Add GitHub Actions CI workflow" query="Create a GitHub Actions workflow YAML file to build SiteCheck and run unit tests on every push and pull request."/>
  <Elicitation label="Add custom checklist templates" query="Extend InspectionRepository and NewInspectionScreen so inspectors can choose between Safety, Fire, and Property Handover templates."/>
</ElicitationsGroup>

<FollowUp label="Want me to add Room DAO tests or a GitHub Actions CI workflow next?" query="Write AndroidJUnit4 Room database tests for InspectionDao covering cascade delete, checklist updates, and pending sync queries."/>
