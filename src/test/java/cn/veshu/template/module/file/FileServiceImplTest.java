package cn.veshu.template.module.file;

import cn.veshu.template.common.context.LoginUser;
import cn.veshu.template.common.context.TenantContext;
import cn.veshu.template.common.context.UserContext;
import cn.veshu.template.common.exception.BizException;
import cn.veshu.template.common.exception.ErrorCode;
import cn.veshu.template.config.properties.FileProperties;
import cn.veshu.template.module.file.convert.FileConverter;
import cn.veshu.template.module.file.entity.SysFile;
import cn.veshu.template.module.file.mapper.FileMapper;
import cn.veshu.template.module.file.service.impl.FileServiceImpl;
import cn.veshu.template.module.file.vo.FileMd5VO;
import cn.veshu.template.module.file.vo.FileVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileServiceImplTest {

    private static final String HELLO_MD5 = "5d41402abc4b2a76b9719d911017c592";

    @TempDir
    Path tempDir;

    @Mock
    private FileMapper fileMapper;

    private FileProperties fileProperties;
    private final FileConverter fileConverter = Mappers.getMapper(FileConverter.class);
    private FileServiceImpl fileService;

    @BeforeEach
    void setUp() {
        fileProperties = new FileProperties();
        fileProperties.setStoragePath(tempDir.toString());
        fileService = new FileServiceImpl(fileMapper, fileConverter, fileProperties);
        TenantContext.set(1L);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
        UserContext.clear();
    }

    @Test
    void shouldUploadFileAndStoreMetadata() throws Exception {
        when(fileMapper.selectOne(any())).thenReturn(null);
        when(fileMapper.insert(any(SysFile.class))).thenAnswer(invocation -> {
            SysFile file = invocation.getArgument(0);
            file.setId(100L);
            return 1;
        });
        MockMultipartFile multipart = new MockMultipartFile(
                "file", "季度报告.PDF", "application/pdf", "hello".getBytes(StandardCharsets.UTF_8));

        FileVO vo = fileService.upload(multipart);

        assertEquals(100L, vo.getId());
        assertEquals("季度报告.PDF", vo.getOriginalName());
        assertEquals("pdf", vo.getExt());
        assertEquals(HELLO_MD5, vo.getMd5());
        assertEquals(5L, vo.getFileSize());
        assertEquals(HELLO_MD5 + ".pdf", vo.getStoredName());

        ArgumentCaptor<SysFile> captor = ArgumentCaptor.forClass(SysFile.class);
        verify(fileMapper).insert(captor.capture());
        SysFile saved = captor.getValue();
        assertTrue(saved.getStoragePath().startsWith("tenant/1/"));
        assertTrue(saved.getStoragePath().endsWith("/" + HELLO_MD5 + ".pdf"));
        assertTrue(Files.isRegularFile(tempDir.resolve(saved.getStoragePath())));
    }

    @Test
    void shouldReuseExistingFileWhenMd5Matches() throws Exception {
        Path existingPath = tempDir.resolve("tenant/1/cached.bin");
        Files.createDirectories(existingPath.getParent());
        Files.writeString(existingPath, "hello");
        SysFile existing = new SysFile();
        existing.setId(7L);
        existing.setOriginalName("已存在.txt");
        existing.setStoredName("cached.bin");
        existing.setStoragePath("tenant/1/cached.bin");
        existing.setMd5(HELLO_MD5);
        when(fileMapper.selectOne(any())).thenReturn(existing);

        MockMultipartFile multipart = new MockMultipartFile(
                "file", "new.txt", "text/plain", "hello".getBytes(StandardCharsets.UTF_8));
        FileVO vo = fileService.upload(multipart);

        assertEquals(7L, vo.getId());
        assertEquals("已存在.txt", vo.getOriginalName());
        verify(fileMapper, never()).insert(any(SysFile.class));
    }

    @Test
    void shouldVerifyMd5MatchedAndDetectTampering() throws Exception {
        when(fileMapper.selectOne(any())).thenReturn(null);
        when(fileMapper.insert(any(SysFile.class))).thenAnswer(invocation -> {
            SysFile file = invocation.getArgument(0);
            file.setId(100L);
            return 1;
        });
        MockMultipartFile multipart = new MockMultipartFile(
                "file", "a.txt", "text/plain", "hello".getBytes(StandardCharsets.UTF_8));
        fileService.upload(multipart);
        ArgumentCaptor<SysFile> captor = ArgumentCaptor.forClass(SysFile.class);
        verify(fileMapper).insert(captor.capture());
        SysFile saved = captor.getValue();
        saved.setId(100L);
        when(fileMapper.selectById(100L)).thenReturn(saved);

        FileMd5VO matched = fileService.verifyMd5(100L);
        assertTrue(matched.isMatched());
        assertEquals(HELLO_MD5, matched.getActualMd5());

        Path stored = tempDir.resolve(saved.getStoragePath());
        Files.writeString(stored, "tampered");
        FileMd5VO mismatch = fileService.verifyMd5(100L);
        assertFalse(mismatch.isMatched());
        assertNotNull(mismatch.getActualMd5());
    }

    @Test
    void shouldRejectEmptyFileAndDisabledService() {
        MockMultipartFile empty = new MockMultipartFile("file", "empty.txt", "text/plain", new byte[0]);
        BizException emptyEx = assertThrows(BizException.class, () -> fileService.upload(empty));
        assertEquals(ErrorCode.FILE_EMPTY.getCode(), emptyEx.getCode());

        fileProperties.setEnabled(false);
        BizException disabledEx = assertThrows(BizException.class, () -> fileService.upload(empty));
        assertEquals(ErrorCode.FILE_SERVICE_DISABLED.getCode(), disabledEx.getCode());
    }

    @Test
    void shouldForbidDeletingOthersFile() {
        SysFile file = new SysFile();
        file.setId(9L);
        file.setCreateBy(1L);
        when(fileMapper.selectById(9L)).thenReturn(file);
        UserContext.set(LoginUser.builder().userId(2L).roles(Set.of("USER")).build());

        BizException ex = assertThrows(BizException.class, () -> fileService.delete(9L));

        assertEquals(ErrorCode.FILE_DELETE_FORBIDDEN.getCode(), ex.getCode());
        verify(fileMapper, never()).deleteById(any(Long.class));
    }
}
