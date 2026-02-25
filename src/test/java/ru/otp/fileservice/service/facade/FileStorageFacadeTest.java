package ru.otp.fileservice.service.facade;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.InputStreamResource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import ru.otp.fileservice.dto.StoredFileInfo;
import ru.otp.fileservice.dto.UploadResponse;
import ru.otp.fileservice.exception.InvalidFilenameException;
import ru.otp.fileservice.service.storage.FileStorageService;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileStorageFacadeTest {

    @Mock
    private FileStorageService fileStorageService;

    @InjectMocks
    private FileStorageFacade facade;

    @Test
    void upload_delegatesAndReturnsResponse() {
        MultipartFile file = new MockMultipartFile("file", "test.pdf",
                "application/pdf", "content".getBytes());
        UploadResponse expected = new UploadResponse("id1", "test.pdf", 7, "pdfs");
        when(fileStorageService.storeFile(eq(file), eq("pdfs"))).thenReturn(expected);

        UploadResponse result = facade.upload(file, "pdfs");

        assertThat(result).isEqualTo(expected);
        verify(fileStorageService).storeFile(file, "pdfs");
    }

    @Test
    void upload_emptyFile_throws() {
        MultipartFile file = new MockMultipartFile("file", new byte[0]);

        assertThatThrownBy(() -> facade.upload(file, "pdfs"))
                .isInstanceOf(InvalidFilenameException.class)
                .hasMessageContaining("empty");
    }

    @Test
    void download_returnsDescriptorWithExtractedFilename() {
        String objectName = "pdfs/2025-02-19/abc123";
        InputStreamResource resource = new InputStreamResource(new ByteArrayInputStream("x".getBytes()));
        when(fileStorageService.downloadFile(objectName)).thenReturn(resource);

        FileStorageFacade.DownloadDescriptor desc = facade.download(objectName);

        assertThat(desc.resource()).isSameAs(resource);
        assertThat(desc.filename()).isEqualTo("abc123");
    }

    @Test
    void download_objectNameWithoutSlash_usesFullAsFilename() {
        when(fileStorageService.downloadFile("single")).thenReturn(new InputStreamResource(new ByteArrayInputStream(new byte[0])));

        FileStorageFacade.DownloadDescriptor desc = facade.download("single");

        assertThat(desc.filename()).isEqualTo("single");
    }

    @Test
    void listFiles_delegates() {
        List<StoredFileInfo> expected = List.of(
                new StoredFileInfo("a", "pdfs/2025-02-19/a", 1, "2025-02-19"));
        when(fileStorageService.listFiles("pdfs")).thenReturn(expected);

        List<StoredFileInfo> result = facade.listFiles("pdfs");

        assertThat(result).isEqualTo(expected);
    }

    @Test
    void listFilesByDate_delegates() {
        LocalDate date = LocalDate.of(2025, 2, 19);
        List<StoredFileInfo> expected = List.of();
        when(fileStorageService.listFilesByDate(date, "pdfs")).thenReturn(expected);

        List<StoredFileInfo> result = facade.listFilesByDate(date, "pdfs");

        assertThat(result).isEmpty();
    }

    @Test
    void searchByName_delegates() {
        when(fileStorageService.searchByName("inv", "pdfs")).thenReturn(List.of());

        List<StoredFileInfo> result = facade.searchByName("inv", "pdfs");

        assertThat(result).isEmpty();
    }

    @Test
    void listFiles_nullSubfolder_throws() {
        assertThatThrownBy(() -> facade.listFiles(null))
                .isInstanceOf(NullPointerException.class);
    }
}
