package cn.veshu.template.module.file.mapper;

import cn.veshu.template.module.file.entity.SysFile;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文件 Mapper。
 */
@Mapper
public interface FileMapper extends BaseMapper<SysFile> {
}
