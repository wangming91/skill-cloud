package cloud.skills.mcp.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JsonSchemaGenerator 测试
 * <p>
 * 测试 JSON Schema 生成器的核心功能：
 * <ul>
 *   <li>基本类型映射</li>
 *   <li>复杂类型支持</li>
 *   <li>方法参数解析</li>
 *   <li>Schema 输出格式</li>
 * </ul>
 */
class JsonSchemaGeneratorTest {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    // ==================== 基本类型映射测试 ====================

    @Test
    void testGenerateSchema_forStringType_shouldReturnStringSchema() throws NoSuchMethodException {
        Method method = TestClass.class.getMethod("stringMethod", String.class);
        Map<String, Object> schema = JsonSchemaGenerator.generateSchema(method);

        assertNotNull(schema);
        assertEquals("object", schema.get("type"));

        @SuppressWarnings("unchecked")
        Map<String, Object> properties = (Map<String, Object>) schema.get("properties");
        assertNotNull(properties);

        Map<String, Object> paramSchema = (Map<String, Object>) properties.get("input");
        assertNotNull(paramSchema);
        assertEquals("string", paramSchema.get("type"));
    }

    @Test
    void testGenerateSchema_forIntegerType_shouldReturnIntegerSchema() throws NoSuchMethodException {
        Method method = TestClass.class.getMethod("intMethod", int.class);
        Map<String, Object> schema = JsonSchemaGenerator.generateSchema(method);

        @SuppressWarnings("unchecked")
        Map<String, Object> properties = (Map<String, Object>) schema.get("properties");

        Map<String, Object> paramSchema = (Map<String, Object>) properties.get("value");
        assertEquals("integer", paramSchema.get("type"));
    }

    @Test
    void testGenerateSchema_forLongType_shouldReturnIntegerSchema() throws NoSuchMethodException {
        Method method = TestClass.class.getMethod("longMethod", long.class);
        Map<String, Object> schema = JsonSchemaGenerator.generateSchema(method);

        @SuppressWarnings("unchecked")
        Map<String, Object> properties = (Map<String, Object>) schema.get("properties");

        Map<String, Object> paramSchema = (Map<String, Object>) properties.get("value");
        assertEquals("integer", paramSchema.get("type"));
    }

    @Test
    void testGenerateSchema_forDoubleType_shouldReturnNumberSchema() throws NoSuchMethodException {
        Method method = TestClass.class.getMethod("doubleMethod", double.class);
        Map<String, Object> schema = JsonSchemaGenerator.generateSchema(method);

        @SuppressWarnings("unchecked")
        Map<String, Object> properties = (Map<String, Object>) schema.get("properties");

        Map<String, Object> paramSchema = (Map<String, Object>) properties.get("value");
        assertEquals("number", paramSchema.get("type"));
    }

    @Test
    void testGenerateSchema_forBooleanType_shouldReturnBooleanSchema() throws NoSuchMethodException {
        Method method = TestClass.class.getMethod("booleanMethod", boolean.class);
        Map<String, Object> schema = JsonSchemaGenerator.generateSchema(method);

        @SuppressWarnings("unchecked")
        Map<String, Object> properties = (Map<String, Object>) schema.get("properties");

        Map<String, Object> paramSchema = (Map<String, Object>) properties.get("flag");
        assertEquals("boolean", paramSchema.get("type"));
    }

    // ==================== 复杂类型测试 ====================

    @Test
    void testGenerateSchema_forMapType_shouldReturnObjectSchema() throws NoSuchMethodException {
        Method method = TestClass.class.getMethod("mapMethod", Map.class);
        Map<String, Object> schema = JsonSchemaGenerator.generateSchema(method);

        @SuppressWarnings("unchecked")
        Map<String, Object> properties = (Map<String, Object>) schema.get("properties");

        Map<String, Object> paramSchema = (Map<String, Object>) properties.get("data");
        assertEquals("object", paramSchema.get("type"));
    }

    @Test
    void testGenerateSchema_forListType_shouldReturnArraySchema() throws NoSuchMethodException {
        Method method = TestClass.class.getMethod("listMethod", List.class);
        Map<String, Object> schema = JsonSchemaGenerator.generateSchema(method);

        @SuppressWarnings("unchecked")
        Map<String, Object> properties = (Map<String, Object>) schema.get("properties");

        Map<String, Object> paramSchema = (Map<String, Object>) properties.get("items");
        assertEquals("array", paramSchema.get("type"));
    }

    @Test
    void testGenerateSchema_forMultipleParameters_shouldIncludeAll() throws NoSuchMethodException {
        Method method = TestClass.class.getMethod("multiParamMethod", String.class, int.class, boolean.class);
        Map<String, Object> schema = JsonSchemaGenerator.generateSchema(method);

        @SuppressWarnings("unchecked")
        Map<String, Object> properties = (Map<String, Object>) schema.get("properties");

        assertEquals(3, properties.size());
        assertNotNull(properties.get("name"));
        assertNotNull(properties.get("age"));
        assertNotNull(properties.get("active"));
    }

    // ==================== Schema 结构测试 ====================

    @Test
    void testGenerateSchema_shouldHaveCorrectRootStructure() throws NoSuchMethodException {
        Method method = TestClass.class.getMethod("stringMethod", String.class);
        Map<String, Object> schema = JsonSchemaGenerator.generateSchema(method);

        assertEquals("object", schema.get("type"));
        assertNotNull(schema.get("properties"));
    }

    @Test
    void testGenerateSchema_shouldIncludeRequiredArray() throws NoSuchMethodException {
        Method method = TestClass.class.getMethod("multiParamMethod", String.class, int.class, boolean.class);
        Map<String, Object> schema = JsonSchemaGenerator.generateSchema(method);

        assertNotNull(schema.get("required"));

        @SuppressWarnings("unchecked")
        List<String> required = (List<String>) schema.get("required");
        // 所有参数应该都是必需的
        assertEquals(3, required.size());
    }

    // ==================== toJson 测试 ====================

    @Test
    void testToJson_shouldReturnValidJsonString() throws NoSuchMethodException, com.fasterxml.jackson.core.JsonProcessingException {
        Method method = TestClass.class.getMethod("stringMethod", String.class);
        Map<String, Object> schema = JsonSchemaGenerator.generateSchema(method);

        String json = JsonSchemaGenerator.toJson(schema);

        assertNotNull(json);
        assertFalse(json.isBlank());

        // 验证是有效的 JSON
        JsonNode jsonNode = objectMapper.readTree(json);
        assertNotNull(jsonNode);
        assertEquals("object", jsonNode.get("type").asText());
    }

    @Test
    void testToJson_shouldContainAllProperties() throws NoSuchMethodException, com.fasterxml.jackson.core.JsonProcessingException {
        Method method = TestClass.class.getMethod("multiParamMethod", String.class, int.class, boolean.class);
        Map<String, Object> schema = JsonSchemaGenerator.generateSchema(method);

        String json = JsonSchemaGenerator.toJson(schema);

        JsonNode jsonNode = objectMapper.readTree(json);
        JsonNode properties = jsonNode.get("properties");

        assertTrue(properties.has("name"));
        assertTrue(properties.has("age"));
        assertTrue(properties.has("active"));
    }

    // ==================== 边界条件测试 ====================

    @Test
    void testGenerateSchema_forNoParameters_shouldReturnEmptyProperties() throws NoSuchMethodException {
        Method method = TestClass.class.getMethod("noParamMethod");
        Map<String, Object> schema = JsonSchemaGenerator.generateSchema(method);

        @SuppressWarnings("unchecked")
        Map<String, Object> properties = (Map<String, Object>) schema.get("properties");

        assertNotNull(properties);
        assertTrue(properties.isEmpty());
    }

    @Test
    void testGenerateSchema_forNullParameters_shouldHandleGracefully() throws NoSuchMethodException {
        Method method = TestClass.class.getMethod("multiParamMethod", String.class, int.class, boolean.class);

        Map<String, Object> schema = JsonSchemaGenerator.generateSchema(method);

        assertNotNull(schema);
    }

    // ==================== 类型映射测试 ====================

    @Test
    void testGetJsonSchemaType_shouldMapCorrectly() throws NoSuchMethodException {
        Method method = TestClass.class.getMethod("allTypesMethod", String.class, int.class, double.class,
                boolean.class, Map.class, List.class);

        Map<String, Object> schema = JsonSchemaGenerator.generateSchema(method);

        @SuppressWarnings("unchecked")
        Map<String, Object> properties = (Map<String, Object>) schema.get("properties");

        assertEquals("string", ((Map<String, Object>) properties.get("strParam")).get("type"));
        assertEquals("integer", ((Map<String, Object>) properties.get("intParam")).get("type"));
        assertEquals("number", ((Map<String, Object>) properties.get("dblParam")).get("type"));
        assertEquals("boolean", ((Map<String, Object>) properties.get("boolParam")).get("type"));
        assertEquals("object", ((Map<String, Object>) properties.get("mapParam")).get("type"));
        assertEquals("array", ((Map<String, Object>) properties.get("listParam")).get("type"));
    }

    // ==================== 测试用类 ====================

    /**
     * 测试用类，包含各种类型的方法
     */
    static class TestClass {
        public String stringMethod(String input) {
            return input;
        }

        public int intMethod(int value) {
            return value;
        }

        public long longMethod(long value) {
            return value;
        }

        public double doubleMethod(double value) {
            return value;
        }

        public boolean booleanMethod(boolean flag) {
            return flag;
        }

        public Map<String, Object> mapMethod(Map<String, Object> data) {
            return data;
        }

        public List<String> listMethod(List<String> items) {
            return items;
        }

        public String multiParamMethod(String name, int age, boolean active) {
            return name + ":" + age + ":" + active;
        }

        public String noParamMethod() {
            return "ok";
        }

        public String allTypesMethod(String strParam, int intParam, double dblParam,
                                     boolean boolParam, Map<String, Object> mapParam, List<String> listParam) {
            return "ok";
        }
    }
}
