package com.example.cortebe.global.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

// 허용할 출처. https://*.example.dev 같은 패턴도 받는다. 비어 있으면 CORS를 허용하지 않는다
@ConfigurationProperties("cors")
public record CorsProperties(
    List<String> allowedOrigins
) {
}
