package cloud.skills.mcp.client;

import cloud.skills.mcp.transport.McpTransport;

/**
 * MCP 客户端提供者
 *
 * <p>简化 MCP 客户端的创建过程。
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public class McpClientProvider {

    private final String url;
    private final McpTransport transport;

    private McpClientProvider(Builder builder) {
        this.url = builder.url;
        this.transport = builder.transport;
    }

    public String getUrl() {
        return url;
    }

    public McpTransport getTransport() {
        return transport;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String url;
        private McpTransport transport;

        public Builder url(String url) {
            this.url = url;
            return this;
        }

        public Builder transport(McpTransport transport) {
            this.transport = transport;
            return this;
        }

        public McpClientProvider build() {
            if (url == null || url.isBlank()) {
                throw new IllegalArgumentException("url cannot be null or blank");
            }
            if (transport == null) {
                // 默认使用 HTTP 传输
                transport = new cloud.skills.mcp.transport.HttpMcpTransport(url);
            }
            return new McpClientProvider(this);
        }
    }
}
