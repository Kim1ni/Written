Greetings mortals!!! Welcome to LoudlyWritten...

(I know the repo is called 'Written' but just go with it)

Reading through large chunks of text can be tiresome, especially when everyone just keeps summarizing them with AI.
While not bad, some of us still cling to the ancient ways (reading the whole damn thing), but these ways need to evolve.

LoudlyWritten is an attempt to 'make books worth reading'. Think of it as **doomscrolling, but automated for reading**.

Inspired by TikTok's dynamic highlighted-caption format, the current line lights up in real-time as it's spoken. If you constantly lose your place or struggle to keep track of which line you're on when reading, the active highlight serves as an effortless place marker for your eyes so you never lose your spot.

FYI: It was meant for fiction and storybooks mostly.

# Logo

<p align="center">
  <img src="assets/logo.png" alt="Loudly Written Logo" width="256" />
</p>

# Demo

# How to run the project

## Prerequisites

- **API Keys Setup (`local.properties`)**: Create a `local.properties` file in the project root (see `local.properties.example`) and add your `GEMINI_API_KEY=your_key` for AI book metadata extraction.
- **Active internet connection**: Needed initially to download voice models from Hugging Face — once downloaded, speech synthesis runs fully offline.
- **Patience**: The TTS engine may take a moment to initialize on first launch, and voice models require time to download.
- **Downloaded voice model (At least one)**: Select and download at least one voice model before playing a chapter.
- **A document of your choosing**: Supports EPUB and PDF file formats.

## RUN IT!!!
It's pretty straightforward. Choose the platform configuration up there, then run it.

# Built using

## Multiplatform Libraries

- **[Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform.html)**: Code sharing across Android and Desktop.
- **[BuildKonfig](https://github.com/yshrsmz/BuildKonfig)**: Secure multiplatform BuildConfig generator for KMP API keys and environment properties.
- **[Coil 3](https://coil-kt.github.io/coil/)**: Image Loading and caching for Compose Multiplatform.
- **[FileKit](https://github.com/vinceglb/FileKit)**: Cross-platform file picker and document imports via native dialogs. 
- **[Kermit](https://kermit.touchlab.co/)**: Logging library for Kotlin Multiplatform projects.
- **[KitePDF](https://github.com/yuroyami/KitePDF)**: Document metadata rendering and text extraction for PDF files.
- **[Koin](https://insert-koin.io/)**: Pragmatic lightweight dependency injection framework for Kotlin & KMP.
- **[Koog](https://github.com/KoogAI/koog)**: Modern AI Agent framework for intelligent book metadata and chapter extraction.
- **[Ktor](https://ktor.io/)**: Asynchronous network client for resource access over HTTP.
- **[Navigation3 (Nav3)](https://developer.android.com/guide/navigation)**: Adaptive Compose Navigation 3 via a controlled type-safe backstack.
- **[Preferences DataStore](https://developer.android.com/topic/libraries/architecture/datastore)**: Persistent storage for settings as key-value pairs.
- **[Room 3](https://developer.android.com/kotlin/multiplatform/room)**: Abstraction layer for simplified SQLite database interaction on KMP.
- **[Kotlinx Serialization](https://github.com/Kotlin/kotlinx.serialization)**: Kotlin multiplatform JSON serialization and deserialization.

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

# License

This project is under the **[GNU GPLv3 license](/LICENSE)**

# Last comment

I had a lot of fun building this. I hope you'll enjoy using it as much as I do.
PS: I know this is a contest project, but if you have ideas of making this better, 
or would like make it better yourself, feel free to reach out.
