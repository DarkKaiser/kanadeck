---
trigger: glob
globs: app/src/**
---

# Android · Compose · 가나 도메인 실전 규칙

## AGP 9.x & Kotlin 2.2 컴파일 규칙
- AGP `9.5.3`의 내장 Kotlin 지원을 사용하므로 `app/build.gradle.kts`에 `org.jetbrains.kotlin.android` 플러그인을 중복 선언하지 않습니다.
- Kotlin 2.2 생성자 프로퍼티 어노테이션 경고(KT-73255)를 방지하기 위해 `@param:` 타깃을 명시합니다.
  - 예: `@param:ApplicationContext private val context: Context`, `@param:StringRes val labelRes: Int`
- URI 변환 등 Android KTX 확장(`"mailto:...".toUri()`)을 우선 사용합니다.

## 104자 가나 카탈로그 및 퀴즈 도메인 규칙
- `KanaCatalog.allCharacters`는 **총 104자(청음 46 + 탁음·반탁음 25 + 요음 33)**를 유지하며, `id`(1..104)는 Room `KanaProgressEntity.characterId`의 키이므로 기존 ID를 변경하거나 재정렬하지 않습니다.
- 로마자 표기는 **표준 헵번식**(`shi`, `chi`, `tsu`, `fu`, `ji`, `zu`, `sha`, `cha`, `ja` 등)으로 통일합니다.
- `QuizGenerator`에서 4지선다 오답 보기 생성 시 **동음 충돌(`お/を`, `じ/ぢ`, `ず/づ`)**이 발생하지 않도록 `romaji`와 `koreanReading`이 중복되는 후보는 반드시 제외합니다.
- `FlashcardDeckGenerator`의 복습 모드(`BOOKMARKED`, `WEAK`)는 음 분류·행 필터에 가려지지 않도록 문자 종류(`includeHiragana`/`includeKatakana`)만 적용하고, 재셔플 시 직전 마지막 카드가 첫 카드로 중복되지 않게 처리합니다.

## Compose 상태 관리 및 UI·리소스 패턴
- 모든 화면의 `StateFlow` 구독은 `collectAsStateWithLifecycle()`을 사용합니다.
- 플래시카드에서 즐겨찾기(`isBookmarked`)나 취약 상태만 변경될 때 현재 덱 순서와 인덱스가 초기화되지 않도록 `progressMap`과 덱 재빌드 조건을 분리 유지합니다.
- **다국어 일관성**: UI 문자열 추가·수정 시 영어 기본(`res/values/strings.xml`)과 한국어(`res/values-ko/strings.xml`)를 항상 함께 갱신하고, 발음 표시는 `isKoreanLocale()`에 따라 분기(`아 · a` vs `a`)합니다.
- **TTS 안전성**: `JapaneseTtsManager.status`가 `TtsStatus.READY`가 아닌 기기(일본어 음성 미설치 등)에서도 크래시 없이 안내 문구/비활성화로 처리하고, `AndroidManifest.xml`의 `TTS_SERVICE` `<queries>` 선언을 유지합니다.
- **아이콘·리소스**: `minSdk = 26`이므로 Adaptive Icon은 `res/mipmap-anydpi/` 단일 폴더에 두고 `<monochrome>` 레이어를 유지합니다. (`mipmap-anydpi-v26/` 중복 생성 금지)
