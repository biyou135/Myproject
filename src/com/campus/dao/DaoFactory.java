package com.campus.dao;

/**
 * V3.3 简单工厂：按实体类型返回对应的 DAO 单例。
 *
 * <p>设计原则（单一职责）：所有「DAO 怎么被造出来」的知识集中在这里，
 * 业务层只需要「要一个用户 DAO」，不需要知道具体实现类。</p>
 *
 * <p>设计原则（迪米特法则）：Service 只与工厂打交道，不直接 new DAO。</p>
 *
 * @author 课程设计
 * @version V3.3
 */
public final class DaoFactory {

    /** 工具类禁止实例化。 */
    private DaoFactory() {
    }

    /**
     * 获取用户 DAO 单例。
     *
     * @return 用户 DAO
     */
    public static UserDao getUserDao() {
        return UserDao.getInstance();
    }

    /**
     * 获取资源 DAO 单例。
     *
     * @return 资源 DAO
     */
    public static ResourceDao getResourceDao() {
        return ResourceDao.getInstance();
    }

    /**
     * 获取预约记录 DAO 单例。
     *
     * @return 预约记录 DAO
     */
    public static ReserveRecordDao getReserveRecordDao() {
        return ReserveRecordDao.getInstance();
    }
}
