package cloud.skills.mcp.protocol;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * McpMessage 测试
 * <p>
 * 测试 MCP 协议消息的创建和属性访问：
 * <ul>
 *   <li>基类 McpMessage</li>
 *   <li>Request 消息</li>
 *   <li>Response 消息</li>
 *   <li>Notification 消息</li>
 *   <li>Error 错误信息</li>
 *   <li>JSON 序列化</li>
 * </ul>
 */
class McpMessageTest {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    // ==================== 基类 McpMessage 测试 ====================

    @Test
    void testMcpMessage_getJsonrpc_shouldReturn2_0() {
        TestMessage message = new TestMessage();
        assertEquals("2.0", message.getJsonrpc());
    }

    @Test
    void testMcpMessage_getId_shouldReturnGeneratedId() {
        TestMessage message = new TestMessage();
        String id = message.getId();

        assertNotNull(id);
        assertFalse(id.isEmpty());
    }

    @Test
    void testMcpMessage_getId_withCustomId_shouldReturnCustomId() {
        TestMessage message = new TestMessage("custom-id-123");
        assertEquals("custom-id-123", message.getId());
    }

    @Test
    void testMcpMessage_generatedIds_shouldBeUnique() {
        TestMessage message1 = new TestMessage();
        TestMessage message2 = new TestMessage();

        assertNotEquals(message1.getId(), message2.getId());
    }

    // ==================== Request 消息测试 ====================

    @Test
    void testRequestConstructor_withMethodAndParams_shouldCreateRequest() {
        McpMessage.Request request = new McpMessage.Request("tools/list", Map.of("limit", 10));

        assertEquals("tools/list", request.getMethod());
        assertEquals(Map.of("limit", 10), request.getParams());
        assertNotNull(request.getId());
        assertEquals("2.0", request.getJsonrpc());
    }

    @Test
    void testRequestConstructor_withAllParameters_shouldCreateRequest() {
        McpMessage.Request request = new McpMessage.Request(
                "req-001",
                "tools/call",
                Map.of("toolName", "queryOrder", "orderId", "A001")
        );

        assertEquals("req-001", request.getId());
        assertEquals("tools/call", request.getMethod());
        assertEquals("queryOrder", ((Map<?, ?>) request.getParams()).get("toolName"));
    }

    @Test
    void testRequest_withNullParams_shouldCreateRequest() {
        McpMessage.Request request = new McpMessage.Request("initialize", null);

        assertEquals("initialize", request.getMethod());
        assertNull(request.getParams());
    }

    // ==================== Response 消息测试 ====================

    @Test
    void testResponseConstructor_withResult_shouldCreateSuccessResponse() {
        Object result = Map.of("status", "success", "data", "test data");
        McpMessage.Response response = new McpMessage.Response("req-001", result);

        assertEquals("req-001", response.getId());
        assertEquals(result, response.getResult());
        assertNull(response.getError());
        assertFalse(response.isError());
    }

    @Test
    void testResponseConstructor_withError_shouldCreateErrorResponse() {
        McpMessage.Error error = new McpMessage.Error(-32601, "Method not found");
        McpMessage.Response response = new McpMessage.Response("req-002", error);

        assertEquals("req-002", response.getId());
        assertEquals(error, response.getError());
        assertNull(response.getResult());
        assertTrue(response.isError());
    }

    @Test
    void testResponseConstructor_withResultAndError_shouldCreateResponse() {
        McpMessage.Error error = new McpMessage.Error(-32603, "Internal error");
        Object result = Map.of("partial", "result");
        McpMessage.Response response = new McpMessage.Response("req-003", result, error);

        assertEquals("req-003", response.getId());
        assertEquals(result, response.getResult());
        assertEquals(error, response.getError());
        assertTrue(response.isError());
    }

    @Test
    void testResponseSuccess_staticFactory_shouldCreateSuccessResponse() {
        Object result = "Operation completed";
        McpMessage.Response response = McpMessage.Response.success("req-001", result);

        assertEquals("req-001", response.getId());
        assertEquals(result, response.getResult());
        assertNull(response.getError());
        assertFalse(response.isError());
    }

    @Test
    void testResponseError_staticFactory_shouldCreateErrorResponse() {
        McpMessage.Response response = McpMessage.Response.error("req-001", -32602, "Invalid params");

        assertEquals("req-001", response.getId());
        assertEquals(-32602, response.getError().getCode());
        assertEquals("Invalid params", response.getError().getMessage());
        assertTrue(response.isError());
    }

    // ==================== Notification 消息测试 ====================

    @Test
    void testNotificationConstructor_withMethodAndParams_shouldCreateNotification() {
        McpMessage.Notification notification = new McpMessage.Notification(
                "initialized",
                Map.of("version", "1.0.0")
        );

        assertEquals("initialized", notification.getMethod());
        assertEquals(Map.of("version", "1.0.0"), notification.getParams());
        assertNotNull(notification.getId());
        assertEquals("2.0", notification.getJsonrpc());
    }

    @Test
    void testNotification_withNullParams_shouldCreateNotification() {
        McpMessage.Notification notification = new McpMessage.Notification("shutdown", null);

        assertEquals("shutdown", notification.getMethod());
        assertNull(notification.getParams());
    }

    // ==================== Error 类测试 ====================

    @Test
    void testErrorConstructor_withCodeAndMessage_shouldCreateError() {
        McpMessage.Error error = new McpMessage.Error(-32700, "Parse error");

        assertEquals(-32700, error.getCode());
        assertEquals("Parse error", error.getMessage());
        assertNull(error.getData());
    }

    @Test
    void testErrorConstructor_withAllParameters_shouldCreateError() {
        Object data = Map.of("details", "Invalid JSON at position 15");
        McpMessage.Error error = new McpMessage.Error(-32700, "Parse error", data);

        assertEquals(-32700, error.getCode());
        assertEquals("Parse error", error.getMessage());
        assertEquals(data, error.getData());
    }

    @Test
    void testErrorCode_constants_shouldMatchJsonRpcSpec() {
        assertEquals(-32700, McpMessage.ErrorCode.PARSE_ERROR);
        assertEquals(-32600, McpMessage.ErrorCode.INVALID_REQUEST);
        assertEquals(-32601, McpMessage.ErrorCode.METHOD_NOT_FOUND);
        assertEquals(-32602, McpMessage.ErrorCode.INVALID_PARAMS);
        assertEquals(-32603, McpMessage.ErrorCode.INTERNAL_ERROR);
    }

    // ==================== JSON 序列化测试 ====================

    @Test
    void testRequestSerialization_shouldIncludeAllFields() throws Exception {
        McpMessage.Request request = new McpMessage.Request(
                "req-001",
                "tools/list",
                Map.of("limit", 10)
        );

        String json = objectMapper.writeValueAsString(request);

        assertTrue(json.contains("\"jsonrpc\":\"2.0\""));
        assertTrue(json.contains("\"id\":\"req-001\""));
        assertTrue(json.contains("\"method\":\"tools/list\""));
        assertTrue(json.contains("\"params\""));
    }

    @Test
    void testResponseSuccessSerialization_shouldIncludeResult() throws Exception {
        McpMessage.Response response = McpMessage.Response.success(
                "req-001",
                Map.of("status", "ok")
        );

        String json = objectMapper.writeValueAsString(response);

        assertTrue(json.contains("\"jsonrpc\":\"2.0\""));
        assertTrue(json.contains("\"id\":\"req-001\""));
        assertTrue(json.contains("\"result\""));
        assertFalse(json.contains("\"error\""));
    }

    @Test
    void testResponseErrorSerialization_shouldIncludeError() throws Exception {
        McpMessage.Response response = McpMessage.Response.error(
                "req-001",
                -32601,
                "Method not found"
        );

        String json = objectMapper.writeValueAsString(response);

        assertTrue(json.contains("\"jsonrpc\":\"2.0\""));
        assertTrue(json.contains("\"id\":\"req-001\""));
        assertTrue(json.contains("\"error\""));
        assertTrue(json.contains("\"code\":-32601"));
        assertFalse(json.contains("\"result\""));
    }

    @Test
    void testNotificationSerialization_shouldNotRequireId() throws Exception {
        McpMessage.Notification notification = new McpMessage.Notification(
                "initialized",
                Map.of("version", "1.0.0")
        );

        String json = objectMapper.writeValueAsString(notification);

        assertTrue(json.contains("\"jsonrpc\":\"2.0\""));
        assertTrue(json.contains("\"method\":\"initialized\""));
        assertTrue(json.contains("\"params\""));
        // Notification has generated ID
        assertTrue(json.contains("\"id\""));
    }

    // ==================== 场景测试 ====================

    @Test
    void testFullRequestResponseCycle_shouldWork() {
        // 创建请求
        McpMessage.Request request = new McpMessage.Request(
                "req-001",
                "tools/call",
                Map.of("toolName", "queryOrder", "orderId", "A001")
        );

        // 模拟成功响应
        Object result = Map.of("orderId", "A001", "status", "shipped");
        McpMessage.Response successResponse = McpMessage.Response.success(request.getId(), result);

        // 模拟错误响应
        McpMessage.Response errorResponse = McpMessage.Response.error(
                request.getId(),
                McpMessage.ErrorCode.METHOD_NOT_FOUND,
                "Tool not found"
        );

        // 验证请求
        assertEquals("req-001", request.getId());
        assertEquals("tools/call", request.getMethod());

        // 验证成功响应
        assertEquals("req-001", successResponse.getId());
        assertEquals(result, successResponse.getResult());
        assertFalse(successResponse.isError());

        // 验证错误响应
        assertEquals("req-001", errorResponse.getId());
        assertTrue(errorResponse.isError());
        assertEquals(McpMessage.ErrorCode.METHOD_NOT_FOUND, errorResponse.getError().getCode());
    }

    @Test
    void testNotificationLifecycle_shouldWork() {
        // 初始化通知
        McpMessage.Notification initialized = new McpMessage.Notification(
                "initialized",
                Map.of("version", "1.0.0")
        );

        // 关闭通知
        McpMessage.Notification shutdown = new McpMessage.Notification("shutdown", null);

        assertEquals("initialized", initialized.getMethod());
        assertEquals("shutdown", shutdown.getMethod());
    }

    // ==================== 边界条件测试 ====================

    @Test
    void testRequest_withEmptyMethod_shouldCreateRequest() {
        McpMessage.Request request = new McpMessage.Request("", Map.of());

        assertEquals("", request.getMethod());
        assertEquals(Map.of(), request.getParams());
    }

    @Test
    void testError_withZeroCode_shouldCreateError() {
        McpMessage.Error error = new McpMessage.Error(0, "Custom error");

        assertEquals(0, error.getCode());
        assertEquals("Custom error", error.getMessage());
    }

    @Test
    void testError_withPositiveCode_shouldCreateError() {
        McpMessage.Error error = new McpMessage.Error(404, "Not Found");

        assertEquals(404, error.getCode());
        assertEquals("Not Found", error.getMessage());
    }

    @Test
    void testResponse_withNullId_shouldGenerateId() {
        // 通过工厂方法创建，ID 会自动生成
        McpMessage.Response response = McpMessage.Response.success(null, "result");

        assertNotNull(response.getId());
        assertEquals("result", response.getResult());
    }

    // ==================== 辅助类 ====================

    /**
     * 测试用 McpMessage 子类
     */
    static class TestMessage extends McpMessage {
        TestMessage() {
            super();
        }

        TestMessage(String id) {
            super(id);
        }
    }
}
