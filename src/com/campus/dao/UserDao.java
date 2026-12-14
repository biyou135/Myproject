package com.campus.dao;

import com.campus.entity.User;

import java.util.List;

/**
 * V5.2 用户数据访问接口：业务层只依赖本接口，不关心背后是文件还是数据库。
 *
 * <p>设计原则（依赖倒置）：高层模块（Service）与低层模块（FileUserDao / DbUserDao）
 * 都依赖这个抽象；换存储由 {@link DaoFactory} 按配置决定，业务代码零改动。</p>
 *
 * @author 课程设计
 * @version V5.2
 */
public interface UserDao {

    /**
     * 读取全部用户。
     *
     * @return 用户列表
     */
    List<User> findAll();

    /**
     * 覆盖写入全部用户。
     *
     * @param users 用户列表
     */
    void saveAll(List<User> users);
}
