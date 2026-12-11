package com.campus.entity;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * V4.2 操作日志实体：由切面自动写入，记录「谁在什么时候调用了什么、结果如何、耗时多久」。
 *
 * @author 课程设计
 * @version V4.2
 */
public class OperationLogRecord {

    /** 时间格式化器 */
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 日志编号，形如 L001 */
    private String logId;

    /** 操作人账号 */
    private String operatorUsername;

    /** 操作类型（来自注解） */
    private String operationType;

    /** 操作描述（来自注解） */
    private String description;

    /** 被调用的方法名 */
    private String methodName;

    /** 实际参数（已做逗号替换与截断） */
    private String params;

    /** 是否成功 */
    private boolean success;

    /** 失败原因（成功时为空串） */
    private String errorMsg;

    /** 操作时间 */
    private LocalDateTime operateTime;

    /** 耗时（毫秒） */
    private long costMillis;

    /** 无参构造。 */
    public OperationLogRecord() {
    }

    /**
     * 全参构造。
     *
     * @param logId           日志编号
     * @param operatorUsername 操作人
     * @param operationType   操作类型
     * @param description     描述
     * @param methodName      方法名
     * @param params          参数
     * @param success         是否成功
     * @param errorMsg        失败原因
     * @param operateTime     操作时间
     * @param costMillis      耗时
     */
    public OperationLogRecord(String logId, String operatorUsername, String operationType,
                              String description, String methodName, String params, boolean success,
                              String errorMsg, LocalDateTime operateTime, long costMillis) {
        this.logId = logId;
        this.operatorUsername = operatorUsername;
        this.operationType = operationType;
        this.description = description;
        this.methodName = methodName;
        this.params = params;
        this.success = success;
        this.errorMsg = errorMsg;
        this.operateTime = operateTime;
        this.costMillis = costMillis;
    }

    public String getLogId() {
        return logId;
    }

    public void setLogId(String logId) {
        this.logId = logId;
    }

    public String getOperatorUsername() {
        return operatorUsername;
    }

    public void setOperatorUsername(String operatorUsername) {
        this.operatorUsername = operatorUsername;
    }

    public String getOperationType() {
        return operationType;
    }

    public void setOperationType(String operationType) {
        this.operationType = operationType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getMethodName() {
        return methodName;
    }

    public void setMethodName(String methodName) {
        this.methodName = methodName;
    }

    public String getParams() {
        return params;
    }

    public void setParams(String params) {
        this.params = params;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getErrorMsg() {
        return errorMsg;
    }

    public void setErrorMsg(String errorMsg) {
        this.errorMsg = errorMsg;
    }

    public LocalDateTime getOperateTime() {
        return operateTime;
    }

    public void setOperateTime(LocalDateTime operateTime) {
        this.operateTime = operateTime;
    }

    public long getCostMillis() {
        return costMillis;
    }

    public void setCostMillis(long costMillis) {
        this.costMillis = costMillis;
    }

    /**
     * 输出一行日志。
     *
     * @return 日志文本
     */
    @Override
    public String toString() {
        String time = operateTime == null ? "未知" : operateTime.format(FORMATTER);
        return "OperationLog{" + logId + ", " + time + ", 操作人='" + operatorUsername
                + "', 类型=" + operationType + ", 方法=" + methodName + "(), "
                + (success ? "结果=成功" : "结果=失败(" + errorMsg + ")")
                + ", 参数='" + params + "', 耗时=" + costMillis + "ms}";
    }
}
