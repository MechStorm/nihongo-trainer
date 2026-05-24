package com.example.nihongo_trainer.service;

import com.example.nihongo_trainer.entity.AppUser;
import com.example.nihongo_trainer.repository.AppUserRepository;
import com.example.nihongo_trainer.security.CustomUserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CurrentUserService {

    private final AppUserRepository appUserRepository;

    public AppUser current() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            throw new AccessDeniedException("not authenticated");
        }
        if (!(auth.getPrincipal() instanceof CustomUserPrincipal principal)) {
            throw new AccessDeniedException("unexpected principal type");
        }
        return appUserRepository.findById(principal.getUserId())
            .orElseThrow(() -> new IllegalStateException("current user vanished from DB"));
    }

    public Optional<AppUser> currentOptional() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        if (!(auth.getPrincipal() instanceof CustomUserPrincipal principal)) {
            return Optional.empty();
        }
        return appUserRepository.findById(principal.getUserId());
    }
}
