package com.example.chatbot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.chatbot.consultation.PremiseRagService;
import com.example.chatbot.consultation.PremiseCacheWarmer;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class InternalPremiseCacheControllerTest {

    @Test
    void replacesCacheWithPremiseSnapshotWhenInternalKeyIsValid() {
        PremiseRagService premiseRag = mock(PremiseRagService.class);
        PremiseCacheWarmer cacheWarmer = mock(PremiseCacheWarmer.class);
        InternalPremiseCacheController controller = new InternalPremiseCacheController(
                premiseRag, cacheWarmer, "internal-key");
        List<?> premises = List.of(Map.of("id", "premise-1", "status", "available"));
        when(premiseRag.replacePremisesInCache(premises)).thenReturn(1);

        ResponseEntity<?> response = controller.replace("internal-key", Map.of("premises", premises));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(Map.of("cachedPremises", 1), response.getBody());
        verify(premiseRag).replacePremisesInCache(premises);
        verify(cacheWarmer).warm();
    }

    @Test
    void rejectsCacheReplacementWithoutValidInternalKey() {
        PremiseRagService premiseRag = mock(PremiseRagService.class);
        PremiseCacheWarmer cacheWarmer = mock(PremiseCacheWarmer.class);
        InternalPremiseCacheController controller = new InternalPremiseCacheController(
                premiseRag, cacheWarmer, "internal-key");

        ResponseEntity<?> response = controller.replace(null, Map.of("premises", List.of()));

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        verifyNoInteractions(premiseRag);
        verifyNoInteractions(cacheWarmer);
    }
}
