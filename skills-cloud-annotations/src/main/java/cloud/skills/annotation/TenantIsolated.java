package cloud.skills.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 多租户隔离注解
 *
 * <p>标记在 Skill 或 Tool 上，表示需要租户隔离。
 *
 * <p>启用后，框架会：
 * <ul>
 *   <li>验证 Prompt 中包含 tenant_id 属性</li>
 *   <li>在执行前自动注入租户上下文</li>
   *   <li>记录租户级别的指标</li>
 * </ul>
 *
 * <p>示例：
 * <pre>{@code
 * @Skill(id = "order-management", description = "订单管理")
 * @TenantIsolated
 * public class OrderSkill {
 *     // ...
 * }
 * }</pre>
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface TenantIsolated {

    /**
     * 租户 ID 在 Prompt 属性中的键名
     *
     * @return 键名，默认为 "tenant_id"
     */
    String tenantIdKey() default "tenant_id";

    /**
     * 是否严格模式
     *
     * <p>严格模式下，如果 Prompt 中缺少租户 ID，Skill 将不会被激活。
     *
     * @return true 表示严格模式，默认为 true
     */
    boolean strict() default true;
}
