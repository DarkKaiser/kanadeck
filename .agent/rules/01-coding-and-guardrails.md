---
trigger: always_on
---

# 공통 코딩 규칙 및 작업 가드레일

## 커뮤니케이션 및 코드 변경 범위
- 모든 설명, 코드 리뷰, 커밋 메시지, 주요 코드 주석은 **한국어**로 작성합니다. (식별자·파일 경로·명령어·API 명칭은 원문 유지)
- 기존 MVVM + Unidirectional Data Flow(`StateFlow`) 구조와 패키지 계층을 유지하고, 요청 범위를 벗어나는 대규모 리팩토링은 임의로 진행하지 않습니다.

## 사전 승인 필수 항목
- **외부 의존성 추가·메이저 업그레이드**: `gradle/libs.versions.toml` 또는 `app/build.gradle.kts`에 새 라이브러리를 추가하기 전 반드시 승인을 받습니다.
- **Room DB 스키마 변경**: `KanaProgressEntity` 컬럼 추가·변경이나 `KanaDeckDatabase` 버전 상승·마이그레이션 변경 전 반드시 승인을 받습니다.
- **앱 권한·네트워크 정책 변경**: 본 앱은 **광고 없는 100% 오프라인 앱**입니다. `INTERNET` 권한이나 광고·분석 SDK를 임의로 추가하지 않습니다.

## 보안 및 민감 파일 보호
- `local.properties`, 서명 키스토어(`*.jks`, `*.keystore`), 비밀번호·토큰 등 민감 파일의 실제 값은 절대 출력·하드코딩하지 않으며, **메인 저장소(`kanadeck`)에 커밋하지 않습니다.** (릴리스 서명 키스토어와 `local.secrets.properties`는 Private 서브모듈 `secrets/`에서만 관리)
- 문서나 규칙 파일에 개인 PC 절대 경로를 적지 않고 프로젝트 상대 경로만 사용합니다.

## 자동 생성 파일 편집 금지
- `build/`, `app/build/`, `.gradle/` 및 KSP·Hilt·Room이 생성하는 코드는 수동 편집하지 않습니다. 반드시 원본 Kotlin/XML 파일을 수정한 뒤 Gradle로 재생성합니다.

## Git 및 검증 규칙
- 기본 작업은 `develop` 브랜치에서 진행하며, `main` 브랜치에 직접 작업 커밋을 쌓지 않습니다.
- `main` 병합 및 원격 푸시 전에는 `.\gradlew.bat testDebugUnitTest assembleDebug lintDebug --no-daemon`으로 컴파일 경고·테스트·린트를 검증합니다.
- 코드 수정 후 도메인 로직(`domain/`, `data/catalog/`)을 건드렸다면 관련 단위 테스트를 함께 추가·갱신합니다.
- Windows 환경에서 `.\gradlew.bat` 명령과 `git add`·`git commit` 등 `.git/index.lock`을 사용하는 Git 쓰기 명령은 터미널 샌드박스에서 멈추거나 권한 오류가 발생하므로, 첫 시도부터 `BypassSandbox: true`로 실행합니다.
