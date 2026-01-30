package cloud.skills.enterprise.context;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * TenantContext 测试
 * <p>
 * 测试租户上下文的核心功能：
 * <ul>
 *   <li>构建器模式</li>
 *   <li>属性访问</li>
 *   <li>参数校验</li>
 * </ul>
 */
class TenantContextTest {

    // ==================== 构建器测试 ====================

    @Test
    void testBuilder_withValidParameters_shouldCreateContext() {
        TenantContext context = TenantContext.builder()
                .tenantId("10001")
                .tenantName("测试公司")
                .attrPut("plan", "premium")
                .build();

        assertNotNull(context);
        assertEquals("10001", context.getTenantId());
        assertEquals("测试公司", context.getTenantName());
    }

    @Test
    void testBuilder_withMinimumParameters_shouldCreateContext() {
        TenantContext context = TenantContext.builder()
                .tenantId("10001")
                .build();

        assertNotNull(context);
        assertEquals("10001", context.getTenantId());
    }

    @Test
    void testBuilder_withNullTenantId_shouldThrowException() {
        assertThrows(IllegalArgumentException.class, () ->
                TenantContext.builder()
                        .tenantId(null)
                        .build()
        );
    }

    @Test
    void testBuilder_withBlankTenantId_shouldAllowBlank() {
        // 空字符串现在是被允许的（作为默认值）
        TenantContext context = TenantContext.builder()
                .tenantId("  ")
                .build();

        assertNotNull(context);
        assertEquals("  ", context.getTenantId());
    }

    // ==================== 属性访问测试 ====================

    @Test
    void testGetTenantId_shouldReturnConfiguredValue() {
        TenantContext context = TenantContext.builder()
                .tenantId("10001")
                .build();

        assertEquals("10001", context.getTenantId());
    }

    @Test
    void testGetTenantName_shouldReturnConfiguredValue() {
        TenantContext context = TenantContext.builder()
                .tenantId("10001")
                .tenantName("测试公司")
                .build();

        assertEquals("测试公司", context.getTenantName());
    }

    @Test
    void testGetAttribute_withExistingKey_shouldReturnValue() {
        TenantContext context = TenantContext.builder()
                .tenantId("10001")
                .attrPut("plan", "premium")
                .attrPut("max_users", 100)
                .build();

        String plan = context.getAttribute("plan", String.class);
        Integer maxUsers = context.getAttribute("max_users", Integer.class);

        assertEquals("premium", plan);
        assertEquals(Integer.valueOf(100), maxUsers);
    }

    @Test
    void testGetAttribute_withNonExistingKey_shouldReturnNull() {
        TenantContext context = TenantContext.builder()
                .tenantId("10001")
                .build();

        String value = context.getAttribute("non_existing", String.class);

        assertNull(value);
    }

    @Test
    void testGetAttribute_withWrongType_shouldReturnNull() {
        TenantContext context = TenantContext.builder()
                .tenantId("10001")
                .attrPut("count", "100")  // String 类型
                .build();

        Integer value = context.getAttribute("count", Integer.class);

        assertNull(value);
    }

    // ==================== 边界条件测试 ====================

    @Test
    void testBuilder_withMultipleAttributes_shouldPreserveAll() {
        TenantContext context = TenantContext.builder()
                .tenantId("10001")
                .attrPut("key1", "value1")
                .attrPut("key2", 123)
                .attrPut("key3", true)
                .build();

        assertEquals("value1", context.getAttribute("key1", String.class));
        assertEquals(Integer.valueOf(123), context.getAttribute("key2", Integer.class));
        assertEquals(Boolean.TRUE, context.getAttribute("key3", Boolean.class));
    }

    @Test
    void testBuilder_chainMethods_shouldWorkCorrectly() {
        TenantContext context = TenantContext.builder()
                .tenantId("10001")
                .tenantName("测试公司")
                .attrPut("attr1", "value1")
                .attrPut("attr2", "value2")
                .build();

        assertEquals("10001", context.getTenantId());
        assertEquals("测试公司", context.getTenantName());
        assertEquals("value1", context.getAttribute("attr1", String.class));
        assertEquals("value2", context.getAttribute("attr2", String.class));
    }
}
