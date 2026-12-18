package com.example.cortebe.domain.user.dto;

import com.example.cortebe.global.security.Role;
import jakarta.validation.constraints.NotNull;

public record ChangeRoleRequest(
    @NotNull
    Role role
) {
}
