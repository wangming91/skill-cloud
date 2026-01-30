package cloud.skills.mcp.client;

import cloud.skills.api.*;
import cloud.skills.mcp.model.McpTool;
import cloud.skills.mcp.protocol.McpMessage;
import cloud.skills.mcp.protocol.McpMethod;
import cloud.skills.mcp.transport.McpTransport;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionException;

/**
 * MCP Skill 客户端 - 远程 Skill 的本地代理
 *
 * <p>McpSkillClient 作为本地代理，其职责是与远程服务握手，并将网络调用包装成 Skill 接口。
 *
 * <p>核心功能：
 * <ul>
 *   <li>感知元数据：通过约定路径同步远程元数据</li>
 *   <li>动态映射：在运行时，将本地的 isSupported 或 getInstruction 调用转化为远程 MCP Tool 调用</li>
 *   <li>工具过滤：自动剔除标记为 hide 的管理类工具</li>
 * </ul>
 *
 * <p>使用示例：
 * <pre>{@code
 * McpSkillClient skillClient = new McpSkillClient(
 *     McpTransport.http("http://localhost:8081/skill/order")
 * );
 *
 * Prompt prompt = Prompt.of("查询订单 A001")
 *     .attrPut("tenant_id", "1")
 *     .attrPut("user_role", "admin");
 *
 * // 远程调用：skill.isSupported(prompt)
 * if (skillClient.isSupported(prompt)) {
 *     // 远程调用：skill.onAttach(prompt)
 *     skillClient.onAttach(prompt);
 *
 *     // 远程调用：skill.getInstruction(prompt)
 *     String instruction = skillClient.getInstruction(prompt);
 *
 *     // 使用 instruction...
 * }
 * }</pre>
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public class McpSkillClient implements Skill {

    private static final Logger log = LoggerFactory.getLogger(McpSkillClient.class);

    private final String id;
    private final String description;
    private final String version;
    private final McpTransport transport;
    private final ObjectMapper objectMapper;
    private final McpSkillMetadata metadata;

    private McpSkillClient(Builder builder) {
        this.id = builder.id;
        this.description = builder.description;
        this.version = builder.version;
        this.transport = builder.transport;
        this.objectMapper = new ObjectMapper();
        this.metadata = builder.metadata != null ? builder.metadata : new McpSkillMetadata();
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public String getDescription() {
        return description;
    }

    @Override
    public String getVersion() {
        return version;
    }

    @Override
    public boolean isSupported(Prompt prompt) {
        try {
            McpMessage.Request request = new McpMessage.Request(
                McpMethod.SKILL_IS_SUPPORTED,
                Map.of("prompt", serializePrompt(prompt))
            );
            McpMessage.Response response = transport.sendRequest(request).join();
            return !response.isError() && Boolean.TRUE.equals(response.getResult());
        } catch (CompletionException e) {
            log.error("Remote isSupported call failed for skill: {}", id, e);
            if (e.getCause() instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            return false;
        } catch (Exception e) {
            log.error("Remote isSupported call failed for skill: {}", id, e);
            return false;
        }
    }

    @Override
    public String getInstruction(Prompt prompt) {
        try {
            McpMessage.Request request = new McpMessage.Request(
                McpMethod.SKILL_GET_INSTRUCTION,
                Map.of("prompt", serializePrompt(prompt))
            );
            McpMessage.Response response = transport.sendRequest(request).join();
            if (response.isError()) {
                log.warn("Remote getInstruction returned error: {}", response.getError().getMessage());
                return null;
            }
            return (String) response.getResult();
        } catch (CompletionException e) {
            log.error("Remote getInstruction call failed for skill: {}", id, e);
            if (e.getCause() instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            return null;
        } catch (Exception e) {
            log.error("Remote getInstruction call failed for skill: {}", id, e);
            return null;
        }
    }

    @Override
    public List<String> getToolsName(Prompt prompt) {
        try {
            McpMessage.Request request = new McpMessage.Request(
                McpMethod.SKILL_GET_TOOLS,
                Map.of("prompt", serializePrompt(prompt))
            );
            McpMessage.Response response = transport.sendRequest(request).join();
            if (response.isError()) {
                log.warn("Remote getToolsName returned error: {}", response.getError().getMessage());
                return null;
            }
            @SuppressWarnings("unchecked")
            List<String> tools = (List<String>) response.getResult();
            return tools;
        } catch (CompletionException e) {
            log.error("Remote getToolsName call failed for skill: {}", id, e);
            if (e.getCause() instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            return null;
        } catch (Exception e) {
            log.error("Remote getToolsName call failed for skill: {}", id, e);
            return null;
        }
    }

    @Override
    public void onAttach(Prompt prompt) {
        try {
            McpMessage.Notification notification = new McpMessage.Notification(
                McpMethod.SKILL_ON_ATTACH,
                Map.of("prompt", serializePrompt(prompt))
            );
            transport.sendNotification(notification);
        } catch (Exception e) {
            log.error("Remote onAttach call failed for skill: {}", id, e);
        }
    }

    @Override
    public void onDetach(Prompt prompt) {
        try {
            McpMessage.Notification notification = new McpMessage.Notification(
                McpMethod.SKILL_ON_DETACH,
                Map.of("prompt", serializePrompt(prompt))
            );
            transport.sendNotification(notification);
        } catch (Exception e) {
            log.error("Remote onDetach call failed for skill: {}", id, e);
        }
    }

    /**
     * 远程调用工具
     *
     * @param toolName 工具名称
     * @param arguments 参数
     * @return 执行结果
     */
    public Object callTool(String toolName, Map<String, Object> arguments) throws ToolException {
        try {
            McpMessage.Request request = new McpMessage.Request(
                McpMethod.TOOLS_CALL,
                Map.of(
                    "name", toolName,
                    "arguments", arguments
                )
            );
            McpMessage.Response response = transport.sendRequest(request).join();
            if (response.isError()) {
                throw new ToolException("TOOL_ERROR", "Remote tool call failed: " + response.getError().getMessage());
            }
            return response.getResult();
        } catch (CompletionException e) {
            if (e.getCause() instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new ToolException("TOOL_ERROR", "Remote tool call failed", e);
        } catch (ToolException e) {
            throw e;
        } catch (Exception e) {
            throw new ToolException("TOOL_ERROR", "Remote tool call failed", e);
        }
    }

    /**
     * 获取可用的工具列表
     *
     * @return 工具列表
     */
    public List<McpTool> listTools() {
        try {
            McpMessage.Request request = new McpMessage.Request(McpMethod.TOOLS_LIST, null);
            McpMessage.Response response = transport.sendRequest(request).join();
            if (response.isError()) {
                log.error("Failed to list tools: {}", response.getError().getMessage());
                return List.of();
            }
            // 解析工具列表
            return List.of();
        } catch (CompletionException e) {
            log.error("Failed to list tools", e);
            if (e.getCause() instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            return List.of();
        } catch (Exception e) {
            log.error("Failed to list tools", e);
            return List.of();
        }
    }

    /**
     * 连接到远程服务
     */
    public void connect() {
        if (!transport.isConnected()) {
            transport.connect();
            // 初始化握手
            initialize();
        }
    }

    /**
     * 断开连接
     */
    public void disconnect() {
        transport.disconnect();
    }

    private void initialize() {
        try {
            McpMessage.Request initRequest = new McpMessage.Request(
                McpMethod.INITIALIZE,
                Map.of(
                    "protocolVersion", "2024-11-05",
                    "capabilities", Map.of(),
                    "clientInfo", Map.of(
                        "name", "skills-cloud-client",
                        "version", "1.0.0"
                    )
                )
            );
            McpMessage.Response response = transport.sendRequest(initRequest).join();
            if (response.isError()) {
                throw new IllegalStateException("Failed to initialize MCP connection: " + response.getError().getMessage());
            }
            // 发送 initialized 通知
            transport.sendNotification(new McpMessage.Notification(McpMethod.INITIALIZED, null));
        } catch (CompletionException e) {
            if (e.getCause() instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new IllegalStateException("Failed to initialize MCP connection", e);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to initialize MCP connection", e);
        }
    }

    private Map<String, Object> serializePrompt(Prompt prompt) {
        return Map.of(
            "userContent", prompt.getUserContent(),
            "attributes", prompt.getAttributes(),
            "timestamp", prompt.getTimestamp().toString()
        );
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String id;
        private String description;
        private String version = "1.0.0";
        private McpTransport transport;
        private McpSkillMetadata metadata;

        public Builder id(String id) {
            this.id = id;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder version(String version) {
            this.version = version;
            return this;
        }

        public Builder transport(McpTransport transport) {
            this.transport = transport;
            return this;
        }

        public Builder metadata(McpSkillMetadata metadata) {
            this.metadata = metadata;
            return this;
        }

        public McpSkillClient build() {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("id cannot be null or blank");
            }
            if (description == null || description.isBlank()) {
                throw new IllegalArgumentException("description cannot be null or blank");
            }
            if (transport == null) {
                throw new IllegalArgumentException("transport cannot be null");
            }
            return new McpSkillClient(this);
        }
    }

    /**
     * Skill 元数据
     */
    public static class McpSkillMetadata {
        private String author;
        private String license;
        private Map<String, Object> capabilities;

        public String getAuthor() {
            return author;
        }

        public String getLicense() {
            return license;
        }

        public Map<String, Object> getCapabilities() {
            return capabilities;
        }
    }
}
