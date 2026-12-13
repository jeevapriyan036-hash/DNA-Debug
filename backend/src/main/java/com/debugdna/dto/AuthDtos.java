package com.debugdna.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AuthDtos {

    public record RegisterRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
        String name,

        @NotBlank(message = "Email is required")
        @Email(message = "Please enter a valid email address")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 100, message = "Password must be at least 8 characters")
        String password,

        String skillLevel
    ) {}

    public record LoginRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Please enter a valid email address")
        String email,

        @NotBlank(message = "Password is required")
        String password
    ) {}

    public record ProfileUpdateRequest(
        @NotBlank(message = "Name is required")
        @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
        String name,

        @NotBlank(message = "Skill level is required")
        String skillLevel,

        @Size(max = 100, message = "Preferred topic cannot exceed 100 characters")
        String preferredTopic
    ) {}

    public record UserProfileResponse(
        Long id,
        String name,
        String email,
        String skillLevel,
        String preferredTopic,
        String createdAt
    ) {}

    public record AuthResponse(
        String token,
        UserProfileResponse user
    ) {}
}
