package com.campus.controller;

import com.campus.common.Result;
import com.campus.entity.ReserveRecord;
import com.campus.entity.ResourceStatDTO;
import com.campus.entity.UserStatDTO;
import com.campus.entity.User;
import com.campus.enums.ReserveStatus;
import com.campus.service.ReserveRecordService;

import java.util.List;
import java.util.Map;

/**
 * V4.0 预约控制器。
 *
 * @author 课程设计
 * @version V4.0
 */
public class ReserveController extends ControllerSupport {

    /** 预约业务（单例） */
    private final ReserveRecordService reserveService = ReserveRecordService.getInstance();

    /** 日志切面（单例） */
    private final com.campus.common.aspect.LogAspect logAspect =
            com.campus.common.aspect.LogAspect.getInstance();

    /**
     * 加载预约记录。
     *
     * @return 加载到的记录数量
     */
    public int load() {
        return reserveService.load();
    }

    /**
     * 提交预约。
     *
     * @param student    申请人
     * @param resourceId 资源编号
     * @param startText  开始时间
     * @param endText    结束时间
     * @param remark     备注
     * @return 新建的预约记录
     */
    public Result<ReserveRecord> submit(User student, String resourceId, String startText,
                                        String endText, String remark) {
        return execute(() -> logAspect.invoke(reserveService, "submit", student,
                student, resourceId, startText, endText, remark));
    }

    /**
     * 我的预约。
     *
     * @param student 当前学生
     * @return 预约列表
     */
    public Result<List<ReserveRecord>> listMine(User student) {
        return execute(() -> reserveService.listMine(student));
    }

    /**
     * 取消预约。
     *
     * @param student  当前学生
     * @param recordId 记录编号
     * @return 取消后的记录
     */
    public Result<ReserveRecord> cancel(User student, String recordId) {
        return execute(() -> logAspect.invoke(reserveService, "cancel", student, student, recordId));
    }

    /**
     * 全部预约。
     *
     * @param admin 操作人
     * @return 预约列表
     */
    public Result<List<ReserveRecord>> listAll(User admin) {
        return execute(() -> reserveService.listAll(admin));
    }

    /**
     * 待审核预约。
     *
     * @param admin 操作人
     * @return 待审核列表
     */
    public Result<List<ReserveRecord>> listPending(User admin) {
        return execute(() -> reserveService.listPending(admin));
    }

    /**
     * 按编号查询预约。
     *
     * @param recordId 记录编号
     * @return 查询结果
     */
    public Result<ReserveRecord> findById(String recordId) {
        return execute(() -> reserveService.findById(recordId));
    }

    /**
     * 审核通过。
     *
     * @param admin    操作人
     * @param recordId 记录编号
     * @return 审核后的记录
     */
    public Result<ReserveRecord> auditPass(User admin, String recordId) {
        return execute(() -> logAspect.invoke(reserveService, "auditPass", admin, admin, recordId));
    }

    /**
     * 审核驳回。
     *
     * @param admin    操作人
     * @param recordId 记录编号
     * @param reason   驳回原因
     * @return 审核后的记录
     */
    public Result<ReserveRecord> auditReject(User admin, String recordId, String reason) {
        return execute(() -> logAspect.invoke(reserveService, "auditReject", admin,
                admin, recordId, reason));
    }

    /**
     * 并发压测（V5.0）。
     *
     * @param admin       操作人
     * @param resourceId  资源编号
     * @param threadCount 并发线程数
     * @return 压测结果
     */
    public Result<String> stressTest(User admin, String resourceId, int threadCount) {
        return execute(() -> reserveService.stressTest(admin, resourceId, threadCount));
    }

    /**
     * 预约条件查询。
     *
     * @param admin      操作人
     * @param resourceId 资源编号
     * @param applicant  申请人
     * @param statusText 状态文本
     * @return 查询结果
     */
    public Result<List<ReserveRecord>> query(User admin, String resourceId,
                                             String applicant, String statusText) {
        return execute(() -> reserveService.query(admin, resourceId, applicant, statusText));
    }

    // ================================================== Stream 统计（V4.1）

    /**
     * 按资源分组统计预约情况。
     *
     * @param admin 操作人
     * @return 统计结果
     */
    public Result<List<ResourceStatDTO>> statByResource(User admin) {
        return execute(() -> reserveService.statByResource(admin));
    }

    /**
     * 热门资源排行 TopN。
     *
     * @param admin 操作人
     * @param topN  取前几名
     * @return 排行结果
     */
    public Result<List<ResourceStatDTO>> hotResources(User admin, int topN) {
        return execute(() -> reserveService.hotResources(admin, topN));
    }

    /**
     * 按用户分组统计预约情况。
     *
     * @param admin 操作人
     * @return 统计结果
     */
    public Result<List<UserStatDTO>> statByUser(User admin) {
        return execute(() -> reserveService.statByUser(admin));
    }

    /**
     * 全局预约状态汇总。
     *
     * @param admin 操作人
     * @return 状态 → 数量
     */
    public Result<Map<ReserveStatus, Long>> statusSummary(User admin) {
        return execute(() -> reserveService.statusSummary(admin));
    }
}
