# OpenTrans for iPhone

[English](README.md)

**원문 함께 표시**는 처음 설치할 때 켜져 있습니다. 기존에 저장한 설정은 유지됩니다. 음성을 인식하면 원문이 먼저 보이고, 번역이 끝나면 그 아래에 번역문이 나옵니다.

읽는 시간은 번역문이 화면에 나타난 순간부터 셉니다. 다음 대사가 바로 이어져도 길이에 따라 최소 2.5~7초간 유지하고, 다음 대사가 없으면 6~10초 뒤에 사라집니다. 대사가 빠르게 이어지면 대기 중인 번역은 최근 두 개만 남겨 일부 문장이 건너뛰어질 수 있습니다.

iOS 18 이상을 대상으로 하는 실험용 SwiftUI 앱입니다. 앱 화면은 한국어와 영어를 지원합니다. iPhone 13 Pro Max에서 설치, 파일 재생 중 영어 음성 인식, 테스트용 개인 서버를 통한 일본어 → 한국어 자막, 샘플 음성을 이용한 PiP 표시를 확인했습니다. 실제 다른 앱의 소리를 받아 자막을 유지하는 동작은 검증이 필요합니다. App Store나 TestFlight 배포본은 없습니다.

[유튜브 쇼츠로 앱 소개 보기](https://www.youtube.com/shorts/8GYHf6QBEtk) · [무료 사용 가이드](../README.ko.md#무료로-사용하기) · [Android 버전과 사용 예시](../README.ko.md)

### iPhone 13 Pro Max 실기기

<p align="center">
  <img src="../docs/ios/iphone-home.png" width="30%" alt="자막 언어와 번역 방식 선택">
  <img src="../docs/ios/iphone-en.png" width="30%" alt="영어 음성 인식 중간 결과">
  <img src="../docs/ios/iphone-ja-ko.png" width="30%" alt="일본어 원문과 개인 서버에서 번역한 한국어 자막">
</p>

앱 안에서 파형과 음성으로 만든 파일을 재생했습니다. 오른쪽의 한국어 자막은 개인 서버에서 번역했습니다.

<details>
<summary>시뮬레이터에서 본 API 설정과 테스트 화면</summary>

<p>
  <img src="../docs/ios/sim-home.png" width="190" alt="자막 시작">
  <img src="../docs/ios/sim-providers.png" width="190" alt="Claude API 설정">
  <img src="../docs/ios/sim-original.png" width="190" alt="영어 음성 인식">
  <img src="../docs/ios/sim-jp-2.png" width="190" alt="일본어 원문과 한국어 자막">
</p>

파일 재생 테스트에 사용한 영상은 공개 음성 샘플과 파형으로 만들었습니다. 일본어 자막은 기기 내 음성 인식과 별도의 로컬 번역 서버를 연결한 결과입니다. 시뮬레이터에서 Apple 번역 언어 팩이 없어 원문으로 전환되는 동작도 확인했습니다.

</details>

## 영상 보기

- **동영상 파일 열기**에서 파일 앱에 보관한 보호되지 않은 영상을 선택합니다. 앱에서 재생하면서 첫 오디오 트랙을 읽고 자막을 표시합니다. 처음에는 이 방법으로 Apple 번역에 필요한 언어 팩을 준비하세요. 자막은 앱의 일반 재생 화면에서 확인하세요.
- **자막 시작**을 누르고 화면 방송 버튼에서 OpenTrans를 선택합니다. 방송 카운트다운이 끝나면 **작은 자막 창 열기**를 누르고 영상 앱으로 이동합니다. 방송을 끝낼 때는 제어 센터에서 화면 방송을 중단하고 OpenTrans에서 자막도 종료하세요.
- iOS의 작은 창은 시스템이 관리하는 화면 속 화면(PiP)입니다. [ReplayKit](https://developer.apple.com/documentation/replaykit)은 AVPlayer 콘텐츠와 호환되지 않습니다. YouTube 등 앱별 캡처 차단, 보호된 콘텐츠, 다른 PiP와의 충돌, 백그라운드 실행 제한에 따라 소리가 없거나 창이 닫힐 수 있습니다. 이때는 재생 권한이 있는 로컬 파일을 사용하세요.
- 음성 인식은 SenseVoice를 기기에서 실행합니다. 영어, 일본어, 중국어, 한국어를 자동으로 구분합니다. 주변 음량을 기준으로 말이 잠시 끊기는 지점을 찾아 번역합니다. 쉼 없이 말할 때는 약 4초까지 듣고, 끝부분에서 짧은 쉼을 찾으면 그 뒤의 발화를 다음 구간에 남깁니다. 긴 발화에서는 첫 번역이 더 늦게 나타날 수 있습니다. 기기와 모델에 따라 지연이 추가됩니다. 처리 중 대사가 밀리면 가장 최근 구간을 우선합니다.

## 번역 방식

**설정 → 자막 추가 유지 시간**에서 0~5초를 더할 수 있습니다. 번역을 기다리는 동안에도 다음 대사를 인식하고 대기 중인 최신 대사를 보관합니다. 대화형 모델에는 직전 두 구간까지 함께 보냅니다. **서버 오류 시 Apple 번역으로 전환**은 기본으로 켜져 있습니다. 언어 팩을 미리 준비하면 서버 실패 시 해당 구간부터 이번 세션이 끝날 때까지 기기에서 번역합니다.

기본값은 [Apple 번역](https://developer.apple.com/documentation/translation/translationsession)입니다. 지원 언어 쌍과 다운로드 여부는 기기에서 확인하세요. 설치 전에는 인터넷과 사용자 승인이 필요할 수 있습니다. 번역 실패 시 원문을 표시합니다.

**설정 → 번역 방식**에서 OpenAI (GPT), Claude, Gemini를 선택하면 공식 API 주소와 모델이 자동으로 지정됩니다. [서비스별 키 발급과 기본 모델](../README.ko.md#번역-방식)을 참고하세요. 키를 입력하면 **‘Hello’로 연결 확인**으로 예문을 번역해 볼 수 있습니다. 테스트에도 API 요금이 발생할 수 있습니다. 완료를 누르고 시작할 때 전송 주소를 확인하세요. 새 세션마다 키를 다시 입력합니다. 채팅 서비스 구독과 별도 요금이 발생할 수 있습니다.

개인 PC나 별도 서버를 쓰려면 **설정 → 번역 방식**에서 Ollama, OpenAI 호환, LibreTranslate를 선택합니다. 기기가 신뢰하는 인증서가 있는 HTTPS 주소 전체를 입력하세요. 예를 들어 개인망의 Ollama를 인증된 HTTPS 프록시 뒤에 두고 `https://your-host.example/api/chat`과 모델 이름을 입력합니다. OpenAI 호환 주소는 일반적으로 `/v1/chat/completions`, LibreTranslate는 `/translate`로 끝납니다. 휴대폰의 localhost는 PC를 가리키지 않습니다.

서버 모드에서는 매번 시작 전에 목적지를 확인합니다. 인식한 대사와 언어 코드, 필요한 경우 모델명과 키를 전송합니다. 설정을 닫아도 입력값은 앱 메모리에 남으며 키는 세션 시작 후 입력란에서 지웁니다. 종료하면 세션의 키를 해제합니다. [개인정보 처리](../PRIVACY.md)를 확인하세요.

## iPhone에 설치하기

Mac, iOS 18 SDK 이상이 있는 Xcode 16 이상, XcodeGen, 키체인 공유가 가능한 Apple 개발 팀이 필요합니다. 저장소 루트에서 실행하세요.

```sh
brew install xcodegen
cd ios
./prepare.sh
xcodegen generate
open OpenTrans.xcodeproj
```

1. Xcode 프로젝트의 Build Settings에서 사용자 정의 설정 `OT_ID`를 자신의 고유한 번들 ID로 변경합니다. 재생성할 때 유지하려면 먼저 `project.yml`의 `OT_ID`를 변경하세요.
2. OpenTrans와 Broadcast 타깃의 Signing & Capabilities에서 같은 개발 팀을 선택합니다. 두 타깃에 동일한 키체인 접근 그룹 `$(AppIdentifierPrefix)$(OT_ID).audio`가 설정되어 있는지 확인하세요. 프로젝트에 포함된 권한 파일을 사용하면 자동으로 지정됩니다. 확장 번들 ID는 `<OT_ID>.Broadcast`입니다.
3. iPhone을 연결하고 OpenTrans 스킴으로 실행합니다. 모델과 라이브러리는 [별도 라이선스](../THIRD_PARTY.md)를 따릅니다. 준비 스크립트는 약 1GB의 모델 아카이브와 iOS 런타임을 내려받고 SHA-256을 검증합니다.

## 검증

GitHub의 [iOS 워크플로](https://github.com/jabiuscom/OpenTrans/actions/workflows/ios.yml)는 모델을 생략하고 서명 없이 기기용 앱과 방송 확장을 빌드합니다. 설치용 빌드에는 반드시 전체 준비 스크립트를 실행하세요.

Linux x86_64와 Swift 6에서는 저장소 루트에서 `ios/Tests/linux.sh`로 음성 분할과 서버 설정을 검사할 수 있습니다. `./prepare-model.sh`로 테스트 음성과 모델을 준비한 다음 `ios/Tests/linux.sh --speech`를 실행하면 네 언어를 실제로 인식합니다. 이 검사는 iOS 미디어 프레임워크와 Apple 번역을 실행하지 않습니다.
