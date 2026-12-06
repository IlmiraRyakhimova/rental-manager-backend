package com.rental.events;

public record UserRegistered(String userId, String email, String name, String verificationLink, String phoneNumber, String role) {}

