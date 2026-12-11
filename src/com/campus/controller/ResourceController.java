package com.campus.controller;

import com.campus.common.Result;
import com.campus.entity.CampusResource;
import com.campus.entity.User;
import com.campus.enums.ResourceStatus;
import com.campus.service.ResourceService;

import java.util.List;

/**
 * V4.0 资源控制器。
 *
 * @author 课程设计
 * @version V4.0
 */
public class ResourceController extends ControllerSupport {

    /** 资源业务（单例） */
    private final ResourceService resourceService = ResourceService.getInstance();

    /** 日志切面（单例） */
    private final com.campus.common.aspect.LogAspect logAspect =
            com.campus.common.aspect.LogAspect.getInstance();

    /**
     * 加载资源数据。
     *
     * @return 加载到的资源数量
     */
    public int load() {
        return resourceService.load();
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
    public Result<CampusResource> add(User operator, String name, String type,
                                      String location, String description) {
        return execute(() -> logAspect.invoke(resourceService, "add", operator,
                operator, name, type, location, description));
    }

    /**
     * 查询全部资源。
     *
     * @param operator 操作人
     * @return 资源列表
     */
    public Result<List<CampusResource>> listAll(User operator) {
        return execute(() -> resourceService.listAll(operator));
    }

    /**
     * 按编号查询资源。
     *
     * @param id 资源编号
     * @return 查询结果
     */
    public Result<CampusResource> findById(String id) {
        return execute(() -> resourceService.findById(id));
    }

    /**
     * 修改资源。
     *
     * @param operator   操作人
     * @param id         资源编号
     * @param name       新名称
     * @param type       新类型
     * @param location   新位置
     * @param statusText 新状态文本
     * @return 修改后的资源
     */
    public Result<CampusResource> update(User operator, String id, String name, String type,
                                         String location, String statusText) {
        return execute(() -> logAspect.invoke(resourceService, "update", operator,
                operator, id, name, type, location, statusText));
    }

    /**
     * 删除资源。
     *
     * @param operator 操作人
     * @param id       资源编号
     * @return 删除结果
     */
    public Result<Void> delete(User operator, String id) {
        return execute(() -> logAspect.invoke(resourceService, "delete", operator, operator, id));
    }

    /**
     * 资源条件查询。
     *
     * @param operator   操作人
     * @param statusText 状态文本
     * @param keyword    名称关键字
     * @return 查询结果
     */
    public Result<List<CampusResource>> query(User operator, String statusText, String keyword) {
        return execute(() -> resourceService.query(operator, statusText, keyword));
    }

    /**
     * 查询可预约资源（学生视角）。
     *
     * @return 可预约资源列表
     */
    public Result<List<CampusResource>> listAvailable() {
        return execute(resourceService::listAvailable);
    }

    /**
     * 按名称搜索可预约资源。
     *
     * @param keyword 名称关键字
     * @return 查询结果
     */
    public Result<List<CampusResource>> searchAvailable(String keyword) {
        return execute(() -> resourceService.filter(ResourceStatus.AVAILABLE,
                keyword == null ? "" : keyword.trim()));
    }
}
