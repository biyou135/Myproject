package com.campus.common.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * V5.2 配置工具：读取项目根目录下的 config.properties。
 *
 * <p>容错设计（防奔溃）：</p>
 * <ul>
 *   <li>文件不存在 → 全部使用默认值，程序照常运行；</li>
 *   <li>文件读取异常 → 记录提示并退回默认值；</li>
 *   <li>键缺失或值为空 → 返回调用方给的默认值。</li>
 * </ul>
 *
 * @author 课程设计
 * @version V5.2
 */
public final class ConfigUtil {

    /** 配置文件名 */
    private static final String CONFIG_FILE = "config.properties";

    /** 是否使用数据库存储 */
    public static final String KEY_STORAGE_TYPE = "storage.type";

    /** 文件存储的取值 */
    public static final String STORAGE_FILE = "file";

    /** 数据库存储的取值 */
    public static final String STORAGE_DB = "db";

    /** 已加载的配置 */
    private static final Properties PROPERTIES = new Properties();

    /** 加载失败原因（为空表示正常） */
    private static String loadMessage = "已使用默认配置";

    static {
        load();
    }

    /** 工具类禁止实例化。 */
    private ConfigUtil() {
    }

    /** 加载配置文件。 */
    private static void load() {
        try (InputStream in = new FileInputStream(CONFIG_FILE)) {
            PROPERTIES.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            loadMessage = "已加载 " + CONFIG_FILE;
        } catch (IOException e) {
            // 配置文件缺失或不可读：不抛出异常，退回默认值
            loadMessage = "未找到 " + CONFIG_FILE + "，全部使用默认配置（storage.type=file）";
        }
    }

    /**
     * 读取配置项。
     *
     * @param key          键
     * @param defaultValue 默认值
     * @return 配置值
     */
    public static String get(String key, String defaultValue) {
        String value = PROPERTIES.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        return value.trim();
    }

    /**
     * 读取配置项（无默认值）。
     *
     * @param key 键
     * @return 配置值；不存在返回空串
     */
    public static String get(String key) {
        return get(key, "");
    }

    /**
     * 获取当前配置的存储类型，非法值自动降级为 file。
     *
     * @return 「file」或「db」
     */
    public static String storageType() {
        String type = get(KEY_STORAGE_TYPE, STORAGE_FILE).toLowerCase();
        if (!STORAGE_DB.equals(type)) {
            if (!STORAGE_FILE.equals(type)) {
                System.out.println("[配置] storage.type=" + type + " 不合法，已回退为 file。");
            }
            return STORAGE_FILE;
        }
        return STORAGE_DB;
    }

    /**
     * 获取加载状态描述。
     *
     * @return 状态文本
     */
    public static String loadMessage() {
        return loadMessage;
    }
}
