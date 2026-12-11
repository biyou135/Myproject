package com.campus.service;

import com.campus.dao.ReserveRecordDao;
import com.campus.entity.CampusResource;
import com.campus.entity.ReserveRecord;
import com.campus.entity.ReserveStatus;
import com.campus.entity.ResourceStatus;
import com.campus.entity.User;
import com.campus.exception.ParamEmptyException;
import com.campus.exception.PermissionDeniedException;
import com.campus.exception.ReserveStatusException;
import com.campus.exception.ReserveTimeConflictException;
import com.campus.exception.ResourceUnavailableException;
import com.campus.utils.Result;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * V3.1 预约业务层：提交、查询、取消、审核与资源状态联动。
 *
 * <p>设计原则（迪米特法则）：预约业务只通过 resourceId 与资源业务交互，
 * 资源状态变化统一调用 {@link ResourceService#changeStatus}，不直接改资源对象。</p>
 *
 * @author 课程设计
 * @version V3.1
 */
public class ReserveRecordService {

    /** 记录编号前缀 */
    private static final String ID_PREFIX = "A";

    /** 展示与存储用的时间格式 */
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 用户输入时间的格式 */
    private static final String INPUT_PATTERN = "yyyy-MM-dd HH:mm";

    /** 排序规则：按记录编号升序 */
    private static final Comparator<ReserveRecord> BY_ID = Comparator.comparing(ReserveRecord::getRecordId);

    /** 预约记录数据访问对象 */
    private final ReserveRecordDao reserveRecordDao;

    /** 资源业务对象（状态联动） */
    private final ResourceService resourceService;

    /** 内存中的预约记录集合 */
    private final List<ReserveRecord> records = new ArrayList<ReserveRecord>();

    /** 使用默认依赖构造。 */
    public ReserveRecordService() {
        this(new ReserveRecordDao(), new ResourceService());
    }

    /**
     * 构造业务层。
     *
     * @param reserveRecordDao 预约记录 DAO
     * @param resourceService  资源业务对象
     */
    public ReserveRecordService(ReserveRecordDao reserveRecordDao, ResourceService resourceService) {
        this.reserveRecordDao = reserveRecordDao;
        this.resourceService = resourceService;
    }

    /**
     * 启动时加载预约记录。
     *
     * @return 加载到的记录数量
     */
    public int load() {
        records.clear();
        records.addAll(reserveRecordDao.findAll());
        return records.size();
    }

    /**
     * 提交预约申请。
     *
     * @param student    申请人
     * @param resourceId 资源编号
     * @param startText  开始时间文本
     * @param endText    结束时间文本
     * @param remark     备注
     * @return 新建的预约记录
     */
    public Result<ReserveRecord> submit(User student, String resourceId,
                                        String startText, String endText, String remark) {
        requireStudent(student, "提交预约申请");
        String id = requireText(resourceId, "资源编号");

        Result<CampusResource> resourceResult = resourceService.findById(id);
        if (!resourceResult.isSuccess()) {
            throw new ResourceUnavailableException(id);
        }
        CampusResource resource = resourceResult.getData();
        if (!resource.isAvailable()) {
            throw new ResourceUnavailableException(id, resource.getStatus().getLabel());
        }

        LocalDateTime start = parseTime(startText, "预约开始时间");
        LocalDateTime end = parseTime(endText, "预约结束时间");
        if (!start.isBefore(end)) {
            throw ParamEmptyException.illegal("预约开始时间必须早于结束时间。");
        }
        if (end.isBefore(LocalDateTime.now())) {
            throw ParamEmptyException.illegal("预约结束时间不能早于当前时间。");
        }
        checkConflict(id, start, end);

        ReserveRecord record = new ReserveRecord(nextId(), id, student.getUsername(), LocalDateTime.now(),
                start, end, ReserveStatus.PENDING, remark == null ? "" : remark.trim());
        records.add(record);
        reserveRecordDao.saveAll(records);
        return Result.success("预约申请已提交，状态为待审核，请等待管理员审核。", record);
    }

    /**
     * 查询我的预约。
     *
     * @param student 当前学生
     * @return 预约列表
     */
    public Result<List<ReserveRecord>> listMine(User student) {
        List<ReserveRecord> mine = records.stream()
                .filter(record -> record.getApplicantUsername().equals(student.getUsername()))
                .sorted(BY_ID)
                .collect(Collectors.toList());
        if (mine.isEmpty()) {
            return Result.fail("你还没有任何预约记录。");
        }
        return Result.success("你共有 " + mine.size() + " 条预约记录。", mine);
    }

    /**
     * 取消预约：仅「待审核」或「已通过」可取消。
     *
     * @param student  当前学生
     * @param recordId 记录编号
     * @return 取消后的记录
     */
    public Result<ReserveRecord> cancel(User student, String recordId) {
        requireStudent(student, "取消预约");
        Result<ReserveRecord> findResult = findById(recordId);
        if (!findResult.isSuccess()) {
            return findResult;
        }
        ReserveRecord record = findResult.getData();
        if (!record.getApplicantUsername().equals(student.getUsername())) {
            throw new PermissionDeniedException("取消他人的预约", student.getRoleName());
        }
        boolean cancelable = ReserveStatus.PENDING.equals(record.getStatus())
                || ReserveStatus.PASS.equals(record.getStatus());
        if (!cancelable) {
            throw new ReserveStatusException("取消", record.getStatus().getLabel());
        }
        boolean wasPass = ReserveStatus.PASS.equals(record.getStatus());
        record.setStatus(ReserveStatus.CANCEL);
        if (wasPass) {
            resourceService.changeStatus(record.getResourceId(), ResourceStatus.AVAILABLE);
        }
        reserveRecordDao.saveAll(records);
        return Result.success(wasPass ? "预约已取消，资源已恢复可预约。" : "预约已取消。", record);
    }

    /**
     * 查询全部预约（管理员）。
     *
     * @param admin 操作人
     * @return 预约列表
     */
    public Result<List<ReserveRecord>> listAll(User admin) {
        requireAdmin(admin, "查询全部预约记录");
        List<ReserveRecord> all = records.stream().sorted(BY_ID).collect(Collectors.toList());
        if (all.isEmpty()) {
            return Result.fail("当前没有任何预约记录。");
        }
        return Result.success("共查询到 " + all.size() + " 条预约记录。", all);
    }

    /**
     * 审核预约。
     *
     * @param admin    操作人
     * @param recordId 记录编号
     * @param pass     true 表示通过，false 表示驳回
     * @return 审核后的记录
     */
    public Result<ReserveRecord> audit(User admin, String recordId, boolean pass) {
        requireAdmin(admin, "审核预约");
        Result<ReserveRecord> findResult = findById(recordId);
        if (!findResult.isSuccess()) {
            return findResult;
        }
        ReserveRecord record = findResult.getData();
        if (!ReserveStatus.PENDING.equals(record.getStatus())) {
            throw new ReserveStatusException(pass ? "审核通过" : "驳回", record.getStatus().getLabel());
        }
        if (pass) {
            record.setStatus(ReserveStatus.PASS);
            resourceService.changeStatus(record.getResourceId(), ResourceStatus.OCCUPIED);
            reserveRecordDao.saveAll(records);
            return Result.success("审核通过，资源【" + record.getResourceId() + "】已置为占用。", record);
        }
        record.setStatus(ReserveStatus.REJECT);
        reserveRecordDao.saveAll(records);
        return Result.success("已驳回该预约，资源状态保持不变。", record);
    }

    /**
     * 按条件查询预约。
     *
     * @param admin      操作人
     * @param resourceId 资源编号（空表示不限）
     * @param applicant  申请人（空表示不限）
     * @param statusText 状态文本（空表示不限）
     * @return 查询结果
     */
    public Result<List<ReserveRecord>> query(User admin, String resourceId,
                                             String applicant, String statusText) {
        requireAdmin(admin, "预约条件查询");
        ReserveStatus status = null;
        if (statusText != null && !statusText.trim().isEmpty()) {
            status = ReserveStatus.parse(statusText.trim());
            if (status == null) {
                throw ParamEmptyException.illegal("状态只能是 1~4 或留空。");
            }
        }
        String rid = resourceId == null ? "" : resourceId.trim();
        String user = applicant == null ? "" : applicant.trim();
        return filter(rid, user, status);
    }

    /**
     * 多条件筛选预约记录。
     *
     * @param resourceId 资源编号，空表示不限
     * @param applicant  申请人，空表示不限
     * @param status     状态，null 表示不限
     * @return 查询结果
     */
    public Result<List<ReserveRecord>> filter(String resourceId, String applicant, ReserveStatus status) {
        List<ReserveRecord> matched = records.stream()
                .filter(record -> resourceId.isEmpty() || record.getResourceId().equals(resourceId))
                .filter(record -> applicant.isEmpty() || record.getApplicantUsername().equals(applicant))
                .filter(record -> status == null || status.equals(record.getStatus()))
                .sorted(BY_ID)
                .collect(Collectors.toList());
        if (matched.isEmpty()) {
            return Result.fail("没有符合条件的预约记录。");
        }
        return Result.success("共查询到 " + matched.size() + " 条预约记录。", matched);
    }

    /**
     * 按记录编号查询预约。
     *
     * @param recordId 记录编号
     * @return 查询结果
     */
    public Result<ReserveRecord> findById(String recordId) {
        String id = requireText(recordId, "预约记录编号");
        Optional<ReserveRecord> optional = records.stream()
                .filter(record -> record.getRecordId().equals(id))
                .findFirst();
        return optional
                .map(record -> Result.success("查询成功", record))
                .orElseGet(() -> Result.fail("预约记录【" + id + "】不存在。"));
    }

    /**
     * 时间冲突校验：同一资源已通过的预约若与申请时段重叠，则拒绝。
     *
     * @param resourceId 资源编号
     * @param start      开始时间
     * @param end        结束时间
     */
    private void checkConflict(String resourceId, LocalDateTime start, LocalDateTime end) {
        Optional<ReserveRecord> conflict = records.stream()
                .filter(record -> record.getResourceId().equals(resourceId))
                .filter(record -> ReserveStatus.PASS.equals(record.getStatus()))
                .filter(record -> start.isBefore(record.getReserveEndTime())
                        && end.isAfter(record.getReserveStartTime()))
                .findFirst();
        if (conflict.isPresent()) {
            throw new ReserveTimeConflictException(resourceId, conflict.get().getRecordId());
        }
    }

    /**
     * 生成下一个预约记录编号，形如 A001。
     *
     * @return 新编号
     */
    private String nextId() {
        int max = records.stream()
                .map(ReserveRecord::getRecordId)
                .filter(id -> id != null && id.startsWith(ID_PREFIX))
                .mapToInt(id -> {
                    try {
                        return Integer.parseInt(id.substring(ID_PREFIX.length()));
                    } catch (NumberFormatException e) {
                        return 0;
                    }
                })
                .max()
                .orElse(0);
        return ID_PREFIX + String.format("%03d", max + 1);
    }

    /**
     * 解析时间文本。
     *
     * @param text      文本
     * @param fieldName 字段名
     * @return 时间对象
     */
    private LocalDateTime parseTime(String text, String fieldName) {
        String value = requireText(text, fieldName);
        try {
            return LocalDateTime.parse(value, DateTimeFormatter.ofPattern(INPUT_PATTERN));
        } catch (DateTimeParseException ignored) {
            // 继续尝试带秒的写法
        }
        try {
            return LocalDateTime.parse(value, FORMATTER);
        } catch (DateTimeParseException e) {
            throw ParamEmptyException.illegal(fieldName + "格式应为 yyyy-MM-dd HH:mm，例如 2026-12-01 09:00。");
        }
    }

    /**
     * 管理员权限校验。
     *
     * @param operator 操作人
     * @param action   操作名
     */
    private void requireAdmin(User operator, String action) {
        if (operator == null || !operator.isAdmin()) {
            String roleName = operator == null ? "未登录用户" : operator.getRoleName();
            throw new PermissionDeniedException(action, roleName);
        }
    }

    /**
     * 学生权限校验：管理员不能代替学生提交 / 取消。
     *
     * @param operator 操作人
     * @param action   操作名
     */
    private void requireStudent(User operator, String action) {
        if (operator == null || operator.isAdmin()) {
            String roleName = operator == null ? "未登录用户" : operator.getRoleName();
            throw new PermissionDeniedException(action + "（该操作仅限学生本人）", roleName);
        }
    }

    /**
     * 必填校验。
     *
     * @param value     内容
     * @param fieldName 字段名
     * @return 去空格后的内容
     */
    private String requireText(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw ParamEmptyException.empty(fieldName);
        }
        return value.trim();
    }
}
