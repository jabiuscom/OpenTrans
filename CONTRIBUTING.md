# Contributing

Please use a short issue or pull request with steps to reproduce, Android version, engine, source language, target language and a synthetic example. Keep API credentials, personal captions, private video links and device identifiers out of the repository.

## Run checks

Use the toolchain in the [build guide](README.md#build). For a quick source check without weights run the following in a fresh checkout.

```sh
./prepare-model.sh --runtime-only
./gradlew testDebugUnitTest lintDebug assembleDebug
```

Use the full setup script before testing speech. Run instrumented tests on a dedicated device. The Japanese tests require the optional conversion. Test session cancellation, rotation, recording denial, muted playback and translation failures. ML Kit may need an initial download.

### Test a local translation server

`LoopbackTest.localModelProtocol` checks the Ollama request against a mock server on Android. The optional Japanese integration test sends a fixed example to a LibreTranslate-compatible service that you run on your development machine. With the app and test APK installed, substitute the port used by that service.

```sh
adb reverse --no-rebind tcp:18774 tcp:18774
adb shell am instrument -w -e pcPort 18774 -e class com.jabius.autotrans.LoopbackTest com.jabius.autotrans.test/androidx.test.runner.AndroidJUnitRunner
adb reverse --remove tcp:18774
```

The test checks for Hangul in the response. Review translation quality separately with native speakers.

## Add an engine

1. Implement `TranslationProvider` or extend `ServerTranslator.Protocol` for another non-streaming JSON API. Input is text and two language codes. Return a subtitle or null while a model is preparing.
2. Keep the indices in the language and engine menus stable. Add the endpoint preset and both English and Korean labels. Make the destination and transmitted fields clear before capture.
3. Follow the session lifecycle in `CaptionService`. Cancel network requests immediately at stop. Release native model resources only after the worker finishes. Never use an implicit external fallback.
4. Cover request format, malformed responses, cancellation, and credentials with local tests. Do not require live keys in CI.

Audio takes the path `PlaybackReader → SpeechChunk → SenseVoice → CaptionService`. OCR goes through `ScreenReader`. Both share language detection, translation, and the overlay. Source detection currently uses four languages. Additional output languages require engine support and do not extend speech recognition.

## Known limitations

The Japanese OCR recognizer can misread other scripts. Language inference is heuristic. A slow LLM may skip revisions. The native ONNX JNI bridge has a 16 KB alignment lint warning. Check devices with 16 KB pages before release. API results and fixture tests do not establish translation quality for arbitrary videos.
