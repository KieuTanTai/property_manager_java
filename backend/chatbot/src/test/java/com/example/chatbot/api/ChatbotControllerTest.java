package com.example.chatbot.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.chatbot.auth.IdentityTokenVerifier;
import com.example.chatbot.consultation.PremiseRagService;
import com.example.chatbot.domain.Conversation;
import com.example.chatbot.service.ConversationService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class ChatbotControllerTest {

    @Mock
    private IdentityTokenVerifier tokenVerifier;

    @Mock
    private ConversationService conversations;

    @Mock
    private PremiseRagService premiseRag;

    @Test
    void conversationLookupIsScopedToTheVerifiedAccount() {
        ChatbotController controller = new ChatbotController(
                tokenVerifier, conversations, premiseRag, "gemini-2.5-flash");
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer account-token");
        when(tokenVerifier.accountId("Bearer account-token")).thenReturn("verified-account");
        when(conversations.find(19, "verified-account")).thenReturn(Optional.empty());

        ResponseEntity<?> response = controller.detail(request, 19);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        verify(conversations).find(19, "verified-account");
    }
}
