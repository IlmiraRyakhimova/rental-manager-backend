package com.rental.events;

public record OwnerAccountCreated(String userId, String email, String name, String setPasswordLink, String phoneNumber) {
}
