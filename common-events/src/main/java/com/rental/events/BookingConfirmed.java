package com.rental.events;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BookingConfirmed(
        String bookingId,
        String bookingCode,
        LocalDate checkIn,
        LocalDate checkOut,
        BigDecimal price,
        String guestName,
        String guestEmail,
        String ownerName,
        String ownerEmail) {
}
