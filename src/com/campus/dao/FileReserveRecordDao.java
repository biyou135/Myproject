package com.campus.dao;

import com.campus.entity.ReserveRecord;
import com.campus.enums.ReserveStatus;
import com.campus.common.storage.StorageFactory;
import com.campus.common.storage.TextStorage;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * V5.2 预约记录数据访问的文件实现：文件格式升级为 10 字段（新增驳回原因、审核时间）。
 *
 * <p>新格式：recordId,resourceId,applicant,applyTime,start,end,status,remark,rejectReason,auditTime</p>
 *
 * @author 课程设计
 * @version V5.2
 */
public class FileReserveRecordDao implements ReserveRecordDao {

        /** 文本存储（适配器 + 装饰器组合） */
    private static final TextStorage STORAGE = StorageFactory.getStorage();

    /** 饿汉式单例：类加载时即创建，天然线程安全 */
    private static final FileReserveRecordDao INSTANCE = new FileReserveRecordDao();

/** 预约记录数据文件 */
    private static final String FILE = "reserve.txt";

    /** 字段分隔符 */
    private static final String SEPARATOR = ",";

    /** 时间格式 */
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** 空审计时间占位符（待审核时没有审核时间） */
    private static final String EMPTY_TIME = "";

    /**
     * 读取全部预约记录。
     *
     * @return 预约记录列表
     */
    @Override
    public List<ReserveRecord> findAll() {
        List<ReserveRecord> records = new ArrayList<ReserveRecord>();
        for (String line : STORAGE.readLines(FILE)) {
            ReserveRecord record = parse(line);
            if (record != null) {
                records.add(record);
            }
        }
        return records;
    }

    /**
     * 覆盖写入全部预约记录。
     *
     * @param records 预约记录列表
     */
    @Override
    public void saveAll(List<ReserveRecord> records) {
        List<String> lines = new ArrayList<String>();
        for (ReserveRecord record : records) {
            String auditTime = record.getAuditTime() == null
                    ? EMPTY_TIME : record.getAuditTime().format(FORMATTER);
            lines.add(record.getRecordId() + SEPARATOR + record.getResourceId() + SEPARATOR
                    + record.getApplicantUsername() + SEPARATOR + record.getApplyTime().format(FORMATTER)
                    + SEPARATOR + record.getReserveStartTime().format(FORMATTER)
                    + SEPARATOR + record.getReserveEndTime().format(FORMATTER)
                    + SEPARATOR + record.getStatus().name() + SEPARATOR + record.getRemark()
                    + SEPARATOR + record.getRejectReason() + SEPARATOR + auditTime);
        }
        STORAGE.writeLines(FILE, lines);
    }

    /**
     * 解析一行预约数据（10 字段）。
     *
     * @param line 文本行
     * @return 预约记录；字段不足或格式非法返回 null
     */
    private ReserveRecord parse(String line) {
        String[] parts = line.split(SEPARATOR, 10);
        if (parts.length < 10) {
            return null;
        }
        try {
            ReserveStatus status = ReserveStatus.parse(parts[6].trim());
            if (status == null) {
                return null;
            }
            String auditText = parts[9].trim();
            LocalDateTime auditTime = auditText.isEmpty() ? null
                    : LocalDateTime.parse(auditText, FORMATTER);
            return new ReserveRecord(parts[0].trim(), parts[1].trim(), parts[2].trim(),
                    LocalDateTime.parse(parts[3].trim(), FORMATTER),
                    LocalDateTime.parse(parts[4].trim(), FORMATTER),
                    LocalDateTime.parse(parts[5].trim(), FORMATTER),
                    status, parts[7].trim(), parts[8].trim(), auditTime);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** 私有构造：外部只能通过 getInstance 或 DaoFactory 获取。 */
    private FileReserveRecordDao() {
    }

    /**
     * 获取预约记录数据访问单例。
     *
     * @return 唯一实例
     */
    public static FileReserveRecordDao getInstance() {
        return INSTANCE;
    }
}
