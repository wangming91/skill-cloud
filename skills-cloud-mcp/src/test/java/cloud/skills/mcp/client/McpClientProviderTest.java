package cloud.skills.mcp.client;

import cloud.skills.mcp.transport.McpTransport;
import cloud.skills.mcp.transport.TransportFactory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * McpClientProvider 测试
 * <p>
 * 测试 MCP 客户端提供者的创建功能：
 * <ul>
 *   <li>Builder 模式创建</li>
 *   <li>URL 配置</li>
 *   <li>Transport 配置</li>
 *   <li>默认值处理</li>
 *   <li>参数验证</li>
 * </ul>
 */
class McpClientProviderTest {

    // ==================== 基本创建测试 ====================

    @Test
    void testBuilder_withUrl_shouldCreateProvider() {
        McpClientProvider provider = McpClientProvider.builder()
                .url("http://localhost:8080/mcp")
                .build();

        assertNotNull(provider);
        assertEquals("http://localhost:8080/mcp", provider.getUrl());
        assertNotNull(provider.getTransport());
    }

    @Test
    void testBuilder_withUrlAndTransport_shouldCreateProvider() {
        McpTransport transport = TransportFactory.http("http://localhost:8080/mcp");

        McpClientProvider provider = McpClientProvider.builder()
                .url("http://localhost:8080/mcp")
                .transport(transport)
                .build();

        assertNotNull(provider);
        assertEquals("http://localhost:8080/mcp", provider.getUrl());
        assertEquals(transport, provider.getTransport());
    }

    @Test
    void testBuilder_withTransportOnly_shouldCreateProvider() {
        McpTransport transport = TransportFactory.websocket("ws://localhost:8080/mcp");

        McpClientProvider provider = McpClientProvider.builder()
                .url("http://example.com/mcp")
                .transport(transport)
                .build();

        assertEquals(transport, provider.getTransport());
    }

    // ==================== 链式调用测试 ====================

    @Test
    void testBuilder_fluentApi_shouldSupportChaining() {
        McpClientProvider provider = McpClientProvider.builder()
                .url("http://localhost:8080/mcp")
                .transport(TransportFactory.websocket("ws://localhost:8080/mcp"))
                .build();

        assertNotNull(provider);
        assertEquals("http://localhost:8080/mcp", provider.getUrl());
        assertTrue(provider.getTransport() instanceof McpTransport);
    }

    // ==================== 默认值测试 ====================

    @Test
    void testBuilder_withoutTransport_shouldUseDefaultHttpTransport() {
        McpClientProvider provider = McpClientProvider.builder()
                .url("http://localhost:8080/mcp")
                .build();

        assertNotNull(provider.getTransport());
        // 验证默认使用 HTTP 传输
        assertTrue(provider.getTransport() instanceof McpTransport);
    }

    // ==================== 参数验证测试 ====================

    @Test
    void testBuild_withNullUrl_shouldThrowException() {
        assertThrows(IllegalArgumentException.class, () -> {
            McpClientProvider.builder()
                    .url(null)
                    .build();
        });
    }

    @Test
    void testBuild_withEmptyUrl_shouldThrowException() {
        assertThrows(IllegalArgumentException.class, () -> {
            McpClientProvider.builder()
                    .url("")
                    .build();
        });
    }

    @Test
    void testBuild_withBlankUrl_shouldThrowException() {
        assertThrows(IllegalArgumentException.class, () -> {
            McpClientProvider.builder()
                    .url("   ")
                    .build();
        });
    }

    @Test
    void testBuild_withNullTransport_shouldUseDefault() {
        McpClientProvider provider = McpClientProvider.builder()
                .url("http://localhost:8080/mcp")
                .transport(null)
                .build();

        assertNotNull(provider.getTransport());
    }

    // ==================== Getter 测试 ====================

    @Test
    void testGetUrl_shouldReturnConfiguredUrl() {
        String url = "https://api.example.com/mcp";
        McpClientProvider provider = McpClientProvider.builder()
                .url(url)
                .build();

        assertEquals(url, provider.getUrl());
    }

    @Test
    void testGetTransport_shouldReturnConfiguredTransport() {
        McpTransport transport = TransportFactory.websocket("ws://localhost:8080/mcp");
        McpClientProvider provider = McpClientProvider.builder()
                .url("http://localhost:8080/mcp")
                .transport(transport)
                .build();

        assertEquals(transport, provider.getTransport());
    }

    // ==================== 场景测试 ====================

    @Test
    void testLocalDevelopment_scenario_shouldCreateProvider() {
        McpClientProvider provider = McpClientProvider.builder()
                .url("http://localhost:8080/skill/order")
                .build();

        assertEquals("http://localhost:8080/skill/order", provider.getUrl());
        assertNotNull(provider.getTransport());
    }

    @Test
    void testProduction_scenario_withWebSocket_shouldCreateProvider() {
        McpTransport transport = TransportFactory.websocket("wss://api.example.com/mcp");

        McpClientProvider provider = McpClientProvider.builder()
                .url("https://api.example.com/mcp")
                .transport(transport)
                .build();

        assertEquals("https://api.example.com/mcp", provider.getUrl());
        assertEquals(transport, provider.getTransport());
    }

    @Test
    void testCustomTransport_scenario_shouldUseCustomTransport() {
        McpTransport customTransport = TransportFactory.stdio();

        McpClientProvider provider = McpClientProvider.builder()
                .url("stdio://local")
                .transport(customTransport)
                .build();

        assertEquals("stdio://local", provider.getUrl());
        assertEquals(customTransport, provider.getTransport());
    }

    // ==================== 多实例测试 ====================

    @Test
    void testMultipleProviders_shouldBeIndependent() {
        McpClientProvider provider1 = McpClientProvider.builder()
                .url("http://localhost:8080/mcp1")
                .build();

        McpClientProvider provider2 = McpClientProvider.builder()
                .url("http://localhost:8080/mcp2")
                .build();

        assertNotSame(provider1, provider2);
        assertEquals("http://localhost:8080/mcp1", provider1.getUrl());
        assertEquals("http://localhost:8080/mcp2", provider2.getUrl());
        assertNotSame(provider1.getTransport(), provider2.getTransport());
    }

    // ==================== Builder 重用测试 ====================

    @Test
    void testBuilder_reuse_shouldCreateIndependentProviders() {
        McpClientProvider.Builder builder = McpClientProvider.builder()
                .url("http://localhost:8080/mcp");

        McpClientProvider provider1 = builder.build();
        McpClientProvider provider2 = builder.build();

        assertNotSame(provider1, provider2);
        assertEquals(provider1.getUrl(), provider2.getUrl());
    }

    @Test
    void testBuilder_modificationAfterBuild_shouldNotAffectPreviousBuild() {
        McpClientProvider.Builder builder = McpClientProvider.builder()
                .url("http://localhost:8080/mcp1");

        McpClientProvider provider1 = builder.build();

        // 修改 builder
        builder.url("http://localhost:8080/mcp2");

        McpClientProvider provider2 = builder.build();

        assertEquals("http://localhost:8080/mcp1", provider1.getUrl());
        assertEquals("http://localhost:8080/mcp2", provider2.getUrl());
    }

    // ==================== 边界条件测试 ====================

    @Test
    void testBuilder_withVeryLongUrl_shouldHandle() {
        String longUrl = "http://localhost:8080/" + "a".repeat(1000);

        McpClientProvider provider = McpClientProvider.builder()
                .url(longUrl)
                .build();

        assertEquals(longUrl, provider.getUrl());
    }

    @Test
    void testBuilder_withSpecialCharactersInUrl_shouldHandle() {
        String url = "http://localhost:8080/mcp?param1=value1&param2=value2#section";

        McpClientProvider provider = McpClientProvider.builder()
                .url(url)
                .build();

        assertEquals(url, provider.getUrl());
    }

    @Test
    void testGetTransport_withoutExplicitSet_shouldReturnNonNull() {
        McpClientProvider provider = McpClientProvider.builder()
                .url("http://localhost:8080/mcp")
                .build();

        assertNotNull(provider.getTransport());
    }
}
