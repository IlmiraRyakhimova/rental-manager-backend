package com.rental.manager.outbox;

import com.rental.events.EventContract;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxRelay {


    private final OutboxEventRepository repository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:1000}")
    @Transactional
    public void publishPending() {
        List<OutboxEvent> batch = repository.findTop100BySentAtIsNullOrderByCreatedAtAsc();

        for (OutboxEvent event : batch) {
            try {
                String topic = event.getAggregateType().toLowerCase() + "-events";
                ProducerRecord<String, String> record =
                        new ProducerRecord<>(topic, event.getAggregateId(), event.getPayload());

                record.headers().add(EventContract.MESSAGE_ID_HEADER,
                        event.getId().toString().getBytes(StandardCharsets.UTF_8));
                record.headers().add(EventContract.EVENT_TYPE_HEADER,
                        event.getEventType().getBytes(StandardCharsets.UTF_8));
                kafkaTemplate.send(record).get(10, TimeUnit.SECONDS);
                event.markSent();

                log.info("Outbox-событие {} отправлено в {}", event.getEventType(), topic);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.warn("Отправка outbox прервана: приложение останавливается");
                return;
            } catch (Exception e) {
                log.warn("Не удалось отправить outbox-событие {}: {}. Повторю на следующем цикле.",
                        event.getId(), e.getMessage());
                break;
            }
        }
    }
}