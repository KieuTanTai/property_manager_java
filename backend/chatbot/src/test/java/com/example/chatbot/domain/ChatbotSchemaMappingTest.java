package com.example.chatbot.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.persistence.Column;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;

class ChatbotSchemaMappingTest {

    @Test
    void mapsChatEntitiesToDjangoMigratedTablesAndForeignKeyColumn() throws ReflectiveOperationException {
        assertEquals("conversations", Conversation.class.getAnnotation(Table.class).name());
        assertEquals("messages", ChatMessage.class.getAnnotation(Table.class).name());
        assertEquals("message_conversation_id",
                ChatMessage.class.getDeclaredField("conversation").getAnnotation(JoinColumn.class).name());
        assertColumn("conversations_id", Conversation.class, "id");
        assertColumn("conversations_account_id", Conversation.class, "accountId");
        assertColumn("conversations_name", Conversation.class, "name");
        assertColumn("conversations_title", Conversation.class, "title");
        assertColumn("conversations_created_at", Conversation.class, "createdAt");
        assertColumn("messages_id", ChatMessage.class, "id");
        assertColumn("messages_is_user_send", ChatMessage.class, "userMessage");
        assertColumn("messages_content", ChatMessage.class, "content");
        assertEquals("LONGTEXT", ChatMessage.class.getDeclaredField("content")
                .getAnnotation(Column.class).columnDefinition());
        assertColumn("messages_created_at", ChatMessage.class, "createdAt");
    }

    private static void assertColumn(String columnName, Class<?> entity, String fieldName)
            throws ReflectiveOperationException {
        Field field = entity.getDeclaredField(fieldName);
        assertEquals(columnName, field.getAnnotation(Column.class).name());
    }
}
