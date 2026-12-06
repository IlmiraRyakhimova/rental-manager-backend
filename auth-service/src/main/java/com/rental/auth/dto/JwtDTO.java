package com.rental.auth.dto;

import lombok.Data;

@Data
public class JwtDTO {
    private String token;
    private String refreshToken;

}
