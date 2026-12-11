package com.campus.view;

import com.campus.common.Result;
import com.campus.controller.ReserveController;
import com.campus.controller.ResourceController;
import com.campus.entity.User;

/**
 * V4.0 学生视图：浏览资源 + 预约相关操作。
 *
 * @author 课程设计
 * @version V4.0
 */
public class StudentView {

    /** 资源控制器 */
    private final ResourceController resourceController = new ResourceController();

    /** 预约控制器 */
    private final ReserveController reserveController = new ReserveController();

    /**
     * 展示学生菜单，直到退出登录。
     *
     * @param student 当前学生
     */
    public void show(User student) {
        boolean running = true;
        while (running) {
            ViewUtil.newLine();
            System.out.println("-------------- 学生菜单 --------------");
            System.out.println("  1. 查看可预约资源");
            System.out.println("  2. 按名称搜索可预约资源");
            System.out.println("  3. 提交预约申请");
            System.out.println("  4. 我的预约列表（含审核结果与驳回原因）");
            System.out.println("  5. 取消预约");
            System.out.println("  0. 退出登录");
            System.out.println("--------------------------------------");
            String choice = ViewUtil.readLine("请选择功能：");
            if (choice == null || "0".equals(choice)) {
                return;
            }
            dispatch(student, choice);
        }
    }

    /**
     * 菜单分发。
     *
     * @param student 当前学生
     * @param choice  菜单序号
     */
    private void dispatch(User student, String choice) {
        if ("1".equals(choice)) {
            ViewUtil.showResult(resourceController.listAvailable());
        } else if ("2".equals(choice)) {
            ViewUtil.showResult(resourceController.searchAvailable(
                    ViewUtil.readLine("请输入资源名称关键字：")));
        } else if ("3".equals(choice)) {
            ViewUtil.showResult(reserveController.submit(student,
                    ViewUtil.readLine("请输入要预约的资源编号："),
                    ViewUtil.readLine("预约开始时间（yyyy-MM-dd HH:mm）："),
                    ViewUtil.readLine("预约结束时间（yyyy-MM-dd HH:mm）："),
                    ViewUtil.readLine("预约备注（可留空）：")));
        } else if ("4".equals(choice)) {
            ViewUtil.showResult(reserveController.listMine(student));
        } else if ("5".equals(choice)) {
            ViewUtil.showResult(reserveController.cancel(student,
                    ViewUtil.readLine("请输入要取消的预约记录编号：")));
        } else {
            ViewUtil.showResult(Result.fail("无效的菜单序号，请输入 1~5 或 0。"));
        }
    }
}
