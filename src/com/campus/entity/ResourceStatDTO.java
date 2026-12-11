package com.campus.entity;

/**
 * V4.1 资源预约统计 DTO：按资源维度聚合的预约数据。
 *
 * <p>只用 Stream 的 groupingBy + counting 生成，不含任何业务判断，
 * 纯粹是「统计结果的数据载体」（DTO = Data Transfer Object）。</p>
 *
 * @author 课程设计
 * @version V4.1
 */
public class ResourceStatDTO {

    /** 资源编号 */
    private String resourceId;

    /** 资源名称 */
    private String resourceName;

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

    /** 通过率（已通过 / 总数，保留两位小数） */
    private double passRate;

    /** 无参构造。 */
    public ResourceStatDTO() {
    }

    /**
     * 全参构造。
     *
     * @param resourceId   资源编号
     * @param resourceName 资源名称
     * @param totalCount   预约总数
     * @param pendingCount 待审核数
     * @param passCount    已通过数
     * @param rejectCount  已驳回数
     * @param cancelCount  已取消数
     */
    public ResourceStatDTO(String resourceId, String resourceName, long totalCount,
                           long pendingCount, long passCount, long rejectCount, long cancelCount) {
        this.resourceId = resourceId;
        this.resourceName = resourceName;
        this.totalCount = totalCount;
        this.pendingCount = pendingCount;
        this.passCount = passCount;
        this.rejectCount = rejectCount;
        this.cancelCount = cancelCount;
        this.passRate = totalCount == 0 ? 0.0 : Math.round(passCount * 10000.0 / totalCount) / 100.0;
    }

    public String getResourceId() {
        return resourceId;
    }

    public void setResourceId(String resourceId) {
        this.resourceId = resourceId;
    }

    public String getResourceName() {
        return resourceName;
    }

    public void setResourceName(String resourceName) {
        this.resourceName = resourceName;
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
        return "【" + resourceName + "(" + resourceId + ")】总预约 " + totalCount
                + " 条｜待审核 " + pendingCount + "｜已通过 " + passCount
                + "｜已驳回 " + rejectCount + "｜已取消 " + cancelCount
                + "｜通过率 " + passRate + "%";
    }
}
