package com.example.premise.application.usecase;

import com.example.premise.model.BusinessTypeModel;
import com.example.premise.model.PremiseBusinessTypeModel;
import com.example.premise.model.PremiseMediaModel;
import com.example.premise.model.PremiseModel;
import com.example.shared.enums.EPremiseStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface PremiseUseCase {
    List<PremiseModel> getPremises();

    PremiseModel getPremise(UUID id);

    PremiseModel getPremiseByName(String name);

    List<PremiseModel> getPremisesByFloor(int floor);

    List<PremiseModel> getPremisesByLocation(UUID locationId);

    PremisePage getPremisePage(UUID cursor, int pageSize, EPremiseStatus status, String name);

    PremiseDetails getPremiseDetails(UUID id);

    PremiseModel createPremise(String name, UUID locationId, EPremiseStatus status, int position,
            int floor, String area, String description, BigDecimal basePrice);

    PremiseModel updatePremise(UUID id, String name, UUID locationId, EPremiseStatus status,
            int position, int floor, String area, String description, BigDecimal basePrice);

    void deletePremise(UUID id);

    PremiseMediaModel addImage(UUID premiseId, String imageUrl);

    PremiseMediaModel updateImage(UUID premiseId, int imageId, String imageUrl);

    void deleteImage(UUID premiseId, int imageId);

    List<PremiseMediaModel> getImages(UUID premiseId);

    PremiseBusinessTypeModel assignBusinessType(UUID premiseId, UUID businessTypeId);

    void removeBusinessTypeFromPremise(UUID premiseId, UUID businessTypeId);

    void releaseContractPremises(UUID contractId);

    BigDecimal assignContractPremises(UUID contractId, List<UUID> premiseIds);

    List<PremiseModel> getPremisesByContractId(UUID contractId);

    void setContractPremisesStatus(UUID contractId, EPremiseStatus status);

    record PremisePage(List<PremiseModel> items, UUID nextCursor, boolean isHasMore) {
    }

    record PremiseDetails(PremiseModel premise, com.example.premise.model.LocationModel location,
            List<PremiseMediaModel> images, List<BusinessTypeModel> businessTypes) {
    }
}
