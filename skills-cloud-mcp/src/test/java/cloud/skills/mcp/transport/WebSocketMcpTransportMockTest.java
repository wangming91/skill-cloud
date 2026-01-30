package cloud.skills.mcp.transport;

import cloud.skills.mcp.protocol.McpMessage;
import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.URI;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * WebSocketMcpTransport Mock 测试
 * <p>
 * 使用 mock WebSocket 客户端进行单元测试，避免真实网络依赖
 */
class WebSocketMcpTransportMockTest {

    private static final int TEST_PORT = 18080;
    private static final String TEST_URI = "ws://localhost:" + TEST_PORT;

    private MockWebSocketServer testServer;
    private WebSocketMcpTransport transport;

    /**
     * Mock WebSocket 服务器 - 使用真实服务器但简化实现
     */
    private static class MockWebSocketServer extends WebSocketServer {

        private final AtomicBoolean requestReceived = new AtomicBoolean(false);
        private final AtomicReference<McpMessage.Request> lastRequest = new AtomicReference<>();
        private final AtomicInteger connectionCount = new AtomicInteger(0);

        public MockWebSocketServer(int port) {
            super(new InetSocketAddress(port));
        }

        @Override
        public void onOpen(WebSocket conn, ClientHandshake handshake) {
            connectionCount.incrementAndGet();
        }

        @Override
        public void onClose(WebSocket conn, int code, String reason, boolean remote) {
            connectionCount.decrementAndGet();
        }

        @Override
        public void onMessage(WebSocket conn, String message) {
            // 简单响应
            try {
                if (message.contains("\"id\"")) {
                    com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                    @SuppressWarnings("unchecked")
                    Map<String, Object> data = mapper.readValue(message, Map.class);
                    String id = (String) data.get("id");

                    McpMessage.Response response = McpMessage.Response.success(id, Map.of("status", "ok"));
                    String responseJson = mapper.writeValueAsString(response);
                    conn.send(responseJson);

                    lastRequest.set(new McpMessage.Request(id, (String) data.get("method"),
                            (Map<String, Object>) data.get("params")));
                    requestReceived.set(true);
                }
            } catch (Exception e) {
                // 忽略
            }
        }

        @Override
        public void onError(WebSocket conn, Exception ex) {
            // 静默处理
        }

        @Override
        public void onStart() {
            setConnectionLostTimeout(0);
        }

        public boolean wasRequestReceived() {
            return requestReceived.get();
        }

        public int getConnectionCount() {
            return connectionCount.get();
        }

        public void reset() {
            requestReceived.set(false);
            lastRequest.set(null);
        }
    }

    @BeforeEach
    void setUp() throws Exception {
        // 启动 mock 服务器
        testServer = new MockWebSocketServer(TEST_PORT);
        testServer.start();

        // 等待服务器启动
        Thread.sleep(200);

        // 创建传输实例
        transport = new WebSocketMcpTransport(TEST_URI);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (transport != null) {
            try {
                transport.disconnect();
            } catch (Exception e) {
                // 忽略
            }
        }
        if (testServer != null) {
            testServer.stop();
        }
    }

    // ==================== 构造函数测试 ====================

    @Test
    void testConstructor_withValidUri() {
        WebSocketMcpTransport t = new WebSocketMcpTransport("ws://localhost:8080");
        assertEquals("ws://localhost:8080", t.getServerUri());
    }

    @Test
    void testConstructor_withValidUriAndTimeout() {
        WebSocketMcpTransport t = new WebSocketMcpTransport("ws://localhost:8080", 5000);
        assertEquals("ws://localhost:8080", t.getServerUri());
    }

    @Test
    void testConstructor_withNullUri_shouldThrowException() {
        assertThrows(IllegalArgumentException.class, () -> new WebSocketMcpTransport(null));
    }

    @Test
    void testConstructor_withBlankUri_shouldThrowException() {
        assertThrows(IllegalArgumentException.class, () -> new WebSocketMcpTransport("  "));
    }

    @Test
    void testConstructor_withInvalidTimeout_shouldThrowException() {
        assertThrows(IllegalArgumentException.class, () -> new WebSocketMcpTransport("ws://localhost:8080", 0));
        assertThrows(IllegalArgumentException.class, () -> new WebSocketMcpTransport("ws://localhost:8080", -100));
    }

    // ==================== 工厂方法测试 ====================

    @Test
    void testFactoryMethod_of() {
        WebSocketMcpTransport t = WebSocketMcpTransport.of("ws://localhost:8080");
        assertNotNull(t);
        assertEquals("ws://localhost:8080", t.getServerUri());
    }

    @Test
    void testFactoryMethod_ofWithTimeout() {
        WebSocketMcpTransport t = WebSocketMcpTransport.of("ws://localhost:8080", 10000);
        assertNotNull(t);
        assertEquals("ws://localhost:8080", t.getServerUri());
    }

    // ==================== 基本状态测试 ====================

    @Test
    void testInitialState_notConnected() {
        assertFalse(transport.isConnected());
    }

    // ==================== 异常处理测试 ====================

    @Test
    void testSendRequest_whenNotConnected_shouldThrowException() {
        McpMessage.Request request = new McpMessage.Request("req-1", "test/method", Map.of());

        CompletableFuture<McpMessage.Response> future = transport.sendRequest(request);

        assertThrows(Exception.class, () -> {
            future.get(1, TimeUnit.SECONDS);
        });
    }

    @Test
    void testSendNotification_whenNotConnected_shouldHandleGracefully() {
        McpMessage.Notification notification = new McpMessage.Notification("test/event", Map.of());

        // 不应该抛出异常
        assertDoesNotThrow(() -> transport.sendNotification(notification));
    }

    @Test
    void testDisconnect_whenNotConnected_shouldBeIdempotent() {
        assertFalse(transport.isConnected());

        // 多次断开不应该抛出异常
        assertDoesNotThrow(() -> transport.disconnect());
        assertDoesNotThrow(() -> transport.disconnect());
    }

    // ==================== MessageHandler 测试 ====================

    @Test
    void testSetMessageHandler_shouldStoreHandler() {
        McpTransport.MessageHandler handler = new McpTransport.MessageHandler() {
            @Override
            public McpMessage.Response handleRequest(McpMessage.Request request) {
                return null;
            }

            @Override
            public void handleNotification(McpMessage.Notification notification) {
                // 空
            }
        };

        assertDoesNotThrow(() -> transport.setMessageHandler(handler));
    }

    @Test
    void testSetMessageHandler_withNull_shouldClearHandler() {
        assertDoesNotThrow(() -> transport.setMessageHandler(null));
    }
}
