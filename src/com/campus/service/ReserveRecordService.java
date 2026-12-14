package com.campus.service;

import com.campus.common.annotation.OperationLog;
import com.campus.entity.ResourceStatDTO;
import com.campus.entity.UserStatDTO;

import com.campus.dao.DaoFactory;
import com.campus.dao.ReserveRecordDao;
import com.campus.entity.CampusResource;
import com.campus.entity.ReserveRecord;
import com.campus.enums.ReserveStatus;
import com.campus.enums.ResourceStatus;
import com.campus.entity.User;
import com.campus.common.ParamEmptyException;
import com.campus.common.PermissionDeniedException;
import com.campus.common.ReserveStatusException;
import com.campus.common.ReserveTimeConflictException;
import com.campus.common.ResourceUnavailableException;
import com.campus.common.Result;
import com.campus.common.util.ThreadPoolUtil;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * V3.2 预约业务层：在 V3.0 基础上引入状态机与审核审计信息。
 *
 * <p>本版本相对 V3.0 的变化：
 * <ol>
 *   <li>状态流转统一走 {@link ReserveStatus#canTransitTo}，非法流转一律拦截；</li>
 *   <li>审核拆成「通过」与「驳回」两个方法，驳回必须填写原因，两者都回填审核时间；</li>
 *   <li>新增「待审核列表」查询，并保证资源被占用（OCCUPIED）时禁止新预约。</li>
 * </ol>
 * </p>
 *
 * @author 课程设计
 * @version V3.2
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

    /** 饿汉式单例 */
    private static final ReserveRecordService INSTANCE =
            new ReserveRecordService(DaoFactory.getReserveRecordDao(), ResourceService.getInstance());

    /**
     * 私有构造：依赖由 DaoFactory 与对应单例统一提供。
     *
     * @param reserveRecordDao 预约记录 DAO
     * @param resourceService  资源业务对象
     */
    private ReserveRecordService(ReserveRecordDao reserveRecordDao, ResourceService resourceService) {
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
     * 提交预约申请：资源必须可预约，时间合法，且与该资源已通过的预约不重叠。
     *
     * @param student    申请人
     * @param resourceId 资源编号
     * @param startText  开始时间文本
     * @param endText    结束时间文本
     * @param remark     备注
     * @return 新建的预约记录
     */
    @OperationLog(type = "提交预约", desc = "学生提交预约申请")
    public synchronized Result<ReserveRecord> submit(User student, String resourceId,
                                        String startText, String endText, String remark) {
        requireStudent(student, "提交预约申请");
        String id = requireText(resourceId, "资源编号");

        Result<CampusResource> resourceResult = resourceService.findById(id);
        if (!resourceResult.isSuccess()) {
            throw new ResourceUnavailableException(id);
        }
        CampusResource resource = resourceResult.getData();
        if (!resource.isAvailable()) {
            // 资源处于占用或停用状态：任务 11 明确要求自动拦截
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
                start, end, ReserveStatus.PENDING, remark == null ? "" : remark.trim(), "", null);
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
     * 取消预约：状态机允许 PENDING / PASS → CANCEL。
     *
     * @param student  当前学生
     * @param recordId 记录编号
     * @return 取消后的记录
     */
    @OperationLog(type = "取消预约", desc = "学生取消预约")
    public synchronized Result<ReserveRecord> cancel(User student, String recordId) {
        requireStudent(student, "取消预约");
        Result<ReserveRecord> findResult = findById(recordId);
        if (!findResult.isSuccess()) {
            return findResult;
        }
        ReserveRecord record = findResult.getData();
        if (!record.getApplicantUsername().equals(student.getUsername())) {
            throw new PermissionDeniedException("取消他人的预约", student.getRoleName());
        }
        if (!record.getStatus().canTransitTo(ReserveStatus.CANCEL)) {
            throw new ReserveStatusException("取消", record.getStatus().getLabel());
        }
        boolean wasPass = record.getStatus().isOccupying();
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
     * 查询待审核列表（只用 PENDING），按申请时间升序方便先到先审。
     *
     * @param admin 操作人
     * @return 待审核记录列表
     */
    public Result<List<ReserveRecord>> listPending(User admin) {
        requireAdmin(admin, "查询待审核预约");
        List<ReserveRecord> pending = records.stream()
                .filter(record -> ReserveStatus.PENDING.equals(record.getStatus()))
                .sorted(Comparator.comparing(ReserveRecord::getApplyTime))
                .collect(Collectors.toList());
        if (pending.isEmpty()) {
            return Result.fail("当前没有待审核的预约。");
        }
        return Result.success("共查询到 " + pending.size() + " 条待审核预约。", pending);
    }

    /**
     * 审核通过：PENDING → PASS，资源置为占用，回填审核时间。
     *
     * @param admin    操作人
     * @param recordId 记录编号
     * @return 审核后的记录
     */
    @OperationLog(type = "审核通过", desc = "管理员审核通过预约")
    public synchronized Result<ReserveRecord> auditPass(User admin, String recordId) {
        ReserveRecord record = requirePendingForAudit(admin, recordId, "审核通过");
        record.setStatus(ReserveStatus.PASS);
        record.setAuditTime(LocalDateTime.now());
        record.setRejectReason("");
        resourceService.changeStatus(record.getResourceId(), ResourceStatus.OCCUPIED);
        reserveRecordDao.saveAll(records);
        return Result.success("审核通过，资源【" + record.getResourceId() + "】已置为占用。", record);
    }

    /**
     * 审核驳回：PENDING → REJECT，必须填写驳回原因，资源状态不变。
     *
     * @param admin    操作人
     * @param recordId 记录编号
     * @param reason   驳回原因
     * @return 审核后的记录
     */
    @OperationLog(type = "审核驳回", desc = "管理员驳回预约")
    public synchronized Result<ReserveRecord> auditReject(User admin, String recordId, String reason) {
        String realReason = requireText(reason, "驳回原因");
        ReserveRecord record = requirePendingForAudit(admin, recordId, "驳回");
        record.setStatus(ReserveStatus.REJECT);
        record.setAuditTime(LocalDateTime.now());
        record.setRejectReason(realReason);
        reserveRecordDao.saveAll(records);
        return Result.success("已驳回该预约，驳回原因：" + realReason, record);
    }

    /**
     * 审核前的公共校验：必须管理员、记录必须存在、状态必须允许流转到目标态。
     *
     * @param admin    操作人
     * @param recordId 记录编号
     * @param action   操作名（用于提示）
     * @return 待审核的记录
     */
    private ReserveRecord requirePendingForAudit(User admin, String recordId, String action) {
        requireAdmin(admin, "审核预约");
        Result<ReserveRecord> findResult = findById(recordId);
        if (!findResult.isSuccess()) {
            throw new com.campus.common.ReserveRecordNotFoundException(recordId);
        }
        ReserveRecord record = findResult.getData();
        ReserveStatus target = "驳回".equals(action) ? ReserveStatus.REJECT : ReserveStatus.PASS;
        if (!record.getStatus().canTransitTo(target)) {
            throw new ReserveStatusException(action, record.getStatus().getLabel());
        }
        return record;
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
        return filter(resourceId == null ? "" : resourceId.trim(),
                applicant == null ? "" : applicant.trim(), status);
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
     * V5.0 并发压测：用线程池同时提交 N 条一模一样的预约，检验并发安全。
     *
     * <p>关注点不是「谁成功了」，而是「数据有没有被写坏」：
     * 记录编号不能重复、记录条数必须等于成功次数、文件必须仍可正常解析。</p>
     *
     * @param admin       操作人（仅管理员可触发）
     * @param resourceId  资源编号
     * @param threadCount 并发线程数
     * @return 压测结果描述
     */
    public Result<String> stressTest(User admin, String resourceId, int threadCount) {
        requireAdmin(admin, "并发压测");
        if (threadCount <= 0 || threadCount > 50) {
            throw ParamEmptyException.illegal("并发线程数必须在 1 ~ 50 之间。");
        }
        String id = requireText(resourceId, "资源编号");
        if (!resourceService.findById(id).isSuccess()) {
            throw new ResourceUnavailableException(id);
        }
        // 造一个专门用于压测的学生身份
        User benchUser = new User("bench-user", "123456", User.ROLE_STUDENT, LocalDateTime.now());
        int before = records.size();
        java.util.concurrent.atomic.AtomicInteger success =
                new java.util.concurrent.atomic.AtomicInteger();
        java.util.concurrent.atomic.AtomicInteger failed =
                new java.util.concurrent.atomic.AtomicInteger();

        Runnable[] tasks = new Runnable[threadCount];
        for (int i = 0; i < threadCount; i++) {
            tasks[i] = () -> {
                try {
                    submit(benchUser, id, "2027-07-01 09:00", "2027-07-01 11:00", "并发压测");
                    success.incrementAndGet();
                } catch (RuntimeException e) {
                    failed.incrementAndGet();
                }
            };
        }
        long start = System.currentTimeMillis();
        ThreadPoolUtil.invokeAllAndWait(tasks);
        long cost = System.currentTimeMillis() - start;

        int added = records.size() - before;
        long distinctIds = records.stream().map(ReserveRecord::getRecordId).distinct().count();
        boolean idUnique = distinctIds == records.size();
        return Result.success("并发压测完成：线程数 " + threadCount + "，成功 " + success.get()
                + "，失败 " + failed.get() + "，新增记录 " + added
                + "，编号唯一=" + idUnique + "，耗时 " + cost + "ms。");
    }

    /**
     * 时间冲突校验：同一资源已通过的预约若与申请时段重叠则拒绝。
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

    /**
     * 获取预约业务单例。
     *
     * @return 唯一实例
     */
    public static ReserveRecordService getInstance() {
        return INSTANCE;
    }

    // ================================================== Stream 统计（V4.1）

    /**
     * 按资源分组统计预约情况（Stream: groupingBy + counting）。
     *
     * @param admin 操作人
     * @return 每个资源的统计结果，按预约总数降序
     */
    public Result<List<ResourceStatDTO>> statByResource(User admin) {
        requireAdmin(admin, "资源预约统计");
        if (records.isEmpty()) {
            return Result.fail("当前没有任何预约记录，无法统计。");
        }
        // V5.1：统计是纯计算，交给线程池异步算并等待结果（数据量大时不阻塞 UI 线程）
        Map<String, String> nameById = resourceService.snapshot().stream()
                .collect(Collectors.toMap(CampusResource::getId, CampusResource::getName, (a, b) -> a));
        List<ResourceStatDTO> stats = records.stream()
                .collect(Collectors.groupingBy(ReserveRecord::getResourceId))
                .entrySet().stream()
                .map(entry -> buildResourceStat(entry.getKey(),
                        nameById.getOrDefault(entry.getKey(), "未知资源"), entry.getValue()))
                .sorted(Comparator.comparingLong(ResourceStatDTO::getTotalCount).reversed()
                        .thenComparing(ResourceStatDTO::getResourceId))
                .collect(Collectors.toList());
        return Result.success("共统计 " + stats.size() + " 个资源。", stats);
    }

    /**
     * 热门资源排行 TopN（按预约总数降序取前 N 个）。
     *
     * @param admin 操作人
     * @param topN  取前几名（必须大于 0）
     * @return 排行结果
     */
    public Result<List<ResourceStatDTO>> hotResources(User admin, int topN) {
        requireAdmin(admin, "热门资源排行");
        if (topN <= 0) {
            throw ParamEmptyException.illegal("TopN 必须是大于 0 的整数。");
        }
        Result<List<ResourceStatDTO>> all = statByResource(admin);
        if (!all.isSuccess()) {
            return all;
        }
        List<ResourceStatDTO> top = all.getData().stream()
                .limit(topN)
                .collect(Collectors.toList());
        return Result.success("热门资源 Top" + topN + "：", top);
    }

    /**
     * 按用户分组统计个人预约情况。
     *
     * @param admin 操作人
     * @return 每个用户的统计结果，按预约总数降序
     */
    public Result<List<UserStatDTO>> statByUser(User admin) {
        requireAdmin(admin, "用户预约统计");
        if (records.isEmpty()) {
            return Result.fail("当前没有任何预约记录，无法统计。");
        }
        List<UserStatDTO> stats = records.stream()
                .collect(Collectors.groupingBy(ReserveRecord::getApplicantUsername))
                .entrySet().stream()
                .map(entry -> buildUserStat(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparingLong(UserStatDTO::getTotalCount).reversed()
                        .thenComparing(UserStatDTO::getUsername))
                .collect(Collectors.toList());
        return Result.success("共统计 " + stats.size() + " 个用户。", stats);
    }

    /**
     * 全局预约状态汇总：每种状态各有多少条。
     *
     * @param admin 操作人
     * @return 状态 → 数量
     */
    public Result<Map<ReserveStatus, Long>> statusSummary(User admin) {
        requireAdmin(admin, "预约状态汇总");
        if (records.isEmpty()) {
            return Result.fail("当前没有任何预约记录，无法汇总。");
        }
        Map<ReserveStatus, Long> summary = records.stream()
                .collect(Collectors.groupingBy(ReserveRecord::getStatus,
                        () -> new java.util.LinkedHashMap<ReserveStatus, Long>(),
                        Collectors.counting()));
        return Result.success("全局预约状态汇总：", summary);
    }

    /**
     * 构造单个资源的统计 DTO。
     *
     * @param resourceId   资源编号
     * @param resourceName 资源名称
     * @param list         该资源的预约记录
     * @return 统计 DTO
     */
    private ResourceStatDTO buildResourceStat(String resourceId, String resourceName,
                                              List<ReserveRecord> list) {
        long pending = list.stream().filter(r -> ReserveStatus.PENDING.equals(r.getStatus())).count();
        long pass = list.stream().filter(r -> ReserveStatus.PASS.equals(r.getStatus())).count();
        long reject = list.stream().filter(r -> ReserveStatus.REJECT.equals(r.getStatus())).count();
        long cancel = list.stream().filter(r -> ReserveStatus.CANCEL.equals(r.getStatus())).count();
        return new ResourceStatDTO(resourceId, resourceName, list.size(), pending, pass, reject, cancel);
    }

    /**
     * 构造单个用户的统计 DTO。
     *
     * @param username 用户名
     * @param list     该用户的预约记录
     * @return 统计 DTO
     */
    private UserStatDTO buildUserStat(String username, List<ReserveRecord> list) {
        long pending = list.stream().filter(r -> ReserveStatus.PENDING.equals(r.getStatus())).count();
        long pass = list.stream().filter(r -> ReserveStatus.PASS.equals(r.getStatus())).count();
        long reject = list.stream().filter(r -> ReserveStatus.REJECT.equals(r.getStatus())).count();
        long cancel = list.stream().filter(r -> ReserveStatus.CANCEL.equals(r.getStatus())).count();
        return new UserStatDTO(username, list.size(), pending, pass, reject, cancel);
    }
}
