package com.example.cortebe.domain.user.controller;

import com.example.cortebe.domain.user.entity.User;
import com.example.cortebe.domain.user.repository.UserRepository;
import com.example.cortebe.global.security.Role;
import com.example.cortebe.global.security.jwt.JwtProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "admin.emails=fixed@corte.com")
@AutoConfigureMockMvc
@Transactional
class AdminUserControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtProvider jwtProvider;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User fixed;
    private User admin;
    private User member;

    @BeforeEach
    void setUp() {
        fixed = saveUser("fixed");
        admin = saveUser("admin");
        admin.changeRole(Role.ADMIN);
        member = saveUser("member");
    }

    @Test
    void 관리자는_회원_목록을_최신순으로_본다() throws Exception {
        // when & then
        mockMvc.perform(get("/api/admin/users").header(HttpHeaders.AUTHORIZATION, adminToken(admin)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(3))
            .andExpect(jsonPath("$.content[0].nickname").value("member"))
            .andExpect(jsonPath("$.content[0].admin").value(false))
            .andExpect(jsonPath("$.content[2].admin").value(true))
            .andExpect(jsonPath("$.content[2].fixed").value(true));
    }

    @Test
    void 페이지_크기가_100을_넘으면_400_C001을_반환한다() throws Exception {
        // when & then
        mockMvc.perform(get("/api/admin/users?size=101").header(HttpHeaders.AUTHORIZATION, adminToken(admin)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("C001"));
    }

    @Test
    void 토큰이_없으면_401_A001을_반환한다() throws Exception {
        // when & then
        mockMvc.perform(get("/api/admin/users"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("A001"));
    }

    @Test
    void 일반_회원이면_403_A004를_반환한다() throws Exception {
        // when & then
        mockMvc.perform(get("/api/admin/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtProvider.createAccessToken(member.getId())))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("A004"));
    }

    @Test
    void 권한을_받으면_다음_로그인부터_관리자다() throws Exception {
        // given
        changeRole(admin, member.getId(), "ADMIN").andExpect(status().isOk())
            .andExpect(jsonPath("$.admin").value(true));

        // when
        String body = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\": \"member@corte.com\", \"password\": \"password1\"}"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        String token = body.replaceAll(".*\"accessToken\"\\s*:\\s*\"([^\"]+)\".*", "$1");

        // then
        mockMvc.perform(get("/api/admin/users").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().isOk());
    }

    @Test
    void 권한을_빼면_이미_받은_토큰도_막힌다() throws Exception {
        // given
        String memberToken = adminToken(member);
        changeRole(admin, member.getId(), "ADMIN").andExpect(status().isOk());

        // when
        changeRole(admin, member.getId(), "USER").andExpect(status().isOk())
            .andExpect(jsonPath("$.admin").value(false));

        // then
        mockMvc.perform(get("/api/admin/users").header(HttpHeaders.AUTHORIZATION, memberToken))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("A004"));
    }

    @Test
    void 자기_권한은_바꿀_수_없다() throws Exception {
        // when & then
        changeRole(admin, admin.getId(), "USER")
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("U004"));
    }

    @Test
    void 서버_설정_관리자의_권한은_바꿀_수_없다() throws Exception {
        // when & then
        changeRole(admin, fixed.getId(), "USER")
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("U005"));
    }

    @Test
    void 없는_회원이면_404_U003을_반환한다() throws Exception {
        // when & then
        changeRole(admin, 999999L, "ADMIN")
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("U003"));
    }

    @Test
    void role이_없으면_400_C001을_반환한다() throws Exception {
        // when & then
        mockMvc.perform(patch("/api/admin/users/" + member.getId())
                .header(HttpHeaders.AUTHORIZATION, adminToken(admin))
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("C001"));
    }

    @Test
    void 관리자로_지정된_적_없는_회원은_ADMIN_토큰이_있어도_권한을_줄_수_없다() throws Exception {
        // given: ADMIN_EMAILS에서 빠진 뒤 토큰만 남은 회원
        User former = saveUser("former");

        // when & then
        changeRole(former, member.getId(), "ADMIN")
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("A004"));
    }

    private ResultActions changeRole(User caller, Long targetId, String role) throws Exception {
        return mockMvc.perform(patch("/api/admin/users/" + targetId)
            .header(HttpHeaders.AUTHORIZATION, adminToken(caller))
            .contentType(MediaType.APPLICATION_JSON).content("{\"role\": \"" + role + "\"}"));
    }

    private String adminToken(User user) {
        return "Bearer " + jwtProvider.createAccessToken(user.getId(), Role.ADMIN);
    }

    private User saveUser(String nickname) {
        return userRepository.save(User.builder()
            .email(nickname + "@corte.com").password(passwordEncoder.encode("password1")).nickname(nickname).build());
    }
}
