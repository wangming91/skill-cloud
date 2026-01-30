package cloud.skills.enterprise.context;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 租户上下文 - 多租户隔离的核心
 *
 * <p>存储当前请求的租户相关信息，用于实现数据隔离和权限控制。
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public class TenantContext {

    private final String tenantId;
    private final String tenantName;
    private final Map<String, Object> attributes;

    private TenantContext(Builder builder) {
        this.tenantId = builder.tenantId;
        this.tenantName = builder.tenantName;
        this.attributes = builder.attributes;
    }

    public String getTenantId() {
        return tenantId;
    }

    public String getTenantName() {
        return tenantName;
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
        private String tenantId;
        private String tenantName;
        private final Map<String, Object> attributes = new ConcurrentHashMap<>();

        public Builder tenantId(String tenantId) {
            this.tenantId = tenantId;
            return this;
        }

        public Builder tenantName(String tenantName) {
            this.tenantName = tenantName;
            return this;
        }

        public Builder attrPut(String key, Object value) {
            this.attributes.put(key, value);
            return this;
        }

        public TenantContext build() {
            // 允许空字符串作为默认值，仅拒绝 null
            if (tenantId == null) {
                throw new IllegalArgumentException("tenantId cannot be null");
            }
            return new TenantContext(this);
        }
    }
}
