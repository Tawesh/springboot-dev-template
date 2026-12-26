package cn.veshu.template.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 文件服务配置，对应 application.yml 的 app.file。
 */
@Data
@ConfigurationProperties(prefix = "app.file")
public class FileProperties {

    /** 是否启用文件服务 */
    private boolean enabled = true;

    /** 本地存储根目录 */
    private String storagePath = "./data/files";

    /** 存储类型标识，便于后续扩展对象存储 */
    private String storageType = "local";
}
