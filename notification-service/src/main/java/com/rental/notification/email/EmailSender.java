package com.rental.notification.email;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmailSender {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String from;

    public void sendWithAction(String to, String subject, String message, String actionUrl, String buttonText) {
        String content = """
            <div style="font-family: Arial, sans-serif; max-width: 600px; margin: auto; padding: 20px; border-radius: 8px; background-color: #f7f3ec; text-align: center;">
                <h2 style="color: #1f2a44;">%s</h2>
                <div style="font-size: 16px; color: #444; text-align: left; margin: 20px 0;">%s</div>
                <a href="%s" style="display: inline-block; margin: 20px 0; padding: 12px 24px; font-size: 16px; color: #fff; background-color: #1f2a44; text-decoration: none; border-radius: 6px;">%s</a>
                <p style="font-size: 14px; color: #777;">Или скопируйте и вставьте эту ссылку в браузер:</p>
                <p style="font-size: 14px; color: #7a263a; word-break: break-all;">%s</p>
                <p style="font-size: 12px; color: #aaa; margin-top: 30px;">С уважением,<br>Елена Лозовая</p>
            </div>
            """.formatted(subject, message, actionUrl, buttonText, actionUrl);
        deliver(to, subject, content);
    }

    public void sendPlain(String to, String subject, String message) {
        String content = """
            <div style="font-family: Arial, sans-serif; max-width: 600px; margin: auto; padding: 20px; border-radius: 8px; background-color: #f7f3ec;">
                <div style="font-size: 16px; color: #444; text-align: left; margin: 20px 0;">%s</div>
                <p style="font-size: 12px; color: #aaa; margin-top: 30px;">С уважением,<br>Елена Лозовая</p>
            </div>
            """.formatted(message);
        deliver(to, subject, content);
    }

    private void deliver(String to, String subject, String htmlContent) {
        if (to == null || to.isBlank()) {
            throw new IllegalArgumentException("Не указан адрес получателя письма");
        }
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setFrom(from);
            helper.setText(htmlContent, true);
            mailSender.send(mimeMessage);
            log.info("Письмо '{}' отправлено на {}", subject, to);
        } catch (MailException | MessagingException e) {
            log.error("Ошибка отправки письма '{}' на {}: {}", subject, to, e.getMessage());
            throw new IllegalStateException("Ошибка отправки email: " + e.getMessage(), e);
        }
    }
}