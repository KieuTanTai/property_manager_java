package com.example.premise.application.usecase;

import com.example.premise.model.LocationModel;
import java.util.List;
import java.util.UUID;

public interface LocationUseCase {
    List<LocationModel> getLocations();

    LocationModel getLocation(UUID id);

    LocationModel createLocation(String address);

    LocationModel updateLocation(UUID id, String address);

    void deleteLocation(UUID id);
}
