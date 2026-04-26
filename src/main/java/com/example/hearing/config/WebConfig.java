package com.example.hearing.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Next.js 프론트엔드(개발: localhost:3000, 운영: ddns.net)에서 호출 가능하도록
 * CORS 설정. 운영 도메인은 환경변수로 추가 확장 가능.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${hearing.cors.allowed-origins:http://localhost:3000,http://hearing-history.ddns.net,https://hearing-history.ddns.net}")
    private String allowedOrigins;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins(allowedOrigins.split(","))
                .allowedMethods("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(false)
                .maxAge(3600);
    }
}
