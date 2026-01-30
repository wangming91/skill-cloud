package cloud.skills.mcp.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;

/**
 * MCP Tool 数据模型
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class McpTool {

    @JsonProperty("name")
    private final String name;

    @JsonProperty("description")
    private final String description;

    @JsonProperty("inputSchema")
    private final Map<String, Object> inputSchema;

    @JsonProperty("hidden")
    private final boolean hidden;

    public McpTool(String name, String description, Map<String, Object> inputSchema) {
        this(name, description, inputSchema, false);
    }

    public McpTool(String name, String description, Map<String, Object> inputSchema, boolean hidden) {
        this.name = name;
        this.description = description;
        this.inputSchema = inputSchema;
        this.hidden = hidden;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Map<String, Object> getInputSchema() {
        return inputSchema;
    }

    public boolean isHidden() {
        return hidden;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String name;
        private String description;
        private Map<String, Object> inputSchema;
        private boolean hidden;

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder inputSchema(Map<String, Object> inputSchema) {
            this.inputSchema = inputSchema;
            return this;
        }

        public Builder hidden(boolean hidden) {
            this.hidden = hidden;
            return this;
        }

        public McpTool build() {
            return new McpTool(name, description, inputSchema, hidden);
        }
    }
}
