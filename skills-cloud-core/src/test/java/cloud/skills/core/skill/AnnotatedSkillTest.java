package cloud.skills.core.skill;

import cloud.skills.api.Prompt;
import cloud.skills.annotation.Skill;
import cloud.skills.annotation.SkillTool;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * AnnotatedSkill 测试
 */
class AnnotatedSkillTest {

    @Test
    void testWrapAnnotatedClass() {
        TestSkill target = new TestSkill();
        AnnotatedSkill skill = new AnnotatedSkill(target);

        assertEquals("test-skill", skill.getId());
        assertEquals("测试技能", skill.getDescription());
        assertEquals("1.0.0", skill.getVersion());
        assertEquals(0, skill.getPriority());
    }

    @Test
    void testIsSupported() {
        TestSkill target = new TestSkill();
        AnnotatedSkill skill = new AnnotatedSkill(target);

        Prompt prompt = Prompt.of("我想查询订单");
        assertTrue(skill.isSupported(prompt));

        Prompt emptyPrompt = Prompt.of("");
        assertFalse(skill.isSupported(emptyPrompt));
    }

    @Test
    void testGetInstruction() {
        TestSkill target = new TestSkill();
        AnnotatedSkill skill = new AnnotatedSkill(target);

        Prompt prompt = Prompt.of("查询订单")
                .toBuilder()
                .attrPut("tenant_name", "测试公司")
                .build();

        String instruction = skill.getInstruction(prompt);
        assertTrue(instruction.contains("测试公司"));
    }

    @Test
    void testGetTools() {
        TestSkill target = new TestSkill();
        AnnotatedSkill skill = new AnnotatedSkill(target);

        var tools = skill.getTools();
        assertEquals(2, tools.size());

        assertTrue(tools.stream().anyMatch(t -> t.getName().equals("queryOrder")));
        assertTrue(tools.stream().anyMatch(t -> t.getName().equals("cancelOrder")));
    }

    @Test
    void testWrapNonAnnotatedClassThrows() {
        Object target = new Object();
        assertThrows(IllegalArgumentException.class, () -> new AnnotatedSkill(target));
    }

    @Skill(id = "test-skill", description = "测试技能")
    static class TestSkill {

        @SkillTool(description = "根据订单号查询订单详情")
        public String queryOrder(String orderId) {
            return "订单 " + orderId + " 状态：已发货";
        }

        @SkillTool(description = "取消指定订单")
        public String cancelOrder(String orderId) {
            return "订单 " + orderId + " 已取消";
        }

        public boolean isSupported(Prompt prompt) {
            String content = prompt.getUserContent();
            return content != null && content.contains("订单");
        }

        public String getInstruction(Prompt prompt) {
            String tenantName = prompt.attrOrDefault("tenant_name", "当前租户");
            return "你是" + tenantName + "的订单助手";
        }
    }
}
