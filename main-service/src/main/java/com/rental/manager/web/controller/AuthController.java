package com.rental.manager.web.controller;


import com.rental.manager.dto.requestdto.*;
import com.rental.manager.dto.responsedto.AuthResponseDto;
import com.rental.manager.security.auth.AuthService;
import com.rental.manager.security.jwt.dto.RefreshTokenDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/sign-up")
    public ResponseEntity<AuthResponseDto> signUp(@RequestBody @Validated SignUpRequestDto request) {
        return ResponseEntity.ok(authService.signUp(request));
    }

    @PostMapping("/sign-in")
    public ResponseEntity<AuthResponseDto> signIn(@RequestBody @Validated SignInRequestDto request) {
        return ResponseEntity.ok(authService.signIn(request));
    }

    @PostMapping("/refresh-token")
    public ResponseEntity<AuthResponseDto> refreshAccessToken(@RequestBody @Validated RefreshTokenDTO refreshTokenDTO) {
        return ResponseEntity.ok(authService.refreshAccessToken(refreshTokenDTO));
    }

    @PostMapping("/log-out")
    public ResponseEntity<Void> logOut() {
        authService.logOut();
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/verify-email")
    public ResponseEntity<String> verifyEmail(@RequestParam("token") String token) {
        String redirectUrl = authService.verifyEmail(token);
        return ResponseEntity.ok(redirectUrl);
    }

    @PostMapping("/resend-verification-email")
    public ResponseEntity<String> resendVerificationEmail(@RequestBody EmailVerificationRequestDto request) {
        authService.resendVerificationEmail(request.getEmail());
        return ResponseEntity.ok("Письмо с подтверждением отправлено повторно.");
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<String> forgotPassword(@RequestBody EmailVerificationRequestDto request) {
        authService.forgotPassword(request.getEmail());
        return ResponseEntity.ok("Письмо для сброса пароля отправлено.");
    }

    @PostMapping("/reset-password")
    public ResponseEntity<String> resetPassword(@RequestBody PasswordResetRequestDto request) {
        authService.resetPassword(request.getToken(), request.getNewPassword());
        return ResponseEntity.ok("Пароль успешно изменен");
    }

    @PostMapping("/resend-owner-credentials")
    public ResponseEntity<String> resendOwnerCredentials(@RequestBody EmailVerificationRequestDto request) {
        authService.resendOwnerCredentials(request.getEmail());
        return ResponseEntity.ok("Письмо со ссылкой для установки пароля отправлено собственнику");
    }


}

