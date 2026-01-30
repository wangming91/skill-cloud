package cloud.skills.mcp.protocol;

/**
 * MCP 协议方法常量
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public interface McpMethod {

    // ==================== 基础方法 ====================

    /**
     * 初始化 - 客户端发送给服务端
     */
    String INITIALIZE = "initialize";

    /**
     * 初始化完成 - 客户端通知服务端初始化完成
     */
    String INITIALIZED = "initialized";

    /**
     * 关闭
     */
    String SHUTDOWN = "shutdown";

    // ==================== 资源方法 ====================

    /**
     * 列出资源
     */
    String RESOURCES_LIST = "resources/list";

    /**
     * 读取资源
     */
    String RESOURCES_READ = "resources/read";

    // ==================== 工具方法 ====================

    /**
     * 列出工具
     */
    String TOOLS_LIST = "tools/list";

    /**
     * 调用工具
     */
    String TOOLS_CALL = "tools/call";

    // ==================== 提示方法 ====================

    /**
     * 列出提示
     */
    String PROMPTS_LIST = "prompts/list";

    /**
     * 获取提示
     */
    String PROMPTS_GET = "prompts/get";

    // ==================== Skills Cloud 扩展方法 ====================

    /**
     * 技能元数据查询 - 获取 Skill 的 isSupported、getInstruction 等元数据
     */
    String SKILL_METADATA = "skill/metadata";

    /**
     * 技能准入检查 - 调用 Skill.isSupported
     */
    String SKILL_IS_SUPPORTED = "skill/isSupported";

    /**
     * 获取技能指令 - 调用 Skill.getInstruction
     */
    String SKILL_GET_INSTRUCTION = "skill/getInstruction";

    /**
     * 获取可用工具 - 调用 Skill.getToolsName
     */
    String SKILL_GET_TOOLS = "skill/getTools";

    /**
     * 技能附加 - 调用 Skill.onAttach
     */
    String SKILL_ON_ATTACH = "skill/onAttach";

    /**
     * 技能分离 - 调用 Skill.onDetach
     */
    String SKILL_ON_DETACH = "skill/onDetach";
}
