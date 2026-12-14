package com.campus.dao;

import com.campus.entity.ReserveRecord;

import java.util.List;

/**
 * V5.2 预约记录数据访问接口。
 *
 * @author 课程设计
 * @version V5.2
 */
public interface ReserveRecordDao {

    /**
     * 读取全部预约记录。
     *
     * @return 预约记录列表
     */
    List<ReserveRecord> findAll();

    /**
     * 覆盖写入全部预约记录。
     *
     * @param records 预约记录列表
     */
    void saveAll(List<ReserveRecord> records);
}
