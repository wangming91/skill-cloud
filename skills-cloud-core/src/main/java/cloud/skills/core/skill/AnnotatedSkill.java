package cloud.skills.core.skill;

import cloud.skills.api.Prompt;
import cloud.skills.api.Tool;
import cloud.skills.api.ToolException;
import cloud.skills.annotation.Context;
import cloud.skills.annotation.PathVariable;
import cloud.skills.annotation.SkillTool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 注解式 Skill 包装器
 *
 * <p>将使用 @Skill 注解的普通类包装成 Skill 接口实现。
 *
 * <p>企业级功能（多租户、权限控制等）由 enterprise 模块的扩展实现提供。
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public class AnnotatedSkill implements cloud.skills.api.Skill {

    private static final Logger log = LoggerFactory.getLogger(AnnotatedSkill.class);

    private final Object target;
    private final cloud.skills.annotation.Skill annotation;
    private final Map<String, Method> lifecycleMethods = new ConcurrentHashMap<>();
    private final List<ToolWrapper> tools = new ArrayList<>();

    public AnnotatedSkill(Object target) {
        this.target = Objects.requireNonNull(target, "target cannot be null");

        Class<?> targetClass = target.getClass();
        this.annotation = targetClass.getAnnotation(cloud.skills.annotation.Skill.class);

        if (annotation == null) {
            throw new IllegalArgumentException("Target class must be annotated with @Skill: " + targetClass.getName());
        }

        scanMethods();
    }

    private void scanMethods() {
        Class<?> targetClass = target.getClass();

        // 扫描生命周期方法
        for (Method method : targetClass.getDeclaredMethods()) {
            switch (method.getName()) {
                case "isSupported":
                    if (isValidLifecycleMethod(method, Prompt.class, boolean.class)) {
                        lifecycleMethods.put("isSupported", method);
                    }
                    break;
                case "getInstruction":
                    if (isValidLifecycleMethod(method, Prompt.class, String.class)) {
                        lifecycleMethods.put("getInstruction", method);
                    }
                    break;
                case "getToolsName":
                    if (isValidLifecycleMethod(method, Prompt.class, List.class)) {
                        lifecycleMethods.put("getToolsName", method);
                    }
                    break;
                case "onAttach":
                    if (isValidLifecycleMethod(method, Prompt.class, void.class)) {
                        lifecycleMethods.put("onAttach", method);
                    }
                    break;
                case "onDetach":
                    if (isValidLifecycleMethod(method, Prompt.class, void.class)) {
                        lifecycleMethods.put("onDetach", method);
                    }
                    break;
            }
        }

        // 扫描工具方法
        for (Method method : targetClass.getDeclaredMethods()) {
            SkillTool toolAnnotation = method.getAnnotation(SkillTool.class);
            if (toolAnnotation != null) {
                tools.add(new ToolWrapper(method, toolAnnotation));
            }
        }

        log.debug("Scanned AnnotatedSkill: {} lifecycle methods, {} tools",
                lifecycleMethods.size(), tools.size());
    }

    private boolean isValidLifecycleMethod(Method method, Class<?> paramType, Class<?> returnType) {
        if (method.getParameterCount() != 1) {
            return false;
        }
        if (!method.getParameterTypes()[0].equals(paramType)) {
            return false;
        }
        if (!method.getReturnType().equals(returnType)) {
            return false;
        }
        return true;
    }

    @Override
    public String getId() {
        return annotation.id();
    }

    @Override
    public String getDescription() {
        return annotation.description();
    }

    @Override
    public String getVersion() {
        return annotation.version();
    }

    public int getPriority() {
        return annotation.priority();
    }

    @Override
    public boolean isSupported(Prompt prompt) {
        Method method = lifecycleMethods.get("isSupported");
        if (method == null) {
            // 默认实现：检查描述或工具描述是否与用户内容相关
            return isDefaultSupported(prompt);
        }

        try {
            method.setAccessible(true);
            return (Boolean) method.invoke(target, prompt);
        } catch (Exception e) {
            log.error("Error invoking isSupported", e);
            return false;
        }
    }

    private boolean isDefaultSupported(Prompt prompt) {
        String content = prompt.getUserContent();
        if (content == null || content.isBlank()) {
            return false;
        }

        String description = getDescription().toLowerCase();
        String contentLower = content.toLowerCase();

        // 检查描述中的关键词
        String[] keywords = description.split("[\\s、，,]+");
        for (String keyword : keywords) {
            if (keyword.length() > 1 && contentLower.contains(keyword)) {
                return true;
            }
        }

        return false;
    }

    @Override
    public String getInstruction(Prompt prompt) {
        Method method = lifecycleMethods.get("getInstruction");
        if (method == null) {
            return null;
        }

        try {
            method.setAccessible(true);
            return (String) method.invoke(target, prompt);
        } catch (Exception e) {
            log.error("Error invoking getInstruction", e);
            return null;
        }
    }

    @Override
    public List<String> getToolsName(Prompt prompt) {
        Method method = lifecycleMethods.get("getToolsName");
        if (method != null) {
            try {
                method.setAccessible(true);
                return (List<String>) method.invoke(target, prompt);
            } catch (Exception e) {
                log.error("Error invoking getToolsName", e);
            }
        }

        // 默认实现：返回所有可见工具的名称
        return tools.stream()
                .filter(tool -> !tool.annotation.hidden())
                .map(ToolWrapper::getToolName)
                .collect(Collectors.toList());
    }

    @Override
    public void onAttach(Prompt prompt) {
        Method method = lifecycleMethods.get("onAttach");
        if (method != null) {
            try {
                method.setAccessible(true);
                method.invoke(target, prompt);
            } catch (Exception e) {
                log.error("Error invoking onAttach", e);
            }
        }
    }

    @Override
    public void onDetach(Prompt prompt) {
        Method method = lifecycleMethods.get("onDetach");
        if (method != null) {
            try {
                method.setAccessible(true);
                method.invoke(target, prompt);
            } catch (Exception e) {
                log.error("Error invoking onDetach", e);
            }
        }
    }

    /**
     * 获取所有工具
     */
    public List<Tool> getTools() {
        return tools.stream()
                .map(ToolWrapper::asTool)
                .collect(Collectors.toList());
    }

    /**
     * 工具包装器
     */
    private class ToolWrapper implements Tool {
        private final Method method;
        private final SkillTool annotation;

        ToolWrapper(Method method, SkillTool annotation) {
            this.method = method;
            this.annotation = annotation;
        }

        String getToolName() {
            return annotation.name().isBlank() ? method.getName() : annotation.name();
        }

        @Override
        public String getName() {
            return getToolName();
        }

        @Override
        public String getDescription() {
            return annotation.description();
        }

        @Override
        public String getInputSchema() {
            // TODO: 生成 JSON Schema
            return null;
        }

        @Override
        public Object execute(ToolContext context) throws ToolException {
            try {
                // 简化实现：只支持单参数方法
                Object[] args = resolveArguments(context);

                method.setAccessible(true);
                return method.invoke(target, args);

            } catch (Exception e) {
                throw new ToolException("TOOL_EXECUTION_ERROR", "Tool execution failed: " + e.getMessage(), e);
            }
        }

        private Object[] resolveArguments(ToolContext context) {
            Class<?>[] paramTypes = method.getParameterTypes();
            Object[] args = new Object[paramTypes.length];

            for (int i = 0; i < paramTypes.length; i++) {
                Class<?> paramType = paramTypes[i];

                // 检查 @Context 注解 - 仅支持 Prompt 类型
                if (hasParameterAnnotation(method, i, Context.class)) {
                    if (paramType.equals(Prompt.class)) {
                        args[i] = context.getPrompt();
                    } else {
                        log.warn("Unsupported context type in core module: {}. Use enterprise module for extended context types.", paramType);
                    }
                    continue;
                }

                // 检查 @PathVariable 注解
                if (hasParameterAnnotation(method, i, PathVariable.class)) {
                    String varName = getParameterAnnotationValue(method, i, PathVariable.class);
                    Object value = context.getArguments().get(varName);
                    if (value != null) {
                        args[i] = convertArgument(value, paramType);
                    }
                    continue;
                }

                // 从参数中解析
                if (paramType.equals(String.class) && !context.getArguments().isEmpty()) {
                    args[i] = context.getArguments().values().iterator().next().toString();
                }
            }

            return args;
        }

        private Object convertArgument(Object value, Class<?> targetType) {
            if (value == null) {
                return null;
            }
            if (targetType.isInstance(value)) {
                return value;
            }
            if (targetType.equals(String.class)) {
                return value.toString();
            }
            return value;
        }

        private boolean hasParameterAnnotation(Method method, int paramIndex, Class<? extends java.lang.annotation.Annotation> annotationType) {
            java.lang.annotation.Annotation[][] paramAnnotations = method.getParameterAnnotations();
            return Arrays.stream(paramAnnotations[paramIndex])
                    .anyMatch(annotationType::isInstance);
        }

        private String getParameterAnnotationValue(Method method, int paramIndex, Class<? extends java.lang.annotation.Annotation> annotationType) {
            java.lang.annotation.Annotation[][] paramAnnotations = method.getParameterAnnotations();
            for (java.lang.annotation.Annotation ann : paramAnnotations[paramIndex]) {
                if (annotationType.isInstance(ann)) {
                    if (ann instanceof PathVariable) {
                        String value = ((PathVariable) ann).value();
                        return value.isBlank() ? method.getParameters()[paramIndex].getName() : value;
                    }
                }
            }
            return null;
        }

        @Override
        public boolean isVisible(ToolContext context) {
            return !annotation.hidden();
        }

        Tool asTool() {
            return this;
        }
    }
}
