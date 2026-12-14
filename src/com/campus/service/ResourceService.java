package com.campus.service;

import com.campus.common.annotation.OperationLog;
import com.campus.dao.DaoFactory;
import com.campus.dao.ReserveRecordDao;
import com.campus.dao.ResourceDao;
import com.campus.entity.CampusResource;
import com.campus.entity.ReserveRecord;
import com.campus.enums.ReserveStatus;
import com.campus.enums.ResourceStatus;
import com.campus.entity.User;
import com.campus.common.ParamEmptyException;
import com.campus.common.PermissionDeniedException;
import com.campus.common.Result;
import com.campus.common.util.ObjectReflectUtil;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * V3.1 资源业务层：资源的增删改查、权限校验、状态维护。
 *
 * <p>层次约束：只依赖 DAO 与实体；权限判断、字段校验都在本层，
 * 控制台只负责收集参数与展示结果。</p>
 *
 * @author 课程设计
 * @version V3.1
 */
public class ResourceService {

    /** 资源编号前缀 */
    private static final String ID_PREFIX = "R";

    /** 排序规则：按编号升序 */
    private static final Comparator<CampusResource> BY_ID = Comparator.comparing(CampusResource::getId);

    /** 资源数据访问对象 */
    private final ResourceDao resourceDao;

    /** 预约记录数据访问对象（用于删除前的引用检查） */
    private final ReserveRecordDao reserveRecordDao;

    /** 内存中的资源集合 */
    private final List<CampusResource> resources = new ArrayList<CampusResource>();

    /** 饿汉式单例 */
    private static final ResourceService INSTANCE =
            new ResourceService(DaoFactory.getResourceDao(), DaoFactory.getReserveRecordDao());

    /**
     * 私有构造：依赖由 DaoFactory 统一提供。
     *
     * @param resourceDao       资源 DAO
     * @param reserveRecordDao  预约记录 DAO
     */
    private ResourceService(ResourceDao resourceDao, ReserveRecordDao reserveRecordDao) {
        this.resourceDao = resourceDao;
        this.reserveRecordDao = reserveRecordDao;
    }

    /**
     * 启动时加载资源数据。
     *
     * @return 加载到的资源数量
     */
    public int load() {
        resources.clear();
        resources.addAll(resourceDao.findAll());
        return resources.size();
    }

    /**
     * 新增资源。
     *
     * @param operator    操作人
     * @param name        名称
     * @param type        类型
     * @param location    位置
     * @param description 描述
     * @return 新增结果
     */
    @OperationLog(type = "新增资源", desc = "管理员新增校园资源")
    public synchronized Result<CampusResource> add(User operator, String name, String type,
                                      String location, String description) {
        requireAdmin(operator, "新增校园资源");
        String realName = requireText(name, "资源名称");
        String realType = requireText(type, "资源类型");
        String realLocation = requireText(location, "位置描述");
        checkNoSeparator(realName, "资源名称");
        checkNoSeparator(realType, "资源类型");
        checkNoSeparator(realLocation, "位置描述");

        CampusResource resource = new CampusResource(nextId(), realName, realType,
                ResourceStatus.AVAILABLE, realLocation, description == null ? "" : description.trim());
        resources.add(resource);
        resourceDao.saveAll(resources);
        return Result.success("资源新增成功。", resource);
    }

    /**
     * 查询全部资源。
     *
     * @param operator 操作人
     * @return 资源列表
     */
    public Result<List<CampusResource>> listAll(User operator) {
        requireAdmin(operator, "查询全部资源");
        List<CampusResource> all = resources.stream().sorted(BY_ID).collect(Collectors.toList());
        if (all.isEmpty()) {
            return Result.fail("当前没有任何资源，请先新增。");
        }
        return Result.success("共查询到 " + all.size() + " 条资源。", all);
    }

    /**
     * 修改资源。
     *
     * @param operator   操作人
     * @param id         资源编号
     * @param name       新名称（null 表示不变）
     * @param type       新类型（null 表示不变）
     * @param location   新位置（null 表示不变）
     * @param statusText 新状态文本（null 表示不变）
     * @return 修改后的资源
     */
    @OperationLog(type = "修改资源", desc = "管理员修改资源信息")
    public synchronized Result<CampusResource> update(User operator, String id, String name, String type,
                                         String location, String statusText) {
        requireAdmin(operator, "修改资源信息");
        Result<CampusResource> findResult = findById(id);
        if (!findResult.isSuccess()) {
            return findResult;
        }
        CampusResource resource = findResult.getData();

        // V4.3：先用一个「补丁对象」收集用户填的新值，字段为 null 表示该项不变
        CampusResource patchValue = new CampusResource();
        if (name != null && !name.trim().isEmpty()) {
            checkNoSeparator(name.trim(), "资源名称");
            patchValue.setName(name.trim());
        }
        if (type != null && !type.trim().isEmpty()) {
            checkNoSeparator(type.trim(), "资源类型");
            patchValue.setType(type.trim());
        }
        if (location != null && !location.trim().isEmpty()) {
            checkNoSeparator(location.trim(), "位置描述");
            patchValue.setLocation(location.trim());
        }
        if (statusText != null && !statusText.trim().isEmpty()) {
            ResourceStatus status = ResourceStatus.parse(statusText.trim());
            if (status == null) {
                throw ParamEmptyException.illegal("资源状态只能是 AVAILABLE / OCCUPIED / DISABLED 之一。");
            }
            patchValue.setStatus(status);
        }

        // 反射判空：用户什么都没填就直接提示，不做无意义的写盘
        if (ObjectReflectUtil.isAllFieldNull(patchValue)) {
            throw ParamEmptyException.illegal("没有填写任何要修改的内容，本次修改已取消。");
        }
        // 反射拷贝：只覆盖非 null 字段，替代一排 if-else
        ObjectReflectUtil.copyProperties(patchValue, resource);

        resourceDao.saveAll(resources);
        return Result.success("资源修改成功。", resource);
    }

    /**
     * 删除资源：存在「已通过」预约的资源禁止删除。
     *
     * @param operator 操作人
     * @param id       资源编号
     * @return 删除结果
     */
    @OperationLog(type = "删除资源", desc = "管理员删除资源")
    public synchronized Result<Void> delete(User operator, String id) {
        requireAdmin(operator, "删除资源");
        Result<CampusResource> findResult = findById(id);
        if (!findResult.isSuccess()) {
            return Result.fail(findResult.getMsg());
        }
        boolean hasPass = reserveRecordDao.findAll().stream()
                .anyMatch(record -> record.getResourceId().equals(id)
                        && ReserveStatus.PASS.equals(record.getStatus()));
        if (hasPass) {
            return Result.fail("资源【" + id + "】存在已通过的预约，禁止删除。");
        }
        resources.remove(findResult.getData());
        resourceDao.saveAll(resources);
        return Result.success("资源【" + id + "】已删除。");
    }

    /**
     * 按条件查询资源。
     *
     * @param operator  操作人
     * @param statusText 状态文本（空表示不限）
     * @param keyword    名称关键字（空表示不限）
     * @return 查询结果
     */
    public Result<List<CampusResource>> query(User operator, String statusText, String keyword) {
        requireAdmin(operator, "资源条件查询");
        ResourceStatus status = null;
        if (statusText != null && !statusText.trim().isEmpty()) {
            status = ResourceStatus.parse(statusText.trim());
            if (status == null) {
                throw ParamEmptyException.illegal("状态只能是 1（可预约）、2（占用）、3（停用）或留空。");
            }
        }
        return filter(status, keyword == null ? "" : keyword.trim());
    }

    /**
     * 查询可预约资源（学生视角）。
     *
     * @return 可预约资源列表
     */
    public Result<List<CampusResource>> listAvailable() {
        return filter(ResourceStatus.AVAILABLE, "");
    }

    /**
     * 多条件组合查询：状态 + 名称模糊，按编号升序。
     *
     * @param status  状态条件，null 表示不限
     * @param keyword 名称关键字，空表示不限
     * @return 查询结果
     */
    public Result<List<CampusResource>> filter(ResourceStatus status, String keyword) {
        List<CampusResource> matched = resources.stream()
                .filter(resource -> status == null || status.equals(resource.getStatus()))
                .filter(resource -> keyword.isEmpty()
                        || resource.getName().toLowerCase().contains(keyword.toLowerCase()))
                .sorted(BY_ID)
                .collect(Collectors.toList());
        if (matched.isEmpty()) {
            return Result.fail("没有符合条件的资源。");
        }
        return Result.success("共查询到 " + matched.size() + " 条资源。", matched);
    }

    /**
     * 按编号查询资源。
     *
     * @param id 资源编号
     * @return 查询结果
     */
    public Result<CampusResource> findById(String id) {
        Optional<CampusResource> optional = resources.stream()
                .filter(resource -> resource.getId().equals(id))
                .findFirst();
        return optional
                .map(resource -> Result.success("查询成功", resource))
                .orElseGet(() -> Result.fail("未找到 ID 为【" + id + "】的资源。"));
    }

    /**
     * 修改资源状态（供预约业务联动调用）。
     *
     * @param id     资源编号
     * @param status 新状态
     * @return 修改成功返回 true
     */
    public boolean changeStatus(String id, ResourceStatus status) {
        Optional<CampusResource> optional = resources.stream()
                .filter(resource -> resource.getId().equals(id))
                .findFirst();
        if (!optional.isPresent()) {
            return false;
        }
        optional.get().setStatus(status);
        resourceDao.saveAll(resources);
        return true;
    }

    /**
     * 生成下一个资源编号，形如 R001。
     *
     * @return 新编号
     */
    private String nextId() {
        int max = resources.stream()
                .map(CampusResource::getId)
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
     * 分隔符校验。
     *
     * @param value     内容
     * @param fieldName 字段名
     */
    private void checkNoSeparator(String value, String fieldName) {
        if (value.indexOf(',') >= 0) {
            throw ParamEmptyException.illegal(fieldName + "不能包含英文逗号。");
        }
    }

    /**
     * 读取内存中的全部资源（供其它业务层只读访问）。
     *
     * @return 资源列表副本
     */
    public List<CampusResource> snapshot() {
        return new ArrayList<CampusResource>(resources);
    }

    /**
     * 判断资源是否存在已通过的预约（供业务层复用）。
     *
     * @param resourceId 资源编号
     * @return 存在返回 true
     */
    public boolean hasReservationReference(String resourceId) {
        for (ReserveRecord record : reserveRecordDao.findAll()) {
            if (record.getResourceId().equals(resourceId) && ReserveStatus.PASS.equals(record.getStatus())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 获取资源业务单例。
     *
     * @return 唯一实例
     */
    public static ResourceService getInstance() {
        return INSTANCE;
    }
}
