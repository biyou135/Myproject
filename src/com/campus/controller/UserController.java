package com.campus.controller;

import com.campus.common.Result;
import com.campus.entity.User;
import com.campus.service.UserService;

/**
 * V4.0 用户控制器：把界面传来的原始参数转交业务层，并统一异常出口。
 *
 * <p>层次约束：Controller 依赖 Service，不碰控制台、不碰文件。</p>
 *
 * @author 课程设计
 * @version V4.0
 */
public class UserController extends ControllerSupport {

    /** 用户业务（单例） */
    private final UserService userService = UserService.getInstance();

    /** 日志切面（单例） */
    private final com.campus.common.aspect.LogAspect logAspect =
            com.campus.common.aspect.LogAspect.getInstance();

    /**
     * 加载用户数据（启动时调用一次）。
     *
     * @return 加载到的用户数量
     */
    public int load() {
        return userService.load();
    }

    /**
     * 登录。
     *
     * @param username 账号
     * @param password 密码
     * @return 登录结果，成功时 data 为当前用户
     */
    public Result<User> login(String username, String password) {
        return execute(() -> logAspect.invokeWithName(userService, "login", username, username, password));
    }

    /**
     * 注册（固定创建学生账号）。
     *
     * @param username        账号
     * @param password        密码
     * @param confirmPassword 确认密码
     * @return 注册结果
     */
    public Result<Void> register(String username, String password, String confirmPassword) {
        return execute(() -> logAspect.invokeWithName(userService, "register", username,
                username, password, confirmPassword));
    }
}
