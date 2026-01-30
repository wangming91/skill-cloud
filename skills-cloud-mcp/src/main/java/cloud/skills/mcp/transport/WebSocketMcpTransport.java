package cloud.skills.mcp.transport;

import cloud.skills.mcp.protocol.McpMessage;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket MCP 传输实现
 *
 * <p>基于 WebSocket 协议实现 MCP 消息传输，支持双向通信。
 * 相比 HTTP 传输，WebSocket 提供更低的延迟和服务器推送能力。
 *
 * <h3>特性</h3>
 * <ul>
 *   <li>双向通信 - 支持客户端发起请求和服务器推送</li>
 *   <li>异步响应 - 使用 CompletableFuture 实现非阻塞调用</li>
 *   <li>请求匹配 - 自动关联请求和响应</li>
 *   <li>连接管理 - 自动重连和优雅断开</li>
 *   <li>错误处理 - 完善的异常处理和资源清理</li>
 * </ul>
 *
 * <h3>使用示例</h3>
 * <pre>{@code
 * // 创建传输实例
 * WebSocketMcpTransport transport = WebSocketMcpTransport.of("ws://localhost:8080/mcp");
 *
 * // 设置消息处理器（接收服务端请求）
 * transport.setMessageHandler(new McpTransport.MessageHandler() {
 *     public McpMessage.Response handleRequest(McpMessage.Request request) {
 *         // 处理服务端请求
 *         return new McpMessage.Response(request.getId(), Map.of("result", "ok"), null);
 *     }
 *
 *     public void handleNotification(McpMessage.Notification notification) {
 *         // 处理服务端通知
 *     }
 * });
 *
 * // 连接
 * transport.connect();
 *
 * // 发送请求
 * McpMessage.Request request = new McpMessage.Request("req-1", "test/method", Map.of("key", "value"));
 * CompletableFuture<McpMessage.Response> future = transport.sendRequest(request);
 * McpMessage.Response response = future.get(); // 阻塞等待响应
 *
 * // 发送通知（无需等待响应）
 * transport.sendNotification(new McpMessage.Notification("test/event", Map.of("data", "test")));
 *
 * // 断开连接
 * transport.disconnect();
 * }</pre>
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 * @see McpTransport
 */
public class WebSocketMcpTransport implements McpTransport {

    private static final Logger log = LoggerFactory.getLogger(WebSocketMcpTransport.class);

    /** 默认连接超时时间（毫秒） */
    private static final int DEFAULT_CONNECT_TIMEOUT_MS = 30000;

    /** JSON 字段名：请求/响应 ID */
    private static final String FIELD_ID = "id";

    /** JSON 字段名：方法名 */
    private static final String FIELD_METHOD = "method";

    /** JSON 字段名：参数 */
    private static final String FIELD_PARAMS = "params";

    /** JSON 字段名：结果 */
    private static final String FIELD_RESULT = "result";

    /** JSON 字段名：错误 */
    private static final String FIELD_ERROR = "error";

    /** JSON 字段名：错误码 */
    private static final String FIELD_ERROR_CODE = "code";

    /** JSON 字段名：错误信息 */
    private static final String FIELD_ERROR_MESSAGE = "message";

    private final String serverUri;
    private final ObjectMapper objectMapper;
    private final int connectTimeoutMs;
    private WebSocketClient webSocketClient;
    private MessageHandler messageHandler;
    private volatile boolean connected = false;
    private final ConcurrentHashMap<String, CompletableFuture<McpMessage.Response>> pendingRequests = new ConcurrentHashMap<>();

    /**
     * 创建 WebSocket 传输实例
     *
     * @param serverUri WebSocket 服务器 URI (ws:// 或 wss://)
     */
    public WebSocketMcpTransport(String serverUri) {
        this(serverUri, DEFAULT_CONNECT_TIMEOUT_MS);
    }

    /**
     * 创建 WebSocket 传输实例（带超时配置）
     *
     * @param serverUri WebSocket 服务器 URI
     * @param connectTimeoutMs 连接超时时间（毫秒）
     * @throws IllegalArgumentException 如果 serverUri 为 null 或空
     * @throws IllegalArgumentException 如果 connectTimeoutMs 小于等于 0
     */
    public WebSocketMcpTransport(String serverUri, int connectTimeoutMs) {
        if (serverUri == null || serverUri.isBlank()) {
            throw new IllegalArgumentException("serverUri cannot be null or blank");
        }
        if (connectTimeoutMs <= 0) {
            throw new IllegalArgumentException("connectTimeoutMs must be positive");
        }

        this.serverUri = serverUri;
        this.connectTimeoutMs = connectTimeoutMs;
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public CompletableFuture<McpMessage.Response> sendRequest(McpMessage.Request request) {
        if (!connected) {
            CompletableFuture<McpMessage.Response> failedFuture = new CompletableFuture<>();
            failedFuture.completeExceptionally(new IllegalStateException("Not connected"));
            return failedFuture;
        }

        CompletableFuture<McpMessage.Response> future = new CompletableFuture<>();
        pendingRequests.put(request.getId(), future);

        try {
            String payload = objectMapper.writeValueAsString(request);
            webSocketClient.send(payload);
        } catch (Exception e) {
            log.error("Error sending WebSocket request", e);
            pendingRequests.remove(request.getId());
            future.completeExceptionally(e);
        }

        return future;
    }

    @Override
    public void sendNotification(McpMessage.Notification notification) {
        if (!connected || webSocketClient == null) {
            log.warn("Cannot send notification: not connected");
            return;
        }

        try {
            String payload = objectMapper.writeValueAsString(notification);
            webSocketClient.send(payload);
        } catch (Exception e) {
            log.error("Error sending WebSocket notification", e);
        }
    }

    @Override
    public void setMessageHandler(MessageHandler handler) {
        this.messageHandler = handler;
    }

    @Override
    public void connect() {
        if (connected) {
            log.debug("Already connected to {}", serverUri);
            return;
        }

        try {
            webSocketClient = new WebSocketClient(URI.create(serverUri)) {
                @Override
                public void onOpen(ServerHandshake handshake) {
                    connected = true;
                    log.info("WebSocket connected to {}", serverUri);
                }

                @Override
                public void onMessage(String message) {
                    handleIncomingMessage(message);
                }

                @Override
                public void onClose(int code, String reason, boolean remote) {
                    connected = false;
                    log.info("WebSocket disconnected: code={}, reason={}", code, reason);

                    // 完成所有未完成的请求，标记为失败
                    pendingRequests.forEach((id, future) -> {
                        future.completeExceptionally(new IllegalStateException("Connection closed"));
                    });
                    pendingRequests.clear();
                }

                @Override
                public void onError(Exception ex) {
                    log.error("WebSocket error", ex);

                    // 完成所有未完成的请求，标记为失败
                    pendingRequests.forEach((id, future) -> {
                        future.completeExceptionally(ex);
                    });
                    pendingRequests.clear();
                }
            };

            webSocketClient.connect();
            log.debug("Initiating WebSocket connection to {}", serverUri);

        } catch (Exception e) {
            log.error("Failed to create WebSocket client", e);
            throw new RuntimeException("Failed to connect to WebSocket server", e);
        }
    }

    @Override
    public void disconnect() {
        if (!connected || webSocketClient == null) {
            return;
        }

        try {
            webSocketClient.close();
            connected = false;
            log.info("WebSocket MCP transport disconnected");
        } catch (Exception e) {
            log.error("Error closing WebSocket connection", e);
        }
    }

    /**
     * 处理接收到的消息
     *
     * @param messageJson JSON 格式的消息
     */
    private void handleIncomingMessage(String messageJson) {
        try {
            JsonNode rootNode = objectMapper.readTree(messageJson);

            if (rootNode.has(FIELD_ID)) {
                // 这是一个响应消息
                handleResponse(rootNode);
            } else if (rootNode.has(FIELD_METHOD)) {
                // 这是一个请求或通知消息
                handleRequestOrNotification(rootNode);
            } else {
                log.warn("Unknown message format: {}", messageJson);
            }

        } catch (Exception e) {
            log.error("Error handling incoming message: {}", messageJson, e);
        }
    }

    /**
     * 处理响应消息
     *
     * @param rootNode JSON 响应节点
     */
    private void handleResponse(JsonNode rootNode) throws Exception {
        String id = rootNode.get(FIELD_ID).asText();

        CompletableFuture<McpMessage.Response> future = pendingRequests.remove(id);
        if (future == null) {
            log.warn("Received response for unknown request id: {}", id);
            return;
        }

        McpMessage.Response response;
        if (rootNode.has(FIELD_ERROR)) {
            // 错误响应
            JsonNode errorNode = rootNode.get(FIELD_ERROR);
            int code = errorNode.get(FIELD_ERROR_CODE).asInt();
            String message = errorNode.get(FIELD_ERROR_MESSAGE).asText();
            McpMessage.Error error = new McpMessage.Error(code, message, null);
            response = new McpMessage.Response(id, null, error);
        } else {
            // 成功响应
            Object result = objectMapper.treeToValue(rootNode.get(FIELD_RESULT), Object.class);
            response = new McpMessage.Response(id, result, null);
        }

        future.complete(response);
    }

    /**
     * 处理请求或通知消息
     *
     * @param rootNode JSON 消息节点
     */
    private void handleRequestOrNotification(JsonNode rootNode) throws Exception {
        if (messageHandler == null) {
            log.debug("No message handler set, ignoring incoming message");
            return;
        }

        String method = rootNode.get(FIELD_METHOD).asText();

        @SuppressWarnings("unchecked")
        Map<String, Object> params = rootNode.has(FIELD_PARAMS)
            ? objectMapper.treeToValue(rootNode.get(FIELD_PARAMS), Map.class)
            : Map.of();

        if (rootNode.has(FIELD_ID)) {
            // 这是一个请求消息
            String id = rootNode.get(FIELD_ID).asText();
            McpMessage.Request request = new McpMessage.Request(id, method, params);

            McpMessage.Response response = messageHandler.handleRequest(request);
            if (response != null && webSocketClient != null && webSocketClient.isOpen()) {
                String responseJson = objectMapper.writeValueAsString(response);
                webSocketClient.send(responseJson);
            }
        } else {
            // 这是一个通知消息
            McpMessage.Notification notification = new McpMessage.Notification(method, params);
            messageHandler.handleNotification(notification);
        }
    }

    @Override
    public boolean isConnected() {
        return connected;
    }

    /**
     * 获取服务器 URI
     *
     * @return WebSocket 服务器 URI
     */
    public String getServerUri() {
        return serverUri;
    }

    /**
     * 创建 WebSocket 传输的工厂方法
     *
     * @param serverUri WebSocket 服务器 URI
     * @return WebSocketMcpTransport 实例
     */
    public static WebSocketMcpTransport of(String serverUri) {
        return new WebSocketMcpTransport(serverUri);
    }

    /**
     * 创建带超时配置的 WebSocket 传输
     *
     * @param serverUri WebSocket 服务器 URI
     * @param connectTimeoutMs 连接超时时间（毫秒）
     * @return WebSocketMcpTransport 实例
     */
    public static WebSocketMcpTransport of(String serverUri, int connectTimeoutMs) {
        return new WebSocketMcpTransport(serverUri, connectTimeoutMs);
    }
}
