package cn.veshu.template.module.file.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import org.springframework.core.io.Resource;

/**
 * 文件下载信息（仅服务内部与 Controller 使用）。
 */
@Data
@AllArgsConstructor
public class FileDownloadVO {

    private Resource resource;
    private String fileName;
    private String contentType;
    private long fileSize;
}
