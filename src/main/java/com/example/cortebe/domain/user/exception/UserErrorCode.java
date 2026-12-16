package com.example.cortebe.domain.user.exception;

import com.example.cortebe.global.error.exception.ErrorProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
@AllArgsConstructor
public enum UserErrorCode implements ErrorProperty {
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "U001", "이미 사용 중인 이메일입니다."),
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "U002", "이메일 또는 비밀번호가 올바르지 않습니다."),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "U003", "회원을 찾을 수 없습니다."),
    SELF_ROLE_CHANGE(HttpStatus.CONFLICT, "U004", "자신의 권한은 바꿀 수 없습니다."),
    FIXED_ADMIN(HttpStatus.CONFLICT, "U005", "서버 설정으로 지정된 관리자의 권한은 바꿀 수 없습니다.");


    private final HttpStatus status;
    private final String code;
    private final String message;
}
