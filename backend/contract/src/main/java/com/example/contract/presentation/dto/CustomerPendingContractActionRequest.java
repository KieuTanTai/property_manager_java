package com.example.contract.presentation.dto;

import jakarta.validation.constraints.NotBlank;

public record CustomerPendingContractActionRequest(@NotBlank String action) { }
