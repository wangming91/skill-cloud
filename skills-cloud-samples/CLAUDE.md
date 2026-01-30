[根目录](../CLAUDE.md) > **skills-cloud-samples**

---

# skills-cloud-samples 模块文档

> 最后更新：2026-01-30

---

## 变更记录 (Changelog)

| 日期 | 版本 | 变更内容 |
|------|------|----------|
| 2026-01-30 | 1.0.0 | 初始化模块文档 |

---

## 模块职责

`skills-cloud-samples` 是 Skills Cloud 框架的**示例应用模块**，提供完整的使用示例和最佳实践。

**核心职责：**
- 演示本地 Skill 的使用 - `LocalSkillDemo`
- 演示远程 MCP Skill 的使用 - `RemoteSkillDemo`
- 提供订单管理 Skill 示例 - `OrderSkill`、`OrderSkillServer`
- 展示注解驱动的开发模式

---

## 入口与启动

### 模块入口

```
cloud.skills.samples
├── SamplesApplication.java        # 应用主入口
├── demo/
│   ├── LocalSkillDemo.java       # 本地 Skill 演示
│   ├── RemoteSkillDemo.java      # 远程 MCP Skill 演示
│   └── OrderSkill.java           # 订单 Skill（注解式）
└── skill/
    └── OrderSkillServer.java     # 订单 Skill 服务端
```

### 依赖关系

```xml
<dependencies>
    <dependency>
        <groupId>cloud.skills</groupId>
        <artifactId>skills-cloud-core</artifactId>
    </dependency>
    <dependency>
        <groupId>cloud.skills</groupId>
        <artifactId>skills-cloud-mcp</artifactId>
    </dependency>
    <dependency>
        <groupId>cloud.skills</groupId>
        <artifactId>skills-cloud-annotations</artifactId>
    </dependency>
    <dependency>
        <groupId>cloud.skills</groupId>
        <artifactId>skills-cloud-enterprise</artifactId>
    </dependency>
    <dependency>
        <groupId>org.noear</groupId>
        <artifactId>solon-web</artifactId>
    </dependency>
    <dependency>
        <groupId>org.noear</groupId>
        <artifactId>solon-logging-logback</artifactId>
    </dependency>
</dependencies>
```

---

## 对外接口

### SamplesApplication

**文件路径：** `src/main/java/cloud/skills/samples/SamplesApplication.java`

**功能：** Solon 应用主入口，用于启动 Web 服务器和 MCP 端点。

**启动方式：**
```bash
# 编译
mvn clean package

# 运行
java -jar target/skills-cloud-samples-1.0.0-SNAPSHOT.jar
```

---

### OrderSkill

**文件路径：** `src/main/java/cloud/skills/samples/demo/OrderSkill.java`

**功能：** 使用注解定义的订单管理 Skill，演示完整的注解驱动开发模式。

**注解配置：**
```java
@Skill(
    id = "order-management",
    description = "提供订单查询、创建和取消功能",
    version = "1.0.0"
)
public class OrderSkill {

    // 智能准入检查
    public boolean isSupported(Prompt prompt) {
        return prompt.getUserContent() != null
            && prompt.getUserContent().contains("订单");
    }

    // 动态指令
    public String getInstruction(Prompt prompt) {
        String tenantName = prompt.attrOrDefault("tenant_name", "当前租户");
        return "你是" + tenantName + "的订单助手。负责处理订单相关的查询和操作。";
    }

    // 权限控制
    public List<String> getToolsName(Prompt prompt) {
        List<String> tools = new ArrayList<>();
        tools.add("queryOrder");

        // 只有管理员可以取消订单
        if ("ADMIN".equals(prompt.attr("user_role"))) {
            tools.add("cancelOrder");
        }
        return tools;
    }

    // 工具：查询订单
    @SkillTool(description = "根据订单号查询订单详情")
    public String queryOrder(String orderId) {
        return String.format("订单 %s 的详情：状态=已发货，商品=机械键盘，金额=399元", orderId);
    }

    // 工具：取消订单（需要 ADMIN 角色）
    @SkillTool(description = "取消指定的订单")
    @RequireRole("ADMIN")
    public String cancelOrder(String orderId) {
        return String.format("订单 %s 已成功取消", orderId);
    }

    // 生命周期钩子
    public void onAttach(Prompt prompt) {
        System.out.println("[OrderSkill] 已激活，租户: " + prompt.attr("tenant_id"));
    }

    public void onDetach(Prompt prompt) {
        System.out.println("[OrderSkill] 已停用");
    }
}
```

---

### LocalSkillDemo

**文件路径：** `src/main/java/cloud/skills/samples/demo/LocalSkillDemo.java`

**功能：** 演示如何使用本地 Skill，无需网络调用。

**完整示例：**
```java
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
```

**运行方式：**
```bash
java -cp target/classes:... cloud.skills.samples.demo.LocalSkillDemo
```

---

### RemoteSkillDemo

**文件路径：** `src/main/java/cloud/skills/samples/demo/RemoteSkillDemo.java`

**功能：** 演示如何通过 MCP 协议调用远程 Skill。

**完整示例：**
```java
public static void main(String[] args) {
    // 创建 MCP 客户端
    McpSkillClient skillClient = McpSkillClient.builder()
        .id("order-management")
        .description("远程订单管理服务")
        .transport(McpTransport.http("http://localhost:8080/skill/order"))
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
```

---

### OrderSkillServer

**文件路径：** `src/main/java/cloud/skills/samples/skill/OrderSkillServer.java`

**功能：** 演示如何将本地业务逻辑导出为远程 MCP Skill。

**完整示例：**
```java
@McpServerEndpoint("/skill/order")
public class OrderSkillServer extends McpSkillServer {

    @Override
    public String description() {
        return "提供订单查询与取消的专业技能";
    }

    @Override
    public boolean isSupported(Prompt prompt) {
        boolean isOrderTask = prompt.getUserContent().contains("订单");
        boolean hasTenant = prompt.attr("tenant_id") != null;
        return isOrderTask && hasTenant;
    }

    @SkillTool(description = "根据订单号查询详情")
    public String queryOrder(String orderId) {
        return "订单 " + orderId + " 状态：已发货";
    }

    @SkillTool(description = "取消指定订单")
    public String cancelOrder(String orderId) {
        return "订单 " + orderId + " 已成功取消";
    }
}

// 启动服务（在 Solon 应用中）
OrderSkillServer server = new OrderSkillServer();
server.start(McpTransport.http(8080));
```

---

## 关键依赖与配置

### Maven 依赖

```xml
<dependency>
    <groupId>cloud.skills</groupId>
    <artifactId>skills-cloud-samples</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

### Solon 配置

应用使用 Solon 框架启动 Web 服务器，默认端口为 8080。

---

## 数据模型

### 订单 Skill 数据流

**本地调用流程：**
```
LocalSkillDemo
    ↓
创建 LocalSkillExecutor
    ↓
注册 OrderSkill (AnnotatedSkill)
    ↓
创建 Prompt (userContent + attributes)
    ↓
executor.execute(prompt)
    ↓
OrderSkill.isSupported() → true
    ↓
OrderSkill.onAttach()
    ↓
OrderSkill.getInstruction()
    ↓
返回 ExecutionResult
```

**远程调用流程：**
```
RemoteSkillDemo
    ↓
创建 McpSkillClient
    ↓
connect() → 握手
    ↓
isSupported(prompt) → 远程调用
    ↓
onAttach(prompt) → 远程调用
    ↓
callTool("queryOrder", args) → 远程调用
    ↓
onDetach(prompt) → 远程调用
    ↓
disconnect()
```

---

## 测试与质量

### 测试覆盖

| 测试类 | 测试内容 | 状态 |
|--------|----------|------|
| - | 示例应用无单独测试 | - |

**说明：** 示例代码本身就是测试，可以通过运行 Demo 类验证功能。

---

## 常见问题 (FAQ)

**Q: 如何运行本地 Skill 示例？**

A: 编译项目后运行 `LocalSkillDemo` 主类：
```bash
mvn clean package
java -cp target/skills-cloud-samples-1.0.0-SNAPSHOT.jar:... \
  cloud.skills.samples.demo.LocalSkillDemo
```

**Q: 如何运行远程 MCP Skill 示例？**

A: 先启动 `OrderSkillServer`，再运行 `RemoteSkillDemo`：
```bash
# 终端 1：启动服务
java -jar target/skills-cloud-samples-1.0.0-SNAPSHOT.jar

# 终端 2：运行客户端
java -cp target/classes:... cloud.skills.samples.demo.RemoteSkillDemo
```

**Q: 如何修改示例代码？**

A: 直接修改 `OrderSkill` 类，重新编译运行即可。

---

## 相关文件清单

### 源代码

| 文件 | 说明 |
|------|------|
| `src/main/java/cloud/skills/samples/SamplesApplication.java` | 应用主入口 |
| `src/main/java/cloud/skills/samples/demo/LocalSkillDemo.java` | 本地 Skill 演示 |
| `src/main/java/cloud/skills/samples/demo/RemoteSkillDemo.java` | 远程 MCP Skill 演示 |
| `src/main/java/cloud/skills/samples/demo/OrderSkill.java` | 订单 Skill（注解式） |
| `src/main/java/cloud/skills/samples/skill/OrderSkillServer.java` | 订单 Skill 服务端 |

---

## 扩展阅读

- **依赖模块**:
  - [skills-cloud-core](../skills-cloud-core/CLAUDE.md) - 核心 Skill 执行
  - [skills-cloud-mcp](../skills-cloud-mcp/CLAUDE.md) - MCP 协议支持
  - [skills-cloud-annotations](../skills-cloud-annotations/CLAUDE.md) - 注解支持
  - [skills-cloud-enterprise](../skills-cloud-enterprise/CLAUDE.md) - 企业特性
- **Solon 框架**: [https://solon.noear.org/](https://solon.noear.org/)
