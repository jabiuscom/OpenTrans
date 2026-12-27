# OpenTrans

**[⬇ 안드로이드 APK 다운로드](https://github.com/jabiuscom/OpenTrans/releases/latest/download/OpenTrans.apk)** · Android 11+ · [릴리스 및 SHA-256](https://github.com/jabiuscom/OpenTrans/releases/latest)

[iPhone 실험판 설치 및 사용법](ios/README.md) · iOS 18 이상 · iPhone 13 Pro Max 파일 재생 확인

[English](README.md) · [개인정보 처리](PRIVACY.md) · [외부 구성 요소](THIRD_PARTY.md)

자막이 없는 영상을 볼 때 휴대폰에서 재생되는 말을 인식해 영상 위에 번역 자막을 띄우는 Android 앱입니다. 원어는 영어·일본어·중국어·한국어 중 자동으로 감지합니다. 자막은 14개 언어 중 선택할 수 있습니다.

<p>
  <img src="docs/home-ko.png" alt="자막 설정" width="215">
  <img src="docs/route-ko.png" alt="OpenTrans" width="215">
  <img src="docs/style-ko.png" alt="자막 꾸미기" width="215">
</p>

## 사용하기

1. 위의 APK를 Android 기기에서 열어 설치하고 다른 앱 위에 표시를 허용합니다. 기존 개발용 빌드와 서명이 다르면 설치가 충돌할 수 있습니다. 개발용 앱을 삭제하면 기존 설정이 사라집니다.
2. **자막 언어**에서 읽고 싶은 언어를 선택합니다. 기본값인 **이 기기**에는 API 키가 필요 없습니다.
3. 화면 중앙의 **자막 시작**을 누릅니다. 녹음과 화면 공유를 허용한 뒤 영상을 재생합니다. 마이크 대신 앱에서 재생되는 소리를 사용합니다.
4. 자막을 위아래로 끌어 위치를 옮깁니다. 자막을 길게 누르거나 앱에서 **번역 종료**를 누릅니다.

오른쪽 위 **설정 → 자막 스타일**을 누르면 예시 문장을 보면서 글자 크기, 색상, 배경 불투명도를 바꿀 수 있습니다. 설정은 기기에 저장되고 실행 중인 자막에도 반영됩니다.

화면에 이미 있는 글자를 읽으려면 **설정 → 입력 → 화면 글자**를 선택하고 **자막 시작**을 누릅니다. 화면 아래쪽 45%가 인식 대상입니다.

음성은 약 1.2초 분량부터 인식을 시도합니다. 실제로 표시되기까지는 인식과 번역 시간이 더 필요합니다. 대사가 이어지면 번역이 수정되며, 처리 속도가 느리면 중간 자막이 건너뛰어질 수 있습니다. 녹음이나 캡처를 차단한 영상은 지원하지 않습니다.

## 기기에 맞춰 사용하기

- **절전 모드**에서는 말이 끊기거나 최대 3.6초마다 인식합니다. 음성 인식 스레드를 3개에서 2개로 줄이고 무거운 일본어 모델을 건너뜁니다. Android 저메모리 기기, 가용 CPU 코어 3개 이하 또는 시스템 메모리 4GiB 미만일 때 기본으로 켜집니다. 직접 변경할 수 있습니다.
- **원문 함께 표시**를 켜면 번역문 위에 인식된 대사를 표시합니다.
- **서버 오류 시 기기로 전환**을 켜면 첫 요청 실패부터 이번 세션의 나머지 자막을 기기에서 번역합니다. 기본은 꺼짐입니다. 필요한 모델이 없으면 다운로드가 필요합니다.
- **경량 빌드**는 `./gradlew -Pcompact assembleDebug`로 만들 수 있습니다. 일본어 전용 모델을 이미 준비했어도 APK에서 제외하며 음성 인식 모델은 유지합니다.

## 번역 방식

**API 키로 연결하기** — **외부 API → 서버 종류**에서 OpenAI (GPT), Claude, Gemini 중 하나를 선택하세요. 주소는 앱이 고정하고 모델은 자동으로 채웁니다. 본인의 API 키를 입력하고 **‘Hello’로 연결 확인**을 누른 뒤 저장하세요. 다음 세션에는 키를 다시 입력합니다. API 사용료가 발생할 수 있습니다. ChatGPT 구독료와 OpenAI API 사용료는 별도입니다.

| 서비스 | 기본 모델 | 키 발급 |
| --- | --- | --- |
| OpenAI | `gpt-4.1-mini` | [OpenAI Platform](https://platform.openai.com/api-keys) |
| Claude | `claude-haiku-4-5` | [Claude Console](https://platform.claude.com/settings/keys) |
| Gemini | `gemini-3.1-flash-lite` | [Google AI Studio](https://aistudio.google.com/apikey) |

번역 위치를 먼저 고릅니다. **로컬 서버**는 휴대폰 내 별도 서버 또는 USB로 연결한 PC의 127.0.0.1 포트에 연결합니다. **외부 API**는 신뢰하는 HTTPS 주소를 사용하며 같은 네트워크의 개인 서버도 여기에 해당합니다. 서버 종류를 고르고 전체 주소를 입력하세요. **‘Hello’로 연결 확인**은 짧은 예문을 서버로 보내 응답과 소요 시간을 표시합니다. 유료 서비스에는 요금이 발생할 수 있습니다.

| 방식 | 사용 방법 |
| --- | --- |
| 이 기기 | ML Kit 사용. 처음 쓰는 언어는 모델 다운로드에 인터넷이 필요합니다. 일본어 → 한국어 전용 모델은 빌드 시 선택할 수 있습니다. |
| OpenAI 호환 API | llama.cpp, LM Studio 또는 호환 서비스의 전체 채팅 주소와 모델 ID를 입력합니다. |
| Ollama | 실행 중인 서버의 `/api/chat` 주소와 설치된 모델 이름을 입력합니다. |
| LibreTranslate | 서버의 `/translate` 주소를 넣습니다. 모델 이름은 필요 없습니다. |

PC에 Ollama가 있다면 USB 디버깅을 허용하고 PC에서 `adb reverse tcp:11434 tcp:11434`를 실행합니다. 앱에서 **로컬 서버 → Ollama**를 고르고 `http://127.0.0.1:11434/api/chat`과 `ollama list`에 나온 모델 이름을 입력하세요. 끝난 뒤 `adb reverse --remove tcp:11434`로 연결을 해제합니다. 연결 중 다른 앱에서도 해당 포트에 접근할 수 있습니다.

휴대폰 안에서 별도 앱으로 로컬 LLM 서버를 실행할 수도 있습니다. 일반 LLM 가중치는 포함하지 않습니다. 무선 연결과 API 키 사용에는 HTTPS가 필요합니다. **서버를 선택하면 화면이나 음성을 인식한 글자가 해당 서버에 반복 전송됩니다.** 대사 일부가 기록되거나 비용이 생길 수 있습니다. API 키는 세션 동안만 사용합니다.

## 빌드

Android 11 이상, arm64-v8a 또는 x86_64 환경을 지원합니다. Linux 또는 WSL에 JDK 21, Android SDK 37, Build Tools 36.0.0, Python 3.12와 [빌드 도구](README.md#build)를 설치하고 ANDROID_HOME을 설정합니다.

```sh
git clone https://github.com/jabiuscom/OpenTrans.git
cd OpenTrans
./prepare-model.sh
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

음성 모델 준비에 약 1GB를 내려받습니다. 일본어 → 한국어 전용 번역을 원한다면 빌드 전에 `./prepare-japanese.sh`도 실행하세요. 약 1.1GB를 추가로 내려받아 변환합니다. 모델을 포함하지 않아도 ML Kit로 번역됩니다.

직접 작성한 코드에는 MIT 라이선스가 적용됩니다. 모델, 샘플 음성, 라이브러리는 별도 조건을 따릅니다. GitHub Releases의 서명된 APK는 SenseVoiceSmall 음성 인식 모델을 포함한 경량 빌드입니다.
