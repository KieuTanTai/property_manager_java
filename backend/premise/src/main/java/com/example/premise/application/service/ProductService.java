package com.example.premise.application.service;

import com.example.premise.application.usecase.ProductUseCase;
import com.example.premise.model.BusinessTypeModel;
import com.example.premise.model.ProductBusinessTypeId;
import com.example.premise.model.ProductBusinessTypeModel;
import com.example.premise.model.WhitelistProductModel;
import com.example.premise.repository.BusinessTypeRepository;
import com.example.premise.repository.ProductBusinessTypeRepository;
import com.example.premise.repository.WhitelistProductRepository;
import com.example.shared.model.helper.ModelFieldGuard;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.example.premise.application.service.PremiseServiceSupport.*;

@Service
public class ProductService implements ProductUseCase {
    private final WhitelistProductRepository products;
    private final BusinessTypeRepository businessTypes;
    private final ProductBusinessTypeRepository productBusinessTypes;

    public ProductService(WhitelistProductRepository products,
            BusinessTypeRepository businessTypes, ProductBusinessTypeRepository productBusinessTypes) {
        this.products = products;
        this.businessTypes = businessTypes;
        this.productBusinessTypes = productBusinessTypes;
    }

    @Override
    @Transactional(readOnly = true)
    public List<WhitelistProductModel> getProducts() {
        List<WhitelistProductModel> result = products.findAll();
        if (result.isEmpty()) {
            throw notFound("No products found.");
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public WhitelistProductModel getProduct(UUID id) {
        requireId(id, "Product id is required.");
        return products.findById(id).orElseThrow(() -> notFound("Product not found: " + id + "."));
    }

    @Override
    @Transactional
    public WhitelistProductModel createProduct(String name, String description) {
        return products.save(new WhitelistProductModel(
                ModelFieldGuard.required(name, 100, "Product name"),
                optionalText(description, 255, "Product description")));
    }

    @Override
    @Transactional
    public WhitelistProductModel createProductForBusinessType(String name, String description, UUID businessTypeId) {
        requireId(businessTypeId, "Business type id is required.");
        ensureBusinessTypeExists(businessTypeId);
        WhitelistProductModel product = products.save(new WhitelistProductModel(
                ModelFieldGuard.required(name, 100, "Product name"),
                optionalText(description, 255, "Product description")));
        productBusinessTypes.save(new ProductBusinessTypeModel(
                new ProductBusinessTypeId(product.getWhitelistProductId(), businessTypeId)));
        return product;
    }

    @Override
    @Transactional
    public WhitelistProductModel updateProduct(UUID id, String name, String description) {
        WhitelistProductModel product = getProduct(id);
        product.update(ModelFieldGuard.required(name, 100, "Product name"),
                optionalText(description, 255, "Product description"));
        return product;
    }

    @Override
    @Transactional
    public void deleteProduct(UUID id) {
        WhitelistProductModel product = getProduct(id);
        productBusinessTypes.deleteAll(productBusinessTypes.findAllByIdProductId(id));
        product.markDeleted();
    }

    @Override
    @Transactional(readOnly = true)
    public List<WhitelistProductModel> getProductsForBusinessType(UUID businessTypeId) {
        requireId(businessTypeId, "Business type id is required.");
        ensureBusinessTypeExists(businessTypeId);
        List<UUID> productIds = productBusinessTypes.findAllByIdBusinessTypeId(businessTypeId)
                .stream().map(assignment -> assignment.getId().getProductId()).toList();
        return products.findAllById(productIds);
    }

    @Override
    @Transactional
    public ProductBusinessTypeModel assignBusinessTypeToProduct(UUID productId, UUID businessTypeId) {
        ensureProductExists(productId);
        requireId(businessTypeId, "Business type id is required.");
        ensureBusinessTypeExists(businessTypeId);
        ProductBusinessTypeId id = new ProductBusinessTypeId(productId, businessTypeId);
        if (productBusinessTypes.existsById(id)) {
            throw conflict("Business type is already assigned to this product.");
        }
        return productBusinessTypes.save(new ProductBusinessTypeModel(id));
    }

    @Override
    @Transactional
    public void removeBusinessTypeFromProduct(UUID productId, UUID businessTypeId) {
        ensureProductExists(productId);
        requireId(businessTypeId, "Business type id is required.");
        ProductBusinessTypeId id = new ProductBusinessTypeId(productId, businessTypeId);
        if (!productBusinessTypes.existsById(id)) {
            throw notFound("Business type is not assigned to this product.");
        }
        productBusinessTypes.deleteById(id);
    }

    private void ensureBusinessTypeExists(UUID id) {
        if (!businessTypes.existsById(id)) {
            throw notFound("Business type not found: " + id + ".");
        }
    }

    private void ensureProductExists(UUID id) {
        requireId(id, "Product id is required.");
        if (!products.existsById(id)) {
            throw notFound("Product not found: " + id + ".");
        }
    }
}
