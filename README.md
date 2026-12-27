# OpenTrans

**[⬇ Download Android APK](https://github.com/jabiuscom/OpenTrans/releases/latest/download/OpenTrans.apk)** · Android 11+ · [Releases and SHA-256](https://github.com/jabiuscom/OpenTrans/releases/latest)

[iPhone experimental build and setup](ios/README.md) · iOS 18+ · Korean interface · File playback tested on iPhone 13 Pro Max

[한국어 사용법](README.ko.md) · [Privacy](PRIVACY.md) · [Contributing](CONTRIBUTING.md)

Watch a video without captions on Android. OpenTrans listens to authorized playback audio, recognizes the language on the phone, and displays a movable translated subtitle over the video. An optional OCR mode reads text near the bottom of the screen.

**Experimental · Android 11+ · arm64-v8a and x86_64 · no API key required by default**

<p>
  <img src="docs/home-ko.png" alt="Caption settings in Korean" width="215">
  <img src="docs/route-ko.png" alt="OpenTrans" width="215">
  <img src="docs/style-ko.png" alt="Caption style editor in Korean" width="215">
</p>

## Start watching

1. Open the downloaded APK on Android and allow display over other apps. A debug build signed with another key can conflict with the release. Removing the debug app erases its settings.
2. Pick the language you want to **read**. Leave **On device** selected for local processing.
3. Tap **Start captions** in the center. Approve Android recording and screen sharing, then play a video. Use single-app sharing when available.
4. Drag the caption up or down. Long-press it or use **Stop translation** to end the session.

Open **Settings → Caption style** to preview text size, color and background opacity. Adjustments are saved on the phone and applied to active captions. For OCR, choose **Settings → Input → Screen text** and tap **Start captions**.

Audio recognition supports English, Japanese, Mandarin and Korean. Output options are Korean, English, Japanese, Chinese, Spanish, French, German, Italian, Portuguese, Russian, Hindi, Indonesian, Thai and Vietnamese. Actual language pairs depend on the engine. The UI supports English and Korean.

The first preview starts after about 1.2 seconds of audio, plus recognition and translation time. Each phrase can change as more speech arrives. The app drops outdated previews if a translation runs slowly. Music, overlapping voices, incomplete sentences and language switches can cause errors. Protected video and apps that prevent playback capture may return silence or a blank image.

## Device options

- **Power saving** uses two speech threads instead of three, skips the optional Japanese model and decodes only at pauses or after 3.6 seconds. Defaults on for devices marked low RAM, with fewer than 4 GiB of system memory or up to three available CPU cores. Override it in Settings.
- **Show original text** displays recognized text above the translation.
- **Switch to on-device if offline** is opt-in. The first server error switches the session to on-device translation, including for authorization errors. Models may require a download.
- Build with `./gradlew -Pcompact assembleDebug` to omit the Japanese assets even if prepared locally. Speech recognition stays available.

## Choose a translation engine

**Use a provider key directly.** Choose **External API → Server type → OpenAI (GPT), Claude or Gemini**. Enter your own API key, keep or edit the suggested model ID, then use **Test with “Hello”**. No custom URL is required. Keys are session-only. These services translate recognized text. Audio recognition stays local. API billing is separate from a ChatGPT subscription.

| Provider | Default model | Key |
| --- | --- | --- |
| OpenAI | `gpt-4.1-mini` | [OpenAI Platform](https://platform.openai.com/api-keys) |
| Claude | `claude-haiku-4-5` | [Claude Console](https://platform.claude.com/settings/keys) |
| Gemini | `gemini-3.1-flash-lite` | [Google AI Studio](https://aistudio.google.com/apikey) |

Select **Local server** for 127.0.0.1 on this phone or via USB, or **External API** for HTTPS, including a server on your own network. Choose the protocol and enter its full endpoint. **Test with “Hello”** sends a single example and shows the response and elapsed time. It may incur a charge. Only text translation is delegated. Speech recognition and OCR still run on Android.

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

Pick **Local server → Ollama** in OpenTrans and enter the exact installed model tag. Remove forwarding afterward with `adb reverse --remove tcp:11434`. Forward only a service you trust. Other apps on the phone may also reach that port while forwarding is active.

The same technique works for other local servers by changing the port. Without forwarding, 127.0.0.1 refers to the phone itself. A compatible inference app on the phone can serve a local model. OpenTrans does not bundle a general-purpose LLM. For wireless access use an HTTPS server with a trusted certificate.

**Use a hosted provider.** Enter a full HTTPS endpoint and model ID, then supply a session key if needed. Chat endpoints use a bearer token. LibreTranslate receives `api_key` in the JSON body. Only non-streaming responses are supported. Raw audio and frames stay on the device. **Recognized text is sent repeatedly to the selected endpoint**, including partial captions and possibly private screen text. Check the destination before confirming. Charges may apply. [Read the data flow](PRIVACY.md).

## Build

Use Linux or WSL, JDK 21, Android SDK platform 37, Build Tools 36.0.0, Python 3.12, Bash, curl, unzip, tar, bzip2 and sha256sum. Set `ANDROID_HOME` or `sdk.dir` in local.properties. Review [third-party terms](THIRD_PARTY.md) before downloading.

```sh
git clone https://github.com/jabiuscom/OpenTrans.git
cd OpenTrans
./prepare-model.sh
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The setup script verifies the runtime downloads and extracts the speech model and test clips from a roughly 1 GB archive. Weights, sample recordings and keys are excluded from Git. The signed GitHub release uses the compact build with SenseVoiceSmall included.

**Optional Japanese → Korean translation.** Install Python venv support, run `./prepare-japanese.sh` before building and rebuild the app. This downloads about 1.1 GB more and quantizes a dedicated translation model. It adds about 257 MiB to the APK and uses roughly the same additional space on the phone at first use. Only **On device** uses this model. When absent or unavailable, ML Kit handles the pair.

## Development

```sh
./gradlew testDebugUnitTest lintDebug
# Optional, on a dedicated test device after full speech setup
./gradlew connectedDebugAndroidTest
```

For compilation and JVM tests without model weights, use `./prepare-model.sh --runtime-only`. Such builds cannot recognize speech. See [CONTRIBUTING.md](CONTRIBUTING.md) for the provider interface, tests and limitations.

Original project code is available under the [MIT License](LICENSE). Dependencies, weights, tokenizers, training data and API services have separate terms.
