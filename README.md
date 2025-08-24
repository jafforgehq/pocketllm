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
2. **Choose a model** - Currently supports Qwen2.5 3B Instruct (3GB download)
3. **Download** - The model will be downloaded and cached locally
4. **Start chatting** - Once downloaded, you can start conversing with the AI

## 🔧 Supported Models

| Model | Size | RAM Required | Description |
|-------|------|-------------|-------------|
| Qwen2.5 3B Instruct | 3.0 GB | 6 GB | High-quality conversational AI model optimized for mobile |

*More models coming soon! The architecture supports easy addition of new models.*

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

We welcome contributions! Please see our [Contributing Guide](CONTRIBUTING.md) for details.

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 🔒 Privacy & Security

PocketLLM is designed with privacy as a core principle:

- **No data transmission**: All processing happens locally on your device
- **No analytics**: We don't collect usage data or analytics
- **No accounts required**: Use the app without any sign-up process
- **Open source**: Full transparency with open source code

## 🆘 Support & FAQ

### Common Issues

**Q: The app crashes when I try to use a model**
A: Ensure your device has sufficient RAM (6GB+) and storage space for the model.

**Q: Model download is slow or fails**
A: Check your internet connection and ensure you have enough free storage space.

**Q: Responses are slow**
A: Response time depends on your device's processor. Newer devices with more powerful CPUs will generate responses faster.

### Getting Help

- 🐛 Report bugs by creating an [issue](https://github.com/yourusername/PocketLLM/issues)
- 💬 Join our [discussions](https://github.com/yourusername/PocketLLM/discussions) for questions
- 📧 Email us at support@pocketllm.app

## 🚀 Future Roadmap

- [ ] Support for additional AI models (Llama, Gemma, etc.)
- [ ] Custom model loading from Hugging Face
- [ ] Conversation history persistence
- [ ] Export chat conversations
- [ ] Voice input and output
- [ ] Multi-language support
- [ ] Tablet-optimized UI
- [ ] Performance optimizations

## 🙏 Acknowledgments

- [MediaPipe](https://mediapipe.dev/) for on-device AI inference
- [Qwen Team](https://huggingface.co/Qwen) for the excellent language models
- [Android Jetpack](https://developer.android.com/jetpack) for modern Android development tools
- The open-source community for continuous inspiration and contributions

---

Made with ❤️ for privacy-conscious mobile AI enthusiasts