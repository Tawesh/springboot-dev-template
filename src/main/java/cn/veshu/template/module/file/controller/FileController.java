package cn.veshu.template.module.file.controller;

import cn.veshu.template.common.api.Result;
import cn.veshu.template.module.file.service.FileService;
import cn.veshu.template.module.file.vo.FileDownloadVO;
import cn.veshu.template.module.file.vo.FileMd5VO;
import cn.veshu.template.module.file.vo.FileVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

/**
 * 统一文件接口：上传、秒传检测、下载、MD5 校验、删除。
 */
@Tag(name = "04. 文件管理")
@RestController
@RequestMapping("/files")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @Operation(summary = "上传文件（自动计算 MD5，同租户同 MD5 秒传）")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<FileVO> upload(@RequestPart("file") MultipartFile file) {
        return Result.ok(fileService.upload(file));
    }

    @Operation(summary = "查询文件详情")
    @GetMapping("/{id}")
    public Result<FileVO> detail(@PathVariable Long id) {
        return Result.ok(fileService.detail(id));
    }

    @Operation(summary = "按 MD5 查询可复用文件（秒传检测），不存在时 data 为 null")
    @GetMapping("/check")
    public Result<FileVO> checkByMd5(@RequestParam String md5) {
        return Result.ok(fileService.findByMd5(md5));
    }

    @Operation(summary = "校验文件 MD5 是否与入库值一致")
    @GetMapping("/{id}/md5")
    public Result<FileMd5VO> verifyMd5(@PathVariable Long id) {
        return Result.ok(fileService.verifyMd5(id));
    }

    @Operation(summary = "下载文件")
    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        FileDownloadVO download = fileService.download(id);
        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(download.getContentType());
        } catch (RuntimeException e) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(download.getFileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(mediaType)
                .contentLength(download.getFileSize())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(download.getResource());
    }

    @Operation(summary = "删除文件（上传者或 ADMIN）")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        fileService.delete(id);
        return Result.ok();
    }
}
