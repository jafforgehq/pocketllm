# PocketLLM - Claude Development Guide

## Project Overview
PocketLLM is an Android app that runs large language models locally on mobile devices using MediaPipe for on-device inference. The app follows clean architecture principles with Kotlin/Compose.

## Development Commands

### Build & Run
```bash
# Build debug version
./gradlew assembleDebug

# Build release version  
./gradlew assembleRelease

# Install debug on connected device
./gradlew installDebug

# Run tests
./gradlew test

# Run lint checks
./gradlew lint
```

### Project Structure
```
app/src/main/java/com/jafforge/pocketllm/
├── data/           # Repository implementations & data layer
├── di/             # Hilt dependency injection modules  
├── domain/         # Business logic, models, use cases
│   ├── model/      # Data classes (ModelInfo, ModelType, etc.)
│   ├── repository/ # Repository interfaces
│   └── usecase/    # Business use cases
├── presentation/   # UI layer (Compose screens & ViewModels)
│   ├── chat/       # Chat interface
│   ├── model_picker/ # Model selection
│   ├── settings/   # App settings
│   └── navigation/ # Navigation component
└── ui/            # Theme and design system
```

## Key Technologies
- **MediaPipe Tasks GenAI**: On-device LLM inference
- **Jetpack Compose**: Modern Android UI
- **Hilt**: Dependency injection
- **Clean Architecture**: Domain/Data/Presentation layers
- **Kotlin Coroutines & Flow**: Async operations

## Current Models
- **Gemma 3N E2B Instruct**: Latest Google model (3GB, requires 4GB RAM, license required)
- **Qwen2.5 3B Instruct**: High-performance model (3GB, requires 6GB RAM)
- **Gemma3 1B Instruct (Q8)**: Balanced model (1GB, requires 3GB RAM, license required)
- **Gemma3 1B Instruct (Q4)**: Efficient model (512MB, requires 2GB RAM, license required)

## Model Integration
Models are defined in `ModelType` enum with:
- Display name, filename, download URL
- File size and RAM requirements  
- Prompt format specification

Downloads handled via Android DownloadManager with progress tracking.

## Development Notes
- Use existing patterns and libraries
- Follow Material 3 design principles
- Test on physical devices for performance
- Models stored in app's internal files directory
- All processing happens on-device for privacy