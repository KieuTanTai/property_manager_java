package com.example.chatbot.api;

import com.example.chatbot.auth.IdentityTokenVerifier;
import com.example.chatbot.consultation.PremiseRagService;
import com.example.chatbot.consultation.PremiseRagService.Answer;
import com.example.chatbot.consultation.PremiseRagService.HistoryMessage;
import com.example.chatbot.domain.ChatMessage;
import com.example.chatbot.domain.Conversation;
import com.example.chatbot.service.ConversationService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("chatbot")
@RequestMapping("/api/conversations")
public class ChatbotController {

    private static final Logger log = LoggerFactory.getLogger(ChatbotController.class);
    private final IdentityTokenVerifier tokenVerifier;
    private final ConversationService conversations;
    private final PremiseRagService premiseRag;
    private final String modelName;

    public ChatbotController(
            IdentityTokenVerifier tokenVerifier,
            ConversationService conversations,
            PremiseRagService premiseRag,
            @Value("${spring.ai.google.genai.chat.model:gemini-2.5-flash}") String modelName) {
        this.tokenVerifier = tokenVerifier;
        this.conversations = conversations;
        this.premiseRag = premiseRag;
        this.modelName = modelName;
    }

    @GetMapping({"", "/"})
    public ResponseEntity<?> list(HttpServletRequest request) {
        String accountId = tokenVerifier.accountId(request.getHeader("Authorization"));
        return ResponseEntity.ok(conversations.list(accountId).stream()
                .map(conversation -> Map.of(
                        "id", conversation.getId(),
                        "title", conversation.getTitle(),
                        "status", "ready"))
                .toList());
    }

    @PostMapping({"", "/"})
    public ResponseEntity<?> create(
            HttpServletRequest request, @RequestBody(required = false) Map<String, Object> body) {
        String accountId = tokenVerifier.accountId(request.getHeader("Authorization"));
        String title = body == null || body.get("title") == null
                ? "Tư vấn mặt bằng" : body.get("title").toString().strip();
        if (title.isBlank()) title = "Tư vấn mặt bằng";
        if (title.length() > 255) title = title.substring(0, 255);
        Conversation conversation = conversations.createIfMissing(accountId, title);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "conversation_id", conversation.getId(),
                "title", conversation.getTitle(),
                "status", "ready"));
    }

    @GetMapping({"/{conversationId}", "/{conversationId}/"})
    public ResponseEntity<?> detail(
            HttpServletRequest request, @PathVariable Integer conversationId) {
        String accountId = tokenVerifier.accountId(request.getHeader("Authorization"));
        return conversations.find(conversationId, accountId)
                .<ResponseEntity<?>>map(conversation -> ResponseEntity.ok(Map.of(
                        "id", conversation.getId(), "title", conversation.getTitle(), "status", "ready")))
                .orElseGet(() -> error(HttpStatus.NOT_FOUND, "Conversation not found"));
    }

    @GetMapping({"/{conversationId}/status", "/{conversationId}/status/"})
    public ResponseEntity<?> status(HttpServletRequest request, @PathVariable Integer conversationId) {
        String accountId = tokenVerifier.accountId(request.getHeader("Authorization"));
        if (conversations.find(conversationId, accountId).isEmpty()) {
            return error(HttpStatus.NOT_FOUND, "Conversation not found");
        }
        return ResponseEntity.ok(Map.of("conversation_id", conversationId, "status", "ready"));
    }

    @GetMapping({"/{conversationId}/messages", "/{conversationId}/messages/"})
    public ResponseEntity<?> messages(
            HttpServletRequest request,
            @PathVariable Integer conversationId,
            @RequestParam(name = "limit", defaultValue = "50") String limitValue,
            @RequestParam(name = "offset", defaultValue = "0") String offsetValue) {
        String accountId = tokenVerifier.accountId(request.getHeader("Authorization"));
        Conversation conversation = conversations.find(conversationId, accountId).orElse(null);
        if (conversation == null) return error(HttpStatus.NOT_FOUND, "Conversation not found");
        int limit;
        int offset;
        try {
            limit = Math.max(1, Math.min(Integer.parseInt(limitValue), 100));
            offset = Math.max(0, Integer.parseInt(offsetValue));
        } catch (NumberFormatException exception) {
            return error(HttpStatus.BAD_REQUEST, "Invalid limit or offset");
        }
        List<ChatMessage> all = conversations.listMessages(conversation);
        List<Map<String, Object>> data = all.stream().skip(offset).limit(limit).map(message -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", message.getId());
            item.put("conversation_id", conversationId);
            item.put("role", message.getRole());
            item.put("content", message.getContent());
            item.put("created_at", message.getCreatedAt());
            return item;
        }).toList();
        return ResponseEntity.ok(Map.of(
                "conversation_id", conversationId,
                "conversation_title", conversation.getTitle(),
                "messages", data,
                "count", data.size(),
                "total", conversations.countMessages(conversation)));
    }

    @PostMapping({"/{conversationId}/messages", "/{conversationId}/messages/"})
    public ResponseEntity<?> send(
            HttpServletRequest request,
            @PathVariable Integer conversationId,
            @RequestBody(required = false) Map<String, Object> body) {
        String accountId = tokenVerifier.accountId(request.getHeader("Authorization"));
        Object source = body == null ? null : body.get("premises");
        if (source != null && !(source instanceof List<?>)) {
            return codedError(HttpStatus.BAD_REQUEST, "INVALID_PREMISE_SOURCE",
                    "Dữ liệu mặt bằng không hợp lệ.");
        }
        List<?> premises = source instanceof List<?> values ? values : List.of();
        Conversation conversation = conversations.find(conversationId, accountId).orElse(null);
        if (conversation == null) {
            return codedError(HttpStatus.NOT_FOUND, "CONVERSATION_NOT_FOUND", "Không tìm thấy phiên tư vấn.");
        }
        Object rawContent = body.get("user_input");
        if (rawContent == null) rawContent = body.get("content");
        if (!(rawContent instanceof String content) || content.isBlank()) {
            return codedError(HttpStatus.BAD_REQUEST, "INVALID_QUESTION", "Vui lòng nhập câu hỏi cần tư vấn.");
        }

        List<HistoryMessage> history = conversations.recentUserHistory(conversation);
        ChatMessage userMessage = conversations.saveMessage(conversation, true, content.strip());
        Answer answer;
        try {
            answer = premiseRag.answer(content.strip(), premises, history);
        } catch (Exception exception) {
            log.error("Premise consultation failed ({}).", exception.getClass().getSimpleName());
            return codedError(HttpStatus.SERVICE_UNAVAILABLE, "CONSULTATION_UNAVAILABLE",
                    "Hiện chưa thể tạo câu trả lời. Vui lòng thử lại sau.");
        }
        ChatMessage assistantMessage = conversations.saveMessage(conversation, false, answer.message());
        return ResponseEntity.ok(Map.of(
                "conversation_id", conversation.getId(),
                "user_message_id", userMessage.getId(),
                "assistant_message_id", assistantMessage.getId(),
                "assistant_message", answer.message(),
                "assistant", answer.message(),
                "provider", "gemini",
                "model", modelName,
                "pipeline_type", "premise-rag",
                "retrieval_hits", answer.retrievalHits()));
    }

    private static ResponseEntity<Map<String, String>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("error", message));
    }

    private static ResponseEntity<Map<String, String>> codedError(
            HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(Map.of("code", code, "error", message));
    }
}
