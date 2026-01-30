[根目录](../CLAUDE.md) > **skills-cloud-enterprise**

---

# skills-cloud-enterprise 模块文档

> 最后更新：2026-01-30

---

## 变更记录 (Changelog)

| 日期 | 版本 | 变更内容 |
|------|------|----------|
| 2026-01-30 | 1.0.0 | 初始化模块文档 |

---

## 模块职责

`skills-cloud-enterprise` 是 Skills Cloud 框架的**企业级特性模块**，提供生产环境所需的高级功能。

**核心职责：**
- 多租户隔离 - TenantContext 上下文管理
- 用户上下文 - UserContext 用户信息管理
- 权限控制 - SecurityFilter 权限过滤
- 可观测性 - Metrics 指标收集
- 分布式追踪 - Tracing 追踪支持

---

## 入口与启动

### 模块入口

```
cloud.skills.enterprise
├── context/
│   ├── TenantContext.java    # 租户上下文
│   └── UserContext.java      # 用户上下文
├── filter/
│   └── SecurityFilter.java   # 安全过滤器
├── metrics/
│   └── Metrics.java          # 指标收集
└── tracing/
    └── Tracing.java          # 分布式追踪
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
        <artifactId>skills-cloud-core</artifactId>
    </dependency>
    <dependency>
        <groupId>com.fasterxml.jackson.core</groupId>
        <artifactId>jackson-databind</artifactId>
    </dependency>
    <!-- Micrometer 监控 -->
    <dependency>
        <groupId>io.micrometer</groupId>
        <artifactId>micrometer-core</artifactId>
    </dependency>
    <!-- OpenTelemetry 追踪 -->
    <dependency>
        <groupId>io.opentelemetry</groupId>
        <artifactId>opentelemetry-api</artifactId>
    </dependency>
</dependencies>
```

---

## 对外接口

### TenantContext

**文件路径：** `src/main/java/cloud/skills/enterprise/context/TenantContext.java`

**功能：** 存储当前请求的租户相关信息，用于实现数据隔离和权限控制。

**核心属性：**

| 属性 | 类型 | 说明 |
|------|------|------|
| `tenantId` | String | 租户 ID（必填） |
| `tenantName` | String | 租户名称 |
| `attributes` | Map<String, Object> | 扩展属性 |

**使用示例：**
```java
// 构建租户上下文
TenantContext context = TenantContext.builder()
    .tenantId("10001")
    .tenantName("示例公司")
    .attrPut("plan", "premium")
    .build();

// 访问属性
String tenantId = context.getTenantId();
String plan = context.getAttribute("plan", String.class);
```

---

### UserContext

**文件路径：** `src/main/java/cloud/skills/enterprise/context/UserContext.java`

**功能：** 存储当前请求的用户相关信息。

**核心属性：**

| 属性 | 类型 | 说明 |
|------|------|------|
| `userId` | String | 用户 ID |
| `userName` | String | 用户名称 |
| `roles` | List<String> | 用户角色列表 |
| `attributes` | Map<String, Object> | 扩展属性 |

**使用示例：**
```java
UserContext context = UserContext.builder()
    .userId("user-123")
    .userName("张三")
    .roles(List.of("ADMIN", "USER"))
    .attrPut("department", "技术部")
    .build();
```

---

### SecurityFilter

**文件路径：** `src/main/java/cloud/skills/enterprise/filter/SecurityFilter.java`

**功能：** 提供权限检查和租户隔离的安全过滤功能。

**核心方法：**

| 方法 | 说明 |
|------|------|
| `checkRolePermission(RequireRole, Prompt)` | 检查角色权限 |
| `checkTenantIsolation(TenantIsolated, Prompt)` | 检查租户隔离 |
| `buildTenantContext(Prompt, String)` | 构建 TenantContext |
| `buildUserContext(Prompt, String)` | 构建 UserContext |

**使用示例：**
```java
// 在 AnnotatedSkill 中使用
RequireRole roleAnnotation = method.getAnnotation(RequireRole.class);
if (roleAnnotation != null) {
    boolean permitted = SecurityFilter.checkRolePermission(roleAnnotation, prompt);
    if (!permitted) {
        throw new PermissionDeniedException("需要角色: " + roleAnnotation.value());
    }
}
```

---

### Metrics

**文件路径：** `src/main/java/cloud/skills/enterprise/metrics/Metrics.java`

**功能：** 集成 Micrometer 指标收集，记录 Skill 执行指标。

**支持的指标：**

| 指标名称 | 类型 | 说明 |
|----------|------|------|
| `skill.execution.count` | Counter | Skill 执行次数 |
| `skill.execution.duration` | Timer | Skill 执行时长 |
| `tool.invocation.count` | Counter | Tool 调用次数 |
| `tool.invocation.duration` | Timer | Tool 执行时长 |

**使用示例：**
```java
@Skill(id = "order-management", description = "订单管理")
public class OrderSkill {

    @SkillTool(description = "查询订单")
    @Metrics.Counted("order.query.count")
    @Metrics.Timed("order.query.duration")
    public OrderDTO queryOrder(String orderId) {
        // 业务逻辑
    }
}
```

---

### Tracing

**文件路径：** `src/main/java/cloud/skills/enterprise/tracing/Tracing.java`

**功能：** 集成 OpenTelemetry 分布式追踪，记录 Skill 调用链路。

**使用示例：**
```java
@Skill(id = "order-management", description = "订单管理")
@Traced  // 启用 Skill 级别追踪
public class OrderSkill {

    @SkillTool(description = "查询订单")
    @Traced("order.query")  // 自定义 Span 名称
    public OrderDTO queryOrder(String orderId) {
        // 自动创建 Span，记录执行时间
    }
}
```

---

## 关键依赖与配置

### Maven 依赖

```xml
<dependency>
    <groupId>cloud.skills</groupId>
    <artifactId>skills-cloud-enterprise</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

### 配置项

本模块主要使用注解配置，无需额外配置文件。

---

## 数据模型

### 上下文注入流程

```
Prompt (包含 tenant_id, user_role 等属性)
    ↓
@Context 注解检测
    ↓
SecurityFilter.buildTenantContext()
    ├─ 从 prompt.attr("tenant_id") 获取租户 ID
    └─ 构建 TenantContext 实例
    ↓
SecurityFilter.buildUserContext()
    ├─ 从 prompt.attr("user_id") 获取用户 ID
    ├─ 从 prompt.attr("user_role") 获取用户角色
    └─ 构建 UserContext 实例
    ↓
注入到 Tool 方法参数
```

### 权限检查流程

```
@RequireRole("ADMIN") 注解检测
    ↓
SecurityFilter.checkRolePermission()
    ├─ 获取注解中的角色列表
    ├─ 从 prompt.attr("user_role") 获取当前用户角色
    └─ 检查匹配
    ↓
允许 / 拒绝执行
```

---

## 测试与质量

### 测试覆盖

| 测试类 | 测试内容 | 状态 |
|--------|----------|------|
| - | 企业特性测试 | 待补充 |

**说明：** 企业模块的测试需要完整的集成环境。

---

## 常见问题 (FAQ)

**Q: TenantContext 和 UserContext 如何关联？**

A: 两者都从 `Prompt` 的 attributes 中获取数据，通过 `@Context` 注解自动注入到 Tool 方法参数。

**Q: 如何自定义权限检查逻辑？**

A: 可以继承 `SecurityFilter` 并重写权限检查方法，然后在 `AnnotatedSkill` 中使用自定义过滤器。

**Q: Metrics 数据如何导出？**

A: 配置 Micrometer Registry（如 Prometheus、InfluxDB），指标会自动导出到配置的监控系统。

**Q: Tracing 数据如何查看？**

A: 配置 OpenTelemetry Exporter（如 Jaeger、Zipkin），追踪数据会自动发送到配置的后端。

---

## 相关文件清单

### 源代码

| 文件 | 说明 |
|------|------|
| `src/main/java/cloud/skills/enterprise/context/TenantContext.java` | 租户上下文 |
| `src/main/java/cloud/skills/enterprise/context/UserContext.java` | 用户上下文 |
| `src/main/java/cloud/skills/enterprise/filter/SecurityFilter.java` | 安全过滤器 |
| `src/main/java/cloud/skills/enterprise/metrics/Metrics.java` | 指标收集 |
| `src/main/java/cloud/skills/enterprise/tracing/Tracing.java` | 分布式追踪 |

---

## 扩展阅读

- **依赖模块**:
  - [skills-cloud-api](../skills-cloud-api/CLAUDE.md) - API 接口定义
  - [skills-cloud-core](../skills-cloud-core/CLAUDE.md) - 核心实现
- **使用示例**: [skills-cloud-samples](../skills-cloud-samples/CLAUDE.md)
- **Micrometer 文档**: [https://micrometer.io/](https://micrometer.io/)
- **OpenTelemetry 文档**: [https://opentelemetry.io/](https://opentelemetry.io/)
