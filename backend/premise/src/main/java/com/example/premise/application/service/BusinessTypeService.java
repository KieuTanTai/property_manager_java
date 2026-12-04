package com.example.premise.application.service;

import com.example.premise.application.usecase.BusinessTypeUseCase;
import com.example.premise.model.BusinessTypeModel;
import com.example.premise.model.PremiseBusinessTypeModel;
import com.example.premise.model.ProductBusinessTypeModel;
import com.example.premise.repository.BusinessTypeRepository;
import com.example.premise.repository.PremiseBusinessTypeRepository;
import com.example.premise.repository.PremiseRepository;
import com.example.premise.repository.ProductBusinessTypeRepository;
import com.example.premise.repository.WhitelistProductRepository;
import com.example.shared.model.helper.ModelFieldGuard;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.example.premise.application.service.PremiseServiceSupport.*;

@Service
public class BusinessTypeService implements BusinessTypeUseCase {
    private final BusinessTypeRepository businessTypes;
    private final PremiseBusinessTypeRepository premiseBusinessTypes;
    private final ProductBusinessTypeRepository productBusinessTypes;
    private final PremiseRepository premises;
    private final WhitelistProductRepository products;

    public BusinessTypeService(BusinessTypeRepository businessTypes,
            PremiseBusinessTypeRepository premiseBusinessTypes,
            ProductBusinessTypeRepository productBusinessTypes,
            PremiseRepository premises, WhitelistProductRepository products) {
        this.businessTypes = businessTypes;
        this.premiseBusinessTypes = premiseBusinessTypes;
        this.productBusinessTypes = productBusinessTypes;
        this.premises = premises;
        this.products = products;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusinessTypeModel> getBusinessTypes() {
        return businessTypes.findAll();
    }

    @Override
    @Transactional
    public BusinessTypeModel createBusinessType(String name, String description, boolean active) {
        String cleanName = ModelFieldGuard.required(name, 50, "Business type name");
        if (businessTypes.existsByBusinessTypeName(cleanName)) {
            throw conflict("Business type already exists: " + cleanName + ".");
        }
        return businessTypes.save(new BusinessTypeModel(cleanName,
                optionalText(description, 255, "Business type description"), active));
    }

    @Override
    @Transactional
    public BusinessTypeModel updateBusinessType(UUID id, String name, String description, boolean active) {
        BusinessTypeModel type = getBusinessType(id);
        String cleanName = ModelFieldGuard.required(name, 50, "Business type name");
        if (!type.getBusinessTypeName().equals(cleanName)
                && businessTypes.existsByBusinessTypeNameAndBusinessTypeIdNot(cleanName, id)) {
            throw conflict("Business type already exists: " + cleanName + ".");
        }
        type.update(cleanName, optionalText(description, 255, "Business type description"), active);
        return type;
    }

    @Override
    @Transactional
    public BusinessTypeModel setBusinessTypeActive(UUID id, boolean active) {
        BusinessTypeModel type = getBusinessType(id);
        type.setBusinessTypeIsActive(active);
        return type;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusinessTypeModel> getBusinessTypesForPremise(UUID premiseId) {
        requireId(premiseId, "Premise id is required.");
        if (!premises.existsById(premiseId)) {
            throw notFound("Premise not found: " + premiseId + ".");
        }
        List<PremiseBusinessTypeModel> assignments = premiseBusinessTypes.findAllByIdPremiseId(premiseId);
        return assignments.isEmpty() ? List.of() : businessTypes.findAllById(assignments.stream()
                .map(assignment -> assignment.getId().getBusinessTypeId()).toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusinessTypeModel> getBusinessTypesForProduct(UUID productId) {
        requireId(productId, "Product id is required.");
        if (!products.existsById(productId)) {
            throw notFound("Product not found: " + productId + ".");
        }
        List<ProductBusinessTypeModel> assignments = productBusinessTypes.findAllByIdProductId(productId);
        return assignments.isEmpty() ? List.of() : businessTypes.findAllById(assignments.stream()
                .map(assignment -> assignment.getId().getBusinessTypeId()).toList());
    }

    private BusinessTypeModel getBusinessType(UUID id) {
        requireId(id, "Business type id is required.");
        return businessTypes.findById(id)
                .orElseThrow(() -> notFound("Business type not found: " + id + "."));
    }
}
