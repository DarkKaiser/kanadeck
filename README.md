# KanaDeck (일본어 글자 암기)

히라가나(ひらがな)와 가타카나(カタカナ) 총 104자(청음 46자 · 탁음/반탁음 25자 · 요음 33자)를 직관적으로 암기할 수 있는 네이티브 Android 앱입니다.

- **Package / Application ID**: `com.darkkaiser.kanadeck`
- **Min / Target SDK**: Android 8.0 (API 26) / Android 16 (API 36)
- **오프라인 전용**: 광고 및 네트워크 권한 없이 100% 로컬로 동작

## 주요 기능

- **암기 (3D 플립 플래시카드)**
  - 카드 탭으로 앞/뒤 3D 뒤집기(히라가나·가타카나 쌍, 한글 발음, 표준 헵번식 로마자, 동음 구분 힌트)
  - 좌우 스와이프 및 하단 이전/다음 버튼(표시 전환 가능), 상단 섞기 버튼, 중복 없는 Fisher-Yates 셔플 덱, 셔플 되돌리기(Undo)
  - 상단 빠른 토글(`발음 표시`/`자동 재생`) 및 상세 필터: 문자 종류(히라가나/가타카나), 글자 분류(청음/탁음·반탁음/요음), 행별 선택(`あ`~`わ`), 복습 모드(전체/즐겨찾기/취약 글자)
  - 원어민 일본어 TTS 발음 재생 및 햅틱 피드백
- **퀴즈 (4지선다)**
  - 3가지 유형: `글자 → 발음`, `발음 → 글자`, `듣기(TTS) → 글자`
  - 출제 범위(선택 범위/취약 글자/즐겨찾기) 및 문항 수(10/20/30/50/전체) 선택, 정답 시 자동 다음 문제, 보기 선택 시 발음 자동 재생
  - 동음(`お/を`, `じ/ぢ`, `ず/づ`) 오답 보기 충돌 방지
  - 오답 자동 기록(Room DB) 및 결과 화면에서 **"틀린 문제만 다시 풀기"**(글자·스크립트 단위), **"취약 글자 암기"**, 오답 항목 취약 표시 토글 지원
- **50음도 표**
  - 히라가나/가타카나/함께 보기 전환, 청음(5열)·탁음/반탁음(5열)·요음(3열) 정돈 그리드 및 섹션 빠른 이동 바
  - 발음·글자 검색, 상태 필터(전체/즐겨찾기/취약 글자) 및 필터된 글자로 바로 암기·퀴즈 이동
  - 셀 탭 시 즉시 발음 재생 및 상세 정보 시트(퀴즈 정답률/즐겨찾기·취약 표시 관리, 이전/다음 글자 이동), 길게 눌러 바로 듣기
- **설정 및 다국어·테마**
  - 라이트·다크(시스템 연동 및 수동 선택), 일본 전통 쪽빛(Indigo) & 웜 페이퍼 팔레트
  - 일본어 글꼴 선택(명조/고딕) 및 미리보기, 발음 상시 보이기, 진동, 자동 TTS, TTS 발음 속도(느리게/보통/빠르게)·음성 테스트
  - 퀴즈·취약 글자 기록 및 즐겨찾기 분리 초기화
  - 한국어(`일본어 글자 암기`) 및 영어(`KanaDeck`) 다국어 리소스 지원

## 기술 스택

- **Language & UI**: Kotlin, Jetpack Compose, Material 3, Navigation Compose
- **Architecture**: MVVM + Unidirectional Data Flow (`StateFlow`)
- **DI & Persistence**: Hilt, Room, Jetpack Preferences DataStore
- **Audio**: Android `TextToSpeech` (`ja-JP`)

## 빌드 및 테스트

- **사전 요구사항**: JDK 17+ (Gradle 9.6.0 실행용), Android SDK (API 36)
- **저장소 클론**:
  ```powershell
  # 일반 클론 (테스트 · Debug 빌드 · unsigned Release 빌드 가능)
  git clone https://github.com/DarkKaiser/kanadeck.git

  # Release 서명용 Private 서브모듈(secrets/) 포함 시 (GitHub SSH 키 및 접근 권한 필요)
  git clone --recursive git@github.com:DarkKaiser/kanadeck.git
  # 이미 클론한 경우 서브모듈 초기화
  git submodule update --init --recursive
  ```
- **초기 설정**: Android Studio로 프로젝트를 열거나 루트에 `local.properties` 파일(`sdk.dir=<Android SDK 경로>`) 또는 `ANDROID_HOME` 환경변수를 설정합니다.
- **Release 서명 설정 (선택)**: `secrets/android/local.secrets.properties`(Private 서브모듈 `kanadeck-secrets`) 또는 루트 `local.properties`, 환경변수에 `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`를 설정하면 `assembleRelease` 및 `bundleRelease` 시 자동 서명됩니다. (로드 우선순위: `local.properties` → `secrets/android/local.secrets.properties` → 환경변수)

```powershell
# 단위 테스트
.\gradlew.bat testDebugUnitTest

# Debug APK 빌드 (app/build/outputs/apk/debug/kanadeck-v<versionName>-b<versionCode>-debug.apk)
.\gradlew.bat assembleDebug

# Release APK / Google Play용 AAB 빌드 (서명 설정 시 자동 서명)
.\gradlew.bat assembleRelease
.\gradlew.bat bundleRelease

# Android Lint 검사
.\gradlew.bat lintDebug
```
