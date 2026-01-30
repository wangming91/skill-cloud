package cloud.skills.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 路径变量注解
 *
 * <p>用于标记 Tool 方法中的参数，指示该参数从用户输入中提取。
 *
 * <p>示例：
 * <pre>{@code
 * @SkillTool(description = "根据订单号查询订单详情")
 * public OrderDTO queryOrder(
 *     @PathVariable("orderId") String orderId,
 *     @Context TenantContext context
 * ) {
 *     // ...
 * }
 * }</pre>
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface PathVariable {

    /**
     * 参数名称
     *
     * <p>如果不指定，将使用参数名。
     *
     * @return 参数名称，空字符串表示使用参数名
     */
    String value() default "";

    /**
     * 是否必需
     *
     * @return true 表示必需，默认为 true
     */
    boolean required() default true;

    /**
     * 默认值
     *
     * <p>当参数非必需但未提供时使用。
     *
     * @return 默认值，空字符串表示无默认值
     */
    String defaultValue() default "";
}
