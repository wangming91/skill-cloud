package cloud.skills.enterprise.context;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 用户上下文 - 存储当前请求的用户信息
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public class UserContext {

    private final String userId;
    private final String username;
    private final Set<String> roles;
    private final ConcurrentHashMap<String, Object> attributes;

    private UserContext(Builder builder) {
        this.userId = builder.userId;
        this.username = builder.username;
        this.roles = new HashSet<>(builder.roles);
        this.attributes = new ConcurrentHashMap<>(builder.attributes);
    }

    public String getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public Set<String> getRoles() {
        return new HashSet<>(roles);
    }

    public boolean hasRole(String role) {
        return roles.contains(role);
    }

    public boolean hasAnyRole(String... roles) {
        for (String role : roles) {
            if (this.roles.contains(role)) {
                return true;
            }
        }
        return false;
    }

    public boolean hasAllRoles(String... roles) {
        for (String role : roles) {
            if (!this.roles.contains(role)) {
                return false;
            }
        }
        return true;
    }

    public <T> T getAttribute(String key, Class<T> type) {
        Object value = attributes.get(key);
        if (value != null && type.isInstance(value)) {
            return type.cast(value);
        }
        return null;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String userId;
        private String username;
        private final Set<String> roles = new HashSet<>();
        private final ConcurrentHashMap<String, Object> attributes = new ConcurrentHashMap<>();

        public Builder userId(String userId) {
            this.userId = userId;
            return this;
        }

        public Builder username(String username) {
            this.username = username;
            return this;
        }

        public Builder addRole(String role) {
            this.roles.add(role);
            return this;
        }

        public Builder attrPut(String key, Object value) {
            this.attributes.put(key, value);
            return this;
        }

        public UserContext build() {
            // 允许空字符串作为默认值，仅拒绝 null
            if (userId == null) {
                throw new IllegalArgumentException("userId cannot be null");
            }
            return new UserContext(this);
        }
    }
}
