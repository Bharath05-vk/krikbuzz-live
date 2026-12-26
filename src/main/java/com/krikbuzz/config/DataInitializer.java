package com.krikbuzz.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.krikbuzz.model.MatchEntity;
import com.krikbuzz.model.User;
import com.krikbuzz.repo.MatchRepository;
import com.krikbuzz.repo.UserRepository;

@Component
public class DataInitializer implements CommandLineRunner {

    private final MatchRepository matchRepo;
    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email:}")
    private String adminEmail;

    @Value("${app.admin.password:}")
    private String adminPassword;

    public DataInitializer(MatchRepository matchRepo, UserRepository userRepo, PasswordEncoder passwordEncoder) {
        this.matchRepo = matchRepo;
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (matchRepo.findById("demo").isEmpty()) {
            matchRepo.save(new MatchEntity("demo", "IND vs AUS - Live Demo", "IND", "AUS", "LIVE"));
        }

        if (adminEmail != null && !adminEmail.isBlank()
                && adminPassword != null && !adminPassword.isBlank()
                && userRepo.findByEmail(adminEmail).isEmpty()) {
            userRepo.save(new User(
                    adminEmail,
                    passwordEncoder.encode(adminPassword),
                    "Match Admin",
                    "ADMIN"
            ));
        }
    }
}