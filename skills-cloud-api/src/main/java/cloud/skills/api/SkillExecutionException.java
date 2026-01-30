package cloud.skills.api;

/**
 * Skill 执行异常
 *
 * <p>当 Skill 执行过程中发生错误时抛出此异常。
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public class SkillExecutionException extends Exception {

    private final String skillId;

    public SkillExecutionException(String skillId, String message) {
        super(message);
        this.skillId = skillId;
    }

    public SkillExecutionException(String skillId, String message, Throwable cause) {
        super(message, cause);
        this.skillId = skillId;
    }

    /**
     * 获取出错的 Skill ID
     */
    public String getSkillId() {
        return skillId;
    }
}
