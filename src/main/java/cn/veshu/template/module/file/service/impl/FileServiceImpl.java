package cn.veshu.template.module.file.service.impl;

import cn.veshu.template.common.context.LoginUser;
import cn.veshu.template.common.context.TenantContext;
import cn.veshu.template.common.context.UserContext;
import cn.veshu.template.common.exception.BizException;
import cn.veshu.template.common.exception.ErrorCode;
import cn.veshu.template.config.properties.FileProperties;
import cn.veshu.template.module.file.convert.FileConverter;
import cn.veshu.template.module.file.entity.SysFile;
import cn.veshu.template.module.file.mapper.FileMapper;
import cn.veshu.template.module.file.service.FileService;
import cn.veshu.template.module.file.vo.FileDownloadVO;
import cn.veshu.template.module.file.vo.FileMd5VO;
import cn.veshu.template.module.file.vo.FileVO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 文件服务实现：本地磁盘存储，路径为 {root}/tenant/{tenantId}/{yyyy}/{MM}/{dd}/{md5}.{ext}。
 *
 * <p>上传时边写临时文件边计算 MD5；同一租户下 MD5 相同的文件直接复用已有记录（秒传）。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileServiceImpl implements FileService {

    private static final DateTimeFormatter DATE_PATH_FORMATTER = DateTimeFormatter.ofPattern("yyyy/MM/dd");
    private static final Pattern MD5_PATTERN = Pattern.compile("^[0-9a-fA-F]{32}$");
    private static final String TMP_DIR = ".tmp";
    private static final int MAX_ORIGINAL_NAME_LENGTH = 200;
    private static final String ADMIN_ROLE = "ADMIN";

    private final FileMapper fileMapper;
    private final FileConverter fileConverter;
    private final FileProperties fileProperties;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public FileVO upload(MultipartFile file) {
        ensureEnabled();
        if (file == null || file.isEmpty()) {
            throw new BizException(ErrorCode.FILE_EMPTY);
        }
        String originalName = sanitizeFileName(file.getOriginalFilename());
        String ext = extractExt(originalName);
        Path root = storageRoot();
        Path temp = null;
        Path target = null;
        try {
            Path tmpDir = root.resolve(TMP_DIR);
            Files.createDirectories(tmpDir);
            temp = tmpDir.resolve(UUID.randomUUID() + ".tmp");
            String md5 = copyAndDigest(file.getInputStream(), temp);

            SysFile existing = findReusable(root, md5);
            if (existing != null) {
                Files.deleteIfExists(temp);
                log.info("file dedup hit, md5={}, fileId={}", md5, existing.getId());
                return fileConverter.toVO(existing);
            }

            Long tenantId = TenantContext.getTenantId();
            String relativeDir = "tenant/" + tenantId + "/" + LocalDate.now().format(DATE_PATH_FORMATTER);
            Path targetDir = root.resolve(relativeDir).normalize();
            ensureWithinRoot(root, targetDir);
            Files.createDirectories(targetDir);

            String storedName = md5 + (ext.isEmpty() ? "" : "." + ext);
            target = targetDir.resolve(storedName);
            ensureWithinRoot(root, target);
            move(temp, target);
            temp = null;

            SysFile record = new SysFile();
            record.setOriginalName(originalName);
            record.setStoredName(storedName);
            record.setStoragePath(relativeDir + "/" + storedName);
            record.setStorageType(fileProperties.getStorageType());
            record.setExt(ext);
            record.setContentType(StringUtils.hasText(file.getContentType())
                    ? file.getContentType()
                    : MediaType.APPLICATION_OCTET_STREAM_VALUE);
            record.setFileSize(file.getSize());
            record.setMd5(md5);
            fileMapper.insert(record);
            log.info("file uploaded, id={}, originalName={}, size={}, md5={}",
                    record.getId(), originalName, record.getFileSize(), md5);
            return fileConverter.toVO(record);
        } catch (BizException e) {
            deleteQuietly(temp);
            throw e;
        } catch (IOException | RuntimeException e) {
            deleteQuietly(temp);
            deleteQuietly(target);
            log.error("file upload failed, originalName={}", originalName, e);
            throw new BizException(ErrorCode.FILE_UPLOAD_FAILED);
        }
    }

    @Override
    public FileVO detail(Long id) {
        ensureEnabled();
        return fileConverter.toVO(requireFile(id));
    }

    @Override
    public FileVO findByMd5(String md5) {
        ensureEnabled();
        if (!StringUtils.hasText(md5) || !MD5_PATTERN.matcher(md5.trim()).matches()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "MD5 格式不正确");
        }
        SysFile existing = findReusable(storageRoot(), md5.trim().toLowerCase(Locale.ROOT));
        return existing == null ? null : fileConverter.toVO(existing);
    }

    @Override
    public FileMd5VO verifyMd5(Long id) {
        ensureEnabled();
        SysFile file = requireFile(id);
        Path path = resolveStoredPath(storageRoot(), file.getStoragePath());
        if (!Files.isRegularFile(path)) {
            throw new BizException(ErrorCode.FILE_NOT_FOUND, "文件存储不存在");
        }
        try {
            String actual = computeMd5(path);
            boolean matched = actual.equalsIgnoreCase(file.getMd5());
            return new FileMd5VO(file.getId(), file.getMd5(), actual, matched);
        } catch (IOException e) {
            log.error("file md5 verify failed, id={}", id, e);
            throw new BizException(ErrorCode.FILE_UPLOAD_FAILED, "文件 MD5 校验失败");
        }
    }

    @Override
    public FileDownloadVO download(Long id) {
        ensureEnabled();
        SysFile file = requireFile(id);
        Path path = resolveStoredPath(storageRoot(), file.getStoragePath());
        if (!Files.isRegularFile(path)) {
            throw new BizException(ErrorCode.FILE_NOT_FOUND, "文件存储不存在");
        }
        String contentType = StringUtils.hasText(file.getContentType())
                ? file.getContentType()
                : MediaType.APPLICATION_OCTET_STREAM_VALUE;
        return new FileDownloadVO(new FileSystemResource(path), file.getOriginalName(), contentType, file.getFileSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        ensureEnabled();
        SysFile file = requireFile(id);
        checkDeletePermission(file);
        Path path = resolveStoredPath(storageRoot(), file.getStoragePath());
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("file physical delete failed, id={}, path={}", id, path, e);
        }
        fileMapper.deleteById(id);
        log.info("file deleted, id={}, originalName={}", id, file.getOriginalName());
    }

    private void ensureEnabled() {
        if (!fileProperties.isEnabled()) {
            throw new BizException(ErrorCode.FILE_SERVICE_DISABLED);
        }
    }

    private SysFile requireFile(Long id) {
        SysFile file = fileMapper.selectById(id);
        if (file == null) {
            throw new BizException(ErrorCode.FILE_NOT_FOUND);
        }
        return file;
    }

    private void checkDeletePermission(SysFile file) {
        LoginUser current = UserContext.get();
        if (current == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        boolean admin = current.getRoles() != null && current.getRoles().contains(ADMIN_ROLE);
        boolean owner = Objects.equals(file.getCreateBy(), current.getUserId());
        if (!admin && !owner) {
            throw new BizException(ErrorCode.FILE_DELETE_FORBIDDEN);
        }
    }

    private SysFile findReusable(Path root, String md5) {
        SysFile existing = fileMapper.selectOne(Wrappers.<SysFile>lambdaQuery()
                .eq(SysFile::getMd5, md5)
                .orderByDesc(SysFile::getCreateTime)
                .last("LIMIT 1"));
        if (existing == null) {
            return null;
        }
        Path path = resolveStoredPath(root, existing.getStoragePath());
        return Files.isRegularFile(path) ? existing : null;
    }

    private Path storageRoot() {
        return Paths.get(fileProperties.getStoragePath()).toAbsolutePath().normalize();
    }

    private Path resolveStoredPath(Path root, String relativePath) {
        Path path = root.resolve(relativePath).normalize();
        ensureWithinRoot(root, path);
        return path;
    }

    private void ensureWithinRoot(Path root, Path path) {
        if (!path.startsWith(root)) {
            throw new BizException(ErrorCode.FILE_NOT_FOUND, "非法的存储路径");
        }
    }

    private String copyAndDigest(InputStream inputStream, Path temp) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("MD5");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("MD5 算法不可用", e);
        }
        try (InputStream source = new DigestInputStream(inputStream, digest)) {
            Files.copy(source, temp, StandardCopyOption.REPLACE_EXISTING);
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private String computeMd5(Path path) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("MD5");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("MD5 算法不可用", e);
        }
        try (InputStream in = new DigestInputStream(Files.newInputStream(path), digest)) {
            byte[] buffer = new byte[8192];
            while (in.read(buffer) != -1) {
                // 读取过程中 DigestInputStream 自动更新摘要
            }
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private void move(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void deleteQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("temp file delete failed, path={}", path, e);
        }
    }

    private String sanitizeFileName(String rawName) {
        String name = StringUtils.cleanPath(Objects.requireNonNullElse(rawName, "file")).trim();
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        if (!StringUtils.hasText(name) || ".".equals(name) || "..".equals(name)) {
            name = "file";
        }
        if (name.length() > MAX_ORIGINAL_NAME_LENGTH) {
            String ext = extractExt(name);
            int keep = MAX_ORIGINAL_NAME_LENGTH - (ext.isEmpty() ? 0 : ext.length() + 1);
            name = name.substring(0, Math.max(keep, 1)) + (ext.isEmpty() ? "" : "." + ext);
        }
        return name;
    }

    private String extractExt(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        String ext = fileName.substring(dot + 1).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        return ext.length() > 16 ? ext.substring(0, 16) : ext;
    }
}
