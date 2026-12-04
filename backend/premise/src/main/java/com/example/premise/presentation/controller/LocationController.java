package com.example.premise.presentation.controller;

import com.example.premise.application.usecase.LocationUseCase;
import com.example.premise.model.LocationModel;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.example.premise.presentation.PremiseRecords.*;

@RestController
@RequestMapping("/api/Location")
public class LocationController {
    private final LocationUseCase service;

    public LocationController(LocationUseCase service) {
        this.service = service;
    }

    @GetMapping
    public List<LocationResponse> getAll() {
        return service.getLocations().stream().map(LocationResponse::from).toList();
    }

    @GetMapping("/{id}")
    public LocationResponse getById(@PathVariable UUID id) {
        return LocationResponse.from(service.getLocation(id));
    }

    @PostMapping
    public ResponseEntity<LocationResponse> create(@Valid @RequestBody LocationRequest request) {
        LocationModel created = service.createLocation(request.locationAddress());
        return ResponseEntity.created(URI.create("/api/Location/" + created.getLocationId()))
                .body(LocationResponse.from(created));
    }

    @PutMapping("/{id}")
    public LocationResponse update(@PathVariable UUID id, @Valid @RequestBody LocationRequest request) {
        return LocationResponse.from(service.updateLocation(id, request.locationAddress()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.deleteLocation(id);
        return ResponseEntity.noContent().build();
    }
}
