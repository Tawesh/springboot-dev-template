package cn.veshu.template.module.file.convert;

import cn.veshu.template.module.file.entity.SysFile;
import cn.veshu.template.module.file.vo.FileVO;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

/**
 * 文件对象转换器。
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface FileConverter {

    FileVO toVO(SysFile file);
}
