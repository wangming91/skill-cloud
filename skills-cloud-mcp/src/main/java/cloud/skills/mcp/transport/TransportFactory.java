package cloud.skills.mcp.transport;

/**
 * 传输层工厂
 *
 * <p>提供统一的方法创建不同类型的 MCP 传输实例。
 * 支持的传输协议：
 * <ul>
 *   <li>HTTP/HTTPS - 基于 HTTP POST 的请求-响应模式</li>
 *   <li>WebSocket - 基于 WebSocket 的双向通信</li>
 *   <li>STDIO - 进程间通信（待实现）</li>
 * </ul>
 *
 * <h3>使用示例</h3>
 * <pre>{@code
 * // HTTP 传输
 * McpTransport httpTransport = TransportFactory.http("http://localhost:8080/mcp");
 *
 * // WebSocket 传输
 * McpTransport wsTransport = TransportFactory.websocket("ws://localhost:8080/mcp");
 *
 * // 带超时配置的 WebSocket
 * McpTransport wsTransport = TransportFactory.websocket("ws://localhost:8080/mcp", 5000);
 * }</pre>
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public final class TransportFactory {

    private TransportFactory() {
        // 工具类，禁止实例化
    }

    /**
     * 创建 HTTP 传输
     *
     * @param endpoint 服务端点 URL
     * @return HTTP 传输实例
     */
    public static McpTransport http(String endpoint) {
        return new HttpMcpTransport(endpoint);
    }

    /**
     * 创建 WebSocket 传输
     *
     * @param endpoint WebSocket 服务端点 URL (ws:// 或 wss://)
     * @return WebSocket 传输实例
     */
    public static McpTransport websocket(String endpoint) {
        return new WebSocketMcpTransport(endpoint);
    }

    /**
     * 创建带超时配置的 WebSocket 传输
     *
     * @param endpoint WebSocket 服务端点 URL (ws:// 或 wss://)
     * @param connectTimeoutMs 连接超时时间（毫秒）
     * @return WebSocket 传输实例
     */
    public static McpTransport websocket(String endpoint, int connectTimeoutMs) {
        return new WebSocketMcpTransport(endpoint, connectTimeoutMs);
    }

    /**
     * 创建 STDIO 传输
     *
     * @return STDIO 传输实例
     */
    public static McpTransport stdio() {
        return new StdioMcpTransport();
    }

    /**
     * 创建带自定义线程池的 STDIO 传输
     *
     * @param executorService 自定义线程池
     * @return STDIO 传输实例
     */
    public static McpTransport stdio(java.util.concurrent.ExecutorService executorService) {
        return new StdioMcpTransport(executorService);
    }
}
