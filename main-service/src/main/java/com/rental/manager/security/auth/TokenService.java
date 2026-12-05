package com.rental.manager.security.auth;

import com.rental.manager.entities.User;

import java.time.Duration;

public interface TokenService {
    String createVerificationLink(User user);
    String createPasswordResetLink(User user, Duration ttl);
}
