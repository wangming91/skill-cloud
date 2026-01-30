package cloud.skills.enterprise.tracing;

import java.util.concurrent.ConcurrentHashMap;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;

/**
 * 分布式追踪 - 基于 OpenTelemetry
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public class Tracing {

    private static final ConcurrentHashMap<String, Tracing> TRACERS = new ConcurrentHashMap<>();

    private final Tracer tracer;
    private final String skillId;

    private Tracing(Tracer tracer, String skillId) {
        this.tracer = tracer;
        this.skillId = skillId;
    }

    public static Tracing get(Tracer tracer, String skillId) {
        return TRACERS.computeIfAbsent(skillId, id -> new Tracing(tracer, id));
    }

    /**
     * 创建一个 Span 并执行操作
     */
    public void withSpan(String spanName, Runnable runnable) {
        Span span = tracer.spanBuilder(spanName)
                .setAttribute("skill_id", skillId)
                .startSpan();

        try (Scope scope = span.makeCurrent()) {
            runnable.run();
            span.setStatus(StatusCode.OK);
        } catch (Exception e) {
            span.recordException(e);
            span.setStatus(StatusCode.ERROR, e.getMessage());
            throw e;
        } finally {
            span.end();
        }
    }

    /**
     * 创建一个 Span 并执行操作，返回结果
     */
    public <T> T withSpan(String spanName, ThrowingSupplier<T> supplier) {
        Span span = tracer.spanBuilder(spanName)
                .setAttribute("skill_id", skillId)
                .startSpan();

        try (Scope scope = span.makeCurrent()) {
            T result = supplier.get();
            span.setStatus(StatusCode.OK);
            return result;
        } catch (NullPointerException e) {
            // NPE 是编程错误，直接抛出不包装
            span.recordException(e);
            span.setStatus(StatusCode.ERROR, e.getMessage());
            throw e;
        } catch (Exception e) {
            span.recordException(e);
            span.setStatus(StatusCode.ERROR, e.getMessage());
            throw new RuntimeException(e);
        } finally {
            span.end();
        }
    }

    /**
     * 获取当前 Trace ID
     * 如果没有活跃的 Span，返回 null
     */
    public static String getCurrentTraceId() {
        Span span = Span.current();
        if (span == null || !span.getSpanContext().isValid()) {
            return null;
        }
        return span.getSpanContext().getTraceId();
    }

    /**
     * 获取当前 Span ID
     * 如果没有活跃的 Span，返回 null
     */
    public static String getCurrentSpanId() {
        Span span = Span.current();
        if (span == null || !span.getSpanContext().isValid()) {
            return null;
        }
        return span.getSpanContext().getSpanId();
    }

    @FunctionalInterface
    public interface ThrowingSupplier<T> {
        T get() throws Exception;
    }

    /**
     * 清理缓存的 Tracer 实例（主要用于测试）
     */
    public static void clear() {
        TRACERS.clear();
    }
}
