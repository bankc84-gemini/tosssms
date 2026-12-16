# TossSMS 전달기 (`v0.1.2`)

갤럭시 S26(Android / One UI) 환경에서 **수신된 SMS · LMS · MMS · RCS(채팅+) 메시지를 사용자가 지정한 필터 조건에 맞춰 특정 전화번호로 자동 전달**하고, **전체 전달 내역과 실패 내역을 분리해 관리·재전송**할 수 있는 Android 앱입니다.

---

## 1. 사용자 요구사항

1. **조건부 문자 자동 전달**: 수신 문자가 필터 조건에 일치할 때 지정한 번호(1개 이상)로 자동 전달
2. **SMS · LMS · 기타 메시지 대응**: 단문(SMS)뿐 아니라 장문(LMS), MMS 텍스트, RCS(채팅+)까지 전달
3. **필터 조건 입력**: 발신자 번호, 포함/제외 키워드, 정규표현식 등의 조건에 해당하는 문자만 전달
4. **전달 내역 및 실패 관리**: 전달 시도 내역 전체 저장·조회·검색·CSV 내보내기, 실패 내역 별도 표시 및 사유 확인·재전송
5. **수신 진단 및 배포**: 수신 경로 및 필터 판정 결과 진단 표시, APK 빌드(`TossSMS-0.1.2-debug.apk`) 및 갤럭시 S26 배포

---

## 2. 기술 스택 및 빌드 구성

- **언어 / UI**: Kotlin, Jetpack Compose + Material 3 (`compose-bom:2026.01.01`)
- **로컬 DB**: Room (`2.8.5`, KSP `2.3.6`)
- **백그라운드 / 수신 파이프라인**:
  - `BroadcastReceiver` (`SMS_RECEIVED`)
  - `ForegroundService` (`foregroundServiceType="remoteMessaging"`) + `ContentObserver` (`content://sms`, `content://mms`)
  - `NotificationListenerService` (RCS / 채팅+ 보조 감지)
- **빌드 환경**: Gradle `9.3.1`, Android Gradle Plugin `9.1.0`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 28`
- **패키지 / 버전**: `com.tosssms.app` / `versionCode = 2`, `versionName = "0.1.2"`

---

## 3. 구현 내역 및 변경 이력

### 주요 개선 사항 (`v0.1.1` → `v0.1.2`)
1. **SMS·LMS·MMS·RCS 다중 수신 파이프라인 구축**:
   - `SmsMonitorService` (`remoteMessaging` 포그라운드 서비스 + `ContentObserver`) 추가: One UI 백그라운드 절전 우회 및 한국 통신망 **LMS(장문) / MMS(`content://mms`)** 텍스트 직접 추출
   - `MessageNotificationListener` (`NotificationListenerService`) 추가: 알림 접근 허용 시 **RCS(채팅+)** 메시지까지 감지
   - `IncomingMessageProcessor` 추가: 다중 경로 간 25초 윈도우 중복 제거 및 **최근 수신 감지 진단 로그** 제공
2. **전송 안정성 버그 수정**:
   - `SmsForwarder`: `010-1234-5678` 같은 하이픈 포함 번호를 순수 다이얼 번호(`01012345678`)로 정제해 `SmsManager`에 전달하도록 수정
   - `SmsForwarder` / `SmsReceiver`: `SubscriptionManager.DEFAULT_SUBSCRIPTION_ID`(`Int.MAX_VALUE`)를 유효한 SIM ID로 오인하지 않도록 `isValidSubscriptionId` 검증 추가
   - `SmsForwarder`: 3파트 초과 장문 전달 시 한국 통신사 SMSC 거부를 막기 위해 3파트 단위로 분할 발송
3. **진단 UI 추가**:
   - 홈 화면에 `권한 및 수신 채널 상태` 및 `최근 수신 감지 진단` 카드 추가

### 핵심 파일 구조
- **데이터 계층 (`app/src/main/java/com/tosssms/app/data/`)**: `RuleModels.kt`, `ForwardRuleEntity.kt`, `ForwardRuleDao.kt`, `ForwardLogEntity.kt`, `ForwardLogDao.kt`, `AppDatabase.kt`, `AppPreferences.kt`, `SmsForwardRepository.kt`
- **필터 및 수신 처리 (`domain/`)**: `FilterEngine.kt`, `IncomingMessageProcessor.kt`
- **송수신 파이프라인 (`sms/`)**: `SmsReceiver.kt`, `SmsMonitorService.kt`, `MessageNotificationListener.kt`, `BootReceiver.kt`, `SmsForwarder.kt`, `SmsSentReceiver.kt`, `SmsErrorMapper.kt`, `NotificationHelper.kt`
- **UI 및 유틸 (`ui/`, `util/`)**: `MainActivity.kt`, `MainViewModel.kt`, `HomeScreen.kt`, `RulesScreen.kt`, `HistoryScreen.kt`, `CsvExporter.kt`, `PermissionHelper.kt`

---

## 4. 테스트 및 빌드 검증 결과

### 단위 테스트 (`gradle testDebugUnitTest`)
`app/src/test/java/com/tosssms/app/` 기준 **총 9건 실행 / 9건 통과 / 0건 실패 / 0건 스킵**:

- `FilterEngineTest` (8건 통과)
  1. `normalizePhoneNumber normalizes Korean international prefix and hyphens`
  2. `formatDialableNumber strips hyphens and spaces while keeping leading plus`
  3. `parseTargetNumbers deduplicates equivalent normalized numbers`
  4. `sender matching works for exact, contains, and startsWith`
  5. `keyword OR and AND modes and exclude keywords work properly`
  6. `regex matching handles valid and invalid patterns safely`
  7. `preventLoop skips target sender and already forwarded messages`
  8. `evaluateRules skips disabled rules and renders template`
- `CsvExporterTest` (1건 통과)
  1. `buildCsvContent includes UTF-8 BOM, headers, and escaped values`

### APK 빌드 (`gradle assembleDebug`)
- **출력 파일**: `D:\dev\tosssms\app\build\outputs\apk\debug\TossSMS-0.1.2-debug.apk` (`63,188,713` bytes)

---

## 5. 갤럭시 S26 메시지 종류별 전달 지원 범위 및 설정

| 메시지 유형 | 감지 방식 | 필요 설정 |
| :--- | :--- | :--- |
| **일반 SMS (단문)** | `SMS_RECEIVED` + `SMS 보관함 감지` | `필수 권한 요청` (SMS 수신/읽기/발신) + `상시 감시 서비스` |
| **LMS (장문) / MMS 텍스트** | `content://mms` 실시간 감지 (`SmsMonitorService`) | `필수 권한 요청` (`READ_SMS`) + `배터리 제한 해제` |
| **RCS (채팅+)** | `MessageNotificationListener` (알림 감지) | `홈 > 알림 접근 설정 열기`에서 TossSMS 전달기 허용 |

> 참고: Android 15/16 보안 정책상 타사 앱의 알림 접근(`NotificationListenerService`)에서는 일회용 인증번호(OTP) 등 일부 민감 알림 내용이 OS에 의해 마스킹될 수 있으나, 일반 **SMS 및 LMS(장문)**는 `SMS_RECEIVED` 및 `content://sms` / `content://mms` 경로로 원문 그대로 수신·전달됩니다. 또한 이미지·동영상 첨부파일 자체는 SMS로 전송되지 않으며, 함께 포함된 텍스트 본문만 전달됩니다.
