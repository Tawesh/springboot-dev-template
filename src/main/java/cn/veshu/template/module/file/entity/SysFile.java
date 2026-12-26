package cn.veshu.template.module.file.entity;

import cn.veshu.template.common.entity.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 系统文件：记录原始文件信息、存储位置与 MD5。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_file")
public class SysFile extends BaseEntity {

    /** 原始文件名 */
    private String originalName;

    /** 存储文件名 */
    private String storedName;

    /** 相对存储路径 */
    private String storagePath;

    /** 存储类型，默认 local */
    private String storageType;

    /** 扩展名（小写，不含点） */
    private String ext;

    /** MIME 类型 */
    private String contentType;

    /** 文件大小（字节） */
    private Long fileSize;

    /** 文件 MD5（32 位小写十六进制） */
    private String md5;
}
