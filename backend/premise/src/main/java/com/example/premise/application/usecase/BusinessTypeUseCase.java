package com.example.premise.application.usecase;

import com.example.premise.model.BusinessTypeModel;
import java.util.List;
import java.util.UUID;

public interface BusinessTypeUseCase {
    List<BusinessTypeModel> getBusinessTypes();

    BusinessTypeModel createBusinessType(String name, String description, boolean active);

    BusinessTypeModel updateBusinessType(UUID id, String name, String description, boolean active);

    BusinessTypeModel setBusinessTypeActive(UUID id, boolean active);

    List<BusinessTypeModel> getBusinessTypesForPremise(UUID premiseId);

    List<BusinessTypeModel> getBusinessTypesForProduct(UUID productId);
}
