package cloud.skills.mcp.transport;

import cloud.skills.mcp.protocol.McpMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.hc.client5.http.classic.methods.HttpPost;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * HTTP MCP 传输实现
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public class HttpMcpTransport implements McpTransport {

    private static final Logger log = LoggerFactory.getLogger(HttpMcpTransport.class);

    private final String endpoint;
    private final ObjectMapper objectMapper;
    private final CloseableHttpClient httpClient;
    private MessageHandler messageHandler;
    private volatile boolean connected = false;
    private final ConcurrentHashMap<String, CompletableFuture<McpMessage.Response>> pendingRequests = new ConcurrentHashMap<>();

    public HttpMcpTransport(String endpoint) {
        this.endpoint = endpoint;
        this.objectMapper = new ObjectMapper();
        this.httpClient = HttpClients.createDefault();
    }

    @Override
    public CompletableFuture<McpMessage.Response> sendRequest(McpMessage.Request request) {
        CompletableFuture<McpMessage.Response> future = new CompletableFuture<>();
        pendingRequests.put(request.getId(), future);

        try {
            String payload = objectMapper.writeValueAsString(request);
            HttpPost httpPost = new HttpPost(endpoint);
            httpPost.setEntity(new StringEntity(payload, ContentType.APPLICATION_JSON));
            httpPost.setHeader("Accept", ContentType.APPLICATION_JSON.getMimeType());

            try (CloseableHttpResponse response = httpClient.execute(httpPost)) {
                String responseBody = new String(response.getEntity().getContent().readAllBytes());
                McpMessage.Response mcpResponse = objectMapper.readValue(responseBody, McpMessage.Response.class);
                future.complete(mcpResponse);
            }

        } catch (Exception e) {
            log.error("Error sending HTTP request", e);
            future.completeExceptionally(e);
        } finally {
            pendingRequests.remove(request.getId());
        }

        return future;
    }

    @Override
    public void sendNotification(McpMessage.Notification notification) {
        try {
            String payload = objectMapper.writeValueAsString(notification);
            HttpPost httpPost = new HttpPost(endpoint);
            httpPost.setEntity(new StringEntity(payload, ContentType.APPLICATION_JSON));
            httpPost.setHeader("Accept", ContentType.APPLICATION_JSON.getMimeType());

            httpClient.execute(httpPost, response -> {
                // 通知不需要等待响应
                return null;
            });

        } catch (Exception e) {
            log.error("Error sending HTTP notification", e);
        }
    }

    @Override
    public void setMessageHandler(MessageHandler handler) {
        this.messageHandler = handler;
    }

    @Override
    public void connect() {
        this.connected = true;
        log.info("HTTP MCP transport connected to: {}", endpoint);
    }

    @Override
    public void disconnect() {
        this.connected = false;
        try {
            httpClient.close();
        } catch (IOException e) {
            log.error("Error closing HTTP client", e);
        }
        log.info("HTTP MCP transport disconnected");
    }

    @Override
    public boolean isConnected() {
        return connected;
    }

    /**
     * 创建 HTTP 传输的工厂方法
     */
    public static HttpMcpTransport of(String endpoint) {
        return new HttpMcpTransport(endpoint);
    }
}
