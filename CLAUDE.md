# Skills Cloud Framework - AI 上下文文档

> 最后更新：2026-01-30
> 文档版本：1.0.0

---

## 变更记录 (Changelog)

| 日期 | 版本 | 变更内容 |
|------|------|----------|
| 2026-01-30 | 1.0.0 | 初始化 AI 上下文文档，完成全仓清点与模块分析 |

---

## 项目愿景

Skills Cloud 是一个**分布式 AI Skills 框架**，基于 MCP (Model Context Protocol) 协议构建智能体微服务网络。它将 AI 应用开发从"单体智能"推向"微服务智能体网络"，让复杂的 AI 能力可以独立部署、复用和组合。

### 核心价值主张

- **智能准入** - 基于意图和上下文的自动 Skill 匹配
- **统一编程模型** - 本地和远程 Skill 使用相同接口
- **注解驱动** - 简洁的声明式开发体验
- **多租户隔离** - 内置租户级别的数据隔离和权限控制
- **可观测性** - 集成 Micrometer 和 OpenTelemetry

---

## 模块结构图

```mermaid
graph TD
    A["(根) skills-cloud"]
    A --> B["skills-cloud-api"]
    A --> C["skills-cloud-annotations"]
    A --> D["skills-cloud-core"]
    A --> E["skills-cloud-mcp"]
    A --> F["skills-cloud-enterprise"]
    A --> G["skills-cloud-samples"]

    click B "./skills-cloud-api/CLAUDE.md" "查看 API 模块文档"
    click C "./skills-cloud-annotations/CLAUDE.md" "查看注解模块文档"
    click D "./skills-cloud-core/CLAUDE.md" "查看核心模块文档"
    click E "./skills-cloud-mcp/CLAUDE.md" "查看 MCP 模块文档"
    click F "./skills-cloud-enterprise/CLAUDE.md" "查看企业模块文档"
    click G "./skills-cloud-samples/CLAUDE.md" "查看示例模块文档"

    style A fill:#e1f5ff
    style B fill:#fff4e1
    style C fill:#fff4e1
    style D fill:#ffe1f5
    style E fill:#e1ffe1
    style F fill:#f5e1ff
    style G fill:#f0f0f0
```

---

## 架构总览

### 技术栈

| 类别 | 技术 | 版本 |
|------|------|------|
| 语言 | Java | 17+ |
| 构建工具 | Maven | - |
| 父框架 | Solon | 3.0.5 |
| 序列化 | Jackson | 2.17.2 |
| 日志 | SLF4J | 2.0.16 |
| 监控 | Micrometer | 1.13.6 |
| 追踪 | OpenTelemetry | 1.42.1 |
| HTTP 客户端 | Apache HttpClient 5 | 5.4.1 |
| WebSocket | Java-WebSocket | 1.5.7 |

### 分层架构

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

---

## 模块索引

| 模块路径 | 职责描述 | 语言 | 入口 | 测试覆盖 |
|----------|----------|------|------|----------|
| `skills-cloud-api` | 核心 API 接口定义 - Skill、Prompt、Tool、SkillExecutor | Java | `cloud.skills.api` | 有 (PromptTest) |
| `skills-cloud-annotations` | 注解支持 - @Skill、@SkillTool、@RequireRole 等 | Java | `cloud.skills.annotation` | 无 |
| `skills-cloud-core` | 核心实现 - LocalSkillExecutor、SkillRegistry、AnnotatedSkill | Java | `cloud.skills.core` | 有 (LocalSkillExecutorTest, AnnotatedSkillTest) |
| `skills-cloud-mcp` | MCP 协议层 - McpSkillClient、McpSkillServer、Transport | Java | `cloud.skills.mcp` | 无 |
| `skills-cloud-enterprise` | 企业级特性 - 多租户、安全、可观测性 | Java | `cloud.skills.enterprise` | 无 |
| `skills-cloud-samples` | 示例应用 - 订单管理 Skill 演示 | Java | `cloud.skills.samples` | 无 |

---

## 核心概念

### Skill (技能)

Skill 是一个独立的、具备业务语义的能力单元，包含：

| 方法 | 作用 |
|------|------|
| `isSupported()` | 智能准入 - 判断是否应该激活此 Skill |
| `getInstruction()` | 动态指令 - 为 LLM 注入行为准则 |
| `getToolsName()` | 能力发现 - 返回当前可用的工具列表 |
| `onAttach()` | 生命周期钩子 - Skill 激活时调用 |
| `onDetach()` | 生命周期钩子 - Skill 停用时调用 |

### Tool (工具)

Tool 是 Skill 暴露给 LLM 的具体执行能力：

```java
@SkillTool(description = "根据订单号查询订单详情")
public OrderDTO queryOrder(String orderId) {
    // 业务逻辑
}
```

### Prompt (提示词上下文)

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

## 运行与开发

### 构建项目

```bash
# 编译整个项目
mvn clean install

# 编译单个模块
cd skills-cloud-core
mvn clean install
```

### 运行示例

```bash
# 运行本地 Skill 示例
java -cp skills-cloud-samples/target/*:skills-cloud-core/target/*:... \
  cloud.skills.samples.demo.LocalSkillDemo

# 运行远程 MCP Skill 示例
java -cp skills-cloud-samples/target/*:skills-cloud-mcp/target/*:... \
  cloud.skills.samples.demo.RemoteSkillDemo
```

### IDE 配置

- **JDK**: 17+
- **构建工具**: Maven (推荐使用 IDE 内置 Maven)
- **代码风格**: 遵循 Java 标准代码规范

---

## 测试策略

### 测试覆盖情况

| 模块 | 测试类 | 覆盖范围 |
|------|--------|----------|
| skills-cloud-api | `PromptTest` | Prompt 构建器、属性访问 |
| skills-cloud-core | `LocalSkillExecutorTest` | Skill 注册、执行流程 |
| skills-cloud-core | `AnnotatedSkillTest` | 注解扫描、工具包装 |

### 运行测试

```bash
# 运行所有测试
mvn test

# 运行单个模块测试
cd skills-cloud-core
mvn test
```

### 待完善测试

- `skills-cloud-mcp`: MCP 协议层测试缺失
- `skills-cloud-enterprise`: 企业特性测试缺失
- `skills-cloud-annotations`: 注解处理器测试缺失

---

## 编码规范

### 命名约定

- **Skill ID**: 使用 `{domain}-{entity}` 格式，如 `order-management`
- **Tool 名称**: 使用 `{verb}{Entity}` 格式，如 `queryOrder`、`cancelOrder`
- **包名**: 按功能分包，如 `cloud.skills.api`、`cloud.skills.core`

### 注解使用

```java
@Skill(
    id = "order-management",
    description = "提供订单查询、创建和取消功能"
)
public class OrderSkill {

    @SkillTool(description = "根据订单号查询订单详情")
    @RequireRole("ADMIN")  // 权限控制
    public OrderDTO queryOrder(String orderId) {
        // ...
    }
}
```

### 设计原则

- **KISS** - 保持简单，避免过度设计
- **DRY** - 消除重复，最大化代码复用
- **SOLID** - 清晰的职责分离和接口设计
- **YAGNI** - 只实现当前需要的功能

---

## AI 使用指引

### 为 AI 推荐的使用场景

1. **理解模块职责**: 先查看根级 `CLAUDE.md` 获取全局视图
2. **定位具体代码**: 通过模块索引跳转到对应模块的 `CLAUDE.md`
3. **学习核心概念**: 参考"核心概念"章节理解 Skill、Tool、Prompt
4. **查看示例代码**: 参考 `skills-cloud-samples` 模块

### 常见任务

| 任务 | 推荐操作 |
|------|----------|
| 添加新 Skill | 参考 `OrderSkill` 示例 |
| 创建远程 Skill | 继承 `McpSkillServer` |
| 权限控制 | 使用 `@RequireRole` 注解 |
| 多租户隔离 | 使用 `@TenantIsolated` 注解 |

### 关键文件路径

| 功能 | 文件路径 |
|------|----------|
| Skill 接口 | `skills-cloud-api/src/main/java/cloud/skills/api/Skill.java` |
| Tool 接口 | `skills-cloud-api/src/main/java/cloud/skills/api/Tool.java` |
| 本地执行器 | `skills-cloud-core/src/main/java/cloud/skills/core/LocalSkillExecutor.java` |
| MCP 客户端 | `skills-cloud-mcp/src/main/java/cloud/skills/mcp/client/McpSkillClient.java` |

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

## 相关链接

- [Model Context Protocol (MCP)](https://modelcontextprotocol.io/)
- [Solon Framework](https://solon.noear.org/)
