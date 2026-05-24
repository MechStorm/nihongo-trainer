package com.example.nihongo_trainer.service;

import com.example.nihongo_trainer.repository.AppUserRepository;
import com.example.nihongo_trainer.security.CustomUserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final AppUserRepository appUserRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return appUserRepository.findByEmailIgnoreCase(email)
            .map(u -> new CustomUserPrincipal(u.getId(), u.getEmail(), u.getDisplayName(), u.getPasswordHash(), u.getRole()))
            .orElseThrow(() -> new UsernameNotFoundException("not found: " + email));
    }
}
