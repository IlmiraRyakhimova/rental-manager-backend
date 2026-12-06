package com.rental.manager.security.auth;

import com.rental.events.EventContract;
import com.rental.events.OwnerAccountCreated;
import com.rental.events.PasswordResetRequested;
import com.rental.events.UserRegistered;
import com.rental.manager.dto.requestdto.SignInRequestDto;
import com.rental.manager.dto.requestdto.SignUpRequestDto;
import com.rental.manager.dto.responsedto.AuthResponseDto;
import com.rental.manager.entities.EmailVerificationToken;
import com.rental.manager.entities.PasswordResetToken;
import com.rental.manager.entities.User;
import com.rental.manager.entities.enums.UserRole;
import com.rental.manager.outbox.OutboxWriter;
import com.rental.manager.repository.EmailVerificationTokenRepository;
import com.rental.manager.repository.PasswordResetTokenRepository;
import com.rental.manager.repository.UserRepository;
import com.rental.manager.security.jwt.JwtService;
import com.rental.manager.security.jwt.dto.JwtDTO;
import com.rental.manager.security.jwt.dto.RefreshTokenDTO;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final JwtService jwtService;

    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final OutboxWriter outboxWriter;

    @Value("${app.frontend.url}")
    private String frontendUrl;

    @Override
    @Transactional
    public AuthResponseDto signUp(SignUpRequestDto request) {
        if (userRepository.findByEmail(request.getEmail()) != null) {
            throw new IllegalArgumentException("Этот email уже используется");
        }
        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPhoneNumber(request.getPhoneNumber());
        user.setRole(request.getRole());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        userRepository.save(user);

        String link = tokenService.createVerificationLink(user);

        outboxWriter.write(
                EventContract.USER_AGGREGATE,
                user.getId().toString(),
                EventContract.USER_REGISTERED,
                new UserRegistered(user.getId().toString(), user.getEmail(), user.getName(), link, user.getPhoneNumber(), user.getRole().name())
        );

        AuthResponseDto response = new AuthResponseDto();
        response.setName(user.getName());
        response.setEmail(user.getEmail());
        response.setPhoneNumber(user.getPhoneNumber());
        response.setRole(user.getRole());
        return response;
    }

    @Override
    public AuthResponseDto signIn(SignInRequestDto request) {
        User user = userRepository.findByEmail(request.getEmail());
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        if (!user.isEmailVerified()) {
            throw new IllegalStateException("Пожалуйста, подтвердите ваш email, чтобы войти в систему.");
        }

        AuthResponseDto response = new AuthResponseDto();
        JwtDTO jwtDto = jwtService.generateAuthToken(user.getEmail());
        user.setRefreshTokenHash(jwtService.hashRefreshToken(jwtDto.getRefreshToken()));
        userRepository.save(user);

        response.setAccessToken(jwtDto.getToken());
        response.setRefreshToken(jwtDto.getRefreshToken());
        response.setName(user.getName());
        response.setEmail(user.getEmail());
        response.setPhoneNumber(user.getPhoneNumber());
        response.setRole(user.getRole());
        return response;
    }

    @Override
    public AuthResponseDto refreshAccessToken(RefreshTokenDTO refreshTokenDTO) {
        String refreshToken = refreshTokenDTO.getRefreshToken();

        if (refreshToken == null || !jwtService.validateToken(refreshToken)) {
            throw new BadCredentialsException("Refresh token expired or invalid");
        }

        User user = userRepository.findByEmail(jwtService.extractEmail(refreshToken));

        if (user == null) {
            throw new BadCredentialsException("User not found");
        }

        if (!jwtService.matchesRefreshToken(refreshToken, user.getRefreshTokenHash())) {
            throw new BadCredentialsException("Invalid refresh token");
        }

        JwtDTO jwtDto = jwtService.refreshBaseToken(user.getEmail(), refreshToken);
        AuthResponseDto response = new AuthResponseDto();
        response.setAccessToken(jwtDto.getToken());
        response.setRefreshToken(jwtDto.getRefreshToken());
        response.setName(user.getName());
        response.setEmail(user.getEmail());
        response.setPhoneNumber(user.getPhoneNumber());
        response.setRole(user.getRole());

        return response;
    }

    public void logOut() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName();

        User user = userRepository.findByEmail(email);
        if (user != null) {
            user.setRefreshTokenHash(null);
            userRepository.save(user);
        }
    }

    private User findUserOrThrow(String email) {
        User user = userRepository.findByEmail(email);
        if (user == null) {
            throw new EntityNotFoundException("Пользователь не найден: " + email);
        }
        return user;
    }

    @Override
    @Transactional
    public void resendVerificationEmail(String email) {
        User user = findUserOrThrow(email);
        if (user.isEmailVerified()) {
            throw new IllegalArgumentException("Email уже подтвержден");
        }

        String link = tokenService.createVerificationLink(user);

        outboxWriter.write(
                EventContract.USER_AGGREGATE,
                user.getId().toString(),
                EventContract.USER_REGISTERED,
                new UserRegistered(user.getId().toString(), user.getEmail(), user.getName(), link, user.getPhoneNumber(), user.getRole().name())
        );

    }

    @Override
    @Transactional
    public void forgotPassword(String email) {
        User user = findUserOrThrow(email);
        if (!user.isEmailVerified()) {
            throw new IllegalArgumentException("Сначала подтвердите email");
        }

        String link = tokenService.createPasswordResetLink(user, Duration.ofMinutes(30));

        outboxWriter.write(
                EventContract.USER_AGGREGATE,
                user.getId().toString(),
                EventContract.PASSWORD_RESET_REQUESTED,
                new PasswordResetRequested(user.getId().toString(), user.getEmail(), user.getName(), link)
        );
    }

    @Override
    @Transactional
    public void resendOwnerCredentials(String email) {
        User user = findUserOrThrow(email);
        if (user.getRole() != UserRole.OWNER) {
            throw new IllegalArgumentException("Пользователь должен быть собственником");
        }

        String link = tokenService.createPasswordResetLink(user, Duration.ofDays(3));

        outboxWriter.write(
                EventContract.USER_AGGREGATE,
                user.getId().toString(),
                EventContract.OWNER_ACCOUNT_CREATED,
                new OwnerAccountCreated(user.getId().toString(), user.getEmail(), user.getName(), link, user.getPhoneNumber())
        );
    }


    @Override
    @Transactional
    public String resetPassword(String resetToken, String newPassword) {
        PasswordResetToken passwordResetToken = passwordResetTokenRepository.findByToken(resetToken);
        if (passwordResetToken == null) {
            throw new IllegalArgumentException("Токен сброса пароля уже использован");
        }

        if(passwordResetToken.isExpired()) {
            throw new IllegalArgumentException("Токен сброса пароля истек");
        }

        User user = passwordResetToken.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));

        user.setEmailVerified(true);

        userRepository.save(user);
        passwordResetTokenRepository.delete(passwordResetToken);

        return String.format("%s/auth/reset-success?email=%s&name=%s",
                frontendUrl,
                user.getEmail(),
                user.getName());
    }

    @Override
    @Transactional
    public String verifyEmail(String token) {
        EmailVerificationToken verificationToken = emailVerificationTokenRepository.findByToken(token);
        if (verificationToken == null) {
            throw new IllegalArgumentException("Токен подтверждения email уже использован");
        }


        if(verificationToken.isExpired()) {
            throw new IllegalArgumentException("Токен подтверждения email истек");
        }

        User user = verificationToken.getUser();
        user.setEmailVerified(true);

        JwtDTO jwtDto = jwtService.generateAuthToken(user.getEmail());
        user.setRefreshTokenHash(jwtService.hashRefreshToken(jwtDto.getRefreshToken()));

        userRepository.save(user);
        emailVerificationTokenRepository.delete(verificationToken);

        return String.format("%s/auth/verified?accessToken=%s&refreshToken=%s&email=%s&name=%s&role=%s",
                frontendUrl,
                jwtDto.getToken(),
                jwtDto.getRefreshToken(),
                user.getEmail(),
                user.getName(),
                user.getRole().name());
    }
}
