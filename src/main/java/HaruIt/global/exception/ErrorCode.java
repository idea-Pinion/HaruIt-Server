package HaruIt.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "C001", "입력값이 올바르지 않습니다."),
    INVALID_REQUEST_BODY(HttpStatus.BAD_REQUEST, "C002", "요청 본문을 읽을 수 없습니다."),
    INVALID_TYPE(HttpStatus.BAD_REQUEST, "C003", "요청 값의 타입이 올바르지 않습니다."),
    MISSING_PARAMETER(HttpStatus.BAD_REQUEST, "C004", "필수 요청 파라미터가 누락되었습니다."),
    API_NOT_FOUND(HttpStatus.NOT_FOUND, "C005", "존재하지 않는 API입니다."),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "C006", "요청한 리소스를 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "C007", "지원하지 않는 HTTP 메서드입니다."),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "C008", "지원하지 않는 Content-Type입니다."),
    DATA_CONFLICT(HttpStatus.CONFLICT, "C009", "이미 처리된 요청이거나 데이터가 충돌했습니다."),
    FORBIDDEN_ORIGIN(HttpStatus.FORBIDDEN, "C010", "허용되지 않은 출처의 요청입니다."),
    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "C011", "로그인이 필요합니다."),
    CLIENT_ERROR(HttpStatus.BAD_REQUEST, "C099", "잘못된 요청입니다."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "C999", "서버 내부 오류가 발생했습니다."),

    EMAIL_ALREADY_EXISTS(HttpStatus.CONFLICT, "A001", "이미 가입된 이메일입니다."),
    AUTH_CODE_INVALID(HttpStatus.BAD_REQUEST, "A002", "인증번호가 올바르지 않거나 만료되었습니다."),
    AUTH_CODE_ATTEMPTS_EXCEEDED(HttpStatus.TOO_MANY_REQUESTS, "A003", "인증번호 입력 횟수를 초과했습니다."),
    AUTH_SEND_RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "A004", "인증번호 발송 한도를 초과했습니다."),
    EMAIL_NOT_VERIFIED(HttpStatus.BAD_REQUEST, "A005", "이메일 인증을 먼저 완료해주세요."),
    RESET_TOKEN_INVALID(HttpStatus.BAD_REQUEST, "A006", "유효하지 않거나 만료된 재설정 토큰입니다."),
    PASSWORD_CONFIRM_MISMATCH(HttpStatus.BAD_REQUEST, "A007", "비밀번호가 일치하지 않습니다."),
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "A008", "이메일 또는 비밀번호가 올바르지 않습니다."),
    LOGIN_LOCKED(HttpStatus.TOO_MANY_REQUESTS, "A009", "로그인 시도 횟수를 초과했습니다. 잠시 후 다시 시도해주세요."),
    AUTH_CODE_EXPIRED(HttpStatus.BAD_REQUEST, "A010", "인증번호가 만료되었습니다. 인증번호를 다시 받아주세요."),
    AUTH_CODE_NOT_ISSUED(HttpStatus.BAD_REQUEST, "A011", "유효한 인증번호가 없습니다. 인증번호를 다시 받아주세요."),

    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "U001", "사용자를 찾을 수 없습니다."),
    PASSWORD_MISMATCH(HttpStatus.BAD_REQUEST, "U002", "현재 비밀번호가 일치하지 않습니다."),
    SAME_PASSWORD(HttpStatus.BAD_REQUEST, "U003", "기존 비밀번호와 같습니다."),
    INVALID_SLEEP_TIME(HttpStatus.BAD_REQUEST, "U004", "취침 시각과 기상 시각이 같을 수 없습니다."),
    // U005: 알림 시간 범위 (알림 기능 제거로 사용 중지, 재사용 금지)

    RECORD_NOT_FOUND(HttpStatus.NOT_FOUND, "R001", "기록을 찾을 수 없습니다."),
    FUTURE_RECORD(HttpStatus.BAD_REQUEST, "R002", "미래 시각은 기록할 수 없습니다."),
    INVALID_SLEEP_RANGE(HttpStatus.BAD_REQUEST, "R003", "수면 시간은 0시간 초과 24시간 이하여야 합니다."),
    SLEEP_RECORD_OVERLAP(HttpStatus.CONFLICT, "R004", "겹치는 수면 기록이 있습니다."),
    CONDITION_ALREADY_EXISTS(HttpStatus.CONFLICT, "R005", "해당 날짜의 컨디션 기록이 이미 있습니다."),
    CAFFEINE_ITEM_NOT_FOUND(HttpStatus.NOT_FOUND, "R006", "음료를 찾을 수 없습니다."),
    PRESET_ITEM_NOT_DELETABLE(HttpStatus.BAD_REQUEST, "R007", "기본 음료는 삭제할 수 없습니다."),
    STUDY_DAILY_LIMIT_EXCEEDED(HttpStatus.BAD_REQUEST, "R008", "하루 공부 시간은 24시간을 넘을 수 없습니다."),

    TARGET_NOT_FOUND(HttpStatus.NOT_FOUND, "T001", "목표를 찾을 수 없습니다."),
    INVALID_CHECK_DATE(HttpStatus.BAD_REQUEST, "T002", "체크할 수 없는 날짜입니다."),
    INVALID_TARGET_TITLE(HttpStatus.BAD_REQUEST, "T003", "목표 제목은 1~50자여야 합니다."),
    INVALID_PERIOD(HttpStatus.BAD_REQUEST, "T004", "조회 기간이 올바르지 않습니다."),

    TIMER_ALREADY_RUNNING(HttpStatus.CONFLICT, "TM001", "이미 실행 중인 타이머가 있습니다."),
    TIMER_NOT_RUNNING(HttpStatus.CONFLICT, "TM002", "실행 중인 타이머가 없습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
