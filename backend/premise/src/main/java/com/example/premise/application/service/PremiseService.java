package com.example.premise.application.service;

import com.example.premise.application.usecase.PremiseUseCase;
import com.example.premise.infrastructure.ChatbotPremiseCacheInvalidator;
import com.example.premise.model.BusinessTypeModel;
import com.example.premise.model.LocationModel;
import com.example.premise.model.PremiseBusinessTypeId;
import com.example.premise.model.PremiseBusinessTypeModel;
import com.example.premise.model.PremiseMediaModel;
import com.example.premise.model.PremiseModel;
import com.example.premise.model.RentedPremiseModel;
import com.example.premise.model.RentedPremiseId;
import com.example.premise.repository.BusinessTypeRepository;
import com.example.premise.repository.LocationRepository;
import com.example.premise.repository.PremiseBusinessTypeRepository;
import com.example.premise.repository.PremiseMediaRepository;
import com.example.premise.repository.PremiseRepository;
import com.example.premise.repository.RentedPremiseRepository;
import com.example.shared.enums.EPremiseStatus;
import com.example.shared.model.helper.ImageDataUriGuard;
import com.example.shared.model.helper.ModelFieldGuard;
import com.example.shared.storage.CloudinaryImageStorage;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.example.premise.application.service.PremiseServiceSupport.*;

@Service
public class PremiseService implements PremiseUseCase {
    private final LocationRepository locations;
    private final PremiseRepository premises;
    private final BusinessTypeRepository businessTypes;
    private final PremiseMediaRepository images;
    private final PremiseBusinessTypeRepository premiseBusinessTypes;
    private final RentedPremiseRepository rentals;
    private final ChatbotPremiseCacheInvalidator chatbotCacheInvalidator;
    private final CloudinaryImageStorage imageStorage;

    public PremiseService(LocationRepository locations, PremiseRepository premises,
            BusinessTypeRepository businessTypes, PremiseMediaRepository images,
            PremiseBusinessTypeRepository premiseBusinessTypes, RentedPremiseRepository rentals) {
        this(locations, premises, businessTypes, images, premiseBusinessTypes, rentals, null);
    }

    public PremiseService(LocationRepository locations, PremiseRepository premises,
            BusinessTypeRepository businessTypes, PremiseMediaRepository images,
            PremiseBusinessTypeRepository premiseBusinessTypes, RentedPremiseRepository rentals,
            ChatbotPremiseCacheInvalidator chatbotCacheInvalidator) {
        this(locations, premises, businessTypes, images, premiseBusinessTypes, rentals,
                chatbotCacheInvalidator, null);
    }

    @Autowired
    public PremiseService(LocationRepository locations, PremiseRepository premises,
            BusinessTypeRepository businessTypes, PremiseMediaRepository images,
            PremiseBusinessTypeRepository premiseBusinessTypes, RentedPremiseRepository rentals,
            ChatbotPremiseCacheInvalidator chatbotCacheInvalidator, CloudinaryImageStorage imageStorage) {
        this.locations = locations;
        this.premises = premises;
        this.businessTypes = businessTypes;
        this.images = images;
        this.premiseBusinessTypes = premiseBusinessTypes;
        this.rentals = rentals;
        this.chatbotCacheInvalidator = chatbotCacheInvalidator;
        this.imageStorage = imageStorage;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional(readOnly = true)
    public void refreshChatbotPremiseCacheOnStartup() {
        refreshChatbotPremises();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PremiseModel> getPremises() {
        List<PremiseModel> result = premises.findAll();
        if (result.isEmpty()) {
            throw notFound("No premises found.");
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public PremiseModel getPremise(UUID id) {
        requireId(id, "Premise id is required.");
        return premises.findById(id).orElseThrow(() -> notFound("Premise not found: " + id + "."));
    }

    @Override
    @Transactional(readOnly = true)
    public PremiseModel getPremiseByName(String name) {
        String query = ModelFieldGuard.requireNotBlank(name, "Premise name");
        return premises.findFirstByPremiseName(query)
                .orElseThrow(() -> notFound("Premise not found by name."));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PremiseModel> getPremisesByFloor(int floor) {
        return premises.findAllByPremiseFloor(floor);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PremiseModel> getPremisesByLocation(UUID locationId) {
        requireId(locationId, "Location id is required.");
        if (!locations.existsById(locationId)) {
            throw notFound("Location not found: " + locationId + ".");
        }
        return premises.findAllByPremiseLocationId(locationId);
    }

    @Override
    @Transactional(readOnly = true)
    public PremisePage getPremisePage(UUID cursor, int pageSize, EPremiseStatus status, String name) {
        if (pageSize < 1 || pageSize == Integer.MAX_VALUE) {
            throw badRequest("Page size must be greater than 0.");
        }
        PageRequest page = PageRequest.of(0, pageSize + 1,
                Sort.by(Sort.Direction.DESC, "premiseId"));
        List<PremiseModel> rows;
        if (status != null) {
            rows = cursor == null
                    ? premises.findAllByPremiseStatus(status, page)
                    : premises.findAllByPremiseStatusAndPremiseIdLessThan(status, cursor, page);
        } else if (name != null) {
            String query = ModelFieldGuard.requireNotBlank(name, "Premise name");
            rows = cursor == null
                    ? premises.findAllByPremiseNameContaining(query, page)
                    : premises.findAllByPremiseNameContainingAndPremiseIdLessThan(query, cursor, page);
        } else {
            rows = cursor == null ? premises.findAll(page).getContent()
                    : premises.findAllByPremiseIdLessThan(cursor, page);
        }
        PremisePage result = toPage(rows, pageSize);
        if (result.items().isEmpty() && name == null) {
            throw notFound(status == null
                    ? "No premises found for the requested page."
                    : "No premises found for the requested status.");
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public PremiseDetails getPremiseDetails(UUID id) {
        PremiseModel premise = getPremise(id);
        LocationModel location = locations.findById(premise.getPremiseLocationId()).orElse(null);
        List<PremiseBusinessTypeModel> assignments = premiseBusinessTypes.findAllByIdPremiseId(id);
        List<BusinessTypeModel> types = assignments.isEmpty()
                ? List.of()
                : businessTypes.findAllById(assignments.stream()
                        .map(assignment -> assignment.getId().getBusinessTypeId()).toList());
        return new PremiseDetails(premise, location,
                images.findAllByPremiseMediaPremiseIdOrderByPremiseMediaId(id), types);
    }

    @Override
    @Transactional
    public PremiseModel createPremise(String name, UUID locationId, EPremiseStatus status, int position,
            int floor, String area, String description, BigDecimal basePrice) {
        String cleanName = ModelFieldGuard.required(name, 50, "Premise name");
        requireId(locationId, "Location id is required.");
        requireBasePrice(basePrice);
        if (status == EPremiseStatus.DELETED) {
            throw badRequest("A premise cannot be created as deleted.");
        }
        if (!locations.existsById(locationId)) {
            throw notFound("Location not found: " + locationId + ".");
        }
        PremiseModel created = premises.save(new PremiseModel(cleanName, locationId, status, position, floor,
                ModelFieldGuard.numericArea(area, "Premise area"),
                optionalText(description, 100, "Premise description"), basePrice));
        refreshChatbotPremises();
        return created;
    }

    @Override
    @Transactional
    public PremiseModel updatePremise(UUID id, String name, UUID locationId, EPremiseStatus status,
            int position, int floor, String area, String description, BigDecimal basePrice) {
        requireId(id, "Premise id is required.");
        requireBasePrice(basePrice);
        if (status == EPremiseStatus.DELETED) {
            throw badRequest("Use the delete operation to delete a premise.");
        }
        PremiseModel premise = premises.findById(id)
                .orElseThrow(() -> notFound("Premise not found: " + id + "."));
        requireId(locationId, "Location id is required.");
        if (!locations.existsById(locationId)) {
            throw notFound("Location not found: " + locationId + ".");
        }
        String cleanName = ModelFieldGuard.required(name, 50, "Premise name");
        premise.update(cleanName, locationId, status, position, floor,
                ModelFieldGuard.numericArea(area, "Premise area"),
                optionalText(description, 100, "Premise description"), basePrice);
        refreshChatbotPremises();
        return premise;
    }

    @Override
    @Transactional
    public void deletePremise(UUID id) {
        PremiseModel premise = getPremise(id);
        if (rentals.existsByPremiseId(id)) {
            throw conflict("Premise cannot be deleted while it is linked to a rental contract: " + id + ".");
        }
        premise.setPremiseStatus(EPremiseStatus.DELETED);
        refreshChatbotPremises();
    }

    @Override
    @Transactional
    public PremiseMediaModel addImage(UUID premiseId, String imageUrl) {
        ensurePremiseExists(premiseId);
        String storedUrl = imageStorage == null
                ? ImageDataUriGuard.required(imageUrl, 300 * 1024, "imageUrl")
                : imageStorage.store(imageUrl, "premises", 300 * 1024, "imageUrl");
        PremiseMediaModel image = images.save(new PremiseMediaModel(premiseId, storedUrl));
        refreshChatbotPremises();
        return image;
    }

    @Override
    @Transactional
    public PremiseMediaModel updateImage(UUID premiseId, int imageId, String imageUrl) {
        ensurePremiseExists(premiseId);
        if (imageId <= 0) {
            throw badRequest("Image id must be greater than zero.");
        }
        PremiseMediaModel image = images.findById(imageId)
                .orElseThrow(() -> notFound("Premise image not found: " + imageId + "."));
        if (!image.getPremiseMediaPremiseId().equals(premiseId)) {
            throw notFound("Premise image " + imageId + " does not belong to premise " + premiseId + ".");
        }
        String previousUrl = image.getPremiseMediaImageUrl();
        String storedUrl = imageStorage == null
                ? ImageDataUriGuard.required(imageUrl, 300 * 1024, "imageUrl")
                : imageStorage.store(imageUrl, "premises", 300 * 1024, "imageUrl");
        image.setPremiseMediaImageUrl(storedUrl);
        if (imageStorage != null && !java.util.Objects.equals(previousUrl, storedUrl)) {
            imageStorage.deleteAfterCommit(previousUrl);
        }
        refreshChatbotPremises();
        return image;
    }

    @Override
    @Transactional
    public void deleteImage(UUID premiseId, int imageId) {
        ensurePremiseExists(premiseId);
        if (imageId <= 0) {
            throw badRequest("Image id must be greater than zero.");
        }
        PremiseMediaModel image = images.findById(imageId)
                .orElseThrow(() -> notFound("Premise image not found: " + imageId + "."));
        if (!image.getPremiseMediaPremiseId().equals(premiseId)) {
            throw notFound("Premise image " + imageId + " does not belong to premise " + premiseId + ".");
        }
        images.delete(image);
        if (imageStorage != null) imageStorage.deleteAfterCommit(image.getPremiseMediaImageUrl());
        refreshChatbotPremises();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PremiseMediaModel> getImages(UUID premiseId) {
        ensurePremiseExists(premiseId);
        return images.findAllByPremiseMediaPremiseIdOrderByPremiseMediaId(premiseId);
    }

    @Override
    @Transactional
    public PremiseBusinessTypeModel assignBusinessType(UUID premiseId, UUID businessTypeId) {
        ensurePremiseExists(premiseId);
        requireId(businessTypeId, "Business type id is required.");
        ensureBusinessTypeExists(businessTypeId);
        PremiseBusinessTypeId id = new PremiseBusinessTypeId(premiseId, businessTypeId);
        if (premiseBusinessTypes.existsById(id)) {
            throw conflict("Business type is already assigned to this premise.");
        }
        PremiseBusinessTypeModel assignment = premiseBusinessTypes.save(new PremiseBusinessTypeModel(id));
        refreshChatbotPremises();
        return assignment;
    }

    @Override
    @Transactional
    public void removeBusinessTypeFromPremise(UUID premiseId, UUID businessTypeId) {
        ensurePremiseExists(premiseId);
        requireId(businessTypeId, "Business type id is required.");
        PremiseBusinessTypeId id = new PremiseBusinessTypeId(premiseId, businessTypeId);
        if (!premiseBusinessTypes.existsById(id)) {
            throw notFound("Business type is not assigned to this premise.");
        }
        premiseBusinessTypes.deleteById(id);
        refreshChatbotPremises();
    }

    @Override
    @Transactional
    public void releaseContractPremises(UUID contractId) {
        requireId(contractId, "Contract id is required.");
        List<RentedPremiseModel> contractRentals = rentals.findAllByIdContractId(contractId);
        if (contractRentals.isEmpty()) {
            throw notFound("No premises to release for contract " + contractId + ".");
        }
        List<UUID> premiseIds = contractRentals.stream()
                .map(rental -> rental.getId().getPremiseId()).distinct().toList();
        List<UUID> premisesWithOtherActiveContracts = premiseIds.stream()
                .filter(premiseId -> rentals.hasOtherActiveContract(premiseId, contractId) == 1)
                .toList();
        List<PremiseModel> rented = premises.findAllById(premiseIds);
        if (rented.isEmpty()) {
            throw notFound("No premises found to release for contract " + contractId + ".");
        }
        rented.stream()
                .filter(premise -> premise.getPremiseStatus() != EPremiseStatus.DELETED)
                .filter(premise -> !premisesWithOtherActiveContracts.contains(premise.getPremiseId()))
                .forEach(premise -> premise.setPremiseStatus(EPremiseStatus.AVAILABLE));
        refreshChatbotPremises();
    }

    @Override
    @Transactional
    public BigDecimal assignContractPremises(UUID contractId, List<UUID> premiseIds) {
        requireId(contractId, "Contract id is required.");
        if (premiseIds == null || premiseIds.isEmpty() || premiseIds.stream().anyMatch(id -> id == null
                || id.equals(new UUID(0, 0)))) {
            throw badRequest("At least one valid premise id is required.");
        }

        List<UUID> ids = premiseIds.stream().distinct().toList();
        List<PremiseModel> selected = premises.findAllById(ids);
        if (selected.size() != ids.size()) {
            throw notFound("One or more premises were not found.");
        }
        if (selected.stream().anyMatch(premise -> premise.getPremiseStatus() != EPremiseStatus.AVAILABLE)) {
            throw conflict("Only available premises can be attached to a new contract.");
        }
        if (selected.stream().anyMatch(premise -> rentals.existsById(
                new RentedPremiseId(contractId, premise.getPremiseId())))) {
            throw conflict("One or more premises are already linked to this contract.");
        }

        BigDecimal totalBasePrice = selected.stream().map(PremiseModel::getPremiseBasePrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalBasePrice.signum() <= 0) {
            throw conflict("Selected premises must have a base price greater than zero.");
        }

        selected.forEach(premise -> premise.setPremiseStatus(EPremiseStatus.PENDING));
        rentals.saveAll(ids.stream().map(id -> new RentedPremiseModel(
                new RentedPremiseId(contractId, id))).toList());
        refreshChatbotPremises();
        return totalBasePrice;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PremiseModel> getPremisesByContractId(UUID contractId) {
        requireId(contractId, "Contract id is required.");
        List<UUID> ids = rentals.findAllByIdContractId(contractId).stream()
                .map(rental -> rental.getId().getPremiseId())
                .toList();
        return ids.isEmpty() ? List.of() : premises.findAllById(ids);
    }

    @Override
    @Transactional
    public void setContractPremisesStatus(UUID contractId, EPremiseStatus status) {
        requireId(contractId, "Contract id is required.");
        List<UUID> ids = rentals.findAllByIdContractId(contractId).stream()
                .map(rental -> rental.getId().getPremiseId())
                .toList();
        if (ids.isEmpty()) {
            return;
        }
        List<PremiseModel> linkedPremises = premises.findAllById(ids);
        List<UUID> premisesWithOtherActiveContracts = status == EPremiseStatus.AVAILABLE
                ? ids.stream().distinct()
                        .filter(premiseId -> rentals.hasOtherActiveContract(premiseId, contractId) == 1)
                        .toList()
                : List.of();
        linkedPremises.stream()
                .filter(premise -> premise.getPremiseStatus() != EPremiseStatus.MAINTENANCE
                        && premise.getPremiseStatus() != EPremiseStatus.DELETED)
                .filter(premise -> status != EPremiseStatus.AVAILABLE
                        || !premisesWithOtherActiveContracts.contains(premise.getPremiseId()))
                .forEach(premise -> premise.setPremiseStatus(status));
        refreshChatbotPremises();
    }

    private void ensurePremiseExists(UUID id) {
        requireId(id, "Premise id is required.");
        if (!premises.existsById(id)) {
            throw notFound("Premise not found: " + id + ".");
        }
    }

    private void refreshChatbotPremises() {
        if (chatbotCacheInvalidator != null) {
            List<PremiseModel> available = premises.findAllByPremiseStatus(
                    EPremiseStatus.AVAILABLE, Pageable.unpaged());
            List<UUID> locationIds = available.stream()
                    .map(PremiseModel::getPremiseLocationId)
                    .distinct()
                    .toList();
            Map<UUID, String> locationAddresses = new LinkedHashMap<>();
            if (!locationIds.isEmpty()) {
                locations.findAllById(locationIds).forEach(location ->
                        locationAddresses.put(location.getLocationId(), location.getLocationAddress()));
            }
            List<Map<String, Object>> snapshot = available.stream().map(premise -> {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", premise.getPremiseId().toString());
                item.put("name", premise.getPremiseName());
                item.put("status", "available");
                item.put("floor", premise.getPremiseFloor());
                item.put("position", premise.getPremisePosition());
                item.put("area", premise.getPremiseArea());
                item.put("basePrice", premise.getPremiseBasePrice());
                item.put("location", locationAddresses.getOrDefault(premise.getPremiseLocationId(), ""));
                item.put("description", premise.getPremiseDescription() == null
                        ? "" : premise.getPremiseDescription());
                return item;
            }).toList();
            chatbotCacheInvalidator.replacePremises(snapshot);
        }
    }

    private void ensureBusinessTypeExists(UUID id) {
        if (id == null || !businessTypes.existsById(id)) {
            throw notFound("Business type not found: " + id + ".");
        }
    }

    private static PremisePage toPage(List<PremiseModel> rows, int pageSize) {
        boolean more = rows.size() > pageSize;
        List<PremiseModel> items = new ArrayList<>(more ? rows.subList(0, pageSize) : rows);
        UUID nextCursor = more ? items.get(items.size() - 1).getPremiseId() : null;
        return new PremisePage(items, nextCursor, more);
    }

    private static void requireBasePrice(BigDecimal basePrice) {
        if (basePrice == null || basePrice.signum() < 0 || basePrice.precision() > 18
                || basePrice.scale() > 2) {
            throw badRequest("Premise base price must be non-negative with at most two decimal places.");
        }
    }
}
