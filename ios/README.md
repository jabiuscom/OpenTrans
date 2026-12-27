# OpenTrans for iPhone

[Android and examples](../README.md) · [Watch the YouTube Short](https://www.youtube.com/shorts/8GYHf6QBEtk) · [한국어 설명](README.ko.md)

OpenTrans turns spoken dialogue into translated subtitles. The experimental iPhone app requires iOS 18 or later and an Xcode build. Its controls are in Korean. There is no App Store or TestFlight build.

**Start with a local video.** On an iPhone 13 Pro Max we verified English speech recognition during file playback, Japanese-to-Korean subtitles using a private server, and Picture in Picture (PiP) with sample audio. Continuous captions from another app’s audio still need verification.

<p align="center">
  <img src="../docs/ios/iphone-home.png" width="30%" alt="Choosing the subtitle language and translation engine on an iPhone 13 Pro Max">
  <img src="../docs/ios/iphone-en.png" width="30%" alt="English speech recognized from a test video">
  <img src="../docs/ios/iphone-ja-ko.png" width="30%" alt="Japanese dialogue with Korean subtitles translated by a private server">
</p>

## Install on an iPhone

Use a Mac with Xcode 16 or later, the iOS 18 SDK or newer, XcodeGen and an Apple development team that supports Keychain Sharing. From the repository root, run these commands.

```sh
brew install xcodegen
cd ios
./prepare.sh
xcodegen generate
open OpenTrans.xcodeproj
```

The preparation script downloads the model archive (about 1 GB) and iOS runtime and checks their SHA-256 hashes. See [third-party licenses](../THIRD_PARTY.md).

1. Set `OT_ID` to your own unique bundle ID in the project’s Build Settings. To keep it across regenerations, edit `project.yml` before running XcodeGen.
2. Select the same team under Signing & Capabilities for OpenTrans and Broadcast. Both targets use the keychain group `$(AppIdentifierPrefix)$(OT_ID).audio` in the included entitlements. The extension ID is `<OT_ID>.Broadcast`.
3. Connect your iPhone and run the OpenTrans scheme.

## Watch a video

- **Local file** — Tap **동영상 파일 열기** (Open video file) and select an unprotected video in Files. OpenTrans reads the first audio track and shows subtitles in its player. Use this mode to prepare Apple translation language packs.
- **Another app** — Tap **자막 시작** (Start captions), select OpenTrans in the broadcast picker and wait for the countdown. Tap **작은 자막 창 열기** (Open caption window) and switch to your video app. When finished, stop broadcasting in Control Center and stop captions in OpenTrans.

iOS manages the floating window through PiP. [ReplayKit](https://developer.apple.com/documentation/replaykit) is incompatible with AVPlayer content. Capture restrictions, protected video, another PiP window or background limits can interrupt audio or close the window.

SenseVoice detects English, Japanese, Mandarin and Korean on the phone. Translation starts at a speech break or after about 2.4 seconds. Processing adds latency. When speech backs up, recent audio takes priority.

**Show original text** (원문 함께 표시) is on by default for new installs. Updates preserve your choice. The original appears first, followed by the translation underneath. Reading time starts when the translation appears. It stays for at least 2.5–7 seconds depending on length, or 6–10 seconds during silence. Only the two most recent waiting translations are kept, so fast dialogue can skip lines.

## Choose a translation engine

Open **설정 → 번역 방식** (Settings → Translation engine).

- **On device** — [Apple Translation](https://developer.apple.com/documentation/translation/translationsession) is the default. Check language support on your phone. Downloading packs may require internet access and permission. If translation fails, the original appears.
- **API key** — Choose OpenAI, Claude or Gemini to fill in the endpoint and model. See [keys and default models](../README.md#choose-a-translation-engine). Enter your key and test with **‘Hello’로 연결 확인**. Tests may incur API charges separate from a chat subscription. Enter your key again for each session.
- **Your own server** — Choose Ollama, OpenAI-compatible or LibreTranslate. Use a full HTTPS endpoint with a certificate trusted by the phone. For Ollama, enter a model name and a URL such as `https://your-host.example/api/chat`. Other common paths are `/v1/chat/completions` and `/translate`. On iPhone, localhost refers to the phone itself.

Confirm the destination before starting a remote session. OpenTrans sends recognized text, language codes and, where required, a model ID and key. Closing settings keeps entries in memory. Starting a session clears the key field and stopping it releases the session key. See [privacy](../PRIVACY.md).

<details>
<summary>Simulator screenshots and test results</summary>

<p>
  <img src="../docs/ios/sim-home.png" width="190" alt="Start captions">
  <img src="../docs/ios/sim-providers.png" width="190" alt="Claude API settings">
  <img src="../docs/ios/sim-original.png" width="190" alt="Recognized English speech">
  <img src="../docs/ios/sim-jp-2.png" width="190" alt="Japanese original and Korean translation">
</p>

Test videos paired public speech samples with waveforms. Japanese speech was recognized locally and translated by a private server. We also verified fallback to the original when Apple language packs were unavailable.

</details>

## Development checks

The [iOS workflow](https://github.com/jabiuscom/OpenTrans/actions/workflows/ios.yml) builds the unsigned app and extension without the model. Run the full preparation script for device installation.

On Linux x86_64 with Swift 6, run `ios/Tests/linux.sh` from the repository root to check audio segmentation, subtitle timing and server settings. Run `./prepare-model.sh` and then `ios/Tests/linux.sh --speech` for speech recognition in four languages. These tests do not exercise iOS media frameworks or Apple Translation.
