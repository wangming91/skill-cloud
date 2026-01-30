package cloud.skills.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * SkillTool 注解 - 标记一个方法为 Tool
 *
 * <p>使用此注解可以将普通方法声明为 Tool，框架会自动将其暴露给 LLM。
 *
 * <p>示例：
 * <pre>{@code
 * @SkillTool(description = "根据订单号查询订单详情")
 * public OrderDTO queryOrder(String orderId) {
 *     // ...
 * }
 * }</pre>
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface SkillTool {

    /**
     * 工具名称
     *
     * <p>如果不指定，将使用方法名作为工具名称。
     *
     * @return 工具名称，空字符串表示使用方法名
     */
    String name() default "";

    /**
     * 工具描述
     *
     * <p>此描述将提供给 LLM，帮助模型理解工具的功能和使用方式。
     *
     * @return 工具描述
     */
    String description();

    /**
     * 是否隐藏此工具
     *
     * <p>设置为 true 的工具不会暴露给 LLM，
     * 但仍可通过内部 API 调用。
     *
     * <p>典型用途：
     * <ul>
     *   <li>管理端点（如健康检查）</li>
     *   <li>敏感操作（需要额外验证）</li>
     * </ul>
     *
     * @return true 表示隐藏，默认为 false
     */
    boolean hidden() default false;

    /**
     * 超时时间（毫秒）
     *
     * <p>如果工具执行超过此时间，将被中断。
     *
     * @return 超时时间，0 表示无限制，默认为 30000（30秒）
     */
    long timeoutMs() default 30000;
}
