package com.rental.auth.dto;


import com.rental.auth.validation.ValidPassword;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class PasswordResetRequestDto {

    @NotBlank
    private String token;

    @NotBlank
    @ValidPassword
    private String newPassword;
}
