# TossSMS 전달기 (`v0.1.1`)

갤럭시 S26(Android / One UI) 환경에서 **수신된 SMS를 사용자가 지정한 필터 조건에 맞춰 특정 전화번호로 자동 전달**하고, **전체 전달 내역과 실패 내역을 분리해 관리·재전송**할 수 있는 Android 앱입니다.

---

## 1. 사용자 요구사항

1. **조건부 SMS 자동 전달**: SMS 수신 시 지정한 번호(1개 이상)로 자동 전달
2. **필터 조건 입력**: 발신자 번호, 포함/제외 키워드, 정규표현식 등의 조건에 해당하는 문자만 전달
3. **전달 내역 관리**: 전달 시도 내역 전체 저장 및 조회, 검색, CSV 내보내기
4. **실패 내역 별도 표시 및 대응**: 실패 건만 따로 필터링/알림으로 표시하고 실패 사유 확인 및 재전송 지원
5. **빌드 및 단말 배포**: 버전 `0.1.1`, APK 파일명 `TossSMS-0.1.1-debug.apk`, 갤럭시 S26 실기기 설치

---

## 2. 기술 스택 및 빌드 구성

- **언어 / UI**: Kotlin, Jetpack Compose + Material 3 (`compose-bom:2026.01.01`)
- **로컬 DB**: Room (`2.8.5`, KSP `2.3.6`)
- **비동기 처리**: Kotlin Coroutines / StateFlow, `BroadcastReceiver.goAsync()`
- **빌드 환경**: Gradle `9.3.1`, Android Gradle Plugin `9.1.0`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 28`
- **패키지 / 버전**: `com.tosssms.app` / `versionCode = 1`, `versionName = "0.1.1"`

---

## 3. 구현 내역 및 파일 구조

### ① 데이터 모델 & 로컬 DB (`app/src/main/java/com/tosssms/app/data/`)
- `model/RuleModels.kt`: `SenderMatchType` (`ALL`, `EXACT`, `CONTAINS`, `STARTS_WITH`), `KeywordMatchMode` (`OR`, `AND`), `ForwardStatus` (`PENDING`, `SUCCESS`, `FAILED`)
- `local/ForwardRuleEntity.kt` & `ForwardRuleDao.kt`: 다중 전달 규칙, 대상 번호(쉼표/세미콜론/줄바꿈 구분), 발신자/키워드/정규식 조건, 무한 루프 방지, SIM 슬롯 선택, 전달 템플릿 저장 및 조회
- `local/ForwardLogEntity.kt` & `ForwardLogDao.kt`: 전달 로그 저장 및 멀티파트 전송 결과의 원자적 집계(`recordPartResult`), 미확인 실패 건수(`acknowledgedFailure`) 추적
- `preferences/AppPreferences.kt`: 전역 마스터 ON/OFF 스위치 및 실패 시 푸시 알림 설정 저장
- `repository/SmsForwardRepository.kt`: DB 및 설정 통합 관리

### ② 필터 매칭 엔진 (`app/src/main/java/com/tosssms/app/domain/`)
- `FilterEngine.kt`:
  - 한국 번호(`+82`) 및 하이픈/공백 정규화 (`+82 10-1234-5678` ↔ `01012345678`)
  - 발신자 번호 매칭(전체 / 일치 / 포함 / 시작)
  - 본문 포함 키워드(`OR` / `AND`), 제외 키워드, 정규표현식(잘못된 문법 입력 시 안전하게 미매칭 처리), 영문 대소문자 구분 무시 옵션
  - 무한 루프 방지(전달 대상 번호에서 수신된 문자 및 이미 전달 템플릿 프리픽스로 시작하는 문자 제외)
  - 메시지 템플릿 치환(`{sender}`, `{body}`, `{rule}`)

### ③ SMS 수신·전달·실패 추적 파이프라인 (`app/src/main/java/com/tosssms/app/sms/`)
- `SmsReceiver.kt`: `SMS_RECEIVED` 브로드캐스트 수신, 멀티파트 PDU 발신자별 조합, `subscriptionId` 추출, `FilterEngine` 평가 후 전달 실행
- `SmsForwarder.kt`: `SmsManager.divideMessage()` 및 `sendMultipartTextMessage()` 장문 분할 전송, 듀얼 SIM 지원, 개별 재전송(`retryLog`) 및 일괄 재전송(`retryAllFailedLogs`), 권한/번호 오류 등 즉시 실패 기록
- `SmsSentReceiver.kt`: 각 파트 `PendingIntent` 결과 수신 및 Room DB 상태 업데이트
- `SmsErrorMapper.kt`: Android `SmsManager` 오류 코드를 한국어 실패 사유로 변환 (`NO_SERVICE`, `RADIO_OFF`, `LIMIT_EXCEEDED`, `GENERIC_FAILURE` 등)
- `NotificationHelper.kt`: 전송 실패 시 즉시 상단 푸시 알림 발송 (알림 클릭 시 앱의 **실패 내역** 탭으로 바로 이동)

### ④ 화면 UI 및 유틸리티 (`app/src/main/java/com/tosssms/app/ui/`, `util/`)
- `MainActivity.kt` & `MainViewModel.kt`: 3개 하단 탭(`홈`, `필터 규칙`, `전달 내역`), 실패 건수 배지 표시, 런타임 권한 요청 및 딥링크 탭 이동
- `HomeScreen.kt`: 전체 전달 마스터 스위치, 미확인 실패 경고 배너, 오늘 성공/실패/활성 규칙 통계, 실패 알림 스위치, 갤럭시 S26 권한 및 배터리 최적화 제외 체크리스트
- `RulesScreen.kt`: 규칙 목록/활성 토글/복제/삭제, 규칙 추가·수정 다이얼로그, 가상 SMS 입력 **규칙 시뮬레이터**
- `HistoryScreen.kt`: `전체 / 성공 / 실패` 필터 칩, 검색바, 실패 탭 전용 일괄 관리 배너(`모두 재전송`, `확인 처리`), 실패 사유 강조 표시 및 개별 `재전송`, 상세 내역 다이얼로그, 내역 삭제
- `CsvExporter.kt`: UTF-8 BOM 포함 CSV 생성 및 공유 인텐트 (`FileProvider`)
- `PermissionHelper.kt`: SMS/알림/전화상태 권한 확인, 배터리 최적화 제외 확인, 활성 SIM 슬롯 조회

---

## 4. 테스트 및 빌드·설치 검증 결과

### ① 단위 테스트 (`gradle testDebugUnitTest`)
`app/src/test/java/com/tosssms/app/` 기준 **총 8건 실행 / 8건 통과 / 0건 실패 / 0건 스킵**:

- `FilterEngineTest` (7건 통과)
  1. `normalizePhoneNumber normalizes Korean international prefix and hyphens`
  2. `parseTargetNumbers deduplicates equivalent normalized numbers`
  3. `sender matching works for exact, contains, and startsWith`
  4. `keyword OR and AND modes and exclude keywords work properly`
  5. `regex matching handles valid and invalid patterns safely`
  6. `preventLoop skips target sender and already forwarded messages`
  7. `evaluateRules skips disabled rules and renders template`
- `CsvExporterTest` (1건 통과)
  1. `buildCsvContent includes UTF-8 BOM, headers, and escaped values`

> 참고: 실제 통신망을 통한 SMS 송수신, Android OS 브로드캐스트 수신, One UI 배터리 절전 환경 동작은 로컬 단위 테스트에 포함되지 않으며 실기기에서 확인해야 합니다.

### ② APK 빌드 및 실기기 설치
- **빌드 명령**: `gradle assembleDebug` (`BUILD SUCCESSFUL`)
- **출력 파일**: `D:\dev\tosssms\app\build\outputs\apk\debug\TossSMS-0.1.1-debug.apk` (`63,122,785` bytes)
- **실기기 배포 확인**: Galaxy S26(`R3KL202WKFH`)에 `adb install -r` 실행 후 `Success` 및 `MainActivity` 실행 확인

---

## 5. 갤럭시 S26 사용 시 참고 사항

1. **필수 설정**: 앱 내 **홈** 화면에서 `권한 요청`(SMS 수신/발신, 알림, 전화 상태)과 `배터리 제한 해제`를 허용해 주세요.
2. **직접 APK 설치 시**: ADB가 아닌 APK 파일 복사로 직접 설치한 경우 Android 보안 정책상 **앱 정보 > 우측 상단 ⋮ > 제한된 설정 허용**을 먼저 켜야 SMS 권한이 활성화될 수 있습니다.
3. **RCS(채팅+) 안내**: 갤럭시 기본 메시지 앱의 RCS(채팅+) 메시지는 Android OS 구조상 일반 `SMS_RECEIVED` 브로드캐스트로 전달되지 않으며, 표준 SMS 문자만 자동 전달 대상이 됩니다.
