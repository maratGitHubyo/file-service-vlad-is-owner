package ru.otp.fileservice.service.storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.InputStreamResource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import ru.otp.fileservice.dto.StoredFileInfo;
import ru.otp.fileservice.dto.UploadResponse;
import ru.otp.fileservice.exception.FileNotFoundException;
import ru.otp.fileservice.exception.FileStorageException;
import ru.otp.fileservice.exception.UploadFailedException;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DfsFileStorageServiceTest {

    @TempDir
    Path tempDir;

    private DfsFileStorageService service;

    @BeforeEach
    void setUp() {
        service = new DfsFileStorageService(tempDir);
    }

    @Test
    void storeFile_savesFileAndReturnsUploadResponse() throws Exception {
        MultipartFile file = new MockMultipartFile("file", "test.pdf",
                "application/pdf", "content".getBytes());

        UploadResponse response = service.storeFile(file, "pdfs");

        assertThat(response.id()).hasSize(32);
        assertThat(response.originalFilename()).isEqualTo("test.pdf");
        assertThat(response.size()).isEqualTo(7);
        assertThat(response.subfolder()).isEqualTo("pdfs");

        Path expectedPath = tempDir.resolve("pdfs").resolve(LocalDate.now().toString());
        assertThat(Files.exists(expectedPath)).isTrue();
    }

    @Test
    void storeFile_emptyFile_throws() {
        MultipartFile file = new MockMultipartFile("file", new byte[0]);

        assertThatThrownBy(() -> service.storeFile(file, "pdfs"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("empty");
    }

    @Test
    void saveOriginalFile_savesWithGivenId() throws Exception {
        MultipartFile file = new MockMultipartFile("file", "doc.pdf",
                "application/pdf", "bytes".getBytes());

        String id = service.saveOriginalFile(file, "raw", "my-id-123");

        assertThat(id).isEqualTo("my-id-123");
        Path filePath = tempDir.resolve("raw").resolve(LocalDate.now().toString()).resolve("my-id-123");
        assertThat(Files.readAllBytes(filePath)).containsExactly("bytes".getBytes());
    }

    @Test
    void downloadFile_returnsInputStreamResource() throws Exception {
        Path subdir = tempDir.resolve("pdfs").resolve("2025-02-19");
        Files.createDirectories(subdir);
        Path filePath = subdir.resolve("abc");
        Files.write(filePath, "content".getBytes());

        InputStreamResource resource = service.downloadFile("pdfs/2025-02-19/abc");

        assertThat(resource).isNotNull();
        assertThat(new String(resource.getInputStream().readAllBytes())).isEqualTo("content");
    }

    @Test
    void downloadFile_notFound_throws() {
        assertThatThrownBy(() -> service.downloadFile("missing/path"))
                .isInstanceOf(FileNotFoundException.class);
    }

    @Test
    void getFileAsStream_findsFileInSubfolder() throws Exception {
        Path subdir = tempDir.resolve("pdfs").resolve("2025-02-19");
        Files.createDirectories(subdir);
        Path filePath = subdir.resolve("myfile.pdf");
        Files.write(filePath, "pdf content".getBytes());

        try (InputStream is = service.getFileAsStream("myfile.pdf", "pdfs")) {
            assertThat(new String(is.readAllBytes())).isEqualTo("pdf content");
        }
    }

    @Test
    void getFileAsStream_subfolderNotExists_throws() {
        assertThatThrownBy(() -> service.getFileAsStream("file", "nonexistent"))
                .isInstanceOf(FileNotFoundException.class);
    }

    @Test
    void saveFileFromBytes_savesCorrectly() throws Exception {
        byte[] bytes = "pdf bytes".getBytes();

        service.saveFileFromBytes(bytes, "processed", "saved-id");

        Path filePath = tempDir.resolve("processed").resolve(LocalDate.now().toString()).resolve("saved-id");
        assertThat(Files.readAllBytes(filePath)).containsExactly(bytes);
    }

    @Test
    void saveFileFromBytes_emptyArray_throws() {
        assertThatThrownBy(() -> service.saveFileFromBytes(new byte[0], "x", "id"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("empty");
    }

    @Test
    void listFiles_returnsStoredFileInfo() throws Exception {
        Path subdir = tempDir.resolve("pdfs").resolve("2025-02-19");
        Files.createDirectories(subdir);
        Files.write(subdir.resolve("a.pdf"), "a".getBytes());
        Files.write(subdir.resolve("b.pdf"), "bb".getBytes());

        List<StoredFileInfo> list = service.listFiles("pdfs");

        assertThat(list).hasSize(2);
        assertThat(list).extracting(StoredFileInfo::objectName)
                .containsExactlyInAnyOrder("pdfs/2025-02-19/a.pdf", "pdfs/2025-02-19/b.pdf");
    }

    @Test
    void listFiles_emptySubfolder_returnsEmptyList() {
        assertThat(service.listFiles("empty")).isEmpty();
    }

    @Test
    void listFilesByDate_filtersByDate() throws Exception {
        Path subdir = tempDir.resolve("pdfs").resolve("2025-02-19");
        Files.createDirectories(subdir);
        Files.write(subdir.resolve("today.pdf"), "x".getBytes());
        Path otherDate = tempDir.resolve("pdfs").resolve("2025-02-18");
        Files.createDirectories(otherDate);
        Files.write(otherDate.resolve("yesterday.pdf"), "y".getBytes());

        List<StoredFileInfo> list = service.listFilesByDate(LocalDate.of(2025, 2, 19), "pdfs");

        assertThat(list).hasSize(1);
        assertThat(list.get(0).objectName()).contains("today.pdf");
    }

    @Test
    void searchByName_filtersByNamePart() throws Exception {
        Path subdir = tempDir.resolve("pdfs").resolve("2025-02-19");
        Files.createDirectories(subdir);
        Files.write(subdir.resolve("invoice.pdf"), "x".getBytes());
        Files.write(subdir.resolve("report.pdf"), "y".getBytes());

        List<StoredFileInfo> list = service.searchByName("invoice", "pdfs");

        assertThat(list).hasSize(1);
        assertThat(list.get(0).objectName()).contains("invoice");
    }
}
