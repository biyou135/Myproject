package com.campus.dao;

import com.campus.entity.ReserveRecord;
import com.campus.entity.ReserveStatus;
import com.campus.utils.FileUtil;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * V3.1 预约记录数据访问层：只负责 reserve.txt 的读写与行格式解析。
 *
 * @author 课程设计
 * @version V3.1
 */
public class ReserveRecordDao {

    /** 预约记录数据文件 */
    private static final String FILE = "reserve.txt";

    /** 字段分隔符 */
    private static final String SEPARATOR = ",";

    /** 时间格式 */
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 读取全部预约记录。
     *
     * @return 预约记录列表
     */
    public List<ReserveRecord> findAll() {
        List<ReserveRecord> records = new ArrayList<ReserveRecord>();
        for (String line : FileUtil.readAllLines(FILE)) {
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
    public void saveAll(List<ReserveRecord> records) {
        List<String> lines = new ArrayList<String>();
        for (ReserveRecord record : records) {
            lines.add(record.getRecordId() + SEPARATOR + record.getResourceId() + SEPARATOR
                    + record.getApplicantUsername() + SEPARATOR + record.getApplyTime().format(FORMATTER)
                    + SEPARATOR + record.getReserveStartTime().format(FORMATTER)
                    + SEPARATOR + record.getReserveEndTime().format(FORMATTER)
                    + SEPARATOR + record.getStatus().name() + SEPARATOR + record.getRemark());
        }
        FileUtil.writeAllLines(FILE, lines);
    }

    /**
     * 解析一行预约数据：recordId,resourceId,applicant,applyTime,start,end,status,remark。
     *
     * @param line 文本行
     * @return 预约记录；格式非法返回 null
     */
    private ReserveRecord parse(String line) {
        String[] parts = line.split(SEPARATOR, 8);
        if (parts.length < 8) {
            return null;
        }
        try {
            ReserveStatus status = ReserveStatus.parse(parts[6].trim());
            if (status == null) {
                return null;
            }
            return new ReserveRecord(parts[0].trim(), parts[1].trim(), parts[2].trim(),
                    LocalDateTime.parse(parts[3].trim(), FORMATTER),
                    LocalDateTime.parse(parts[4].trim(), FORMATTER),
                    LocalDateTime.parse(parts[5].trim(), FORMATTER),
                    status, parts[7].trim());
        } catch (RuntimeException e) {
            return null;
        }
    }
}

