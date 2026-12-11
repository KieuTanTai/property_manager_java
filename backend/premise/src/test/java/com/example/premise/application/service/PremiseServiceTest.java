package com.example.premise.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;

import com.example.premise.application.service.PremiseService;
import com.example.premise.application.service.ProductService;
import com.example.premise.model.PremiseBusinessTypeId;
import com.example.premise.model.LocationModel;
import com.example.premise.model.PremiseModel;
import com.example.premise.model.RentedPremiseId;
import com.example.premise.model.RentedPremiseModel;
import com.example.premise.model.WhitelistProductModel;
import com.example.premise.repository.BusinessTypeRepository;
import com.example.premise.repository.LocationRepository;
import com.example.premise.repository.PremiseBusinessTypeRepository;
import com.example.premise.repository.PremiseMediaRepository;
import com.example.premise.repository.PremiseRepository;
import com.example.premise.repository.ProductBusinessTypeRepository;
import com.example.premise.repository.RentedPremiseRepository;
import com.example.premise.repository.WhitelistProductRepository;
import com.example.premise.infrastructure.ChatbotPremiseCacheInvalidator;
import com.example.shared.enums.EPremiseStatus;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.web.server.ResponseStatusException;

class PremiseServiceTest {
    private final LocationRepository locations = mock(LocationRepository.class);
    private final PremiseRepository premises = mock(PremiseRepository.class);
    private final BusinessTypeRepository businessTypes = mock(BusinessTypeRepository.class);
    private final PremiseMediaRepository images = mock(PremiseMediaRepository.class);
    private final PremiseBusinessTypeRepository premiseBusinessTypes = mock(PremiseBusinessTypeRepository.class);
    private final WhitelistProductRepository products = mock(WhitelistProductRepository.class);
    private final RentedPremiseRepository rentals = mock(RentedPremiseRepository.class);
    private final PremiseService service = new PremiseService(locations, premises,
            businessTypes, images, premiseBusinessTypes, rentals);
    private final ProductService productService = new ProductService(
            products, businessTypes, mock(ProductBusinessTypeRepository.class));

    @Test
    void rejectsDeletedPremiseOnCreate() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.createPremise("Shop", UUID.randomUUID(), EPremiseStatus.DELETED,
                        1, 0, "20", null, BigDecimal.ZERO));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(locations, never()).existsById(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsInvalidPremiseArea() {
        when(locations.existsById(org.mockito.ArgumentMatchers.any())).thenReturn(true);
        when(premises.existsByPremiseName("Shop")).thenReturn(false);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.createPremise("Shop", UUID.randomUUID(), EPremiseStatus.AVAILABLE,
                        1, 0, "20m2", null, BigDecimal.ZERO));

        assertTrue(exception.getMessage().contains("Premise area"));
    }

    @Test
    void rejectsDuplicatePremiseBusinessTypeAssignment() {
        UUID premiseId = UUID.randomUUID();
        UUID businessTypeId = UUID.randomUUID();
        when(premises.existsById(premiseId)).thenReturn(true);
        when(businessTypes.existsById(businessTypeId)).thenReturn(true);
        when(premiseBusinessTypes.existsById(new PremiseBusinessTypeId(premiseId, businessTypeId)))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.assignBusinessType(premiseId, businessTypeId));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(premiseBusinessTypes, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void allowsDuplicatePremiseNamesLikeTheDotNetRepository() {
        UUID locationId = UUID.randomUUID();
        when(locations.existsById(locationId)).thenReturn(true);
        when(premises.save(any(PremiseModel.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PremiseModel created = service.createPremise("Shop", locationId, EPremiseStatus.AVAILABLE,
                1, 0, "20", null, new BigDecimal("125.50"));

        assertEquals("Shop", created.getPremiseName());
        assertEquals(new BigDecimal("125.50"), created.getPremiseBasePrice());
        verify(premises, never()).existsByPremiseName(anyString());
    }

    @Test
    void premiseUpdatesReplaceChatbotCacheWithAllAvailablePremiseData() throws Exception {
        UUID premiseId = UUID.randomUUID();
        UUID locationId = UUID.randomUUID();
        PremiseModel premise = premise(premiseId, EPremiseStatus.AVAILABLE, "125.50");
        LocationModel location = mock(LocationModel.class);
        ChatbotPremiseCacheInvalidator cache = mock(ChatbotPremiseCacheInvalidator.class);
        when(premises.findById(premiseId)).thenReturn(java.util.Optional.of(premise));
        when(locations.existsById(locationId)).thenReturn(true);
        when(premises.findAllByPremiseStatus(EPremiseStatus.AVAILABLE, Pageable.unpaged()))
                .thenReturn(List.of(premise));
        when(locations.findAllById(List.of(locationId))).thenReturn(List.of(location));
        when(location.getLocationId()).thenReturn(locationId);
        when(location.getLocationAddress()).thenReturn("Updated address");
        PremiseService service = new PremiseService(
                locations, premises, businessTypes, images, premiseBusinessTypes, rentals, cache);

        service.updatePremise(premiseId, "Updated shop", locationId, EPremiseStatus.AVAILABLE,
                4, 2, "35", "New description", new BigDecimal("200.00"));

        verify(cache).replacePremises(List.of(Map.of(
                "id", premiseId.toString(),
                "name", "Updated shop",
                "status", "available",
                "floor", 2,
                "position", 4,
                "area", "35",
                "basePrice", new BigDecimal("200.00"),
                "location", "Updated address",
                "description", "New description")));
    }

    @Test
    void assignsAvailablePremisesAndReturnsTheirBasePrice() throws Exception {
        UUID contractId = UUID.randomUUID();
        UUID premiseId = UUID.randomUUID();
        PremiseModel premise = premise(premiseId, EPremiseStatus.AVAILABLE, "125.50");
        when(premises.findAllById(List.of(premiseId))).thenReturn(List.of(premise));

        BigDecimal total = service.assignContractPremises(contractId, List.of(premiseId));

        assertEquals(new BigDecimal("125.50"), total);
        assertEquals(EPremiseStatus.PENDING, premise.getPremiseStatus());
        verify(rentals).saveAll(any());
    }

    @Test
    void rejectsAssigningPremisesThatAreNotAvailable() throws Exception {
        UUID contractId = UUID.randomUUID();
        UUID premiseId = UUID.randomUUID();
        when(premises.findAllById(List.of(premiseId)))
                .thenReturn(List.of(premise(premiseId, EPremiseStatus.RENTED, "125.50")));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.assignContractPremises(contractId, List.of(premiseId)));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(rentals, never()).saveAll(any());
    }

    @Test
    void statusSyncPreservesMaintenanceAndDeletedPremises() {
        UUID contractId = UUID.randomUUID();
        PremiseModel maintenance = new PremiseModel(
                "Maintenance", UUID.randomUUID(), EPremiseStatus.MAINTENANCE, 1, 0, "20", null);
        PremiseModel deleted = new PremiseModel(
                "Deleted", UUID.randomUUID(), EPremiseStatus.DELETED, 2, 0, "20", null);
        PremiseModel pending = new PremiseModel(
                "Pending", UUID.randomUUID(), EPremiseStatus.PENDING, 3, 0, "20", null);
        when(rentals.findAllByIdContractId(contractId)).thenReturn(List.of(
                new RentedPremiseModel(new RentedPremiseId(contractId, UUID.randomUUID())),
                new RentedPremiseModel(new RentedPremiseId(contractId, UUID.randomUUID())),
                new RentedPremiseModel(new RentedPremiseId(contractId, UUID.randomUUID()))));
        when(premises.findAllById(org.mockito.ArgumentMatchers.<Iterable<UUID>>any()))
                .thenReturn(List.of(maintenance, deleted, pending));

        service.setContractPremisesStatus(contractId, EPremiseStatus.RENTED);

        assertEquals(EPremiseStatus.MAINTENANCE, maintenance.getPremiseStatus());
        assertEquals(EPremiseStatus.DELETED, deleted.getPremiseStatus());
        assertEquals(EPremiseStatus.RENTED, pending.getPremiseStatus());
    }

    @Test
    void releaseReturnsMaintenancePremisesToAvailableButKeepsDeleted() {
        UUID contractId = UUID.randomUUID();
        UUID maintenanceId = UUID.randomUUID();
        UUID deletedId = UUID.randomUUID();
        PremiseModel maintenance = new PremiseModel(
                "Maintenance", UUID.randomUUID(), EPremiseStatus.MAINTENANCE, 1, 0, "20", null);
        PremiseModel deleted = new PremiseModel(
                "Deleted", UUID.randomUUID(), EPremiseStatus.DELETED, 2, 0, "20", null);
        when(rentals.findAllByIdContractId(contractId)).thenReturn(List.of(
                new RentedPremiseModel(new RentedPremiseId(contractId, maintenanceId)),
                new RentedPremiseModel(new RentedPremiseId(contractId, deletedId))));
        when(premises.findAllById(List.of(maintenanceId, deletedId))).thenReturn(List.of(maintenance, deleted));

        service.releaseContractPremises(contractId);

        assertEquals(EPremiseStatus.AVAILABLE, maintenance.getPremiseStatus());
        assertEquals(EPremiseStatus.DELETED, deleted.getPremiseStatus());
    }

    @Test
    void allowsDuplicateWhitelistProductNamesLikeTheDotNetRepository() {
        when(products.save(any(WhitelistProductModel.class))).thenAnswer(invocation -> invocation.getArgument(0));

        WhitelistProductModel created = productService.createProduct("Soap", null);

        assertEquals("Soap", created.getWhitelistProductName());
        verify(products, never()).existsByWhitelistProductName(anyString());
    }

    private static PremiseModel premise(UUID id, EPremiseStatus status, String basePrice) throws Exception {
        PremiseModel premise = new PremiseModel("Shop", UUID.randomUUID(), status, 1, 0, "20", null,
                new BigDecimal(basePrice));
        Field idField = PremiseModel.class.getDeclaredField("premiseId");
        idField.setAccessible(true);
        idField.set(premise, id);
        return premise;
    }
}
