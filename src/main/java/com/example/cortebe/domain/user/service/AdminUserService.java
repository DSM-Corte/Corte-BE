package com.example.cortebe.domain.user.service;

import com.example.cortebe.domain.auth.AdminProperties;
import com.example.cortebe.domain.user.dto.AdminUserPageResponse;
import com.example.cortebe.domain.user.dto.AdminUserResponse;
import com.example.cortebe.domain.user.entity.User;
import com.example.cortebe.domain.user.exception.FixedAdminException;
import com.example.cortebe.domain.user.exception.SelfRoleChangeException;
import com.example.cortebe.domain.user.exception.UserNotFoundException;
import com.example.cortebe.domain.user.repository.UserRepository;
import com.example.cortebe.global.error.exception.InvalidInputException;
import com.example.cortebe.global.security.Role;
import com.example.cortebe.global.security.exception.ForbiddenException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminUserService {

    private static final int MAX_PAGE_SIZE = 100;

    private final UserRepository userRepository;
    private final AdminProperties adminProperties;

    public AdminUserPageResponse list(int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidInputException();
        }
        Page<User> users = userRepository.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        return new AdminUserPageResponse(users.map(this::toResponse).getContent(),
            users.getNumber(), users.getSize(), users.getTotalElements(), users.getTotalPages());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminUserResponse changeRole(Long callerId, Long targetId, Role role) {
        if (callerId.equals(targetId)) {
            throw new SelfRoleChangeException();
        }
        // 두 관리자가 동시에 서로를 빼지 못하게 두 행을 같은 순서로 잠근 뒤 요청자를 다시 확인한다
        userRepository.findLockedById(Math.min(callerId, targetId));
        userRepository.findLockedById(Math.max(callerId, targetId));
        User caller = userRepository.findById(callerId).orElseThrow(ForbiddenException::new);
        if (caller.getRole() != Role.ADMIN && !adminProperties.isAdmin(caller.getEmail())) {
            throw new ForbiddenException();
        }

        User target = userRepository.findById(targetId).orElseThrow(UserNotFoundException::new);
        if (adminProperties.isAdmin(target.getEmail())) {
            throw new FixedAdminException();
        }
        target.changeRole(role);
        return toResponse(target);
    }

    public boolean isRevoked(Long userId) {
        return userRepository.existsByIdAndRole(userId, Role.USER)
            && userRepository.findById(userId).map(user -> !adminProperties.isAdmin(user.getEmail())).orElse(false);
    }

    private AdminUserResponse toResponse(User user) {
        boolean fixed = adminProperties.isAdmin(user.getEmail());
        return AdminUserResponse.builder()
            .id(user.getId())
            .email(user.getEmail())
            .nickname(user.getNickname())
            .admin(fixed || user.getRole() == Role.ADMIN)
            .fixed(fixed)
            .build();
    }
}
