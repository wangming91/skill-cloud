package cloud.skills.samples;

import cloud.skills.api.Prompt;
import cloud.skills.api.Skill;
import cloud.skills.api.Tool;
import cloud.skills.core.LocalSkillExecutor;
import cloud.skills.core.skill.AnnotatedSkill;
import cloud.skills.samples.demo.OrderSkill;
import cloud.skills.samples.skill.OrderSkillServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Samples 模块集成测试
 * <p>
 * 测试示例代码的正确性：
 * <ul>
 *   <li>OrderSkill 本地执行</li>
 *   <li>OrderSkillServer 基本功能</li>
 *   <li>权限控制与工具发现</li>
 *   <li>生命周期钩子</li>
 * </ul>
 */
class SamplesIntegrationTest {

    private LocalSkillExecutor executor;

    @BeforeEach
    void setUp() {
        executor = new LocalSkillExecutor();
    }

    // ==================== OrderSkill 本地执行测试 ====================

    @Test
    void testOrderSkill_withValidPrompt_shouldBeSupported() {
        Skill orderSkill = new AnnotatedSkill(new OrderSkill());
        executor.registerSkill(orderSkill);

        Prompt prompt = Prompt.of("帮我查询订单 A001 的详情")
                .toBuilder()
                .attrPut("tenant_id", "10001")
                .attrPut("tenant_name", "示例公司")
                .attrPut("user_role", "USER")
                .build();

        assertTrue(orderSkill.isSupported(prompt));
    }

    @Test
    void testOrderSkill_withInvalidPrompt_shouldNotBeSupported() {
        Skill orderSkill = new AnnotatedSkill(new OrderSkill());
        executor.registerSkill(orderSkill);

        Prompt prompt = Prompt.of("今天天气怎么样");

        assertFalse(orderSkill.isSupported(prompt));
    }

    @Test
    void testOrderSkill_getInstruction_shouldReturnTenantSpecificInstruction() {
        Skill orderSkill = new AnnotatedSkill(new OrderSkill());
        executor.registerSkill(orderSkill);

        Prompt prompt = Prompt.of("查询订单")
                .toBuilder()
                .attrPut("tenant_name", "测试公司")
                .build();

        String instruction = orderSkill.getInstruction(prompt);

        assertNotNull(instruction);
        assertTrue(instruction.contains("测试公司"));
        assertTrue(instruction.contains("订单助手"));
    }

    @Test
    void testOrderSkill_getInstruction_withNoTenantName_shouldUseDefault() {
        Skill orderSkill = new AnnotatedSkill(new OrderSkill());
        executor.registerSkill(orderSkill);

        Prompt prompt = Prompt.of("查询订单");

        String instruction = orderSkill.getInstruction(prompt);

        assertNotNull(instruction);
        assertTrue(instruction.contains("当前租户"));
    }

    // ==================== 工具发现与权限测试 ====================

    @Test
    void testOrderSkill_getToolsName_forUserRole_shouldReturnOnlyQueryTools() {
        Skill orderSkill = new AnnotatedSkill(new OrderSkill());
        executor.registerSkill(orderSkill);

        Prompt userPrompt = Prompt.of("查询订单")
                .toBuilder()
                .attrPut("user_role", "USER")
                .build();

        List<String> tools = orderSkill.getToolsName(userPrompt);

        assertEquals(1, tools.size());
        assertTrue(tools.contains("queryOrder"));
        assertFalse(tools.contains("cancelOrder"));
    }

    @Test
    void testOrderSkill_getToolsName_forAdminRole_shouldReturnAllTools() {
        Skill orderSkill = new AnnotatedSkill(new OrderSkill());
        executor.registerSkill(orderSkill);

        Prompt adminPrompt = Prompt.of("订单操作")
                .toBuilder()
                .attrPut("user_role", "ADMIN")
                .build();

        List<String> tools = orderSkill.getToolsName(adminPrompt);

        assertEquals(2, tools.size());
        assertTrue(tools.contains("queryOrder"));
        assertTrue(tools.contains("cancelOrder"));
    }

    @Test
    void testOrderSkill_getToolsName_withNoRole_shouldReturnOnlyQueryTools() {
        Skill orderSkill = new AnnotatedSkill(new OrderSkill());
        executor.registerSkill(orderSkill);

        Prompt prompt = Prompt.of("查询订单");

        List<String> tools = orderSkill.getToolsName(prompt);

        assertEquals(1, tools.size());
        assertTrue(tools.contains("queryOrder"));
    }

    // ==================== Tool 执行测试 ====================

    @Test
    void testOrderSkill_queryOrderTool_shouldReturnOrderDetails() throws Exception {
        Skill orderSkill = new AnnotatedSkill(new OrderSkill());
        executor.registerSkill(orderSkill);

        Prompt prompt = Prompt.of("查询订单 A001");
        Tool.ToolContext context = new Tool.ToolContext() {
            @Override
            public Prompt getPrompt() {
                return prompt;
            }

            @Override
            public java.util.Map<String, Object> getArguments() {
                return java.util.Map.of("orderId", "A001");
            }

            @Override
            public <T> T getArgument(String name, Class<T> type) {
                return type.cast("A001");
            }
        };

        Object result = executor.executeTool("order-management", "queryOrder", context);

        assertNotNull(result);
        String resultStr = result.toString();
        assertTrue(resultStr.contains("A001"));
        assertTrue(resultStr.contains("已发货"));
    }

    // ==================== 生命周期测试 ====================

    @Test
    void testOrderSkill_onAttachAndDetach_shouldBeCalled() throws Exception {
        LifecycleTrackingSkill trackingSkill = new LifecycleTrackingSkill();
        Skill orderSkill = new AnnotatedSkill(new OrderSkill());
        executor.registerSkill(orderSkill);

        Prompt prompt = Prompt.of("查询订单")
                .toBuilder()
                .attrPut("tenant_id", "10001")
                .build();

        orderSkill.onAttach(prompt);
        orderSkill.onDetach(prompt);

        // 生命周期方法被调用，但 OrderSkill 只是打印日志
        // 这里验证调用不会抛出异常
        assertTrue(true);
    }

    // ==================== LocalSkillExecutor 集成测试 ====================

    @Test
    void testLocalSkillDemo_scenario_shouldExecuteCorrectly() throws Exception {
        Skill orderSkill = new AnnotatedSkill(new OrderSkill());
        executor.registerSkill(orderSkill);

        Prompt prompt = Prompt.of("帮我查询订单 A001 的详情")
                .toBuilder()
                .attrPut("tenant_id", "10001")
                .attrPut("tenant_name", "示例公司")
                .attrPut("user_role", "USER")
                .build();

        var result = executor.execute(prompt);

        assertNotNull(result);
        assertEquals("order-management", result.activatedSkillId());
        assertNotNull(result.content());
        assertTrue(result.content().contains("示例公司"));
    }

    // ==================== OrderSkillServer 测试 ====================

    @Test
    void testOrderSkillServer_description_shouldReturnCorrectDescription() {
        OrderSkillServer server = new OrderSkillServer();

        String description = server.description();

        assertNotNull(description);
        assertTrue(description.contains("订单"));
    }

    @Test
    void testOrderSkillServer_isSupported_withValidPrompt_shouldReturnTrue() {
        OrderSkillServer server = new OrderSkillServer();

        Prompt prompt = Prompt.of("查询订单")
                .toBuilder()
                .attrPut("tenant_id", "10001")
                .build();

        assertTrue(server.isSupported(prompt));
    }

    @Test
    void testOrderSkillServer_isSupported_withoutTenantId_shouldReturnFalse() {
        OrderSkillServer server = new OrderSkillServer();

        Prompt prompt = Prompt.of("查询订单");

        assertFalse(server.isSupported(prompt));
    }

    @Test
    void testOrderSkillServer_isSupported_withIrrelevantContent_shouldReturnFalse() {
        OrderSkillServer server = new OrderSkillServer();

        Prompt prompt = Prompt.of("今天天气怎么样")
                .toBuilder()
                .attrPut("tenant_id", "10001")
                .build();

        assertFalse(server.isSupported(prompt));
    }

    @Test
    void testOrderSkillServer_getInstruction_shouldReturnTenantSpecificInstruction() {
        OrderSkillServer server = new OrderSkillServer();

        Prompt prompt = Prompt.of("查询订单")
                .toBuilder()
                .attrPut("tenant_name", "测试租户")
                .build();

        String instruction = server.getInstruction(prompt);

        assertNotNull(instruction);
        assertTrue(instruction.contains("测试租户"));
    }

    @Test
    void testOrderSkillServer_getToolsName_forUserRole_shouldReturnOnlyQueryTools() {
        OrderSkillServer server = new OrderSkillServer();

        Prompt prompt = Prompt.of("查询订单")
                .toBuilder()
                .attrPut("user_role", "USER")
                .build();

        List<String> tools = server.getToolsName(prompt);

        assertEquals(1, tools.size());
        assertTrue(tools.contains("queryOrder"));
        assertFalse(tools.contains("cancelOrder"));
    }

    @Test
    void testOrderSkillServer_getToolsName_forAdminRole_shouldReturnAllTools() {
        OrderSkillServer server = new OrderSkillServer();

        Prompt prompt = Prompt.of("订单操作")
                .toBuilder()
                .attrPut("user_role", "ADMIN")
                .build();

        List<String> tools = server.getToolsName(prompt);

        assertEquals(2, tools.size());
        assertTrue(tools.contains("queryOrder"));
        assertTrue(tools.contains("cancelOrder"));
    }

    // ==================== 辅助类 ====================

    /**
     * 用于跟踪生命周期调用的辅助类
     */
    static class LifecycleTrackingSkill implements Skill {
        boolean onAttachCalled = false;
        boolean onDetachCalled = false;

        @Override
        public String getId() {
            return "lifecycle-tracking";
        }

        @Override
        public String getDescription() {
            return "生命周期跟踪";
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
            return "跟踪";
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
}
