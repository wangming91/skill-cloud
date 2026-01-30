package cloud.skills.samples.demo;

import cloud.skills.api.Prompt;
import cloud.skills.api.ToolException;
import cloud.skills.mcp.client.McpSkillClient;
import cloud.skills.mcp.transport.TransportFactory;

import java.util.Map;

/**
 * 远程 MCP Skill 使用示例
 *
 * <p>展示如何通过 MCP 协议调用远程 Skill。
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public class RemoteSkillDemo {

    public static void main(String[] args) throws ToolException {
        // 创建 MCP 客户端
        McpSkillClient skillClient = McpSkillClient.builder()
                .id("order-management")
                .description("远程订单管理服务")
                .transport(TransportFactory.http("http://localhost:8080/skill/order"))
                .build();

        // 连接到远程服务
        skillClient.connect();

        // 创建带有上下文的 Prompt
        Prompt prompt = Prompt.of("帮我查询订单 A001 的详情")
                .toBuilder()
                .attrPut("tenant_id", "10001")
                .attrPut("tenant_name", "示例公司")
                .attrPut("user_role", "USER")
                .build();

        // 检查 Skill 是否支持此请求
        if (skillClient.isSupported(prompt)) {
            // 激活 Skill
            skillClient.onAttach(prompt);

            // 获取指令
            String instruction = skillClient.getInstruction(prompt);
            System.out.println("=== Skill 指令 ===");
            System.out.println(instruction);

            // 获取可用工具
            var tools = skillClient.getToolsName(prompt);
            System.out.println("=== 可用工具 ===");
            tools.forEach(System.out::println);

            // 调用工具
            Object result = skillClient.callTool("queryOrder", Map.of("orderId", "A001"));
            System.out.println("=== 工具执行结果 ===");
            System.out.println(result);

            // 停用 Skill
            skillClient.onDetach(prompt);
        } else {
            System.out.println("此 Skill 不支持当前请求");
        }

        // 断开连接
        skillClient.disconnect();
    }
}
