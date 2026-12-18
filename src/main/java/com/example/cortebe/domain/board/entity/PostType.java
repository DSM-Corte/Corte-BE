package com.example.cortebe.domain.board.entity;

import com.example.cortebe.global.error.exception.CorteException;
import com.example.cortebe.global.error.exception.GlobalErrorCode;
import jakarta.persistence.EnumeratedValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PostType {
    GENERAL("general"),
    NOTICE("notice"),
    PROBLEM("problem");

    @EnumeratedValue
    private final String value;

    public static PostType parse(String value) {
        for (PostType type : values()) {
            if (type.value.equals(value)) {
                return type;
            }
        }
        throw new CorteException(GlobalErrorCode.INVALID_INPUT);
    }

    public static PostType orGeneral(PostType type) {
        return type == null ? GENERAL : type;
    }
}
