Greetings mortals!!! Welcome to LoudlyWritten...

(I know the repo is called 'Written' but just go with it)

Reading through large chunks of text can be tiresome, especially when everyone just keeps summarizing them with AI.
While not bad, some of us still cling to the ancient ways (reading the whole damn thing), but these ways need to evolve.

LoudlyWritten is an attempt to 'make books worth reading'. Think of it as **doomscrolling, but automated for reading**.

Inspired by TikTok's dynamic highlighted-caption format, the current line lights up in real-time as it's spoken. If you constantly lose your place or struggle to keep track of which line you're on when reading, the active highlight serves as an effortless place marker for your eyes so you never lose your spot.

FYI: It was meant for fiction and storybooks mostly.. and long lecture notes.

# Logo

<p align="center">
  <img src="assets/logo.png" alt="Loudly Written Logo" width="256" />
</p>

# Demo

[![Loudly Written Video Demo](https://img.youtube.com/vi/GMy-5PbBPm4/maxresdefault.jpg)](https://youtu.be/GMy-5PbBPm4)

[Watch the Loudly Written Demo Video on YouTube](https://youtu.be/GMy-5PbBPm4)

# Screenshots

## Mobile Experience

| Feature | Preview | Description |
| :--- | :---: | :--- |
| **Real-Time Torch Reading Mode** | <img src="assets/screenshots/torch_reading_mode.jpeg" width="200" alt="Torch Reading Mode" /> | Signature ambient reading experience with a warm beam of light dynamically illuminating the active spoken sentence in real-time. |
| **Adaptive Audiobook Player** | <img src="assets/screenshots/audiobook_player.jpeg" width="200" alt="Adaptive Audio Player" /> | Full-screen player featuring high-res book cover artwork, chapter queue, on-device voice model selector, and active playback controls. |
| **Chapter Text Reader** | <img src="assets/screenshots/chapter_text_reader.jpeg" width="200" alt="Chapter Text Reader" /> | Synchronized reader view with active line gutter markers, quick speed/voice HUD pills, and edge chapter navigation tabs. |
| **"Up Next" Wavy Countdown** | <img src="assets/screenshots/chapter_end_countdown_running.jpeg" width="200" alt="Up Next Countdown" /> | End-of-chapter transition with a 5-second circular wavy progress countdown ring and tap-anywhere-to-continue gesture. |
| **AI Book Metadata & Extraction** | <img src="assets/screenshots/ai_metadata_extraction.jpeg" width="200" alt="AI Extraction" /> | Live Koog AI agent extraction status banners (*"Importing..."*, *"Starting extraction..."*) and automatic genre tag classification. |
| **Home Library & Mini Player** | <img src="assets/screenshots/home_library.jpeg" width="200" alt="Home Library & Player" /> | Recently read carousel, genre filter chips, bottom navigation, and responsive mini bottom player bar with a 2dp progress line. |
| **Countdown Paused Control State** | <img src="assets/screenshots/chapter_end_countdown_paused.jpeg" width="200" alt="Countdown Paused State" /> | Paused state for the end-of-chapter countdown featuring *"Resume"* and *"Stop Here"* controls. |

## Desktop Experience

| Feature | Preview | Description |
| :--- | :---: | :--- |
| **Desktop Real-Time Torch Reading Mode** | <img src="assets/screenshots/desktop_torch_reading.png" width="420" alt="Desktop Torch Reading Mode" /> | Ambient dark desktop reading mode with persistent navigation rail and a warm beam of light illuminating the active sentence. |
| **Desktop Full Audiobook Player** | <img src="assets/screenshots/desktop_audiobook_player.png" width="420" alt="Desktop Audiobook Player" /> | Wide full-screen player layout with left navigation rail, centered cover artwork, chapter info, voice model selector, and active controls. |
| **Desktop Chapter Text Reader** | <img src="assets/screenshots/desktop_chapter_reader.png" width="420" alt="Desktop Chapter Text Reader" /> | Synchronized desktop reader with active sentence gutter markers, speed/voice HUD pills, and edge chapter navigation tab. |
| **Desktop Home & Navigation Rail** | <img src="assets/screenshots/desktop_home.png" width="420" alt="Desktop Home Screen" /> | Native desktop layout with a persistent left navigation rail, wide multi-browse carousel, top genre filter chips, and bottom player bar. |
| **Desktop Book Details & Split View** | <img src="assets/screenshots/desktop_book_details.png" width="420" alt="Desktop Book Details Screen" /> | Wide 2-pane desktop layout showing book cover artwork and metadata on the left with a dedicated scrollable chapters list on the right. |

# How to Run the Project

## Prerequisites

- **IDE**: [Android Studio](https://developer.android.com/studio) (2024.1+ Ladybug/Meerkat).
- **JDK**: Java Development Kit (JDK 17 or JDK 21).
- **Target Device / Environment**:
  - **Android**: Android device or emulator running Android 10 (API Level 29) or higher.
  - **Desktop**: macOS, Linux, or Windows host environment.
- **Gemini API Key Setup (`local.properties`) *(Optional, but Recommended)***: 
  Providing a Gemini API key is **optional**, but **highly recommended for the best experience** (enables AI-powered book summary, genre classification, and chapter storyline extraction when importing books).

  **How to get a key**:
  1. Go to **[Google AI Studio](https://aistudio.google.com/app/apikey)** and create a free API key.
  2. Copy `local.properties.example` to `local.properties` in the project root:
     ```bash
     cp local.properties.example local.properties
     ```
  3. Open `local.properties` and add your key:
     ```properties
     GEMINI_API_KEY=your_gemini_api_key_here
     ```
- **Active Internet Connection**: Required on first launch to download voice models from Hugging Face — once downloaded, speech synthesis runs 100% offline.
- **EPUB or PDF Book**: Supports importing EPUB and PDF document formats.

## Running the App

### Option A: From Android Studio (Recommended)

1. Open the project folder in Android Studio and wait for Gradle sync to complete.
2. Select your target configuration from the top toolbar dropdown:
   - **`androidApp`**: To launch on a connected Android device or emulator.
   - **`desktopApp`**: To launch the native desktop app.
3. Click the green **Run ▶** button (or press `Shift + F10` / `Control + R`).

### Option B: From Command Line Terminal

- **Run Desktop Application**:
  ```bash
  ./gradlew :desktopApp:run
  ```

- **Install & Run Android Debug APK**:
  ```bash
  ./gradlew :androidApp:installDebug
  ```

## Getting Started in the App

1. Launch the app on your device or desktop.
2. Go to **Voice Settings** and download at least one voice model - you can delete the existing one or downloading one if you don't like it..
3. Import an EPUB or PDF book using the **Import Book (+)** button.
4. Tap any chapter to start listening with real-time word/sentence highlighting!

# Built using

## Multiplatform Libraries

- **[Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform.html)**: Code sharing across Android and Desktop.
- **[Compose Multiplatform](https://www.jetbrains.com/lp/compose-multiplatform/)**: Declarative UI framework shared seamlessly across Android and Desktop.
- **[BuildKonfig](https://github.com/yshrsmz/BuildKonfig)**: Secure multiplatform BuildConfig generator for KMP API keys and environment properties.
- **[Coil 3](https://coil-kt.github.io/coil/)**: Image Loading and caching for Compose Multiplatform.
- **[FileKit](https://github.com/vinceglb/FileKit)**: Cross-platform file picker and document imports via native dialogs. 
- **[Kermit](https://kermit.touchlab.co/)**: Logging library for Kotlin Multiplatform projects.
- **[KitePDF](https://github.com/yuroyami/KitePDF)**: Document metadata rendering and text extraction for PDF files.
- **[Koin](https://insert-koin.io/)**: Pragmatic lightweight dependency injection framework for Kotlin & KMP.
- **[Koog](https://github.com/KoogAI/koog)**: Modern AI Agent framework for intelligent book metadata and chapter extraction.
- **[Kotlinx Serialization](https://github.com/Kotlin/kotlinx.serialization)**: Kotlin multiplatform JSON serialization and deserialization.
- **[Ktor](https://ktor.io/)**: Asynchronous network client for resource access over HTTP.
- **[Navigation3 (Nav3)](https://developer.android.com/guide/navigation)**: Adaptive Compose Navigation 3 via a controlled type-safe backstack.
- **[Preferences DataStore](https://developer.android.com/topic/libraries/architecture/datastore)**: Persistent storage for settings as key-value pairs.
- **[Room 3](https://developer.android.com/kotlin/multiplatform/room)**: Abstraction layer for simplified SQLite database interaction on KMP.

## Android Libraries

- **[Sherpa-Onnx](https://github.com/k2-fsa/sherpa-onnx)**: On-device offline text-to-speech (TTS) model inference engine.
- **[Media3](https://developer.android.com/media/media3)**: Native player management through media session.

## Desktop Libraries

- **[Piper JNI](https://github.com/jvoice-project/piper-jni)**: Piper's own native engine for model inference to its own models.

## Resources

- **[Hugging Face](https://huggingface.co/)**: Provides the pre-trained models and assets needed for text-to-speech.


# Architecture

![Loudly Written Architectural Diagram](assets/architecture.svg)

# Roadmap (If I had more time)
- Add chapter images/illustrations capture.
- AI re-arrangement of chapters - divide into book into storylines for people who do not like the author's constant change of POVs.
- Support for frontier TTS models.

# License

This project is licensed under the **[Apache License 2.0](LICENSE)**.

# Last comment

I had a lot of fun building this. I hope you'll enjoy using it as much as I do.
PS: I know this is a contest project, but if you have ideas of making this better, 
or would like make it better yourself, feel free to reach out.
