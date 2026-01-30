package cloud.skills.mcp.protocol;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

/**
 * MCP 协议消息基类
 *
 * <p>基于 JSON-RPC 2.0 规范，MCP 使用请求-响应模式进行通信。
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class McpMessage {

    @JsonProperty("jsonrpc")
    private final String jsonrpc = "2.0";

    @JsonProperty("id")
    private final String id;

    protected McpMessage(String id) {
        this.id = id != null ? id : generateId();
    }

    protected McpMessage() {
        this.id = generateId();
    }

    private static String generateId() {
        return UUID.randomUUID().toString();
    }

    public String getJsonrpc() {
        return jsonrpc;
    }

    public String getId() {
        return id;
    }

    /**
     * MCP 请求消息
     */
    public static class Request extends McpMessage {

        @JsonProperty("method")
        private final String method;

        @JsonProperty("params")
        private final Object params;

        public Request(String method, Object params) {
            super();
            this.method = method;
            this.params = params;
        }

        public Request(String id, String method, Object params) {
            super(id);
            this.method = method;
            this.params = params;
        }

        public String getMethod() {
            return method;
        }

        public Object getParams() {
            return params;
        }
    }

    /**
     * MCP 响应消息
     */
    public static class Response extends McpMessage {

        @JsonProperty("result")
        private final Object result;

        @JsonProperty("error")
        private final Error error;

        public Response(String id, Object result) {
            super(id);
            this.result = result;
            this.error = null;
        }

        public Response(String id, Error error) {
            super(id);
            this.result = null;
            this.error = error;
        }

        public Response(String id, Object result, Error error) {
            super(id);
            this.result = result;
            this.error = error;
        }

        public Object getResult() {
            return result;
        }

        public Error getError() {
            return error;
        }

        public boolean isError() {
            return error != null;
        }

        public static Response success(String id, Object result) {
            return new Response(id, result);
        }

        public static Response error(String id, int code, String message) {
            return new Response(id, new Error(code, message));
        }
    }

    /**
     * MCP 通知消息（无需响应）
     */
    public static class Notification extends McpMessage {

        @JsonProperty("method")
        private final String method;

        @JsonProperty("params")
        private final Object params;

        public Notification(String method, Object params) {
            super();
            this.method = method;
            this.params = params;
        }

        public String getMethod() {
            return method;
        }

        public Object getParams() {
            return params;
        }
    }

    /**
     * MCP 错误信息
     */
    public static class Error {

        @JsonProperty("code")
        private final int code;

        @JsonProperty("message")
        private final String message;

        @JsonProperty("data")
        private final Object data;

        public Error(int code, String message) {
            this(code, message, null);
        }

        public Error(int code, String message, Object data) {
            this.code = code;
            this.message = message;
            this.data = data;
        }

        public int getCode() {
            return code;
        }

        public String getMessage() {
            return message;
        }

        public Object getData() {
            return data;
        }
    }

    /**
     * 标准错误代码
     */
    public interface ErrorCode {
        int PARSE_ERROR = -32700;
        int INVALID_REQUEST = -32600;
        int METHOD_NOT_FOUND = -32601;
        int INVALID_PARAMS = -32602;
        int INTERNAL_ERROR = -32603;
    }
}
