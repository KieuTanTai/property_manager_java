package com.example.premise.application.usecase;

import com.example.premise.model.ProductBusinessTypeModel;
import com.example.premise.model.WhitelistProductModel;
import java.util.List;
import java.util.UUID;

public interface ProductUseCase {
    List<WhitelistProductModel> getProducts();

    WhitelistProductModel getProduct(UUID id);

    WhitelistProductModel createProduct(String name, String description);

    WhitelistProductModel createProductForBusinessType(String name, String description, UUID businessTypeId);

    WhitelistProductModel updateProduct(UUID id, String name, String description);

    void deleteProduct(UUID id);

    List<WhitelistProductModel> getProductsForBusinessType(UUID businessTypeId);

    ProductBusinessTypeModel assignBusinessTypeToProduct(UUID productId, UUID businessTypeId);

    void removeBusinessTypeFromProduct(UUID productId, UUID businessTypeId);
}
