package com.campus.view;

import com.campus.common.BusinessException;
import com.campus.common.Result;
import com.campus.controller.LogController;
import com.campus.controller.ReserveController;
import com.campus.controller.ResourceController;
import com.campus.controller.UserController;
import com.campus.entity.User;

/**
 * V4.0 主视图（MVC 的 View）：首页菜单 + 登录后分流。
 *
 * <p>层次约束：View 只依赖 Controller 与 Model，绝不 import Service。</p>
 *
 * @author 课程设计
 * @version V4.0
 */
public class MainView {

    /** 用户控制器 */
    private final UserController userController = new UserController();

    /** 资源控制器 */
    private final ResourceController resourceController = new ResourceController();

    /** 预约控制器 */
    private final ReserveController reserveController = new ReserveController();

    /** 日志控制器 */
    private final LogController logController = new LogController();

    /**
     * 启动主界面。
     */
    public void start() {
        int userCount;
        int resourceCount;
        int recordCount;
        int logCount;
        try {
            userCount = userController.load();
            resourceCount = resourceController.load();
            recordCount = reserveController.load();
            logCount = logController.load();
        } catch (BusinessException e) {
            // V5.2 容错：数据库不可用等启动期故障，只给中文提示，绝不把堆栈甩给用户
            System.out.println("[启动失败] " + e.getMessage());
            return;
        }
        System.out.println("[持久化] 已加载 " + userCount + " 个用户、" + resourceCount
                + " 条资源、" + recordCount + " 条预约记录、" + logCount + " 条操作日志。");
        showBanner();

        boolean running = true;
        while (running) {
            showMenu();
            String choice = ViewUtil.readLine("请选择功能：");
            if (choice == null) {
                break;
            }
            if ("0".equals(choice)) {
                running = false;
            } else if ("1".equals(choice)) {
                doLogin();
            } else if ("2".equals(choice)) {
                ViewUtil.showResult(userController.register(
                        ViewUtil.readLine("请输入注册账号："),
                        ViewUtil.readLine("请输入注册密码（长度不少于 6 位）："),
                        ViewUtil.readLine("请再次输入密码确认：")));
            } else {
                ViewUtil.showResult(Result.fail("无效的菜单序号，请输入 1、2 或 0。"));
            }
        }
        System.out.println("系统已退出，感谢使用。");
    }

    /** 打印系统横幅。 */
    private void showBanner() {
        System.out.println("==================================================");
        System.out.println("   校园资源预约管理系统  V4.2（注解 + AOP 操作日志）");
        System.out.println("==================================================");
        System.out.println("内置管理员账号：admin / 123456");
        System.out.println("分层：view → controller → service → dao");
    }

    /** 打印首页菜单。 */
    private void showMenu() {
        ViewUtil.newLine();
        System.out.println("---------------- 首页菜单 ----------------");
        System.out.println("  1. 登录");
        System.out.println("  2. 注册");
        System.out.println("  0. 退出系统");
        System.out.println("------------------------------------------");
    }

    /** 登录并根据角色进入不同视图。 */
    private void doLogin() {
        Result<User> result = userController.login(
                ViewUtil.readLine("请输入账号："), ViewUtil.readLine("请输入密码："));
        ViewUtil.showResult(result);
        if (!result.isSuccess()) {
            return;
        }
        User user = result.getData();
        if (user.isAdmin()) {
            new AdminView().show(user);
        } else {
            new StudentView().show(user);
        }
    }
}
