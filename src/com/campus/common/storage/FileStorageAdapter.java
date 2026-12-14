package com.campus.common.storage;

import com.campus.utils.FileUtil;

import java.util.List;

/**
 * V5.1 适配器模式：把既有的 {@link FileUtil}（被适配者）适配成 {@link TextStorage}（目标接口）。
 *
 * <p>为什么用适配器而不是直接改 FileUtil？</p>
 * <ul>
 *   <li>FileUtil 是从任务 4 一路用下来的稳定工具类，已有调用方，不该为了新接口去改它；</li>
 *   <li>接口和实现各自演进：将来换数据库，只加一个 {@code DbStorageAdapter}，FileUtil 一行不动。</li>
 * </ul>
 *
 * <p>适配器在这里额外承担了「写文件串行化」的职责：并发写同一个文件时，
 * 用类级锁保证不会出现两个线程交叉写入导致内容错乱。</p>
 *
 * @author 课程设计
 * @version V5.1
 */
public class FileStorageAdapter implements TextStorage {

    /** 写文件时的类级锁：同一时刻只允许一个线程写盘 */
    private static final Object WRITE_LOCK = new Object();

    @Override
    public List<String> readLines(String fileName) {
        // 读不用加锁：FileUtil 内部用 try-with-resources 独立打开流
        return FileUtil.readAllLines(fileName);
    }

    @Override
    public void writeLines(String fileName, List<String> lines) {
        synchronized (WRITE_LOCK) {
            FileUtil.writeAllLines(fileName, lines);
        }
    }
}
