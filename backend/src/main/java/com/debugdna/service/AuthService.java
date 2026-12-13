package com.debugdna.service;

import com.debugdna.dto.AuthDtos.*;
import com.debugdna.entity.User;
import com.debugdna.exception.GlobalExceptionHandler.ApiException;
import com.debugdna.repository.UserRepository;
import com.debugdna.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
public class AuthService {

    private static final Set<String> ALLOWED_LEVELS = Set.of("BEGINNER", "INTERMEDIATE", "ADVANCED");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }

        User user = new User();
        user.setName(req.name().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setSkillLevel(normalizeSkillLevel(req.skillLevel()));
        user.setPreferredTopic("Core Java & Debugging");

        User saved = userRepository.save(user);
        String token = jwtService.generateToken(saved.getId(), saved.getEmail());
        return new AuthResponse(token, toProfile(saved));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        String email = req.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }

        String token = jwtService.generateToken(user.getId(), user.getEmail());
        return new AuthResponse(token, toProfile(user));
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(User user) {
        return toProfile(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(User user, ProfileUpdateRequest req) {
        User managed = userRepository.findById(user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));
        managed.setName(req.name().trim());
        managed.setSkillLevel(normalizeSkillLevel(req.skillLevel()));
        if (req.preferredTopic() != null && !req.preferredTopic().isBlank()) {
            managed.setPreferredTopic(req.preferredTopic().trim());
        }
        return toProfile(userRepository.save(managed));
    }

    public UserProfileResponse toProfile(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getSkillLevel(),
                user.getPreferredTopic(),
                user.getCreatedAt().toString()
        );
    }

    private String normalizeSkillLevel(String raw) {
        if (raw == null || raw.isBlank()) return "BEGINNER";
        String upper = raw.trim().toUpperCase();
        return ALLOWED_LEVELS.contains(upper) ? upper : "BEGINNER";
    }
}
