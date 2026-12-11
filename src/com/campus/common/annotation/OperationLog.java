package com.campus.common.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * V4.2 自定义注解：标记需要记录操作日志的业务方法。
 *
 * <p>设计原则（开闭原则）：要给某个方法加日志，只需在方法上打标记，
 * 不用修改方法本身、也不用修改调用方 —— 这正是 AOP 的价值。</p>
 *
 * <p>{@code @Retention(RUNTIME)} 是关键：只有运行时可见，反射才能读到它；
 * 若写成 SOURCE 或 CLASS，{@code getAnnotation} 会返回 null。</p>
 *
 * @author 课程设计
 * @version V4.2
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface OperationLog {

    /**
     * 操作类型（如「登录」「新增资源」「审核通过」）。
     *
     * @return 操作类型
     */
    String type();

    /**
     * 操作描述，可留空。
     *
     * @return 描述
     */
    String desc() default "";

    /**
     * 需要脱敏的参数下标（从 0 开始），命中后日志里记录为 ******。
     *
     * <p>密码这类敏感参数绝不能明文落盘，用注解声明比在切面里写死 if-else 更灵活。</p>
     *
     * @return 参数下标数组
     */
    int[] maskIndexes() default {};
}
