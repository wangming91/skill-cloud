package cloud.skills.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 角色权限注解
 *
 * <p>标记在 Tool 上，表示需要特定角色才能调用。
 *
 * <p>示例：
 * <pre>{@code
 * @SkillTool(description = "取消指定订单")
 * @RequireRole("ADMIN")
 * public String cancelOrder(String orderId) {
 *     // ...
 * }
 * }</pre>
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {

    /**
     * 允许的角色列表
     *
     * <p>用户需要拥有至少一个角色才能调用此工具。
     *
     * @return 角色数组
     */
    String[] value();

    /**
     * 角色在 Prompt 属性中的键名
     *
     * @return 键名，默认为 "user_role"
     */
    String roleKey() default "user_role";

    /**
     * 是否需要所有角色（AND 逻辑）
     *
     * <p>false 表示只需要一个角色（OR 逻辑）
     *
     * @return true 表示需要所有角色，默认为 false
     */
    boolean requireAll() default false;
}
