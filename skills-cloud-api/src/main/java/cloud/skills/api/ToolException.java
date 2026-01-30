package cloud.skills.api;

/**
 * Tool 执行异常
 *
 * <p>当 Tool 执行过程中发生错误时抛出此异常。
 * 框架会将异常信息转换为合适的错误消息返回给 LLM。
 *
 * @author Skills Cloud Framework
 * @since 1.0.0
 */
public class ToolException extends Exception {

    private final String errorCode;

    public ToolException(String message) {
        super(message);
        this.errorCode = "UNKNOWN_ERROR";
    }

    public ToolException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = "UNKNOWN_ERROR";
    }

    public ToolException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ToolException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    /**
     * 获取错误代码
     *
     * <p>标准错误代码：
     * <ul>
     *   <li>UNKNOWN_ERROR - 未知错误</li>
     *   <li>INVALID_ARGUMENT - 参数无效</li>
     *   <li>NOT_FOUND - 资源不存在</li>
     *   <li>PERMISSION_DENIED - 权限不足</li>
     *   <li>TIMEOUT - 执行超时</li>
     *   <li>RATE_LIMITED - 调用频率限制</li>
     * </ul>
     *
     * @return 错误代码
     */
    public String getErrorCode() {
        return errorCode;
    }
}
