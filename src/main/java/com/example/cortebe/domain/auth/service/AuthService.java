package com.example.cortebe.domain.auth.service;

import com.example.cortebe.domain.auth.AdminProperties;
import com.example.cortebe.domain.auth.dto.LoginRequest;
import com.example.cortebe.domain.auth.dto.SignupRequest;
import com.example.cortebe.domain.auth.dto.TokenResponse;
import com.example.cortebe.domain.user.entity.User;
import com.example.cortebe.domain.user.exception.DuplicateEmailException;
import com.example.cortebe.domain.user.exception.LoginFailedException;
import com.example.cortebe.domain.user.repository.UserRepository;
import com.example.cortebe.global.security.Role;
import com.example.cortebe.global.security.jwt.JwtProvider;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private static final String EMAIL_UNIQUE_CONSTRAINT = "uk_users_email";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final AdminProperties adminProperties;

    @Transactional
    public void signup(SignupRequest request) {
        // 관리자 이메일은 로그인하면 ADMIN 권한을 받으므로 다른 사람이 먼저 가입하지 못하게 막는다
        // 관리자는 일반 회원으로 가입한 뒤 ADMIN_EMAILS에 추가한다
        if (adminProperties.isAdmin(request.email())) {
            throw new DuplicateEmailException();
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateEmailException();
        }

        User user = User.builder()
            .email(request.email())
            .password(passwordEncoder.encode(request.password()))
            .nickname(request.nickname())
            .build();

        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            // 동시에 같은 이메일로 가입하면 위 검사를 둘 다 통과할 수 있어서 DB 유니크 제약으로 한 번 더 막는다
            if (isEmailUniqueViolation(e)) {
                throw new DuplicateEmailException();
            }
            throw e;
        }
    }

    public TokenResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
            .orElseThrow(() -> new LoginFailedException());

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new LoginFailedException();
        }

        boolean admin = adminProperties.isAdmin(user.getEmail()) || user.getRole() == Role.ADMIN;
        Role role = admin ? Role.ADMIN : Role.USER;
        // 관리자는 권한 회수와 탈취 피해를 줄이려고 로그인 상태 유지를 켜도 짧은 토큰만 준다
        boolean remember = role == Role.USER && Boolean.TRUE.equals(request.rememberMe());
        return new TokenResponse(jwtProvider.createAccessToken(user.getId(), role, remember));
    }

    private boolean isEmailUniqueViolation(DataIntegrityViolationException e) {
        if (!(e.getCause() instanceof ConstraintViolationException cause)) {
            return false;
        }

        String constraintName = cause.getConstraintName();
        if (constraintName == null) {
            return false;
        }

        // DB마다 이름 앞뒤에 다른 글자가 붙어서(H2: "PUBLIC.UK_USERS_EMAIL INDEX ...") 이름이 들어 있는지만 본다
        return constraintName.toLowerCase().contains(EMAIL_UNIQUE_CONSTRAINT);
    }
}
