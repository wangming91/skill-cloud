package cloud.skills.enterprise.context;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * UserContext 测试
 * <p>
 * 测试用户上下文的核心功能：
 * <ul>
 *   <li>构建器模式</li>
 *   <li>角色管理</li>
 *   <li>属性访问</li>
 *   <li>参数校验</li>
 * </ul>
 */
class UserContextTest {

    // ==================== 构建器测试 ====================

    @Test
    void testBuilder_withValidParameters_shouldCreateContext() {
        UserContext context = UserContext.builder()
                .userId("user-123")
                .username("张三")
                .addRole("ADMIN")
                .addRole("USER")
                .attrPut("department", "技术部")
                .build();

        assertNotNull(context);
        assertEquals("user-123", context.getUserId());
        assertEquals("张三", context.getUsername());
    }

    @Test
    void testBuilder_withMinimumParameters_shouldCreateContext() {
        UserContext context = UserContext.builder()
                .userId("user-456")
                .build();

        assertNotNull(context);
        assertEquals("user-456", context.getUserId());
    }

    @Test
    void testBuilder_withNullUserId_shouldThrowException() {
        assertThrows(IllegalArgumentException.class, () ->
                UserContext.builder()
                        .userId(null)
                        .build()
        );
    }

    @Test
    void testBuilder_withBlankUserId_shouldAllowBlank() {
        // 空字符串现在是被允许的（作为默认值）
        UserContext context = UserContext.builder()
                .userId("  ")
                .build();

        assertNotNull(context);
        assertEquals("  ", context.getUserId());
    }

    // ==================== 基本属性测试 ====================

    @Test
    void testGetUserId_shouldReturnConfiguredValue() {
        UserContext context = UserContext.builder()
                .userId("user-789")
                .build();

        assertEquals("user-789", context.getUserId());
    }

    @Test
    void testGetUsername_shouldReturnConfiguredValue() {
        UserContext context = UserContext.builder()
                .userId("user-001")
                .username("李四")
                .build();

        assertEquals("李四", context.getUsername());
    }

    // ==================== 角色管理测试 ====================

    @Test
    void testGetRoles_shouldReturnCopyOfRoles() {
        UserContext context = UserContext.builder()
                .userId("user-002")
                .addRole("ADMIN")
                .addRole("USER")
                .build();

        Set<String> roles = context.getRoles();

        assertEquals(2, roles.size());
        assertTrue(roles.contains("ADMIN"));
        assertTrue(roles.contains("USER"));
    }

    @Test
    void testHasRole_withExistingRole_shouldReturnTrue() {
        UserContext context = UserContext.builder()
                .userId("user-003")
                .addRole("ADMIN")
                .addRole("USER")
                .build();

        assertTrue(context.hasRole("ADMIN"));
        assertTrue(context.hasRole("USER"));
    }

    @Test
    void testHasRole_withNonExistingRole_shouldReturnFalse() {
        UserContext context = UserContext.builder()
                .userId("user-004")
                .addRole("USER")
                .build();

        assertFalse(context.hasRole("ADMIN"));
    }

    @Test
    void testHasAnyRole_withMatchingRole_shouldReturnTrue() {
        UserContext context = UserContext.builder()
                .userId("user-005")
                .addRole("USER")
                .build();

        assertTrue(context.hasAnyRole("ADMIN", "USER", "MANAGER"));
    }

    @Test
    void testHasAnyRole_withNoMatchingRole_shouldReturnFalse() {
        UserContext context = UserContext.builder()
                .userId("user-006")
                .addRole("GUEST")
                .build();

        assertFalse(context.hasAnyRole("ADMIN", "USER", "MANAGER"));
    }

    @Test
    void testHasAnyRole_withEmptyArray_shouldReturnFalse() {
        UserContext context = UserContext.builder()
                .userId("user-007")
                .addRole("ADMIN")
                .build();

        assertFalse(context.hasAnyRole());
    }

    @Test
    void testHasAllRoles_withAllRoles_shouldReturnTrue() {
        UserContext context = UserContext.builder()
                .userId("user-008")
                .addRole("ADMIN")
                .addRole("USER")
                .build();

        assertTrue(context.hasAllRoles("ADMIN", "USER"));
    }

    @Test
    void testHasAllRoles_withPartialRoles_shouldReturnFalse() {
        UserContext context = UserContext.builder()
                .userId("user-009")
                .addRole("ADMIN")
                .build();

        assertFalse(context.hasAllRoles("ADMIN", "USER"));
    }

    @Test
    void testHasAllRoles_withEmptyArray_shouldReturnTrue() {
        UserContext context = UserContext.builder()
                .userId("user-010")
                .addRole("ADMIN")
                .build();

        assertTrue(context.hasAllRoles());
    }

    // ==================== 属性访问测试 ====================

    @Test
    void testGetAttribute_withExistingKey_shouldReturnValue() {
        UserContext context = UserContext.builder()
                .userId("user-011")
                .attrPut("department", "技术部")
                .attrPut("level", 5)
                .attrPut("active", true)
                .build();

        String department = context.getAttribute("department", String.class);
        Integer level = context.getAttribute("level", Integer.class);
        Boolean active = context.getAttribute("active", Boolean.class);

        assertEquals("技术部", department);
        assertEquals(Integer.valueOf(5), level);
        assertEquals(Boolean.TRUE, active);
    }

    @Test
    void testGetAttribute_withNonExistingKey_shouldReturnNull() {
        UserContext context = UserContext.builder()
                .userId("user-012")
                .build();

        String value = context.getAttribute("non_existing", String.class);

        assertNull(value);
    }

    @Test
    void testGetAttribute_withWrongType_shouldReturnNull() {
        UserContext context = UserContext.builder()
                .userId("user-013")
                .attrPut("count", "100")  // String 类型
                .build();

        Integer value = context.getAttribute("count", Integer.class);

        assertNull(value);
    }

    // ==================== 边界条件测试 ====================

    @Test
    void testBuilder_withMultipleRoles_shouldPreserveAll() {
        UserContext context = UserContext.builder()
                .userId("user-014")
                .addRole("ADMIN")
                .addRole("USER")
                .addRole("MANAGER")
                .addRole("GUEST")
                .build();

        assertEquals(4, context.getRoles().size());
        assertTrue(context.hasRole("ADMIN"));
        assertTrue(context.hasRole("USER"));
        assertTrue(context.hasRole("MANAGER"));
        assertTrue(context.hasRole("GUEST"));
    }

    @Test
    void testBuilder_withDuplicateRoles_shouldOnlyStoreOnce() {
        UserContext context = UserContext.builder()
                .userId("user-015")
                .addRole("ADMIN")
                .addRole("ADMIN")  // 重复添加
                .addRole("USER")
                .build();

        assertEquals(2, context.getRoles().size());
    }

    @Test
    void testGetRoles_returnsImmutableCopy() {
        UserContext context = UserContext.builder()
                .userId("user-016")
                .addRole("ADMIN")
                .build();

        Set<String> roles1 = context.getRoles();
        Set<String> roles2 = context.getRoles();

        // 验证返回的是不同的集合实例
        assertNotSame(roles1, roles2);

        // 验证内容相同
        assertEquals(roles1, roles2);
    }

    @Test
    void testBuilder_chainMethods_shouldWorkCorrectly() {
        UserContext context = UserContext.builder()
                .userId("user-017")
                .username("王五")
                .addRole("ADMIN")
                .addRole("USER")
                .attrPut("attr1", "value1")
                .attrPut("attr2", "value2")
                .build();

        assertEquals("user-017", context.getUserId());
        assertEquals("王五", context.getUsername());
        assertEquals(2, context.getRoles().size());
        assertEquals("value1", context.getAttribute("attr1", String.class));
        assertEquals("value2", context.getAttribute("attr2", String.class));
    }

    @Test
    void testContextWithNoRoles_shouldHaveEmptyRoleSet() {
        UserContext context = UserContext.builder()
                .userId("user-018")
                .build();

        assertTrue(context.getRoles().isEmpty());
        assertFalse(context.hasRole("ADMIN"));
        assertFalse(context.hasAnyRole("ADMIN", "USER"));
        assertTrue(context.hasAllRoles());
    }
}
