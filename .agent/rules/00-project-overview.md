---
trigger: always_on
---

# KanaDeck 프로젝트 개요

## 목적
히라가나(ひらがな)·가타카나(カタカナ) 총 104자를 3D 플립 플래시카드, 4지선다 퀴즈, 50음도 표로 암기하는 100% 오프라인 네이티브 Android 앱입니다.

- **프로젝트명 / 패키지**: `KanaDeck` / `com.darkkaiser.kanadeck`
- **앱 표시명**: 한국어 `일본어 글자 암기` / 영어 `KanaDeck`
- **SDK**: `minSdk = 26` (Android 8.0+), `compileSdk = 36`, `targetSdk = 36`

## 기술 스택 (`gradle/libs.versions.toml` 기준)
- **Build / Language**: Gradle `9.6.0`, AGP `9.5.3` (내장 Kotlin 지원), Kotlin Compose Plugin `2.2.10`, KSP `2.3.6`
- **UI**: Jetpack Compose BOM `2025.02.00`, Material 3, Navigation Compose `2.8.7`
- **DI / Persistence**: Hilt `2.60.1`, Room `2.8.5`, Jetpack Preferences DataStore `1.1.2`
- **Audio / Test**: Android `TextToSpeech` (`ja-JP`), JUnit `4.13.2`, Coroutines Test `1.9.0`

## 핵심 디렉토리 구조
- `app/src/main/java/com/darkkaiser/kanadeck/`
  - `data/model/`: 도메인 모델(`KanaCharacter`, `StudyFilter`, `UserPreferences`, `QuizType` 등)
  - `data/catalog/`: 104자 불변 마스터 데이터(`KanaCatalog`)
  - `data/local/db/`: Room DB(`KanaDeckDatabase`, `KanaProgressDao`, `KanaProgressEntity`)
  - `data/local/prefs/`: DataStore 설정 저장소(`UserPreferencesRepository`)
  - `data/repository/`: 카탈로그·Room 통합 저장소(`KanaRepository`)
  - `domain/`: 순수 Kotlin 비즈니스 로직(`FlashcardDeckGenerator`, `QuizGenerator`)
  - `audio/` · `util/` · `di/`: `JapaneseTtsManager`, `HapticFeedbackHelper`, `AppModule`
  - `ui/`: `theme/`, `common/`, `navigation/`, `flashcard/`, `quiz/`, `chart/`, `settings/`
- `app/src/main/res/`: 영어 기본(`values/strings.xml`), 한국어(`values-ko/strings.xml`), Adaptive Icon(`mipmap-anydpi/`, `drawable/ic_launcher_*.xml`)
- `app/src/test/java/com/darkkaiser/kanadeck/`: 카탈로그·덱·퀴즈 단위 테스트
- `docs/`: 개인정보처리방침(`privacy-policy.html`) 및 Google Play 스토어 에셋(`store/` 아이콘·그래픽·스크린샷)
- `.github/workflows/pages.yml`: `main` 브랜치 `docs/` 변경 시 GitHub Pages 자동 배포 (`submodules: false`)
- `secrets/`: Private Git 서브모듈 (`DarkKaiser/kanadeck-secrets`, 안드로이드 릴리스 서명 키스토어 및 `android/local.secrets.properties` 관리)
- `local.properties`: 로컬 Android SDK 경로 정의 (`.gitignore` 제외 대상, 커밋 금지)

## 빌드·테스트·린트 명령어
Gradle 9.6.0 실행 시 JDK 17+ (Android Studio 내장 JBR 등) 환경이 필요합니다.
- **버전 코드·APK/AAB 파일명 및 조건부 릴리스 서명**: `versionCode`는 `git rev-list --count HEAD`(최소 `1`)로 자동 산출되며, `base.archivesName` 설정으로 `kanadeck-v<versionName>-b<versionCode>-<debug|release>.apk/.aab` 단일 파일이 생성됩니다(서명 미설정 Release APK는 `-release-unsigned.apk`). `local.properties` → `secrets/android/local.secrets.properties` → 환경변수 순으로 `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`가 모두 설정되고 `RELEASE_STORE_FILE`(절대 경로 → `secrets/android/` 상대 경로 → 프로젝트 루트 상대 경로 순 탐색, 기본 예: `secrets/android/release.jks`)이 존재할 때만 자동 서명됩니다.

```powershell
# 단위 테스트
.\gradlew.bat testDebugUnitTest --no-daemon

# Debug / Release APK 및 Google Play용 AAB 빌드
.\gradlew.bat assembleDebug --no-daemon
.\gradlew.bat assembleRelease --no-daemon
.\gradlew.bat bundleRelease --no-daemon

# Android Lint 검사
.\gradlew.bat lintDebug --no-daemon
```

## Git 브랜치 워크플로우
- **기본 작업 브랜치**: `develop` (모든 신규 개발·수정·커밋은 `develop`에서 수행)
- **릴리스/배포 브랜치**: `main` (`develop`에서 검증 완료 후 `main`으로 병합하여 푸시)
