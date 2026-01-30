package cloud.skills.samples.demo;

import cloud.skills.annotation.RequireRole;
import cloud.skills.annotation.Skill;
import cloud.skills.annotation.SkillTool;
import cloud.skills.api.Prompt;

import java.util.ArrayList;
import java.util.List;

/**
 * 订单 Skill - 使用注解定义
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
@Skill(
        id = "order-management",
        description = "提供订单查询、创建和取消功能",
        version = "1.0.0"
)
public class OrderSkill {

    /**
     * 智能准入检查
     */
    public boolean isSupported(Prompt prompt) {
        return prompt.getUserContent() != null
                && prompt.getUserContent().contains("订单");
    }

    /**
     * 获取动态指令
     */
    public String getInstruction(Prompt prompt) {
        String tenantName = prompt.attrOrDefault("tenant_name", "当前租户");
        return "你是" + tenantName + "的订单助手。负责处理订单相关的查询和操作。";
    }

    /**
     * 权限控制：根据角色返回可用工具
     */
    public List<String> getToolsName(Prompt prompt) {
        List<String> tools = new ArrayList<>();
        tools.add("queryOrder");

        // 只有管理员可以取消订单
        if ("ADMIN".equals(prompt.attr("user_role"))) {
            tools.add("cancelOrder");
        }

        return tools;
    }

    /**
     * 查询订单
     */
    @SkillTool(description = "根据订单号查询订单详情")
    public String queryOrder(String orderId) {
        // 模拟查询逻辑
        return String.format("订单 %s 的详情：状态=已发货，商品=机械键盘，金额=399元", orderId);
    }

    /**
     * 取消订单 - 需要 ADMIN 角色
     */
    @SkillTool(description = "取消指定的订单")
    @RequireRole("ADMIN")
    public String cancelOrder(String orderId) {
        // 模拟取消逻辑
        return String.format("订单 %s 已成功取消", orderId);
    }

    /**
     * 生命周期：Skill 被激活时
     */
    public void onAttach(Prompt prompt) {
        System.out.println("[OrderSkill] 已激活，租户: " + prompt.attr("tenant_id"));
    }

    /**
     * 生命周期：Skill 被停用时
     */
    public void onDetach(Prompt prompt) {
        System.out.println("[OrderSkill] 已停用");
    }
}
