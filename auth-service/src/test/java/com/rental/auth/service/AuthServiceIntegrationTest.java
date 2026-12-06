package com.rental.auth.service;

import com.rental.auth.IntegrationTestBase;
import com.rental.auth.dto.AuthResponseDto;
import com.rental.auth.dto.SignInRequestDto;
import com.rental.auth.dto.SignUpRequestDto;
import com.rental.auth.entity.User;
import com.rental.auth.entity.UserRole;
import com.rental.auth.jwt.JwtService;
import com.rental.auth.outbox.OutboxEventRepository;
import com.rental.auth.repository.UserRepository;
import com.rental.events.EventContract;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;


class AuthServiceIntegrationTest extends IntegrationTestBase {

    @Autowired
    AuthService authService;

    @Autowired
    UserRepository userRepository;

    @Autowired
    OutboxEventRepository outboxEventRepository;

    @Autowired
    JwtService jwtService;

    private static final String PASSWORD = "Test1234!";



    private SignUpRequestDto signUpRequest(String email) {
        SignUpRequestDto request = new SignUpRequestDto();
        request.setName("Anna");
        request.setEmail(email);
        request.setRole(UserRole.AGENT);
        request.setPhoneNumber("+7" + ThreadLocalRandom.current().nextLong(9_000_000_000L, 9_999_999_999L));
        request.setPassword(PASSWORD);
        return request;
    }

    @Test
    void signUpWritesUserRegisteredToOutbox() {
        String email = "anna-" + UUID.randomUUID() + "@example.com";
        authService.signUp(signUpRequest(email));

        String userId = userRepository.findByEmail(email).getId().toString();

        assertThat(outboxEventRepository.findAll())
                .anySatisfy(event -> {
                    assertThat(event.getEventType()).isEqualTo(EventContract.USER_REGISTERED);
                    assertThat(event.getAggregateId()).isEqualTo(userId);
                });
    }

    @Test
    void signInReturnsTokenWithUserClaims() {
        String email = "anna-" + UUID.randomUUID() + "@example.com";
        authService.signUp(signUpRequest(email));
        User user = userRepository.findByEmail(email);
        user.setEmailVerified(true);
        userRepository.save(user);

        SignInRequestDto signInRequestDto = new SignInRequestDto();
        signInRequestDto.setEmail(email);
        signInRequestDto.setPassword(PASSWORD);

        AuthResponseDto response = authService.signIn(signInRequestDto);
        UUID id = jwtService.extractUserId(response.getAccessToken());
        String emailExtracted = jwtService.extractEmail(response.getAccessToken());
        String role = jwtService.extractRole(response.getAccessToken());

        assertThat(id).isEqualTo(user.getId());
        assertThat(emailExtracted).isEqualTo(email);
        assertThat(role).isEqualTo("AGENT");
    }

    @Test
    void signInRejectsUnverifiedEmail() {
        String email = "anna-" + UUID.randomUUID() + "@example.com";
        authService.signUp(signUpRequest(email));
        SignInRequestDto signInRequestDto = new SignInRequestDto();
        signInRequestDto.setEmail(email);
        signInRequestDto.setPassword(PASSWORD);
        assertThatThrownBy(() -> authService.signIn(signInRequestDto))
        .isInstanceOf(IllegalStateException.class);
    }
}
