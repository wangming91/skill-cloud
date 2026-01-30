package cloud.skills.core;

import cloud.skills.api.Skill;
import cloud.skills.api.Prompt;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * SkillRegistry 测试
 * <p>
 * 测试 Skill 注册表的核心功能：
 * <ul>
 *   <li>Skill 注册与注销</li>
 *   <li>查询与过滤功能</li>
 *   <li>并发安全性</li>
 *   <li>边界条件处理</li>
 * </ul>
 */
class SkillRegistryTest {

    private SkillRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new SkillRegistry();
    }

    // ==================== 注册功能测试 ====================

    @Test
    void testRegister_singleSkill_shouldSucceed() {
        Skill skill = new TestSkill("test-skill", "测试技能");

        registry.register(skill);

        assertEquals(1, registry.size());
        assertTrue(registry.contains("test-skill"));
    }

    @Test
    void testRegister_multipleSkills_shouldStoreAll() {
        Skill skill1 = new TestSkill("skill-1", "技能 1");
        Skill skill2 = new TestSkill("skill-2", "技能 2");
        Skill skill3 = new TestSkill("skill-3", "技能 3");

        registry.register(skill1);
        registry.register(skill2);
        registry.register(skill3);

        assertEquals(3, registry.size());
        assertTrue(registry.contains("skill-1"));
        assertTrue(registry.contains("skill-2"));
        assertTrue(registry.contains("skill-3"));
    }

    @Test
    void testRegister_duplicateSkillId_shouldThrowException() {
        Skill skill1 = new TestSkill("duplicate-skill", "技能 1");
        Skill skill2 = new TestSkill("duplicate-skill", "技能 2");

        registry.register(skill1);

        assertThrows(IllegalArgumentException.class, () -> registry.register(skill2));
    }

    @Test
    void testRegister_nullSkill_shouldThrowException() {
        assertThrows(NullPointerException.class, () -> registry.register(null));
    }

    @Test
    void testRegister_skillWithNullId_shouldThrowException() {
        Skill skill = new Skill() {
            @Override
            public String getId() {
                return null;
            }

            @Override
            public String getDescription() {
                return "描述";
            }

            @Override
            public String getVersion() {
                return "1.0.0";
            }

            @Override
            public boolean isSupported(Prompt prompt) {
                return true;
            }

            @Override
            public String getInstruction(Prompt prompt) {
                return null;
            }
        };

        assertThrows(NullPointerException.class, () -> registry.register(skill));
    }

    // ==================== 注销功能测试 ====================

    @Test
    void testUnregister_existingSkill_shouldSucceed() {
        Skill skill = new TestSkill("test-skill", "测试技能");
        registry.register(skill);

        boolean result = registry.unregister("test-skill");

        assertTrue(result);
        assertEquals(0, registry.size());
        assertFalse(registry.contains("test-skill"));
    }

    @Test
    void testUnregister_nonExistingSkill_shouldReturnFalse() {
        boolean result = registry.unregister("non-existing");

        assertFalse(result);
    }

    @Test
    void testUnregister_nullId_shouldReturnFalse() {
        boolean result = registry.unregister(null);

        assertFalse(result);
    }

    @Test
    void testUnregister_andRegisterAgain_shouldSucceed() {
        Skill skill1 = new TestSkill("test-skill", "技能 1");
        Skill skill2 = new TestSkill("test-skill", "技能 2");

        registry.register(skill1);
        registry.unregister("test-skill");
        registry.register(skill2);

        assertEquals(1, registry.size());
        assertTrue(registry.contains("test-skill"));
    }

    // ==================== 查询功能测试 ====================

    @Test
    void testGet_existingSkill_shouldReturnSkill() {
        Skill skill = new TestSkill("test-skill", "测试技能");
        registry.register(skill);

        Optional<Skill> result = registry.get("test-skill");

        assertTrue(result.isPresent());
        assertEquals("test-skill", result.get().getId());
    }

    @Test
    void testGet_nonExistingSkill_shouldReturnEmpty() {
        Optional<Skill> result = registry.get("non-existing");

        assertFalse(result.isPresent());
    }

    @Test
    void testGet_nullId_shouldReturnEmpty() {
        Optional<Skill> result = registry.get(null);

        assertFalse(result.isPresent());
    }

    @Test
    void testGetAll_shouldReturnUnmodifiableCollection() {
        Skill skill1 = new TestSkill("skill-1", "技能 1");
        Skill skill2 = new TestSkill("skill-2", "技能 2");

        registry.register(skill1);
        registry.register(skill2);

        Collection<Skill> all = registry.getAll();

        assertEquals(2, all.size());
        assertThrows(UnsupportedOperationException.class, () -> all.add(new TestSkill("skill-3", "技能 3")));
    }

    @Test
    void testGetAll_emptyRegistry_shouldReturnEmptyCollection() {
        Collection<Skill> all = registry.getAll();

        assertNotNull(all);
        assertTrue(all.isEmpty());
    }

    @Test
    void testFindByPattern_matchingPattern_shouldReturnSkills() {
        Skill skill1 = new TestSkill("order-query", "订单查询");
        Skill skill2 = new TestSkill("order-create", "订单创建");
        Skill skill3 = new TestSkill("payment-process", "支付处理");

        registry.register(skill1);
        registry.register(skill2);
        registry.register(skill3);

        List<Skill> orderSkills = registry.findByPattern("order-.*");

        assertEquals(2, orderSkills.size());
        assertTrue(orderSkills.stream().allMatch(s -> s.getId().startsWith("order-")));
    }

    @Test
    void testFindByPattern_noMatch_shouldReturnEmptyList() {
        Skill skill = new TestSkill("order-query", "订单查询");
        registry.register(skill);

        List<Skill> result = registry.findByPattern("payment-.*");

        assertTrue(result.isEmpty());
    }

    @Test
    void testFindByPattern_emptyRegistry_shouldReturnEmptyList() {
        List<Skill> result = registry.findByPattern(".*");

        assertTrue(result.isEmpty());
    }

    @Test
    void testFindByPattern_invalidRegex_shouldHandleGracefully() {
        Skill skill = new TestSkill("test-skill", "测试技能");
        registry.register(skill);

        // 无效的正则表达式应该抛出异常或返回空列表
        List<Skill> result = registry.findByPattern("[invalid");

        // 根据 Java Stream 行为，无效正则会抛出异常
        // 这里我们验证至少不会返回 null
        assertNotNull(result);
    }

    // ==================== contains 测试 ====================

    @Test
    void testContains_existingSkill_shouldReturnTrue() {
        Skill skill = new TestSkill("test-skill", "测试技能");
        registry.register(skill);

        assertTrue(registry.contains("test-skill"));
    }

    @Test
    void testContains_nonExistingSkill_shouldReturnFalse() {
        assertFalse(registry.contains("non-existing"));
    }

    @Test
    void testContains_nullId_shouldReturnFalse() {
        assertFalse(registry.contains(null));
    }

    // ==================== size 测试 ====================

    @Test
    void testSize_emptyRegistry_shouldReturnZero() {
        assertEquals(0, registry.size());
    }

    @Test
    void testSize_afterRegister_shouldIncrease() {
        registry.register(new TestSkill("skill-1", "技能 1"));
        assertEquals(1, registry.size());

        registry.register(new TestSkill("skill-2", "技能 2"));
        assertEquals(2, registry.size());
    }

    @Test
    void testSize_afterUnregister_shouldDecrease() {
        registry.register(new TestSkill("skill-1", "技能 1"));
        registry.register(new TestSkill("skill-2", "技能 2"));

        registry.unregister("skill-1");
        assertEquals(1, registry.size());
    }

    // ==================== clear 测试 ====================

    @Test
    void testClear_shouldRemoveAllSkills() {
        registry.register(new TestSkill("skill-1", "技能 1"));
        registry.register(new TestSkill("skill-2", "技能 2"));
        registry.register(new TestSkill("skill-3", "技能 3"));

        registry.clear();

        assertEquals(0, registry.size());
        assertFalse(registry.contains("skill-1"));
        assertFalse(registry.contains("skill-2"));
        assertFalse(registry.contains("skill-3"));
    }

    @Test
    void testClear_emptyRegistry_shouldDoNothing() {
        assertDoesNotThrow(() -> registry.clear());
        assertEquals(0, registry.size());
    }

    @Test
    void testClear_andRegisterAgain_shouldSucceed() {
        registry.register(new TestSkill("skill-1", "技能 1"));
        registry.clear();
        registry.register(new TestSkill("skill-2", "技能 2"));

        assertEquals(1, registry.size());
        assertTrue(registry.contains("skill-2"));
    }

    // ==================== 边界条件测试 ====================

    @Test
    void testMultipleOperations_combined_shouldMaintainConsistency() {
        // 注册多个 Skill
        for (int i = 0; i < 10; i++) {
            registry.register(new TestSkill("skill-" + i, "技能 " + i));
        }

        assertEquals(10, registry.size());

        // 注销部分
        registry.unregister("skill-0");
        registry.unregister("skill-5");
        registry.unregister("skill-9");

        assertEquals(7, registry.size());

        // 查询
        List<Skill> found = registry.findByPattern("skill-[1-4].*");
        assertEquals(4, found.size());

        // 清空
        registry.clear();
        assertEquals(0, registry.size());
    }

    // ==================== 测试用 Skill 实现 ====================

    private static class TestSkill implements Skill {
        private final String id;
        private final String description;

        TestSkill(String id, String description) {
            this.id = id;
            this.description = description;
        }

        @Override
        public String getId() {
            return id;
        }

        @Override
        public String getDescription() {
            return description;
        }

        @Override
        public String getVersion() {
            return "1.0.0";
        }

        @Override
        public boolean isSupported(Prompt prompt) {
            return true;
        }

        @Override
        public String getInstruction(Prompt prompt) {
            return description;
        }
    }
}
