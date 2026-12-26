package com.krikbuzz.config;

import java.util.Arrays;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

@Component
public class StartupSecretsValidator {

    private final Environment env;
    private final String jwtSecret;
    private final String geminiApiKey;

    public StartupSecretsValidator(
            Environment env,
            @Value("${app.jwt.secret:}") String jwtSecret,
            @Value("${app.ai.gemini-api-key:}") String geminiApiKey) {
        this.env = env;
        this.jwtSecret = jwtSecret;
        this.geminiApiKey = geminiApiKey;
    }

    @PostConstruct
    public void validate() {
        boolean isLocal = Arrays.asList(env.getActiveProfiles()).contains("local")
                || Arrays.asList(env.getActiveProfiles()).contains("test");
        if (!isLocal) {
            if (jwtSecret == null || jwtSecret.length() < 32) {
                throw new IllegalStateException("JWT_SECRET must be set and at least 32 characters long outside local/test profiles.");
            }
            if (geminiApiKey == null || geminiApiKey.isBlank()) {
                throw new IllegalStateException("GEMINI_API_KEY must be set outside local/test profiles.");
            }
        }
    }
}