package cloud.skills.api;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Prompt 测试
 */
class PromptTest {

    @Test
    void testOf() {
        Prompt prompt = Prompt.of("Hello, AI!");
        assertEquals("Hello, AI!", prompt.getUserContent());
        assertTrue(prompt.getMessages().isEmpty());
        assertTrue(prompt.getAttributes().isEmpty());
    }

    @Test
    void testBuilder() {
        Prompt prompt = Prompt.builder()
                .userContent("Test content")
                .attrPut("key1", "value1")
                .attrPut("key2", 123)
                .build();

        assertEquals("Test content", prompt.getUserContent());
        assertEquals("value1", prompt.attr("key1"));
        assertEquals(123, prompt.attr("key2"));
    }

    @Test
    void testAttrOrDefault() {
        Prompt prompt = Prompt.builder()
                .attrPut("existing", "value")
                .build();

        assertEquals("value", prompt.attrOrDefault("existing", "default"));
        assertEquals("default", prompt.attrOrDefault("missing", "default"));
    }

    @Test
    void testHasAttr() {
        Prompt prompt = Prompt.builder()
                .attrPut("present", "value")
                .build();

        assertTrue(prompt.hasAttr("present"));
        assertFalse(prompt.hasAttr("missing"));
    }

    @Test
    void testToBuilder() {
        Prompt original = Prompt.builder()
                .userContent("Original")
                .attrPut("key", "value")
                .build();

        Prompt modified = original.toBuilder()
                .userContent("Modified")
                .build();

        assertEquals("Original", original.getUserContent());
        assertEquals("Modified", modified.getUserContent());
        assertEquals("value", modified.attr("key"));
    }

    @Test
    void testMessage() {
        Prompt.Message message = new Prompt.Message(
                Prompt.Message.Role.USER,
                "Hello"
        );

        assertEquals(Prompt.Message.Role.USER, message.getRole());
        assertEquals("Hello", message.getContent());
    }

    @Test
    void testTimestamp() {
        Instant now = Instant.now();
        Prompt prompt = Prompt.builder()
                .timestamp(now)
                .build();

        assertEquals(now, prompt.getTimestamp());
    }
}
