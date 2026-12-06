package com.rental.auth.service;

import com.rental.auth.entity.EmailVerificationToken;
import com.rental.auth.entity.PasswordResetToken;
import com.rental.auth.entity.User;
import com.rental.auth.repository.EmailVerificationTokenRepository;
import com.rental.auth.repository.PasswordResetTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TokenServiceImpl implements TokenService {

    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;

    @Value("${app.frontend.url}")
    private String frontendUrl;

    @Override
    @Transactional
    public String createVerificationLink(User user) {

        emailVerificationTokenRepository.deleteByUser(user);

        String token = UUID.randomUUID().toString();

        EmailVerificationToken verificationToken = new EmailVerificationToken();
        verificationToken.setToken(token);
        verificationToken.setUser(user);
        verificationToken.setExpiryDate(LocalDateTime.now().plusMinutes(30));
        verificationToken.setCreatedAt(LocalDateTime.now());

        emailVerificationTokenRepository.save(verificationToken);

        return frontendUrl + "/auth/verify?token=" + token;
    }

    @Override
    @Transactional
    public String createPasswordResetLink(User user, Duration ttl) {

        passwordResetTokenRepository.deleteByUser(user);

        String token = UUID.randomUUID().toString();

        PasswordResetToken passwordResetToken = new PasswordResetToken();
        passwordResetToken.setToken(token);
        passwordResetToken.setUser(user);
        passwordResetToken.setExpiryDate(LocalDateTime.now().plus(ttl));
        passwordResetToken.setCreatedAt(LocalDateTime.now());

        passwordResetTokenRepository.save(passwordResetToken);

        return frontendUrl + "/reset-password?token=" + token;
    }
}
