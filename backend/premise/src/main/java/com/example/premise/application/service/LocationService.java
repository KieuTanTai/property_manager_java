package com.example.premise.application.service;

import com.example.premise.application.usecase.LocationUseCase;
import com.example.premise.model.LocationModel;
import com.example.premise.repository.LocationRepository;
import com.example.premise.repository.PremiseRepository;
import com.example.shared.model.helper.ModelFieldGuard;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.example.premise.application.service.PremiseServiceSupport.*;

@Service
public class LocationService implements LocationUseCase {
    private final LocationRepository locations;
    private final PremiseRepository premises;

    public LocationService(LocationRepository locations, PremiseRepository premises) {
        this.locations = locations;
        this.premises = premises;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LocationModel> getLocations() {
        List<LocationModel> result = locations.findAll();
        if (result.isEmpty()) {
            throw notFound("No locations found.");
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public LocationModel getLocation(UUID id) {
        requireId(id, "Location id is required.");
        return locations.findById(id).orElseThrow(() -> notFound("Location not found: " + id + "."));
    }

    @Override
    @Transactional
    public LocationModel createLocation(String address) {
        return locations.save(new LocationModel(ModelFieldGuard.required(address, 255, "Location address")));
    }

    @Override
    @Transactional
    public LocationModel updateLocation(UUID id, String address) {
        LocationModel location = getLocation(id);
        location.setLocationAddress(ModelFieldGuard.required(address, 255, "Location address"));
        return location;
    }

    @Override
    @Transactional
    public void deleteLocation(UUID id) {
        LocationModel location = getLocation(id);
        if (premises.existsByPremiseLocationId(id)) {
            throw conflict("Cannot delete a location while it is assigned to a premise.");
        }
        location.markDeleted();
    }
}
