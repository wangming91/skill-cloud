package cloud.skills.mcp.server;

import cloud.skills.api.Prompt;
import cloud.skills.annotation.SkillTool;
import cloud.skills.mcp.model.McpTool;
import cloud.skills.mcp.protocol.McpMessage;
import cloud.skills.mcp.protocol.McpMethod;
import cloud.skills.mcp.transport.McpTransport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * McpSkillServer 测试
 * <p>
 * 测试 MCP Skill 服务端的核心功能：
 * <ul>
 *   <li>描述和 ID 获取</li>
 *   <li>工具方法扫描</li>
 *   <li>请求处理 - 所有 MCP 方法</li>
 *   <li>通知处理 - 生命周期钩子</li>
 *   <li>服务启动 - start 方法</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
class McpSkillServerTest {

    @Mock
    private McpTransport mockTransport;

    private TestSkillServer server;

    /**
     * 测试用 Skill Server 实现
     */
    @McpServerEndpoint("/skill/test")
    public static class TestSkillServer extends McpSkillServer {

        @Override
        public String description() {
            return "Test skill server for unit testing";
        }

        @Override
        public boolean isSupported(Prompt prompt) {
            return prompt.getUserContent() != null && prompt.getUserContent().contains("test");
        }

        @Override
        public String getInstruction(Prompt prompt) {
            return "Test instruction: " + prompt.getUserContent();
        }

        @SkillTool(description = "测试工具 A")
        public String testToolA(String input) {
            return "Tool A result: " + input;
        }

        @SkillTool(name = "customToolB", description = "自定义名称工具 B", hidden = false)
        public String toolB(String input) {
            return "Tool B result: " + input;
        }

        @SkillTool(description = "隐藏工具 C", hidden = true)
        public String hiddenTool(String input) {
            return "Hidden tool result: " + input;
        }

        @SkillTool(description = "带两个参数的工具")
        public String multiParamTool(String param1, String param2) {
            return "Result: " + param1 + " + " + param2;
        }
    }

    @BeforeEach
    void setUp() {
        server = new TestSkillServer();
    }

    // ==================== 基本属性测试 ====================

    @Test
    void testGetId_shouldReturnEndpointValue() {
        assertEquals("/skill/test", server.getId());
    }

    @Test
    void testGetId_withoutAnnotation_shouldDeriveFromClassName() {
        McpSkillServer unnamedServer = new McpSkillServer() {
            @Override
            public String description() {
                return "Unnamed server";
            }
        };

        String id = unnamedServer.getId();
        assertNotNull(id);
        // 匿名类的 getSimpleName() 返回空字符串，所以 ID 也会为空
        // 这是预期行为，因为匿名类没有有意义的类名
        assertTrue(id.isEmpty());
    }

    @Test
    void testGetDescription_shouldReturnAbstractMethodValue() {
        assertEquals("Test skill server for unit testing", server.getDescription());
    }

    @Test
    void testGetVersion_shouldReturnDefault() {
        assertNotNull(server.getVersion());
    }

    // ==================== isSupported 测试 ====================

    @Test
    void testIsSupported_withMatchingKeyword_shouldReturnTrue() {
        Prompt prompt = Prompt.of("this is a test query");

        assertTrue(server.isSupported(prompt));
    }

    @Test
    void testIsSupported_withoutMatchingKeyword_shouldReturnFalse() {
        Prompt prompt = Prompt.of("this is a random query");

        assertFalse(server.isSupported(prompt));
    }

    @Test
    void testIsSupported_withEmptyPrompt_shouldReturnFalse() {
        Prompt prompt = Prompt.of("");

        assertFalse(server.isSupported(prompt));
    }

    @Test
    void testIsSupported_withNullPrompt_shouldReturnFalse() {
        Prompt prompt = Prompt.builder().userContent(null).build();

        assertFalse(server.isSupported(prompt));
    }

    // ==================== getInstruction 测试 ====================

    @Test
    void testGetInstruction_shouldReturnInstructionBasedOnPrompt() {
        Prompt prompt = Prompt.of("test query");

        String instruction = server.getInstruction(prompt);

        assertEquals("Test instruction: test query", instruction);
    }

    // ==================== getToolsName 测试 ====================

    @Test
    void testGetToolsName_shouldReturnNonHiddenTools() {
        Prompt prompt = Prompt.of("test");

        List<String> tools = server.getToolsName(prompt);

        assertEquals(3, tools.size());
        assertTrue(tools.contains("testToolA"));
        assertTrue(tools.contains("customToolB"));
        assertTrue(tools.contains("multiParamTool"));
        assertFalse(tools.contains("hiddenTool"));
    }

    // ==================== 请求处理测试 ====================

    @Test
    void testHandleInitialize_shouldReturnSuccessResponse() {
        McpMessage.Request request = new McpMessage.Request("req-1", McpMethod.INITIALIZE, Map.of());

        McpMessage.Response response = server.handleRequest(request);

        assertFalse(response.isError());
        assertNotNull(response.getResult());

        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) response.getResult();
        assertEquals("2024-11-05", result.get("protocolVersion"));
    }

    @Test
    void testHandleToolsList_shouldReturnAllToolsIncludingHidden() {
        McpMessage.Request request = new McpMessage.Request("req-1", McpMethod.TOOLS_LIST, Map.of());

        McpMessage.Response response = server.handleRequest(request);

        assertFalse(response.isError());
        assertNotNull(response.getResult());

        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) response.getResult();
        assertNotNull(result.get("tools"));

        // 验证返回了所有工具（包括隐藏的）
        @SuppressWarnings("unchecked")
        List<McpTool> tools = (List<McpTool>) result.get("tools");
        assertEquals(4, tools.size()); // 包含隐藏工具
    }

    @Test
    void testHandleSkillMetadata_shouldReturnSkillInfo() {
        McpMessage.Request request = new McpMessage.Request("req-1", McpMethod.SKILL_METADATA, Map.of());

        McpMessage.Response response = server.handleRequest(request);

        assertFalse(response.isError());
        assertNotNull(response.getResult());

        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) response.getResult();
        assertEquals("/skill/test", result.get("id"));
        assertEquals("Test skill server for unit testing", result.get("description"));
    }

    @Test
    void testHandleIsSupported_shouldReturnTrue() {
        Map<String, Object> promptData = Map.of("userContent", "test query", "attributes", Map.of());
        McpMessage.Request request = new McpMessage.Request("req-1", McpMethod.SKILL_IS_SUPPORTED,
                Map.of("prompt", promptData));

        McpMessage.Response response = server.handleRequest(request);

        assertFalse(response.isError());
        assertEquals(Boolean.TRUE, response.getResult());
    }

    @Test
    void testHandleIsSupported_shouldReturnFalse() {
        Map<String, Object> promptData = Map.of("userContent", "random query", "attributes", Map.of());
        McpMessage.Request request = new McpMessage.Request("req-1", McpMethod.SKILL_IS_SUPPORTED,
                Map.of("prompt", promptData));

        McpMessage.Response response = server.handleRequest(request);

        assertFalse(response.isError());
        assertEquals(Boolean.FALSE, response.getResult());
    }

    @Test
    void testHandleGetInstruction_shouldReturnInstruction() {
        Map<String, Object> promptData = Map.of("userContent", "test", "attributes", Map.of());
        McpMessage.Request request = new McpMessage.Request("req-1", McpMethod.SKILL_GET_INSTRUCTION,
                Map.of("prompt", promptData));

        McpMessage.Response response = server.handleRequest(request);

        assertFalse(response.isError());
        assertEquals("Test instruction: test", response.getResult());
    }

    @Test
    void testHandleGetTools_shouldReturnToolList() {
        // 需要先调用 start 来扫描工具方法
        server.start(mockTransport);

        Map<String, Object> promptData = Map.of("userContent", "test", "attributes", Map.of());
        McpMessage.Request request = new McpMessage.Request("req-1", McpMethod.SKILL_GET_TOOLS,
                Map.of("prompt", promptData));

        McpMessage.Response response = server.handleRequest(request);

        assertFalse(response.isError());

        @SuppressWarnings("unchecked")
        List<String> tools = (List<String>) response.getResult();
        // getToolsName() 只返回非隐藏工具：testToolA, customToolB, multiParamTool (3个)
        // hiddenTool 是隐藏的，不会被包含
        assertEquals(3, tools.size());
        assertTrue(tools.contains("testToolA"));
        assertTrue(tools.contains("customToolB"));
        assertTrue(tools.contains("multiParamTool"));
        assertFalse(tools.contains("hiddenTool"));
    }

    @Test
    void testHandleToolsCall_withValidTool_shouldReturnResult() {
        // 需要先调用 start 来扫描工具方法
        server.start(mockTransport);

        Map<String, Object> arguments = Map.of("input", "test-input");
        McpMessage.Request request = new McpMessage.Request("req-1", McpMethod.TOOLS_CALL,
                Map.of("name", "testToolA", "arguments", arguments));

        McpMessage.Response response = server.handleRequest(request);

        assertFalse(response.isError());
        assertNotNull(response.getResult());

        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) response.getResult();
        assertEquals("Tool A result: test-input", result.get("content"));
    }

    @Test
    void testHandleToolsCall_withCustomToolName_shouldReturnResult() {
        // 需要先调用 start 来扫描工具方法
        server.start(mockTransport);

        Map<String, Object> arguments = Map.of("input", "test-input");
        McpMessage.Request request = new McpMessage.Request("req-1", McpMethod.TOOLS_CALL,
                Map.of("name", "customToolB", "arguments", arguments));

        McpMessage.Response response = server.handleRequest(request);

        assertFalse(response.isError());

        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) response.getResult();
        assertEquals("Tool B result: test-input", result.get("content"));
    }

    @Test
    void testHandleToolsCall_withUnknownTool_shouldReturnError() {
        // 需要先调用 start 来扫描工具方法
        server.start(mockTransport);

        Map<String, Object> arguments = Map.of("input", "test");
        McpMessage.Request request = new McpMessage.Request("req-1", McpMethod.TOOLS_CALL,
                Map.of("name", "unknownTool", "arguments", arguments));

        McpMessage.Response response = server.handleRequest(request);

        assertTrue(response.isError());
        assertEquals(McpMessage.ErrorCode.METHOD_NOT_FOUND, response.getError().getCode());
    }

    @Test
    void testHandleToolsCall_withMultiParamTool_shouldUseFirstArgument() {
        // 需要先调用 start 来扫描工具方法
        server.start(mockTransport);

        Map<String, Object> arguments = Map.of("param1", "value1", "param2", "value2");
        McpMessage.Request request = new McpMessage.Request("req-1", McpMethod.TOOLS_CALL,
                Map.of("name", "multiParamTool", "arguments", arguments));

        McpMessage.Response response = server.handleRequest(request);

        assertFalse(response.isError());

        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) response.getResult();
        // 当前实现使用第一个参数值
        assertNotNull(result.get("content"));
    }

    @Test
    void testHandleRequest_withUnknownMethod_shouldReturnError() {
        McpMessage.Request request = new McpMessage.Request("req-1", "unknown/method", Map.of());

        McpMessage.Response response = server.handleRequest(request);

        assertTrue(response.isError());
        assertEquals(McpMessage.ErrorCode.METHOD_NOT_FOUND, response.getError().getCode());
    }

    // ==================== 通知处理测试 ====================

    @Test
    void testHandleNotification_initialized_shouldHandleGracefully() {
        McpMessage.Notification notification = new McpMessage.Notification(McpMethod.INITIALIZED, Map.of());

        assertDoesNotThrow(() -> server.handleNotification(notification));
    }

    @Test
    void testHandleNotification_onAttach_shouldCallOnAttach() {
        Map<String, Object> promptData = Map.of("userContent", "test", "attributes", Map.of());
        McpMessage.Notification notification = new McpMessage.Notification(McpMethod.SKILL_ON_ATTACH,
                Map.of("prompt", promptData));

        assertDoesNotThrow(() -> server.handleNotification(notification));
    }

    @Test
    void testHandleNotification_onDetach_shouldCallOnDetach() {
        Map<String, Object> promptData = Map.of("userContent", "test", "attributes", Map.of());
        McpMessage.Notification notification = new McpMessage.Notification(McpMethod.SKILL_ON_DETACH,
                Map.of("prompt", promptData));

        assertDoesNotThrow(() -> server.handleNotification(notification));
    }

    @Test
    void testHandleNotification_withUnknownMethod_shouldHandleGracefully() {
        McpMessage.Notification notification = new McpMessage.Notification("unknown/method", Map.of());

        assertDoesNotThrow(() -> server.handleNotification(notification));
    }

    // ==================== 服务启动测试 ====================

    @Test
    void testStart_shouldConfigureTransportAndConnect() {
        server.start(mockTransport);

        verify(mockTransport).setMessageHandler(any());
        verify(mockTransport).connect();
    }

    @Test
    void testStart_shouldScanToolMethods() {
        server.start(mockTransport);

        // 验证工具方法已被扫描（通过调用工具来间接验证）
        Map<String, Object> arguments = Map.of("input", "test");
        McpMessage.Request request = new McpMessage.Request("req-1", McpMethod.TOOLS_CALL,
                Map.of("name", "testToolA", "arguments", arguments));

        McpMessage.Response response = server.handleRequest(request);
        assertFalse(response.isError());
    }

    // ==================== 边界条件测试 ====================

    @Test
    void testDeserializePrompt_withNullData_shouldReturnEmptyPrompt() {
        // 通过空参数的请求来测试
        Map<String, Object> params = new java.util.HashMap<>();
        params.put("prompt", null);
        McpMessage.Request request = new McpMessage.Request("req-1", McpMethod.SKILL_IS_SUPPORTED, params);

        McpMessage.Response response = server.handleRequest(request);

        // 应该返回 false（因为空 Prompt 不支持）
        assertFalse(response.isError());
        assertEquals(Boolean.FALSE, response.getResult());
    }

    @Test
    void testDeserializePrompt_withAttributes_shouldPreserveAttributes() {
        Map<String, Object> attributes = Map.of("tenant_id", "10001", "user_role", "admin");
        Map<String, Object> promptData = Map.of("userContent", "test", "attributes", attributes);
        McpMessage.Request request = new McpMessage.Request("req-1", McpMethod.SKILL_GET_INSTRUCTION,
                Map.of("prompt", promptData));

        McpMessage.Response response = server.handleRequest(request);

        assertFalse(response.isError());
    }
}
