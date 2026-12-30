<div align="center">

<img src="assets/pharmalens-logo.svg" width="112" height="112" alt="PharmaLens Logo" />

# PharmaLens

**From Prescription to Shelf — Clinical Prescription Verification & Bilingual Medicine Cover Assistant**

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026)-073E38?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-1B593E?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-073E38?style=for-the-badge&logo=jetpackcompose&logoColor=C8EF9D)](https://developer.android.com/jetpack/compose)
[![Room DB](https://img.shields.io/badge/Storage-Room%20SQLite-183A33?style=for-the-badge)](https://developer.android.com/training/data-storage/room)
[![Gemini AI](https://img.shields.io/badge/AI%20Vision-Gemini%203.5%20Flash--Lite-536960?style=for-the-badge)](https://ai.google.dev)
[![Status](https://img.shields.io/badge/Status-In%20Development-D97706?style=for-the-badge)](https://github.com/Shawinsk/PhamaLens)
[![License: MIT](https://img.shields.io/badge/License-MIT-C8EF9D?style=for-the-badge&labelColor=073E38)](LICENSE)

</div>

> [!NOTE]
> **Development Status & Demo Data:**
> This application is **currently under active development** (preview release `v1.0.0`). It includes **built-in demo data** (sample pharmacy inventory and sample prescriptions seeded into the local Room database) for testing and demonstration purposes. It does not ship with any live remote database credentials or API keys.

---

## Overview

**PharmaLens** is an Android pharmacy counter workflow application built with **Kotlin** and **Jetpack Compose**. It helps pharmacists capture handwritten or printed prescriptions, verify each medication line in exact sequential order, locate the matching pack on pharmacy shelves with optional voice read-aloud, preview bilingual (**English + Sinhala**) medicine cover labels, and commit inventory deductions with a full dispensing audit trail.

---

## Key Features

| Feature | Description |
| :--- | :--- |
| **Prescription Desk & Counter Queue** | Prioritized queue showing patient name, prescriber/doctor, clinic, date, line count, and status (`New prescription`, `In review`, `Needs clarification`, `Issued`). |
| **CameraX & Gemini Vision Intake** | Photograph prescriptions via CameraX or pick from Gallery. When configured with a Gemini API key, `gemini-3.5-flash-lite` (with automatic model fallback) extracts doctor details and every medication line in top-to-bottom order without guessing smudged strengths. |
| **Manual Multi-Medicine Entry** | Full offline manual entry form supporting patient age, doctor name, date, and ordered multi-medicine clinical fields (`Dose`, `Direction`, `Duration`, `Meal Type`, `Daily / EOD / SOS`). |
| **Smart Duplicate Detection** | Alerts *"Prescription already in database"* **only when Patient + Date + Medicine list all match** — ensuring the same medicine list prescribed by a doctor to a *different* patient on the same date is never falsely blocked. |
| **Clinical Dispensing Table** | Structured table view displaying Doctor, Clinic, Date, Age, Dosage Form, Drug Name, Strength, Dose, Direction, Duration, Quantity, Meal Type, and `D (Daily)` / `EOD` / `SOS` flags. |
| **Bilingual Medicine Cover Preview** | Real-time dispensing envelope preview (English + Sinhala) showing `Morning (උදේ)`, `Afternoon (දවල්)`, `Evening (සවස)`, `Night (රාත්‍රී)`, `Before / After / With Meals (කෑමට පෙර / පසු / සමඟ)`, `Daily / EOD / If Necessary`, and `At a time / Every __ Hour` with inline cover editing. |
| **Pharmacy Medicine & Stock Manager** | Add new medicines, edit pack details (`Name`, `Strength`, `Form`, `Rack`, `Shelf`, `Stock`, `Batch`, `Expiry`), search inventory, adjust quantities, and hear shelf locations aloud via Android **Text-to-Speech (TTS)**. |
| **Accountable Issue & Audit Log** | Inventory quantities are deducted atomically **only** when the pharmacist confirms **Confirm issue**, with local Room audit logging. |

---

## Counter Workflow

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

---

## Tech Stack

- **Language & Build**: Kotlin `2.4.21`, Android Gradle Plugin `9.1.1`, Gradle `9.3.1`, JVM 17 (`minSdk 26`, `targetSdk 35`)
- **UI**: Jetpack Compose (`BOM 2026.06.01`), Material 3, Navigation Compose, Coil 3
- **Local Persistence**: Room `2.8.5` (with KSP `2.3.14`) + `SharedPreferences`
- **Camera & Voice**: CameraX `1.7.0`, Android `TextToSpeech`
- **Networking & Serialization**: OkHttp `5.5.1`, `kotlinx-serialization-json` `1.13.0`
- **Optional Integrations**: Gemini Vision API (`gemini-3.5-flash-lite`) via user-supplied API key in Settings

---

## Project Structure

```text
app/src/main/java/com/pharmalens/app/
├── MainActivity.kt                        # Navigation host & app entry point
├── data/
│   ├── local/
│   │   ├── AppPreferences.kt              # Counter settings & optional API credentials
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

---

## Getting Started

### Prerequisites
- **Android Studio** (with JDK 17 / Studio JBR)
- **Android SDK** (`compileSdk 37`, `minSdk 26`)
- An Android emulator (e.g., `Pixel_4`) or physical Android device with USB debugging enabled

### Run Locally

1. **Clone the repository**
   ```bash
   git clone https://github.com/Shawinsk/PhamaLens.git
   cd PhamaLens
   ```
2. **Open in Android Studio**
   - Open the project folder, allow Gradle Sync to finish, select your emulator/device, and click **Run** (`Shift + F10`).
3. **Or build & test via CLI (Windows PowerShell)**
   ```powershell
   .\gradlew.bat testDebugUnitTest assembleDebug
   adb install -r app\build\outputs\apk\debug\app-debug.apk
   adb shell am start -n com.pharmalens.app/.MainActivity
   ```

### Optional AI Configuration
Everything works **100% offline** out of the box using the local Room database, built-in demo data, and manual workflows. To enable live camera OCR:
- Open **Settings (gear icon)** inside the app and enter your **Gemini API Key** (enables live prescription image reading via `gemini-3.5-flash-lite`).
- Do **not** commit real API keys into `app/build.gradle.kts` or version control.

---

## Built-in Demo Prescriptions

The app automatically seeds local inventory and three ready-to-demo prescriptions (resettable anytime from **Settings -> Reset Brand Book demo stock & Rx**):

| Code | Patient | Doctor | Purpose |
| :--- | :--- | :--- | :--- |
| `RX-2026-0920` | Mrs. Nimali Perera | Dr. Rohan Jayawardena, MBBS | **5-medicine** ordered walkthrough (`Paracetamol`, `Amoxicillin`, `Omeprazole`, `Cetirizine`, `Metformin`) |
| `RX-2026-0814` | Mr. Samantha | Dr. Arthur Pendelton, MD | Mixed verification demo (matched pack, unclear strength choice, out-of-stock hold) |
| `RX-2026-0819` | Marcus Bennett | Dr. Clara Vance, MD | Urgent priority 2-line outpatient prescription |

---

## Running Unit Tests

```powershell
.\gradlew.bat testDebugUnitTest
```

Unit tests in [`PrescriptionMatcherTest.kt`](app/src/test/java/com/pharmalens/app/PrescriptionMatcherTest.kt) cover inventory matching, ordered multi-medicine sorting, automatic cover schedule calculation, duplicate prescription rules, and confirmed-only stock deductions.

---

## Developer

Developed and maintained by **SHAWIN_KAWYANATH** ([@Shawinsk](https://github.com/Shawinsk)).

---

## License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.
