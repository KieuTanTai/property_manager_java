package com.example.premise.presentation;

import com.example.premise.model.BusinessTypeModel;
import com.example.premise.model.LocationModel;
import com.example.premise.model.PremiseMediaModel;
import com.example.premise.model.PremiseModel;
import com.example.premise.model.WhitelistProductModel;
import com.example.shared.model.helper.ImageDataUriGuard;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public final class PremiseRecords {
    private PremiseRecords() {
    }

    public record LocationRequest(
            @NotBlank @Size(max = 255) String locationAddress) {
    }

    public record LocationResponse(
            UUID locationId, String locationAddress, LocalDateTime locationCreatedAt,
            LocalDateTime locationUpdatedAt) {
        public static LocationResponse from(LocationModel location) {
            return new LocationResponse(location.getLocationId(), location.getLocationAddress(),
                    location.getLocationCreatedAt(), location.getLocationUpdatedAt());
        }
    }

    public record BusinessTypeRequest(
            @NotBlank @Size(max = 50) String businessTypeName,
            @Size(max = 255) String businessTypeDescription,
            Boolean businessTypeIsActive) {
    }

    public record BusinessTypeResponse(
            UUID businessTypeId, String businessTypeName, String businessTypeDescription,
            boolean businessTypeIsActive, LocalDateTime businessTypeCreatedAt,
            LocalDateTime businessTypeUpdatedAt) {
        public static BusinessTypeResponse from(BusinessTypeModel type) {
            return new BusinessTypeResponse(type.getBusinessTypeId(), type.getBusinessTypeName(),
                    type.getBusinessTypeDescription(), type.isBusinessTypeIsActive(),
                    type.getBusinessTypeCreatedAt(), type.getBusinessTypeUpdatedAt());
        }
    }

    public record PremiseRequest(
            @NotBlank @Size(max = 50) String premiseName,
            @NotNull UUID premiseLocationId,
            String premiseStatus,
            int premisePosition,
            int premiseFloor,
            @NotBlank @Size(max = 10) @Pattern(regexp = "^[0-9]+(?:\\.[0-9]+)?$")
                    String premiseArea,
            @Size(max = 100) String premiseDescription,
            @NotNull @DecimalMin("0.00") @Digits(integer = 16, fraction = 2) BigDecimal premiseBasePrice) {
        public PremiseRequest {
            if (premiseStatus == null) {
                premiseStatus = "Reserved";
            }
            if (premiseBasePrice == null) {
                premiseBasePrice = BigDecimal.ZERO;
            }
        }
    }

    public record PremiseResponse(
            UUID premiseId, String premiseName, UUID premiseLocationId, String premiseStatus,
            int premisePosition, int premiseFloor, String premiseArea, String premiseDescription,
            BigDecimal premiseBasePrice, LocalDateTime premiseCreatedAt, LocalDateTime premiseUpdatedAt) {
        public static PremiseResponse from(PremiseModel premise) {
            return new PremiseResponse(premise.getPremiseId(), premise.getPremiseName(),
                    premise.getPremiseLocationId(), premise.getPremiseStatus().toValue(), premise.getPremisePosition(),
                    premise.getPremiseFloor(), premise.getPremiseArea(), premise.getPremiseDescription(),
                    premise.getPremiseBasePrice(),
                    premise.getPremiseCreatedAt(), premise.getPremiseUpdatedAt());
        }
    }

    public record ContractPremiseSyncRequest(
            @NotNull UUID contractId, @NotEmpty List<@NotNull UUID> premiseIds) {
    }

    public record ContractPremiseSyncResponse(BigDecimal totalBasePrice) {
    }

    public record CursorPage<T>(List<T> items, UUID nextCursor, boolean isHasMore) {
    }

    public record PremiseImageRequest(
            @NotBlank @Size(max = ImageDataUriGuard.STANDARD_MAX_ENCODED_CHARACTERS) String imageUrl) {
    }

    public record PremiseImageResponse(
            Integer imageId, UUID premiseId, String imageUrl,
            LocalDateTime createdAt, LocalDateTime updatedAt) {
        public static PremiseImageResponse from(PremiseMediaModel image) {
            return new PremiseImageResponse(image.getPremiseMediaId(), image.getPremiseMediaPremiseId(),
                    image.getPremiseMediaImageUrl(), image.getPremiseMediaCreatedAt(),
                    image.getPremiseMediaUpdatedAt());
        }
    }

    public record BusinessTypeAssignmentRequest(@NotNull UUID businessTypeId) {
    }

    public record BusinessTypeAssignmentResponse(
            UUID premiseId, UUID businessTypeId, LocalDateTime assignedAt) {
    }

    public record ProductRequest(
            @NotBlank @Size(max = 100) String productName,
            @Size(max = 255) String productDescription) {
    }

    public record ProductForBusinessTypeRequest(
            @NotBlank @Size(max = 100) String productName,
            @Size(max = 255) String productDescription,
            @NotNull UUID businessTypeId) {
    }

    public record ProductResponse(
            UUID productId, String productName, String productDescription,
            LocalDateTime productCreatedAt, LocalDateTime productUpdatedAt) {
        public static ProductResponse from(WhitelistProductModel product) {
            return new ProductResponse(product.getWhitelistProductId(), product.getWhitelistProductName(),
                    product.getWhitelistProductDescription(), product.getWhitelistProductCreatedAt(),
                    product.getWhitelistProductUpdatedAt());
        }
    }

    public record ProductBusinessTypeResponse(
            UUID businessTypeId, String name, String description, boolean isActive) {
        public static ProductBusinessTypeResponse from(BusinessTypeModel type) {
            return new ProductBusinessTypeResponse(type.getBusinessTypeId(), type.getBusinessTypeName(),
                    type.getBusinessTypeDescription(), type.isBusinessTypeIsActive());
        }
    }

    public record ProductBusinessTypeAssignmentResponse(
            UUID productId, UUID businessTypeId, LocalDateTime assignedAt) {
    }

    public record PremiseDetailsResponse(
            PremiseResponse premise, LocationResponse location,
            List<PremiseImageResponse> images, List<PremiseBusinessTypeResponse> businessTypes) {
    }

    public record PremiseBusinessTypeResponse(
            UUID businessTypeId, String name, String description, boolean isActive) {
        public static PremiseBusinessTypeResponse from(BusinessTypeModel type) {
            return new PremiseBusinessTypeResponse(type.getBusinessTypeId(), type.getBusinessTypeName(),
                    type.getBusinessTypeDescription(), type.isBusinessTypeIsActive());
        }
    }

    public record PremiseBusinessTypeAssignmentResponse(
            UUID premiseId, UUID businessTypeId, LocalDateTime assignedAt) {
    }
}
