package cloud.skills.core;

import cloud.skills.api.Skill;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Skill 注册表
 *
 * <p>管理所有已注册的 Skill，提供查询和发现功能。
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public class SkillRegistry {

    private static final Logger log = LoggerFactory.getLogger(SkillRegistry.class);

    private final Map<String, Skill> skillsById = new ConcurrentHashMap<>();
    private final Map<String, List<Skill>> skillsByCategory = new ConcurrentHashMap<>();

    /**
     * 注册 Skill
     */
    public void register(Skill skill) {
        Objects.requireNonNull(skill, "skill cannot be null");
        Objects.requireNonNull(skill.getId(), "skill.id cannot be null");

        if (skillsById.containsKey(skill.getId())) {
            throw new IllegalArgumentException("Skill already registered: " + skill.getId());
        }

        skillsById.put(skill.getId(), skill);
        log.info("Registered skill: {} - {}", skill.getId(), skill.getDescription());
    }

    /**
     * 注销 Skill
     */
    public boolean unregister(String skillId) {
        if (skillId == null) {
            return false;
        }
        Skill removed = skillsById.remove(skillId);
        if (removed != null) {
            // 从分类中移除
            skillsByCategory.values().forEach(list -> list.removeIf(s -> s.getId().equals(skillId)));
            log.info("Unregistered skill: {}", skillId);
            return true;
        }
        return false;
    }

    /**
     * 获取指定 Skill
     */
    public Optional<Skill> get(String skillId) {
        if (skillId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(skillsById.get(skillId));
    }

    /**
     * 获取所有 Skill
     */
    public Collection<Skill> getAll() {
        return Collections.unmodifiableCollection(skillsById.values());
    }

    /**
     * 按 ID 模式查找 Skill
     */
    public List<Skill> findByPattern(String pattern) {
        if (pattern == null) {
            return List.of();
        }
        try {
            return skillsById.values().stream()
                    .filter(skill -> skill.getId().matches(pattern))
                    .toList();
        } catch (java.util.regex.PatternSyntaxException e) {
            log.warn("Invalid regex pattern: {}", pattern);
            return List.of();
        }
    }

    /**
     * 检查 Skill 是否已注册
     */
    public boolean contains(String skillId) {
        if (skillId == null) {
            return false;
        }
        return skillsById.containsKey(skillId);
    }

    /**
     * 获取已注册 Skill 的数量
     */
    public int size() {
        return skillsById.size();
    }

    /**
     * 清空所有 Skill
     */
    public void clear() {
        skillsById.clear();
        skillsByCategory.clear();
    }
}
