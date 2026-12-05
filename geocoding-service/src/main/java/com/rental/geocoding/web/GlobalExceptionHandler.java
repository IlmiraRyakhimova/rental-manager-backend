package com.rental.geocoding.web;

import com.rental.geocoding.exception.GeocodingUnavailableException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(GeocodingUnavailableException.class)
    public ResponseEntity<Map<String, Object>> handleUnavailable(GeocodingUnavailableException ex) {
        log.warn("Геокодинг недоступен: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                        "status", HttpStatus.SERVICE_UNAVAILABLE.value(),
                        "message", ex.getMessage(),
                        "timestamp", LocalDateTime.now().toString()));
    }
}
