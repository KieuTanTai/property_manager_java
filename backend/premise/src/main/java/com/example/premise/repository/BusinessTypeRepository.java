package com.example.premise.repository;

import com.example.premise.model.BusinessTypeModel;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BusinessTypeRepository extends JpaRepository<BusinessTypeModel, UUID> {
    boolean existsByBusinessTypeName(String businessTypeName);

    boolean existsByBusinessTypeNameAndBusinessTypeIdNot(String businessTypeName, UUID businessTypeId);
}
