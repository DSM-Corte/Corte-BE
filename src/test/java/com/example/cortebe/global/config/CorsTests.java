package com.example.cortebe.global.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import com.example.cortebe.global.security.jwt.JwtProvider;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "cors.allowed-origins=https://corte-fe.example.workers.dev,https://*.preview.example.dev,https://*-corte-fe.example.workers.dev")
@AutoConfigureMockMvc
class CorsTests {

    private static final String ORIGIN = "https://corte-fe.example.workers.dev";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtProvider jwtProvider;

    @Test
    void 허용한_출처의_사전_요청은_허용_헤더를_돌려준다() throws Exception {
        // when & then
        mockMvc.perform(options("/api/problems/1")
                .header("Origin", ORIGIN)
                .header("Access-Control-Request-Method", "PATCH")
                .header("Access-Control-Request-Headers", "authorization,content-type"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", ORIGIN))
            .andExpect(header().string("Access-Control-Allow-Methods", containsString("PATCH")))
            .andExpect(header().string("Access-Control-Allow-Headers", containsString("authorization")))
            .andExpect(header().string("Access-Control-Max-Age", "3600"))
            .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
    }

    @Test
    void 패턴에_맞는_출처도_허용한다() throws Exception {
        // given
        String previewOrigin = "https://abc123.preview.example.dev";

        // when & then
        mockMvc.perform(options("/api/problems")
                .header("Origin", previewOrigin)
                .header("Access-Control-Request-Method", "GET"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", previewOrigin));
    }

    @Test
    void Cloudflare_preview_주소_형태도_허용하고_다른_계정과_다른_스킴_포트는_막는다() throws Exception {
        // given
        String previewOrigin = "https://3f2a1b4c-corte-fe.example.workers.dev";

        // when & then
        mockMvc.perform(options("/api/problems")
                .header("Origin", previewOrigin)
                .header("Access-Control-Request-Method", "GET"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", previewOrigin));
        for (String blocked : new String[] {
            "https://3f2a1b4c-corte-fe.other.workers.dev",
            "http://3f2a1b4c-corte-fe.example.workers.dev",
            "https://3f2a1b4c-corte-fe.example.workers.dev:8443"}) {
            mockMvc.perform(options("/api/problems")
                    .header("Origin", blocked)
                    .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
        }
    }

    @Test
    void 허용하지_않은_출처의_사전_요청은_403이다() throws Exception {
        // when & then
        mockMvc.perform(options("/api/problems")
                .header("Origin", "https://evil.example.com")
                .header("Access-Control-Request-Method", "GET"))
            .andExpect(status().isForbidden())
            .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void 허용한_출처의_일반_요청_응답에_허용_헤더가_붙는다() throws Exception {
        // when & then
        mockMvc.perform(get("/api/problems").header("Origin", ORIGIN))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", ORIGIN));
    }

    @Test
    void 인증_오류_응답에도_허용_헤더가_붙는다() throws Exception {
        // when & then
        mockMvc.perform(get("/api/posts").header("Origin", ORIGIN))
            .andExpect(status().isUnauthorized())
            .andExpect(header().string("Access-Control-Allow-Origin", ORIGIN))
            .andExpect(jsonPath("$.code").value("A001"));
    }

    @Test
    void 권한_오류_응답에도_허용_헤더가_붙는다() throws Exception {
        // given
        String userToken = "Bearer " + jwtProvider.createAccessToken(1L);

        // when & then
        mockMvc.perform(post("/api/workbooks")
                .header("Origin", ORIGIN)
                .header("Authorization", userToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"x\"}"))
            .andExpect(status().isForbidden())
            .andExpect(header().string("Access-Control-Allow-Origin", ORIGIN))
            .andExpect(jsonPath("$.code").value("A004"));
    }
}
