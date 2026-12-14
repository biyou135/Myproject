package com.campus.dao;

import com.campus.common.config.ConfigUtil;

/**
 * V5.2 DAO 工厂：按配置返回文件实现或数据库实现，非法配置自动降级为文件。
 *
 * <p>设计原则（开闭原则）：新增「内存存储」「远程存储」只需加一个实现类，
 * 在工厂里加一个分支，业务层完全不用改。</p>
 *
 * @author 课程设计
 * @version V5.2
 */
public final class DaoFactory {

    /** 是否使用数据库存储（只在类加载时判断一次） */
    private static final boolean USE_DB = ConfigUtil.STORAGE_DB.equals(ConfigUtil.storageType());

    /** 工厂禁止实例化。 */
    private DaoFactory() {
    }

    /**
     * 当前使用的存储类型。
     *
     * @return 「file」或「db」
     */
    public static String storageType() {
        return USE_DB ? ConfigUtil.STORAGE_DB : ConfigUtil.STORAGE_FILE;
    }

    /**
     * 获取用户 DAO。
     *
     * @return 用户 DAO 实现
     */
    public static UserDao getUserDao() {
        return USE_DB ? DbUserDao.getInstance() : FileUserDao.getInstance();
    }

    /**
     * 获取资源 DAO。
     *
     * @return 资源 DAO 实现
     */
    public static ResourceDao getResourceDao() {
        return USE_DB ? DbResourceDao.getInstance() : FileResourceDao.getInstance();
    }

    /**
     * 获取预约记录 DAO。
     *
     * @return 预约记录 DAO 实现
     */
    public static ReserveRecordDao getReserveRecordDao() {
        return USE_DB ? DbReserveRecordDao.getInstance() : FileReserveRecordDao.getInstance();
    }
}
