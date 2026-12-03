package com.rental.events;

public final class EventContract {

    private EventContract() {
    }

    public static final String USER_EVENTS_TOPIC = "user-events";
    public static final String BOOKING_EVENTS_TOPIC = "booking-events";

    public static final String USER_AGGREGATE = "User";
    public static final String BOOKING_AGGREGATE = "Booking";

    public static final String MESSAGE_ID_HEADER = "message-id";
    public static final String EVENT_TYPE_HEADER = "event-type";

    public static final String USER_REGISTERED = "UserRegistered";
    public static final String PASSWORD_RESET_REQUESTED = "PasswordResetRequested";
    public static final String OWNER_ACCOUNT_CREATED = "OwnerAccountCreated";
    public static final String BOOKING_CONFIRMED = "BookingConfirmed";
}
