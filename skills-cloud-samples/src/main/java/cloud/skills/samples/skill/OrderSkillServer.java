package cloud.skills.samples.skill;

import cloud.skills.api.Prompt;
import cloud.skills.annotation.SkillTool;
import cloud.skills.mcp.server.McpServerEndpoint;
import cloud.skills.mcp.server.McpSkillServer;

import java.util.ArrayList;
import java.util.List;

/**
 * 订单管理 Skill 示例
 *
 * <p>展示如何使用注解开发一个完整的 Skill，包括：
 * <ul>
 *   <li>智能准入（isSupported）</li>
 *   <li>动态指令（getInstruction）</li>
 *   <li>细粒度权限控制（getToolsName）</li>
 *   <li>生命周期钩子（onAttach/onDetach）</li>
 * </ul>
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
@McpServerEndpoint("/skill/order")
public class OrderSkillServer extends McpSkillServer {

    @Override
    public String description() {
        return "提供订单查询与取消的专业技能";
    }

    /**
     * 智能准入：根据 Prompt 内容与属性决定是否响应
     */
    @Override
    public boolean isSupported(Prompt prompt) {
        // 语义检查：意图是否相关
        boolean isOrderTask = prompt.getUserContent() != null
                && prompt.getUserContent().contains("订单");

        // 安全检查：必须有租户 ID
        boolean hasTenant = prompt.attr("tenant_id") != null;

        return isOrderTask && hasTenant;
    }

    /**
     * 动态指令：根据上下文为大模型注入实时"行为准则"
     */
    @Override
    public String getInstruction(Prompt prompt) {
        String tenantName = prompt.attrOrDefault("tenant_name", "未知租户");
        return "你现在是[" + tenantName + "]的订单主管。请只处理该租户下的订单数据，禁止跨租户查询。";
    }

    /**
     * 挂载钩子：技能被激活时触发
     */
    @Override
    public void onAttach(Prompt prompt) {
        String tenantId = prompt.attr("tenant_id").toString();
        System.out.println("订单技能已挂载，当前租户：" + tenantId);
        // 可以在此处通过 prompt.addMessage() 注入 Few-shot 或背景知识
    }

    /**
     * 分离钩子：技能被停用时触发
     */
    @Override
    public void onDetach(Prompt prompt) {
        System.out.println("订单技能已分离");
    }

    /**
     * 动态能力发现：根据用户权限决定暴露哪些工具
     */
    @Override
    public List<String> getToolsName(Prompt prompt) {
        List<String> tools = new ArrayList<>();

        // 基础权限：所有合规用户可见
        tools.add("queryOrder");

        // 细粒度权限：仅 ADMIN 角色可见"取消订单"工具
        Object userRole = prompt.attr("user_role");
        if ("ADMIN".equals(userRole)) {
            tools.add("cancelOrder");
        }

        return tools;
    }

    /**
     * 查询订单工具 - 所有用户可用
     */
    @SkillTool(description = "根据订单号查询订单详情，包括订单状态、商品信息和物流信息")
    public String queryOrder(String orderId) {
        // 模拟订单查询
        Order order = OrderRepository.findById(orderId);
        if (order == null) {
            return "订单 " + orderId + " 不存在";
        }
        return String.format("订单 %s 状态：%s，商品：%s，金额：%.2f元",
                order.getId(), order.getStatus(), order.getProductName(), order.getAmount());
    }

    /**
     * 取消订单工具 - 仅 ADMIN 角色可用
     */
    @SkillTool(description = "取消指定订单，此操作需要管理员权限")
    public String cancelOrder(String orderId) {
        Order order = OrderRepository.findById(orderId);
        if (order == null) {
            return "订单 " + orderId + " 不存在";
        }
        if ("已取消".equals(order.getStatus())) {
            return "订单 " + orderId + " 已经是取消状态";
        }
        order.setStatus("已取消");
        return "订单 " + orderId + " 已成功取消";
    }

    /**
     * 模拟的订单仓储
     */
    private static class OrderRepository {
        private static final List<Order> ORDERS = List.of(
                new Order("A001", "已发货", "机械键盘", 399.00),
                new Order("A002", "待付款", "无线鼠标", 129.00),
                new Order("A003", "已完成", "显示器", 1299.00)
        );

        public static Order findById(String id) {
            return ORDERS.stream()
                    .filter(o -> o.getId().equals(id))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * 订单实体
     */
    private static class Order {
        private final String id;
        private String status;
        private final String productName;
        private final double amount;

        public Order(String id, String status, String productName, double amount) {
            this.id = id;
            this.status = status;
            this.productName = productName;
            this.amount = amount;
        }

        public String getId() {
            return id;
        }

        public String getStatus() {
            return status;
        }

        public String getProductName() {
            return productName;
        }

        public double getAmount() {
            return amount;
        }

        public void setStatus(String status) {
            this.status = status;
        }
    }
}
