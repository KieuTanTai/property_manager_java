package com.example.contract.presentation.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ContactRequest(
        @Email @NotBlank @Size(max = 255) @JsonAlias("contactInfoEmail") String email,
        @NotBlank @Size(max = 20) @JsonAlias("contactInfoPhone") String phone,
        @NotBlank @Size(max = 255) @JsonAlias("contactInfoAddress") String address,
        @Size(max = 255) @JsonAlias("contactSocialLink") String socialLink) {
}
