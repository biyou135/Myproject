package com.campus.dao;

import com.campus.entity.CampusResource;
import com.campus.enums.ResourceStatus;
import com.campus.common.storage.StorageFactory;
import com.campus.common.storage.TextStorage;

import java.util.ArrayList;
import java.util.List;

/**
 * V3.1 资源数据访问层：只负责 resource.txt 的读写与行格式解析。
 *
 * @author 课程设计
 * @version V3.1
 */
public class FileResourceDao implements ResourceDao {

        /** 文本存储（适配器 + 装饰器组合） */
    private static final TextStorage STORAGE = StorageFactory.getStorage();

    /** 饿汉式单例：类加载时即创建，天然线程安全 */
    private static final FileResourceDao INSTANCE = new FileResourceDao();

/** 资源数据文件 */
    private static final String FILE = "resource.txt";

    /** 字段分隔符 */
    private static final String SEPARATOR = ",";

    /**
     * 读取全部资源。
     *
     * @return 资源列表
     */
    @Override
    public List<CampusResource> findAll() {
        List<CampusResource> resources = new ArrayList<CampusResource>();
        for (String line : STORAGE.readLines(FILE)) {
            CampusResource resource = parse(line);
            if (resource != null) {
                resources.add(resource);
            }
        }
        return resources;
    }

    /**
     * 覆盖写入全部资源。
     *
     * @param resources 资源列表
     */
    @Override
    public void saveAll(List<CampusResource> resources) {
        List<String> lines = new ArrayList<String>();
        for (CampusResource resource : resources) {
            lines.add(resource.getId() + SEPARATOR + resource.getName() + SEPARATOR
                    + resource.getType() + SEPARATOR + resource.getStatus().name() + SEPARATOR
                    + resource.getLocation() + SEPARATOR + resource.getDescription());
        }
        STORAGE.writeLines(FILE, lines);
    }

    /**
     * 解析一行资源数据：id,name,type,status,location,description。
     *
     * <p>limit=6 切分，描述字段允许包含英文逗号（最后一个字段）。</p>
     *
     * @param line 文本行
     * @return 资源对象；格式非法返回 null
     */
    private CampusResource parse(String line) {
        String[] parts = line.split(SEPARATOR, 6);
        if (parts.length < 6) {
            return null;
        }
        ResourceStatus status = ResourceStatus.parse(parts[3].trim());
        if (status == null) {
            return null;
        }
        return new CampusResource(parts[0].trim(), parts[1].trim(), parts[2].trim(),
                status, parts[4].trim(), parts[5].trim());
    }

    /** 私有构造：外部只能通过 getInstance 或 DaoFactory 获取。 */
    private FileResourceDao() {
    }

    /**
     * 获取资源数据访问单例。
     *
     * @return 唯一实例
     */
    public static FileResourceDao getInstance() {
        return INSTANCE;
    }
}
