package cloud.skills.mcp.server;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * MCP 服务端注解
 *
 * <p>标记在 McpSkillServer 子类上，指定 MCP 服务端点路径。
 *
 * <p>示例：
 * <pre>{@code
 * @McpServerEndpoint("/skill/order")
 * public class OrderSkillServer extends McpSkillServer {
 *     // ...
 * }
 * }</pre>
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface McpServerEndpoint {

    /**
     * MCP 端点路径
     *
     * <p>建议格式：/skill/{skill-id}
     *
     * @return 端点路径
     */
    String value();
}
