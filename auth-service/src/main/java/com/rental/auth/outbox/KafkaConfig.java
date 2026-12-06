package com.rental.auth.outbox;

import com.rental.events.EventContract;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic userEventsTopic() {
        return TopicBuilder.name(EventContract.USER_EVENTS_TOPIC)
                .partitions(3)
                .replicas(1)
                .build();
    }
}
