package cloud.skills.mcp.server;

import cloud.skills.api.*;
import cloud.skills.annotation.SkillTool;
import cloud.skills.mcp.model.McpTool;
import cloud.skills.mcp.protocol.McpMessage;
import cloud.skills.mcp.protocol.McpMethod;
import cloud.skills.mcp.transport.McpTransport;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * MCP Skill 服务端基类
 *
 * <p>通过继承 McpSkillServer，开发者可以将本地业务逻辑导出为远程 Skill。
 *
 * <p>核心功能：
 * <ul>
 *   <li>生命周期暴露：利用注解将 isSupported、getInstruction 等逻辑导出</li>
 *   <li>智能感知：服务端能通过传入的 Prompt 状态感知意图</li>
 *   <li>安全标记：通过给管理端点添加 hidden 标记，确保系统级指令不会泄露给模型</li>
 * </ul>
 *
 * <p>使用示例：
 * <pre>{@code
 * @McpServerEndpoint("/skill/order")
 * public class OrderSkillServer extends McpSkillServer {
 *
 *     @Override
 *     public String description() {
 *         return "提供订单查询与取消的专业技能";
 *     }
 *
 *     @Override
 *     public boolean isSupported(Prompt prompt) {
 *         boolean isOrderTask = prompt.getUserContent().contains("订单");
 *         boolean hasTenant = prompt.attr("tenant_id") != null;
 *         return isOrderTask && hasTenant;
 *     }
 *
 *     @SkillTool(description = "根据订单号查询详情")
 *     public String queryOrder(String orderId) {
 *         return "订单 " + orderId + " 状态：已发货";
 *     }
 *
 *     @SkillTool(description = "取消指定订单")
 *     public String cancelOrder(String orderId) {
 *         return "订单 " + orderId + " 已成功取消";
 *     }
 * }
 * }</pre>
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public abstract class McpSkillServer implements Skill {

    private static final Logger log = LoggerFactory.getLogger(McpSkillServer.class);

    private final Map<String, Method> toolMethods = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 获取 Skill 描述
     *
     * @return Skill 描述
     */
    public abstract String description();

    @Override
    public String getId() {
        // 从注解或类名派生 ID
        McpServerEndpoint endpoint = getClass().getAnnotation(McpServerEndpoint.class);
        if (endpoint != null && !endpoint.value().isBlank()) {
            return endpoint.value();
        }
        String className = getClass().getSimpleName();
        if (className.endsWith("SkillServer")) {
            return className.substring(0, className.length() - "SkillServer".length())
                    .replaceAll("([A-Z])", "-$1").toLowerCase().substring(1);
        }
        return className.toLowerCase();
    }

    @Override
    public String getDescription() {
        return description();
    }

    @Override
    public List<String> getToolsName(Prompt prompt) {
        // 基于注解动态发现工具
        List<String> tools = new ArrayList<>();
        for (Method method : getClass().getDeclaredMethods()) {
            SkillTool annotation = method.getAnnotation(SkillTool.class);
            if (annotation != null && !annotation.hidden()) {
                // 检查权限
                if (checkPermission(method, prompt)) {
                    String toolName = annotation.name().isBlank()
                            ? method.getName()
                            : annotation.name();
                    tools.add(toolName);
                }
            }
        }
        return tools;
    }

    @Override
    public boolean isSupported(Prompt prompt) {
        // 默认实现：检查用户内容是否相关
        if (prompt.getUserContent() == null || prompt.getUserContent().isBlank()) {
            return false;
        }
        // 子类可以重写此方法实现更复杂的判断逻辑
        return true;
    }

    /**
     * 启动 MCP 服务
     *
     * @param transport 传输层
     */
    public void start(McpTransport transport) {
        // 扫描工具方法
        scanToolMethods();

        // 设置消息处理器
        transport.setMessageHandler(new McpTransport.MessageHandler() {
            @Override
            public McpMessage.Response handleRequest(McpMessage.Request request) {
                return McpSkillServer.this.handleRequest(request);
            }

            @Override
            public void handleNotification(McpMessage.Notification notification) {
                McpSkillServer.this.handleNotification(notification);
            }
        });

        // 连接
        transport.connect();
        log.info("MCP Skill Server started: {}", getId());
    }

    /**
     * 处理请求
     */
    protected McpMessage.Response handleRequest(McpMessage.Request request) {
        try {
            switch (request.getMethod()) {
                case McpMethod.INITIALIZE:
                    return handleInitialize(request);

                case McpMethod.TOOLS_LIST:
                    return handleToolsList(request);

                case McpMethod.TOOLS_CALL:
                    return handleToolsCall(request);

                case McpMethod.SKILL_METADATA:
                    return handleSkillMetadata(request);

                case McpMethod.SKILL_IS_SUPPORTED:
                    return handleIsSupported(request);

                case McpMethod.SKILL_GET_INSTRUCTION:
                    return handleGetInstruction(request);

                case McpMethod.SKILL_GET_TOOLS:
                    return handleGetTools(request);

                default:
                    return McpMessage.Response.error(
                            request.getId(),
                            McpMessage.ErrorCode.METHOD_NOT_FOUND,
                            "Unknown method: " + request.getMethod()
                    );
            }
        } catch (Exception e) {
            log.error("Error handling request: {}", request.getMethod(), e);
            return McpMessage.Response.error(
                    request.getId(),
                    McpMessage.ErrorCode.INTERNAL_ERROR,
                    e.getMessage()
            );
        }
    }

    /**
     * 处理通知
     */
    protected void handleNotification(McpMessage.Notification notification) {
        try {
            switch (notification.getMethod()) {
                case McpMethod.INITIALIZED:
                    log.debug("Client initialized");
                    break;

                case McpMethod.SKILL_ON_ATTACH:
                    handleOnAttach(notification);
                    break;

                case McpMethod.SKILL_ON_DETACH:
                    handleOnDetach(notification);
                    break;

                default:
                    log.debug("Unhandled notification: {}", notification.getMethod());
            }
        } catch (Exception e) {
            log.error("Error handling notification: {}", notification.getMethod(), e);
        }
    }

    private McpMessage.Response handleInitialize(McpMessage.Request request) {
        return McpMessage.Response.success(request.getId(), Map.of(
                "protocolVersion", "2024-11-05",
                "capabilities", Map.of(
                        "tools", Map.of(),
                        "resources", Map.of()
                ),
                "serverInfo", Map.of(
                        "name", getId(),
                        "version", getVersion()
                )
        ));
    }

    private McpMessage.Response handleToolsList(McpMessage.Request request) {
        List<McpTool> tools = new ArrayList<>();
        for (Method method : getClass().getDeclaredMethods()) {
            SkillTool annotation = method.getAnnotation(SkillTool.class);
            if (annotation != null) {
                String toolName = annotation.name().isBlank()
                        ? method.getName()
                        : annotation.name();
                tools.add(McpTool.builder()
                        .name(toolName)
                        .description(annotation.description())
                        .hidden(annotation.hidden())
                        .build());
            }
        }
        return McpMessage.Response.success(request.getId(), Map.of("tools", tools));
    }

    private McpMessage.Response handleToolsCall(McpMessage.Request request) {
        @SuppressWarnings("unchecked")
        Map<String, Object> params = (Map<String, Object>) request.getParams();
        String toolName = (String) params.get("name");
        @SuppressWarnings("unchecked")
        Map<String, Object> arguments = (Map<String, Object>) params.get("arguments");

        Method method = toolMethods.get(toolName);
        if (method == null) {
            return McpMessage.Response.error(
                    request.getId(),
                    McpMessage.ErrorCode.METHOD_NOT_FOUND,
                    "Tool not found: " + toolName
            );
        }

        try {
            Object result = invokeToolMethod(method, arguments);
            return McpMessage.Response.success(request.getId(), Map.of("content", result));
        } catch (Exception e) {
            log.error("Error invoking tool: {}", toolName, e);
            return McpMessage.Response.error(
                    request.getId(),
                    McpMessage.ErrorCode.INTERNAL_ERROR,
                    "Tool execution failed: " + e.getMessage()
            );
        }
    }

    private McpMessage.Response handleSkillMetadata(McpMessage.Request request) {
        return McpMessage.Response.success(request.getId(), Map.of(
                "id", getId(),
                "description", getDescription(),
                "version", getVersion()
        ));
    }

    private McpMessage.Response handleIsSupported(McpMessage.Request request) {
        @SuppressWarnings("unchecked")
        Map<String, Object> params = (Map<String, Object>) request.getParams();
        Prompt prompt = deserializePrompt((Map<String, Object>) params.get("prompt"));
        boolean supported = isSupported(prompt);
        return McpMessage.Response.success(request.getId(), supported);
    }

    private McpMessage.Response handleGetInstruction(McpMessage.Request request) {
        @SuppressWarnings("unchecked")
        Map<String, Object> params = (Map<String, Object>) request.getParams();
        Prompt prompt = deserializePrompt((Map<String, Object>) params.get("prompt"));
        String instruction = getInstruction(prompt);
        return McpMessage.Response.success(request.getId(), instruction);
    }

    private McpMessage.Response handleGetTools(McpMessage.Request request) {
        @SuppressWarnings("unchecked")
        Map<String, Object> params = (Map<String, Object>) request.getParams();
        Prompt prompt = deserializePrompt((Map<String, Object>) params.get("prompt"));
        List<String> tools = getToolsName(prompt);
        return McpMessage.Response.success(request.getId(), tools);
    }

    private void handleOnAttach(McpMessage.Notification notification) {
        @SuppressWarnings("unchecked")
        Map<String, Object> params = (Map<String, Object>) notification.getParams();
        Prompt prompt = deserializePrompt((Map<String, Object>) params.get("prompt"));
        onAttach(prompt);
    }

    private void handleOnDetach(McpMessage.Notification notification) {
        @SuppressWarnings("unchecked")
        Map<String, Object> params = (Map<String, Object>) notification.getParams();
        Prompt prompt = deserializePrompt((Map<String, Object>) params.get("prompt"));
        onDetach(prompt);
    }

    private void scanToolMethods() {
        toolMethods.clear();
        for (Method method : getClass().getDeclaredMethods()) {
            SkillTool annotation = method.getAnnotation(SkillTool.class);
            if (annotation != null) {
                String toolName = annotation.name().isBlank()
                        ? method.getName()
                        : annotation.name();
                toolMethods.put(toolName, method);
            }
        }
        log.debug("Scanned {} tool methods for skill: {}", toolMethods.size(), getId());
    }

    private Object invokeToolMethod(Method method, Map<String, Object> arguments) throws Exception {
        // 简化的参数解析逻辑
        Class<?>[] paramTypes = method.getParameterTypes();
        Object[] args = new Object[paramTypes.length];

        // TODO: 实现更复杂的参数解析，支持 @PathVariable、@Context 等注解
        if (paramTypes.length == 1 && paramTypes[0].equals(String.class)) {
            args[0] = arguments.values().iterator().next().toString();
        }

        method.setAccessible(true);
        return method.invoke(this, args);
    }

    private Prompt deserializePrompt(Map<String, Object> data) {
        if (data == null) {
            return Prompt.of("");
        }
        return Prompt.builder()
                .userContent((String) data.get("userContent"))
                .attrPutAll((Map<String, Object>) data.get("attributes"))
                .build();
    }

    private boolean checkPermission(Method method, Prompt prompt) {
        // TODO: 实现 @RequireRole 注解的权限检查
        return true;
    }
}
