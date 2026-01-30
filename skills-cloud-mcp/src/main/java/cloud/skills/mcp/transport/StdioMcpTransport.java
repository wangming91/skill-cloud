package cloud.skills.mcp.transport;

import cloud.skills.mcp.protocol.McpMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * STDIO MCP 传输实现
 *
 * <p>基于标准输入/输出实现 MCP 消息传输，适用于进程间通信场景。
 * 特别适合：
 * <ul>
 *   <li>CLI 工具与 AI Agent 通信</li>
 *   <li>父子进程通信</li>
 *   <li>容器间通信</li>
 * </ul>
 *
 * <h3>通信协议</h3>
 * <pre>{@code
 * # 消息格式：每行一个 JSON 消息
 * {"jsonrpc":"2.0","id":"req-1","method":"test","params":{}}
 * {"jsonrpc":"2.0","id":"req-1","result":{"status":"ok"}}
 * }</pre>
 *
 * <h3>使用示例</h3>
 * <pre>{@code
 * // 创建 STDIO 传输
 * StdioMcpTransport transport = StdioMcpTransport.of();
 *
 * // 设置消息处理器
 * transport.setMessageHandler(new McpTransport.MessageHandler() {
 *     public McpMessage.Response handleRequest(McpMessage.Request request) {
 *         // 处理来自 stdin 的请求
 *         return new McpMessage.Response(request.id(), Map.of("result", "ok"), null);
 *     }
 *
 *     public void handleNotification(McpMessage.Notification notification) {
 *         // 处理通知
 *     }
 * });
 *
 * // 连接（启动 stdin 读取线程）
 * transport.connect();
 *
 * // 发送请求到 stdout
 * McpMessage.Request request = new McpMessage.Request("req-1", "test/method", Map.of());
 * CompletableFuture<McpMessage.Response> future = transport.sendRequest(request);
 * McpMessage.Response response = future.get();
 *
 * // 断开连接
 * transport.disconnect();
 * }</pre>
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 * @see McpTransport
 */
public class StdioMcpTransport implements McpTransport {

    private static final Logger log = LoggerFactory.getLogger(StdioMcpTransport.class);

    /** 默认字符集 */
    private static final String CHARSET = "UTF-8";

    /** 从 STDIN 读取的缓冲区大小 */
    private static final int BUFFER_SIZE = 8192;

    private final ObjectMapper objectMapper;
    private final ExecutorService executorService;
    private MessageHandler messageHandler;
    private volatile boolean connected = false;
    private volatile boolean running = false;
    private final ConcurrentHashMap<String, CompletableFuture<McpMessage.Response>> pendingRequests = new ConcurrentHashMap<>();

    private BufferedReader stdinReader;
    private PrintWriter stdoutWriter;
    private Thread stdinThread;

    /**
     * 创建 STDIO 传输实例
     */
    public StdioMcpTransport() {
        this.objectMapper = new ObjectMapper();
        this.executorService = Executors.newSingleThreadExecutor(r -> {
            Thread thread = new Thread(r, "stdio-transport-reader");
            thread.setDaemon(true);
            return thread;
        });
    }

    /**
     * 创建带自定义线程池的 STDIO 传输实例
     *
     * @param executorService 自定义线程池
     */
    public StdioMcpTransport(ExecutorService executorService) {
        this.objectMapper = new ObjectMapper();
        this.executorService = executorService;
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
            sendMessage(payload);
        } catch (Exception e) {
            log.error("Error sending STDIO request", e);
            pendingRequests.remove(request.getId());
            future.completeExceptionally(e);
        }

        return future;
    }

    @Override
    public void sendNotification(McpMessage.Notification notification) {
        if (!connected) {
            log.warn("Cannot send notification: not connected");
            return;
        }

        try {
            String payload = objectMapper.writeValueAsString(notification);
            sendMessage(payload);
        } catch (Exception e) {
            log.error("Error sending STDIO notification", e);
        }
    }

    @Override
    public void setMessageHandler(MessageHandler handler) {
        this.messageHandler = handler;
    }

    @Override
    public void connect() {
        if (connected) {
            log.debug("STDIO transport already connected");
            return;
        }

        try {
            // 初始化 stdin/stdout
            stdinReader = new BufferedReader(new InputStreamReader(System.in, CHARSET), BUFFER_SIZE);
            stdoutWriter = new PrintWriter(System.out, true);

            // 启动 stdin 读取线程
            running = true;
            connected = true;

            stdinThread = new Thread(this::readStdinLoop, "stdio-transport-reader");
            stdinThread.setDaemon(true);
            stdinThread.start();

            log.info("STDIO MCP transport connected");

        } catch (Exception e) {
            log.error("Failed to connect STDIO transport", e);
            throw new RuntimeException("Failed to connect STDIO transport", e);
        }
    }

    @Override
    public void disconnect() {
        if (!connected) {
            return;
        }

        running = false;
        connected = false;

        // 完成所有未完成的请求
        pendingRequests.forEach((id, future) -> {
            future.completeExceptionally(new IllegalStateException("Connection closed"));
        });
        pendingRequests.clear();

        // 停止读取线程
        if (stdinThread != null) {
            stdinThread.interrupt();
        }

        // 关闭资源
        try {
            if (stdoutWriter != null) {
                stdoutWriter.flush();
            }
        } catch (Exception e) {
            log.error("Error closing STDIO writer", e);
        }

        log.info("STDIO MCP transport disconnected");
    }

    @Override
    public boolean isConnected() {
        return connected;
    }

    /**
     * 发送消息到 stdout
     *
     * @param message JSON 格式的消息
     */
    private void sendMessage(String message) {
        if (stdoutWriter != null) {
            stdoutWriter.println(message);
            stdoutWriter.flush();
        }
    }

    /**
     * 从 stdin 读取消息的主循环
     */
    private void readStdinLoop() {
        try {
            String line;
            while (running && (line = stdinReader.readLine()) != null) {
                if (!line.isBlank()) {
                    handleIncomingMessage(line);
                }
            }
        } catch (Exception e) {
            if (running) {
                log.error("Error reading from stdin", e);
            }
        } finally {
            if (running) {
                disconnect();
            }
        }
    }

    /**
     * 处理接收到的消息
     *
     * @param messageJson JSON 格式的消息
     */
    private void handleIncomingMessage(String messageJson) {
        try {
            com.fasterxml.jackson.databind.JsonNode rootNode = objectMapper.readTree(messageJson);

            if (rootNode.has("id")) {
                // 这是一个响应消息
                handleResponse(rootNode);
            } else if (rootNode.has("method")) {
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
    private void handleResponse(com.fasterxml.jackson.databind.JsonNode rootNode) throws Exception {
        String id = rootNode.get("id").asText();

        CompletableFuture<McpMessage.Response> future = pendingRequests.remove(id);
        if (future == null) {
            log.warn("Received response for unknown request id: {}", id);
            return;
        }

        McpMessage.Response response;
        if (rootNode.has("error")) {
            // 错误响应
            com.fasterxml.jackson.databind.JsonNode errorNode = rootNode.get("error");
            int code = errorNode.get("code").asInt();
            String message = errorNode.get("message").asText();
            McpMessage.Error error = new McpMessage.Error(code, message, null);
            response = new McpMessage.Response(id, null, error);
        } else {
            // 成功响应
            Object result = objectMapper.treeToValue(rootNode.get("result"), Object.class);
            response = new McpMessage.Response(id, result, null);
        }

        future.complete(response);
    }

    /**
     * 处理请求或通知消息
     *
     * @param rootNode JSON 消息节点
     */
    private void handleRequestOrNotification(com.fasterxml.jackson.databind.JsonNode rootNode) throws Exception {
        if (messageHandler == null) {
            log.debug("No message handler set, ignoring incoming message");
            return;
        }

        String method = rootNode.get("method").asText();

        @SuppressWarnings("unchecked")
        Map<String, Object> params = rootNode.has("params")
            ? objectMapper.treeToValue(rootNode.get("params"), Map.class)
            : Map.of();

        if (rootNode.has("id")) {
            // 这是一个请求消息
            String id = rootNode.get("id").asText();
            McpMessage.Request request = new McpMessage.Request(id, method, params);

            McpMessage.Response response = messageHandler.handleRequest(request);
            if (response != null) {
                String responseJson = objectMapper.writeValueAsString(response);
                sendMessage(responseJson);
            }
        } else {
            // 这是一个通知消息
            McpMessage.Notification notification = new McpMessage.Notification(method, params);
            messageHandler.handleNotification(notification);
        }
    }

    /**
     * 创建 STDIO 传输的工厂方法
     *
     * @return StdioMcpTransport 实例
     */
    public static StdioMcpTransport of() {
        return new StdioMcpTransport();
    }

    /**
     * 创建带自定义线程池的 STDIO 传输
     *
     * @param executorService 自定义线程池
     * @return StdioMcpTransport 实例
     */
    public static StdioMcpTransport of(ExecutorService executorService) {
        return new StdioMcpTransport(executorService);
    }
}
