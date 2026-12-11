package com.campus.controller;

import com.campus.common.Result;
import com.campus.common.aspect.LogAspect;
import com.campus.entity.OperationLogRecord;
import com.campus.entity.User;

import java.util.List;

/**
 * V4.2 日志控制器：转发日志查询请求。
 *
 * @author 课程设计
 * @version V4.2
 */
public class LogController extends ControllerSupport {

    /** 日志切面（单例） */
    private final LogAspect logAspect = LogAspect.getInstance();

    /**
     * 加载历史日志（启动时调用一次）。
     *
     * @return 加载到的日志条数
     */
    public int load() {
        return logAspect.load();
    }

    /**
     * 查询全部日志。
     *
     * @param admin 操作人
     * @return 日志列表（时间倒序）
     */
    public Result<List<OperationLogRecord>> listAll(User admin) {
        return execute(() -> logAspect.listAll(admin));
    }

    /**
     * 按操作人筛选日志。
     *
     * @param admin    操作人
     * @param username 被筛选的账号
     * @return 日志列表
     */
    public Result<List<OperationLogRecord>> listByUser(User admin, String username) {
        return execute(() -> logAspect.listByUser(admin, username));
    }
}
