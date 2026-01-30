package cloud.skills.core;

import cloud.skills.api.*;
import cloud.skills.core.skill.AnnotatedSkill;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 本地 Skill 执行器
 *
 * <p>负责协调本地 Skill 的生命周期和 Tool 的执行。
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public class LocalSkillExecutor implements SkillExecutor {

    private static final Logger log = LoggerFactory.getLogger(LocalSkillExecutor.class);

    private final Map<String, Skill> skills = new ConcurrentHashMap<>();

    @Override
    public void registerSkill(Skill skill) {
        Objects.requireNonNull(skill, "skill cannot be null");
        Objects.requireNonNull(skill.getId(), "skill.id cannot be null");

        if (skills.containsKey(skill.getId())) {
            throw new IllegalArgumentException("Skill already registered: " + skill.getId());
        }

        skills.put(skill.getId(), skill);
        log.info("Registered skill: {} - {}", skill.getId(), skill.getDescription());
    }

    @Override
    public boolean unregisterSkill(String skillId) {
        Skill removed = skills.remove(skillId);
        if (removed != null) {
            log.info("Unregistered skill: {}", skillId);
            return true;
        }
        return false;
    }

    @Override
    public Skill getSkill(String skillId) {
        return skills.get(skillId);
    }

    @Override
    public ExecutionResult execute(Prompt prompt) throws SkillExecutionException {
        Objects.requireNonNull(prompt, "prompt cannot be null");

        // 查找支持的 Skill
        Skill skill = findSupportedSkill(prompt);

        if (skill == null) {
            return ExecutionResult.of("没有找到合适的 Skill 来处理此请求");
        }

        return executeWithSkill(skill, prompt);
    }

    @Override
    public Object executeTool(String skillId, String toolName, Tool.ToolContext context) throws SkillExecutionException {
        Skill skill = skills.get(skillId);
        if (skill == null) {
            throw new SkillExecutionException(skillId, "Skill not found: " + skillId);
        }

        Tool tool = findTool(skill, toolName, context.getPrompt());
        if (tool == null) {
            throw new SkillExecutionException(skillId, "Tool not found: " + toolName);
        }

        try {
            return tool.execute(context);
        } catch (ToolException e) {
            throw new SkillExecutionException(skillId, "Tool execution failed: " + e.getMessage(), e);
        }
    }

    /**
     * 查找支持当前 Prompt 的 Skill
     */
    private Skill findSupportedSkill(Prompt prompt) {
        return skills.values().stream()
                .filter(skill -> skill.isSupported(prompt))
                .max(Comparator.comparingInt(this::getSkillPriority))
                .orElse(null);
    }

    private int getSkillPriority(Skill skill) {
        // 从注解获取优先级，默认为 0
        if (skill instanceof AnnotatedSkill) {
            return ((AnnotatedSkill) skill).getPriority();
        }
        return 0;
    }

    /**
     * 使用指定 Skill 执行
     */
    private ExecutionResult executeWithSkill(Skill skill, Prompt prompt) throws SkillExecutionException {
        String skillId = skill.getId();
        List<ToolCall> toolCalls = new ArrayList<>();

        try {
            // 生命周期：onAttach
            skill.onAttach(prompt);

            // 获取指令
            String instruction = skill.getInstruction(prompt);
            StringBuilder responseBuilder = new StringBuilder();

            if (instruction != null && !instruction.isBlank()) {
                responseBuilder.append(instruction).append("\n\n");
            }

            // 获取可用工具
            List<String> toolNames = skill.getToolsName(prompt);
            if (toolNames != null && !toolNames.isEmpty()) {
                responseBuilder.append("可用工具：").append(String.join("、", toolNames)).append("\n");
            }

            // 如果 Prompt 中包含明确的工具调用意图，可以在这里处理
            // 简化实现：返回指导性消息
            responseBuilder.append("请使用提供的工具来处理请求。");

            skill.onDetach(prompt);

            return new ExecutionResult(
                    responseBuilder.toString(),
                    skillId,
                    toolCalls
            );

        } catch (Exception e) {
            skill.onDetach(prompt);
            throw new SkillExecutionException(skillId, "Skill execution failed", e);
        }
    }

    /**
     * 查找指定工具
     */
    private Tool findTool(Skill skill, String toolName, Prompt prompt) {
        if (skill instanceof AnnotatedSkill annotatedSkill) {
            return annotatedSkill.getTools().stream()
                    .filter(tool -> tool.getName().equals(toolName))
                    .filter(tool -> tool.isVisible(new SimpleToolContext(prompt)))
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    /**
     * 简单的 Tool 上下文实现
     */
    private static class SimpleToolContext implements Tool.ToolContext {
        private final Prompt prompt;
        private final Map<String, Object> arguments;

        SimpleToolContext(Prompt prompt) {
            this.prompt = prompt;
            this.arguments = Map.of();
        }

        @Override
        public Prompt getPrompt() {
            return prompt;
        }

        @Override
        public Map<String, Object> getArguments() {
            return arguments;
        }
    }

    /**
     * 获取所有已注册的 Skill
     */
    public Collection<Skill> getAllSkills() {
        return Collections.unmodifiableCollection(skills.values());
    }

    /**
     * 获取已注册 Skill 的数量
     */
    public int getSkillCount() {
        return skills.size();
    }
}
