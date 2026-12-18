package com.example.cortebe.domain.user.exception;

import com.example.cortebe.global.error.exception.CorteException;

public class SelfRoleChangeException extends CorteException {

    public SelfRoleChangeException() {
        super(UserErrorCode.SELF_ROLE_CHANGE);
    }
}
