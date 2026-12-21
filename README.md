# GitHub Companion & Release Tracker

An Android application built with Kotlin and Jetpack Compose that combines star tracking, repository discovery, watchlist management, and star-growth analysis.

## Features

1. **Hot Repositories:** Surfaced via local star-growth velocity (Day, Week, Month windows) computed directly from bundled daily snapshot history (`hot/snapshots.json`) — no live Search API rate limits on the tab.
2. **Watchlist:** Local Room persistence of followed repositories for quick access and offline state.
3. **User Search & Profile Browser:** Discover GitHub users and explore their public repositories, with repository details (tags, README content) and avatar-backed navigation.
4. **Release Tracker (In Progress):** Built on the Room watchlist foundation, moving toward background WorkManager polling and duplicate-free notifications.

---

## Architecture & Project Structure

- **UI:** Jetpack Compose with Material 3 styling.
- **Presentation:** ViewModels manage screen state with coroutines (`viewModelScope`) and stale-response cancellation.
- **Data & Persistence:** Repository pattern bridging Retrofit (GitHub API) and Room (`AppDatabase`).
- **Star History Collector (`hot/snapshot.py`):** Standalone Python collector that runs daily via GitHub Actions to record star counts into `hot/snapshots.json`.

---

## Local Development & Setup

### Prerequisites
- **JDK 17** (Required. Local builds or CI using newer JDK versions like Java 27 hit compatibility issues with Kotlin 2.0 / AGP 8.1).
- Android SDK (compileSdk 34, minSdk 24).
- Python 3.10+ (for the snapshot collector and its unit tests).

### Building and Testing

Run Gradle tests and build the debug APK using the wrapper:
```bash
# Windows
gradlew.bat test assembleDebug

# macOS / Linux
./gradlew test assembleDebug
```

Run Python star-snapshot unit tests:
```bash
python -m unittest hot/test_snapshot.py
```

---

## Star Snapshot Collector

The daily star tracker lives in `hot/snapshot.py`. To run it locally:
```bash
export GH_TOKEN=your_github_personal_access_token
python hot/snapshot.py --output hot/snapshots.json
```
To sync the updated snapshot history into the Android app assets:
```bash
cp hot/snapshots.json app/src/main/assets/snapshots.json
```

---

## Roadmap / Release Tracker Next Steps
- Implement release metadata persistence in Room.
- Add WorkManager periodic background checks for new releases.
- Implement duplicate-free notification routing.
