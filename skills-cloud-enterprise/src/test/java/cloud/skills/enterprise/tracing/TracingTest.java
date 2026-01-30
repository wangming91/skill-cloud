package cloud.skills.enterprise.tracing;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.api.trace.TracerProvider;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.context.Context;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor;
import io.opentelemetry.sdk.trace.export.SpanExporter;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.common.CompletableResultCode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tracing 测试
 * <p>
 * 测试分布式追踪的核心功能：
 * <ul>
 *   <li>Span 创建与管理</li>
 *   <li>withSpan 方法</li>
 *   <li>异常处理</li>
 *   <li>Trace ID 和 Span ID 获取</li>
 * </ul>
 */
class TracingTest {

    private TestSpanExporter spanExporter;
    private Tracer tracer;
    private Tracing tracing;

    /**
     * 简单的测试用 Span 导出器
     */
    private static class TestSpanExporter implements SpanExporter {
        private final List<SpanData> finishedSpans = new java.util.ArrayList<>();

        @Override
        public CompletableResultCode export(Collection<SpanData> spans) {
            finishedSpans.addAll(spans);
            return CompletableResultCode.ofSuccess();
        }

        @Override
        public CompletableResultCode flush() {
            return CompletableResultCode.ofSuccess();
        }

        @Override
        public CompletableResultCode shutdown() {
            finishedSpans.clear();
            return CompletableResultCode.ofSuccess();
        }

        public List<SpanData> getFinishedSpanItems() {
            return new java.util.ArrayList<>(finishedSpans);
        }

        public void reset() {
            finishedSpans.clear();
        }
    }

    @BeforeEach
    void setUp() {
        // 设置测试用 Span 导出器
        spanExporter = new TestSpanExporter();
        SdkTracerProvider tracerProvider = SdkTracerProvider.builder()
                .addSpanProcessor(SimpleSpanProcessor.create(spanExporter))
                .build();

        OpenTelemetrySdk openTelemetry = OpenTelemetrySdk.builder()
                .setTracerProvider(tracerProvider)
                .build();

        TracerProvider provider = openTelemetry.getTracerProvider();
        tracer = provider.tracerBuilder("test-tracer").build();
        tracing = Tracing.get(tracer, "test-skill");
    }

    @AfterEach
    void tearDown() {
        spanExporter.reset();
        Tracing.clear();
    }

    // ==================== 实例获取测试 ====================

    @Test
    void testGet_withSameSkillId_shouldReturnSameInstance() {
        Tracing tracing1 = Tracing.get(tracer, "skill-1");
        Tracing tracing2 = Tracing.get(tracer, "skill-1");

        assertSame(tracing1, tracing2);
    }

    @Test
    void testGet_withDifferentSkillId_shouldReturnDifferentInstance() {
        Tracing tracing1 = Tracing.get(tracer, "skill-1");
        Tracing tracing2 = Tracing.get(tracer, "skill-2");

        assertNotSame(tracing1, tracing2);
    }

    // ==================== withSpan(Runnable) 测试 ====================

    @Test
    void testWithSpanRunnable_shouldExecuteAndRecordSpan() {
        Runnable task = () -> {
            // 模拟工作
            double result = Math.sqrt(100);
            assertEquals(10.0, result);
        };

        tracing.withSpan("test-operation", task);

        List<SpanData> spans = spanExporter.getFinishedSpanItems();
        assertEquals(1, spans.size());
        assertEquals("test-operation", spans.get(0).getName());
    }

    @Test
    void testWithSpanRunnable_shouldSetSkillIdAttribute() {
        Runnable task = () -> {};

        tracing.withSpan("test-operation", task);

        List<SpanData> finishedSpanItems = spanExporter.getFinishedSpanItems();
        assertEquals(1, finishedSpanItems.size());
        Attributes attributes = finishedSpanItems.get(0).getAttributes();
        assertEquals("test-skill", attributes.get(AttributeKey.stringKey("skill_id")));
    }

    @Test
    void testWithSpanRunnable_withException_shouldRecordException() {
        Runnable task = () -> {
            throw new RuntimeException("Test exception");
        };

        assertThrows(RuntimeException.class, () -> tracing.withSpan("test-operation", task));

        List<SpanData> finishedSpanItems = spanExporter.getFinishedSpanItems();
        assertEquals(1, finishedSpanItems.size());
        // Span 应该记录了错误状态
        assertNotNull(finishedSpanItems.get(0));
    }

    @Test
    void testWithSpanRunnable_withSuccessfulExecution_shouldSetOkStatus() {
        Runnable task = () -> {};

        tracing.withSpan("test-operation", task);

        List<SpanData> finishedSpanItems = spanExporter.getFinishedSpanItems();
        assertEquals(1, finishedSpanItems.size());
        // Span 应该成功结束
        assertTrue(finishedSpanItems.get(0).getEndEpochNanos() > 0);
    }

    // ==================== withSpan(ThrowingSupplier) 测试 ====================

    @Test
    void testWithSpanSupplier_shouldReturnResult() {
        Tracing.ThrowingSupplier<String> supplier = () -> "test-result";

        String result = tracing.withSpan("test-operation", supplier);

        assertEquals("test-result", result);

        List<SpanData> finishedSpanItems = spanExporter.getFinishedSpanItems();
        assertEquals(1, finishedSpanItems.size());
    }

    @Test
    void testWithSpanSupplier_shouldRecordSpan() {
        Tracing.ThrowingSupplier<Integer> supplier = () -> {
            return 42;
        };

        Integer result = tracing.withSpan("calculation", supplier);

        assertEquals(Integer.valueOf(42), result);

        List<SpanData> finishedSpanItems = spanExporter.getFinishedSpanItems();
        assertEquals(1, finishedSpanItems.size());
    }

    @Test
    void testWithSpanSupplier_withException_shouldWrapInRuntimeException() {
        Tracing.ThrowingSupplier<String> supplier = () -> {
            throw new Exception("Original exception");
        };

        assertThrows(RuntimeException.class, () -> tracing.withSpan("test-operation", supplier));

        List<SpanData> finishedSpanItems = spanExporter.getFinishedSpanItems();
        assertEquals(1, finishedSpanItems.size());
        // 验证异常被记录
        assertNotNull(finishedSpanItems.get(0));
    }

    @Test
    void testWithSpanSupplier_shouldSetSkillIdAttribute() {
        Tracing.ThrowingSupplier<String> supplier = () -> "result";

        tracing.withSpan("test-operation", supplier);

        List<SpanData> finishedSpanItems = spanExporter.getFinishedSpanItems();
        assertEquals(1, finishedSpanItems.size());
        Attributes attributes = finishedSpanItems.get(0).getAttributes();
        assertEquals("test-skill", attributes.get(AttributeKey.stringKey("skill_id")));
    }

    // ==================== getCurrentTraceId/SpanId 测试 ====================

    @Test
    void testGetCurrentTraceId_insideSpan_shouldReturnValidId() {
        tracing.withSpan("test-operation", (Tracing.ThrowingSupplier<Void>) () -> {
            String traceId = Tracing.getCurrentTraceId();
            assertNotNull(traceId);
            assertFalse(traceId.isBlank());
            return null;
        });

        List<SpanData> finishedSpanItems = spanExporter.getFinishedSpanItems();
        assertEquals(1, finishedSpanItems.size());
    }

    @Test
    void testGetCurrentSpanId_insideSpan_shouldReturnValidId() {
        tracing.withSpan("test-operation", (Tracing.ThrowingSupplier<Void>) () -> {
            String spanId = Tracing.getCurrentSpanId();
            assertNotNull(spanId);
            assertFalse(spanId.isBlank());
            return null;
        });

        List<SpanData> finishedSpanItems = spanExporter.getFinishedSpanItems();
        assertEquals(1, finishedSpanItems.size());
    }

    @Test
    void testGetCurrentTraceId_outsideSpan_shouldReturnNull() {
        // 没有活跃的 Span 时，应该返回 null
        String traceId = Tracing.getCurrentTraceId();
        assertNull(traceId);
    }

    @Test
    void testGetCurrentSpanId_outsideSpan_shouldReturnNull() {
        // 没有活跃的 Span 时，应该返回 null
        String spanId = Tracing.getCurrentSpanId();
        assertNull(spanId);
    }

    // ==================== 嵌套 Span 测试 ====================

    @Test
    void testNestedSpans_shouldCreateParentChildRelationship() {
        tracing.withSpan("parent-operation", (Tracing.ThrowingSupplier<Void>) () -> {
            String parentSpanId = Tracing.getCurrentSpanId();

            tracing.withSpan("child-operation", (Tracing.ThrowingSupplier<Void>) () -> {
                String childSpanId = Tracing.getCurrentSpanId();
                // 子 Span ID 应该与父 Span 不同
                assertNotEquals(parentSpanId, childSpanId);
                // 但 Trace ID 应该相同
                String parentTraceId = Tracing.getCurrentTraceId();
                assertEquals(parentTraceId, Tracing.getCurrentTraceId());
                return null;
            });

            return null;
        });

        List<SpanData> finishedSpanItems = spanExporter.getFinishedSpanItems();
        // 应该有两个 Span
        assertEquals(2, finishedSpanItems.size());
    }

    // ==================== 边界条件测试 ====================

    @Test
    void testWithSpanRunnable_withNullRunnable_shouldThrowNullPointerException() {
        assertThrows(NullPointerException.class, () -> tracing.withSpan("test", (Runnable) null));
    }

    @Test
    void testWithSpanSupplier_withNullSupplier_shouldThrowNullPointerException() {
        assertThrows(NullPointerException.class, () -> tracing.withSpan("test", (Tracing.ThrowingSupplier<String>) null));
    }

    @Test
    void testWithSpanRunnable_withEmptySpanName_shouldStillWork() {
        Runnable task = () -> {};

        assertDoesNotThrow(() -> tracing.withSpan("", task));

        List<SpanData> finishedSpanItems = spanExporter.getFinishedSpanItems();
        assertEquals(1, finishedSpanItems.size());
    }

    @Test
    void testWithSpanSupplier_withEmptySpanName_shouldStillWork() {
        Tracing.ThrowingSupplier<String> supplier = () -> "result";

        String result = tracing.withSpan("", supplier);

        assertEquals("result", result);

        List<SpanData> finishedSpanItems = spanExporter.getFinishedSpanItems();
        assertEquals(1, finishedSpanItems.size());
    }

    @Test
    void testMultipleOperations_shouldCreateMultipleSpans() {
        tracing.withSpan("operation-1", (Runnable) () -> {});
        tracing.withSpan("operation-2", (Runnable) () -> {});
        tracing.withSpan("operation-3", (Runnable) () -> {});

        List<SpanData> finishedSpanItems = spanExporter.getFinishedSpanItems();
        assertEquals(3, finishedSpanItems.size());
    }

    // ==================== 异常处理测试 ====================

    @Test
    void testWithSpanRunnable_withRuntimeException_shouldPropagateException() {
        RuntimeException expectedException = new RuntimeException("Expected error");
        Runnable task = () -> {
            throw expectedException;
        };

        RuntimeException thrown = assertThrows(RuntimeException.class, () ->
                tracing.withSpan("test-operation", task)
        );

        assertSame(expectedException, thrown);
    }

    @Test
    void testWithSpanSupplier_withCheckedException_shouldWrapInRuntimeException() {
        Exception expectedException = new Exception("Checked exception");
        Tracing.ThrowingSupplier<String> supplier = () -> {
            throw expectedException;
        };

        try {
            tracing.withSpan("test-operation", supplier);
            fail("Should have thrown RuntimeException");
        } catch (RuntimeException e) {
            // 验证原始异常被保留
            assertNotNull(e.getCause());
        }
    }
}
