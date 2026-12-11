package com.example.chatbot.api;

import com.example.chatbot.auth.ChatbotAuthException;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Profile("chatbot")
public class ChatbotExceptionHandler {

    @ExceptionHandler(ChatbotAuthException.class)
    public ResponseEntity<Map<String, String>> authentication(ChatbotAuthException exception) {
        return ResponseEntity.status(exception.getStatus()).body(Map.of(
                "code", exception.getCode(), "error", exception.getMessage()));
    }
}
