package cloud.skills.samples.demo;

import cloud.skills.api.Prompt;
import cloud.skills.api.Skill;
import cloud.skills.api.SkillExecutor;
import cloud.skills.core.LocalSkillExecutor;
import cloud.skills.core.skill.AnnotatedSkill;

/**
 * 本地 Skill 使用示例
 *
 * <p>展示如何使用本地 Skill，无需网络调用。
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public class LocalSkillDemo {

    public static void main(String[] args) throws Exception {
        // 创建 Skill 执行器
        SkillExecutor executor = new LocalSkillExecutor();

        // 注册本地 Skill
        Skill orderSkill = new AnnotatedSkill(new OrderSkill());
        executor.registerSkill(orderSkill);

        // 创建带有上下文的 Prompt
        Prompt prompt = Prompt.of("帮我查询订单 A001 的详情")
                .toBuilder()
                .attrPut("tenant_id", "10001")
                .attrPut("tenant_name", "示例公司")
                .attrPut("user_role", "USER")
                .build();

        // 执行
        SkillExecutor.ExecutionResult result = executor.execute(prompt);

        System.out.println("=== 执行结果 ===");
        System.out.println("内容: " + result.content());
        System.out.println("激活的 Skill: " + result.activatedSkillId());
        System.out.println("工具调用数: " + result.toolCalls().size());
    }
}
