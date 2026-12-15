package com.tosssms.app.sms

import android.app.Activity
import android.telephony.SmsManager

object SmsErrorMapper {
    const val ERROR_PERMISSION_DENIED = -1001
    const val ERROR_INVALID_NUMBER = -1002
    const val ERROR_SEND_EXCEPTION = -1003

    fun toKoreanMessage(resultCode: Int): String {
        return when (resultCode) {
            Activity.RESULT_OK -> "전달 완료"
            SmsManager.RESULT_ERROR_GENERIC_FAILURE ->
                "일반 전송 실패 (수신 번호 오류, 통신사 차단 또는 잔액/발신 상태 확인 필요)"
            SmsManager.RESULT_ERROR_RADIO_OFF ->
                "비행기 모드 또는 모바일 네트워크 꺼짐"
            SmsManager.RESULT_ERROR_NULL_PDU ->
                "메시지 인코딩(PDU) 생성 오류"
            SmsManager.RESULT_ERROR_NO_SERVICE ->
                "서비스 불가 지역 (모바일 신호 없음)"
            SmsManager.RESULT_ERROR_LIMIT_EXCEEDED ->
                "단말 SMS 발신 허용 한도 초과"
            SmsManager.RESULT_ERROR_FDN_CHECK_FAILURE ->
                "고정 발신 번호(FDN) 제한에 의해 차단됨"
            SmsManager.RESULT_ERROR_SHORT_CODE_NOT_ALLOWED ->
                "단축번호(특수번호) 발신 차단됨"
            SmsManager.RESULT_ERROR_SHORT_CODE_NEVER_ALLOWED ->
                "단축번호(특수번호) 발신 영구 차단됨"
            ERROR_PERMISSION_DENIED ->
                "SMS 발신(SEND_SMS) 권한이 허용되지 않았습니다"
            ERROR_INVALID_NUMBER ->
                "전달 대상 전화번호 형식이 올바르지 않습니다"
            ERROR_SEND_EXCEPTION ->
                "SMS 전송 요청 중 시스템 예외가 발생했습니다"
            else ->
                "알 수 없는 전송 오류 (오류 코드: $resultCode)"
        }
    }
}
