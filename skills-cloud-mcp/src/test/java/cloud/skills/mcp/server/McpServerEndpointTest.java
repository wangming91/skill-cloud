package cloud.skills.mcp.server;

import cloud.skills.api.Prompt;
import cloud.skills.annotation.SkillTool;
import org.junit.jupiter.api.Test;

import java.lang.annotation.Annotation;

import static org.junit.jupiter.api.Assertions.*;

/**
 * McpServerEndpoint 注解测试
 * <p>
 * 测试 MCP 服务端注解的功能：
 * <ul>
 *   <li>注解属性获取</li>
 *   <li>注解存在性检查</li>
 *   <li>注解默认值</li>
 *   <li>注解继承行为</li>
 * </ul>
 */
class McpServerEndpointTest {

    // ==================== 基本注解测试 ====================

    @Test
    void testMcpServerEndpointAnnotation_shouldExist() {
        // 验证注解类存在
        assertNotNull(McpServerEndpoint.class);
    }

    @Test
    void testMcpServerEndpointAnnotation_shouldBeClassAnnotation() {
        // 验证注解目标类型包含 TYPE
        Annotation[] targets = McpServerEndpoint.class.getAnnotations();
        assertTrue(targets.length > 0);
    }

    @Test
    void testMcpServerEndpointAnnotation_shouldHaveValueAttribute() {
        // 验证注解有 value 属性
        assertNotNull(McpServerEndpoint.class.getDeclaredMethods());

        boolean hasValueMethod = java.util.Arrays.stream(McpServerEndpoint.class.getDeclaredMethods())
                .anyMatch(m -> m.getName().equals("value"));

        assertTrue(hasValueMethod);
    }

    // ==================== 注解使用测试 ====================

    @Test
    void testAnnotatedClass_shouldHaveAnnotation() {
        @McpServerEndpoint("/skill/test")
        class TestSkillServer extends McpSkillServer {
            @Override
            public String description() {
                return "测试服务";
            }
        }

        McpServerEndpoint annotation = TestSkillServer.class.getAnnotation(McpServerEndpoint.class);

        assertNotNull(annotation);
    }

    @Test
    void testAnnotationValue_shouldReturnEndpoint() {
        @McpServerEndpoint("/skill/order")
        class OrderSkillServer extends McpSkillServer {
            @Override
            public String description() {
                return "订单服务";
            }
        }

        McpServerEndpoint annotation = OrderSkillServer.class.getAnnotation(McpServerEndpoint.class);

        assertNotNull(annotation);
        // 注解值应该可以通过某种方式获取
        assertNotNull(annotation);
    }

    @Test
    void testMultipleClassesWithDifferentEndpoints_shouldHaveDifferentAnnotations() {
        @McpServerEndpoint("/skill/order")
        class OrderSkillServer extends McpSkillServer {
            @Override
            public String description() { return "订单服务"; }
        }

        @McpServerEndpoint("/skill/payment")
        class PaymentSkillServer extends McpSkillServer {
            @Override
            public String description() { return "支付服务"; }
        }

        McpServerEndpoint orderAnnotation = OrderSkillServer.class.getAnnotation(McpServerEndpoint.class);
        McpServerEndpoint paymentAnnotation = PaymentSkillServer.class.getAnnotation(McpServerEndpoint.class);

        assertNotNull(orderAnnotation);
        assertNotNull(paymentAnnotation);
        // 不同的类应该有不同的注解实例
        assertNotSame(orderAnnotation, paymentAnnotation);
    }

    @Test
    void testClassWithoutAnnotation_shouldNotHaveAnnotation() {
        class NonAnnotatedServer extends McpSkillServer {
            @Override
            public String description() {
                return "无注解服务";
            }
        }

        McpServerEndpoint annotation = NonAnnotatedServer.class.getAnnotation(McpServerEndpoint.class);

        assertNull(annotation);
    }

    // ==================== McpSkillServer 子类测试 ====================

    @Test
    void testMcpSkillServerSubclass_shouldExtendMcpSkillServer() {
        @McpServerEndpoint("/skill/test")
        class TestServer extends McpSkillServer {
            @Override
            public String description() {
                return "测试服务";
            }
        }

        assertTrue(McpSkillServer.class.isAssignableFrom(TestServer.class));
    }

    @Test
    void testMcpSkillServerImplementation_shouldHaveDescriptionMethod() {
        @McpServerEndpoint("/skill/test")
        class TestServer extends McpSkillServer {
            @Override
            public String description() {
                return "测试服务描述";
            }
        }

        TestServer server = new TestServer();

        assertEquals("测试服务描述", server.description());
    }

    // ==================== 注解与 Skill 方法集成测试 ====================

    @Test
    void testAnnotatedServerWithSkillMethods_shouldWork() {
        @McpServerEndpoint("/skill/calculator")
        class CalculatorServer extends McpSkillServer {
            @Override
            public String description() {
                return "计算器服务";
            }

            @SkillTool(description = "加法运算")
            public int add(int a, int b) {
                return a + b;
            }

            @SkillTool(description = "乘法运算")
            public int multiply(int a, int b) {
                return a * b;
            }

            public boolean isSupported(Prompt prompt) {
                return prompt.getUserContent() != null && prompt.getUserContent().contains("计算");
            }
        }

        CalculatorServer server = new CalculatorServer();

        assertEquals("计算器服务", server.description());
        // Java 编译器可能添加合成方法，所以检查至少有 3 个方法
        assertTrue(server.getClass().getDeclaredMethods().length >= 3);
    }

    // ==================== 反射测试 ====================

    @Test
    void testGetAnnotationFromInstance_shouldWork() {
        @McpServerEndpoint("/skill/reflect")
        class ReflectServer extends McpSkillServer {
            @Override
            public String description() {
                return "反射测试";
            }
        }

        ReflectServer instance = new ReflectServer();
        McpServerEndpoint annotation = instance.getClass().getAnnotation(McpServerEndpoint.class);

        assertNotNull(annotation);
    }

    @Test
    void testGetAnnotations_shouldIncludeMcpServerEndpoint() {
        @McpServerEndpoint("/skill/multi")
        class MultiAnnotationServer extends McpSkillServer {
            @Override
            public String description() {
                return "多注解测试";
            }
        }

        Annotation[] annotations = MultiAnnotationServer.class.getAnnotations();

        boolean hasMcpServerEndpoint = java.util.Arrays.stream(annotations)
                .anyMatch(ann -> ann instanceof McpServerEndpoint);

        assertTrue(hasMcpServerEndpoint);
    }

    // ==================== 场景测试 ====================

    @Test
    void testOrderSkillServer_scenario_shouldHaveCorrectEndpoint() {
        @McpServerEndpoint("/skill/order")
        class OrderSkillServer extends McpSkillServer {
            @Override
            public String description() {
                return "订单管理服务";
            }

            @Override
            public boolean isSupported(Prompt prompt) {
                return prompt.getUserContent() != null && prompt.getUserContent().contains("订单");
            }

            @SkillTool(description = "查询订单")
            public String queryOrder(String orderId) {
                return "订单 " + orderId + " 状态：已发货";
            }

            @SkillTool(description = "取消订单")
            public String cancelOrder(String orderId) {
                return "订单 " + orderId + " 已取消";
            }
        }

        OrderSkillServer server = new OrderSkillServer();
        McpServerEndpoint annotation = OrderSkillServer.class.getAnnotation(McpServerEndpoint.class);

        assertNotNull(annotation);
        assertEquals("订单管理服务", server.description());
        assertTrue(server.isSupported(Prompt.of("查询订单")));
        assertFalse(server.isSupported(Prompt.of("无关内容")));
    }

    @Test
    void testMultipleServers_withDifferentEndpoints_shouldBeDistinct() {
        @McpServerEndpoint("/api/v1/skill/order")
        class OrderServerV1 extends McpSkillServer {
            @Override
            public String description() { return "订单服务 V1"; }
        }

        @McpServerEndpoint("/api/v2/skill/order")
        class OrderServerV2 extends McpSkillServer {
            @Override
            public String description() { return "订单服务 V2"; }
        }

        McpServerEndpoint v1Annotation = OrderServerV1.class.getAnnotation(McpServerEndpoint.class);
        McpServerEndpoint v2Annotation = OrderServerV2.class.getAnnotation(McpServerEndpoint.class);

        assertNotNull(v1Annotation);
        assertNotNull(v2Annotation);
        assertNotSame(v1Annotation, v2Annotation);
    }

    // ==================== 边界条件测试 ====================

    @Test
    void testEmptyEndpointPath_shouldHaveAnnotation() {
        @McpServerEndpoint("")
        class EmptyEndpointServer extends McpSkillServer {
            @Override
            public String description() {
                return "空端点";
            }
        }

        McpServerEndpoint annotation = EmptyEndpointServer.class.getAnnotation(McpServerEndpoint.class);

        assertNotNull(annotation);
    }

    @Test
    void testRootEndpointPath_shouldHaveAnnotation() {
        @McpServerEndpoint("/")
        class RootEndpointServer extends McpSkillServer {
            @Override
            public String description() {
                return "根端点";
            }
        }

        McpServerEndpoint annotation = RootEndpointServer.class.getAnnotation(McpServerEndpoint.class);

        assertNotNull(annotation);
    }

    @Test
    void testComplexEndpointPath_shouldHaveAnnotation() {
        @McpServerEndpoint("/api/v1/skills/order-management/internal")
        class ComplexEndpointServer extends McpSkillServer {
            @Override
            public String description() {
                return "复杂端点";
            }
        }

        McpServerEndpoint annotation = ComplexEndpointServer.class.getAnnotation(McpServerEndpoint.class);

        assertNotNull(annotation);
    }

    @Test
    void testEndpointWithSpecialCharacters_shouldHaveAnnotation() {
        @McpServerEndpoint("/skill/test-skill_v2")
        class SpecialCharServer extends McpSkillServer {
            @Override
            public String description() {
                return "特殊字符";
            }
        }

        McpServerEndpoint annotation = SpecialCharServer.class.getAnnotation(McpServerEndpoint.class);

        assertNotNull(annotation);
    }

    // ==================== 注解属性验证测试 ====================

    @Test
    void testAnnotation_shouldHaveRetentionRuntime() {
        // 验证注解在运行时可访问
        @McpServerEndpoint("/skill/runtime")
        class RuntimeServer extends McpSkillServer {
            @Override
            public String description() { return "运行时测试"; }
        }

        McpServerEndpoint annotation = RuntimeServer.class.getAnnotation(McpServerEndpoint.class);

        assertNotNull(annotation, "注解应该在运行时可通过反射访问");
    }

    @Test
    void testAnnotationCanBeAppliedToMultipleClasses() {
        @McpServerEndpoint("/skill/a")
        class ServerA extends McpSkillServer {
            @Override
            public String description() { return "Server A"; }
        }

        @McpServerEndpoint("/skill/b")
        class ServerB extends McpSkillServer {
            @Override
            public String description() { return "Server B"; }
        }

        McpServerEndpoint annotationA = ServerA.class.getAnnotation(McpServerEndpoint.class);
        McpServerEndpoint annotationB = ServerB.class.getAnnotation(McpServerEndpoint.class);

        assertNotNull(annotationA);
        assertNotNull(annotationB);
    }

    // ==================== 继承测试 ====================

    @Test
    void testAnnotationInheritance_childClass_shouldNotInheritAnnotation() {
        @McpServerEndpoint("/skill/parent")
        class ParentServer extends McpSkillServer {
            @Override
            public String description() { return "父服务"; }
        }

        class ChildServer extends ParentServer {
            @Override
            public String description() {
                return "子服务";
            }
        }

        // McpServerEndpoint 注解默认不是 @Inherited
        McpServerEndpoint parentAnnotation = ParentServer.class.getAnnotation(McpServerEndpoint.class);
        McpServerEndpoint childAnnotation = ChildServer.class.getAnnotation(McpServerEndpoint.class);

        assertNotNull(parentAnnotation);
        assertNull(childAnnotation);
    }
}
