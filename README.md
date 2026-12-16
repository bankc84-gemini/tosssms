# TossSMS 전달기 (`v0.2.0`)

갤럭시 S26(Android / One UI) 환경에서 **수신된 SMS · LMS · MMS · RCS(채팅+) 메시지를 사용자가 지정한 필터 조건 및 듀얼 SIM 규칙에 맞춰 특정 전화번호로 자동 전달**하고, **전체 전달 내역과 실패 내역을 분리해 관리·재전송**할 수 있는 Android 앱입니다.

---

## 1. 사용자 요구사항

1. **조건부 문자 자동 전달**: 수신 문자가 필터 조건에 일치할 때 지정한 번호(1개 이상)로 자동 전달
2. **듀얼 SIM 수신/발신 지정**: 예) `SIM 1`로 수신된 문자를 `SIM 2`로 발신하도록 규칙별 수신·발신 SIM 선택
3. **SMS · LMS · 기타 메시지 대응**: 단문(SMS), 장문(LMS), MMS 텍스트, RCS(채팅+) 지원
4. **알림 설정**: 잠금화면 감시 알림 비표시, 전달 완료 시 상단바 알림, 실패 시 즉시 푸시 알림
5. **전달 내역 및 실패 관리**: 전체·성공·실패 분리 조회, 검색, CSV 내보내기, 실패 사유 확인 및 재전송
6. **UI 디자인**: Design 4 **Bento Grid Pro Utility Dashboard** 적용 (`v0.2.0`)

---

## 2. 기술 스택 및 빌드 구성

- **언어 / UI**: Kotlin, Jetpack Compose + Material 3 (`compose-bom:2026.01.01`, Bento Grid Pro 테마)
- **로컬 DB**: Room (`2.8.5`, DB 버전 `2`, `MIGRATION_1_2` 포함, KSP `2.3.6`)
- **백그라운드 / 수신 파이프라인**:
  - `BroadcastReceiver` (`SMS_RECEIVED`)
  - `ForegroundService` (`foregroundServiceType="remoteMessaging"`) + `ContentObserver` (`content://sms`, `content://mms`)
  - `NotificationListenerService` (RCS / 채팅+ 보조 감지)
- **빌드 환경**: Gradle `9.3.1`, Android Gradle Plugin `9.1.0`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 28`
- **패키지 / 버전**: `com.tosssms.app` / `versionCode = 4`, `versionName = "0.2.0"`

---

## 3. 버전별 주요 구현 및 변경 이력

### `v0.2.0` (Design 4 UI 리뉴얼 & 듀얼 SIM + 알림 개선)
1. **Bento Grid Pro UI 리뉴얼**:
   - 따뜻한 샌드(`#F7F5F0`) 배경, 딥 차콜(`#1C1917`) 마스터 카드, 민트/테라코타/버터 3분할 Bento 지표 타일, 알약형 필터 칩, 헤어라인 보더 에디토리얼 로그 카드 적용
2. **듀얼 SIM 수신 + 발신 선택 (`SIM 1 수신 → SIM 2 발신` 지원)**:
   - `ForwardRuleEntity`에 `incomingSubscriptionId` 추가 (`AppDatabase` v2 `MIGRATION_1_2` 적용으로 기존 규칙 보존)
   - `FilterEngine`: `incomingSubscriptionId` 조건 매칭 추가
   - `SmsReceiver` / `SmsMonitorService`: `sub_id`, `sim_id`, `slot` 기반 수신 SIM 식별 강화
   - `RulesScreen`: 규칙 편집기에 **수신 SIM 필터** + **발신 SIM 선택** UI 및 시뮬레이터 가상 수신 SIM 선택 추가
3. **알림 개선**:
   - `SmsMonitorService`: `VISIBILITY_SECRET` 적용으로 잠금화면 감시 알림 숨김
   - `NotificationHelper` / `SmsSentReceiver`: 전달 완료 시 상단바 알림(`sms_forward_success`) 표시 및 홈 화면 토글 추가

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
- **출력 파일**: `D:\dev\tosssms\app\build\outputs\apk\debug\TossSMS-0.2.0-debug.apk` (`63,287,945` bytes)

---

## 5. 갤럭시 S26 듀얼 SIM 설정 (`SIM 1 수신 → SIM 2 발신`)

1. **홈** 탭에서 **`필수 권한 요청`**으로 `전화/SIM 상태(READ_PHONE_STATE)` 권한을 허용하면 상단 카드와 규칙 화면에 `SIM 1`, `SIM 2`가 표시됩니다.
2. **필터 규칙** 탭에서 규칙 추가/수정 시:
   - **수신 SIM 필터**: `SIM 1` 선택
   - **발신 SIM 선택**: `SIM 2` 선택
3. 저장하면 이후 `SIM 1`로 수신된 문자만 `SIM 2`를 통해 지정된 대상 번호로 전달됩니다.
