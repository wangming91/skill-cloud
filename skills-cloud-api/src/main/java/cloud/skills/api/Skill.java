package cloud.skills.api;

import java.util.List;

/**
 * Skill 接口 - AI 技能的基础抽象
 *
 * <p>Skill 是一个独立的、具备业务语义的能力单元，包含：
 * <ul>
 *   <li>智能准入判断（isSupported）</li>
 *   <li>动态指令注入（getInstruction）</li>
 *   <li>工具能力发现（getToolsName）</li>
 *   <li>生命周期钩子（onAttach/onDetach）</li>
 * </ul>
 *
 * <p>设计原则：
 * <ul>
 *   <li>SOLID - 单一职责：每个 Skill 负责一个明确的业务领域</li>
 *   <li>开闭原则 - 通过扩展而非修改来增加新 Skill</li>
 *   <li>接口隔离 - Skill 接口精简，避免臃肿</li>
 * </ul>
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public interface Skill {

    /**
     * 获取 Skill 唯一标识符
     *
     * <p>建议格式：{domain}-{entity}
     * 例如：order-management, user-auth, payment-processor
     *
     * @return Skill ID，不能为空
     */
    String getId();

    /**
     * 获取 Skill 描述信息
     *
     * <p>此描述将提供给 LLM，帮助模型理解该 Skill 的能力范围
     *
     * @return Skill 描述，不能为空
     */
    String getDescription();

    /**
     * 获取 Skill 版本
     *
     * <p>用于版本管理和兼容性检查
     * 建议遵循语义化版本规范（Semantic Versioning）
     *
     * @return 版本号，默认为 "1.0.0"
     */
    default String getVersion() {
        return "1.0.0";
    }

    /**
     * 智能准入判断
     *
     * <p>根据当前的 Prompt 内容和属性，判断是否应该激活此 Skill。
     * 此方法用于实现：
     * <ul>
     *   <li>意图匹配 - 避免无关 Skill 占用上下文</li>
     *   <li>权限验证 - 基于租户、角色等条件过滤</li>
     *   <li>环境检查 - 确保前置条件满足</li>
     * </ul>
     *
     * <p>KISS 原则：实现应简单直接，避免过度复杂的判断逻辑
     *
     * @param prompt 当前请求的 Prompt 上下文
     * @return true 表示此 Skill 应该被激活，false 表示跳过
     */
    boolean isSupported(Prompt prompt);

    /**
     * 获取动态指令
     *
     * <p>根据当前上下文为大模型注入"行为准则"。
     * 此指令将在 Skill 被激活时注入到系统消息中。
     *
     * <p>使用场景：
     * <ul>
     *   <li>注入租户特定的业务规则</li>
     *   <li>设置角色和行为约束</li>
     *   <li>提供 Few-shot 示例</li>
     *   <li>补充领域知识</li>
     * </ul>
     *
     * @param prompt 当前请求的 Prompt 上下文
     * @return 指令内容，返回 null 或空字符串表示无额外指令
     */
    default String getInstruction(Prompt prompt) {
        return null;
    }

    /**
     * 能力发现
     *
     * <p>返回当前上下文可用的工具名称列表。
     * 此方法用于实现细粒度的权限控制。
     *
     * <p>返回值含义：
     * <ul>
     *   <li>null - 返回所有可用工具（默认）</li>
     *   <li>空列表 - 禁用所有工具</li>
     *   <li>非空列表 - 仅返回指定工具</li>
     * </ul>
     *
     * @param prompt 当前请求的 Prompt 上下文
     * @return 可用工具名称列表，null 表示不限制
     */
    default List<String> getToolsName(Prompt prompt) {
        return null;
    }

    /**
     * 生命周期钩子 - Skill 被激活时调用
     *
     * <p>此方法在以下时机被调用：
     * <ul>
     *   <li>isSupported 返回 true 后</li>
     *   <li>在工具调用之前</li>
     * </ul>
     *
     * <p>典型用途：
     * <ul>
     *   <li>初始化上下文资源</li>
     *   <li>注入附加消息到 Prompt</li>
     *   <li>记录激活日志和指标</li>
     * </ul>
     *
     * @param prompt 当前请求的 Prompt 上下文
     */
    default void onAttach(Prompt prompt) {
    }

    /**
     * 生命周期钩子 - Skill 被停用时调用
     *
     * <p>此方法在以下时机被调用：
     * <ul>
     *   <li>请求处理完成后</li>
     *   <li>发生不可恢复错误时</li>
     * </ul>
     *
     * <p>典型用途：
     * <ul>
     *   <li>清理上下文资源</li>
     *   <li>记录完成日志和指标</li>
     * </ul>
     *
     * @param prompt 当前请求的 Prompt 上下文
     */
    default void onDetach(Prompt prompt) {
    }
}
