package com.rental.notification.handler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rental.events.*;
import com.rental.notification.email.EmailSender;
import com.rental.notification.idempotency.ProcessedMessageRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@AllArgsConstructor
@Slf4j
public class NotificationEventHandler {

    private final ProcessedMessageRepository processedMessageRepository;
    private final EmailSender emailSender;
    private final ObjectMapper objectMapper;

    @Transactional
    public void handle(String messageId, String eventType, String payload) {
        if (processedMessageRepository.markProcessed(messageId) == 0) {
            log.info("Сообщение {} является дублем, оно уже обработано, пропускаю", messageId);
            return;
        }
        switch (eventType) {
            case EventContract.USER_REGISTERED -> onUserRegistered(read(payload, UserRegistered.class));
            case EventContract.PASSWORD_RESET_REQUESTED -> onPasswordResetEvent(read(payload, PasswordResetRequested.class));
            case EventContract.OWNER_ACCOUNT_CREATED -> onOwnerAccountCreated(read(payload, OwnerAccountCreated.class));
            case EventContract.BOOKING_CONFIRMED -> onBookingConfirmed(read(payload, BookingConfirmed.class));
            default -> log.warn("Неизвестный тип события: {}", eventType);

        }
    }

    private <T> T read(String payload, Class<T> type) {
        try {
            return objectMapper.readValue(payload, type);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Не удалось разобрать событие " + type.getSimpleName(), e);
        }
    }


    private void onUserRegistered(UserRegistered event) {
        String subject = "Подтверждение email";
        String message = "Здравствуйте, %s! Нажмите на кнопку ниже, чтобы подтвердить email:".formatted(event.name());
        emailSender.sendWithAction(event.email(), subject, message, event.verificationLink(), "Подтвердить email");
    }

    private void onPasswordResetEvent(PasswordResetRequested event) {
        String subject = "Сброс пароля";
        String message = "Нажмите на кнопку ниже, чтобы сбросить пароль:";
        emailSender.sendWithAction(event.email(), subject, message, event.resetLink(), "Сбросить пароль");
    }

    private void onOwnerAccountCreated(OwnerAccountCreated event) {
        String subject = "Для вас создан аккаунт собственника апартаментов";
        String message = "Для вас создан аккаунт собственника, задайте пароль по ссылке";
        emailSender.sendWithAction(event.email(), subject, message, event.setPasswordLink(), "Задать пароль");
    }

    private void onBookingConfirmed(BookingConfirmed event) {
        String subjectGuest = "Информация о вашем бронировании";
        String messageGuest = """
        Здравствуйте, %s!<br><br>
        Спасибо за бронирование апартаментов!<br><br>
        <strong>Детали вашего бронирования:</strong><br>
        Код бронирования: %s<br>
        Дата заезда: %s<br>
        Дата выезда: %s<br>
        Сумма бронирования: %s THB<br><br>
        """.formatted(event.guestName(), event.bookingCode(), event.checkIn(), event.checkOut(), event.price());

        String subjectOwner = "Новое бронирование ваших апартаментов";
        String messageOwner = """
        Здравствуйте, %s!<br><br>
        У вас новое бронирование апартаментов!<br><br>
        <strong>Детали бронирования:</strong><br>
        Гость: %s<br>
        Код бронирования: %s<br>
        Дата заезда: %s<br>
        Дата выезда: %s<br>
        Сумма бронирования: %s THB<br><br>
        """.formatted(event.ownerName(), event.guestName(), event.bookingCode(), event.checkIn(), event.checkOut(), event.price());

        if (event.ownerEmail() != null && !event.ownerEmail().isBlank()) {
            emailSender.sendPlain(event.ownerEmail(), subjectOwner, messageOwner);
        }

        if(event.guestEmail() != null && !event.guestEmail().isBlank()) {
            emailSender.sendPlain(event.guestEmail(), subjectGuest, messageGuest);
        }
    }

}
