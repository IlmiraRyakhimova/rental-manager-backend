package com.rental.notification.listener;

import com.rental.events.EventContract;
import com.rental.notification.handler.NotificationEventHandler;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final NotificationEventHandler handler;

    @KafkaListener(topics = EventContract.USER_EVENTS_TOPIC)
    public void onUserEvent(ConsumerRecord<String, String> record) {
        dispatch(record);
    }

    @KafkaListener(topics = EventContract.BOOKING_EVENTS_TOPIC)
    public void onBookingEvent(ConsumerRecord<String, String> record) {
        dispatch(record);
    }

    private void dispatch(ConsumerRecord<String, String> record) {
        String messageId = header(record, EventContract.MESSAGE_ID_HEADER);
        String eventType = header(record, EventContract.EVENT_TYPE_HEADER);
        handler.handle(messageId, eventType, record.value());
    }

    private String header(ConsumerRecord<String, String> record, String name) {
        Header header = record.headers().lastHeader(name);
        if (header == null) {
            throw new IllegalArgumentException(
                    "В сообщении нет заголовка " + name + " (" + record.topic() + "-" + record.partition() + "@" + record.offset() + ")");
        }
        return new String(header.value(), StandardCharsets.UTF_8);
    }
}
