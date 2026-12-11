package com.campus.view;

import com.campus.common.Result;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;

/**
 * V4.0 视图工具类：控制台读写与结果展示的公共入口。
 *
 * <p>View 层的一切输入输出都收敛在这里，换界面形态时只需要替换本类。</p>
 *
 * @author 课程设计
 * @version V4.0
 */
public final class ViewUtil {

    /** 控制台输入器（全局共用一个，避免多个 Scanner 抢输入流） */
    private static final Scanner SCANNER = new Scanner(System.in);

    /** 工具类禁止实例化。 */
    private ViewUtil() {
    }

    /**
     * 统一控制台输出编码为 UTF-8，避免中文乱码。
     */
    public static void initConsoleEncoding() {
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(new FileOutputStream(FileDescriptor.err), true, StandardCharsets.UTF_8));
    }

    /**
     * 读取一行输入。
     *
     * @param tip 提示语
     * @return 去空格后的内容；输入流结束返回 null
     */
    public static String readLine(String tip) {
        System.out.print(tip);
        if (!SCANNER.hasNextLine()) {
            return null;
        }
        return SCANNER.nextLine().trim();
    }

    /**
     * 展示业务结果：成功打印提示并按类型展示数据，失败只打印提示。
     *
     * @param result 业务结果
     */
    public static void showResult(Result<?> result) {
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
     * 输出空行与分隔线，统一菜单样式。
     */
    public static void newLine() {
        System.out.println();
    }
}
