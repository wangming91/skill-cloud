package cloud.skills.api;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Prompt 类 - 封装 AI 对话上下文
 *
 * <p>Prompt 是 Skill 与 LLM 交互的核心数据结构，包含：
 * <ul>
 *   <li>用户消息内容</li>
 *   <li>历史消息列表</li>
 *   <li>扩展属性（租户、角色、元数据等）</li>
 * </ul>
 *
 * <p>设计原则：
 * <ul>
 *   <li>不可变性 - 使用 of() 创建的实例是线程安全的</li>
 *   <li>构建器模式 - 使用 Builder 灵活构建复杂 Prompt</li>
 *   <li>属性隔离 - 扩展属性与消息内容分离</li>
 * </ul>
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public class Prompt {

    private final String userContent;
    private final List<Message> messages;
    private final Map<String, Object> attributes;
    private final Instant timestamp;

    private Prompt(Builder builder) {
        this.userContent = builder.userContent;
        this.messages = Collections.unmodifiableList(new ArrayList<>(builder.messages));
        this.attributes = Collections.unmodifiableMap(new HashMap<>(builder.attributes));
        this.timestamp = builder.timestamp != null ? builder.timestamp : Instant.now();
    }

    /**
     * 快速创建只包含用户内容的 Prompt
     *
     * @param userContent 用户消息内容
     * @return 新的 Prompt 实例
     */
    public static Prompt of(String userContent) {
        return new Builder().userContent(userContent).build();
    }

    /**
     * 创建构建器
     *
     * @return 新的 Builder 实例
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * 获取用户消息内容
     *
     * @return 用户消息内容，可能为空
     */
    public String getUserContent() {
        return userContent;
    }

    /**
     * 获取所有消息列表
     *
     * @return 不可变的消息列表
     */
    public List<Message> getMessages() {
        return messages;
    }

    /**
     * 获取扩展属性
     *
     * @return 不可变的属性映射
     */
    public Map<String, Object> getAttributes() {
        return attributes;
    }

    /**
     * 获取指定属性值
     *
     * @param key 属性键
     * @return 属性值，不存在则返回 null
     */
    public Object attr(String key) {
        return attributes.get(key);
    }

    /**
     * 获取指定属性值，带默认值
     *
     * @param key         属性键
     * @param defaultValue 默认值
     * @return 属性值，不存在则返回默认值
     */
    @SuppressWarnings("unchecked")
    public <T> T attrOrDefault(String key, T defaultValue) {
        Object value = attributes.get(key);
        return value != null ? (T) value : defaultValue;
    }

    /**
     * 获取指定类型的属性值
     *
     * @param key  属性键
     * @param type 目标类型
     * @param <T>  泛型类型
     * @return 属性值，不存在或类型不匹配则返回 null
     */
    @SuppressWarnings("unchecked")
    public <T> T attr(String key, Class<T> type) {
        Object value = attributes.get(key);
        if (value != null && type.isInstance(value)) {
            return (T) value;
        }
        return null;
    }

    /**
     * 判断是否包含指定属性
     *
     * @param key 属性键
     * @return true 表示属性存在且不为 null
     */
    public boolean hasAttr(String key) {
        return attributes.containsKey(key) && attributes.get(key) != null;
    }

    /**
     * 获取 Prompt 创建时间
     *
     * @return 时间戳
     */
    public Instant getTimestamp() {
        return timestamp;
    }

    /**
     * 创建新 Builder 用于修改当前 Prompt
     *
     * @return 基于当前状态的 Builder
     */
    public Builder toBuilder() {
        return new Builder()
                .userContent(this.userContent)
                .messages(new ArrayList<>(this.messages))
                .attributes(new HashMap<>(this.attributes))
                .timestamp(this.timestamp);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Prompt prompt = (Prompt) o;
        return Objects.equals(userContent, prompt.userContent)
                && Objects.equals(messages, prompt.messages)
                && Objects.equals(attributes, prompt.attributes);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userContent, messages, attributes);
    }

    @Override
    public String toString() {
        return "Prompt{" +
                "userContent='" + userContent + '\'' +
                ", messages=" + messages.size() +
                ", attributes=" + attributes.size() +
                ", timestamp=" + timestamp +
                '}';
    }

    /**
     * Prompt 构建器
     *
     * <p>使用构建器模式可以灵活地创建复杂的 Prompt 实例
     */
    public static class Builder {
        private String userContent;
        private final List<Message> messages = new ArrayList<>();
        private final Map<String, Object> attributes = new HashMap<>();
        private Instant timestamp;

        private Builder() {
        }

        public Builder userContent(String userContent) {
            this.userContent = userContent;
            return this;
        }

        public Builder addMessage(Message message) {
            this.messages.add(message);
            return this;
        }

        public Builder addMessage(Message.Role role, String content) {
            this.messages.add(new Message(role, content));
            return this;
        }

        public Builder messages(List<Message> messages) {
            this.messages.clear();
            if (messages != null) {
                this.messages.addAll(messages);
            }
            return this;
        }

        public Builder attrPut(String key, Object value) {
            this.attributes.put(key, value);
            return this;
        }

        public Builder attrPutAll(Map<String, Object> attrs) {
            if (attrs != null) {
                this.attributes.putAll(attrs);
            }
            return this;
        }

        public Builder attrRemove(String key) {
            this.attributes.remove(key);
            return this;
        }

        public Builder attributes(Map<String, Object> attributes) {
            this.attributes.clear();
            if (attributes != null) {
                this.attributes.putAll(attributes);
            }
            return this;
        }

        public Builder timestamp(Instant timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public Prompt build() {
            return new Prompt(this);
        }
    }

    /**
     * 消息类 - 表示对话中的一条消息
     */
    public static class Message {
        private final Role role;
        private final String content;

        public Message(Role role, String content) {
            this.role = Objects.requireNonNull(role, "role cannot be null");
            this.content = content;
        }

        public Role getRole() {
            return role;
        }

        public String getContent() {
            return content;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            Message message = (Message) o;
            return role == message.role && Objects.equals(content, message.content);
        }

        @Override
        public int hashCode() {
            return Objects.hash(role, content);
        }

        @Override
        public String toString() {
            return "Message{" + role + ": '" + content + "'}";
        }

        /**
         * 消息角色枚举
         */
        public enum Role {
            /**
             * 系统消息 - 用于设置行为准则和上下文
             */
            SYSTEM,

            /**
             * 用户消息 - 用户输入或代表用户的消息
             */
            USER,

            /**
             * 助手消息 - AI 模型的回复
             */
            ASSISTANT,

            /**
             * 工具消息 - 工具调用的返回结果
             */
            TOOL
        }
    }
}
