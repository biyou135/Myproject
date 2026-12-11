package com.campus;

import com.campus.dao.ReserveRecordDao;
import com.campus.exception.BusinessException;
import com.campus.service.ReserveRecordService;
import com.campus.service.ResourceService;
import com.campus.service.UserService;
import com.campus.ui.console.ConsoleView;

/**
 * V3.1 程序入口：唯一的「组装点」（composition root）。
 *
 * <p>本版本相对 V3.0 的变化（三层架构重构）：
 * <ol>
 *   <li>按固定包结构拆分：{@code ui.console} / {@code service} / {@code dao} /
 *       {@code entity} / {@code exception} / {@code utils}；</li>
 *   <li>调用链严格为 UI → Service → DAO，禁止跨层反向调用；</li>
 *   <li>依赖全部在这里组装后用构造器注入，视图层不再 import 任何 Dao；</li>
 *   <li>功能与 V3.0 完全一致，只调整结构与职责。</li>
 * </ol>
 * </p>
 *
 * @author 课程设计
 * @version V3.1
 */
public class SystemMain {

    /**
     * 程序入口：组装依赖 → 启动控制台。
     *
     * <p>注意这里只做「谁依赖谁」的接线，不含任何业务逻辑。
     * 把组装集中在一处，是为了让 ui / service / dao 三层彼此不知道对方怎么被造出来。</p>
     *
     * @param args 命令行参数（未使用）
     */
    public static void main(String[] args) {
        ConsoleView.initConsoleEncoding();
        try {
            // 资源业务与预约业务必须共享同一个 ResourceService 实例，否则内存中的
            // 资源状态会分裂成两份
            ResourceService resourceService = new ResourceService();
            ReserveRecordService reserveService =
                    new ReserveRecordService(new ReserveRecordDao(), resourceService);
            UserService userService = new UserService();

            new ConsoleView(userService, resourceService, reserveService).start();
        } catch (BusinessException e) {
            System.out.println("操作失败：" + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("系统异常：操作未能完成，请联系管理员。");
        }
    }
}
