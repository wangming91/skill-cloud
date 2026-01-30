[根目录](../CLAUDE.md) > **skills-cloud-mcp**

---

# skills-cloud-mcp 模块文档

> 最后更新：2026-01-30

---

## 变更记录 (Changelog)

| 日期 | 版本 | 变更内容 |
|------|------|----------|
| 2026-01-30 | 1.0.0 | 初始化模块文档 |

---

## 模块职责

`skills-cloud-mcp` 是 Skills Cloud 框架的 **MCP (Model Context Protocol) 协议层**，提供分布式 Skill 的远程调用能力。

**核心职责：**
- 实现 `McpSkillClient` - 远程 Skill 的本地代理
- 实现 `McpSkillServer` - 将本地业务逻辑导出为远程 Skill
- 提供 `McpTransport` 抽象 - 支持 HTTP、WebSocket、STDIO 等传输方式
- 定义 MCP 协议消息格式 - Request、Response、Notification
- 提供 MCP 工具和资源模型 - McpTool、McpResource

---

## 入口与启动

### 模块入口

```
cloud.skills.mcp
├── client/
│   ├── McpSkillClient.java    # MCP Skill 客户端（代理）
│   └── McpClientProvider.java  # 客户端提供者
├── server/
│   ├── McpSkillServer.java     # MCP Skill 服务端基类
│   └── McpServerEndpoint.java  # 服务端端点注解
├── transport/
│   ├── McpTransport.java       # 传输层抽象接口
│   ├── HttpMcpTransport.java   # HTTP 传输实现
│   └── TransportFactory.java   # 传输工厂
├── protocol/
│   ├── McpMessage.java         # MCP 消息定义
│   └── McpMethod.java          # MCP 方法常量
└── model/
    ├── McpTool.java            # MCP 工具模型
    └── McpResource.java        # MCP 资源模型
```

### 依赖关系

```xml
<dependencies>
    <dependency>
        <groupId>cloud.skills</groupId>
        <artifactId>skills-cloud-api</artifactId>
    </dependency>
    <dependency>
        <groupId>cloud.skills</groupId>
        <artifactId>skills-cloud-annotations</artifactId>
    </dependency>
    <dependency>
        <groupId>com.fasterxml.jackson.core</groupId>
        <artifactId>jackson-databind</artifactId>
    </dependency>
    <!-- WebSocket 支持 -->
    <dependency>
        <groupId>org.java-websocket</groupId>
        <artifactId>Java-WebSocket</artifactId>
        <version>1.5.7</version>
    </dependency>
    <!-- HTTP 客户端 -->
    <dependency>
        <groupId>org.apache.httpcomponents.client5</groupId>
        <artifactId>httpclient5</artifactId>
        <version>5.4.1</version>
    </dependency>
</dependencies>
```

---

## 对外接口

### McpSkillClient

**文件路径：** `src/main/java/cloud/skills/mcp/client/McpSkillClient.java`

**功能：** 作为本地代理，将 Skill 接口调用转换为远程 MCP 协议调用。

**核心方法：**

| 方法 | 说明 |
|------|------|
| `connect()` | 连接到远程服务并初始化握手 |
| `disconnect()` | 断开连接 |
| `isSupported(Prompt)` | 远程调用 Skill.isSupported() |
| `getInstruction(Prompt)` | 远程调用 Skill.getInstruction() |
| `getToolsName(Prompt)` | 远程调用 Skill.getToolsName() |
| `onAttach(Prompt)` | 远程调用 Skill.onAttach() |
| `onDetach(Prompt)` | 远程调用 Skill.onDetach() |
| `callTool(String, Map)` | 远程调用指定的 Tool |
| `listTools()` | 获取可用的工具列表 |

**使用示例：**
```java
McpSkillClient skillClient = McpSkillClient.builder()
    .id("order-management")
    .description("远程订单管理服务")
    .transport(McpTransport.http("http://localhost:8080/skill/order"))
    .build();

// 连接
skillClient.connect();

// 使用
Prompt prompt = Prompt.of("查询订单 A001")
    .attrPut("tenant_id", "10001");

if (skillClient.isSupported(prompt)) {
    skillClient.onAttach(prompt);
    Object result = skillClient.callTool("queryOrder", Map.of("orderId", "A001"));
    System.out.println(result);
    skillClient.onDetach(prompt);
}

// 断开
skillClient.disconnect();
```

---

### McpSkillServer

**文件路径：** `src/main/java/cloud/skills/mcp/server/McpSkillServer.java`

**功能：** 抽象基类，将本地业务逻辑导出为远程 Skill。

**核心方法：**

| 方法 | 说明 |
|------|------|
| `description()` | 获取 Skill 描述（抽象方法） |
| `start(McpTransport)` | 启动 MCP 服务 |
| `isSupported(Prompt)` | 智能准入判断（可重写） |
| `getToolsName(Prompt)` | 返回可用工具列表 |

**使用示例：**
```java
@McpServerEndpoint("/skill/order")
public class OrderSkillServer extends McpSkillServer {

    @Override
    public String description() {
        return "提供订单查询与取消的专业技能";
    }

    @Override
    public boolean isSupported(Prompt prompt) {
        return prompt.getUserContent().contains("订单")
            && prompt.attr("tenant_id") != null;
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

// 启动服务
OrderSkillServer server = new OrderSkillServer();
server.start(McpTransport.http(8080));
```

---

### McpTransport

**文件路径：** `src/main/java/cloud/skills/mcp/transport/McpTransport.java`

**功能：** 传输层抽象接口，支持多种传输协议。

**实现类：**

| 实现类 | 传输协议 | 状态 |
|--------|----------|------|
| `HttpMcpTransport` | HTTP | 已实现 |
| `WebSocketMcpTransport` | WebSocket | 待实现 |
| `StdioMcpTransport` | STDIO | 待实现 |

**使用示例：**
```java
// HTTP 传输
McpTransport httpTransport = McpTransport.http("http://localhost:8080/skill/order");

// WebSocket 传输（待实现）
McpTransport wsTransport = McpTransport.websocket("ws://localhost:8080/skill/order");

// STDIO 传输（待实现）
McpTransport stdioTransport = McpTransport.stdio();
```

---

### MCP 协议定义

**文件路径：** `src/main/java/cloud/skills/mcp/protocol/McpMethod.java`

**支持的方法：**

| 方法 | 类型 | 说明 |
|------|------|------|
| `INITIALIZE` | Request | 初始化握手 |
| `INITIALIZED` | Notification | 初始化完成通知 |
| `TOOLS_LIST` | Request | 列出所有工具 |
| `TOOLS_CALL` | Request | 调用工具 |
| `SKILL_METADATA` | Request | 获取 Skill 元数据 |
| `SKILL_IS_SUPPORTED` | Request | 检查 Skill 是否支持 |
| `SKILL_GET_INSTRUCTION` | Request | 获取 Skill 指令 |
| `SKILL_GET_TOOLS` | Request | 获取可用工具列表 |
| `SKILL_ON_ATTACH` | Notification | Skill 激活通知 |
| `SKILL_ON_DETACH` | Notification | Skill 停用通知 |

---

## 关键依赖与配置

### Maven 依赖

```xml
<dependency>
    <groupId>cloud.skills</groupId>
    <artifactId>skills-cloud-mcp</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

### 配置项

本模块使用编程式配置，通过 Builder 模式配置客户端和服务端。

---

## 数据模型

### MCP 通信流程

```
客户端                                    服务端
   │                                        │
   │ ──── INITIALIZE ──────────────────────>│
   │<───── 初始化响应 ──────────────────────│
   │ ──── INITIALIZED ─────────────────────>│
   │                                        │
   │ ──── SKILL_IS_SUPPORTED ──────────────>│
   │<───── true/false ──────────────────────│
   │                                        │
   │ ──── SKILL_ON_ATTACH ─────────────────>│
   │                                        │
   │ ──── SKILL_GET_INSTRUCTION ──────────>│
   │<───── 指令内容 ────────────────────────│
   │                                        │
   │ ──── TOOLS_CALL ─────────────────────>│
   │<───── 执行结果 ────────────────────────│
   │                                        │
   │ ──── SKILL_ON_DETACH ─────────────────>│
```

### McpMessage 结构

```java
// 请求消息
record Request(
    String id,          // 请求 ID
    String method,      // 方法名
    Map<String, Object> params  // 参数
)

// 响应消息
record Response(
    String id,          // 请求 ID
    Object result,      // 结果
    Error error         // 错误（可选）
)

// 通知消息
record Notification(
    String method,      // 方法名
    Map<String, Object> params  // 参数
)

// 错误信息
record Error(
    int code,           // 错误码
    String message,     // 错误信息
    Object data         // 附加数据（可选）
)
```

---

## 测试与质量

### 测试覆盖

| 测试类 | 测试内容 | 状态 |
|--------|----------|------|
| - | MCP 协议层测试 | 待补充 |

**说明：** MCP 模块的测试需要模拟远程服务，建议使用集成测试。

---

## 常见问题 (FAQ)

**Q: McpSkillClient 是线程安全的吗？**

A: 是的。客户端内部使用线程安全的连接管理，但建议不要在多个线程间共享同一个实例。

**Q: 如何处理远程调用超时？**

A: 在 `McpTransport` 实现中配置超时参数。HTTP 传输默认超时为 30 秒。

**Q: 支持 WebSocket 传输吗？**

A: 框架已预留 WebSocket 支持，目前实现待完成。可以继承 `McpTransport` 实现自定义传输。

**Q: McpSkillServer 如何集成到 Web 框架？**

A: 使用 `@McpServerEndpoint` 注解标记端点路径，框架会自动注册。对于 Solon 框架，可以集成到 Web 路由中。

---

## 相关文件清单

### 源代码

| 文件 | 说明 |
|------|------|
| `src/main/java/cloud/skills/mcp/client/McpSkillClient.java` | MCP 客户端 |
| `src/main/java/cloud/skills/mcp/server/McpSkillServer.java` | MCP 服务端 |
| `src/main/java/cloud/skills/mcp/server/McpServerEndpoint.java` | 服务端注解 |
| `src/main/java/cloud/skills/mcp/transport/McpTransport.java` | 传输层抽象 |
| `src/main/java/cloud/skills/mcp/transport/HttpMcpTransport.java` | HTTP 传输 |
| `src/main/java/cloud/skills/mcp/transport/TransportFactory.java` | 传输工厂 |
| `src/main/java/cloud/skills/mcp/protocol/McpMessage.java` | 消息定义 |
| `src/main/java/cloud/skills/mcp/protocol/McpMethod.java` | 方法常量 |
| `src/main/java/cloud/skills/mcp/model/McpTool.java` | 工具模型 |
| `src/main/java/cloud/skills/mcp/model/McpResource.java` | 资源模型 |

---

## 扩展阅读

- **依赖模块**:
  - [skills-cloud-api](../skills-cloud-api/CLAUDE.md) - API 接口定义
  - [skills-cloud-annotations](../skills-cloud-annotations/CLAUDE.md) - 注解定义
- **使用示例**: [skills-cloud-samples](../skills-cloud-samples/CLAUDE.md)
- **MCP 协议规范**: [Model Context Protocol](https://modelcontextprotocol.io/)
