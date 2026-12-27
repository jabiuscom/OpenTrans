# What OpenTrans processes

## Direct provider keys on both platforms

Choosing OpenAI, Claude or Gemini fixes the destination to `api.openai.com`, `api.anthropic.com` or `generativelanguage.googleapis.com`, respectively. Each provider receives text and translation instructions with your API key in a request header. Each request can incur charges. The app does not use your chat service login. Only enter a key you control, with suitable usage restrictions. Never include it in an issue or screenshot.

**Dialogue context and fallback.** Chat providers can receive up to two earlier speech segments with the current segment. This can add billable input tokens. LibreTranslate, OCR and connection tests do not receive these extra lines. OpenTrans temporarily caches up to 12 translation entries and their context in memory per server session. No transcript file is created. By default the first server error switches the rest of the session to on-device translation. Disable fallback in settings if preferred. It does not cap spending.

## iPhone experimental build

The file player reads the selected video and its first audio track. The optional ReplayKit extension receives system broadcast samples. It ignores video and microphone buffers and sends only app audio to the app over an encrypted loopback socket on the same iPhone. The app and its extension share a random per-session AES-GCM key and port via their Keychain access group. This entry is deleted on normal session cleanup and replaced at the next start after an interruption. It contains no audio or API credentials. Stop the system broadcast from Control Center as well as ending captions. Other apps can contribute private audio during a broadcast.

SenseVoice runs on the device. By default Apple Translation processes text locally and may download language packs or report usage metrics. Target language, reading time, fallback and bilingual preferences are saved by OpenTrans. No audio or transcript files are written. The opt-in server modes send recognized phrases and language codes to the confirmed HTTPS endpoint, with a model name and credentials if configured. The server may store text and charge fees. Keys stay in memory. Redirects are refused. There is no automatic external fallback.

## Android

**Capture is session-based.** Android asks for permission to share the screen. Playback mode uses Android playback capture with recording permission and does not open the microphone. It may receive media, games or other playback from multiple apps. It does not create a video reader. Screen text mode captures frames and reads the lower 45% locally. Prefer sharing a single app. Stop before opening private content.

**On device is the default.** Speech recognition and OCR run on Android. On-device translation uses the optional bundled Japanese-to-Korean model when available, then ML Kit. ML Kit may contact Google for model downloads, configuration and SDK metrics. See [ML Kit data disclosure](https://developers.google.com/ml-kit/android-data-disclosure).

**Server mode is opt-in for each capture.** Confirm the full address before starting. Each finalized speech segment, or text recognized from the screen, may be sent with language codes, model settings and your optional API key. This can include notifications, private chats, identifiers or speech from other apps. No raw audio or screenshots are uploaded by the translation client. A server may retain requests or charge for them. Check its policy. No automatic switch to another server occurs. Requests already delivered cannot be withdrawn.

**Local model list.** Tapping List local models sends a GET to the selected loopback port without a key or dialogue. A forwarded port may reach your computer.

**Connection test.** The test button sends the fixed word “Hello” with the selected provider credentials, model and language settings. It never uses real screen or playback content. If you enable fallback, a server error switches the current session to local translation. Local failures never opt you into server translation.

**Local storage.** The app keeps your language, engine, endpoint and model settings. Never put credentials in a path or model name. API keys are held in memory for the session and omitted from saved form state and preferences. Speech buffers, the visible subtitle, pending speech text, up to two queued translations and OCR frames are transient. The application does not save a transcript history to disk. Developer tests may print translations of bundled test fixtures. Do not attach real recordings, keys, full logs or private endpoints to public issues.

**Transport.** Remote services need HTTPS. HTTP is limited to the exact loopback address 127.0.0.1 with no key. Confirm which process owns the port. USB forwarding can route that traffic to a computer. A loopback service can itself relay text elsewhere. Redirects are disabled. Stop capture with the app, Android sharing controls or by long-pressing the visible overlay.
