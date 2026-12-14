package com.campus.common.aspect;

import com.campus.common.PermissionDeniedException;
import com.campus.common.util.ObjectReflectUtil;
import com.campus.common.util.ThreadPoolUtil;
import com.campus.common.Result;
import com.campus.common.annotation.OperationLog;
import com.campus.dao.OperationLogDao;
import com.campus.entity.OperationLogRecord;
import com.campus.entity.User;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * V4.2 日志切面（AOP）：用反射调用目标方法，并在调用前后记录操作日志。
 *
 * <p>核心思路：调用方写 {@code aspect.invoke(service, "add", args...)}，
 * 切面先用反射找到方法、读出方法上的 {@link OperationLog} 注解，
 * 再真正执行目标方法，最后把「谁 + 做了什么 + 成功与否 + 耗时」落盘。</p>
 *
 * <p>设计原则（单一职责）：业务方法只写业务，日志逻辑集中在切面里。</p>
 *
 * @author 课程设计
 * @version V4.2
 */
public final class LogAspect {

    /** 日志编号前缀 */
    private static final String ID_PREFIX = "L";

    /** 参数展示的最大长度，超出截断（防止把长文本整段写进日志） */
    private static final int MAX_PARAM_LENGTH = 120;

    /** 饿汉式单例 */
    private static final LogAspect INSTANCE = new LogAspect();

    /** 日志 DAO */
    private final OperationLogDao logDao = OperationLogDao.getInstance();

    /** 内存中的日志集合 */
    private final List<OperationLogRecord> logs = new ArrayList<OperationLogRecord>();

    /** 私有构造。 */
    private LogAspect() {
    }

    /**
     * 获取切面单例。
     *
     * @return 唯一实例
     */
    public static LogAspect getInstance() {
        return INSTANCE;
    }

    /**
     * 启动时加载历史日志。
     *
     * @return 加载到的日志条数
     */
    public int load() {
        logs.clear();
        logs.addAll(logDao.findAll());
        return logs.size();
    }

    /**
     * 反射调用目标方法，并按注解记录日志。
     *
     * @param target     目标业务对象
     * @param methodName 方法名
     * @param operator   操作人（用于日志与鉴权失败提示）
     * @param args       方法参数
     * @param <T>        返回类型
     * @return 目标方法的返回值
     */
    @SuppressWarnings("unchecked")
    public <T> T invoke(Object target, String methodName, User operator, Object... args) {
        return invokeWithName(target, methodName,
                operator == null ? "未登录" : operator.getUsername(), args);
    }

    /**
     * 反射调用目标方法，操作人用一个明确的账号名记录。
     *
     * <p>登录、注册这类「还没有登录态」的操作必须用这个重载：
     * 此时还不知道登录结果，但日志里记下「谁尝试登录」比记「未登录」有用得多。</p>
     *
     * @param target       目标业务对象
     * @param methodName   方法名
     * @param operatorName 操作人账号（可为尝试登录的账号）
     * @param args         方法参数
     * @param <T>          返回类型
     * @return 目标方法的返回值
     */
    @SuppressWarnings("unchecked")
    public <T> T invokeWithName(Object target, String methodName, String operatorName, Object... args) {
        Method method = findMethod(target, methodName, args);
        OperationLog annotation = method.getAnnotation(OperationLog.class);
        long start = System.currentTimeMillis();
        String realName = operatorName == null || operatorName.trim().isEmpty() ? "未登录" : operatorName.trim();

        if (annotation == null) {
            // 没打注解的方法直接放行，不记日志
            return (T) doInvoke(target, method, args);
        }
        try {
            Object result = doInvoke(target, method, args);
            record(realName, annotation, methodName, args, true, "",
                    System.currentTimeMillis() - start);
            return (T) result;
        } catch (RuntimeException e) {
            record(realName, annotation, methodName, args, false, e.getMessage(),
                    System.currentTimeMillis() - start);
            throw e;
        }
    }

    /**
     * 查询全部操作日志（仅管理员），按时间倒序。
     *
     * @param admin 操作人
     * @return 日志列表
     */
    public Result<List<OperationLogRecord>> listAll(User admin) {
        requireAdmin(admin, "查询操作日志");
        if (logs.isEmpty()) {
            return Result.fail("当前没有任何操作日志。");
        }
        List<OperationLogRecord> sorted = logs.stream()
                .sorted(Comparator.comparing(OperationLogRecord::getOperateTime).reversed()
                        .thenComparing(OperationLogRecord::getLogId, Comparator.reverseOrder()))
                .collect(Collectors.toList());
        return Result.success("共查询到 " + sorted.size() + " 条操作日志（时间倒序）。", sorted);
    }

    /**
     * 按操作人筛选日志（仅管理员）。
     *
     * @param admin    操作人
     * @param username 被筛选的操作人账号
     * @return 日志列表
     */
    public Result<List<OperationLogRecord>> listByUser(User admin, String username) {
        requireAdmin(admin, "按用户筛选日志");
        String name = username == null ? "" : username.trim();
        if (name.isEmpty()) {
            return Result.fail("请输入要筛选的操作人账号。");
        }
        List<OperationLogRecord> matched = logs.stream()
                .filter(log -> log.getOperatorUsername().equals(name))
                .sorted(Comparator.comparing(OperationLogRecord::getOperateTime).reversed())
                .collect(Collectors.toList());
        if (matched.isEmpty()) {
            return Result.fail("操作人【" + name + "】没有任何操作日志。");
        }
        return Result.success("操作人【" + name + "】共 " + matched.size() + " 条日志。", matched);
    }

    /**
     * 真正执行目标方法，把反射的受检异常翻译成运行时异常。
     *
     * @param target 目标对象
     * @param method 方法
     * @param args   参数
     * @return 方法返回值
     */
    private Object doInvoke(Object target, Method method, Object[] args) {
        try {
            method.setAccessible(true);
            return method.invoke(target, args);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) {
                throw (RuntimeException) cause;
            }
            throw new IllegalStateException(cause);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("反射调用失败：" + method.getName(), e);
        }
    }

    /**
     * 按方法名与参数类型匹配目标方法（支持基本类型自动装箱）。
     *
     * @param target     目标对象
     * @param methodName 方法名
     * @param args       实参
     * @return 匹配到的方法
     */
    private Method findMethod(Object target, String methodName, Object[] args) {
        for (Method method : target.getClass().getMethods()) {
            if (!method.getName().equals(methodName)) {
                continue;
            }
            Class<?>[] types = method.getParameterTypes();
            if (types.length != args.length) {
                continue;
            }
            boolean matched = true;
            for (int i = 0; i < types.length; i++) {
                if (args[i] == null) {
                    if (types[i].isPrimitive()) {
                        matched = false;
                        break;
                    }
                    continue;
                }
                if (!wrap(types[i]).isAssignableFrom(args[i].getClass())) {
                    matched = false;
                    break;
                }
            }
            if (matched) {
                return method;
            }
        }
        throw new IllegalStateException("未找到方法：" + methodName + "，参数个数 " + args.length);
    }

    /**
     * 把基本类型包装成对应的引用类型，便于 isAssignableFrom 判断。
     *
     * @param type 原始类型
     * @return 包装后的类型
     */
    private Class<?> wrap(Class<?> type) {
        if (!type.isPrimitive()) {
            return type;
        }
        if (type == int.class) {
            return Integer.class;
        }
        if (type == long.class) {
            return Long.class;
        }
        if (type == boolean.class) {
            return Boolean.class;
        }
        if (type == double.class) {
            return Double.class;
        }
        if (type == char.class) {
            return Character.class;
        }
        if (type == byte.class) {
            return Byte.class;
        }
        if (type == short.class) {
            return Short.class;
        }
        if (type == float.class) {
            return Float.class;
        }
        return type;
    }

    /**
     * 组装并保存一条日志。
     *
     * @param operatorName 操作人
     * @param annotation   方法上的注解
     * @param methodName   方法名
     * @param args         参数
     * @param success      是否成功
     * @param errorMsg     失败原因
     * @param cost         耗时（毫秒）
     */
    private void record(String operatorName, OperationLog annotation, String methodName,
                        Object[] args, boolean success, String errorMsg, long cost) {
        OperationLogRecord log = new OperationLogRecord(nextId(), operatorName, annotation.type(),
                annotation.desc(), methodName, formatArgs(args, annotation), success,
                errorMsg == null ? "" : errorMsg, LocalDateTime.now(), cost);
        logs.add(log);
        // V5.0：日志落盘是纯 IO，放到线程池异步执行，不阻塞用户操作
        ThreadPoolUtil.submit(() -> logDao.saveAll(logs));
    }

    /**
     * 拼接参数展示文本：替换逗号（避免破坏文件格式）并截断。
     *
     * @param args 参数
     * @return 展示文本
     */
    private String formatArgs(Object[] args, OperationLog annotation) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < args.length; i++) {
            if (i > 0) {
                sb.append(" / ");
            }
            Object arg = args[i];
            String text;
            if (isMasked(annotation, i)) {
                // 敏感参数（如密码）一律脱敏，绝不落盘
                text = "******";
            } else if (arg == null) {
                text = "null";
            } else if (arg instanceof User) {
                text = ((User) arg).getUsername();
            } else if (arg instanceof String || arg instanceof Number || arg instanceof Boolean) {
                text = String.valueOf(arg);
            } else {
                // 复杂对象交给反射工具统一打印，避免每个实体都手写 toString
                text = ObjectReflectUtil.objectToString(arg);
            }
            sb.append(text.replace(',', '、').replace('\n', ' '));
        }
        String result = sb.toString();
        return result.length() > MAX_PARAM_LENGTH
                ? result.substring(0, MAX_PARAM_LENGTH) + "..." : result;
    }

    /**
     * 判断某个参数是否需要脱敏。
     *
     * @param annotation 方法注解
     * @param index      参数下标
     * @return 需要脱敏返回 true
     */
    private boolean isMasked(OperationLog annotation, int index) {
        for (int maskIndex : annotation.maskIndexes()) {
            if (maskIndex == index) {
                return true;
            }
        }
        return false;
    }

    /**
     * 生成下一个日志编号，形如 L001。
     *
     * @return 新编号
     */
    private String nextId() {
        int max = logs.stream()
                .map(OperationLogRecord::getLogId)
                .filter(id -> id != null && id.startsWith(ID_PREFIX))
                .mapToInt(id -> {
                    try {
                        return Integer.parseInt(id.substring(ID_PREFIX.length()));
                    } catch (NumberFormatException e) {
                        return 0;
                    }
                })
                .max()
                .orElse(0);
        return ID_PREFIX + String.format("%03d", max + 1);
    }

    /**
     * 管理员权限校验。
     *
     * @param operator 操作人
     * @param action   操作名
     */
    private void requireAdmin(User operator, String action) {
        if (operator == null || !operator.isAdmin()) {
            String roleName = operator == null ? "未登录用户" : operator.getRoleName();
            throw new PermissionDeniedException(action, roleName);
        }
    }
}
