package com.example.premise;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;

import com.example.premise.application.PremiseApplicationService;
import com.example.premise.application.ProductApplicationService;
import com.example.premise.model.PremiseBusinessTypeId;
import com.example.premise.model.PremiseModel;
import com.example.premise.model.WhitelistProductModel;
import com.example.premise.repository.BusinessTypeRepository;
import com.example.premise.repository.LocationRepository;
import com.example.premise.repository.PremiseBusinessTypeRepository;
import com.example.premise.repository.PremiseMediaRepository;
import com.example.premise.repository.PremiseRepository;
import com.example.premise.repository.ProductBusinessTypeRepository;
import com.example.premise.repository.RentedPremiseRepository;
import com.example.premise.repository.WhitelistProductRepository;
import com.example.shared.enums.EPremiseStatus;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class PremiseServiceTest {
    private final LocationRepository locations = mock(LocationRepository.class);
    private final PremiseRepository premises = mock(PremiseRepository.class);
    private final BusinessTypeRepository businessTypes = mock(BusinessTypeRepository.class);
    private final PremiseMediaRepository images = mock(PremiseMediaRepository.class);
    private final PremiseBusinessTypeRepository premiseBusinessTypes = mock(PremiseBusinessTypeRepository.class);
    private final WhitelistProductRepository products = mock(WhitelistProductRepository.class);
    private final RentedPremiseRepository rentals = mock(RentedPremiseRepository.class);
    private final PremiseApplicationService service = new PremiseApplicationService(locations, premises,
            businessTypes, images, premiseBusinessTypes, rentals);
    private final ProductApplicationService productService = new ProductApplicationService(
            products, businessTypes, mock(ProductBusinessTypeRepository.class));

    @Test
    void rejectsDeletedPremiseOnCreate() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.createPremise("Shop", UUID.randomUUID(), EPremiseStatus.DELETED,
                        1, 0, "20", null));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(locations, never()).existsById(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsInvalidPremiseArea() {
        when(locations.existsById(org.mockito.ArgumentMatchers.any())).thenReturn(true);
        when(premises.existsByPremiseName("Shop")).thenReturn(false);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> service.createPremise("Shop", UUID.randomUUID(), EPremiseStatus.AVAILABLE,
                        1, 0, "20m2", null));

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
                1, 0, "20", null);

        assertEquals("Shop", created.getPremiseName());
        verify(premises, never()).existsByPremiseName(anyString());
    }

    @Test
    void allowsDuplicateWhitelistProductNamesLikeTheDotNetRepository() {
        when(products.save(any(WhitelistProductModel.class))).thenAnswer(invocation -> invocation.getArgument(0));

        WhitelistProductModel created = productService.createProduct("Soap", null);

        assertEquals("Soap", created.getWhitelistProductName());
        verify(products, never()).existsByWhitelistProductName(anyString());
    }
}
