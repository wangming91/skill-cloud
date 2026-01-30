package cloud.skills.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 上下文注入注解
 *
 * <p>用于标记 Tool 方法中的参数，指示该参数应由框架从上下文中注入。
 *
 * <p>支持的注入类型：
 * <ul>
 *   <li>Prompt - 当前 Prompt 实例</li>
 *   <li>TenantContext - 租户上下文</li>
 *   <li>UserContext - 用户上下文</li>
 *   <li>TraceContext - 追踪上下文</li>
 *   <li>任何具有 @Context 注解的自定义上下文类型</li>
 * </ul>
 *
 * <p>示例：
 * <pre>{@code
 * @SkillTool(description = "根据订单号查询订单详情")
 * public OrderDTO queryOrder(
 *     @PathVariable("orderId") String orderId,
 *     @Context TenantContext tenant,
 *     @Context Prompt prompt
 * ) {
 *     String tenantId = tenant.getTenantId();
 *     // ...
 * }
 * }</pre>
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface Context {
}
