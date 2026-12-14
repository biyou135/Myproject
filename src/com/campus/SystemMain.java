package com.campus;

import com.campus.view.MainView;
import com.campus.view.ViewUtil;

/**
 * V4.0 程序入口：只负责启动，不含任何业务与界面逻辑。
 *
 * <p>本版本相对 V3.3 的变化（MVC 架构）：
 * <ol>
 *   <li>包结构升级为 view / controller / service / dao / entity / enums / common；</li>
 *   <li>新增 Controller 层：接收参数、调用 Service、把业务异常翻译成 Result；</li>
 *   <li>View 层拆成 MainView / AdminView / StudentView，只依赖 Controller 与 Model；</li>
 *   <li>功能与 V3.3 完全一致，只调整结构与职责。</li>
 * </ol>
 * </p>
 *
 * @author 课程设计
 * @version V4.0
 */
public class SystemMain {

    /**
     * 程序入口。
     *
     * @param args 命令行参数（未使用）
     */
    public static void main(String[] args) {
        ViewUtil.initConsoleEncoding();
        // V5.2 兜底：任何逃逸到最外层的业务异常都转成一行提示
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) ->
                System.out.println("[系统保护] " + throwable.getMessage()));
        // V5.0：注册关闭钩子，保证程序退出时线程池里排队的任务能跑完
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            com.campus.common.util.ThreadPoolUtil.shutdown();
            System.out.println("[线程池] 已关闭：" + com.campus.common.util.ThreadPoolUtil.status());
        }));
        new MainView().start();
    }
}