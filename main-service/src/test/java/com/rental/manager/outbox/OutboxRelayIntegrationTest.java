package com.rental.manager.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rental.events.EventContract;
import com.rental.events.UserRegistered;
import com.rental.manager.IntegrationTestBase;
import com.rental.manager.dto.requestdto.SignUpRequestDto;
import com.rental.manager.entities.enums.UserRole;
import com.rental.manager.repository.UserRepository;
import com.rental.manager.security.auth.AuthService;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.test.utils.KafkaTestUtils;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;


class OutboxRelayIntegrationTest extends IntegrationTestBase {
    @Autowired
    AuthService authService;

    @Autowired
    UserRepository userRepository;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    ConsumerFactory<String, String> consumerFactory;

    @Test
    void signUpPublishesUserRegisteredEvent() throws Exception {

        SignUpRequestDto request = new SignUpRequestDto();
        request.setName("Anna");
        request.setEmail("anna@gmail.com");
        request.setPhoneNumber("+79000000000");
        request.setRole(UserRole.AGENT);
        request.setPassword("test1");


        authService.signUp(request);
        UUID userId = userRepository.findByEmail("anna@gmail.com").getId();

        Properties props = new Properties();
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        try (Consumer<String, String> consumer =
                     consumerFactory.createConsumer("test-user-events-reader", null, null, props)) {
            consumer.subscribe(List.of(EventContract.USER_EVENTS_TOPIC));
            ConsumerRecord<String, String> record =
                    KafkaTestUtils.getSingleRecord(consumer, EventContract.USER_EVENTS_TOPIC, Duration.ofSeconds(10));


            assertThat(record.key()).isEqualTo(userId.toString());

            String eventType = new String(record.headers().lastHeader(EventContract.EVENT_TYPE_HEADER).value(), StandardCharsets.UTF_8);
            assertThat(eventType).isEqualTo(EventContract.USER_REGISTERED);

            assertThat(record.headers().lastHeader(EventContract.MESSAGE_ID_HEADER)).isNotNull();

            UserRegistered event = objectMapper.readValue(record.value(), UserRegistered.class);
            assertThat(event.userId()).isEqualTo(userId.toString());
            assertThat(event.email()).isEqualTo("anna@gmail.com");
            assertThat(event.verificationLink()).startsWith("http://test-frontend/auth/verify?token=");
        }

    }


}
