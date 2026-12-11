package com.campus.ui.console;

import com.campus.entity.User;
import com.campus.exception.BusinessException;
import com.campus.service.ReserveRecordService;
import com.campus.service.ResourceService;
import com.campus.service.UserService;
import com.campus.utils.Result;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;

/**
 * V3.1 控制台视图层（MVC 之前的三层 UI）：只负责收集输入、调用 Service、展示结果。
 *
 * <p>层次约束：UI → Service，不直接 new DAO、不写业务判断。</p>
 *
 * @author 课程设计
 * @version V3.1
 */
public class ConsoleView {

    /** 用户业务 */
    private final UserService userService;

    /** 资源业务 */
    private final ResourceService resourceService;

    /** 预约业务（与资源业务共享同一个 ResourceService 实例，保证内存状态一致） */
    private final ReserveRecordService reserveService;

    /**
     * 构造视图层。
     *
     * <p>三个业务对象全部由入口 {@code SystemMain} 组装好后注入，视图层不 new 任何
     * Service / Dao —— 组装点只有一处，层与层之间只靠构造器传递依赖。</p>
     *
     * @param userService     用户业务
     * @param resourceService 资源业务
     * @param reserveService  预约业务
     */
    public ConsoleView(UserService userService, ResourceService resourceService,
                       ReserveRecordService reserveService) {
        this.userService = userService;
        this.resourceService = resourceService;
        this.reserveService = reserveService;
    }

    /** 控制台输入器 */
    private final Scanner scanner = new Scanner(System.in);

    /**
     * 统一控制台输出编码为 UTF-8，避免中文乱码。
     *
     * <p>JDK 18 起 {@code System.out} 使用 {@code stdout.encoding}（中文 Windows 默认 GBK），
     * 而 IntelliJ IDEA 控制台按 UTF-8 解码，两者不一致就会显示成乱码。</p>
     */
    public static void initConsoleEncoding() {
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(new FileOutputStream(FileDescriptor.err), true, StandardCharsets.UTF_8));
    }

    /**
     * 启动控制台：加载数据 → 首页菜单 → 登录后进入角色菜单。
     */
    public void start() {
        int userCount = userService.load();
        int resourceCount = resourceService.load();
        int recordCount = reserveService.load();
        System.out.println("[持久化] 已加载 " + userCount + " 个用户、" + resourceCount
                + " 条资源、" + recordCount + " 条预约记录。");
        showBanner();
        boolean running = true;
        while (running) {
            showMainMenu();
            String choice = readLine("请选择功能：");
            if (choice == null) {
                break;
            }
            if ("0".equals(choice)) {
                running = false;
                continue;
            }
            try {
                if ("1".equals(choice)) {
                    Result<User> loginResult = userService.login(readLine("请输入账号："), readLine("请输入密码："));
                    showResult(loginResult);
                    if (loginResult.isSuccess()) {
                        User user = loginResult.getData();
                        if (user.isAdmin()) {
                            showAdminMenu(user);
                        } else {
                            showStudentMenu(user);
                        }
                    }
                } else if ("2".equals(choice)) {
                    showResult(userService.register(readLine("请输入注册账号："),
                            readLine("请输入注册密码（长度不少于 6 位）："),
                            readLine("请再次输入密码确认：")));
                } else {
                    showResult(Result.fail("无效的菜单序号，请输入 1、2 或 0。"));
                }
            } catch (BusinessException e) {
                showResult(Result.fail(e.getMessage()));
            } catch (RuntimeException e) {
                showResult(Result.fail("系统异常：操作未能完成，请稍后重试。"));
            }
        }
        System.out.println("系统已退出，感谢使用。");
        scanner.close();
    }

    /** 打印横幅。 */
    private void showBanner() {
        System.out.println("==================================================");
        System.out.println("   校园资源预约管理系统  V3.1（三层架构）");
        System.out.println("==================================================");
        System.out.println("内置管理员账号：admin / 123456");
        System.out.println("分层：ui.console → service → dao");
    }

    /** 打印首页菜单。 */
    private void showMainMenu() {
        System.out.println();
        System.out.println("---------------- 首页菜单 ----------------");
        System.out.println("  1. 登录");
        System.out.println("  2. 注册");
        System.out.println("  0. 退出系统");
        System.out.println("------------------------------------------");
    }

    /**
     * 管理员菜单。
     *
     * @param admin 当前管理员
     */
    private void showAdminMenu(User admin) {
        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("------------- 管理员菜单 -------------");
            System.out.println("  1. 新增校园资源");
            System.out.println("  2. 查询全部资源");
            System.out.println("  3. 修改资源信息");
            System.out.println("  4. 删除资源");
            System.out.println("  5. 资源条件查询");
            System.out.println("  6. 查询全部预约记录");
            System.out.println("  7. 审核预约");
            System.out.println("  8. 预约条件查询");
            System.out.println("  0. 退出登录");
            System.out.println("--------------------------------------");
            String choice = readLine("请选择功能：");
            if (choice == null) {
                return;
            }
            if ("0".equals(choice)) {
                running = false;
                continue;
            }
            try {
                dispatchAdmin(admin, choice);
            } catch (BusinessException e) {
                showResult(Result.fail(e.getMessage()));
            } catch (RuntimeException e) {
                showResult(Result.fail("系统异常：操作未能完成，请稍后重试。"));
            }
        }
    }

    /**
     * 管理员菜单分发。
     *
     * @param admin  当前管理员
     * @param choice 菜单序号
     */
    private void dispatchAdmin(User admin, String choice) {
        if ("1".equals(choice)) {
            System.out.println("--- 新增校园资源（各字段不要输入英文逗号）---");
            showResult(resourceService.add(admin, readLine("资源名称："),
                    readLine("资源类型（教室 / 实验室 / 设备 / 场地）："),
                    readLine("位置描述："), readLine("资源描述（可留空）：")));
        } else if ("2".equals(choice)) {
            showResult(resourceService.listAll(admin));
        } else if ("3".equals(choice)) {
            String id = readLine("请输入要修改的资源编号：");
            Result<com.campus.entity.CampusResource> found = resourceService.findById(id == null ? "" : id.trim());
            if (!found.isSuccess()) {
                showResult(found);
                return;
            }
            System.out.println("当前信息：" + found.getData());
            System.out.println("（直接回车表示该项不变）");
            showResult(resourceService.update(admin, id.trim(), readLine("新名称："), readLine("新类型："),
                    readLine("新位置："), readLine("新状态（1.可预约 2.占用 3.停用，留空不变）：")));
        } else if ("4".equals(choice)) {
            showResult(resourceService.delete(admin, readLine("请输入要删除的资源编号：")));
        } else if ("5".equals(choice)) {
            showResult(resourceService.query(admin,
                    readLine("状态筛选（1.可预约 2.占用 3.停用，留空表示不限）："),
                    readLine("名称关键字（留空表示不限）：")));
        } else if ("6".equals(choice)) {
            showResult(reserveService.listAll(admin));
        } else if ("7".equals(choice)) {
            String recordId = readLine("请输入要审核的预约记录编号：");
            Result<com.campus.entity.ReserveRecord> found = reserveService.findById(recordId);
            if (!found.isSuccess()) {
                showResult(found);
                return;
            }
            System.out.println("待审核记录：" + found.getData());
            String action = readLine("请选择审核结果（1.通过 2.驳回）：");
            if ("1".equals(action)) {
                showResult(reserveService.audit(admin, recordId, true));
            } else if ("2".equals(action)) {
                showResult(reserveService.audit(admin, recordId, false));
            } else {
                showResult(Result.fail("无效的审核选项，请输入 1 或 2。"));
            }
        } else if ("8".equals(choice)) {
            showResult(reserveService.query(admin, readLine("资源编号（留空表示不限）："),
                    readLine("申请人账号（留空表示不限）："),
                    readLine("状态（1.待审核 2.已通过 3.已驳回 4.已取消，留空表示不限）：")));
        } else {
            showResult(Result.fail("无效的菜单序号，请输入 1~8 或 0。"));
        }
    }

    /**
     * 学生菜单。
     *
     * @param student 当前学生
     */
    private void showStudentMenu(User student) {
        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("-------------- 学生菜单 --------------");
            System.out.println("  1. 查看可预约资源");
            System.out.println("  2. 按名称搜索可预约资源");
            System.out.println("  3. 提交预约申请");
            System.out.println("  4. 我的预约列表");
            System.out.println("  5. 取消预约");
            System.out.println("  0. 退出登录");
            System.out.println("--------------------------------------");
            String choice = readLine("请选择功能：");
            if (choice == null) {
                return;
            }
            if ("0".equals(choice)) {
                running = false;
                continue;
            }
            try {
                dispatchStudent(student, choice);
            } catch (BusinessException e) {
                showResult(Result.fail(e.getMessage()));
            } catch (RuntimeException e) {
                showResult(Result.fail("系统异常：操作未能完成，请稍后重试。"));
            }
        }
    }

    /**
     * 学生菜单分发。
     *
     * @param student 当前学生
     * @param choice  菜单序号
     */
    private void dispatchStudent(User student, String choice) {
        if ("1".equals(choice)) {
            showResult(resourceService.listAvailable());
        } else if ("2".equals(choice)) {
            String keyword = readLine("请输入资源名称关键字：");
            showResult(resourceService.filter(com.campus.entity.ResourceStatus.AVAILABLE,
                    keyword == null ? "" : keyword.trim()));
        } else if ("3".equals(choice)) {
            showResult(reserveService.submit(student, readLine("请输入要预约的资源编号："),
                    readLine("预约开始时间（yyyy-MM-dd HH:mm）："),
                    readLine("预约结束时间（yyyy-MM-dd HH:mm）："),
                    readLine("预约备注（可留空）：")));
        } else if ("4".equals(choice)) {
            showResult(reserveService.listMine(student));
        } else if ("5".equals(choice)) {
            showResult(reserveService.cancel(student, readLine("请输入要取消的预约记录编号：")));
        } else {
            showResult(Result.fail("无效的菜单序号，请输入 1~5 或 0。"));
        }
    }

    /**
     * 统一展示结果。
     *
     * @param result 业务结果
     */
    private void showResult(Result<?> result) {
        if (result == null) {
            return;
        }
        System.out.println((result.isSuccess() ? "[成功] " : "[失败] ") + result.getMsg());
        Object data = result.getData();
        if (data == null) {
            return;
        }
        if (data instanceof List) {
            for (Object item : (List<?>) data) {
                System.out.println("  " + item);
            }
        } else {
            System.out.println("  " + data);
        }
    }

    /**
     * 读取一行控制台输入。
     *
     * @param tip 提示语
     * @return 去空格后的内容；输入流结束返回 null
     */
    private String readLine(String tip) {
        System.out.print(tip);
        if (!scanner.hasNextLine()) {
            return null;
        }
        return scanner.nextLine().trim();
    }
}
