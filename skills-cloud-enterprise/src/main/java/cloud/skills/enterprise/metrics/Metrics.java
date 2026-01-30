package cloud.skills.enterprise.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * 指标收集器 - 基于 Micrometer 的监控指标
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public class Metrics {

    private static final ConcurrentHashMap<String, Metrics> INSTANCES = new ConcurrentHashMap<>();

    private final MeterRegistry registry;
    private final String skillId;
    private final Counter skillActivatedCounter;
    private final Counter toolExecutedCounter;
    private final Counter toolErrorCounter;
    private final Timer executionTimer;

    private Metrics(MeterRegistry registry, String skillId) {
        this.registry = registry;
        this.skillId = skillId;
        this.skillActivatedCounter = Counter.builder("skill.activated")
                .tag("skill_id", skillId)
                .register(registry);
        this.toolExecutedCounter = Counter.builder("tool.executed")
                .tag("skill_id", skillId)
                .register(registry);
        this.toolErrorCounter = Counter.builder("tool.error")
                .tag("skill_id", skillId)
                .register(registry);
        this.executionTimer = Timer.builder("skill.execution")
                .tag("skill_id", skillId)
                .register(registry);
    }

    public static Metrics get(MeterRegistry registry, String skillId) {
        return INSTANCES.computeIfAbsent(skillId, id -> new Metrics(registry, id));
    }

    public void recordSkillActivated() {
        skillActivatedCounter.increment();
    }

    public void recordToolExecuted(String toolName) {
        if (toolName == null || toolName.isBlank()) {
            toolName = "unknown";
        }
        Counter.builder("tool.executed")
                .tag("skill_id", skillId)
                .tag("tool_name", toolName)
                .register(registry)
                .increment();
    }

    public void recordToolError(String toolName, String errorType) {
        if (toolName == null || toolName.isBlank()) {
            toolName = "unknown";
        }
        if (errorType == null || errorType.isBlank()) {
            errorType = "unknown";
        }
        Counter.builder("tool.error")
                .tag("skill_id", skillId)
                .tag("tool_name", toolName)
                .tag("error_type", errorType)
                .register(registry)
                .increment();
    }

    public Timer.Sample startExecution() {
        return Timer.start(registry);
    }

    public void recordExecution(Timer.Sample sample) {
        sample.stop(executionTimer);
    }

    public long recordExecution(Runnable runnable) {
        long start = System.nanoTime();
        try {
            runnable.run();
            return System.nanoTime() - start;
        } finally {
            executionTimer.record(System.nanoTime() - start, TimeUnit.NANOSECONDS);
        }
    }
}
