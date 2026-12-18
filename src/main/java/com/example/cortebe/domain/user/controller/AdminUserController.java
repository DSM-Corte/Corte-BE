package com.example.cortebe.domain.user.controller;

import com.example.cortebe.domain.user.dto.AdminUserPageResponse;
import com.example.cortebe.domain.user.dto.AdminUserResponse;
import com.example.cortebe.domain.user.dto.ChangeRoleRequest;
import com.example.cortebe.domain.user.service.AdminUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;

    @GetMapping
    public AdminUserPageResponse list(@RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "20") int size) {
        return adminUserService.list(page, size);
    }

    @PatchMapping("/{id}")
    public AdminUserResponse changeRole(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                        @Valid @RequestBody ChangeRoleRequest request) {
        return adminUserService.changeRole(userId, id, request.role());
    }
}
