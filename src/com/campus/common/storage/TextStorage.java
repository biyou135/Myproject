package com.campus.common.storage;

import java.util.List;

/**
 * V5.1 文本存储接口：DAO 层依赖这个抽象，而不是具体实现。
 *
 * <p>设计原则（依赖倒置）：DAO 面向接口编程，换存储介质（文件 / 数据库 / 内存）
 * 不需要改 DAO。这也是任务 19 多存储方案的前置接口。</p>
 *
 * @author 课程设计
 * @version V5.1
 */
public interface TextStorage {

    /**
     * 读取全部行。
     *
     * @param fileName 逻辑文件名
     * @return 文本行列表；文件不存在返回空列表
     */
    List<String> readLines(String fileName);

    /**
     * 覆盖写入全部行。
     *
     * @param fileName 逻辑文件名
     * @param lines    文本行
     */
    void writeLines(String fileName, List<String> lines);
}
