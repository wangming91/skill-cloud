package cloud.skills.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Skill 注解 - 标记一个类为 Skill
 *
 * <p>使用此注解可以将普通类声明为 Skill，框架会自动扫描并注册。
 *
 * <p>示例：
 * <pre>{@code
 * @Skill(
 *     id = "order-management",
 *     description = "提供订单查询、创建和取消功能"
 * )
 * public class OrderSkill {
 *     // ...
 * }
 * }</pre>
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface Skill {

    /**
     * Skill 唯一标识符
     *
     * <p>建议格式：{domain}-{entity}
     * 例如：order-management, user-auth
     *
     * @return Skill ID
     */
    String id();

    /**
     * Skill 描述信息
     *
     * <p>此描述将提供给 LLM，帮助模型理解该 Skill 的能力范围。
     *
     * @return Skill 描述
     */
    String description();

    /**
     * Skill 版本
     *
     * @return 版本号，默认为 "1.0.0"
     */
    String version() default "1.0.0";

    /**
     * 是否自动注册
     *
     * @return true 表示框架自动扫描并注册，默认为 true
     */
    boolean autoRegister() default true;

    /**
     * Skill 优先级
     *
     * <p>当多个 Skill 的 isSupported 都返回 true 时，
     * 优先级高的优先被选择。
     *
     * @return 优先级，数值越大优先级越高，默认为 0
     */
    int priority() default 0;
}
