# PocketLLM 🚀

**A powerful, privacy-focused Android app that brings large language models directly to your mobile device.**

PocketLLM enables you to run AI models locally on your Android phone without sending data to external servers, ensuring complete privacy and offline functionality.

## ✨ Features

- 🔒 **Complete Privacy**: All processing happens on-device - your conversations never leave your phone
- 📱 **Mobile-Optimized**: Built specifically for Android with efficient memory management
- 🤖 **Advanced AI Models**: Currently supports Qwen2.5 3B Instruct model with more models coming
- 💬 **Intuitive Chat Interface**: Clean, modern UI with message bubbles and real-time responses
- ⚡ **Offline Operation**: Works completely offline once models are downloaded
- 🔧 **Model Management**: Easy download, selection, and management of AI models
- 🎨 **Modern Design**: Built with Material 3 design system and Jetpack Compose

## 🏗️ Architecture

PocketLLM is built using modern Android development practices:

- **Clean Architecture**: Domain, data, and presentation layers
- **Jetpack Compose**: Modern declarative UI framework
- **Hilt**: Dependency injection for better testability
- **MVVM Pattern**: Reactive UI with ViewModels and StateFlow
- **MediaPipe**: On-device AI inference using Google's MediaPipe framework
- **Kotlin**: 100% Kotlin codebase with coroutines for async operations

## 📋 Requirements

- **Android 8.0 (API 26)** or higher
- **6GB RAM** minimum (for Qwen2.5 3B model)
- **4GB free storage** for model download
- **64-bit ARM processor** (most modern Android devices)

## 🚀 Getting Started

### Installation

1. **Clone the repository:**
   ```bash
   git clone https://github.com/yourusername/PocketLLM.git
   cd PocketLLM
   ```

2. **Open in Android Studio:**
   - Open Android Studio
   - Select "Open an existing project"
   - Navigate to the cloned repository

3. **Build and run:**
   - Connect your Android device or start an emulator
   - Click "Run" in Android Studio or use `./gradlew installDebug`

### First Time Setup

1. **Launch the app** - PocketLLM will open to the model selection screen
2. **Choose a model** - Select from 4 available models, with automatic recommendations based on your device
3. **Download** - The model will be downloaded and cached locally
4. **Start chatting** - Once downloaded, you can start conversing with the AI

## 🔧 Supported Models

| Model | Size | RAM Required | Description |
|-------|------|-------------|-------------|
| ⭐ Gemma 3N E2B Instruct | 3.0 GB | 4 GB | Latest Google model with optimized efficiency and quality (requires license) |
| Qwen2.5 3B Instruct | 3.0 GB | 6 GB | High-quality conversational AI model optimized for mobile |
| Gemma3 1B Instruct (Q8) | 1.0 GB | 3 GB | Balanced performance with 8-bit quantization |
| Gemma3 1B Instruct (Q4) | 512 MB | 2 GB | Efficient 4-bit quantization for lower-end devices |

The app automatically recommends the best model based on your device's available RAM and prevents installation of models that require more memory than available. The **Gemma 3N E2B** model is recommended for most devices with 4GB+ RAM due to its superior efficiency.

## 📱 App Screens

### Model Picker
- Browse available AI models
- View system requirements and recommendations
- Download and manage models
- See download progress with real-time updates

### Chat Interface
- Clean, WhatsApp-style message bubbles
- Real-time AI responses with typing indicators
- Message timestamps and delivery status
- Options to clear chat history or switch models

## 🛠️ Development

### Project Structure

```
app/src/main/java/com/jafforge/pocketllm/
├── data/           # Repository implementations
├── di/             # Dependency injection modules
├── domain/         # Business logic and models
│   ├── model/      # Data classes and enums
│   ├── repository/ # Repository interfaces
│   └── usecase/    # Business use cases
├── presentation/   # UI layer
│   ├── chat/       # Chat screen and ViewModel
│   ├── model_picker/ # Model selection screen
│   └── navigation/ # App navigation
└── ui/            # Theme and design system
```

### Key Technologies

- **MediaPipe Tasks GenAI**: For on-device LLM inference
- **Jetpack Compose**: Modern Android UI toolkit
- **Hilt**: Dependency injection framework
- **Navigation Component**: Type-safe navigation
- **Kotlin Coroutines**: Asynchronous programming
- **StateFlow/LiveData**: Reactive state management

### Building

```bash
# Debug build
./gradlew assembleDebug

# Release build
./gradlew assembleRelease

# Run tests
./gradlew test

# Run on device
./gradlew installDebug
```

## 🤝 Contributing

We welcome contributions!

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.


## 🙏 Acknowledgments

- [MediaPipe](https://ai.google.dev/edge/mediapipe/solutions/guide/) for on-device AI inference
- [Huggingface](https://huggingface.co/) for the excellent language models
- The open-source community for continuous inspiration and contributions

---

