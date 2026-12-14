package com.campus.view;

import com.campus.common.Result;
import com.campus.controller.LogController;
import com.campus.controller.ReserveController;
import com.campus.controller.ResourceController;
import com.campus.entity.CampusResource;
import com.campus.entity.ReserveRecord;
import com.campus.entity.User;

/**
 * V4.0 管理员视图：资源管理 + 预约审核。
 *
 * @author 课程设计
 * @version V4.0
 */
public class AdminView {

    /** 资源控制器 */
    private final ResourceController resourceController = new ResourceController();

    /** 预约控制器 */
    private final ReserveController reserveController = new ReserveController();

    /** 日志控制器 */
    private final LogController logController = new LogController();

    /**
     * 展示管理员菜单，直到退出登录。
     *
     * @param admin 当前管理员
     */
    public void show(User admin) {
        boolean running = true;
        while (running) {
            ViewUtil.newLine();
            System.out.println("------------- 管理员菜单 -------------");
            System.out.println("  1. 新增校园资源");
            System.out.println("  2. 查询全部资源");
            System.out.println("  3. 修改资源信息");
            System.out.println("  4. 删除资源");
            System.out.println("  5. 资源条件查询");
            System.out.println("  6. 查看全部预约");
            System.out.println("  7. 查看待审核预约");
            System.out.println("  8. 审核通过");
            System.out.println("  9. 审核驳回");
            System.out.println(" 10. 预约条件查询");
            System.out.println(" 11. 按资源统计预约情况");
            System.out.println(" 12. 热门资源排行 TopN");
            System.out.println(" 13. 按用户统计预约情况");
            System.out.println(" 14. 全局预约状态汇总");
            System.out.println(" 15. 查询全部操作日志");
            System.out.println(" 16. 按操作人筛选日志");
            System.out.println(" 17. 并发预约压测（线程池）");
            System.out.println(" 18. 查看线程池与存储统计");
            System.out.println("  0. 退出登录");
            System.out.println("--------------------------------------");
            String choice = ViewUtil.readLine("请选择功能：");
            if (choice == null || "0".equals(choice)) {
                return;
            }
            dispatch(admin, choice);
        }
    }

    /**
     * 菜单分发。
     *
     * @param admin  当前管理员
     * @param choice 菜单序号
     */
    private void dispatch(User admin, String choice) {
        if ("1".equals(choice)) {
            System.out.println("--- 新增校园资源（各字段不要输入英文逗号）---");
            ViewUtil.showResult(resourceController.add(admin,
                    ViewUtil.readLine("资源名称："),
                    ViewUtil.readLine("资源类型（教室 / 实验室 / 设备 / 场地）："),
                    ViewUtil.readLine("位置描述："),
                    ViewUtil.readLine("资源描述（可留空）：")));
        } else if ("2".equals(choice)) {
            ViewUtil.showResult(resourceController.listAll(admin));
        } else if ("3".equals(choice)) {
            updateResource(admin);
        } else if ("4".equals(choice)) {
            ViewUtil.showResult(resourceController.delete(admin,
                    ViewUtil.readLine("请输入要删除的资源编号：")));
        } else if ("5".equals(choice)) {
            ViewUtil.showResult(resourceController.query(admin,
                    ViewUtil.readLine("状态筛选（1.可预约 2.占用 3.停用，留空表示不限）："),
                    ViewUtil.readLine("名称关键字（留空表示不限）：")));
        } else if ("6".equals(choice)) {
            ViewUtil.showResult(reserveController.listAll(admin));
        } else if ("7".equals(choice)) {
            ViewUtil.showResult(reserveController.listPending(admin));
        } else if ("8".equals(choice)) {
            ViewUtil.showResult(reserveController.auditPass(admin,
                    ViewUtil.readLine("请输入要审核通过的预约记录编号：")));
        } else if ("9".equals(choice)) {
            rejectReserve(admin);
        } else if ("10".equals(choice)) {
            ViewUtil.showResult(reserveController.query(admin,
                    ViewUtil.readLine("资源编号（留空表示不限）："),
                    ViewUtil.readLine("申请人账号（留空表示不限）："),
                    ViewUtil.readLine("状态（1.待审核 2.已通过 3.已驳回 4.已取消，留空表示不限）：")));
        } else if ("11".equals(choice)) {
            ViewUtil.showResult(reserveController.statByResource(admin));
        } else if ("12".equals(choice)) {
            String topText = ViewUtil.readLine("请输入要查看的 TopN（正整数）：");
            ViewUtil.showResult(reserveController.hotResources(admin, parseIntOrZero(topText)));
        } else if ("13".equals(choice)) {
            ViewUtil.showResult(reserveController.statByUser(admin));
        } else if ("14".equals(choice)) {
            ViewUtil.showResult(reserveController.statusSummary(admin));
        } else if ("15".equals(choice)) {
            ViewUtil.showResult(logController.listAll(admin));
        } else if ("16".equals(choice)) {
            ViewUtil.showResult(logController.listByUser(admin,
                    ViewUtil.readLine("请输入要筛选的操作人账号：")));
        } else if ("17".equals(choice)) {
            String resourceId = ViewUtil.readLine("请输入压测用的资源编号：");
            ViewUtil.showResult(reserveController.stressTest(admin, resourceId,
                    parseIntOrZero(ViewUtil.readLine("请输入并发线程数（1~50）："))));
        } else if ("18".equals(choice)) {
            System.out.println("  " + com.campus.common.util.ThreadPoolUtil.status());
            System.out.println("  " + com.campus.common.storage.StorageFactory.stat());
        } else {
            ViewUtil.showResult(Result.fail("无效的菜单序号，请输入 1~18 或 0。"));
        }
    }

    /**
     * 修改资源：先查再改，逐项留空表示不变。
     *
     * @param admin 当前管理员
     */
    private void updateResource(User admin) {
        String id = ViewUtil.readLine("请输入要修改的资源编号：");
        Result<CampusResource> found = resourceController.findById(id == null ? "" : id.trim());
        if (!found.isSuccess()) {
            ViewUtil.showResult(found);
            return;
        }
        System.out.println("当前信息：" + found.getData());
        System.out.println("（直接回车表示该项不变）");
        ViewUtil.showResult(resourceController.update(admin, id.trim(),
                ViewUtil.readLine("新名称："),
                ViewUtil.readLine("新类型："),
                ViewUtil.readLine("新位置："),
                ViewUtil.readLine("新状态（1.可预约 2.占用 3.停用，留空不变）：")));
    }

    /**
     * 审核驳回：必须填写驳回原因。
     *
     * @param admin 当前管理员
     */
    private void rejectReserve(User admin) {
        String recordId = ViewUtil.readLine("请输入要驳回的预约记录编号：");
        Result<ReserveRecord> found = reserveController.findById(recordId);
        if (!found.isSuccess()) {
            ViewUtil.showResult(found);
            return;
        }
        System.out.println("待驳回记录：" + found.getData());
        ViewUtil.showResult(reserveController.auditReject(admin, recordId,
                ViewUtil.readLine("请输入驳回原因：")));
    }

    /**
     * 把文本安全地转成整数（统计菜单用），非法输入返回 0。
     *
     * @param text 文本
     * @return 整数或 0
     */
    private int parseIntOrZero(String text) {
        try {
            return Integer.parseInt(text == null ? "" : text.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
