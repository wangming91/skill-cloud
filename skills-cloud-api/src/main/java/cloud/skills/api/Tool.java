package cloud.skills.api;

import java.util.Map;

/**
 * Tool 接口 - 可被 AI 调用的执行单元
 *
 * <p>Tool 是 Skill 暴露给 LLM 的具体执行能力，
 * 相当于智能体的"手"，负责执行具体操作。
 *
 * <p>设计原则：
 * <ul>
 *   <li>单一职责 - 每个 Tool 只做一件事</li>
 *   <li>幂等性 - 相同输入应产生相同输出</li>
 *   <li>可观测 - 支持追踪和监控</li>
 * </ul>
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public interface Tool {

    /**
     * 获取工具唯一标识符
     *
     * <p>建议格式：{verb}{Entity}
     * 例如：queryOrder, cancelOrder, updateUser
     *
     * @return 工具名称，不能为空
     */
    String getName();

    /**
     * 获取工具描述信息
     *
     * <p>此描述将提供给 LLM，帮助模型理解：
     * <ul>
     *   <li>工具的功能</li>
     *   <li>使用场景</li>
     *   <li>参数要求</li>
     * </ul>
     *
     * <p>好的描述示例：
     * <pre>
     * "根据订单号查询订单详情，包括订单状态、商品信息和物流信息"
     * </pre>
     *
     * @return 工具描述，不能为空
     */
    String getDescription();

    /**
     * 获取输入参数的 JSON Schema
     *
     * <p>Schema 用于：
     * <ul>
     *   <li>LLM 理解参数结构</li>
     *   <li>参数验证</li>
     *   <li>生成调用代码</li>
     * </ul>
     *
     * <p>返回 null 表示无参数
     *
     * @return JSON Schema 字符串，可能为 null
     */
    default String getInputSchema() {
        return null;
    }

    /**
     * 执行工具调用
     *
     * <p>此方法由框架在 LLM 决定调用此工具时被调用。
     *
     * <p>实现注意事项：
     * <ul>
     *   <li>线程安全 - Tool 可能被多线程并发调用</li>
     *   <li>异常处理 - 返回错误信息而非抛出异常</li>
     *   <li>超时控制 - 长时间操作应支持超时中断</li>
     * </ul>
     *
     * @param context 执行上下文，包含 Prompt、参数等信息
     * @return 执行结果，将被反馈给 LLM
     * @throws ToolException 工具执行异常
     */
    Object execute(ToolContext context) throws ToolException;

    /**
     * 判断工具是否应该对 LLM 可见
     *
     * <p>此方法可用于实现：
     * <ul>
     *   <li>基于权限的工具过滤</li>
     *   <li>基于环境的工具可用性</li>
     * </ul>
     *
     * @param context 执行上下文
     * @return true 表示可见，false 表示隐藏
     */
    default boolean isVisible(ToolContext context) {
        return true;
    }

    /**
     * 工具执行上下文
     */
    interface ToolContext {

        /**
         * 获取当前 Prompt
         */
        Prompt getPrompt();

        /**
         * 获取调用参数
         */
        Map<String, Object> getArguments();

        /**
         * 获取指定参数
         */
        default <T> T getArgument(String name, Class<T> type) {
            Object value = getArguments().get(name);
            if (value != null && type.isInstance(value)) {
                return type.cast(value);
            }
            return null;
        }

        /**
         * 获取指定参数，带默认值
         */
        default <T> T getArgumentOrDefault(String name, T defaultValue) {
            Object value = getArguments().get(name);
            return value != null ? (T) value : defaultValue;
        }

        /**
         * 判断是否包含指定参数
         */
        default boolean hasArgument(String name) {
            return getArguments().containsKey(name);
        }
    }
}
