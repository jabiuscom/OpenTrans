# OpenTrans

**[안드로이드 APK 다운로드](https://github.com/jabiuscom/OpenTrans/releases/latest/download/OpenTrans.apk)** · [무료 사용 가이드](#무료로-사용하기) · [유튜브 쇼츠로 보기](https://www.youtube.com/shorts/8GYHf6QBEtk) · [iPhone 설치 안내](ios/README.ko.md) · [English](README.md)

[![OpenTrans 시작 화면과 일본어 여행 영상에 한국어 자막이 뜨는 예시. 누르면 유튜브 쇼츠가 열립니다.](docs/cover-ko.png)](https://www.youtube.com/shorts/8GYHf6QBEtk)

**유튜브에 자막이 없어도 영상 속 말을 한국어로 읽을 수 있습니다.** OpenTrans는 휴대폰에서 재생되는 소리를 듣고 언어를 자동으로 감지해 영상 위에 번역 자막을 띄웁니다. 소리 캡처가 허용된 영상이라면 Android에서 유튜브나 다른 재생 앱을 열어 둔 채 자막을 볼 수 있습니다.

읽고 싶은 언어만 고르면 됩니다. 음성 인식은 휴대폰에서 처리합니다. 기본 번역은 API 키 없이 무료로 쓸 수 있고, 내 PC의 번역 모델이나 외부 API도 연결할 수 있습니다.

## 어떤 자막이 나오나요?

**원문 함께 표시**는 처음 설치할 때 켜져 있습니다. 기존에 저장한 설정은 유지됩니다. 음성을 인식하면 원문이 먼저 보이고, 번역이 끝나면 그 아래에 번역문이 나옵니다.

기본 읽기 시간은 번역문이 화면에 나타난 순간부터 셉니다. 다음 대사가 바로 이어져도 길이에 따라 최소 2.5~7초간 유지하고, 다음 대사가 없으면 6~10초 뒤에 사라집니다. 대사가 빠르게 이어지면 대기 중인 번역은 최근 두 개만 남겨 일부 문장이 건너뛰어질 수 있습니다.

**더 오래 읽으려면** Android는 **설정 → 자막 스타일 → 자막 추가 유지 시간**, iPhone은 **설정 → 자막 추가 유지 시간**에서 0~5초를 더하세요. 길게 설정할수록 빠른 대화에서 더 많은 문장을 건너뛸 수 있습니다. Android에서 › 표시가 붙은 민트색 줄은 현재 번역을 읽는 동안 보이는 다음 대사입니다.

위 기차 장면과 아래 세 문장은 사용 모습을 설명하기 위한 예시입니다. 실제 표현은 음질과 번역 모델에 따라 달라집니다.

| 영상 | 들리는 말 | 화면에 나올 수 있는 한국어 자막 |
| --- | --- | --- |
| 일본어 여행 영상 | これが終電です。 | 이게 막차예요. |
| 영어 사용법 영상 | You can preview it before saving. | 저장하기 전에 미리 볼 수 있어요. |
| 중국어 요리 영상 | 先关火，再加葱花。 | 불을 끄고 다진 파를 넣으세요. |

### 실제 휴대폰에서 확인한 결과

<p align="center">
  <img src="docs/ios/iphone-home.png" width="30%" alt="iPhone 13 Pro Max에서 한국어 자막을 선택한 시작 화면">
  <img src="docs/ios/iphone-en.png" width="30%" alt="테스트 영상의 영어 음성을 인식하는 중간 자막">
  <img src="docs/ios/iphone-ja-ko.png" width="30%" alt="일본어 원문과 개인 서버의 한국어 번역 자막">
</p>

**iPhone 13 Pro Max 실기기**에서 찍은 시작 화면, 영어 인식 중간 화면, 일본어 → 한국어 번역 화면입니다. 음성과 파형만 담은 테스트 영상을 재생했습니다. 마지막 화면은 개인 서버로 번역한 결과입니다. 일본어 원문 「パンを 買う。」 아래에 “빵을 살거야.”가 표시됐습니다. 대사가 중간에 잘리면 문맥이나 숫자가 잘못 번역될 수 있습니다.

## Android에서 바로 시작하기

[OpenTrans APK](https://github.com/jabiuscom/OpenTrans/releases/latest/download/OpenTrans.apk) · Android 11 이상 · arm64-v8a 및 x86_64 · [릴리스와 SHA-256](https://github.com/jabiuscom/OpenTrans/releases/latest)

1. APK를 설치하고 **다른 앱 위에 표시**를 허용합니다.
2. **자막 언어**에서 한국어를 고릅니다. 기본값인 **번역 방식 → 이 기기**로 시작하세요. 처음 쓰는 언어는 번역 모델 다운로드가 필요할 수 있습니다.
3. **자막 시작**을 누르고 녹음과 화면 공유를 허용한 뒤 영상을 재생합니다. 마이크는 켜지지 않고 앱의 재생 소리만 사용합니다.
4. 자막을 위아래로 끌어 위치를 옮깁니다. 자막을 길게 누르거나 앱에서 **번역 종료**를 누르면 멈춥니다.

<p align="center">
  <img src="docs/home-ko.png" width="30%" alt="갤럭시 Z 플립7 자막 시작 화면">
  <img src="docs/route-ko.png" width="30%" alt="이 기기, 로컬 서버, 외부 API 선택 화면">
  <img src="docs/style-ko.png" width="30%" alt="글자 크기, 배경 불투명도, 자막 색상 미리보기">
</p>

**갤럭시 Z 플립7**에서 확인한 시작 화면, 번역 방식 선택, 자막 미리보기입니다. **설정 → 자막 스타일**에서 글자 크기와 색상, 배경 불투명도를 바꿀 수 있습니다. 이미 영상에 적힌 글씨를 번역하려면 **설정 → 입력 → 화면 글자**를 선택하세요. 화면 아래쪽 45%를 읽습니다.

**지원 범위**

- Android에서 영어·일본어·중국어·한국어 음성을 자동으로 구분합니다. 자막 언어는 한국어, 영어, 일본어, 중국어, 스페인어, 프랑스어, 독일어, 이탈리아어, 포르투갈어, 러시아어, 힌디어, 인도네시아어, 태국어, 베트남어 중에서 고를 수 있습니다. 번역 방식에 따라 지원하는 언어 조합이 다릅니다.
- Android 일반 모드는 약 1.2초부터 원문 인식을 시도합니다. 말이 잠시 끊기거나 최대 3.6초가 지나면 해당 구간을 번역합니다. 미리보기는 번역 서버로 보내지 않습니다. 번역 중에도 다음 대사를 인식하며 기기나 서버가 느리면 오래된 구간은 건너뛸 수 있습니다. 녹음이나 캡처가 차단된 영상에는 자막이 나오지 않을 수 있습니다.
- **[iPhone 실험판](ios/README.ko.md)**은 iOS 18 이상에서 Xcode로 설치합니다. 기기에 저장된 동영상 재생은 실기기에서 확인했습니다. 다른 앱의 소리를 받아 작은 자막 창을 유지하는 기능은 아직 검증 중입니다. APK는 Android 전용입니다.

<details>
<summary>기존 개발용 앱과 설치가 충돌할 때</summary>

기존 개발용 앱과 공개 APK의 서명이 다르면 업데이트 설치가 되지 않을 수 있습니다. 개발용 앱을 삭제하면 기존 설정도 사라집니다.

</details>

## 무료로 사용하기

**영상을 오래 본다면 기기 번역부터 시작하세요.** 별도 무료판을 설치하거나 API 키를 발급받을 필요가 없습니다. 아래 세 방법 중 하나만 선택하면 됩니다.

| 사용 환경 | 추천 설정 | 비용과 제한 |
| --- | --- | --- |
| 휴대폰만 사용 | Android **이 기기** · iPhone **Apple 번역** | 번역 API 요금과 요청 횟수 제한이 없습니다. 처음에 언어 팩을 내려받을 수 있습니다. |
| 휴대폰에서 다른 번역 모델을 시험 | **Gemini 무료 등급** | 키와 인터넷이 필요합니다. 무료 한도가 있고 대사가 Google로 전송됩니다. |
| 내 컴퓨터에서 LLM 실행 | [Ollama 연결하기](#내-컴퓨터에서-번역하기) | 로컬 모델을 쓰면 외부 API 요금이 없습니다. PC를 켜 둬야 하며 속도는 사양에 따라 달라집니다. |

### 휴대폰만으로 시작하기

1. Android에서 [APK](https://github.com/jabiuscom/OpenTrans/releases/latest/download/OpenTrans.apk)를 설치하고 다른 앱 위에 표시를 허용합니다. **자막 언어 → 한국어**, **번역 방식 → 이 기기**를 선택합니다.
2. Wi-Fi에 연결합니다. 미리 준비하려면 **설정 → 오프라인 언어 팩**에서 영상의 언어를 누르고 ✓ 표시를 확인합니다. **자막 시작**을 누릅니다. 녹음과 화면 공유를 허용한 뒤 영어 또는 일본어 영상을 재생합니다. 처음에 원문만 보이면 언어 모델 다운로드가 끝난 뒤 같은 구간을 다시 재생하세요.
3. **설정 → 원문 함께 표시**로 인식 결과를 확인합니다. 원문은 맞는데 일본어 번역이 어색하다면 아래 Gemini 또는 Ollama로 같은 구간을 비교하세요. 공개 APK의 [ML Kit](https://developers.google.com/ml-kit/language/translation)는 일본어를 한국어로 번역할 때 영어를 거칩니다.

**iPhone**은 [설치 안내](ios/README.ko.md)에 따라 앱을 빌드한 뒤 **설정 → 번역 방식 → Apple 번역**을 고릅니다. **동영상 파일 열기**로 먼저 언어 팩을 준비하세요. 다른 앱의 소리 캡처는 실험 기능입니다.

### Gemini 무료 한도로 시험하기

1. [Google AI Studio](https://aistudio.google.com/apikey)에서 **무료 등급인 프로젝트**를 확인하고 그 프로젝트의 키를 만듭니다. 무료로만 쓰려면 유료 결제를 활성화하지 마세요. 무료 등급이 보이지 않으면 기기 번역을 사용하세요.
2. Android는 **번역 방식 → 외부 API → 서버 종류 → Gemini**, iPhone은 **설정 → 번역 방식 → Gemini**를 선택합니다. 모델은 `gemini-3.1-flash-lite`로 두고 키를 입력한 뒤 **‘Hello’로 연결 확인**을 누릅니다. Android는 **이 설정 사용**, iPhone은 **완료**를 누르고 자막을 시작합니다.
3. 긴 영상은 짧은 대사마다 요청이 발생해 [프로젝트별 한도](https://aistudio.google.com/rate-limit)에 빨리 도달할 수 있습니다. Android의 **설정 → 서버 오류 시 기기로 전환**, iPhone의 **서버 오류 시 Apple 번역으로 전환**은 기본으로 켜져 있습니다. 첫 요청 실패 후 이번 세션은 기기 번역으로 이어집니다. 유료 계정의 요금 한도를 설정하는 기능은 아닙니다.

[Google 가격표](https://ai.google.dev/gemini-api/docs/pricing#gemini-3.1-flash-lite)에서 모델의 무료 입력·출력 조건을 확인하세요. 연결 시험도 요청에 포함됩니다. 음성 인식은 휴대폰에서 처리하지만 인식한 글자는 Google에 전송됩니다. [무료 서비스 약관](https://ai.google.dev/gemini-api/terms#unpaid-services)에 따라 내용이 제품 개선에 사용될 수 있으므로 개인적인 대화나 민감한 영상에는 기기 번역을 사용하세요.

## 번역 방식

| 원하는 사용 방식 | 선택 | 알아둘 점 |
| --- | --- | --- |
| 휴대폰만으로 무료 사용 | **이 기기** | 공개 APK는 SenseVoiceSmall로 음성을 인식하고 ML Kit로 번역합니다. iPhone은 Apple 번역을 씁니다. |
| 개인 PC에서 번역 | **로컬 서버** | Android에서는 USB로 PC의 Ollama 등에 연결할 수 있습니다. 무선 연결이나 iPhone에서는 신뢰하는 HTTPS 주소를 사용하세요. |
| 별도 서버 설치 없이 외부 모델 사용 | **외부 API** | OpenAI, Claude, Gemini 중 하나를 고릅니다. 인식한 대사가 전송되며 요금이 발생할 수 있습니다. |

**어떤 모델을 고르면 좋을까요?** 먼저 설정에서 **원문 함께 표시**를 켜세요. 원문부터 틀리면 번역 모델을 바꿔도 오류가 남습니다. 원문은 맞지만 번역이 어색하면 같은 대사를 개인 서버와 외부 API에서 비교해 보세요. **‘Hello’로 연결 확인**은 응답 시간과 연결 상태를 확인하는 기능입니다.

### API 키로 연결하기

**외부 API → 서버 종류**에서 OpenAI (GPT), Claude, Gemini 중 하나를 선택하세요. 주소는 앱이 고정하고 모델은 자동으로 채웁니다. 본인의 API 키를 입력하고 **‘Hello’로 연결 확인**을 누른 뒤 저장하세요. 다음 세션에는 키를 다시 입력합니다. API 사용료가 발생할 수 있습니다. ChatGPT 구독료와 OpenAI API 사용료는 별도입니다.

| 서비스 | 기본 모델 | 키 발급 |
| --- | --- | --- |
| OpenAI | `gpt-4.1-mini` | [OpenAI Platform](https://platform.openai.com/api-keys) |
| Claude | `claude-haiku-4-5` | [Claude Console](https://platform.claude.com/settings/keys) |
| Gemini | `gemini-3.1-flash-lite` | [Google AI Studio](https://aistudio.google.com/apikey) |

앱에 표시되는 기본 모델은 변경할 수 있습니다. 대사만 전송하는 방식이라 음성을 직접 스트리밍하는 API는 모델 이름만 바꿔서 연결할 수 없습니다. iPhone에서는 **설정 → 번역 방식**에서 서비스를 선택합니다.

### 내 컴퓨터에서 번역하기

**로컬 서버**는 휴대폰 내 별도 서버 또는 USB로 연결한 PC의 127.0.0.1 포트에 연결합니다. **외부 API**는 신뢰하는 HTTPS 주소를 사용하며 같은 네트워크의 개인 서버도 여기에 해당합니다. 서버 종류를 고르고 전체 주소를 입력하세요.

| 방식 | 사용 방법 |
| --- | --- |
| OpenAI 호환 API | llama.cpp, LM Studio 또는 호환 서비스의 전체 채팅 주소와 모델 ID를 입력합니다. |
| Ollama | 실행 중인 서버의 `/api/chat` 주소와 설치된 모델 이름을 입력합니다. |
| LibreTranslate | 서버의 `/translate` 주소를 넣습니다. 모델 이름은 필요 없습니다. |

**Android USB 연결 예시** — PC에 [Ollama](https://ollama.com/download)와 [Android Platform Tools](https://developer.android.com/tools/releases/platform-tools)를 설치합니다. Ollama를 실행하고 USB 디버깅을 켠 휴대폰을 연결한 뒤 신뢰하는 PC에서만 연결을 승인하세요. 아래는 [Qwen 2.5 3B](https://ollama.com/library/qwen2.5:3b)를 내려받아 연결하는 예시입니다.

```sh
ollama pull qwen2.5:3b
adb reverse tcp:11434 tcp:11434
```

**번역 방식 → 로컬 서버 → 서버 종류 → Ollama**에서 주소는 `http://127.0.0.1:11434/api/chat`, 모델은 `qwen2.5:3b`로 입력합니다. API 키는 필요 없습니다. **‘Hello’로 연결 확인 → 이 설정 사용**을 누르세요. 다른 모델은 `ollama list`에 나온 이름을 사용하세요. 끝난 뒤 `adb reverse --remove tcp:11434`로 연결을 해제합니다. 연결 중 다른 앱에서도 해당 포트에 접근할 수 있습니다.

개인 서버에 올릴 번역 전용 모델 후보로 [Hy-MT2 1.8B](https://huggingface.co/tencent/Hy-MT2-1.8B-GGUF)와 [TranslateGemma 4B](https://huggingface.co/google/translategemma-4b-it)가 있습니다. 두 모델 모두 APK에는 들어 있지 않습니다. 모델별 입력 형식에 맞게 서버를 구성한 뒤 위 표의 API 형식 중 하나로 연결하세요.

**PC 없이 휴대폰에서 LLM을 쓰려면** 별도의 추론 앱에서 모델을 실행하고 127.0.0.1에 서버를 엽니다. **로컬 서버**에서 Ollama 또는 OpenAI 호환 방식을 선택한 뒤 전체 채팅 주소를 입력하고 **기기 모델 목록 불러오기**를 누릅니다. 해당 포트의 `/api/tags` 또는 `/v1/models`만 조회합니다. 목록 조회를 지원하지 않으면 모델 이름을 직접 입력하세요. **‘Hello’로 연결 확인**으로 시험합니다. USB 연결은 필요 없습니다.

일반 LLM 가중치는 포함하지 않습니다. 무선 연결과 API 키 사용에는 HTTPS가 필요합니다. **서버를 선택하면 화면이나 음성을 인식한 글자가 해당 서버에 반복 전송됩니다.** 대화형 모델에는 문맥을 위해 직전 두 구간까지 함께 보냅니다. 대사 일부가 기록되거나 비용이 생길 수 있습니다. API 키는 세션 동안만 사용합니다.

## 기기에 맞춰 사용하기

- **오프라인 언어 팩**은 ML Kit 언어 쌍을 준비합니다. 일본어 전용 모델을 포함한 빌드는 한국어를 대상으로 고르면 직접 번역 스위치도 보입니다. 공개 APK에는 전용 모델이 들어 있지 않습니다.
- **절전 모드**에서는 말이 끊기거나 최대 3.6초마다 인식합니다. 음성 인식 스레드를 3개에서 2개로 줄이고 무거운 일본어 모델을 건너뜁니다. Android 저메모리 기기, 가용 CPU 코어 3개 이하 또는 시스템 메모리 4GiB 미만일 때 기본으로 켜집니다. 직접 변경할 수 있습니다.
- **원문 함께 표시**를 켜면 번역문 위에 인식된 대사를 표시합니다.
- **서버 오류 시 기기로 전환**을 켜면 첫 요청 실패부터 이번 세션의 나머지 자막을 기기에서 번역합니다. 저장된 선택이 없으면 기본으로 켜집니다. 필요한 모델이 없으면 다운로드가 필요합니다.
- **경량 빌드**는 `./gradlew -Pcompact assembleDebug`로 만들 수 있습니다. 일본어 전용 모델을 이미 준비했어도 APK에서 제외하며 음성 인식 모델은 유지합니다.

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

[개인정보 처리](PRIVACY.md) · [외부 구성 요소](THIRD_PARTY.md) · [기여 안내](CONTRIBUTING.md) · [MIT 라이선스](LICENSE)
