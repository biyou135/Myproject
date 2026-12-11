package com.campus.entity;

/**
 * V3.2 预约状态枚举：内置状态机规则，非法流转在类型层面就能判断。
 *
 * <p>状态机（任务 11）：</p>
 * <pre>
 * PENDING --审核通过--> PASS    --取消--> CANCEL
 * PENDING --审核驳回--> REJECT
 * PENDING --取消------> CANCEL
 * PASS    --取消------> CANCEL
 * REJECT / CANCEL 为终态，不可再流转
 * </pre>
 *
 * <p>设计原则（开闭原则）：新增状态只需扩展枚举与 {@link #canTransitTo} 的规则表，
 * 业务流程代码按「能不能流转」统一判断，不用到处写 if-else。</p>
 *
 * @author 课程设计
 * @version V3.2
 */
public enum ReserveStatus {

    /** 待审核（用户刚提交） */
    PENDING("待审核"),

    /** 已通过（管理员审核成功，资源被占用） */
    PASS("已通过"),

    /** 已驳回（管理员拒绝，需填驳回原因） */
    REJECT("已驳回"),

    /** 已取消（用户主动撤销） */
    CANCEL("已取消");

    /** 中文显示名 */
    private final String label;

    /**
     * 构造枚举项。
     *
     * @param label 中文显示名
     */
    ReserveStatus(String label) {
        this.label = label;
    }

    /**
     * 获取中文显示名。
     *
     * @return 中文名
     */
    public String getLabel() {
        return label;
    }

    /**
     * 判断当前状态能否流转到目标状态（状态机规则表）。
     *
     * @param target 目标状态
     * @return 允许流转返回 true
     */
    public boolean canTransitTo(ReserveStatus target) {
        if (target == null) {
            return false;
        }
        switch (this) {
            case PENDING:
                // 待审核：可审核通过 / 审核驳回 / 用户取消
                return target == PASS || target == REJECT || target == CANCEL;
            case PASS:
                // 已通过：只能被用户取消
                return target == CANCEL;
            case REJECT:
            case CANCEL:
                // 终态：不可再流转
                return false;
            default:
                return false;
        }
    }

    /**
     * 是否处于占用资源的有效状态（用于资源占用判断）。
     *
     * @return 占用资源返回 true
     */
    public boolean isOccupying() {
        return this == PASS;
    }

    /**
     * 把用户输入解析成状态枚举，支持「枚举名」「中文名」「序号」三种写法。
     *
     * @param text 用户输入
     * @return 状态枚举；输入非法返回 null
     */
    public static ReserveStatus parse(String text) {
        if (text == null) {
            return null;
        }
        String value = text.trim();
        for (ReserveStatus status : values()) {
            if (status.name().equalsIgnoreCase(value) || status.label.equals(value)) {
                return status;
            }
        }
        for (int i = 0; i < values().length; i++) {
            if (String.valueOf(i + 1).equals(value)) {
                return values()[i];
            }
        }
        return null;
    }

    /**
     * 输出「待审核(PENDING)」这种便于阅读的形式。
     *
     * @return 展示文本
     */
    @Override
    public String toString() {
        return label + "(" + name() + ")";
    }
}
