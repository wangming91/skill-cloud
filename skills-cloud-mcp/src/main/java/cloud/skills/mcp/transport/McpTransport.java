package cloud.skills.mcp.transport;

import cloud.skills.mcp.protocol.McpMessage;

import java.util.concurrent.CompletableFuture;

/**
 * MCP 传输层接口
 *
 * <p>定义 MCP 消息的传输方式，支持：
 * <ul>
 *   <li>HTTP/HTTPS</li>
 *   <li>WebSocket</li>
 *   <li>STDIO（进程间通信）</li>
 * </ul>
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public interface McpTransport {

    /**
     * 发送请求并等待响应
     *
     * @param request 请求消息
     * @return 响应消息的 Future
     */
    CompletableFuture<McpMessage.Response> sendRequest(McpMessage.Request request);

    /**
     * 发送通知（无需响应）
     *
     * @param notification 通知消息
     */
    void sendNotification(McpMessage.Notification notification);

    /**
     * 设置消息处理器
     *
     * @param handler 消息处理器
     */
    void setMessageHandler(MessageHandler handler);

    /**
     * 连接到服务端
     */
    void connect();

    /**
     * 断开连接
     */
    void disconnect();

    /**
     * 判断是否已连接
     *
     * @return true 表示已连接
     */
    boolean isConnected();

    /**
     * 消息处理器接口
     */
    interface MessageHandler {

        /**
         * 处理请求消息
         *
         * @param request 请求消息
         * @return 响应消息，返回 null 表示不响应
         */
        McpMessage.Response handleRequest(McpMessage.Request request);

        /**
         * 处理通知消息
         *
         * @param notification 通知消息
         */
        void handleNotification(McpMessage.Notification notification);
    }

    /**
     * 传输类型
     */
    enum TransportType {
        /**
         * HTTP/HTTPS
         */
        HTTP,

        /**
         * WebSocket
         */
        WEBSOCKET,

        /**
         * STDIO（进程间通信）
         */
        STDIO
    }
}
