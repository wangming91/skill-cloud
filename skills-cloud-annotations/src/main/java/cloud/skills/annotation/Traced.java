package cloud.skills.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 分布式追踪注解
 *
 * <p>标记在 Skill 或 Tool 上，启用分布式追踪。
 *
 * <p>启用后，框架会：
 * <ul>
 *   <li>创建 OpenTelemetry Span</li>
 *   <li>记录执行时间</li>
 *   <li>关联 Trace ID</li>
 * </ul>
 *
 * <p>示例：
 * <pre>{@code
 * @Skill(id = "order-management", description = "订单管理")
 * @Traced
 * public class OrderSkill {
 *
 *     @SkillTool(description = "查询订单")
 *     @Traced("order.query")
 *     public OrderDTO queryOrder(String orderId) {
 *         // ...
 *     }
 * }
 * }</pre>
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface Traced {

    /**
     * Span 名称
     *
     * <p>如果不指定，将使用 Skill ID 或方法名。
     *
     * @return Span 名称，空字符串表示使用默认值
     */
    String value() default "";
}
