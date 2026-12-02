# SiteCheck — Offline-First Field Inspection & Audit App

**SiteCheck** is a native Android field inspection and safety audit application built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room (v6)**, **CameraX**, **Android `PdfDocument`**, and **WorkManager**. Designed for safety inspectors, technicians, and property managers working in basements, industrial sites, or remote facilities with zero connectivity, SiteCheck treats local storage as the single source of truth and synchronizes completed audits asynchronously when network connectivity returns.

---

## Core Features

- **Offline-First Inspection Management:** Create, search, filter (`All`, `Pending Sync`, `Has Failures`), review, and delete site inspections stored locally in Room (`sitecheck.db`) with live `PENDING` / `SYNCED` state tracking and a Dashboard **Critical** defect counter.
- **Built-In & Custom Audit Templates:** Start audits from built-in templates (`General Safety`, `Fire Compliance`, `Property Handover`, `Blank Audit`), add custom checkpoints on the fly, or create and reuse custom checklist templates saved in Room.
- **Interactive Audit Checklists & Remediation Tracking:** Toggle `PASS`, `FAIL`, and `N/A` states per inspection item with real-time tally counters, defect severity (`LOW`, `MEDIUM`, `CRITICAL`) and target remediation windows (`24 Hours`, `7 Days`, `30 Days`) with calculated due dates and assignees on `FAIL` items, plus debounced observation notes.
- **Mandatory Photo Evidence & Markup:** Enforces photo proof on `PASS` and `FAIL` items (while keeping `N/A` exempt) before PDF export or sync, and lets inspectors draw red **circles** and **arrows** (with undo and flattened JPEG output) directly onto captured photos.
- **GPS Proof-of-Presence & Dual Sign-Off:** Stamp GPS coordinates (`latitude`, `longitude`) onto inspections and capture Lead Inspector and Site Manager remarks and digital signatures on a Jetpack Compose `Canvas` (`files/signatures/`).
- **1-Tap Re-Inspection Cloning:** Duplicate an existing audit into a new `PENDING` inspection while carrying forward previous `FAIL` notes for follow-up verification.
- **Offline A4 PDF Report Generation & Sharing:** Generate paginated multi-section PDF reports (site metadata, GPS coordinates, pass/fail tallies, defect severity/remediation/assignees, notes, photo thumbnails, manager remarks, and dual signatures) via Android's native `PdfDocument` API and share securely via `FileProvider`.
- **Constrained Background Sync & Orphaned Media Cleanup:** Enqueue background uploads via WorkManager (`CoroutineWorker`) with `NetworkType.CONNECTED` constraints, exponential retry backoff, and photo-evidence checks, while automatically deleting orphaned photos, signatures, and PDFs when inspections or items are removed.

---

## Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Language & Async** | Kotlin 2.1, Coroutines (`Dispatchers.IO`, `viewModelScope`), `StateFlow` |
| **UI & Navigation** | Jetpack Compose, Material 3, Edge-to-Edge (`enableEdgeToEdge()`, `Scaffold` `WindowInsets`, `imePadding()`), Navigation Compose |
| **Architecture** | MVVM + Clean Architecture (`UI -> ViewModel -> Repository -> Room DAO / File Storage`) |
| **Local Database** | Room (`version = 6`, `@Entity`, `@Relation`, `@TypeConverter`, cascading foreign keys, migrations `1 -> 6`, KSP) |
| **Camera, Location & Imaging** | CameraX (`ProcessCameraProvider`, `PreviewView`, `ImageCapture`), `LocationManager`, Coil (`AsyncImage` + `ImageRequest`), Compose `Canvas` |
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
       ├──► Room Database (InspectionDao & CustomTemplateDao -> sitecheck.db v6)
       ├──► Internal File Storage (files/photos/, files/signatures/, files/reports/)
       ├──► LocationProvider (LocationManager GPS coordinates)
       └──► WorkManager (InspectionSyncWorker -> NetworkType.CONNECTED)
```

---

## Data & Storage Design

### Database Tables (Room v6)

- **`inspections`**: Stores `id`, `siteName`, `siteAddress`, `inspectorName`, `siteManagerName`, `siteManagerContact`, `managerRemarks`, `latitude`, `longitude`, `createdAtEpochMs`, `syncStatus` (`PENDING` | `SYNCED`), `signatureFilePath`, and `managerSignatureFilePath`.
- **`checklist_items`**: Linked via `ForeignKey.CASCADE` on `inspectionId`; stores `id`, `inspectionId`, `title`, `status` (`PASS` | `FAIL` | `NA`), `severity` (`LOW` | `MEDIUM` | `CRITICAL`), `remediationWindow` (`NONE` | `HOURS_24` | `DAYS_7` | `DAYS_30`), `assigneeName`, `notes`, and `photoFilePath`.
- **`custom_templates`**: Stores reusable template definitions (`id`, `name`, `description`, `createdAtEpochMs`).
- **`custom_template_items`**: Linked via `ForeignKey.CASCADE` on `templateId`; stores `id`, `templateId`, and `title`.

### Internal Storage Layout

```text
files/photos/defect_<inspectionId>_<itemId>_<timestamp>.jpg
files/photos/annotated_<timestamp>.jpg
files/signatures/<role>_<inspectionId>_<timestamp>.png
files/reports/SiteCheck_Audit_<inspectionId>_<siteName>_<timestamp>.pdf
```

---

## Project Structure

```text
app/src/main/java/com/sitecheck/app/
├── MainActivity.kt
├── SiteCheckApplication.kt
├── data/
│   ├── local/
│   │   ├── InspectionModels.kt         # Room entities, relations, enums & TypeConverters
│   │   ├── InspectionDao.kt            # Reactive Flow queries & CRUD mutations
│   │   ├── CustomTemplateModels.kt     # Custom template entities & relation
│   │   ├── CustomTemplateDao.kt        # Custom template queries & CRUD mutations
│   │   └── SiteCheckDatabase.kt        # Singleton Room database (v6) & migrations 1 -> 6
│   ├── location/
│   │   └── LocationProvider.kt         # Best-available GPS coordinate lookup
│   ├── pdf/
│   │   └── InspectionPdfGenerator.kt   # Off-thread A4 PdfDocument builder & FileProvider URI
│   ├── repository/
│   │   ├── AuditTemplate.kt            # Built-in industry audit templates
│   │   └── InspectionRepository.kt     # Domain data operations, re-inspection & cleanup
│   └── sync/
│       └── InspectionSyncWorker.kt     # WorkManager CoroutineWorker with sync gates
└── ui/
    ├── camera/
    │   └── CameraCaptureScreen.kt      # CameraX preview, permission flow & JPEG compressor
    ├── dashboard/
    │   ├── DashboardScreen.kt          # Metrics, search, filters, sync & inspection list
    │   └── DashboardUiState.kt         # Immutable UI, filter & form state models
    ├── detail/
    │   ├── InspectionDetailScreen.kt   # Status, severity, remediation, GPS, re-inspect & export
    │   ├── InspectionDetailViewModel.kt
    │   ├── PhotoMarkupDialog.kt        # Red circle/arrow Canvas markup & flattened save
    │   └── SignaturePadSection.kt      # Touch Canvas dual sign-off & PNG exporter
    ├── inspection/
    │   ├── InspectionViewModel.kt      # Dashboard state, validation & WorkInfo observer
    │   ├── NewInspectionScreen.kt      # Keyboard-aware form & template selector
    │   └── TemplateBuilderDialog.kt    # Reusable custom template builder dialog
    ├── navigation/
    │   ├── Screen.kt                   # Type-safe route definitions
    │   └── SiteCheckNavHost.kt         # NavHost, permissions & SavedStateHandle bridge
    └── theme/
        └── Theme.kt                    # High-contrast industrial Material 3 color schemes
```

---

## Getting Started

### Prerequisites

- **Android Studio:** Ladybug Feature Drop or newer
- **JDK:** Java 17
- **Android SDK:** API 36 (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`)

### Setup & Run

1. Clone the repository:

   ```bash
   git clone https://github.com/<your-username>/SiteCheck.git
   cd SiteCheck
   ```

2. Open the project in Android Studio and allow Gradle to sync dependencies via `gradle/libs.versions.toml`.

3. Ensure `gradle.properties` includes:

   ```properties
   android.useAndroidX=true
   android.nonTransitiveRClass=true
   ```

4. Ensure `app/src/main/res/xml/file_paths.xml` exposes `reports/`, `photos/`, and `signatures/` for `FileProvider`:

   ```xml
   <?xml version="1.0" encoding="utf-8"?>
   <paths xmlns:android="http://schemas.android.com/apk/res/android">
       <files-path name="reports" path="reports/" />
       <files-path name="photos" path="photos/" />
       <files-path name="signatures" path="signatures/" />
   </paths>
   ```

5. Select an Android emulator or physical device (API 26+) and click **Run** (`app`).

---

## Phased Build Summary

SiteCheck was engineered incrementally across vertical slices:

- **Phase 1 — Project Foundation & Navigation:** Configured Gradle Kotlin DSL version catalog (`targetSdk = 36`), Edge-to-Edge Material 3 industrial theme, Navigation Compose routes, and the Dashboard scaffold.
- **Phase 2 — Room Database & CRUD Inspections:** Implemented `Inspection` and `ChecklistItem` entities, `InspectionDao`, `InspectionRepository`, and reactive inspection creation, listing, and deletion.
- **Phase 3 — Interactive Audit Checklist & Touch Signature:** Added PASS/FAIL/N/A chips, persistent defect notes, and a Jetpack Compose `Canvas` signature pad exporting PNG files.
- **Phase 4 — CameraX Photo Evidence:** Integrated `ProcessCameraProvider` and `ImageCapture` with runtime permission handling, EXIF rotation correction, and compressed local JPEG attachments.
- **Phase 5 — Offline PDF Report Generator:** Built an off-thread `PdfDocument` report generator with automatic page breaks, image downsampling, and `FileProvider` sharing.
- **Phase 6 — WorkManager Background Sync Simulation:** Implemented `InspectionSyncWorker` constrained to `NetworkType.CONNECTED` with exponential backoff to upload `PENDING` audits and flip status to `SYNCED` in real time.
- **Phases 7–8 — Templates, Dual Sign-Off & Field Polish:** Added multi-template selection, site manager remarks/sign-off, keyboard-aware form navigation (`imePadding()`, `ImeAction.Next`), and debounced notes with downsampled thumbnails.
- **Phase 9 — Defect Severity & Dashboard Filtering:** Added `LOW` / `MEDIUM` / `CRITICAL` defect severity (`MIGRATION_2_3`), a critical defect counter, and Dashboard search and status filter chips (`All`, `Pending Sync`, `Has Failures`).
- **Phase 10 — Mandatory Photo Evidence:** Enforced required photo evidence on `PASS` and `FAIL` checklist items across the UI, PDF export gate, and background sync worker.
- **Phase 11 — GPS Stamp, 1-Tap Re-Inspect & Media Cleanup:** Added Room v4 (`MIGRATION_3_4`), GPS coordinate capture/PDF display, 1-tap re-inspection duplication carrying forward `FAIL` notes, and orphaned media cleanup on deletion.
- **Phase 12 — Corrective Action Windows & Assignees:** Added Room v5 (`MIGRATION_4_5`), `24 Hours` / `7 Days` / `30 Days` remediation windows with calculated due dates, and assignee tracking on `FAIL` items and exported PDFs.
- **Phase 13 — Photo Markup & Custom Template Builder:** Added Room v6 (`MIGRATION_5_6`), interactive red circle and arrow photo annotations (`PhotoMarkupDialog`), and reusable custom checklist templates (`TemplateBuilderDialog`).
