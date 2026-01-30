package cloud.skills.enterprise.filter;

import cloud.skills.api.Prompt;
import cloud.skills.annotation.RequireRole;
import cloud.skills.annotation.TenantIsolated;
import cloud.skills.enterprise.context.TenantContext;
import cloud.skills.enterprise.context.UserContext;

import java.lang.reflect.Method;

/**
 * 安全过滤器 - 权限和租户隔离检查
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public class SecurityFilter {

    /**
     * 检查租户隔离
     *
     * @param annotation 租户隔离注解
     * @param prompt     当前 Prompt
     * @return true 表示通过检查
     */
    public static boolean checkTenantIsolation(TenantIsolated annotation, Prompt prompt) {
        String tenantIdKey = annotation.tenantIdKey();
        Object tenantId = prompt.attr(tenantIdKey);

        if (tenantId == null) {
            if (annotation.strict()) {
                return false;
            }
            return true;
        }

        return true;
    }

    /**
     * 检查角色权限
     *
     * @param annotation 角色注解
     * @param prompt     当前 Prompt
     * @return true 表示通过检查
     */
    public static boolean checkRolePermission(RequireRole annotation, Prompt prompt) {
        String roleKey = annotation.roleKey();
        Object userRole = prompt.attr(roleKey);

        if (userRole == null) {
            return false;
        }

        String userRoleStr = userRole.toString();
        String[] requiredRoles = annotation.value();

        if (annotation.requireAll()) {
            // 需要所有角色
            for (String role : requiredRoles) {
                if (!role.equals(userRoleStr)) {
                    return false;
                }
            }
            return true;
        } else {
            // 只需要一个角色
            for (String role : requiredRoles) {
                if (role.equals(userRoleStr)) {
                    return true;
                }
            }
            return false;
        }
    }

    /**
     * 从 Prompt 构建租户上下文
     */
    public static TenantContext buildTenantContext(Prompt prompt, String tenantIdKey) {
        String tenantId = prompt.attrOrDefault(tenantIdKey, "");
        String tenantName = prompt.attrOrDefault("tenant_name", "未知租户");

        return TenantContext.builder()
                .tenantId(tenantId)
                .tenantName(tenantName)
                .build();
    }

    /**
     * 从 Prompt 构建用户上下文
     */
    public static UserContext buildUserContext(Prompt prompt, String roleKey) {
        String userId = prompt.attrOrDefault("user_id", "");
        String username = prompt.attrOrDefault("username", "未知用户");
        Object role = prompt.attr(roleKey);

        UserContext.Builder builder = UserContext.builder()
                .userId(userId)
                .username(username);

        if (role != null) {
            builder.addRole(role.toString());
        }

        return builder.build();
    }
}
