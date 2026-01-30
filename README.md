# Skills Cloud Framework

<div align="center">

**分布式 AI Skills 框架 - 基于 MCP 协议的智能体微服务网络**

[![Java](https://img.shields.io/badge/Java-17+-orange.svg)](https://openjdk.org/)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)

[快速开始](#快速开始) • [核心概念](#核心概念) • [架构设计](#架构设计) • [API 文档](#api-文档)

</div>

---

## 概述

Skills Cloud 是一个用于构建**分布式 AI Skills** 的框架。它将 AI 应用开发从"单体智能"推向"微服务智能体网络"，让复杂的 AI 能力可以独立部署、复用和组合。

### 核心特性

- **🧩 智能准入** - 基于意图和上下文的自动 Skill 匹配
- **📡 分布式架构** - 通过 MCP 协议实现跨服务的 Skill 调用
- **🔐 多租户隔离** - 内置租户级别的数据隔离和权限控制
- **📊 可观测性** - 集成 Micrometer 和 OpenTelemetry
- **🎯 注解驱动** - 简洁的声明式开发体验
- **🔄 统一编程模型** - 本地和远程 Skill 使用相同接口

---

## 快速开始

### 添加依赖

```xml
<dependency>
    <groupId>cloud.skills</groupId>
    <artifactId>skills-cloud-core</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

### 定义第一个 Skill

```java
@Skill(
    id = "order-management",
    description = "提供订单查询、创建和取消功能"
)
public class OrderSkill {

    @SkillTool(description = "根据订单号查询订单详情")
    public String queryOrder(String orderId) {
        return "订单 " + orderId + " 状态：已发货";
    }

    @SkillTool(description = "取消指定订单")
    @RequireRole("ADMIN")
    public String cancelOrder(String orderId) {
        return "订单 " + orderId + " 已取消";
    }
}
```

### 使用 Skill

```java
// 创建执行器并注册 Skill
SkillExecutor executor = new LocalSkillExecutor();
executor.registerSkill(new AnnotatedSkill(new OrderSkill()));

// 构建带上下文的 Prompt
Prompt prompt = Prompt.of("查询订单 A001")
    .attrPut("tenant_id", "10001")
    .attrPut("user_role", "ADMIN");

// 执行
ExecutionResult result = executor.execute(prompt);
System.out.println(result.content());
```

---

## 核心概念

### Skill（技能）

Skill 是一个独立的、具备业务语义的能力单元，包含：

| 方法 | 作用 |
|------|------|
| `isSupported()` | 智能准入 - 判断是否应该激活此 Skill |
| `getInstruction()` | 动态指令 - 为 LLM 注入行为准则 |
| `getToolsName()` | 能力发现 - 返回当前可用的工具列表 |
| `onAttach()` | 生命周期钩子 - Skill 激活时调用 |
| `onDetach()` | 生命周期钩子 - Skill 停用时调用 |

### Tool（工具）

Tool 是 Skill 暴露给 LLM 的具体执行能力：

```java
@SkillTool(description = "根据订单号查询订单详情")
public OrderDTO queryOrder(String orderId) {
    // 业务逻辑
}
```

### Prompt（提示词上下文）

Prompt 封装了 AI 对话的完整上下文：

```java
Prompt prompt = Prompt.builder()
    .userContent("帮我查询订单 A001")
    .attrPut("tenant_id", "10001")      // 租户上下文
    .attrPut("user_role", "admin")       // 用户角色
    .attrPut("user_id", "user-123")      // 用户ID
    .build();
```

---

## 架构设计

```
┌─────────────────────────────────────────────────────────────────┐
│                        应用层 (Application)                      │
│  ┌─────────────────────────────────────────────────────────┐    │
│  │              你的业务代码 (使用 @Skill 注解)              │    │
│  └─────────────────────────────────────────────────────────┘    │
└─────────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────────┐
│                      Skills Framework Core                       │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────────────┐  │
│  │   Skill      │  │   Context    │  │     Annotation       │  │
│  │  Abstraction │  │   Manager    │  │     Processor        │  │
│  └──────────────┘  └──────────────┘  └──────────────────────┘  │
├─────────────────────────────────────────────────────────────────┤
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────────────┐  │
│  │   Local      │  │    Remote    │  │    Discovery         │  │
│  │  Skill       │  │  MCP Client  │  │    Registry          │  │
│  └──────────────┘  └──────────────┘  └──────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────────┐
│                       MCP Protocol Layer                         │
│  ┌─────────────────────────────────────────────────────────┐    │
│  │          MCP Server / Client Transport                   │    │
│  └─────────────────────────────────────────────────────────┘    │
└─────────────────────────────────────────────────────────────────┘
```

### 模块说明

| 模块 | 说明 |
|------|------|
| `skills-cloud-api` | 核心 API 接口定义 |
| `skills-cloud-annotations` | 注解支持 |
| `skills-cloud-core` | 核心实现 |
| `skills-cloud-mcp` | MCP 协议层 |
| `skills-cloud-enterprise` | 企业级特性 |
| `skills-cloud-samples` | 示例应用 |

---

## 分布式 Skill

### 服务端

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
}
```

### 客户端

```java
// 创建 MCP Skill 客户端
McpSkillClient skillClient = McpSkillClient.builder()
    .id("order-management")
    .description("远程订单管理服务")
    .transport(McpTransport.http("http://remote-service/skill/order"))
    .build();

// 连接并使用
skillClient.connect();

Prompt prompt = Prompt.of("查询订单 A001")
    .attrPut("tenant_id", "10001");

if (skillClient.isSupported(prompt)) {
    skillClient.onAttach(prompt);
    Object result = skillClient.callTool("queryOrder", Map.of("orderId", "A001"));
    System.out.println(result);
}
```

---

## 企业级特性

### 多租户隔离

```java
@Skill(id = "order-management", description = "订单管理")
@TenantIsolated  // 启用租户隔离
public class OrderSkill {

    @SkillTool(description = "查询订单")
    public OrderDTO queryOrder(
        @PathVariable("orderId") String orderId,
        @Context TenantContext tenant  // 自动注入租户上下文
    ) {
        // 自动按租户隔离数据
        return repository.findByTenantAndId(tenant.getTenantId(), orderId);
    }
}
```

### 权限控制

```java
@SkillTool(description = "取消指定订单")
@RequireRole("ADMIN")  // 仅管理员可调用
public String cancelOrder(String orderId) {
    // ...
}
```

### 分布式追踪

```java
@Skill(id = "order-management", description = "订单管理")
@Traced  // 启用追踪
public class OrderSkill {

    @SkillTool(description = "查询订单")
    @Traced("order.query")  // 自定义 Span 名称
    public OrderDTO queryOrder(String orderId) {
        // 自动创建 Span，记录执行时间
    }
}
```

---

## 设计原则

本框架严格遵循以下软件工程原则：

- **KISS** - 保持简单，避免过度设计
- **DRY** - 消除重复，最大化代码复用
- **SOLID** - 清晰的职责分离和接口设计
- **YAGNI** - 只实现当前需要的功能

---

## 项目状态

当前版本：`1.0.0-SNAPSHOT`

项目处于 **MVP 阶段**，核心功能已实现，正在完善文档和测试。

### 待完成

- [ ] 完整的单元测试覆盖
- [ ] MCP 协议的完整实现（目前是简化版）
- [ ] WebSocket 和 STDIO 传输支持
- [ ] 更多企业级特性（限流、熔断等）
- [ ] 生产环境验证

---

## 许可证

Apache License 2.0

---

## 作者

Skills Cloud Framework Team

---

## 致谢

本项目的设计理念受到以下启发：

- [Model Context Protocol (MCP)](https://modelcontextprotocol.io/)
- [Solon Framework](https://solon.noear.org/)
- Claude Code 的 Skill 实践
