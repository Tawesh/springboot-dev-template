package cn.veshu.template.module.file.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 文件 MD5 校验结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "文件 MD5 校验结果")
public class FileMd5VO {

    private Long id;
    @Schema(description = "入库时记录的 MD5")
    private String storedMd5;
    @Schema(description = "重新计算得到的 MD5")
    private String actualMd5;
    @Schema(description = "是否一致")
    private boolean matched;
}
