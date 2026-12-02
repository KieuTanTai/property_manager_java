package com.example.premise.repository;

import com.example.premise.model.ProductBusinessTypeId;
import com.example.premise.model.ProductBusinessTypeModel;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductBusinessTypeRepository
        extends JpaRepository<ProductBusinessTypeModel, ProductBusinessTypeId> {
    List<ProductBusinessTypeModel> findAllByIdProductId(UUID productId);

    List<ProductBusinessTypeModel> findAllByIdBusinessTypeId(UUID businessTypeId);
}
