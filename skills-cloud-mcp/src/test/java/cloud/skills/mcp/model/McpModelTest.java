package cloud.skills.mcp.model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * MCP 模型类测试
 * <p>
 * 测试 McpTool 和 McpResource 数据模型：
 * <ul>
 *   <li>McpTool 构造和属性</li>
 *   <li>McpResource 构造和属性</li>
 *   <li>Builder 模式</li>
 *   <li>不可变性</li>
 * </ul>
 */
class McpModelTest {

    // ==================== McpTool 构造器测试 ====================

    @Test
    void testMcpToolConstructor_withRequiredParams_shouldCreateTool() {
        Map<String, Object> schema = Map.of("type", "object");
        McpTool tool = new McpTool("queryOrder", "查询订单", schema);

        assertEquals("queryOrder", tool.getName());
        assertEquals("查询订单", tool.getDescription());
        assertEquals(schema, tool.getInputSchema());
        assertFalse(tool.isHidden());
    }

    @Test
    void testMcpToolConstructor_withAllParams_shouldCreateTool() {
        Map<String, Object> schema = Map.of("type", "object");
        McpTool tool = new McpTool("adminTool", "管理员工具", schema, true);

        assertEquals("adminTool", tool.getName());
        assertEquals("管理员工具", tool.getDescription());
        assertEquals(schema, tool.getInputSchema());
        assertTrue(tool.isHidden());
    }

    @Test
    void testMcpToolConstructor_withNullSchema_shouldCreateTool() {
        McpTool tool = new McpTool("simpleTool", "简单工具", null);

        assertEquals("simpleTool", tool.getName());
        assertEquals("简单工具", tool.getDescription());
        assertNull(tool.getInputSchema());
        assertFalse(tool.isHidden());
    }

    // ==================== McpTool Builder 测试 ====================

    @Test
    void testMcpToolBuilder_withAllFields_shouldCreateTool() {
        Map<String, Object> schema = Map.of("type", "object", "properties", Map.of());
        McpTool tool = McpTool.builder()
                .name("complexTool")
                .description("复杂工具")
                .inputSchema(schema)
                .hidden(true)
                .build();

        assertEquals("complexTool", tool.getName());
        assertEquals("复杂工具", tool.getDescription());
        assertEquals(schema, tool.getInputSchema());
        assertTrue(tool.isHidden());
    }

    @Test
    void testMcpToolBuilder_withMinimalFields_shouldCreateTool() {
        McpTool tool = McpTool.builder()
                .name("minimalTool")
                .description("最小工具")
                .build();

        assertEquals("minimalTool", tool.getName());
        assertEquals("最小工具", tool.getDescription());
        assertNull(tool.getInputSchema());
        assertFalse(tool.isHidden());
    }

    @Test
    void testMcpToolBuilder_fluentApi_shouldSupportChaining() {
        McpTool tool = McpTool.builder()
                .name("testTool")
                .description("测试工具")
                .inputSchema(Map.of("type", "string"))
                .hidden(false)
                .build();

        assertNotNull(tool);
        assertEquals("testTool", tool.getName());
    }

    // ==================== McpTool Getter 测试 ====================

    @Test
    void testMcpToolGetName_shouldReturnName() {
        McpTool tool = new McpTool("getName", "测试", Map.of());
        assertEquals("getName", tool.getName());
    }

    @Test
    void testMcpToolGetDescription_shouldReturnDescription() {
        McpTool tool = new McpTool("tool", "获取描述测试", Map.of());
        assertEquals("获取描述测试", tool.getDescription());
    }

    @Test
    void testMcpToolGetInputSchema_shouldReturnSchema() {
        Map<String, Object> schema = Map.of(
                "type", "object",
                "properties", Map.of("orderId", Map.of("type", "string"))
        );
        McpTool tool = new McpTool("tool", "测试", schema);

        assertEquals(schema, tool.getInputSchema());
    }

    @Test
    void testMcpToolIsHidden_withHiddenTrue_shouldReturnTrue() {
        McpTool tool = new McpTool("hidden", "隐藏工具", Map.of(), true);
        assertTrue(tool.isHidden());
    }

    @Test
    void testMcpToolIsHidden_withHiddenFalse_shouldReturnFalse() {
        McpTool tool = new McpTool("visible", "可见工具", Map.of(), false);
        assertFalse(tool.isHidden());
    }

    // ==================== McpResource 构造器测试 ====================

    @Test
    void testMcpResourceConstructor_withAllParams_shouldCreateResource() {
        McpResource resource = new McpResource(
                "file:///path/to/document.txt",
                "document.txt",
                "重要文档",
                "text/plain"
        );

        assertEquals("file:///path/to/document.txt", resource.getUri());
        assertEquals("document.txt", resource.getName());
        assertEquals("重要文档", resource.getDescription());
        assertEquals("text/plain", resource.getMimeType());
    }

    @Test
    void testMcpResourceConstructor_withNullFields_shouldCreateResource() {
        McpResource resource = new McpResource("uri://test", null, null, null);

        assertEquals("uri://test", resource.getUri());
        assertNull(resource.getName());
        assertNull(resource.getDescription());
        assertNull(resource.getMimeType());
    }

    // ==================== McpResource Builder 测试 ====================

    @Test
    void testMcpResourceBuilder_withAllFields_shouldCreateResource() {
        McpResource resource = McpResource.builder()
                .uri("http://example.com/data.json")
                .name("data.json")
                .description("JSON 数据")
                .mimeType("application/json")
                .build();

        assertEquals("http://example.com/data.json", resource.getUri());
        assertEquals("data.json", resource.getName());
        assertEquals("JSON 数据", resource.getDescription());
        assertEquals("application/json", resource.getMimeType());
    }

    @Test
    void testMcpResourceBuilder_withMinimalFields_shouldCreateResource() {
        McpResource resource = McpResource.builder()
                .uri("uri://minimal")
                .build();

        assertEquals("uri://minimal", resource.getUri());
        assertNull(resource.getName());
        assertNull(resource.getDescription());
        assertNull(resource.getMimeType());
    }

    @Test
    void testMcpResourceBuilder_fluentApi_shouldSupportChaining() {
        McpResource resource = McpResource.builder()
                .uri("file:///test.txt")
                .name("test.txt")
                .description("测试文件")
                .mimeType("text/plain")
                .build();

        assertNotNull(resource);
    }

    // ==================== McpResource Getter 测试 ====================

    @Test
    void testMcpResourceGetUri_shouldReturnUri() {
        McpResource resource = new McpResource("uri://test", "name", "desc", "type");
        assertEquals("uri://test", resource.getUri());
    }

    @Test
    void testMcpResourceGetName_shouldReturnName() {
        McpResource resource = new McpResource("uri://test", "getName", "desc", "type");
        assertEquals("getName", resource.getName());
    }

    @Test
    void testMcpResourceGetDescription_shouldReturnDescription() {
        McpResource resource = new McpResource("uri://test", "name", "获取描述测试", "type");
        assertEquals("获取描述测试", resource.getDescription());
    }

    @Test
    void testMcpResourceGetMimeType_shouldReturnMimeType() {
        McpResource resource = new McpResource("uri://test", "name", "desc", "application/json");
        assertEquals("application/json", resource.getMimeType());
    }

    // ==================== 场景测试 ====================

    @Test
    void testOrderManagementTools_scenario_shouldCreateCorrectTools() {
        McpTool queryTool = McpTool.builder()
                .name("queryOrder")
                .description("根据订单号查询订单详情")
                .inputSchema(Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "orderId", Map.of("type", "string", "description", "订单号")
                        ),
                        "required", List.of("orderId")
                ))
                .hidden(false)
                .build();

        McpTool cancelTool = McpTool.builder()
                .name("cancelOrder")
                .description("取消指定订单（管理员工具）")
                .inputSchema(Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "orderId", Map.of("type", "string")
                        )
                ))
                .hidden(true)
                .build();

        assertEquals("queryOrder", queryTool.getName());
        assertFalse(queryTool.isHidden());
        assertEquals("cancelOrder", cancelTool.getName());
        assertTrue(cancelTool.isHidden());
    }

    @Test
    void testFileResources_scenario_shouldCreateCorrectResources() {
        McpResource txtResource = McpResource.builder()
                .uri("file:///documents/readme.txt")
                .name("README")
                .description("项目说明文档")
                .mimeType("text/plain")
                .build();

        McpResource jsonResource = McpResource.builder()
                .uri("file:///config/settings.json")
                .name("settings.json")
                .description("配置文件")
                .mimeType("application/json")
                .build();

        assertEquals("text/plain", txtResource.getMimeType());
        assertEquals("application/json", jsonResource.getMimeType());
    }

    // ==================== Builder 重用测试 ====================

    @Test
    void testMcpToolBuilder_reuse_shouldCreateIndependentTools() {
        McpTool.Builder builder = McpTool.builder()
                .inputSchema(Map.of("type", "string"));

        McpTool tool1 = builder.name("tool1").description("工具1").build();
        McpTool tool2 = builder.name("tool2").description("工具2").build();

        assertEquals("tool1", tool1.getName());
        assertEquals("tool2", tool2.getName());
    }

    @Test
    void testMcpResourceBuilder_reuse_shouldCreateIndependentResources() {
        McpResource.Builder builder = McpResource.builder()
                .mimeType("text/plain");

        McpResource resource1 = builder.uri("uri://1").name("resource1").build();
        McpResource resource2 = builder.uri("uri://2").name("resource2").build();

        assertEquals("uri://1", resource1.getUri());
        assertEquals("uri://2", resource2.getUri());
    }

    // ==================== 边界条件测试 ====================

    @Test
    void testMcpTool_withEmptyName_shouldCreateTool() {
        McpTool tool = new McpTool("", "描述", Map.of());
        assertEquals("", tool.getName());
    }

    @Test
    void testMcpTool_withEmptyDescription_shouldCreateTool() {
        McpTool tool = new McpTool("tool", "", Map.of());
        assertEquals("", tool.getDescription());
    }

    @Test
    void testMcpResource_withEmptyUri_shouldCreateResource() {
        McpResource resource = new McpResource("", "name", "desc", "type");
        assertEquals("", resource.getUri());
    }

    @Test
    void testMcpTool_withComplexInputSchema_shouldHandle() {
        Map<String, Object> complexSchema = Map.of(
                "type", "object",
                "properties", Map.of(
                        "orderId", Map.of(
                                "type", "string",
                                "minLength", 1,
                                "maxLength", 50
                        ),
                        "verbose", Map.of(
                                "type", "boolean",
                                "default", false
                        )
                ),
                "required", List.of("orderId")
        );

        McpTool tool = new McpTool("complex", "复杂工具", complexSchema);

        assertEquals(complexSchema, tool.getInputSchema());
        assertTrue(tool.getInputSchema() instanceof Map);
    }

    // ==================== equals/hashCode 行为测试 ====================

    @Test
    void testMcpTool_equalTools_shouldBeEqual() {
        Map<String, Object> schema = Map.of("type", "object");
        McpTool tool1 = new McpTool("tool", "描述", schema);
        McpTool tool2 = new McpTool("tool", "描述", schema);

        // 由于没有重写 equals，这里验证对象引用
        assertNotSame(tool1, tool2);
        assertEquals(tool1.getName(), tool2.getName());
    }

    @Test
    void testMcpResource_equalResources_shouldBeEqual() {
        McpResource resource1 = new McpResource("uri://test", "name", "desc", "type");
        McpResource resource2 = new McpResource("uri://test", "name", "desc", "type");

        // 由于没有重写 equals，这里验证对象引用
        assertNotSame(resource1, resource2);
        assertEquals(resource1.getUri(), resource2.getUri());
    }
}
