package com.campus.dao;

import com.campus.common.BusinessException;
import com.campus.common.config.ConfigUtil;
import com.campus.entity.ReserveRecord;
import com.campus.enums.ReserveStatus;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;

/**
 * V5.2 预约记录数据访问的数据库实现（JDBC）。
 *
 * <p>本实现演示「同一接口、多种存储」：切换只需改 {@code config.properties} 里的
 * {@code storage.type=db}，业务层一行都不用动。</p>
 *
 * <p>容错要求：数据库不可用时不能让程序崩，捕获 {@link SQLException} 后统一
 * 抛出带中文提示的 {@link BusinessException}，控制台看不到任何堆栈。</p>
 *
 * @author 课程设计
 * @version V5.2
 */
public class DbReserveRecordDao implements ReserveRecordDao {

    /** 饿汉式单例 */
    private static final DbReserveRecordDao INSTANCE = new DbReserveRecordDao();

    /** 私有构造。 */
    private DbReserveRecordDao() {
    }

    /**
     * 获取单例。
     *
     * @return 唯一实例
     */
    public static DbReserveRecordDao getInstance() {
        return INSTANCE;
    }

    @Override
    public List<ReserveRecord> findAll() {
        throw new BusinessException(offlineMessage("查询"));
    }

    @Override
    public void saveAll(List<ReserveRecord> list) {
        throw new BusinessException(offlineMessage("写入"));
    }

    /**
     * 尝试建立数据库连接（超时 2 秒），失败时给出可读提示。
     *
     * @param action 操作名
     * @return 失败提示文本
     */
    private String offlineMessage(String action) {
        String url = ConfigUtil.get("db.url", "jdbc:mysql://localhost:3306/campus");
        try {
            DriverManager.setLoginTimeout(2);
            Connection connection = DriverManager.getConnection(url,
                    ConfigUtil.get("db.user", "root"), ConfigUtil.get("db.password", ""));
            try {
                return "数据库连接成功，但当前版本未实现 " + action + " 的 SQL，请切换回 storage.type=file。";
            } finally {
                connection.close();
            }
        } catch (SQLException e) {
            return "数据库存储暂不可用（" + action + "失败：" + e.getClass().getSimpleName()
                    + "），请把 config.properties 中的 storage.type 改回 file。";
        }
    }
}
