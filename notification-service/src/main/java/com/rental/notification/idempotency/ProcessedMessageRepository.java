package com.rental.notification.idempotency;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProcessedMessageRepository extends JpaRepository<ProcessedMessage, String> {


    @Modifying
    @Query(value = """
            INSERT INTO processed_messages (message_id, processed_at)
            VALUES (:messageId, now())
            ON CONFLICT (message_id) DO NOTHING
            """, nativeQuery = true)
    int markProcessed(@Param("messageId") String messageId);
}