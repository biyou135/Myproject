package com.campus.common.util;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * V5.0 自定义线程池工具：统一管理异步任务（日志落盘、统计计算、并发压测）。
 *
 * <p>为什么不用 {@code Executors.newFixedThreadPool}？
 * 它用的是无界队列，任务堆积时可能把内存撑爆；直接用 {@link ThreadPoolExecutor}
 * 可以显式指定「核心线程数 / 最大线程数 / 有界队列 / 拒绝策略」。
 * </p>
 *
 * <p>设计原则（单一职责）：本类只管「任务怎么排队执行」，不管任务本身干什么。</p>
 *
 * @author 课程设计
 * @version V5.0
 */
public final class ThreadPoolUtil {

    /** 核心线程数：常驻，处理日常异步任务 */
    private static final int CORE_POOL_SIZE = 2;

    /** 最大线程数：队列满且核心线程忙时才扩容 */
    private static final int MAX_POOL_SIZE = 4;

    /** 队列容量：有界，防止任务无限堆积 */
    private static final int QUEUE_CAPACITY = 200;

    /** 空闲线程存活时间（秒） */
    private static final long KEEP_ALIVE_SECONDS = 30L;

    /** 全局唯一线程池 */
    private static final ThreadPoolExecutor EXECUTOR;

    static {
        ThreadFactory factory = new ThreadFactory() {
            private final AtomicInteger counter = new AtomicInteger(1);

            @Override
            public Thread newThread(Runnable runnable) {
                Thread thread = new Thread(runnable, "campus-async-" + counter.getAndIncrement());
                // 设为守护线程：主程序退出时不阻塞 JVM
                thread.setDaemon(true);
                return thread;
            }
        };
        EXECUTOR = new ThreadPoolExecutor(CORE_POOL_SIZE, MAX_POOL_SIZE, KEEP_ALIVE_SECONDS,
                TimeUnit.SECONDS, new ArrayBlockingQueue<Runnable>(QUEUE_CAPACITY), factory,
                new ThreadPoolExecutor.AbortPolicy());
    }

    /** 工具类禁止实例化。 */
    private ThreadPoolUtil() {
    }

    /**
     * 提交一个异步任务。
     *
     * @param task 任务
     * @return 提交成功返回 true；线程池已关闭或队列满返回 false
     */
    public static boolean submit(Runnable task) {
        if (task == null) {
            return false;
        }
        try {
            EXECUTOR.execute(task);
            return true;
        } catch (RejectedExecutionException e) {
            // 队列满 / 已关闭：降级为同步执行，保证任务不丢
            task.run();
            return false;
        }
    }

    /**
     * 异步执行并等待全部完成（压测用）。
     *
     * @param tasks 任务数组
     * @return 实际执行的任务数
     */
    public static int invokeAllAndWait(Runnable[] tasks) {
        java.util.concurrent.CountDownLatch latch =
                new java.util.concurrent.CountDownLatch(tasks.length);
        for (Runnable task : tasks) {
            submit(() -> {
                try {
                    task.run();
                } finally {
                    latch.countDown();
                }
            });
        }
        try {
            latch.await(30, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return tasks.length;
    }

    /**
     * 关闭线程池：等待已提交任务执行完（最多 5 秒）。
     */
    public static void shutdown() {
        EXECUTOR.shutdown();
        try {
            if (!EXECUTOR.awaitTermination(5, TimeUnit.SECONDS)) {
                EXECUTOR.shutdownNow();
            }
        } catch (InterruptedException e) {
            EXECUTOR.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 异步执行一个有返回值的计算任务，并等待结果（异步统计用）。
     *
     * @param supplier 计算任务
     * @param <T>      结果类型
     * @return 计算结果；执行异常返回 null
     */
    public static <T> T submitAndGet(java.util.function.Supplier<T> supplier) {
        java.util.concurrent.FutureTask<T> task = new java.util.concurrent.FutureTask<>(supplier::get);
        if (!submit(task)) {
            // 降级：线程池不可用时同步算
            return supplier.get();
        }
        try {
            return task.get(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 获取线程池状态描述（便于演示与日志）。
     *
     * @return 状态文本
     */
    public static String status() {
        return "线程池[核心=" + EXECUTOR.getCorePoolSize() + ", 最大=" + EXECUTOR.getMaximumPoolSize()
                + ", 活跃=" + EXECUTOR.getActiveCount() + ", 累计任务=" + EXECUTOR.getTaskCount()
                + ", 队列=" + EXECUTOR.getQueue().size() + ", 已关闭=" + EXECUTOR.isShutdown() + "]";
    }
}
