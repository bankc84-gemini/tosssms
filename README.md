# TossSMS 전달기 (`v0.3.1`)

갤럭시 S26(Android / One UI) 환경에서 **수신된 SMS · LMS · MMS · RCS(채팅+) 메시지를 사용자가 지정한 필터 조건 및 듀얼 SIM 규칙에 맞춰 특정 전화번호로 자동 전달**하고, **전체 전달 내역과 실패 내역을 분리해 관리·재전송**할 수 있는 Android 앱입니다.

---

## 1. 사용자 요구사항

1. **조건부 문자 자동 전달**: 수신 문자가 필터 조건에 일치할 때 지정한 번호(1개 이상)로 자동 전달
2. **듀얼 SIM 수신/발신 지정**: 예) `SIM 1`로 수신된 문자를 `SIM 2`로 발신하도록 규칙별 수신·발신 SIM 선택
3. **SMS · LMS · 기타 메시지 대응**: 단문(SMS), 장문(LMS), MMS 텍스트, RCS(채팅+) 지원
4. **알림 설정**: 잠금화면 감시 알림 비표시, 전달 완료 시 상단바 알림, 실패 시 즉시 푸시 알림
5. **전달 내역 및 실패 관리**: 전체·성공·실패 분리 조회, 검색, CSV 내보내기, 실패 사유 확인 및 재전송
6. **UI 디자인 & 테마 설정 (`v0.3.0`)**:
   - Design 4 **Bento Grid Pro Utility Dashboard** (Warm Sand 라이트 기본 고정)
   - 우측 상단 ⚙ 설정에서 **화면 테마(`라이트` / `블랙` / `시스템 모드 따라가기`)** 직접 선택
   - 슬림한 상단 ON/OFF 바 & 요약 지표 바 (실패 발생 시 자동 강조·펼침)
   - 권한·감시 채널 카드 정상 시 기본 접힘
   - 하위 탭(`필터 규칙` / `전달 내역`)에서 뒤로가기 시 앱 종료 대신 홈으로 복귀

---

## 2. 기술 스택 및 빌드 구성

- **언어 / UI**: Kotlin, Jetpack Compose + Material 3 (`compose-bom:2026.01.01`, Bento Grid Pro 테마)
- **로컬 DB**: Room (`2.8.5`, DB 버전 `2`, `MIGRATION_1_2` 포함, KSP `2.3.6`)
- **백그라운드 / 수신 파이프라인**:
  - `BroadcastReceiver` (`SMS_RECEIVED`)
  - `ForegroundService` (`foregroundServiceType="remoteMessaging"`) + `ContentObserver` (`content://sms`, `content://mms`)
  - `NotificationListenerService` (RCS / 채팅+ 보조 감지)
- **UI 프로토타입**: [`docs/ui-prototype/index.html`](docs/ui-prototype/index.html)
- **빌드 환경**: Gradle `9.3.1`, Android Gradle Plugin `9.1.0`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 28`
- **패키지 / 버전**: `com.tosssms.app` / `versionCode = 6`, `versionName = "0.3.1"`

---

## 3. 버전별 주요 구현 및 변경 이력

### `v0.3.1` (필터 추가 시안 A 고대비 UI 적용)
- `RulesScreen`: 규칙 추가/수정 화면을 **화이트 4개 섹션 카드(기본 정보 · 듀얼 SIM · 발신/키워드 · 옵션/형식)** + **고대비 칩** + **하단 고정 취소/저장 바**로 개편해 라이트 테마 시인성 개선
- `RuleTestDialog` 시뮬레이터 칩 역시 고대비 스타일 통일

### `v0.3.0` (UI 프로토타입 반영, 테마 직접 설정, 뒤로가기 개선)
- `ThemeMode` (`LIGHT` 기본값 / `DARK` / `SYSTEM`) 및 우측 상단 `⚙` 앱 설정 다이얼로그 추가
- `MainActivity`에 `BackHandler` 및 상단 뒤로가기 버튼 적용 (탭 이동 후 뒤로가기 시 홈 복귀)
- `HomeScreen` 상단 ON/OFF 바·지표 바 슬림화, 실패 발생 시 자동 강조 펼침 카드, 권한·듀얼 SIM 카드 기본 접힘 적용

### `v0.2.0`
- Design 4 Bento Grid Pro UI 적용 및 듀얼 SIM 수신(`incomingSubscriptionId`) + 발신 선택 지원 (`MIGRATION_1_2`)
- 잠금화면 감시 알림 숨김(`VISIBILITY_SECRET`) 및 전달 완료 시 상단바 알림 추가

### `v0.1.2`
- `SmsMonitorService` + `MessageNotificationListener` + `IncomingMessageProcessor` 구축 (SMS/LMS/MMS/RCS 다중 감지, 25초 중복 제거, 진단 로그)
- `SmsForwarder` 하이픈 제거(`formatDialableNumber`), `isValidSubscriptionId` 검증, 3파트 단위 분할 발송 수정

---

## 4. 테스트 및 빌드 검증 결과

### 단위 테스트 (`gradle testDebugUnitTest`)
`app/src/test/java/com/tosssms/app/` 기준 **총 10건 실행 / 10건 통과 / 0건 실패 / 0건 스킵**:

- `FilterEngineTest` (9건 통과)
  1. `normalizePhoneNumber normalizes Korean international prefix and hyphens`
  2. `formatDialableNumber strips hyphens and spaces while keeping leading plus`
  3. `parseTargetNumbers deduplicates equivalent normalized numbers`
  4. `sender matching works for exact, contains, and startsWith`
  5. `keyword OR and AND modes and exclude keywords work properly`
  6. `regex matching handles valid and invalid patterns safely`
  7. `preventLoop skips target sender and already forwarded messages`
  8. `evaluateRules skips disabled rules and renders template`
  9. `incomingSubscriptionId filters dual SIM messages accurately`
- `CsvExporterTest` (1건 통과)
  1. `buildCsvContent includes UTF-8 BOM, headers, and escaped values`

### APK 빌드 (`gradle assembleDebug`)
- **출력 파일**: `D:\dev\tosssms\app\build\outputs\apk\debug\TossSMS-0.3.1-debug.apk`
