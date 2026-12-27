# OpenTrans

**[Download the Android APK](https://github.com/jabiuscom/OpenTrans/releases/latest/download/OpenTrans.apk)** · [Free setup guide](#use-opentrans-for-free) · [Watch the YouTube Short](https://www.youtube.com/shorts/8GYHf6QBEtk) · [iPhone setup](ios/README.md) · [한국어 설명](README.ko.md)

[![OpenTrans on Android beside an illustrated Japanese train video with English subtitles. Watch the demo on YouTube Shorts.](docs/cover-en.png)](https://www.youtube.com/shorts/8GYHf6QBEtk)

**Watch videos in your language, even when the creator hasn’t added subtitles.** OpenTrans listens to the audio playing on your phone, detects the spoken language and displays translated subtitles over the video. On Android, you can keep watching in YouTube or another player that allows audio capture.

Choose the language you want to read. Speech recognition runs on your phone. Start with on-device translation for free, connect your own computer or use an API key.

## What you’ll see

**Show original text** is on by default for new installs. Updates preserve your preference. As speech is recognized, the original appears first. The translation appears underneath when ready.

By default, reading time starts when the translation reaches the screen. Each translation stays visible for at least 2.5 to 7 seconds depending on its length, or 6 to 10 seconds if speech pauses. During rapid dialogue, only the two most recent waiting translations are kept, so some lines may be skipped.

**Need longer to read?** Add 0–5 seconds under **Settings → Caption style → Extra reading time** on Android or **Settings → Extra reading time** on iPhone. Longer holds may skip more lines during rapid dialogue. On Android, a mint line marked › previews upcoming speech while the current translation stays visible.

The train scene above is an illustration. These examples show how speech could appear with **Show original text** enabled. The wording depends on the audio and translation model.

| Spoken language | What you hear | What you read in English |
| --- | --- | --- |
| Japanese · travel | これが終電です。 | It’s the last train. |
| Mandarin · cooking | 先关火，再加葱花。 | Turn off the heat, then add the scallions. |
| Korean · tutorial | 저장하기 전에 미리 볼 수 있어요. | You can preview it before saving. |

### On a real phone

<p align="center">
  <img src="docs/ios/sim-home-en.png" width="30%" alt="OpenTrans with English selected as the subtitle language">
  <img src="docs/ios/sim-provider-en.png" width="30%" alt="Claude translation settings with an empty API key field">
  <img src="docs/ios/sim-speech-en.png" width="30%" alt="English speech recognized from a test video">
</p>

The **iPhone simulator** shows the home screen, Claude settings and English speech recognition during local playback. The sample video pairs a voice recording with a waveform.

## Start watching on Android

[OpenTrans APK](https://github.com/jabiuscom/OpenTrans/releases/latest/download/OpenTrans.apk) · Android 11+ · arm64-v8a and x86_64 · [Release notes and SHA-256](https://github.com/jabiuscom/OpenTrans/releases/latest)

1. Install the APK and allow OpenTrans to display over other apps.
2. Pick your **Subtitle language** and leave **On device** selected. The first translation for a language may require a model download.
3. Tap **Start captions**, allow recording and screen sharing, then play your video. OpenTrans uses playback audio and leaves the microphone off.
4. Drag the subtitle up or down. Long-press it to stop, or tap **Stop translation** in OpenTrans.

<p align="center">
  <img src="docs/home-en.png" width="30%" alt="Galaxy Z Flip7 showing the Allow overlay prompt">
  <img src="docs/route-en.png" width="30%" alt="On-device, local server and external API options on Android">
  <img src="docs/style-en.png" width="30%" alt="Android subtitle size, background opacity and text color preview">
</p>

**Galaxy Z Flip7** · Allow the overlay, choose a translation engine and preview the subtitle style. Tap **Settings → Caption style** to change the size, color and background opacity. If you want to translate existing text instead of speech, **Settings → Input → Screen text** reads the bottom 45% of the screen.

**What works today**

- The Android app detects English, Japanese, Mandarin and Korean. You can read subtitles in Korean, English, Japanese, Chinese, Spanish, French, German, Italian, Portuguese, Russian, Hindi, Indonesian, Thai or Vietnamese, depending on the engine.
- In normal mode, Android starts previewing speech after about 1.2 seconds plus recognition time. A pause or 3.6 seconds of continuous audio closes a segment. Only closed segments go to translation. Recognition continues while a translation is in flight. Slow devices or servers may skip older segments. Protected content or apps that block capture may produce no subtitles.
- **[iPhone · iOS 18+](ios/README.md)** is an experimental Xcode build with English and Korean controls. Local file playback was tested on a physical phone. Capturing another app’s audio and keeping subtitles visible in Picture in Picture still need verification. The APK is for Android only.

<details>
<summary>Installing over a development build</summary>

A debug build signed with a different key can conflict with the release. Removing the debug app erases its settings.

</details>

## Use OpenTrans for free

**For long videos, start on your phone.** The standard app includes on-device translation. You can skip API keys and billing entirely. Pick one of these options.

| Setup | Choose | Cost and limits |
| --- | --- | --- |
| Phone only | **On device** on Android or **Apple Translation** on iPhone | No translation API fees or request quotas. Language packs may require an initial download. |
| Try a different model from your phone | **Gemini free tier** | Requires an API key and internet access. Quotas apply and recognized text goes to Google. |
| Run a local LLM on your computer | [Connect Ollama](#translate-on-your-own-computer) | No external API charges with a local model. Keep your computer on. Speed depends on hardware. |

### Use your phone without a key

1. On Android, install the [APK](https://github.com/jabiuscom/OpenTrans/releases/latest/download/OpenTrans.apk) and allow overlays. Choose your **Subtitle language**, then **Translation engine → On device**.
2. Connect to Wi-Fi. To prepare offline translation in advance, open **Settings → Offline languages** and tap a video language. Wait for ✓, then tap **Start captions**, allow recording and screen sharing, and play a video in another language. If you see only the original, wait for language packs to download and replay the same section.
3. Turn on **Settings → Show original text** to check recognition. If the transcript is right but the translation sounds awkward, compare the same clip with Gemini or Ollama. The public APK uses [ML Kit](https://developers.google.com/ml-kit/language/translation), which translates between non-English languages through English.

**iPhone** users can [build the app](ios/README.md), select **Settings → Translation engine → Apple Translation** and use **Open video file** to prepare language packs. Capturing audio from other apps is experimental.

### Try the Gemini free tier

1. In [Google AI Studio](https://aistudio.google.com/apikey), verify that the project is on the **free tier** and create a key for that project. Leave paid billing disabled to avoid charges. If the free tier is unavailable, use on-device translation.
2. On Android choose **Translation engine → External API → Server type → Gemini**. On iPhone choose **Settings → Translation engine → Gemini**. Keep `gemini-3.1-flash-lite`, enter your key and tap **Test with “Hello”**. Tap **Use these settings** on Android or **Done** on iPhone, then start captions.
3. Frequent requests during long videos can exhaust your [project limits](https://aistudio.google.com/rate-limit). Fallback is on by default. Check **Settings → Switch to on-device on server error** on Android or **Use Apple Translation on server error** on iPhone. The first failed request switches the rest of the session to your device. This does not limit charges on a paid account.

Check [Google’s pricing](https://ai.google.dev/gemini-api/docs/pricing#gemini-3.1-flash-lite) for free input and output eligibility. Connection tests also count. Speech recognition runs locally, but recognized text goes to Google. Under the [unpaid services terms](https://ai.google.dev/gemini-api/terms#unpaid-services), content may be used to improve products. Use on-device translation for private conversations or sensitive videos.

## Choose a translation engine

| What you want | Select | How it works |
| --- | --- | --- |
| Free translation on your phone | **On device** | The public APK uses SenseVoiceSmall for speech and ML Kit for translation. iPhone uses Apple Translation. |
| Run a model on your computer | **Local server** | Connect Android over USB to a local service such as Ollama. For Wi-Fi or iPhone, use a trusted HTTPS endpoint. |
| Use a hosted model | **External API** | Choose OpenAI, Claude or Gemini. Recognized text goes to that provider and charges may apply. |

**Check the transcript first.** Enable **Show original text**. If the words are already wrong, switching translation models may leave the error intact. If the words are right but the subtitle sounds unnatural, compare the same clip across engines. **Test with “Hello”** checks connectivity and response time.

### Connect an API key

Choose **External API → Server type → OpenAI (GPT), Claude or Gemini**. Enter your own API key, keep or edit the suggested model ID, then use **Test with “Hello”**. No custom URL is required. Keys are session-only. These services translate recognized text. Audio recognition stays local. API billing is separate from a ChatGPT subscription.

| Provider | Default model | Key |
| --- | --- | --- |
| OpenAI | `gpt-4.1-mini` | [OpenAI Platform](https://platform.openai.com/api-keys) |
| Claude | `claude-haiku-4-5` | [Claude Console](https://platform.claude.com/settings/keys) |
| Gemini | `gemini-3.1-flash-lite` | [Google AI Studio](https://aistudio.google.com/apikey) |

You can change the suggested model ID. The app sends text for translation, so entering an audio streaming model ID will not enable a speech-to-speech API. On iPhone, pick a provider in **Settings → Translation engine**.

### Translate on your own computer

Select **Local server** for 127.0.0.1 on this phone or via USB, or **External API** for HTTPS, including a server on your own network. Choose the protocol and enter its full endpoint. Only text translation is delegated. Speech recognition and OCR still run on Android.

| Engine | Example full POST URL | Setup |
| --- | --- | --- |
| OpenAI-compatible API | `http://127.0.0.1:8080/v1/chat/completions` | Enter the model ID served by llama.cpp, LM Studio or a compatible HTTPS provider. |
| Ollama | `http://127.0.0.1:11434/api/chat` | Enter an installed model name from `ollama list`. |
| LibreTranslate | `http://127.0.0.1:5000/translate` | Use a self-hosted or hosted instance with the requested language pair. |

**Use a local LLM on your computer.** Install [Ollama](https://ollama.com/download) and [Android Platform Tools](https://developer.android.com/tools/releases/platform-tools). Start Ollama, enable USB debugging and connect Android to a trusted computer. Authorize that computer and run these commands to try [Qwen 2.5 3B](https://ollama.com/library/qwen2.5:3b).

```sh
ollama pull qwen2.5:3b
adb reverse tcp:11434 tcp:11434
```

Pick **Translation engine → Local server → Server type → Ollama**. Enter `http://127.0.0.1:11434/api/chat` and `qwen2.5:3b`. No API key is needed. Tap **Test with “Hello”**, then **Use these settings**. Remove forwarding afterward with `adb reverse --remove tcp:11434`. Forward only a service you trust. Other apps on the phone may also reach that port while forwarding is active.

Two translation models to try on your own server are [Hy-MT2 1.8B](https://huggingface.co/tencent/Hy-MT2-1.8B-GGUF) and [TranslateGemma 4B](https://huggingface.co/google/translategemma-4b-it). Neither ships in the APK. Configure the server for the model’s input template and expose one of the supported API formats above.

**Run on the phone itself.** Start a separate inference app that serves an installed model on 127.0.0.1. In **Local server**, choose Ollama or OpenAI-compatible, enter the full chat URL and tap **List local models**. This queries only that port’s `/api/tags` or `/v1/models`. If the server lacks a list API, enter the model ID manually. Check with **Test with “Hello”**. No USB forwarding is needed.

The same technique works for other local servers by changing the port. Without forwarding, 127.0.0.1 refers to the phone itself. A compatible inference app on the phone can serve a local model. OpenTrans does not bundle a general-purpose LLM. For wireless access use an HTTPS server with a trusted certificate.

**Custom HTTPS servers.** Enter the full endpoint and, for chat services, the model ID. Supply a session key if needed. Chat endpoints use a bearer token. LibreTranslate receives `api_key` in the JSON body. Only non-streaming responses are supported. Raw audio and frames stay on the device. **Recognized text is sent repeatedly to the selected endpoint**, including up to two preceding speech segments for context on chat models, or potentially private screen text in OCR mode. Check the destination before confirming. Charges may apply. [Read the data flow](PRIVACY.md).

## Device options

- **Offline languages** prepares ML Kit for a specific language pair. Builds with the optional Japanese model also show a direct translation switch when Korean is selected. The public APK excludes those weights.
- **Power saving** uses two speech threads instead of three, skips the optional Japanese model and decodes only at pauses or after 3.6 seconds. Defaults on for devices marked low RAM, with fewer than 4 GiB of system memory or up to three available CPU cores. Override it in Settings.
- **Show original text** displays recognized text above the translation.
- **Switch to on-device on server error** defaults to on unless you saved another preference. The first server error switches the session to on-device translation, including for authorization errors. Models may require a download.
- Build with `./gradlew -Pcompact assembleDebug` to omit the Japanese assets even if prepared locally. Speech recognition stays available.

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

[Privacy](PRIVACY.md) · [Third-party notices](THIRD_PARTY.md) · [Contributing](CONTRIBUTING.md) · [MIT license](LICENSE)
