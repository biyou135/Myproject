package com.campus.dao;

import com.campus.entity.User;
import com.campus.common.storage.StorageFactory;
import com.campus.common.storage.TextStorage;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * V3.1 用户数据访问层：只负责 user.txt 的读写与行格式解析。
 *
 * <p>设计原则（单一职责）：DAO 只管「怎么存」，不判断「存得对不对」；
 * 业务校验一律放在 Service 层。</p>
 *
 * @author 课程设计
 * @version V3.1
 */
public class FileUserDao implements UserDao {

        /** 文本存储（适配器 + 装饰器组合） */
    private static final TextStorage STORAGE = StorageFactory.getStorage();

    /** 饿汉式单例：类加载时即创建，天然线程安全 */
    private static final FileUserDao INSTANCE = new FileUserDao();

/** 用户数据文件 */
    private static final String FILE = "user.txt";

    /** 字段分隔符 */
    private static final String SEPARATOR = ",";

    /** 时间格式 */
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * 读取全部用户。
     *
     * @return 用户列表；文件不存在时为空列表
     */
    @Override
    public List<User> findAll() {
        List<User> users = new ArrayList<User>();
        for (String line : STORAGE.readLines(FILE)) {
            User user = parse(line);
            if (user != null) {
                users.add(user);
            }
        }
        return users;
    }

    /**
     * 覆盖写入全部用户。
     *
     * @param users 用户列表
     */
    @Override
    public void saveAll(List<User> users) {
        List<String> lines = new ArrayList<String>();
        for (User user : users) {
            lines.add(user.getUsername() + SEPARATOR + user.getPassword() + SEPARATOR
                    + user.getRole() + SEPARATOR + user.getRegisterTime().format(FORMATTER));
        }
        STORAGE.writeLines(FILE, lines);
    }

    /**
     * 解析一行用户数据。
     *
     * @param line 文本行
     * @return 用户对象；格式非法返回 null
     */
    private User parse(String line) {
        String[] parts = line.split(SEPARATOR, 4);
        if (parts.length < 4) {
            return null;
        }
        try {
            LocalDateTime registerTime = LocalDateTime.parse(parts[3].trim(), FORMATTER);
            return new User(parts[0].trim(), parts[1].trim(), parts[2].trim(), registerTime);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** 私有构造：外部只能通过 getInstance 或 DaoFactory 获取。 */
    private FileUserDao() {
    }

    /**
     * 获取用户数据访问单例。
     *
     * @return 唯一实例
     */
    public static FileUserDao getInstance() {
        return INSTANCE;
    }
}
