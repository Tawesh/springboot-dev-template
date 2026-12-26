package cn.veshu.template.module.file.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文件信息视图对象。
 */
@Data
@Schema(description = "文件信息")
public class FileVO {

    private Long id;
    @Schema(description = "原始文件名")
    private String originalName;
    @Schema(description = "存储文件名")
    private String storedName;
    @Schema(description = "扩展名")
    private String ext;
    @Schema(description = "MIME 类型")
    private String contentType;
    @Schema(description = "文件大小（字节）")
    private Long fileSize;
    @Schema(description = "文件 MD5")
    private String md5;
    @Schema(description = "存储类型")
    private String storageType;
    private Long createBy;
    private LocalDateTime createTime;
}
