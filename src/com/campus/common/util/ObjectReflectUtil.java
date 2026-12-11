package com.campus.common.util;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * V4.3 反射工具类：用反射统一处理「对象打印 / 属性拷贝 / 空值判断」。
 *
 * <p>解决的问题：每个实体都手写 toString 又长又容易漏字段；参数校验要逐个字段判空；
 * 局部更新时要「只覆盖非空字段」。这三件事本质都是「遍历对象字段」，用反射写一次即可复用。</p>
 *
 * <p>设计原则（单一职责）：本类只做反射层面的字段操作，不含任何业务语义。</p>
 *
 * @author 课程设计
 * @version V4.3
 */
public final class ObjectReflectUtil {

    /** 工具类禁止实例化。 */
    private ObjectReflectUtil() {
    }

    /**
     * 用反射把对象的所有字段拼成可读字符串。
     *
     * @param obj 目标对象
     * @return 形如 {@code 类名{字段1=值1, 字段2=值2}} 的文本；obj 为 null 时返回 "null"
     */
    public static String objectToString(Object obj) {
        if (obj == null) {
            return "null";
        }
        Class<?> clazz = obj.getClass();
        StringBuilder sb = new StringBuilder(clazz.getSimpleName()).append("{");
        Field[] fields = clazz.getDeclaredFields();
        boolean first = true;
        for (Field field : fields) {
            if (Modifier.isStatic(field.getModifiers())) {
                // 静态常量不属于对象状态，跳过
                continue;
            }
            if (!first) {
                sb.append(", ");
            }
            first = false;
            sb.append(field.getName()).append("=");
            try {
                field.setAccessible(true);
                sb.append(field.get(obj));
            } catch (IllegalAccessException e) {
                sb.append("<不可访问>");
            }
        }
        return sb.append("}").toString();
    }

    /**
     * 把 source 中「非 null」的字段复制到 target 同名同类型字段上。
     *
     * <p>用途：局部更新时先用一个对象装好用户填的新值，再一次性覆盖到实体，
     * 免去逐个字段写 if (name != null) 的样板代码。</p>
     *
     * @param source 数据来源
     * @param target 目标对象
     * @return 实际复制的字段个数
     */
    public static int copyProperties(Object source, Object target) {
        if (source == null || target == null) {
            return 0;
        }
        int copied = 0;
        for (Field sourceField : source.getClass().getDeclaredFields()) {
            if (Modifier.isStatic(sourceField.getModifiers())) {
                continue;
            }
            try {
                sourceField.setAccessible(true);
                Object value = sourceField.get(source);
                if (value == null) {
                    // 只复制非空值，天然实现「留空即不改」
                    continue;
                }
                Field targetField = findField(target.getClass(), sourceField.getName());
                if (targetField == null || !targetField.getType().equals(sourceField.getType())) {
                    continue;
                }
                targetField.setAccessible(true);
                targetField.set(target, value);
                copied++;
            } catch (ReflectiveOperationException e) {
                // 单个字段失败不影响其它字段
                continue;
            }
        }
        return copied;
    }

    /**
     * 判断对象的所有非静态实例字段是否全为 null。
     *
     * <p>用途：参数校验 —— 用户一项都没填时，直接提示「没有任何要修改的内容」。</p>
     *
     * @param obj 目标对象
     * @return 全为 null（或对象本身为 null）返回 true
     */
    public static boolean isAllFieldNull(Object obj) {
        if (obj == null) {
            return true;
        }
        for (Field field : obj.getClass().getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            try {
                field.setAccessible(true);
                if (field.get(obj) != null) {
                    return false;
                }
            } catch (IllegalAccessException e) {
                return false;
            }
        }
        return true;
    }

    /**
     * 在类及其父类中查找同名字段。
     *
     * @param clazz     目标类
     * @param fieldName 字段名
     * @return 字段对象；找不到返回 null
     */
    private static Field findField(Class<?> clazz, String fieldName) {
        Class<?> current = clazz;
        while (current != null && current != Object.class) {
            try {
                return current.getDeclaredField(fieldName);
            } catch (NoSuchFieldException e) {
                current = current.getSuperclass();
            }
        }
        return null;
    }
}
