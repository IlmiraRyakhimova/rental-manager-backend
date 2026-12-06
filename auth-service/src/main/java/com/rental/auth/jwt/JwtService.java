package com.rental.auth.jwt;


import com.rental.auth.dto.JwtDTO;
import com.rental.auth.entity.User;

import java.util.UUID;

public interface JwtService {

    JwtDTO generateAuthToken(User user);
    String generateToken(User user);
    String generateRefreshToken(User user);
    JwtDTO refreshBaseToken(User user, String refreshToken);
    UUID extractUserId(String token);
    String extractEmail(String token);
    String extractRole(String token);
    boolean validateToken(String token);
    String hashRefreshToken(String refreshToken);
    boolean matchesRefreshToken(String refreshToken, String hashedToken);
}
