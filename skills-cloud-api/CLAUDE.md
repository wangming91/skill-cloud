[根目录](../CLAUDE.md) > **skills-cloud-api**

---

# skills-cloud-api 模块文档

> 最后更新：2026-01-30

---

## 变更记录 (Changelog)

| 日期 | 版本 | 变更内容 |
|------|------|----------|
| 2026-01-30 | 1.0.0 | 初始化模块文档 |

---

## 模块职责

`skills-cloud-api` 是 Skills Cloud 框架的**核心 API 模块**，定义了整个框架的基础抽象接口。它不包含任何具体实现，仅提供接口定义，确保框架的稳定性和可扩展性。

**核心职责：**
- 定义 Skill 接口 - AI 技能的基础抽象
- 定义 Tool 接口 - 可被 AI 调用的执行单元
- 定义 Prompt 类 - 封装 AI 对话上下文
- 定义 SkillExecutor 接口 - 协调 Skill 的生命周期和执行
- 定义异常类 - 框架统一异常处理

---

## 入口与启动

### 模块入口

```
cloud.skills.api
├── Skill.java           # Skill 接口
├── Tool.java            # Tool 接口
├── Prompt.java          # Prompt 类
├── SkillExecutor.java   # 执行器接口
├── ToolException.java   # 工具异常
└── SkillExecutionException.java  # 执行异常
```

### 依赖关系

```xml
<dependencies>
    <dependency>
        <groupId>org.slf4j</groupId>
        <artifactId>slf4j-api</artifactId>
    </dependency>
    <dependency>
        <groupId>org.junit.jupiter</groupId>
        <artifactId>junit-jupiter</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

**说明：** 本模块无外部框架依赖，仅依赖 SLF4J 日志接口。

---

## 对外接口

### Skill 接口

**文件路径：** `src/main/java/cloud/skills/api/Skill.java`

**核心方法：**

| 方法 | 说明 | 返回值 |
|------|------|--------|
| `getId()` | 获取 Skill 唯一标识符 | String |
| `getDescription()` | 获取 Skill 描述信息 | String |
| `getVersion()` | 获取 Skill 版本 | String |
| `isSupported(Prompt)` | 智能准入判断 | boolean |
| `getInstruction(Prompt)` | 获取动态指令 | String |
| `getToolsName(Prompt)` | 能力发现 | List<String> |
| `onAttach(Prompt)` | 生命周期钩子 - 激活时调用 | void |
| `onDetach(Prompt)` | 生命周期钩子 - 停用时调用 | void |

**使用示例：**
```java
public interface Skill {
    // 智能准入 - 判断是否应该激活此 Skill
    boolean isSupported(Prompt prompt);

    // 动态指令 - 为 LLM 注入行为准则
    String getInstruction(Prompt prompt);

    // 能力发现 - 返回当前可用的工具列表
    List<String> getToolsName(Prompt prompt);

    // 生命周期钩子
    void onAttach(Prompt prompt);
    void onDetach(Prompt prompt);
}
```

---

### Tool 接口

**文件路径：** `src/main/java/cloud/skills/api/Tool.java`

**核心方法：**

| 方法 | 说明 | 返回值 |
|------|------|--------|
| `getName()` | 获取工具唯一标识符 | String |
| `getDescription()` | 获取工具描述信息 | String |
| `getInputSchema()` | 获取输入参数的 JSON Schema | String |
| `execute(ToolContext)` | 执行工具调用 | Object |
| `isVisible(ToolContext)` | 判断工具是否应该对 LLM 可见 | boolean |

**ToolContext 接口：**
```java
interface ToolContext {
    Prompt getPrompt();
    Map<String, Object> getArguments();
    <T> T getArgument(String name, Class<T> type);
    <T> T getArgumentOrDefault(String name, T defaultValue);
    boolean hasArgument(String name);
}
```

---

### Prompt 类

**文件路径：** `src/main/java/cloud/skills/api/Prompt.java`

**核心属性：**

| 属性 | 类型 | 说明 |
|------|------|------|
| `userContent` | String | 用户消息内容 |
| `messages` | List<Message> | 历史消息列表 |
| `attributes` | Map<String, Object> | 扩展属性（租户、角色等） |
| `timestamp` | Instant | Prompt 创建时间 |

**使用示例：**
```java
// 快速创建
Prompt prompt = Prompt.of("帮我查询订单 A001");

// 使用构建器
Prompt prompt = Prompt.builder()
    .userContent("帮我查询订单 A001")
    .attrPut("tenant_id", "10001")
    .attrPut("user_role", "admin")
    .addMessage(Message.Role.SYSTEM, "你是一个订单助手")
    .build();
```

**Message 内部类：**
```java
public static class Message {
    public enum Role { SYSTEM, USER, ASSISTANT, TOOL }
    private final Role role;
    private final String content;
}
```

---

### SkillExecutor 接口

**文件路径：** `src/main/java/cloud/skills/api/SkillExecutor.java`

**核心方法：**

| 方法 | 说明 |
|------|------|
| `registerSkill(Skill)` | 注册 Skill |
| `unregisterSkill(String)` | 注销 Skill |
| `getSkill(String)` | 获取指定 Skill |
| `execute(Prompt)` | 执行 Prompt，匹配并激活合适的 Skill |
| `executeTool(String, String, ToolContext)` | 直接执行指定的 Tool |

**ExecutionResult 记录类：**
```java
record ExecutionResult(
    String content,           // 生成的响应内容
    String activatedSkillId,  // 被激活的 Skill ID
    List<ToolCall> toolCalls  // 执行的工具调用列表
)
```

---

## 关键依赖与配置

### Maven 依赖

```xml
<dependency>
    <groupId>cloud.skills</groupId>
    <artifactId>skills-cloud-api</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

### 配置项

本模块无配置项，仅提供接口定义。

---

## 数据模型

### 核心数据流

```
Prompt (用户输入)
    ↓
SkillExecutor.execute()
    ↓
Skill.isSupported() → 智能匹配
    ↓
Skill.onAttach() → 激活钩子
    ↓
Skill.getInstruction() → 获取指令
    ↓
Tool.execute() → 执行工具
    ↓
Skill.onDetach() → 停用钩子
    ↓
ExecutionResult (执行结果)
```

---

## 测试与质量

### 测试覆盖

| 测试类 | 测试内容 |
|--------|----------|
| `PromptTest` | Prompt 构建器、属性访问、消息管理 |

### 运行测试

```bash
cd skills-cloud-api
mvn test
```

---

## 常见问题 (FAQ)

**Q: 为什么本模块没有实现类？**

A: `skills-cloud-api` 是纯接口模块，遵循"接口隔离"原则。实现类在 `skills-cloud-core` 模块中。

**Q: Prompt 是不可变的吗？**

A: 是的。使用 `Prompt.of()` 创建的实例是线程安全的。如需修改，使用 `toBuilder()` 创建新的实例。

**Q: Tool 执行失败如何处理？**

A: 抛出 `ToolException`，包含错误码和错误信息。框架会捕获并转换为适当的响应。

---

## 相关文件清单

### 源代码

| 文件 | 说明 |
|------|------|
| `src/main/java/cloud/skills/api/Skill.java` | Skill 接口 |
| `src/main/java/cloud/skills/api/Tool.java` | Tool 接口 |
| `src/main/java/cloud/skills/api/Prompt.java` | Prompt 类 |
| `src/main/java/cloud/skills/api/SkillExecutor.java` | 执行器接口 |
| `src/main/java/cloud/skills/api/ToolException.java` | 工具异常 |
| `src/main/java/cloud/skills/api/SkillExecutionException.java` | 执行异常 |

### 测试代码

| 文件 | 说明 |
|------|------|
| `src/test/java/cloud/skills/api/PromptTest.java` | Prompt 测试 |

---

## 扩展阅读

- **依赖模块**:
  - [skills-cloud-annotations](../skills-cloud-annotations/CLAUDE.md) - 注解支持
  - [skills-cloud-core](../skills-cloud-core/CLAUDE.md) - 核心实现
- **使用示例**: [skills-cloud-samples](../skills-cloud-samples/CLAUDE.md)
