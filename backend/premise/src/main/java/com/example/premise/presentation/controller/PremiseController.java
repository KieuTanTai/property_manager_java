package com.example.premise.presentation.controller;

import com.example.premise.application.usecase.PremiseUseCase;
import com.example.premise.application.usecase.PremiseUseCase.PremiseDetails;
import com.example.premise.application.usecase.PremiseUseCase.PremisePage;
import com.example.premise.application.PremiseStatusParser;
import com.example.premise.application.usecase.BusinessTypeUseCase;
import com.example.premise.model.PremiseBusinessTypeModel;
import com.example.premise.model.PremiseModel;
import com.example.shared.enums.EPremiseStatus;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import static com.example.premise.presentation.PremiseRecords.*;

@RestController
@RequestMapping("/api/Premise")
public class PremiseController {
    private final PremiseUseCase service;
    private final BusinessTypeUseCase businessTypeService;
    private final String internalApiKey;
    private static final Set<EPremiseStatus> CONTRACT_SYNC_STATUSES = Set.of(
            EPremiseStatus.PENDING, EPremiseStatus.RENTED, EPremiseStatus.RESERVED, EPremiseStatus.AVAILABLE);

    public PremiseController(PremiseUseCase service, BusinessTypeUseCase businessTypeService,
            @Value("${internal-api.key:}") String internalApiKey) {
        this.service = service;
        this.businessTypeService = businessTypeService;
        this.internalApiKey = internalApiKey;
    }

    @DeleteMapping("/rental-sync/{contractId}")
    public ResponseEntity<Void> releaseContractPremises(@PathVariable UUID contractId,
            @RequestHeader(name = "X-Internal-Api-Key", required = false) String apiKey) {
        requireInternalApiKey(apiKey);
        service.releaseContractPremises(contractId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/rental-sync")
    public ContractPremiseSyncResponse assignContractPremises(
            @Valid @RequestBody ContractPremiseSyncRequest request,
            @RequestHeader(name = "X-Internal-Api-Key", required = false) String apiKey) {
        requireInternalApiKey(apiKey);
        return new ContractPremiseSyncResponse(
                service.assignContractPremises(request.contractId(), request.premiseIds()));
    }

    @PutMapping("/rental-sync/{contractId}/{status}")
    public ResponseEntity<Void> setContractPremisesStatus(@PathVariable UUID contractId,
            @PathVariable String status,
            @RequestHeader(name = "X-Internal-Api-Key", required = false) String apiKey) {
        requireInternalApiKey(apiKey);
        EPremiseStatus parsedStatus = PremiseStatusParser.parse(status);
        if (!CONTRACT_SYNC_STATUSES.contains(parsedStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Premise status is invalid.");
        }
        service.setContractPremisesStatus(contractId, parsedStatus);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/by-contract/{contractId}")
    public List<PremiseResponse> getByContract(@PathVariable UUID contractId) {
        return service.getPremisesByContractId(contractId).stream().map(PremiseResponse::from).toList();
    }

    @GetMapping
    public List<PremiseResponse> getAll() {
        return service.getPremises().stream().map(PremiseResponse::from).toList();
    }

    @GetMapping("/{id}")
    public PremiseResponse getById(@PathVariable UUID id) {
        return PremiseResponse.from(service.getPremise(id));
    }

    @GetMapping("/by-name")
    public PremiseResponse getByName(@RequestParam String name) {
        return PremiseResponse.from(service.getPremiseByName(name));
    }

    @GetMapping("/by-floor/{floor}")
    public List<PremiseResponse> getByFloor(@PathVariable int floor) {
        return service.getPremisesByFloor(floor).stream().map(PremiseResponse::from).toList();
    }

    @GetMapping("/by-location/{locationId}")
    public List<PremiseResponse> getByLocation(@PathVariable UUID locationId) {
        return service.getPremisesByLocation(locationId).stream().map(PremiseResponse::from).toList();
    }

    @GetMapping("/page")
    public CursorPage<PremiseResponse> getPage(@RequestParam(required = false) UUID cursor,
            @RequestParam(defaultValue = "20") int pageSize) {
        return mapPage(service.getPremisePage(cursor, pageSize, null, null));
    }

    @GetMapping("/page/by-status/{status}")
    public CursorPage<PremiseResponse> getPageByStatus(@PathVariable String status,
            @RequestParam(required = false) UUID cursor,
            @RequestParam(defaultValue = "20") int pageSize) {
        EPremiseStatus parsedStatus = PremiseStatusParser.parse(status);
        return mapPage(service.getPremisePage(cursor, pageSize, parsedStatus, null));
    }

    @GetMapping("/page/by-name")
    public CursorPage<PremiseResponse> getPageByName(@RequestParam String name,
            @RequestParam(required = false) UUID cursor,
            @RequestParam(defaultValue = "20") int pageSize) {
        return mapPage(service.getPremisePage(cursor, pageSize, null, name));
    }

    @GetMapping("/{id}/details")
    public PremiseDetailsResponse getDetails(@PathVariable UUID id) {
        PremiseDetails details = service.getPremiseDetails(id);
        return new PremiseDetailsResponse(PremiseResponse.from(details.premise()),
                details.location() == null ? null : LocationResponse.from(details.location()),
                details.images().stream().map(PremiseImageResponse::from).toList(),
                details.businessTypes().stream().map(PremiseBusinessTypeResponse::from).toList());
    }

    @PostMapping
    public ResponseEntity<PremiseResponse> create(@Valid @RequestBody PremiseRequest request) {
        PremiseModel created = service.createPremise(request.premiseName(), request.premiseLocationId(),
                PremiseStatusParser.parse(request.premiseStatus()), request.premisePosition(), request.premiseFloor(),
                request.premiseArea(), request.premiseDescription(), request.premiseBasePrice());
        return ResponseEntity.created(URI.create("/api/Premise/" + created.getPremiseId()))
                .body(PremiseResponse.from(created));
    }

    @PutMapping("/{id}")
    public PremiseResponse update(@PathVariable UUID id, @Valid @RequestBody PremiseRequest request) {
        return PremiseResponse.from(service.updatePremise(id, request.premiseName(),
                request.premiseLocationId(), PremiseStatusParser.parse(request.premiseStatus()), request.premisePosition(),
                request.premiseFloor(), request.premiseArea(), request.premiseDescription(),
                request.premiseBasePrice()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.deletePremise(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/images")
    public ResponseEntity<PremiseImageResponse> addImage(@PathVariable UUID id,
            @Valid @RequestBody PremiseImageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(PremiseImageResponse.from(service.addImage(id, request.imageUrl())));
    }

    @PutMapping("/{id}/images/{imageId}")
    public PremiseImageResponse updateImage(@PathVariable UUID id, @PathVariable int imageId,
            @Valid @RequestBody PremiseImageRequest request) {
        return PremiseImageResponse.from(service.updateImage(id, imageId, request.imageUrl()));
    }

    @DeleteMapping("/{id}/images/{imageId}")
    public ResponseEntity<Void> deleteImage(@PathVariable UUID id, @PathVariable int imageId) {
        service.deleteImage(id, imageId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/images")
    public List<PremiseImageResponse> getImages(@PathVariable UUID id) {
        return service.getImages(id).stream().map(PremiseImageResponse::from).toList();
    }

    @GetMapping("/{id}/business-types")
    public List<PremiseBusinessTypeResponse> getBusinessTypes(@PathVariable UUID id) {
        return businessTypeService.getBusinessTypesForPremise(id).stream()
                .map(PremiseBusinessTypeResponse::from).toList();
    }

    @PostMapping("/{id}/business-types")
    public ResponseEntity<PremiseBusinessTypeAssignmentResponse> addBusinessType(@PathVariable UUID id,
            @Valid @RequestBody BusinessTypeAssignmentRequest request) {
        PremiseBusinessTypeModel assignment = service.assignBusinessType(id, request.businessTypeId());
        return ResponseEntity.status(HttpStatus.CREATED).body(new PremiseBusinessTypeAssignmentResponse(id,
                request.businessTypeId(), assignment.getAssignedAt()));
    }

    @DeleteMapping("/{id}/business-types/{businessTypeId}")
    public ResponseEntity<Void> removeBusinessType(@PathVariable UUID id, @PathVariable UUID businessTypeId) {
        service.removeBusinessTypeFromPremise(id, businessTypeId);
        return ResponseEntity.noContent().build();
    }

    private static CursorPage<PremiseResponse> mapPage(PremisePage page) {
        List<PremiseResponse> items = page.items().stream().map(PremiseResponse::from).toList();
        return new CursorPage<>(items, page.nextCursor(), page.isHasMore());
    }

    private void requireInternalApiKey(String apiKey) {
        if (internalApiKey.isBlank() || !internalApiKey.equals(apiKey)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Internal API key is invalid.");
        }
    }
}
