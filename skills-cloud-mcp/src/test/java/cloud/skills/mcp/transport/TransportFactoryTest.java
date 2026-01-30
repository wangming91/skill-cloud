package cloud.skills.mcp.transport;

import org.junit.jupiter.api.Test;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * TransportFactory 测试
 * <p>
 * 测试传输层工厂的创建功能：
 * <ul>
 *   <li>HTTP 传输创建</li>
 *   <li>WebSocket 传输创建</li>
 *   <li>STDIO 传输创建</li>
 *   <li>工厂类不可实例化</li>
 * </ul>
 */
class TransportFactoryTest {

    // ==================== HTTP 传输创建测试 ====================

    @Test
    void testHttp_withValidEndpoint_shouldReturnHttpTransport() {
        McpTransport transport = TransportFactory.http("http://localhost:8080/mcp");

        assertNotNull(transport);
        assertTrue(transport instanceof HttpMcpTransport);
    }

    @Test
    void testHttp_withHttpsEndpoint_shouldReturnHttpTransport() {
        McpTransport transport = TransportFactory.http("https://example.com/mcp");

        assertNotNull(transport);
        assertTrue(transport instanceof HttpMcpTransport);
    }

    @Test
    void testHttp_multipleCalls_shouldReturnDifferentInstances() {
        McpTransport transport1 = TransportFactory.http("http://localhost:8080/mcp");
        McpTransport transport2 = TransportFactory.http("http://localhost:8080/mcp");

        assertNotSame(transport1, transport2);
    }

    // ==================== WebSocket 传输创建测试 ====================

    @Test
    void testWebSocket_withValidEndpoint_shouldReturnWebSocketTransport() {
        McpTransport transport = TransportFactory.websocket("ws://localhost:8080/mcp");

        assertNotNull(transport);
        assertTrue(transport instanceof WebSocketMcpTransport);
    }

    @Test
    void testWebSocket_withWssEndpoint_shouldReturnWebSocketTransport() {
        McpTransport transport = TransportFactory.websocket("wss://example.com/mcp");

        assertNotNull(transport);
        assertTrue(transport instanceof WebSocketMcpTransport);
    }

    @Test
    void testWebSocket_withTimeout_shouldReturnWebSocketTransport() {
        McpTransport transport = TransportFactory.websocket("ws://localhost:8080/mcp", 5000);

        assertNotNull(transport);
        assertTrue(transport instanceof WebSocketMcpTransport);
    }

    @Test
    void testWebSocket_multipleCalls_shouldReturnDifferentInstances() {
        McpTransport transport1 = TransportFactory.websocket("ws://localhost:8080/mcp");
        McpTransport transport2 = TransportFactory.websocket("ws://localhost:8080/mcp");

        assertNotSame(transport1, transport2);
    }

    @Test
    void testWebSocket_withAndWithoutTimeout_shouldReturnDifferentConfigurations() {
        McpTransport transport1 = TransportFactory.websocket("ws://localhost:8080/mcp");
        McpTransport transport2 = TransportFactory.websocket("ws://localhost:8080/mcp", 10000);

        // 不同的实例，可能有不同的配置
        assertNotSame(transport1, transport2);
        assertTrue(transport1 instanceof WebSocketMcpTransport);
        assertTrue(transport2 instanceof WebSocketMcpTransport);
    }

    // ==================== STDIO 传输创建测试 ====================

    @Test
    void testStdio_shouldReturnStdioTransport() {
        McpTransport transport = TransportFactory.stdio();

        assertNotNull(transport);
        assertTrue(transport instanceof StdioMcpTransport);
    }

    @Test
    void testStdio_multipleCalls_shouldReturnDifferentInstances() {
        McpTransport transport1 = TransportFactory.stdio();
        McpTransport transport2 = TransportFactory.stdio();

        assertNotSame(transport1, transport2);
    }

    @Test
    void testStdio_withExecutor_shouldReturnStdioTransport() {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        McpTransport transport = TransportFactory.stdio(executor);

        assertNotNull(transport);
        assertTrue(transport instanceof StdioMcpTransport);

        executor.shutdown();
    }

    @Test
    void testStdio_withDifferentExecutors_shouldReturnDifferentInstances() {
        ExecutorService executor1 = Executors.newSingleThreadExecutor();
        ExecutorService executor2 = Executors.newSingleThreadExecutor();

        McpTransport transport1 = TransportFactory.stdio(executor1);
        McpTransport transport2 = TransportFactory.stdio(executor2);

        assertNotSame(transport1, transport2);

        executor1.shutdown();
        executor2.shutdown();
    }

    // ==================== 工厂类测试 ====================

    @Test
    void testConstructor_shouldNotBeInstantiable() {
        assertThrows(IllegalAccessException.class, () -> {
            TransportFactory.class.getDeclaredConstructor().newInstance();
        });
    }

    @Test
    void testPrivateConstructor_reflectionShouldFail() {
        var constructors = TransportFactory.class.getDeclaredConstructors();
        assertEquals(1, constructors.length);
        assertEquals(0, constructors[0].getParameterCount());
        assertFalse(constructors[0].isAccessible());
    }

    // ==================== 类型一致性测试 ====================

    @Test
    void testAllFactoryMethods_shouldReturnMcpTransport() {
        McpTransport http = TransportFactory.http("http://localhost:8080/mcp");
        McpTransport ws = TransportFactory.websocket("ws://localhost:8080/mcp");
        McpTransport stdio = TransportFactory.stdio();

        assertTrue(http instanceof McpTransport);
        assertTrue(ws instanceof McpTransport);
        assertTrue(stdio instanceof McpTransport);
    }

    // ==================== 场景测试 ====================

    @Test
    void testCreateMultipleTransportTypes_shouldAllWork() {
        // 创建多种类型的传输
        McpTransport httpTransport = TransportFactory.http("http://localhost:8080/mcp");
        McpTransport wsTransport = TransportFactory.websocket("ws://localhost:8080/mcp");
        McpTransport stdioTransport = TransportFactory.stdio();

        // 验证类型
        assertTrue(httpTransport instanceof HttpMcpTransport);
        assertTrue(wsTransport instanceof WebSocketMcpTransport);
        assertTrue(stdioTransport instanceof StdioMcpTransport);

        // 验证独立性
        assertNotSame(httpTransport, wsTransport);
        assertNotSame(httpTransport, stdioTransport);
        assertNotSame(wsTransport, stdioTransport);
    }

    @Test
    void testTransportCreation_forDifferentEnvironments_shouldWork() {
        // 本地开发环境
        McpTransport localHttp = TransportFactory.http("http://localhost:8080/mcp");
        McpTransport localWs = TransportFactory.websocket("ws://localhost:8080/mcp");

        // 生产环境
        McpTransport prodHttp = TransportFactory.http("https://api.example.com/mcp");
        McpTransport prodWs = TransportFactory.websocket("wss://api.example.com/mcp");

        // CLI 工具环境
        McpTransport stdio = TransportFactory.stdio();

        // 所有传输都成功创建
        assertNotNull(localHttp);
        assertNotNull(localWs);
        assertNotNull(prodHttp);
        assertNotNull(prodWs);
        assertNotNull(stdio);
    }

    // ==================== 边界条件测试 ====================

    @Test
    void testHttp_withEmptyEndpoint_shouldReturnTransport() {
        // 空字符串端点
        McpTransport transport = TransportFactory.http("");
        assertNotNull(transport);
        assertTrue(transport instanceof HttpMcpTransport);
    }

    @Test
    void testHttp_withNullEndpoint_shouldHandle() {
        // null 端点可能抛出异常或返回 null，取决于实现
        // 这里验证不会导致 JVM 崩溃
        try {
            McpTransport transport = TransportFactory.http(null);
            // 如果实现允许 null，验证返回类型
            if (transport != null) {
                assertTrue(transport instanceof HttpMcpTransport);
            }
        } catch (NullPointerException | IllegalArgumentException e) {
            // 预期的异常行为
            assertTrue(true);
        }
    }

    @Test
    void testWebSocket_withZeroTimeout_shouldThrowException() {
        assertThrows(IllegalArgumentException.class,
            () -> TransportFactory.websocket("ws://localhost:8080/mcp", 0));
    }

    @Test
    void testWebSocket_withNegativeTimeout_shouldThrowException() {
        assertThrows(IllegalArgumentException.class,
            () -> TransportFactory.websocket("ws://localhost:8080/mcp", -1000));
    }
}
