package com.rental.events;

public record PasswordResetRequested(String userId, String email, String name, String resetLink) {
}
