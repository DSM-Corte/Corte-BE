package com.example.cortebe.domain.board.exception;

import com.example.cortebe.global.error.exception.ErrorProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
@AllArgsConstructor
public enum BoardErrorCode implements ErrorProperty {
    NOTICE_FORBIDDEN(HttpStatus.FORBIDDEN, "B005", "관리자만 공지를 작성할 수 있습니다."),
    POST_NOT_FOUND(HttpStatus.NOT_FOUND, "B001", "게시글을 찾을 수 없습니다."),
    POST_FORBIDDEN(HttpStatus.FORBIDDEN, "B002", "게시글 작성자만 수정하거나 삭제할 수 있습니다."),
    POST_COMMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "B003", "댓글을 찾을 수 없습니다."),
    POST_COMMENT_FORBIDDEN(HttpStatus.FORBIDDEN, "B004", "댓글 작성자만 수정하거나 삭제할 수 있습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
