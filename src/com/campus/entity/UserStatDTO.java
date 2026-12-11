package com.campus.entity;

/**
 * V4.1 用户预约统计 DTO：按用户维度聚合的预约数据。
 *
 * @author 课程设计
 * @version V4.1
 */
public class UserStatDTO {

    /** 用户名 */
    private String username;

    /** 预约总数 */
    private long totalCount;

    /** 待审核数 */
    private long pendingCount;

    /** 已通过数 */
    private long passCount;

    /** 已驳回数 */
    private long rejectCount;

    /** 已取消数 */
    private long cancelCount;

    /** 通过率 */
    private double passRate;

    /** 无参构造。 */
    public UserStatDTO() {
    }

    /**
     * 全参构造。
     *
     * @param username     用户名
     * @param totalCount   预约总数
     * @param pendingCount 待审核数
     * @param passCount    已通过数
     * @param rejectCount  已驳回数
     * @param cancelCount  已取消数
     */
    public UserStatDTO(String username, long totalCount, long pendingCount,
                       long passCount, long rejectCount, long cancelCount) {
        this.username = username;
        this.totalCount = totalCount;
        this.pendingCount = pendingCount;
        this.passCount = passCount;
        this.rejectCount = rejectCount;
        this.cancelCount = cancelCount;
        this.passRate = totalCount == 0 ? 0.0 : Math.round(passCount * 10000.0 / totalCount) / 100.0;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public long getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(long totalCount) {
        this.totalCount = totalCount;
    }

    public long getPendingCount() {
        return pendingCount;
    }

    public void setPendingCount(long pendingCount) {
        this.pendingCount = pendingCount;
    }

    public long getPassCount() {
        return passCount;
    }

    public void setPassCount(long passCount) {
        this.passCount = passCount;
    }

    public long getRejectCount() {
        return rejectCount;
    }

    public void setRejectCount(long rejectCount) {
        this.rejectCount = rejectCount;
    }

    public long getCancelCount() {
        return cancelCount;
    }

    public void setCancelCount(long cancelCount) {
        this.cancelCount = cancelCount;
    }

    public double getPassRate() {
        return passRate;
    }

    public void setPassRate(double passRate) {
        this.passRate = passRate;
    }

    /**
     * 输出一行统计信息。
     *
     * @return 统计文本
     */
    @Override
    public String toString() {
        return "用户【" + username + "】总预约 " + totalCount + " 条｜待审核 " + pendingCount
                + "｜已通过 " + passCount + "｜已驳回 " + rejectCount
                + "｜已取消 " + cancelCount + "｜通过率 " + passRate + "%";
    }
}
