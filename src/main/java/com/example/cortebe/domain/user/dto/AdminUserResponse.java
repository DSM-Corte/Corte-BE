package com.example.cortebe.domain.user.dto;

import lombok.Builder;

@Builder
public record AdminUserResponse(
    Long id,
    String email,
    String nickname,
    boolean admin,
    boolean fixed
) {
}
