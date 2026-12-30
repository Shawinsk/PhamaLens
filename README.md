<div align="center">

<img src="assets/pharmalens-logo.svg" width="112" height="112" alt="PharmaLens Logo" />

# PharmaLens

**From Prescription to Shelf — Clinical Prescription Verification & Bilingual Medicine Cover Assistant**

<br/>

<img src="assets/pharmalens-banner.gif" width="760" alt="PharmaLens Animated Counter Banner" />

<br/><br/>

[![Download APK](https://img.shields.io/badge/Download_APK-v1.0.0-C8EF9D?style=for-the-badge&logo=android&logoColor=073E38&labelColor=073E38)](https://github.com/Shawinsk/PhamaLens/releases/download/v1.0.0/PharmaLens-v1.0.0.apk)
[![Status](https://img.shields.io/badge/Status-In%20Development-D97706?style=for-the-badge)](https://github.com/Shawinsk/PhamaLens)
[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-073E38?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-1B593E?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-073E38?style=for-the-badge&logo=jetpackcompose&logoColor=C8EF9D)](https://developer.android.com/jetpack/compose)
[![Room DB](https://img.shields.io/badge/Storage-Room%20SQLite-183A33?style=for-the-badge)](https://developer.android.com/training/data-storage/room)
[![Gemini AI](https://img.shields.io/badge/AI%20Vision-Gemini%203.5%20Flash--Lite-536960?style=for-the-badge)](https://ai.google.dev)
[![License: MIT](https://img.shields.io/badge/License-MIT-C8EF9D?style=for-the-badge&labelColor=073E38)](LICENSE)

</div>

---

> [!NOTE]
> **Development Status & Demo Data**
> - **Active Development:** **PharmaLens** is currently under active development (`v1.0.0` preview build).
> - **Built-in Demo Data:** Sample pharmacy inventory and sample prescriptions are pre-seeded into the local **Room SQLite** database so you can test the full dispensing workflow immediately offline.
> - **Privacy & Clean Uninstall:** No remote database credentials or API keys are bundled in this repository, and `android:allowBackup="false"` ensures zero local files remain after uninstalling.

---

## Overview

**PharmaLens** is an offline-first Android pharmacy counter workflow application built with **Kotlin** and **Jetpack Compose**. It helps pharmacists capture handwritten or printed prescriptions, verify each medication line in exact sequential order, locate the matching pack on pharmacy shelves with optional voice read-aloud (**TTS**), preview bilingual (**English + Sinhala**) medicine cover labels, and commit stock deductions with an accountable local audit trail.

---

## Animated Counter Workflow

<div align="center">

<img src="assets/pharmalens-workflow.gif" width="780" alt="PharmaLens Counter Dispensing Pipeline" />

</div>

<details>
<summary><b>View Detailed Mermaid Flow Diagram</b></summary>

```mermaid
flowchart LR
    A["Prescription Desk"] --> B["Camera / Gallery / Manual Intake"]
    B --> C{"Duplicate Check\n(Patient + Date + Meds)"}
    C -- "Already Exists" --> D["Open Existing or Save Anyway"]
    C -- "New Prescription" --> E["Line-by-Line Review (1..N)"]
    E --> F["Clinical Table + Shelf Match + TTS"]
    F --> G["Bilingual Medicine Cover Preview"]
    G --> H["Issue Summary & Confirm Issue"]
    H --> I["Atomic Room Stock Deduction & Audit Log"]
```

</details>

---

## Key Features

| Module | What It Does |
| :--- | :--- |
| **Prescription Desk & Queue** | Prioritized counter queue displaying patient name, doctor, clinic, date, line count, and live status (`New prescription`, `In review`, `Needs clarification`, `Issued`). |
| **CameraX & Gemini Vision OCR** | Capture prescriptions via **CameraX** or pick from **Gallery**. With a user-supplied Gemini API key in Settings, `gemini-3.5-flash-lite` (with automatic fallback & retry) extracts prescriber details and ordered medication lines without guessing unclear strengths. |
| **Manual Multi-Medicine Entry** | Offline manual intake form supporting patient age, doctor, clinic, date, urgent priority, and multi-medicine clinical fields (`Dose`, `Direction`, `Duration`, `Meal Type`, `Daily / EOD / SOS`). |
| **Smart Duplicate Guard** | Warns *"Prescription already in database"* **only when Patient + Date + Medicine list all match** — preventing false blocks across different patients on the same day. |
| **Clinical Dispensing Table** | Structured counter table showing Doctor, Clinic, Date, Age, Form, Drug Name, Strength, Dose, Direction, Duration, Quantity, Meal Type, and `D (Daily)` / `EOD` / `SOS` schedules. |
| **Bilingual Cover Labels (EN + SI)** | Real-time medicine envelope preview in **English + Sinhala** (`Morning / උදේ`, `Afternoon / දවල්`, `Evening / සවස`, `Night / රාත්‍රී`, `Before / After / With Meals — කෑමට පෙර / පසු / සමඟ`, `Daily / EOD / If Necessary`). |
| **Shelf Inventory & Voice TTS** | Add/edit medicines (`Name`, `Strength`, `Form`, `Rack`, `Shelf`, `Stock`, `Batch`, `Expiry`), adjust quantities, and hear shelf locations spoken aloud via Android **Text-to-Speech**. |
| **Accountable Stock Issue** | Inventory quantities are deducted atomically inside **Room** **only** when the pharmacist taps **Confirm issue**, generating a timestamped local dispensing receipt. |

---

## Built-in Demo Data

The app automatically seeds local shelf inventory and three ready-to-walkthrough demo prescriptions (resettable anytime via **Settings -> Reset Brand Book demo stock & Rx**):

| Code | Patient | Doctor | Demo Scenario |
| :--- | :--- | :--- | :--- |
| `RX-2026-0920` | Mrs. Nimali Perera | Dr. Rohan Jayawardena, MBBS | **5-medicine** ordered walkthrough (`Paracetamol`, `Amoxicillin`, `Omeprazole`, `Cetirizine`, `Metformin`) |
| `RX-2026-0814` | Mr. Samantha | Dr. Arthur Pendelton, MD | Mixed verification demo (matched pack, unclear strength selection, out-of-stock hold) |
| `RX-2026-0819` | Marcus Bennett | Dr. Clara Vance, MD | Urgent priority 2-line outpatient prescription |

---

## Tech Stack & Architecture

- **Language & Build:** Kotlin `2.4.21`, Android Gradle Plugin `9.1.1`, Gradle `9.3.1`, JVM 17 (`minSdk 26`, `targetSdk 35`)
- **UI:** Jetpack Compose (`BOM 2026.06.01`), Material 3, Navigation Compose, Coil 3
- **Local Persistence:** Room `2.8.5` (KSP `2.3.14`) + `SharedPreferences`
- **Camera & Voice:** CameraX `1.7.0`, Android `TextToSpeech`
- **Networking & Serialization:** OkHttp `5.5.1`, `kotlinx-serialization-json` `1.13.0`
- **Optional AI:** Gemini Vision API (`gemini-3.5-flash-lite` with `gemini-3.6-flash` / `gemini-3.1-flash-lite` / `gemini-2.5-flash-lite` fallback) via user-entered key in **Settings**

<details>
<summary><b>Project Structure</b></summary>

```text
app/src/main/java/com/pharmalens/app/
├── MainActivity.kt                        # Navigation host & app entry point
├── data/
│   ├── local/
│   │   ├── AppPreferences.kt              # Counter settings & optional local API key
│   │   ├── PharmaLensDatabase.kt          # Room DB (v3) & demo seed data
│   │   ├── dao/PharmaLensDao.kt           # Queries & atomic stock deduction transactions
│   │   └── entity/Entities.kt             # Inventory, Prescription, Line & IssueRecord entities
│   ├── model/DomainModels.kt              # AI schema models, enums & summaries
│   ├── remote/
│   │   └── GeminiPrescriptionReader.kt    # Structured Gemini Vision prescription extractor
│   └── repository/PharmaLensRepository.kt # Central data & duplicate-intake coordinator
├── ui/
│   ├── components/
│   │   ├── DispensingCoverComponents.kt   # Clinical table & bilingual medicine cover cards
│   │   ├── PharmaLensBrand.kt             # Brand logo, status pills & pack card
│   │   └── ZoomablePrescriptionViewer.kt  # Pinch-to-zoom source inspection dialog
│   ├── screens/                           # Desk, Camera/Manual, Review, Summary, Inventory, Settings
│   ├── theme/                             # Color palette, Typography & Material 3 theme
│   └── viewmodel/PharmaLensViewModel.kt   # Shared UI state & intake orchestration
└── util/
    ├── PrescriptionMatcher.kt             # Matching, cover schedule derivation & duplicate check
    └── ShelfSpeaker.kt                    # Android TTS wrapper for shelf locations
```

</details>

---

## Getting Started

### Install Ready-to-Test APK
Download the latest preview APK directly from [**Releases (`v1.0.0`)**](https://github.com/Shawinsk/PhamaLens/releases/tag/v1.0.0):
- [`PharmaLens-v1.0.0.apk`](https://github.com/Shawinsk/PhamaLens/releases/download/v1.0.0/PharmaLens-v1.0.0.apk)

<details>
<summary><b>Build & Run from Source (Android Studio / PowerShell)</b></summary>

1. **Clone the repository**
   ```bash
   git clone https://github.com/Shawinsk/PhamaLens.git
   cd PhamaLens
   ```
2. **Open in Android Studio**
   - Open the project folder, let Gradle sync finish, select a device/emulator (`API 26+`), and run (`Shift + F10`).
3. **Or build & test via CLI (Windows PowerShell)**
   ```powershell
   .\gradlew.bat testDebugUnitTest assembleDebug
   adb install -r app\build\outputs\apk\debug\app-debug.apk
   adb shell am start -n com.pharmalens.app/.MainActivity
   ```
4. **Optional Live AI Setup**
   - Open **Settings (gear icon)** inside the app and enter your own **Gemini API Key** to enable live prescription photo scanning. Do **not** commit real API keys into version control.

</details>

---

## Developer

<div align="center">

Built and maintained by **SHAWIN_KAWYANATH**

[![GitHub](https://img.shields.io/badge/GitHub-@Shawinsk-073E38?style=for-the-badge&logo=github&logoColor=C8EF9D)](https://github.com/Shawinsk)

</div>

---

## License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.
