package com.campus.service;

import com.campus.common.annotation.OperationLog;
import com.campus.dao.DaoFactory;
import com.campus.dao.UserDao;
import com.campus.entity.User;
import com.campus.common.ParamEmptyException;
import com.campus.common.PasswordErrorException;
import com.campus.common.UserAlreadyExistsException;
import com.campus.common.Result;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * V3.1 用户业务层：登录、注册、用户查询的全部业务规则都在这里。
 *
 * <p>层次约束：Service 只依赖 DAO 与实体，不接触任何控制台输入输出。</p>
 *
 * @author 课程设计
 * @version V3.1
 */
public class UserService {

    /** 密码最小长度 */
    private static final int MIN_PASSWORD_LENGTH = 6;

    /** 内置管理员账号 */
    private static final String DEFAULT_ADMIN = "admin";

    /** 内置管理员密码 */
    private static final String DEFAULT_ADMIN_PASSWORD = "123456";

    /** 用户数据访问对象 */
    private final UserDao userDao;

    /** 内存中的用户集合 */
    private final List<User> users = new ArrayList<User>();

    /** 饿汉式单例 */
    private static final UserService INSTANCE = new UserService(DaoFactory.getUserDao());

    /**
     * 私有构造：依赖由 DaoFactory 统一提供，业务层不再自己 new DAO。
     *
     * @param userDao 用户数据访问对象
     */
    private UserService(UserDao userDao) {
        this.userDao = userDao;
    }

    /**
     * 启动时加载用户数据；首次运行初始化内置管理员。
     *
     * @return 加载到的用户数量
     */
    public int load() {
        users.clear();
        users.addAll(userDao.findAll());
        if (users.isEmpty()) {
            users.add(new User(DEFAULT_ADMIN, DEFAULT_ADMIN_PASSWORD, User.ROLE_ADMIN, LocalDateTime.now()));
            userDao.saveAll(users);
        }
        return users.size();
    }

    /**
     * 登录业务。
     *
     * @param username 账号
     * @param password 密码
     * @return 登录结果，成功时 data 为当前用户
     */
    @OperationLog(type = "登录", desc = "用户登录", maskIndexes = {1})
    public Result<User> login(String username, String password) {
        String name = requireText(username, "账号");
        String pwd = requireText(password, "密码");
        Optional<User> optional = users.stream()
                .filter(user -> user.getUsername().equals(name))
                .findFirst();
        if (!optional.isPresent()) {
            throw new com.campus.common.UserNotFoundException(name);
        }
        User user = optional.get();
        if (!user.getPassword().equals(pwd)) {
            throw new PasswordErrorException();
        }
        return Result.success("登录成功！欢迎您，" + user.getRoleName() + "【" + user.getUsername() + "】。", user);
    }

    /**
     * 注册业务：注册入口固定创建学生账号。
     *
     * @param username        账号
     * @param password        密码
     * @param confirmPassword 确认密码
     * @return 注册结果
     */
    @OperationLog(type = "注册", desc = "新用户注册", maskIndexes = {1, 2})
    public synchronized Result<Void> register(String username, String password, String confirmPassword) {
        String name = requireText(username, "账号");
        checkUsernameFormat(name);
        if (exists(name)) {
            throw new UserAlreadyExistsException(name);
        }
        String pwd = requireText(password, "密码");
        checkPasswordFormat(pwd);
        String confirm = requireText(confirmPassword, "确认密码");
        if (!pwd.equals(confirm)) {
            throw ParamEmptyException.illegal("两次输入的密码不一致，请重新注册。");
        }
        users.add(new User(name, pwd, User.ROLE_STUDENT, LocalDateTime.now()));
        userDao.saveAll(users);
        return Result.success("注册成功！当前用户总数：" + users.size() + "。");
    }

    /**
     * 判断账号是否已存在。
     *
     * @param username 账号
     * @return 已存在返回 true
     */
    public boolean exists(String username) {
        return users.stream().anyMatch(user -> user.getUsername().equals(username));
    }

    /**
     * 取全部用户（只读视图）。
     *
     * @return 用户列表
     */
    public List<User> getUsers() {
        return new ArrayList<User>(users);
    }

    /**
     * 必填校验。
     *
     * @param value     内容
     * @param fieldName 字段名
     * @return 去空格后的内容
     */
    private String requireText(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw ParamEmptyException.empty(fieldName);
        }
        return value.trim();
    }

    /**
     * 账号格式校验。
     *
     * @param username 账号
     */
    private void checkUsernameFormat(String username) {
        if (username.indexOf(' ') >= 0 || username.indexOf('\t') >= 0 || username.indexOf(',') >= 0) {
            throw ParamEmptyException.illegal("账号不能包含空白字符或英文逗号。");
        }
    }

    /**
     * 密码强度校验。
     *
     * @param password 密码
     */
    private void checkPasswordFormat(String password) {
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw ParamEmptyException.illegal("密码长度不能少于 " + MIN_PASSWORD_LENGTH + " 位。");
        }
    }

    /**
     * 获取用户业务单例。
     *
     * @return 唯一实例
     */
    public static UserService getInstance() {
        return INSTANCE;
    }
}
