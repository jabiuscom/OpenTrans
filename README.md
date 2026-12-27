# AutoTrans

[한국어 사용법](README.ko.md) · [Privacy](PRIVACY.md) · [Contributing](CONTRIBUTING.md)

Watch a video without captions on Android. AutoTrans listens to authorized playback audio, recognizes the language on the phone, and displays a movable translated subtitle over the video. An optional OCR mode reads text near the bottom of the screen.

**Experimental · Android 11+ · arm64-v8a and x86_64 · no API key required by default**

<p>
  <img src="docs/home-ko.png" alt="Caption settings in Korean" width="260">
  <img src="docs/style-ko.png" alt="Caption style editor in Korean" width="260">
</p>

## Start watching

1. [Build and install](#build) the app. Allow display over other apps.
2. Pick the language you want to **read**. Leave **On device** selected for local processing.
3. Select **Video audio** and tap **Start captions**. Approve Android recording and screen sharing, then play a video. Use single-app sharing when available.
4. Drag the caption up or down. Long-press it or use **Stop translation** to end the session.

Tap the landscape or **Caption style** to preview text size, color and background opacity. Adjustments are saved on the phone and applied to active captions. For OCR, choose **Screen text** and tap **Start text translation**.

Audio recognition supports English, Japanese, Mandarin and Korean. Output options are Korean, English, Japanese, Chinese, Spanish, French, German, Italian, Portuguese, Russian, Hindi, Indonesian, Thai and Vietnamese. Actual language pairs depend on the engine. The UI supports English and Korean.

The first preview starts after about 1.2 seconds of audio, plus recognition and translation time. Each phrase can change as more speech arrives. The app drops outdated previews if a translation runs slowly. Music, overlapping voices, incomplete sentences and language switches can cause errors. Protected video and apps that prevent playback capture may return silence or a blank image.

## Choose a translation engine

| Engine | Example full POST URL | Setup |
| --- | --- | --- |
| On device | No server | ML Kit downloads models on first use. Optional direct Japanese → Korean model below. |
| OpenAI-compatible API | `http://127.0.0.1:8080/v1/chat/completions` | Enter the model ID served by llama.cpp, LM Studio or a compatible HTTPS provider. |
| Ollama | `http://127.0.0.1:11434/api/chat` | Enter an installed model name from `ollama list`. |
| LibreTranslate | `http://127.0.0.1:5000/translate` | Use a self-hosted or hosted instance with the requested language pair. |

**Use a local LLM on your computer.** Start Ollama, install a multilingual model, connect the phone by USB with debugging enabled, and run the following on the computer.

```sh
adb reverse tcp:11434 tcp:11434
```

Pick Ollama in AutoTrans and enter the exact installed model tag. Remove forwarding afterward with `adb reverse --remove tcp:11434`. Forward only a service you trust. Other apps on the phone may also reach that port while forwarding is active.

The same technique works for other local servers by changing the port. Without forwarding, 127.0.0.1 refers to the phone itself. A compatible inference app on the phone can serve a local model. AutoTrans does not bundle a general-purpose LLM. For wireless access use an HTTPS server with a trusted certificate.

**Use a hosted provider.** Enter a full HTTPS endpoint and model ID, then supply a session key if needed. Chat endpoints use a bearer token. LibreTranslate receives `api_key` in the JSON body. Only non-streaming responses are supported. Raw audio and frames stay on the device. **Recognized text is sent repeatedly to the selected endpoint**, including partial captions and possibly private screen text. Check the destination before confirming. Charges may apply. [Read the data flow](PRIVACY.md).

## Build

Use Linux or WSL, JDK 21, Android SDK platform 37, Build Tools 36.0.0, Python 3.12, Bash, curl, unzip, tar, bzip2 and sha256sum. Set `ANDROID_HOME` or `sdk.dir` in local.properties. Review [third-party terms](THIRD_PARTY.md) before downloading.

```sh
git clone https://github.com/jabiuscom/AutoTrans.git
cd AutoTrans
./prepare-model.sh
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The setup script verifies the runtime downloads and extracts the speech model and test clips from a roughly 1 GB archive. Weights, sample recordings and keys are excluded from Git. This repository publishes source only.

**Optional Japanese → Korean translation.** Install Python venv support, run `./prepare-japanese.sh` before building and rebuild the app. This downloads about 1.1 GB more and quantizes a dedicated translation model. It adds about 257 MiB to the APK and uses roughly the same additional space on the phone at first use. Only **On device** uses this model. When absent or unavailable, ML Kit handles the pair.

## Development

```sh
./gradlew testDebugUnitTest lintDebug
# Optional, on a dedicated test device after full speech setup
./gradlew connectedDebugAndroidTest
```

For compilation and JVM tests without model weights, use `./prepare-model.sh --runtime-only`. Such builds cannot recognize speech. See [CONTRIBUTING.md](CONTRIBUTING.md) for the provider interface, tests and limitations.

Original project code is available under the [MIT License](LICENSE). Dependencies, weights, tokenizers, training data and API services have separate terms.
