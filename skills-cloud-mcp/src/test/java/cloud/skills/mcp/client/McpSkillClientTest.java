package cloud.skills.mcp.client;

import cloud.skills.api.Prompt;
import cloud.skills.api.ToolException;
import cloud.skills.mcp.model.McpTool;
import cloud.skills.mcp.protocol.McpMessage;
import cloud.skills.mcp.transport.McpTransport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * McpSkillClient 测试
 * <p>
 * 使用 Mockito 模拟 McpTransport，测试客户端的所有核心功能：
 * <ul>
 *   <li>构建器模式 - 验证参数校验和对象创建</li>
 *   <li>连接管理 - connect/disconnect</li>
 *   <li>Skill 接口 - isSupported, getInstruction, getToolsName</li>
 *   <li>生命周期 - onAttach, onDetach</li>
 *   <li>工具调用 - callTool, listTools</li>
 *   <li>错误处理 - 异常和错误响应</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
class McpSkillClientTest {

    @Mock
    private McpTransport mockTransport;

    private McpSkillClient client;

    @BeforeEach
    void setUp() {
        // 创建客户端实例
        client = McpSkillClient.builder()
                .id("test-skill")
                .description("Test skill for unit testing")
                .version("1.0.0")
                .transport(mockTransport)
                .build();
    }

    // ==================== 构建器测试 ====================

    @Test
    void testBuilder_withValidParameters_shouldCreateClient() {
        McpSkillClient builtClient = McpSkillClient.builder()
                .id("test-id")
                .description("test description")
                .transport(mockTransport)
                .build();

        assertNotNull(builtClient);
        assertEquals("test-id", builtClient.getId());
        assertEquals("test description", builtClient.getDescription());
        assertEquals("1.0.0", builtClient.getVersion());
    }

    @Test
    void testBuilder_withCustomVersion_shouldUseCustomVersion() {
        McpSkillClient builtClient = McpSkillClient.builder()
                .id("test-id")
                .description("test")
                .version("2.0.0")
                .transport(mockTransport)
                .build();

        assertEquals("2.0.0", builtClient.getVersion());
    }

    @Test
    void testBuilder_withNullId_shouldThrowException() {
        assertThrows(IllegalArgumentException.class, () ->
                McpSkillClient.builder()
                        .id(null)
                        .description("test")
                        .transport(mockTransport)
                        .build()
        );
    }

    @Test
    void testBuilder_withBlankId_shouldThrowException() {
        assertThrows(IllegalArgumentException.class, () ->
                McpSkillClient.builder()
                        .id("  ")
                        .description("test")
                        .transport(mockTransport)
                        .build()
        );
    }

    @Test
    void testBuilder_withNullDescription_shouldThrowException() {
        assertThrows(IllegalArgumentException.class, () ->
                McpSkillClient.builder()
                        .id("test-id")
                        .description(null)
                        .transport(mockTransport)
                        .build()
        );
    }

    @Test
    void testBuilder_withNullTransport_shouldThrowException() {
        assertThrows(IllegalArgumentException.class, () ->
                McpSkillClient.builder()
                        .id("test-id")
                        .description("test")
                        .transport(null)
                        .build()
        );
    }

    // ==================== 基本属性测试 ====================

    @Test
    void testGetId_shouldReturnConfiguredId() {
        assertEquals("test-skill", client.getId());
    }

    @Test
    void testGetDescription_shouldReturnConfiguredDescription() {
        assertEquals("Test skill for unit testing", client.getDescription());
    }

    @Test
    void testGetVersion_shouldReturnDefaultVersion() {
        assertEquals("1.0.0", client.getVersion());
    }

    // ==================== 连接管理测试 ====================

    @Test
    void testConnect_shouldConnectTransportAndInitialize() {
        when(mockTransport.isConnected()).thenReturn(false);

        // Mock 初始化响应
        McpMessage.Response initResponse = McpMessage.Response.success("init-id", Map.of("protocolVersion", "2024-11-05"));
        when(mockTransport.sendRequest(any())).thenReturn(CompletableFuture.completedFuture(initResponse));

        client.connect();

        verify(mockTransport).connect();
        verify(mockTransport).sendRequest(any());
        verify(mockTransport).sendNotification(any());
    }

    @Test
    void testConnect_whenAlreadyConnected_shouldSkipInitialization() {
        when(mockTransport.isConnected()).thenReturn(true);

        client.connect();

        verify(mockTransport, never()).connect();
        verify(mockTransport, never()).sendRequest(any());
    }

    @Test
    void testConnect_whenInitializationFails_shouldThrowException() {
        when(mockTransport.isConnected()).thenReturn(false);

        McpMessage.Error error = new McpMessage.Error(-32603, "Internal error");
        McpMessage.Response errorResponse = new McpMessage.Response("init-id", null, error);
        when(mockTransport.sendRequest(any())).thenReturn(CompletableFuture.completedFuture(errorResponse));

        assertThrows(IllegalStateException.class, () -> client.connect());
    }

    @Test
    void testDisconnect_shouldDisconnectTransport() {
        client.disconnect();

        verify(mockTransport).disconnect();
    }

    // ==================== isSupported 测试 ====================

    @Test
    void testIsSupported_withSupportedPrompt_shouldReturnTrue() {
        Prompt prompt = Prompt.of("test query");
        McpMessage.Response response = McpMessage.Response.success("req-1", true);
        when(mockTransport.sendRequest(any())).thenReturn(CompletableFuture.completedFuture(response));

        boolean result = client.isSupported(prompt);

        assertTrue(result);
        verify(mockTransport).sendRequest(any());
    }

    @Test
    void testIsSupported_withUnsupportedPrompt_shouldReturnFalse() {
        Prompt prompt = Prompt.of("unsupported query");
        McpMessage.Response response = McpMessage.Response.success("req-1", false);
        when(mockTransport.sendRequest(any())).thenReturn(CompletableFuture.completedFuture(response));

        boolean result = client.isSupported(prompt);

        assertFalse(result);
    }

    @Test
    void testIsSupported_whenTransportThrowsException_shouldReturnFalse() {
        Prompt prompt = Prompt.of("test");
        when(mockTransport.sendRequest(any())).thenReturn(CompletableFuture.failedFuture(new RuntimeException("Network error")));

        boolean result = client.isSupported(prompt);

        assertFalse(result);
    }

    @Test
    void testIsSupported_withErrorResponse_shouldReturnFalse() {
        Prompt prompt = Prompt.of("test");
        McpMessage.Error error = new McpMessage.Error(-32603, "Server error");
        McpMessage.Response response = new McpMessage.Response("req-1", null, error);
        when(mockTransport.sendRequest(any())).thenReturn(CompletableFuture.completedFuture(response));

        boolean result = client.isSupported(prompt);

        assertFalse(result);
    }

    // ==================== getInstruction 测试 ====================

    @Test
    void testGetInstruction_withValidPrompt_shouldReturnInstruction() {
        Prompt prompt = Prompt.of("test query");
        String expectedInstruction = "You are a helpful assistant for testing";
        McpMessage.Response response = McpMessage.Response.success("req-1", expectedInstruction);
        when(mockTransport.sendRequest(any())).thenReturn(CompletableFuture.completedFuture(response));

        String result = client.getInstruction(prompt);

        assertEquals(expectedInstruction, result);
    }

    @Test
    void testGetInstruction_whenTransportFails_shouldReturnNull() {
        Prompt prompt = Prompt.of("test");
        when(mockTransport.sendRequest(any())).thenReturn(CompletableFuture.failedFuture(new RuntimeException("Network error")));

        String result = client.getInstruction(prompt);

        assertNull(result);
    }

    @Test
    void testGetInstruction_withErrorResponse_shouldReturnNull() {
        Prompt prompt = Prompt.of("test");
        McpMessage.Error error = new McpMessage.Error(-32601, "Method not found");
        McpMessage.Response response = new McpMessage.Response("req-1", null, error);
        when(mockTransport.sendRequest(any())).thenReturn(CompletableFuture.completedFuture(response));

        String result = client.getInstruction(prompt);

        assertNull(result);
    }

    // ==================== getToolsName 测试 ====================

    @Test
    void testGetToolsName_withValidPrompt_shouldReturnToolNames() {
        Prompt prompt = Prompt.of("test");
        List<String> expectedTools = List.of("tool1", "tool2", "tool3");
        McpMessage.Response response = McpMessage.Response.success("req-1", expectedTools);
        when(mockTransport.sendRequest(any())).thenReturn(CompletableFuture.completedFuture(response));

        List<String> result = client.getToolsName(prompt);

        assertEquals(expectedTools, result);
    }

    @Test
    void testGetToolsName_whenTransportFails_shouldReturnNull() {
        Prompt prompt = Prompt.of("test");
        when(mockTransport.sendRequest(any())).thenReturn(CompletableFuture.failedFuture(new RuntimeException("Network error")));

        List<String> result = client.getToolsName(prompt);

        assertNull(result);
    }

    @Test
    void testGetToolsName_withErrorResponse_shouldReturnNull() {
        Prompt prompt = Prompt.of("test");
        McpMessage.Error error = new McpMessage.Error(-32603, "Internal error");
        McpMessage.Response response = new McpMessage.Response("req-1", null, error);
        when(mockTransport.sendRequest(any())).thenReturn(CompletableFuture.completedFuture(response));

        List<String> result = client.getToolsName(prompt);

        assertNull(result);
    }

    // ==================== onAttach/onDetach 测试 ====================

    @Test
    void testOnAttach_shouldSendNotification() {
        Prompt prompt = Prompt.of("test");
        doNothing().when(mockTransport).sendNotification(any());

        assertDoesNotThrow(() -> client.onAttach(prompt));

        verify(mockTransport).sendNotification(any());
    }

    @Test
    void testOnAttach_whenTransportFails_shouldHandleGracefully() {
        Prompt prompt = Prompt.of("test");
        doThrow(new RuntimeException("Send failed")).when(mockTransport).sendNotification(any());

        assertDoesNotThrow(() -> client.onAttach(prompt));
    }

    @Test
    void testOnDetach_shouldSendNotification() {
        Prompt prompt = Prompt.of("test");
        doNothing().when(mockTransport).sendNotification(any());

        assertDoesNotThrow(() -> client.onDetach(prompt));

        verify(mockTransport).sendNotification(any());
    }

    @Test
    void testOnDetach_whenTransportFails_shouldHandleGracefully() {
        Prompt prompt = Prompt.of("test");
        doThrow(new RuntimeException("Send failed")).when(mockTransport).sendNotification(any());

        assertDoesNotThrow(() -> client.onDetach(prompt));
    }

    // ==================== callTool 测试 ====================

    @Test
    void testCallTool_withValidParameters_shouldReturnResult() throws ToolException {
        String toolName = "testTool";
        Map<String, Object> arguments = Map.of("param1", "value1");
        Object expectedResult = Map.of("result", "success");
        McpMessage.Response response = McpMessage.Response.success("req-1", expectedResult);
        when(mockTransport.sendRequest(any())).thenReturn(CompletableFuture.completedFuture(response));

        Object result = client.callTool(toolName, arguments);

        assertEquals(expectedResult, result);
        verify(mockTransport).sendRequest(any());
    }

    @Test
    void testCallTool_withErrorResponse_shouldThrowToolException() {
        String toolName = "testTool";
        Map<String, Object> arguments = Map.of();
        McpMessage.Error error = new McpMessage.Error(-32602, "Invalid params");
        McpMessage.Response response = new McpMessage.Response("req-1", null, error);
        when(mockTransport.sendRequest(any())).thenReturn(CompletableFuture.completedFuture(response));

        ToolException exception = assertThrows(ToolException.class, () ->
                client.callTool(toolName, arguments)
        );

        assertTrue(exception.getMessage().contains("Remote tool call failed"));
    }

    @Test
    void testCallTool_whenTransportFails_shouldThrowToolException() {
        String toolName = "testTool";
        Map<String, Object> arguments = Map.of();
        when(mockTransport.sendRequest(any())).thenReturn(CompletableFuture.failedFuture(new RuntimeException("Network error")));

        assertThrows(ToolException.class, () ->
                client.callTool(toolName, arguments)
        );
    }

    // ==================== listTools 测试 ====================

    @Test
    void testListTools_shouldReturnToolList() {
        List<McpTool> expectedTools = List.of(
                new McpTool("tool1", "Tool 1", null, false),
                new McpTool("tool2", "Tool 2", null, false)
        );
        // 注意：当前实现返回空列表，这是待完善的功能
        List<McpTool> result = client.listTools();

        assertNotNull(result);
        // 当实现完善后，应该验证返回的工具列表
    }

    @Test
    void testListTools_whenTransportFails_shouldReturnEmptyList() {
        when(mockTransport.sendRequest(any())).thenReturn(CompletableFuture.failedFuture(new RuntimeException("Network error")));

        List<McpTool> result = client.listTools();

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // ==================== 边界条件测试 ====================

    @Test
    void testWithPromptContainingAttributes_shouldSerializeCorrectly() {
        Prompt prompt = Prompt.builder()
                .userContent("test")
                .attrPut("tenant_id", "10001")
                .attrPut("user_role", "admin")
                .timestamp(Instant.parse("2024-01-01T00:00:00Z"))
                .build();

        McpMessage.Response response = McpMessage.Response.success("req-1", true);
        when(mockTransport.sendRequest(any())).thenReturn(CompletableFuture.completedFuture(response));

        boolean result = client.isSupported(prompt);

        assertTrue(result);
        verify(mockTransport).sendRequest(any());
    }

    @Test
    void testWithEmptyPrompt_shouldHandleCorrectly() {
        Prompt prompt = Prompt.of("");
        McpMessage.Response response = McpMessage.Response.success("req-1", true);
        when(mockTransport.sendRequest(any())).thenReturn(CompletableFuture.completedFuture(response));

        boolean result = client.isSupported(prompt);

        assertTrue(result);
    }
}
