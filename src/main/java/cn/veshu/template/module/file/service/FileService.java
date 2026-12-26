package cn.veshu.template.module.file.service;

import cn.veshu.template.module.file.vo.FileDownloadVO;
import cn.veshu.template.module.file.vo.FileMd5VO;
import cn.veshu.template.module.file.vo.FileVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * 统一文件服务：上传（MD5 计算与去重）、下载、删除与 MD5 校验。
 */
public interface FileService {

    FileVO upload(MultipartFile file);

    FileVO detail(Long id);

    /**
     * 按 MD5 查询当前租户已有文件，用于秒传检测；不存在返回 null。
     */
    FileVO findByMd5(String md5);

    /**
     * 重新计算文件 MD5 并与入库值比对。
     */
    FileMd5VO verifyMd5(Long id);

    FileDownloadVO download(Long id);

    void delete(Long id);
}
