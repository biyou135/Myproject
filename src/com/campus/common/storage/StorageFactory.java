package com.campus.common.storage;

/**
 * V5.1 存储工厂：统一返回「文件适配器 + 统计装饰器」组合后的存储对象。
 *
 * <p>组装顺序：{@code TextStorage} ← {@link StatStorageDecorator} ← {@link FileStorageAdapter}。
 * 调用方只看到 TextStorage，装饰器与适配器对它是透明的。</p>
 *
 * @author 课程设计
 * @version V5.1
 */
public final class StorageFactory {

    /** 唯一的文件存储（带统计装饰） */
    private static final StatStorageDecorator STORAGE =
            new StatStorageDecorator(new FileStorageAdapter());

    /** 工厂禁止实例化。 */
    private StorageFactory() {
    }

    /**
     * 获取文本存储。
     *
     * @return 带统计装饰的文件存储
     */
    public static TextStorage getStorage() {
        return STORAGE;
    }

    /**
     * 获取存储统计（便于演示装饰器确实在工作）。
     *
     * @return 统计文本
     */
    public static String stat() {
        return STORAGE.stat();
    }
}
