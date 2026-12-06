package com.rental.auth.service;

import com.rental.auth.entity.User;

import java.time.Duration;

public interface TokenService {
    String createVerificationLink(User user);
    String createPasswordResetLink(User user, Duration ttl);
}
