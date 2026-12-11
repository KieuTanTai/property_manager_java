package com.example.chatbot.consultation;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.embedding.EmbeddingModel;
import tools.jackson.databind.ObjectMapper;

class PremiseRagServiceTest {

    @Test
    void cachesPremiseEmbeddingsUntilTheSnapshotIsReplaced() {
        ChatClient.Builder chatClientBuilder = mock(ChatClient.Builder.class);
        ChatClient chatClient = mock(ChatClient.class);
        ChatClient.ChatClientRequestSpec request = mock(ChatClient.ChatClientRequestSpec.class);
        ChatClient.CallResponseSpec response = mock(ChatClient.CallResponseSpec.class);
        EmbeddingModel embeddingModel = mock(EmbeddingModel.class);
        when(chatClientBuilder.build()).thenReturn(chatClient);
        when(chatClient.prompt()).thenReturn(request);
        when(request.system(anyString())).thenReturn(request);
        when(request.user(anyString())).thenReturn(request);
        when(request.call()).thenReturn(response);
        when(response.content()).thenReturn("Gợi ý phù hợp.");
        when(embeddingModel.embed(org.mockito.ArgumentMatchers.<List<String>>any())).thenAnswer(invocation -> {
            List<String> values = invocation.getArgument(0);
            return values.stream().map(value -> new float[] {1.0f, 0.0f}).toList();
        });
        PremiseRagService service = new PremiseRagService(
                chatClientBuilder, embeddingModel, new ObjectMapper());
        List<Map<String, Object>> firstSnapshot = List.of(
                Map.of("id", "premise-1", "name", "Shop 1", "status", "available"));

        service.replacePremisesInCache(firstSnapshot);
        service.prewarmPremiseEmbeddings();
        service.answer("question one", firstSnapshot, List.of());
        service.answer("question two", firstSnapshot, List.of());
        service.replacePremisesInCache(
                List.of(Map.of("id", "premise-2", "name", "Shop 2", "status", "available")));
        service.answer("question three", firstSnapshot, List.of());

        verify(embeddingModel).embed(org.mockito.ArgumentMatchers.<List<String>>argThat(values ->
                values.size() == 1 && values.getFirst().contains("Shop 1")));
        verify(embeddingModel).embed(org.mockito.ArgumentMatchers.<List<String>>argThat(values ->
                values.size() == 1 && values.getFirst().contains("Shop 2")));
        verify(embeddingModel, times(3)).embed(org.mockito.ArgumentMatchers.<List<String>>argThat(values ->
                values.size() == 1 && values.getFirst().startsWith("question")));
    }

    @Test
    void aggregateQuestionsUseEveryPremiseWhileNormalQuestionsUseTopFive() {
        ChatClient.Builder chatClientBuilder = mock(ChatClient.Builder.class);
        ChatClient chatClient = mock(ChatClient.class);
        ChatClient.ChatClientRequestSpec request = mock(ChatClient.ChatClientRequestSpec.class);
        ChatClient.CallResponseSpec response = mock(ChatClient.CallResponseSpec.class);
        EmbeddingModel embeddingModel = mock(EmbeddingModel.class);
        when(chatClientBuilder.build()).thenReturn(chatClient);
        when(chatClient.prompt()).thenReturn(request);
        when(request.system(anyString())).thenReturn(request);
        when(request.user(anyString())).thenReturn(request);
        when(request.call()).thenReturn(response);
        when(response.content()).thenReturn("Tổng hợp từ dữ liệu.");
        when(embeddingModel.embed(org.mockito.ArgumentMatchers.<List<String>>any())).thenAnswer(invocation -> {
            List<String> values = invocation.getArgument(0);
            return values.stream().map(value -> new float[] {1.0f, 0.0f}).toList();
        });
        List<Map<String, Object>> premises = java.util.stream.IntStream.rangeClosed(1, 6)
                .mapToObj(index -> Map.<String, Object>of(
                        "id", "premise-" + index, "name", "Shop " + index, "status", "available"))
                .toList();
        PremiseRagService service = new PremiseRagService(
                chatClientBuilder, embeddingModel, new ObjectMapper());
        service.replacePremisesInCache(premises);

        PremiseRagService.Answer recommendation = service.answer("Tìm mặt bằng phù hợp", List.of(), List.of());
        PremiseRagService.Answer aggregate = service.answer(
                "Có bao nhiêu mặt bằng và tổng bao nhiêu?", List.of(), List.of());
        PremiseRagService.Answer listing = service.answer(
                "Liệt kê tất cả mặt bằng", List.of(), List.of());

        assertEquals(5, recommendation.retrievalHits().size());
        assertEquals(6, aggregate.retrievalHits().size());
        assertEquals(6, listing.retrievalHits().size());
    }

    @Test
    void replacingCacheReplacesOldSnapshotAndFiltersUnavailablePremises() {
        ChatClient.Builder chatClientBuilder = mock(ChatClient.Builder.class);
        EmbeddingModel embeddingModel = mock(EmbeddingModel.class);
        PremiseRagService service = new PremiseRagService(chatClientBuilder, embeddingModel, new ObjectMapper());
        Map<String, Object> oldPremise = Map.of("id", "old", "status", "available");

        assertEquals(1, service.replacePremisesInCache(List.of(oldPremise)));
        assertEquals(0, service.replacePremisesInCache(List.of(Map.of("id", "new", "status", "rented"))));

        PremiseRagService.Answer answer = service.answer("Tìm mặt bằng", List.of(oldPremise), List.of());

        assertTrue(answer.message().contains("chưa có mặt bằng"));
        assertTrue(answer.retrievalHits().isEmpty());
        verifyNoInteractions(embeddingModel);
    }

    @Test
    void invalidatedPremisesAreExcludedBeforeRetrieval() {
        ChatClient.Builder chatClientBuilder = mock(ChatClient.Builder.class);
        EmbeddingModel embeddingModel = mock(EmbeddingModel.class);
        PremiseRagService service = new PremiseRagService(chatClientBuilder, embeddingModel, new ObjectMapper());
        service.removePremisesFromCache(List.of("premise-1"));

        PremiseRagService.Answer answer = service.answer(
                "Tìm mặt bằng", List.of(Map.of("id", "premise-1", "status", "available")), List.of());

        assertTrue(answer.message().contains("chưa có mặt bằng"));
        assertTrue(answer.retrievalHits().isEmpty());
        verifyNoInteractions(embeddingModel);
    }
}
