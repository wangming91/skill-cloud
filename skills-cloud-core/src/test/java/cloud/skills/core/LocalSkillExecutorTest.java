package cloud.skills.core;

import cloud.skills.api.Prompt;
import cloud.skills.api.Skill;
import cloud.skills.api.SkillExecutionException;
import cloud.skills.api.Tool;
import cloud.skills.annotation.SkillTool;
import cloud.skills.core.skill.AnnotatedSkill;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * LocalSkillExecutor 测试
 * <p>
 * 测试本地 Skill 执行器的核心功能：
 * <ul>
 *   <li>Skill 注册与注销</li>
 *   <li>Prompt 执行与匹配</li>
 *   <li>Tool 调用</li>
 *   <li>优先级处理</li>
 *   <li>生命周期管理</li>
 * </ul>
 */
class LocalSkillExecutorTest {

    private LocalSkillExecutor executor;

    @BeforeEach
    void setUp() {
        executor = new LocalSkillExecutor();
    }

    // ==================== 注册功能测试 ====================

    @Test
    void testRegisterSkill() {
        Skill skill = new TestSkill();
        executor.registerSkill(skill);

        assertEquals(1, executor.getSkillCount());
        assertEquals(skill, executor.getSkill(skill.getId()));
    }

    @Test
    void testRegisterDuplicateSkillThrows() {
        Skill skill = new TestSkill();
        executor.registerSkill(skill);

        assertThrows(IllegalArgumentException.class, () -> executor.registerSkill(skill));
    }

    @Test
    void testRegisterNullSkill_shouldThrowException() {
        assertThrows(NullPointerException.class, () -> executor.registerSkill(null));
    }

    @Test
    void testUnregisterSkill() {
        Skill skill = new TestSkill();
        executor.registerSkill(skill);

        assertTrue(executor.unregisterSkill(skill.getId()));
        assertEquals(0, executor.getSkillCount());
    }

    @Test
    void testUnregisterNonExistingSkill_shouldReturnFalse() {
        assertFalse(executor.unregisterSkill("non-existing"));
    }

    @Test
    void testGetAllSkills_shouldReturnUnmodifiableCollection() {
        executor.registerSkill(new TestSkill());

        var skills = executor.getAllSkills();

        assertNotNull(skills);
        assertEquals(1, skills.size());
        assertThrows(UnsupportedOperationException.class, () -> skills.clear());
    }

    // ==================== 执行功能测试 ====================

    @Test
    void testExecuteWithSupportedSkill() throws SkillExecutionException {
        TestSkill skill = new TestSkill();
        executor.registerSkill(skill);

        Prompt prompt = Prompt.of("测试订单查询")
                .toBuilder()
                .attrPut("tenant_id", "123")
                .build();

        var result = executor.execute(prompt);

        assertNotNull(result);
        assertEquals("test-skill", result.activatedSkillId());
    }

    @Test
    void testExecuteWithNoSupportedSkill() throws SkillExecutionException {
        TestSkill skill = new TestSkill();
        executor.registerSkill(skill);

        Prompt prompt = Prompt.of("无关内容");

        var result = executor.execute(prompt);

        assertNotNull(result);
        assertNull(result.activatedSkillId());
    }

    @Test
    void testExecuteWithAnnotatedSkill() throws SkillExecutionException {
        Skill skill = new AnnotatedSkill(new AnnotatedTestSkill());
        executor.registerSkill(skill);

        Prompt prompt = Prompt.of("查询订单")
                .toBuilder()
                .attrPut("tenant_id", "123")
                .build();

        var result = executor.execute(prompt);

        assertNotNull(result);
        assertEquals("order-management", result.activatedSkillId());
    }

    @Test
    void testExecuteWithNullPrompt_shouldThrowException() {
        assertThrows(NullPointerException.class, () -> executor.execute(null));
    }

    @Test
    void testExecuteWithMultipleSkills_shouldChooseHighestPriority() throws SkillExecutionException {
        // 注册多个不同优先级的 Skill
        @cloud.skills.annotation.Skill(id = "low-priority", description = "低优先级", priority = 10)
        class LowSkill implements Skill {
            @Override
            public String getId() { return "low-priority"; }
            @Override
            public String getDescription() { return "低优先级"; }
            @Override
            public String getVersion() { return "1.0.0"; }
            @Override
            public boolean isSupported(Prompt prompt) { return true; }
            @Override
            public String getInstruction(Prompt prompt) { return "低优先级"; }
        }

        @cloud.skills.annotation.Skill(id = "high-priority", description = "高优先级", priority = 100)
        class HighSkill implements Skill {
            @Override
            public String getId() { return "high-priority"; }
            @Override
            public String getDescription() { return "高优先级"; }
            @Override
            public String getVersion() { return "1.0.0"; }
            @Override
            public boolean isSupported(Prompt prompt) { return true; }
            @Override
            public String getInstruction(Prompt prompt) { return "高优先级"; }
        }

        executor.registerSkill(new AnnotatedSkill(new LowSkill()));
        executor.registerSkill(new AnnotatedSkill(new HighSkill()));

        Prompt prompt = Prompt.of("测试");

        var result = executor.execute(prompt);

        assertNotNull(result);
        assertEquals("high-priority", result.activatedSkillId());
    }

    @Test
    void testExecute_withSkillHavingCustomGetInstruction() throws SkillExecutionException {
        TestSkill skill = new TestSkill();
        executor.registerSkill(skill);

        Prompt prompt = Prompt.of("测试订单");

        var result = executor.execute(prompt);

        assertNotNull(result);
        assertTrue(result.content().contains("你是一个测试助手"));
    }

    // ==================== Tool 执行测试 ====================

    @Test
    void testExecuteTool_withValidTool_shouldSucceed() throws SkillExecutionException {
        Skill skill = new AnnotatedSkill(new AnnotatedTestSkill());
        executor.registerSkill(skill);

        Prompt prompt = Prompt.of("查询订单");
        Object result = executor.executeTool("order-management", "queryOrder",
                new Tool.ToolContext() {
                    @Override
                    public Prompt getPrompt() {
                        return prompt;
                    }

                    @Override
                    public Map<String, Object> getArguments() {
                        return Map.of("orderId", "A001");
                    }

                    @Override
                    public <T> T getArgument(String name, Class<T> type) {
                        return type.cast("A001");
                    }
                });

        assertEquals("订单 A001 状态：已发货", result);
    }

    @Test
    void testExecuteTool_withNonExistingSkill_shouldThrowException() {
        Prompt prompt = Prompt.of("test");

        assertThrows(SkillExecutionException.class, () ->
            executor.executeTool("non-existing", "tool", createToolContext(prompt))
        );
    }

    @Test
    void testExecuteTool_withNonExistingTool_shouldThrowException() throws SkillExecutionException {
        Skill skill = new AnnotatedSkill(new AnnotatedTestSkill());
        executor.registerSkill(skill);

        Prompt prompt = Prompt.of("test");

        assertThrows(SkillExecutionException.class, () ->
            executor.executeTool("order-management", "non-existing", createToolContext(prompt))
        );
    }

    // ==================== 生命周期测试 ====================

    @Test
    void testLifecycle_onAttachAndDetach_shouldBeCalled() throws SkillExecutionException {
        LifecycleSkill skill = new LifecycleSkill();
        executor.registerSkill(skill);

        Prompt prompt = Prompt.of("测试");

        executor.execute(prompt);

        assertTrue(skill.onAttachCalled);
        assertTrue(skill.onDetachCalled);
    }

    @Test
    void testLifecycle_onDetachCalledEvenOnException() {
        ExceptionSkill skill = new ExceptionSkill();
        executor.registerSkill(skill);

        Prompt prompt = Prompt.of("测试");

        assertThrows(SkillExecutionException.class, () -> executor.execute(prompt));
        assertTrue(skill.onDetachCalled);
    }

    // ==================== 边界条件测试 ====================

    @Test
    void testEmptyExecutor_shouldReturnNoSkillResult() throws SkillExecutionException {
        Prompt prompt = Prompt.of("test");

        var result = executor.execute(prompt);

        assertNotNull(result);
        assertNull(result.activatedSkillId());
    }

    @Test
    void testGetSkill_withNonExistingId_shouldReturnNull() {
        assertNull(executor.getSkill("non-existing"));
    }

    // ==================== 辅助方法 ====================

    private Tool.ToolContext createToolContext(Prompt prompt) {
        return new Tool.ToolContext() {
            @Override
            public Prompt getPrompt() {
                return prompt;
            }

            @Override
            public Map<String, Object> getArguments() {
                return Map.of();
            }

            @Override
            public <T> T getArgument(String name, Class<T> type) {
                return null;
            }
        };
    }

    // ==================== 测试用 Skill 实现 ====================

    @cloud.skills.annotation.Skill(id = "test-skill", description = "测试技能")
    static class TestSkill implements Skill {

        @Override
        public String getId() {
            return "test-skill";
        }

        @Override
        public String getDescription() {
            return "测试技能";
        }

        @Override
        public boolean isSupported(Prompt prompt) {
            String content = prompt.getUserContent();
            return content != null && content.contains("订单");
        }

        @Override
        public String getInstruction(Prompt prompt) {
            return "你是一个测试助手";
        }
    }

    @cloud.skills.annotation.Skill(id = "order-management", description = "提供订单查询、创建和取消功能")
    static class AnnotatedTestSkill {

        @SkillTool(description = "根据订单号查询订单详情")
        public String queryOrder(String orderId) {
            return "订单 " + orderId + " 状态：已发货";
        }

        public boolean isSupported(Prompt prompt) {
            String content = prompt.getUserContent();
            return content != null && content.contains("订单");
        }

        public String getInstruction(Prompt prompt) {
            return "你是订单助手";
        }
    }

    static class LifecycleSkill implements Skill {
        boolean onAttachCalled = false;
        boolean onDetachCalled = false;

        @Override
        public String getId() {
            return "lifecycle-skill";
        }

        @Override
        public String getDescription() {
            return "生命周期测试";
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
            return "测试";
        }

        @Override
        public void onAttach(Prompt prompt) {
            onAttachCalled = true;
        }

        @Override
        public void onDetach(Prompt prompt) {
            onDetachCalled = true;
        }
    }

    static class ExceptionSkill implements Skill {
        boolean onDetachCalled = false;

        @Override
        public String getId() {
            return "exception-skill";
        }

        @Override
        public String getDescription() {
            return "异常测试";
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
            throw new RuntimeException("Test exception");
        }

        @Override
        public void onDetach(Prompt prompt) {
            onDetachCalled = true;
        }
    }
}
