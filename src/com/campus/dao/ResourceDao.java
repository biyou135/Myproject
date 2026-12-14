package com.campus.dao;

import com.campus.entity.CampusResource;

import java.util.List;

/**
 * V5.2 资源数据访问接口。
 *
 * @author 课程设计
 * @version V5.2
 */
public interface ResourceDao {

    /**
     * 读取全部资源。
     *
     * @return 资源列表
     */
    List<CampusResource> findAll();

    /**
     * 覆盖写入全部资源。
     *
     * @param resources 资源列表
     */
    void saveAll(List<CampusResource> resources);
}
