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
