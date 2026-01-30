package cloud.skills.api;

/**
 * Skill 执行器接口
 *
 * <p>负责协调 Skill 的生命周期和 Tool 的执行。
 *
 * <p>核心职责：
 * <ul>
 *   <li>Skill 发现与注册</li>
 *   <li>生命周期管理（onAttach/onDetach）</li>
 *   <li>Tool 调用路由</li>
 *   <li>结果聚合与返回</li>
 * </ul>
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public interface SkillExecutor {

    /**
     * 注册 Skill
     *
     * @param skill 要注册的 Skill
     * @throws IllegalArgumentException 如果 ID 冲突
     */
    void registerSkill(Skill skill);

    /**
     * 注销 Skill
     *
     * @param skillId Skill ID
     * @return true 表示成功注销，false 表示未找到
     */
    boolean unregisterSkill(String skillId);

    /**
     * 获取指定 Skill
     *
     * @param skillId Skill ID
     * @return Skill 实例，不存在则返回 null
     */
    Skill getSkill(String skillId);

    /**
     * 执行 Prompt，匹配并激活合适的 Skill
     *
     * @param prompt 用户输入的 Prompt
     * @return 执行结果
     * @throws SkillExecutionException 执行异常
     */
    ExecutionResult execute(Prompt prompt) throws SkillExecutionException;

    /**
     * 直接执行指定的 Tool
     *
     * @param skillId  Skill ID
     * @param toolName 工具名称
     * @param context  执行上下文
     * @return 执行结果
     * @throws SkillExecutionException 执行异常
     */
    Object executeTool(String skillId, String toolName, Tool.ToolContext context) throws SkillExecutionException;

    /**
     * 执行结果
     */
    record ExecutionResult(
            /**
             * 生成的响应内容
             */
            String content,

            /**
             * 被激活的 Skill ID
             */
            String activatedSkillId,

            /**
             * 执行的工具调用列表
             */
            java.util.List<ToolCall> toolCalls
    ) {
        public ExecutionResult {
            if (toolCalls == null) {
                toolCalls = java.util.Collections.emptyList();
            }
        }

        /**
         * 创建无工具调用的结果
         */
        public static ExecutionResult of(String content) {
            return new ExecutionResult(content, null, java.util.Collections.emptyList());
        }

        /**
         * 创建带 Skill 的结果
         */
        public static ExecutionResult withSkill(String content, String skillId) {
            return new ExecutionResult(content, skillId, java.util.Collections.emptyList());
        }
    }

    /**
     * 工具调用记录
     */
    record ToolCall(
            /**
             * Skill ID
             */
            String skillId,

            /**
             * 工具名称
             */
            String toolName,

            /**
             * 调用参数
             */
            java.util.Map<String, Object> arguments,

            /**
             * 执行结果
             */
            Object result,

            /**
             * 执行时长（毫秒）
             */
            long durationMs,

            /**
             * 是否成功
             */
            boolean success
    ) {
        public ToolCall {
            if (arguments == null) {
                arguments = java.util.Collections.emptyMap();
            }
        }
    }
}
