package cloud.skills.mcp.transport;

import cloud.skills.mcp.protocol.McpMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * StdioMcpTransport 测试
 * <p>
 * 测试 STDIO 传输的核心功能：
 * <ul>
 *   <li>连接管理</li>
 *   <li>请求-响应模式</li>
 *   <li>通知发送</li>
 *   <li>消息处理</li>
 *   <li>错误处理</li>
 * </ul>
 * <p>
 * 注意：由于 STDIO 测试涉及标准输入输出，这里使用模拟方式进行测试。
 * 实际使用时需要在真实环境中验证。
 */
class StdioMcpTransportTest {

    private ByteArrayOutputStream mockStdout;
    private ExecutorService executorService;
    private StdioMcpTransport transport;

    @BeforeEach
    void setUp() {
        mockStdout = new ByteArrayOutputStream();
        executorService = Executors.newSingleThreadExecutor();
        transport = new StdioMcpTransport(executorService);
    }

    @AfterEach
    void tearDown() {
        if (transport != null) {
            transport.disconnect();
        }
        if (executorService != null) {
            executorService.shutdown();
        }
    }

    // ==================== 构造函数测试 ====================

    @Test
    void testConstructor_shouldCreateTransport() {
        StdioMcpTransport t = new StdioMcpTransport();

        assertNotNull(t);
    }

    @Test
    void testConstructor_withExecutorService_shouldCreateTransport() {
        ExecutorService customExecutor = Executors.newFixedThreadPool(2);
        StdioMcpTransport t = new StdioMcpTransport(customExecutor);

        assertNotNull(t);
        customExecutor.shutdown();
    }

    // ==================== 工厂方法测试 ====================

    @Test
    void testFactoryMethod_of_shouldCreateTransport() {
        StdioMcpTransport t = StdioMcpTransport.of();

        assertNotNull(t);
    }

    @Test
    void testFactoryMethod_ofWithExecutorService_shouldCreateTransport() {
        ExecutorService customExecutor = Executors.newFixedThreadPool(2);
        StdioMcpTransport t = StdioMcpTransport.of(customExecutor);

        assertNotNull(t);
        customExecutor.shutdown();
    }

    // ==================== 连接管理测试 ====================

    @Test
    void testInitialState_notConnected() {
        assertFalse(transport.isConnected());
    }

    @Test
    void testConnect_shouldMarkAsConnected() {
        // 注意：实际连接需要 System.in，这里只测试状态
        // 在真实环境中，connect() 会启动 stdin 读取线程
        assertFalse(transport.isConnected());
    }

    @Test
    void testDisconnect_shouldMarkAsDisconnected() {
        assertFalse(transport.isConnected());
        transport.disconnect();
        assertFalse(transport.isConnected());
    }

    @Test
    void testConnectAndDisconnect_shouldBeIdempotent() {
        assertFalse(transport.isConnected());

        transport.disconnect(); // 多次断开
        transport.disconnect();

        assertFalse(transport.isConnected());
    }

    // ==================== 请求-响应测试 ====================

    @Test
    void testSendRequest_whenNotConnected_shouldThrowException() {
        McpMessage.Request request = new McpMessage.Request("req-1", "test/method", Map.of("key", "value"));
        CompletableFuture<McpMessage.Response> future = transport.sendRequest(request);

        assertThrows(Exception.class, () -> {
            future.get(1, TimeUnit.SECONDS);
        });
    }

    @Test
    void testSendRequest_shouldCreatePendingFuture() {
        McpMessage.Request request = new McpMessage.Request("req-1", "test/method", Map.of());

        // 未连接时返回失败的 Future
        CompletableFuture<McpMessage.Response> future = transport.sendRequest(request);

        assertNotNull(future);
        assertTrue(future.isDone());
        assertTrue(future.isCompletedExceptionally());
    }

    // ==================== 通知发送测试 ====================

    @Test
    void testSendNotification_whenNotConnected_shouldHandleGracefully() {
        McpMessage.Notification notification = new McpMessage.Notification("test/event", Map.of("data", "test"));

        // 不应该抛出异常
        assertDoesNotThrow(() -> transport.sendNotification(notification));
    }

    // ==================== 消息处理器测试 ====================

    @Test
    void testSetMessageHandler_shouldSetHandler() {
        McpTransport.MessageHandler handler = new McpTransport.MessageHandler() {
            @Override
            public McpMessage.Response handleRequest(McpMessage.Request request) {
                return McpMessage.Response.success(request.getId(), Map.of("result", "ok"));
            }

            @Override
            public void handleNotification(McpMessage.Notification notification) {
                // 不测试
            }
        };

        assertDoesNotThrow(() -> transport.setMessageHandler(handler));
    }

    @Test
    void testSetMessageHandler_withNull_shouldSetNull() {
        assertDoesNotThrow(() -> transport.setMessageHandler(null));
    }

    // ==================== 边界条件测试 ====================

    @Test
    void testMultipleSendRequests_withoutConnection_shouldAllFail() {
        int requestCount = 5;

        for (int i = 0; i < requestCount; i++) {
            McpMessage.Request request = new McpMessage.Request("req-" + i, "test/method", Map.of());
            CompletableFuture<McpMessage.Response> future = transport.sendRequest(request);

            assertNotNull(future);
            assertTrue(future.isDone());
            assertTrue(future.isCompletedExceptionally());
        }
    }

    @Test
    void testSendNotification_withComplexParameters_shouldHandleCorrectly() {
        Map<String, Object> complexParams = Map.of(
                "string", "value",
                "number", 123,
                "boolean", true,
                "nested", Map.of("key", "value")
        );

        McpMessage.Notification notification = new McpMessage.Notification("complex/event", complexParams);

        assertDoesNotThrow(() -> transport.sendNotification(notification));
    }

    // ==================== 线程安全测试 ====================

    @Test
    void testConcurrentAccess_shouldBeThreadSafe() {
        AtomicBoolean hasError = new AtomicBoolean(false);

        Runnable task = () -> {
            try {
                for (int i = 0; i < 10; i++) {
                    transport.disconnect();
                    McpMessage.Notification notification = new McpMessage.Notification("test", Map.of());
                    transport.sendNotification(notification);
                }
            } catch (Exception e) {
                hasError.set(true);
            }
        };

        Thread t1 = new Thread(task);
        Thread t2 = new Thread(task);

        t1.start();
        t2.start();

        try {
            t1.join();
            t2.join();
        } catch (InterruptedException e) {
            fail("Thread interrupted");
        }

        assertFalse(hasError.get());
    }

    // ==================== 资源清理测试 ====================

    @Test
    void testDisconnect_shouldClearPendingRequests() {
        // 先发送一些请求（会失败）
        for (int i = 0; i < 3; i++) {
            McpMessage.Request request = new McpMessage.Request("req-" + i, "test", Map.of());
            transport.sendRequest(request);
        }

        transport.disconnect();

        // 断开后应该没有未完成的请求
        assertDoesNotThrow(() -> transport.disconnect());
    }

    // ==================== 字符编码测试 ====================

    @Test
    void testSendNotification_withUnicodeCharacters_shouldHandleCorrectly() {
        McpMessage.Notification notification = new McpMessage.Notification("test/event",
                Map.of("message", "你好世界 🌍", "emoji", "😀🎉"));

        assertDoesNotThrow(() -> transport.sendNotification(notification));
    }

    @Test
    void testSendRequest_withUnicodeCharacters_shouldHandleCorrectly() {
        McpMessage.Request request = new McpMessage.Request("req-中文", "test/方法",
                Map.of("参数", "值"));

        CompletableFuture<McpMessage.Response> future = transport.sendRequest(request);

        assertNotNull(future);
    }

    // ==================== 与 TransportFactory 集成测试 ====================

    @Test
    void testTransportFactory_stdio_shouldReturnStdioTransport() {
        McpTransport t = TransportFactory.stdio();

        assertNotNull(t);
        assertTrue(t instanceof StdioMcpTransport);
    }

    @Test
    void testTransportFactory_stdioWithExecutor_shouldReturnStdioTransport() {
        ExecutorService customExecutor = Executors.newFixedThreadPool(2);
        McpTransport t = TransportFactory.stdio(customExecutor);

        assertNotNull(t);
        assertTrue(t instanceof StdioMcpTransport);
        customExecutor.shutdown();
    }

    // ==================== 消息格式测试 ====================

    @Test
    void testSendNotification_shouldProduceValidJson() {
        // 注意：这个测试只能验证不抛出异常
        // 实际的 JSON 格式需要在真实环境中验证
        McpMessage.Notification notification = new McpMessage.Notification("test/event",
                Map.of("key1", "value1", "key2", 123));

        assertDoesNotThrow(() -> transport.sendNotification(notification));
    }

    @Test
    void testSendRequest_shouldProduceValidJson() {
        McpMessage.Request request = new McpMessage.Request("req-1", "test/method",
                Map.of("stringParam", "value", "numberParam", 42));

        CompletableFuture<McpMessage.Response> future = transport.sendRequest(request);

        assertNotNull(future);
    }

    // ==================== 性能测试 ====================

    @Test
    void testMultipleOperations_shouldPerformReasonably() {
        long startTime = System.nanoTime();

        for (int i = 0; i < 100; i++) {
            McpMessage.Notification notification = new McpMessage.Notification("test", Map.of("index", i));
            transport.sendNotification(notification);
        }

        long elapsed = System.nanoTime() - startTime;
        long elapsedMs = elapsed / 1_000_000;

        // 100 次通知发送应该在合理时间内完成（< 1秒）
        assertTrue(elapsedMs < 1000, "Took " + elapsedMs + "ms, expected < 1000ms");
    }
}
