package com.campus.controller;

import com.campus.common.BusinessException;
import com.campus.common.Result;

import java.util.function.Supplier;

/**
 * V4.0 控制器基类：统一把「业务异常」转换成 {@link Result}。
 *
 * <p>设计原则（单一职责）：Controller 只做三件事 —— 接收参数、调用 Service、
 * 把异常翻译成 Result。异常→结果的翻译逻辑写在这里一处，三个子类共用。</p>
 *
 * <p>设计原则（开闭原则）：新增业务异常无需改动子类，只要继承
 * {@link BusinessException}，这里的 catch 就自动覆盖。</p>
 *
 * @author 课程设计
 * @version V4.0
 */
public abstract class ControllerSupport {

    /**
     * 执行一段业务调用，并把异常统一转换成失败结果。
     *
     * @param action 业务调用
     * @param <T>    返回数据类型
     * @return 成功结果或失败结果，绝不向外抛异常
     */
    protected <T> Result<T> execute(Supplier<Result<T>> action) {
        try {
            return action.get();
        } catch (BusinessException e) {
            // 业务异常：直接展示开发者写好的中文提示
            return Result.fail(e.getMessage());
        } catch (RuntimeException e) {
            // 非预期异常：不把堆栈暴露给用户
            return Result.fail("系统异常：操作未能完成，请稍后重试。");
        }
    }
}
