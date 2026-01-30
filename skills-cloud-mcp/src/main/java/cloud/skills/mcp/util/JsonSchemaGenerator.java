package cloud.skills.mcp.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * JSON Schema 生成器
 *
 * <p>为 Tool 方法生成 JSON Schema，用于描述输入参数的结构、类型和验证规则。
 * 符合 JSON Schema 规范（draft-07）。
 *
 * <h3>生成的 Schema 示例</h3>
 * <pre>{@code
 * {
 *   "type": "object",
 *   "properties": {
 *     "orderId": {
 *       "type": "string",
 *       "description": "订单 ID"
 *     },
 *     "amount": {
 *       "type": "number",
 *       "minimum": 0,
 *       "description": "订单金额"
 *     }
 *   },
 *   "required": ["orderId"]
 * }
 * }</pre>
 *
 * <h3>支持的类型映射</h3>
 * <table>
 *   <tr><th>Java 类型</th><th>JSON Schema 类型</th></tr>
 *   <tr><td>String</td><td>string</td></tr>
 *   <tr><td>Integer, int</td><td>integer</td></tr>
 *   <tr><td>Long, long</td><td>integer</td></tr>
 *   <tr><td>Double, double</td><td>number</td></tr>
 *   <tr><td>Float, float</td><td>number</td></tr>
 *   <tr><td>Boolean, boolean</td><td>boolean</td></tr>
 *   <tr><td>Object, Map</td><td>object</td></tr>
 *   <tr><td>List, Collection</td><td>array</td></tr>
 * </table>
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public class JsonSchemaGenerator {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 为 Tool 方法生成 JSON Schema
     *
     * @param method Tool 方法
     * @return JSON Schema 的 Map 表示
     */
    public static Map<String, Object> generateSchema(Method method) {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");

        Parameter[] parameters = method.getParameters();
        Map<String, Object> properties = new LinkedHashMap<>();
        List<String> required = new ArrayList<>();

        for (int i = 0; i < parameters.length; i++) {
            Parameter param = parameters[i];
            String paramName = param.getName();
            if (paramName == null || paramName.isEmpty()) {
                paramName = "param" + i;
            }

            Class<?> paramType = param.getType();
            Map<String, Object> paramSchema = generateTypeSchema(paramType);
            properties.put(paramName, paramSchema);

            // 基本类型默认为必需
            if (isPrimitive(paramType)) {
                required.add(paramName);
            }
        }

        schema.put("properties", properties);
        if (!required.isEmpty()) {
            schema.put("required", required);
        }

        return schema;
    }

    /**
     * 为类型生成 JSON Schema
     *
     * @param type Java 类型
     * @return JSON Schema 的 Map 表示
     */
    public static Map<String, Object> generateSchema(Type type) {
        return generateTypeSchema(type);
    }

    /**
     * 将 Schema Map 转换为 JSON 字符串
     *
     * @param schema Schema Map
     * @return JSON 字符串
     */
    public static String toJson(Map<String, Object> schema) {
        try {
            return objectMapper.writeValueAsString(schema);
        } catch (Exception e) {
            throw new RuntimeException("Failed to convert schema to JSON", e);
        }
    }

    /**
     * 为类型生成 Schema
     *
     * @param type Java 类型
     * @return Schema Map
     */
    private static Map<String, Object> generateTypeSchema(Type type) {
        Map<String, Object> schema = new LinkedHashMap<>();
        String jsonType = getJsonSchemaType(type);
        schema.put("type", jsonType);

        // 添加特定类型的约束
        if (type == Integer.class || type == int.class ||
            type == Long.class || type == long.class ||
            type == Short.class || type == short.class ||
            type == Byte.class || type == byte.class) {
            schema.put("minimum", Integer.MIN_VALUE);
            schema.put("maximum", Integer.MAX_VALUE);
        }

        return schema;
    }

    /**
     * 判断是否为基本类型
     *
     * @param type 类型
     * @return true 表示是基本类型
     */
    private static boolean isPrimitive(Class<?> type) {
        return type.isPrimitive() ||
               type == String.class ||
               type == Integer.class || type == int.class ||
               type == Long.class || type == long.class ||
               type == Double.class || type == double.class ||
               type == Float.class || type == float.class ||
               type == Boolean.class || type == boolean.class;
    }

    /**
     * 获取类型的 JSON Schema 类型名称
     *
     * @param type Java 类型
     * @return JSON Schema 类型名称
     */
    private static String getJsonSchemaType(Type type) {
        if (type instanceof Class) {
            Class<?> clazz = (Class<?>) type;
            if (clazz == String.class) {
                return "string";
            } else if (clazz == Integer.class || clazz == int.class ||
                       clazz == Long.class || clazz == long.class ||
                       clazz == Short.class || clazz == short.class ||
                       clazz == Byte.class || clazz == byte.class) {
                return "integer";
            } else if (clazz == Double.class || clazz == double.class ||
                       clazz == Float.class || clazz == float.class) {
                return "number";
            } else if (clazz == Boolean.class || clazz == boolean.class) {
                return "boolean";
            } else if (clazz == Object.class || Map.class.isAssignableFrom(clazz)) {
                return "object";
            } else if (Iterable.class.isAssignableFrom(clazz)) {
                return "array";
            } else {
                return "object"; // 默认为 object
            }
        }
        return "object";
    }
}
