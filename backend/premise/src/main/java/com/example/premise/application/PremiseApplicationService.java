package com.example.premise.application;

import com.example.premise.model.BusinessTypeModel;
import com.example.premise.model.LocationModel;
import com.example.premise.model.PremiseBusinessTypeId;
import com.example.premise.model.PremiseBusinessTypeModel;
import com.example.premise.model.PremiseMediaModel;
import com.example.premise.model.PremiseModel;
import com.example.premise.model.RentedPremiseModel;
import com.example.premise.repository.BusinessTypeRepository;
import com.example.premise.repository.LocationRepository;
import com.example.premise.repository.PremiseBusinessTypeRepository;
import com.example.premise.repository.PremiseMediaRepository;
import com.example.premise.repository.PremiseRepository;
import com.example.premise.repository.RentedPremiseRepository;
import com.example.shared.enums.EPremiseStatus;
import com.example.shared.model.helper.ImageDataUriGuard;
import com.example.shared.model.helper.ModelFieldGuard;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.example.premise.application.PremiseApplicationSupport.*;

@Service
public class PremiseApplicationService implements PremiseUseCase {
    private final LocationRepository locations;
    private final PremiseRepository premises;
    private final BusinessTypeRepository businessTypes;
    private final PremiseMediaRepository images;
    private final PremiseBusinessTypeRepository premiseBusinessTypes;
    private final RentedPremiseRepository rentals;

    public PremiseApplicationService(LocationRepository locations, PremiseRepository premises,
            BusinessTypeRepository businessTypes, PremiseMediaRepository images,
            PremiseBusinessTypeRepository premiseBusinessTypes, RentedPremiseRepository rentals) {
        this.locations = locations;
        this.premises = premises;
        this.businessTypes = businessTypes;
        this.images = images;
        this.premiseBusinessTypes = premiseBusinessTypes;
        this.rentals = rentals;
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
            int floor, String area, String description) {
        String cleanName = ModelFieldGuard.required(name, 50, "Premise name");
        requireId(locationId, "Location id is required.");
        if (status == EPremiseStatus.DELETED) {
            throw badRequest("A premise cannot be created as deleted.");
        }
        if (!locations.existsById(locationId)) {
            throw notFound("Location not found: " + locationId + ".");
        }
        return premises.save(new PremiseModel(cleanName, locationId, status, position, floor,
                ModelFieldGuard.numericArea(area, "Premise area"),
                optionalText(description, 100, "Premise description")));
    }

    @Override
    @Transactional
    public PremiseModel updatePremise(UUID id, String name, UUID locationId, EPremiseStatus status,
            int position, int floor, String area, String description) {
        requireId(id, "Premise id is required.");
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
                optionalText(description, 100, "Premise description"));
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
    }

    @Override
    @Transactional
    public PremiseMediaModel addImage(UUID premiseId, String imageUrl) {
        ensurePremiseExists(premiseId);
        return images.save(new PremiseMediaModel(premiseId,
                ImageDataUriGuard.required(imageUrl, 300 * 1024, "imageUrl")));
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
        image.setPremiseMediaImageUrl(ImageDataUriGuard.required(imageUrl, 300 * 1024, "imageUrl"));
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
        return premiseBusinessTypes.save(new PremiseBusinessTypeModel(id));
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
    }

    @Override
    @Transactional
    public void releaseContractPremises(UUID contractId) {
        requireId(contractId, "Contract id is required.");
        List<RentedPremiseModel> contractRentals = rentals.findAllByIdContractId(contractId);
        if (contractRentals.isEmpty()) {
            throw notFound("No premises to release for contract " + contractId + ".");
        }
        List<PremiseModel> rented = premises.findAllById(
                contractRentals.stream().map(rental -> rental.getId().getPremiseId()).toList());
        if (rented.isEmpty()) {
            throw notFound("No premises found to release for contract " + contractId + ".");
        }
        rented.stream()
                .filter(premise -> premise.getPremiseStatus() != EPremiseStatus.MAINTENANCE
                        && premise.getPremiseStatus() != EPremiseStatus.AVAILABLE
                        && premise.getPremiseStatus() != EPremiseStatus.DELETED)
                .forEach(premise -> premise.setPremiseStatus(EPremiseStatus.AVAILABLE));
    }

    private void ensurePremiseExists(UUID id) {
        requireId(id, "Premise id is required.");
        if (!premises.existsById(id)) {
            throw notFound("Premise not found: " + id + ".");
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
}
