package com.rental.auth.service;

import com.rental.auth.dto.SignInRequestDto;
import com.rental.auth.dto.SignUpRequestDto;
import com.rental.auth.dto.AuthResponseDto;
import com.rental.auth.dto.RefreshTokenDTO;

public interface AuthService {
    AuthResponseDto signUp(SignUpRequestDto request);
    AuthResponseDto signIn(SignInRequestDto request);
    AuthResponseDto refreshAccessToken(RefreshTokenDTO refreshTokenDTO);
    void logOut();
    void resendVerificationEmail(String email);
    void forgotPassword(String email);
    void resendOwnerCredentials(String email);
    String resetPassword(String resetToken, String newPassword);
    String verifyEmail(String token);


}
