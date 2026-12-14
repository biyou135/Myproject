package com.campus.common.storage;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * V5.1 装饰器模式：在不修改 {@link FileStorageAdapter} 的前提下，给它加上「读写次数统计」。
 *
 * <p>装饰器与被装饰者实现同一接口，因此可以一层层套：
 * {@code new StatStorageDecorator(new FileStorageAdapter())}。
 * 调用方拿到的仍是 TextStorage，完全感觉不到多了一层。</p>
 *
 * <p>相比继承的优势：想再加「写前备份」只需再套一个装饰器，不会产生
 * 「统计 + 备份 + 加密」的类爆炸。</p>
 *
 * @author 课程设计
 * @version V5.1
 */
public class StatStorageDecorator implements TextStorage {

    /** 被装饰的存储 */
    private final TextStorage delegate;

    /** 累计读次数 */
    private final AtomicLong readCount = new AtomicLong();

    /** 累计写次数 */
    private final AtomicLong writeCount = new AtomicLong();

    /**
     * 构造装饰器。
     *
     * @param delegate 被装饰的存储实现
     */
    public StatStorageDecorator(TextStorage delegate) {
        if (delegate == null) {
            throw new IllegalArgumentException("被装饰的存储不能为空");
        }
        this.delegate = delegate;
    }

    @Override
    public List<String> readLines(String fileName) {
        readCount.incrementAndGet();
        return delegate.readLines(fileName);
    }

    @Override
    public void writeLines(String fileName, List<String> lines) {
        writeCount.incrementAndGet();
        delegate.writeLines(fileName, lines);
    }

    /**
     * 获取累计读次数。
     *
     * @return 读次数
     */
    public long getReadCount() {
        return readCount.get();
    }

    /**
     * 获取累计写次数。
     *
     * @return 写次数
     */
    public long getWriteCount() {
        return writeCount.get();
    }

    /**
     * 输出统计信息。
     *
     * @return 统计文本
     */
    public String stat() {
        return "存储统计[读=" + readCount.get() + " 次, 写=" + writeCount.get() + " 次]";
    }
}
