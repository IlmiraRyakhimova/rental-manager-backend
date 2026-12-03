package com.rental.notification;

import com.rental.events.EventContract;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.utils.KafkaTestUtils;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class NotificationEventListenerIntegrationTest extends IntegrationTestBase {

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private ConsumerFactory<String, String> consumerFactory;



    private void send(String topic, String messageId, String eventType, String key, String json) throws Exception {
        ProducerRecord<String, String> record = new ProducerRecord<>(topic, key, json);
        record.headers().add(EventContract.MESSAGE_ID_HEADER, messageId.getBytes(StandardCharsets.UTF_8));
        record.headers().add(EventContract.EVENT_TYPE_HEADER, eventType.getBytes(StandardCharsets.UTF_8));
        kafkaTemplate.send(record).get();
    }

    @Test
    void sendsVerificationEmailOnUserRegistered() throws Exception {
        String messageId = UUID.randomUUID().toString();
        String json = """
        {"userId":"user-1","email":"anna@example.com","name":"Анна","verificationLink":"http://link"}
        """;
        send(EventContract.USER_EVENTS_TOPIC, messageId, EventContract.USER_REGISTERED, "user-1", json);
        verify(emailSender, timeout(10_000)).sendWithAction(
                eq("anna@example.com"), anyString(), anyString(), eq("http://link"), anyString());

    }

    @Test
    void ignoresDuplicateMessage() throws Exception {
        String messageId = UUID.randomUUID().toString();
        String json = """
        {"userId":"user-2","email":"maria@example.com","name":"Мария","verificationLink":"http://link"}
        """;

        send(EventContract.USER_EVENTS_TOPIC, messageId, EventContract.USER_REGISTERED, "user-2", json);
        send(EventContract.USER_EVENTS_TOPIC, messageId, EventContract.USER_REGISTERED, "user-2", json);

        verify(emailSender, after(3_000).times(1)).sendWithAction(
                eq("maria@example.com"), anyString(), anyString(), anyString(), anyString());

    }

    @Test
    void messageWithoutHeadersGoesToDlt() throws Exception {
        String json = """
        {"userId":"user-3","email":"valeria@example.com","name":"Valeria","verificationLink":"http://link"}
        """;

        kafkaTemplate.send(EventContract.USER_EVENTS_TOPIC, "user-3", json).get();

        try (Consumer<String, String> dltConsumer =
                     consumerFactory.createConsumer("test-dlt-reader", null)) {
            dltConsumer.subscribe(List.of(EventContract.USER_EVENTS_TOPIC + ".DLT"));

            ConsumerRecord<String, String> record =
                    KafkaTestUtils.getSingleRecord(dltConsumer, EventContract.USER_EVENTS_TOPIC + ".DLT", Duration.ofSeconds(15));

            assertThat(record.value()).isEqualTo(json);
            verifyNoInteractions(emailSender);
        }

    }

}