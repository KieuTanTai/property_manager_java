package com.example.contract.presentation.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ConsultationRequest(
        @NotBlank @Size(max = 100) @Pattern(regexp = "^[^\\d]*$") String name,
        @NotBlank @Size(max = 20) String phone,
        @Email @NotBlank @Size(max = 255) String senderEmail,
        @Size(max = 100) String premiseName,
        @Size(max = 2000) String message) {
}
