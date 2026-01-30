[根目录](../CLAUDE.md) > **skills-cloud-annotations**

---

# skills-cloud-annotations 模块文档

> 最后更新：2026-01-30

---

## 变更记录 (Changelog)

| 日期 | 版本 | 变更内容 |
|------|------|----------|
| 2026-01-30 | 1.0.0 | 初始化模块文档 |

---

## 模块职责

`skills-cloud-annotations` 提供 Skills Cloud 框架的**注解支持**，通过声明式注解简化 Skill 开发。开发者无需手动实现 `Skill` 接口，只需在普通类上添加注解即可。

**核心职责：**
- 定义 `@Skill` 注解 - 标记一个类为 Skill
- 定义 `@SkillTool` 注解 - 标记方法为 Tool
- 定义 `@RequireRole` 注解 - 声明式权限控制
- 定义 `@TenantIsolated` 注解 - 租户隔离
- 定义 `@Traced` 注解 - 分布式追踪
- 定义 `@PathVariable` 注解 - 参数绑定
- 定义 `@Context` 注解 - 上下文注入

---

## 入口与启动

### 模块入口

```
cloud.skills.annotation
├── Skill.java           # @Skill 注解
├── SkillTool.java       # @SkillTool 注解
├── RequireRole.java     # @RequireRole 注解
├── TenantIsolated.java  # @TenantIsolated 注解
├── Traced.java          # @Traced 注解
├── PathVariable.java    # @PathVariable 注解
└── Context.java         # @Context 注解
```

### 依赖关系

```xml
<dependencies>
    <dependency>
        <groupId>cloud.skills</groupId>
        <artifactId>skills-cloud-api</artifactId>
    </dependency>
</dependencies>
```

**说明：** 本模块依赖 `skills-cloud-api`，注解主要用于配合 `AnnotatedSkill` 包装器使用。

---

## 对外接口

### @Skill 注解

**文件路径：** `src/main/java/cloud/skills/annotation/Skill.java`

**注解属性：**

| 属性 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| `id` | String | 是 | - | Skill 唯一标识符，格式：`{domain}-{entity}` |
| `description` | String | 是 | - | Skill 描述信息，提供给 LLM |
| `version` | String | 否 | "1.0.0" | Skill 版本 |
| `autoRegister` | boolean | 否 | true | 是否自动注册 |
| `priority` | int | 否 | 0 | Skill 优先级（数值越大优先级越高） |

**使用示例：**
```java
@Skill(
    id = "order-management",
    description = "提供订单查询、创建和取消功能",
    version = "1.0.0",
    priority = 10
)
public class OrderSkill {
    // ...
}
```

---

### @SkillTool 注解

**文件路径：** `src/main/java/cloud/skills/annotation/SkillTool.java`

**注解属性：**

| 属性 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| `description` | String | 是 | - | 工具描述信息，提供给 LLM |
| `name` | String | 否 | "" (使用方法名) | 工具名称 |
| `hidden` | boolean | 否 | false | 是否隐藏（管理类工具） |

**使用示例：**
```java
@SkillTool(description = "根据订单号查询订单详情")
public String queryOrder(String orderId) {
    return "订单 " + orderId + " 状态：已发货";
}

@SkillTool(description = "取消指定的订单", name = "cancel")
@RequireRole("ADMIN")
public String cancelOrder(String orderId) {
    return "订单 " + orderId + " 已取消";
}
```

---

### @RequireRole 注解

**文件路径：** `src/main/java/cloud/skills/annotation/RequireRole.java`

**注解属性：**

| 属性 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| `value` | String[] | 是 | - | 允许的角色列表 |

**使用示例：**
```java
@SkillTool(description = "取消指定订单")
@RequireRole("ADMIN")  // 仅管理员可调用
public String cancelOrder(String orderId) {
    // ...
}

@SkillTool(description = "批量操作")
@RequireRole({"ADMIN", "OPERATOR"})  // 多个角色
public void batchOperation() {
    // ...
}
```

---

### @TenantIsolated 注解

**文件路径：** `src/main/java/cloud/skills/annotation/TenantIsolated.java`

**说明：** 标记 Tool 需要进行租户隔离，确保数据访问按租户隔离。

**使用示例：**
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

---

### @Traced 注解

**文件路径：** `src/main/java/cloud/skills/annotation/Traced.java`

**注解属性：**

| 属性 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| `value` | String | 否 | "" | 自定义 Span 名称 |

**使用示例：**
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

### @PathVariable 注解

**文件路径：** `src/main/java/cloud/skills/annotation/PathVariable.java`

**注解属性：**

| 属性 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| `value` | String | 否 | "" (使用参数名) | 参数名称 |

**使用示例：**
```java
@SkillTool(description = "查询订单")
public String queryOrder(@PathVariable("orderId") String orderId) {
    // 从 arguments 中获取 "orderId" 参数
}
```

---

### @Context 注解

**文件路径：** `src/main/java/cloud/skills/annotation/Context.java`

**说明：** 标记参数需要从上下文中自动注入。

**支持的上下文类型：**

| 类型 | 说明 |
|------|------|
| `Prompt` | 当前 Prompt 上下文 |
| `TenantContext` | 租户上下文 |
| `UserContext` | 用户上下文 |

**使用示例：**
```java
@SkillTool(description = "查询订单")
public OrderDTO queryOrder(
    @PathVariable("orderId") String orderId,
    @Context TenantContext tenant,  // 自动注入租户上下文
    @Context UserContext user       // 自动注入用户上下文
) {
    // ...
}
```

---

## 关键依赖与配置

### Maven 依赖

```xml
<dependency>
    <groupId>cloud.skills</groupId>
    <artifactId>skills-cloud-annotations</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

### 配合 AnnotatedSkill 使用

注解需要配合 `skills-cloud-core` 模块的 `AnnotatedSkill` 包装器使用：

```java
// 创建注解式 Skill
OrderSkill target = new OrderSkill();
AnnotatedSkill skill = new AnnotatedSkill(target);

// 注册到执行器
executor.registerSkill(skill);
```

---

## 数据模型

### 注解处理流程

```
@Skill + @SkillTool 注解
    ↓
AnnotatedSkill 扫描
    ↓
提取生命周期方法 (isSupported, getInstruction, 等)
    ↓
扫描 @SkillTool 方法
    ↓
创建 ToolWrapper 包装器
    ↓
处理 @RequireRole, @TenantIsolated 等注解
    ↓
注册到 SkillExecutor
```

---

## 测试与质量

### 测试覆盖

| 测试类 | 测试内容 | 状态 |
|--------|----------|------|
| - | 注解处理器测试 | 待补充 |

**说明：** 注解模块的测试主要通过 `skills-cloud-core` 模块的 `AnnotatedSkillTest` 间接验证。

---

## 常见问题 (FAQ)

**Q: @Skill 注解的 id 有什么命名规范？**

A: 建议使用 `{domain}-{entity}` 格式，如 `order-management`、`user-auth`、`payment-processor`。

**Q: 如何隐藏某个 Tool 不暴露给 LLM？**

A: 使用 `@SkillTool(hidden = true)` 标记。

**Q: @RequireRole 如何与 Prompt 属性关联？**

A: 检查 `prompt.attr("user_role")` 是否匹配允许的角色列表。

**Q: @Context 注解支持哪些类型？**

A: 目前支持 `Prompt`、`TenantContext`、`UserContext`。可通过扩展 `AnnotatedSkill.ToolWrapper` 添加更多类型。

---

## 相关文件清单

### 源代码

| 文件 | 说明 |
|------|------|
| `src/main/java/cloud/skills/annotation/Skill.java` | @Skill 注解 |
| `src/main/java/cloud/skills/annotation/SkillTool.java` | @SkillTool 注解 |
| `src/main/java/cloud/skills/annotation/RequireRole.java` | @RequireRole 注解 |
| `src/main/java/cloud/skills/annotation/TenantIsolated.java` | @TenantIsolated 注解 |
| `src/main/java/cloud/skills/annotation/Traced.java` | @Traced 注解 |
| `src/main/java/cloud/skills/annotation/PathVariable.java` | @PathVariable 注解 |
| `src/main/java/cloud/skills/annotation/Context.java` | @Context 注解 |

---

## 扩展阅读

- **依赖模块**:
  - [skills-cloud-api](../skills-cloud-api/CLAUDE.md) - API 接口定义
  - [skills-cloud-core](../skills-cloud-core/CLAUDE.md) - AnnotatedSkill 包装器
- **使用示例**: [skills-cloud-samples](../skills-cloud-samples/CLAUDE.md)
