package com.tosssms.app.data.model

enum class SenderMatchType(val label: String) {
    ALL("모든 발신자"),
    EXACT("번호 정확히 일치"),
    CONTAINS("번호 일부 포함"),
    STARTS_WITH("특정 번호로 시작")
}

enum class KeywordMatchMode(val label: String) {
    OR("하나라도 포함 (OR)"),
    AND("모두 포함 (AND)")
}

enum class ForwardStatus(val label: String) {
    PENDING("전송 중"),
    SUCCESS("전달 성공"),
    FAILED("전달 실패")
}

enum class ThemeMode(val label: String) {
    LIGHT("라이트"),
    DARK("블랙"),
    SYSTEM("시스템 모드 따라가기")
}
