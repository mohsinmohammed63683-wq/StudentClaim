package com.studentclaim.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "Full name is required.")
            @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters.")
            String fullName,
            @NotBlank(message = "Email is required.")
            @Email(message = "Enter a valid email address.")
            @Size(max = 254, message = "Email is too long.")
            String email,
            @NotBlank(message = "Password is required.")
            @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters.")
            String password) {}

    public record LoginRequest(
            @NotBlank(message = "Email is required.")
            @Email(message = "Enter a valid email address.")
            @Size(max = 254, message = "Email is too long.")
            String email,
            @NotBlank(message = "Password is required.")
            @Size(max = 72, message = "Password is too long.")
            String password) {}

    public record UserResponse(
            UUID id,
            String fullName,
            String email,
            boolean onboardingComplete) {}

    public record FieldIssue(String field, String issue) {}

    public record ErrorBody(String code, String message, List<FieldIssue> details) {}

    public record ErrorResponse(ErrorBody error) {}
}
