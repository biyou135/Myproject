package com.campus.dao;

import com.campus.entity.OperationLogRecord;
import com.campus.common.storage.StorageFactory;
import com.campus.common.storage.TextStorage;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * V4.2 操作日志数据访问层：负责 operation_log.txt 的读写。
 *
 * @author 课程设计
 * @version V4.2
 */
public class OperationLogDao {

    /** 日志文件 */
    private static final String FILE = "operation_log.txt";

    /** 分隔符 */
    private static final String SEPARATOR = ",";

    /** 时间格式 */
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 文本存储（适配器 + 装饰器组合） */
    private static final TextStorage STORAGE = StorageFactory.getStorage();

    /** 饿汉式单例 */
    private static final OperationLogDao INSTANCE = new OperationLogDao();

    /** 私有构造。 */
    private OperationLogDao() {
    }

    /**
     * 获取日志 DAO 单例。
     *
     * @return 唯一实例
     */
    public static OperationLogDao getInstance() {
        return INSTANCE;
    }

    /**
     * 读取全部日志。
     *
     * @return 日志列表
     */
    public List<OperationLogRecord> findAll() {
        List<OperationLogRecord> logs = new ArrayList<OperationLogRecord>();
        for (String line : STORAGE.readLines(FILE)) {
            OperationLogRecord record = parse(line);
            if (record != null) {
                logs.add(record);
            }
        }
        return logs;
    }

    /**
     * 覆盖写入全部日志。
     *
     * @param logs 日志列表
     */
    public void saveAll(List<OperationLogRecord> logs) {
        List<String> lines = new ArrayList<String>();
        for (OperationLogRecord log : logs) {
            lines.add(log.getLogId() + SEPARATOR + log.getOperatorUsername() + SEPARATOR
                    + log.getOperationType() + SEPARATOR + log.getDescription() + SEPARATOR
                    + log.getMethodName() + SEPARATOR + log.getParams() + SEPARATOR
                    + log.isSuccess() + SEPARATOR + log.getErrorMsg() + SEPARATOR
                    + (log.getOperateTime() == null ? "" : log.getOperateTime().format(FORMATTER))
                    + SEPARATOR + log.getCostMillis());
        }
        STORAGE.writeLines(FILE, lines);
    }

    /**
     * 解析一行日志（10 字段）。
     *
     * @param line 文本行
     * @return 日志对象；格式非法返回 null
     */
    private OperationLogRecord parse(String line) {
        String[] parts = line.split(SEPARATOR, 10);
        if (parts.length < 10) {
            return null;
        }
        try {
            String time = parts[8].trim();
            return new OperationLogRecord(parts[0].trim(), parts[1].trim(), parts[2].trim(),
                    parts[3].trim(), parts[4].trim(), parts[5].trim(),
                    Boolean.parseBoolean(parts[6].trim()), parts[7].trim(),
                    time.isEmpty() ? null : LocalDateTime.parse(time, FORMATTER),
                    Long.parseLong(parts[9].trim()));
        } catch (RuntimeException e) {
            return null;
        }
    }
}
