package com.example.premise.presentation.controller;

import com.example.premise.application.usecase.BusinessTypeUseCase;
import com.example.premise.model.BusinessTypeModel;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.example.premise.presentation.PremiseRecords.*;

@RestController
@RequestMapping("/api/BusinessType")
public class BusinessTypeController {
    private final BusinessTypeUseCase service;

    public BusinessTypeController(BusinessTypeUseCase service) {
        this.service = service;
    }

    @GetMapping
    public List<BusinessTypeResponse> getAll() {
        return service.getBusinessTypes().stream().map(BusinessTypeResponse::from).toList();
    }

    @PostMapping
    public ResponseEntity<BusinessTypeResponse> create(@Valid @RequestBody BusinessTypeRequest request) {
        BusinessTypeModel created = service.createBusinessType(request.businessTypeName(),
                request.businessTypeDescription(),
                request.businessTypeIsActive() == null || request.businessTypeIsActive());
        return ResponseEntity.status(HttpStatus.CREATED).body(BusinessTypeResponse.from(created));
    }

    @PutMapping("/{id}")
    public BusinessTypeResponse update(@PathVariable UUID id,
            @Valid @RequestBody BusinessTypeRequest request) {
        return BusinessTypeResponse.from(service.updateBusinessType(id, request.businessTypeName(),
                request.businessTypeDescription(),
                request.businessTypeIsActive() == null || request.businessTypeIsActive()));
    }

    @PatchMapping("/{id}/active")
    public BusinessTypeResponse setActive(@PathVariable UUID id, @RequestBody boolean isActive) {
        return BusinessTypeResponse.from(service.setBusinessTypeActive(id, isActive));
    }
}
