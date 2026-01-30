[根目录](../CLAUDE.md) > **skills-cloud-core**

---

# skills-cloud-core 模块文档

> 最后更新：2026-01-30

---

## 变更记录 (Changelog)

| 日期 | 版本 | 变更内容 |
|------|------|----------|
| 2026-01-30 | 1.0.0 | 初始化模块文档 |

---

## 模块职责

`skills-cloud-core` 是 Skills Cloud 框架的**核心实现模块**，提供了 Skill 的本地执行能力和注解处理能力。

**核心职责：**
- 实现 `SkillExecutor` 接口 - 本地 Skill 执行器
- 实现 `SkillRegistry` - Skill 注册表管理
- 实现 `AnnotatedSkill` - 注解式 Skill 包装器
- 提供生命周期管理 - onAttach/onDetach 钩子
- 提供 Tool 调用路由 - 将 Tool 调用路由到目标方法

---

## 入口与启动

### 模块入口

```
cloud.skills.core
├── LocalSkillExecutor.java    # 本地 Skill 执行器
├── SkillRegistry.java         # Skill 注册表
└── skill/
    └── AnnotatedSkill.java    # 注解式 Skill 包装器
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
    <dependency>
        <groupId>org.slf4j</groupId>
        <artifactId>slf4j-api</artifactId>
    </dependency>
</dependencies>
```

---

## 对外接口

### LocalSkillExecutor

**文件路径：** `src/main/java/cloud/skills/core/LocalSkillExecutor.java`

**核心方法：**

| 方法 | 说明 |
|------|------|
| `registerSkill(Skill)` | 注册 Skill 到执行器 |
| `unregisterSkill(String)` | 注销 Skill |
| `getSkill(String)` | 获取指定 Skill |
| `execute(Prompt)` | 执行 Prompt，自动匹配并激活合适的 Skill |
| `executeTool(String, String, ToolContext)` | 直接执行指定的 Tool |

**使用示例：**
```java
// 创建执行器
SkillExecutor executor = new LocalSkillExecutor();

// 注册 Skill
Skill orderSkill = new AnnotatedSkill(new OrderSkill());
executor.registerSkill(orderSkill);

// 执行 Prompt
Prompt prompt = Prompt.of("帮我查询订单 A001")
    .toBuilder()
    .attrPut("tenant_id", "10001")
    .build();

ExecutionResult result = executor.execute(prompt);
System.out.println(result.content());
```

---

### SkillRegistry

**文件路径：** `src/main/java/cloud/skills/core/SkillRegistry.java`

**核心方法：**

| 方法 | 说明 |
|------|------|
| `register(Skill)` | 注册 Skill |
| `unregister(String)` | 注销 Skill |
| `get(String)` | 获取指定 Skill |
| `getAll()` | 获取所有 Skill |
| `findByPattern(String)` | 按 ID 模式查找 Skill |
| `contains(String)` | 检查 Skill 是否已注册 |
| `size()` | 获取已注册 Skill 的数量 |
| `clear()` | 清空所有 Skill |

**使用示例：**
```java
SkillRegistry registry = new SkillRegistry();
registry.register(skill);

Optional<Skill> skill = registry.get("order-management");
List<Skill> orderSkills = registry.findByPattern("order-.*");
```

---

### AnnotatedSkill

**文件路径：** `src/main/java/cloud/skills/core/skill/AnnotatedSkill.java`

**功能：** 将使用 `@Skill` 注解的普通类包装成 `Skill` 接口实现。

**核心方法：**

| 方法 | 说明 |
|------|------|
| `getId()` | 返回注解中的 id |
| `getDescription()` | 返回注解中的 description |
| `getVersion()` | 返回注解中的 version |
| `getPriority()` | 返回注解中的 priority |
| `isSupported(Prompt)` | 调用目标类的 isSupported 方法，或使用默认实现 |
| `getInstruction(Prompt)` | 调用目标类的 getInstruction 方法 |
| `getToolsName(Prompt)` | 调用目标类的 getToolsName 方法，或返回所有可见工具 |
| `onAttach(Prompt)` | 调用目标类的 onAttach 方法 |
| `onDetach(Prompt)` | 调用目标类的 onDetach 方法 |
| `getTools()` | 获取所有 Tool 包装器 |

**ToolWrapper 内部类：**
- 包装带有 `@SkillTool` 注解的方法
- 处理 `@PathVariable`、`@Context` 等参数注解
- 检查 `@RequireRole`、`@TenantIsolated` 权限

**使用示例：**
```java
// 目标类
@Skill(id = "order-management", description = "订单管理")
public class OrderSkill {

    @SkillTool(description = "查询订单")
    public String queryOrder(String orderId) {
        return "订单 " + orderId + " 状态：已发货";
    }
}

// 包装并注册
AnnotatedSkill skill = new AnnotatedSkill(new OrderSkill());
executor.registerSkill(skill);
```

---

## 关键依赖与配置

### Maven 依赖

```xml
<dependency>
    <groupId>cloud.skills</groupId>
    <artifactId>skills-cloud-core</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

### 配置项

本模块无配置项，使用纯编程式 API。

---

## 数据模型

### Skill 执行流程

```
1. Prompt 输入
   ↓
2. LocalSkillExecutor.execute()
   ↓
3. findSupportedSkill() - 查找支持当前 Prompt 的 Skill
   ├─ 调用每个 Skill.isSupported()
   └─ 按优先级排序，选择最高优先级的 Skill
   ↓
4. executeWithSkill() - 使用选定 Skill 执行
   ├─ Skill.onAttach() - 生命周期钩子
   ├─ Skill.getInstruction() - 获取指令
   ├─ Skill.getToolsName() - 获取可用工具
   └─ Tool.execute() - 执行工具（如需）
   ↓
5. Skill.onDetach() - 生命周期钩子
   ↓
6. 返回 ExecutionResult
```

### AnnotatedSkill 扫描流程

```
1. 扫描 @Skill 注解
   ├─ 提取 id, description, version, priority
   └─ 验证注解存在性
   ↓
2. 扫描生命周期方法
   ├─ isSupported(Prompt) -> boolean
   ├─ getInstruction(Prompt) -> String
   ├─ getToolsName(Prompt) -> List<String>
   ├─ onAttach(Prompt) -> void
   └─ onDetach(Prompt) -> void
   ↓
3. 扫描 @SkillTool 方法
   ├─ 创建 ToolWrapper
   ├─ 处理 @PathVariable 参数绑定
   ├─ 处理 @Context 上下文注入
   └─ 处理 @RequireRole 权限检查
   ↓
4. 构建 AnnotatedSkill 实例
```

---

## 测试与质量

### 测试覆盖

| 测试类 | 测试内容 |
|--------|----------|
| `LocalSkillExecutorTest` | Skill 注册、Prompt 执行、Tool 调用 |
| `AnnotatedSkillTest` | 注解扫描、生命周期方法、Tool 包装 |

### 运行测试

```bash
cd skills-cloud-core
mvn test
```

### 测试示例

```java
@Test
void testExecutePrompt() {
    // 创建执行器
    LocalSkillExecutor executor = new LocalSkillExecutor();

    // 注册 Skill
    Skill orderSkill = new AnnotatedSkill(new OrderSkill());
    executor.registerSkill(orderSkill);

    // 创建 Prompt
    Prompt prompt = Prompt.of("帮我查询订单 A001")
        .toBuilder()
        .attrPut("tenant_id", "10001")
        .build();

    // 执行
    ExecutionResult result = executor.execute(prompt);

    // 验证
    assertNotNull(result);
    assertEquals("order-management", result.activatedSkillId());
}
```

---

## 常见问题 (FAQ)

**Q: LocalSkillExecutor 是线程安全的吗？**

A: 是的。`LocalSkillExecutor` 内部使用 `ConcurrentHashMap` 存储 Skill，支持多线程并发注册和执行。

**Q: 如何控制多个 Skill 的匹配优先级？**

A: 在 `@Skill` 注解中设置 `priority` 属性，数值越大优先级越高。

**Q: AnnotatedSkill 如何处理方法参数？**

A: 通过以下注解控制：
- `@PathVariable("name")` - 从 arguments 中获取参数
- `@Context` - 自动注入上下文对象

**Q: 如何调试 Skill 匹配过程？**

A: 设置日志级别为 DEBUG，可以看到 Skill 扫描和匹配的详细日志。

---

## 相关文件清单

### 源代码

| 文件 | 说明 |
|------|------|
| `src/main/java/cloud/skills/core/LocalSkillExecutor.java` | 本地 Skill 执行器 |
| `src/main/java/cloud/skills/core/SkillRegistry.java` | Skill 注册表 |
| `src/main/java/cloud/skills/core/skill/AnnotatedSkill.java` | 注解式 Skill 包装器 |

### 测试代码

| 文件 | 说明 |
|------|------|
| `src/test/java/cloud/skills/core/LocalSkillExecutorTest.java` | 执行器测试 |
| `src/test/java/cloud/skills/core/skill/AnnotatedSkillTest.java` | 注解包装器测试 |

---

## 扩展阅读

- **依赖模块**:
  - [skills-cloud-api](../skills-cloud-api/CLAUDE.md) - API 接口定义
  - [skills-cloud-annotations](../skills-cloud-annotations/CLAUDE.md) - 注解定义
- **使用示例**: [skills-cloud-samples](../skills-cloud-samples/CLAUDE.md)
- **MCP 支持**: [skills-cloud-mcp](../skills-cloud-mcp/CLAUDE.md)
