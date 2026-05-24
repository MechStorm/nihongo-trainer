package com.example.nihongo_trainer.service;

import com.example.nihongo_trainer.entity.AppUser;
import com.example.nihongo_trainer.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AppUserService {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserProgressService userProgressService;

    @Transactional
    public AppUser register(String email, String rawPassword, String displayName) {
        if (appUserRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("email already registered");
        }
        var user = AppUser.builder()
            .email(email)
            .passwordHash(passwordEncoder.encode(rawPassword))
            .displayName(displayName != null ? displayName : email)
            .role("USER")
            .build();
        appUserRepository.save(user);
        userProgressService.initializeForUser(user); // create initial progress row
        return user;
    }

    public Optional<AppUser> findByEmail(String email) {
        return appUserRepository.findByEmailIgnoreCase(email);
    }
}
