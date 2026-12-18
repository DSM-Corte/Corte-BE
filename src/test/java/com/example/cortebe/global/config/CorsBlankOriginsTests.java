package com.example.cortebe.global.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "cors.allowed-origins= , ")
@AutoConfigureMockMvc
class CorsBlankOriginsTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void 공백뿐인_값은_설정하지_않은_것과_같다() throws Exception {
        // when & then
        mockMvc.perform(get("/api/problems").header("Origin", "https://corte-fe.example.workers.dev"))
            .andExpect(status().isOk())
            .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
