package com.example.premise.presentation.controller;

import com.example.premise.application.usecase.BusinessTypeUseCase;
import com.example.premise.application.usecase.ProductUseCase;
import com.example.premise.model.ProductBusinessTypeModel;
import com.example.premise.model.WhitelistProductModel;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/api/Product")
public class ProductController {
    private final ProductUseCase service;
    private final BusinessTypeUseCase businessTypeService;

    public ProductController(ProductUseCase service, BusinessTypeUseCase businessTypeService) {
        this.service = service;
        this.businessTypeService = businessTypeService;
    }

    @GetMapping
    public List<ProductResponse> getAll() {
        return service.getProducts().stream().map(ProductResponse::from).toList();
    }

    @GetMapping("/{id}")
    public ProductResponse getById(@PathVariable UUID id) {
        return ProductResponse.from(service.getProduct(id));
    }

    @PostMapping
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        WhitelistProductModel created = service.createProduct(request.productName(),
                request.productDescription());
        return ResponseEntity.created(URI.create("/api/Product/" + created.getWhitelistProductId()))
                .body(ProductResponse.from(created));
    }

    @PostMapping("/with-business-type")
    public ResponseEntity<ProductResponse> createForBusinessType(
            @Valid @RequestBody ProductForBusinessTypeRequest request) {
        WhitelistProductModel created = service.createProductForBusinessType(request.productName(),
                request.productDescription(), request.businessTypeId());
        return ResponseEntity.created(URI.create("/api/Product/" + created.getWhitelistProductId()))
                .body(ProductResponse.from(created));
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable UUID id, @Valid @RequestBody ProductRequest request) {
        return ProductResponse.from(service.updateProduct(id, request.productName(),
                request.productDescription()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/by-business-type/{businessTypeId}")
    public List<ProductResponse> getByBusinessType(@PathVariable UUID businessTypeId) {
        return service.getProductsForBusinessType(businessTypeId).stream()
                .map(ProductResponse::from).toList();
    }

    @GetMapping("/{id}/business-types")
    public List<ProductBusinessTypeResponse> getBusinessTypes(@PathVariable UUID id) {
        return businessTypeService.getBusinessTypesForProduct(id).stream()
                .map(ProductBusinessTypeResponse::from).toList();
    }

    @PostMapping("/{id}/business-types")
    public ResponseEntity<ProductBusinessTypeAssignmentResponse> addBusinessType(@PathVariable UUID id,
            @Valid @RequestBody BusinessTypeAssignmentRequest request) {
        ProductBusinessTypeModel assignment = service.assignBusinessTypeToProduct(id,
                request.businessTypeId());
        return ResponseEntity.status(HttpStatus.CREATED).body(new ProductBusinessTypeAssignmentResponse(id,
                request.businessTypeId(), assignment.getAssignedAt()));
    }

    @DeleteMapping("/{id}/business-types/{businessTypeId}")
    public ResponseEntity<Void> removeBusinessType(@PathVariable UUID id,
            @PathVariable UUID businessTypeId) {
        service.removeBusinessTypeFromProduct(id, businessTypeId);
        return ResponseEntity.noContent().build();
    }
}
