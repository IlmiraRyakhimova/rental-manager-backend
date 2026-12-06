package com.rental.auth.jwt;

import java.security.Principal;
import java.util.UUID;

public record AuthUser (UUID id, String email, String role) implements Principal {
    @Override
    public String getName() {
        return email;
    }
}
