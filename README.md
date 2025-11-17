# PocketLLM

[![Build & Test](https://github.com/jafforgehq/pocketllm/actions/workflows/build.yml/badge.svg)](https://github.com/jafforgehq/pocketllm/actions/workflows/build.yml)

An Android app that runs Google's Gemma 3n language model locally on your device using MediaPipe. Built as a portfolio project to demonstrate modern Android development practices.

## Features

- **On-device inference**: All processing happens locally using MediaPipe Tasks GenAI
- **Clean architecture**: Separation of concerns with domain/data/presentation layers
- **Modern Android**: Jetpack Compose UI, Hilt DI, Kotlin Coroutines
- **Proper testing**: Unit and integration tests with MockK and Turbine
- **Resource management**: Handles 3GB native memory cleanup to prevent leaks
- **Secure storage**: HuggingFace tokens stored using EncryptedSharedPreferences

## Requirements

- Android 8.0 (API 26) or higher
- 4GB RAM minimum
- ~3GB free storage for model download
- 64-bit ARM processor
- HuggingFace account (for model download)

## Getting Started

1. Clone the repository:
   ```bash
   git clone https://github.com/yourusername/PocketLLM.git
   cd PocketLLM
   ```

2. Open in Android Studio and build:
   ```bash
   ./gradlew assembleDebug
   ```

3. Run on device or emulator:
   ```bash
   ./gradlew installDebug
   ```

### First Time Setup

1. Launch the app and enter your HuggingFace API token
2. The Gemma 3n E2B model (~3GB) will download via WorkManager
3. Once downloaded, start chatting with the model

The app uses **Gemma 3n E2B Instruct** (int4 quantized), Google's efficient 3B parameter model optimized for mobile devices.

## Architecture

Clean architecture with three layers:

```
app/src/main/java/com/jafforge/pocketllm/
├── data/           # Repository implementations, workers
├── di/             # Hilt dependency injection modules
├── domain/         # Business logic
│   ├── model/      # Data classes (ModelType, ChatMessage)
│   ├── repository/ # Repository interfaces
│   └── usecase/    # Use cases (InitializeChat, SendMessage)
└── presentation/   # Compose UI and ViewModels
    ├── chat/       # Chat screen
    ├── onboarding/ # Model download screen
    └── navigation/
```

### Tech Stack

- **MediaPipe Tasks GenAI** - On-device LLM inference (manages ~3GB native memory)
- **Jetpack Compose** - Declarative UI
- **Hilt** - Dependency injection
- **Kotlin Coroutines & Flow** - Async operations and reactive streams
- **WorkManager** - Background model downloads with progress tracking
- **EncryptedSharedPreferences** - Secure token storage

### Testing

The project includes unit and integration tests:

```bash
./gradlew test  # Runs all tests (55+ tests)
```

Tests cover:
- ViewModels with state management
- Repository implementations
- File integrity verification
- Chat flow integration

Built with MockK for mocking and Turbine for Flow testing.

## Key Implementation Details

- **Memory management**: ChatViewModel properly cleans up MediaPipe resources in `onCleared()` to prevent native memory leaks
- **Download handling**: Uses WorkManager for reliable background downloads with progress tracking
- **Error handling**: Comprehensive error handling for network failures, file corruption, and initialization errors
- **File integrity**: SHA256 verification framework for downloaded models (checksum computation pending)

## License

MIT License.

## Demo

<img src="assets/demo.gif" width="450" />


## Acknowledgments

- [MediaPipe](https://ai.google.dev/edge/mediapipe/solutions/guide) for on-device AI inference
- [Google](https://huggingface.co/google/gemma-3n-E2B-it-litert-preview) for the Gemma model
- [HuggingFace](https://huggingface.co/) for model hosting

