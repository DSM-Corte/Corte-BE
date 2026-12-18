package com.example.cortebe.domain.user.exception;

import com.example.cortebe.global.error.exception.CorteException;

public class FixedAdminException extends CorteException {

    public FixedAdminException() {
        super(UserErrorCode.FIXED_ADMIN);
    }
}
