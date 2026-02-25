package ru.otp.fileservice.service.storage;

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

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MinioFileStorageServiceTest {

    @Mock
    private FileUploadService uploadService;

    @Mock
    private FileRetrievalService retrievalService;

    @Mock
    private FileSearchService searchService;

    @InjectMocks
    private MinioFileStorageService service;

    @Test
    void storeFile_delegatesToUploadService() {
        MultipartFile file = new MockMultipartFile("file", "test.pdf",
                "application/pdf", "x".getBytes());
        UploadResponse expected = new UploadResponse("id1", "test.pdf", 1, "pdfs");
        when(uploadService.storeFile(file, "pdfs")).thenReturn(expected);

        UploadResponse result = service.storeFile(file, "pdfs");

        assertThat(result).isEqualTo(expected);
    }

    @Test
    void saveOriginalFile_delegatesToUploadService() {
        MultipartFile file = new MockMultipartFile("file", "x.pdf",
                "application/pdf", "x".getBytes());
        when(uploadService.saveOriginalFile(file, "raw", "my-id")).thenReturn("my-id");

        String id = service.saveOriginalFile(file, "raw", "my-id");

        assertThat(id).isEqualTo("my-id");
    }

    @Test
    void downloadFile_delegatesToRetrievalService() {
        InputStreamResource resource = new InputStreamResource(new ByteArrayInputStream(new byte[0]));
        when(retrievalService.downloadFileByFullPath("path/to/file")).thenReturn(resource);

        InputStreamResource result = service.downloadFile("path/to/file");

        assertThat(result).isSameAs(resource);
    }

    @Test
    void getFileAsStream_delegatesToRetrievalService() {
        InputStream stream = new ByteArrayInputStream(new byte[0]);
        when(retrievalService.getFileAsStream("fileId", "pdfs")).thenReturn(stream);

        InputStream result = service.getFileAsStream("fileId", "pdfs");

        assertThat(result).isSameAs(stream);
    }

    @Test
    void saveFileFromBytes_delegatesToUploadService() {
        byte[] bytes = "content".getBytes();
        service.saveFileFromBytes(bytes, "pdfs", "new-id");

        verify(uploadService).saveFileFromBytes(bytes, "pdfs", "new-id");
    }

    @Test
    void listFiles_delegatesToSearchService() {
        List<StoredFileInfo> expected = List.of(
                new StoredFileInfo("a", "pdfs/2025-02-19/a", 1, "2025-02-19"));
        when(searchService.listAllFiles("pdfs")).thenReturn(expected);

        List<StoredFileInfo> result = service.listFiles("pdfs");

        assertThat(result).isEqualTo(expected);
    }

    @Test
    void listFilesByDate_delegatesToSearchService() {
        LocalDate date = LocalDate.of(2025, 2, 19);
        when(searchService.findFilesByDay("pdfs", date)).thenReturn(List.of());

        List<StoredFileInfo> result = service.listFilesByDate(date, "pdfs");

        assertThat(result).isEmpty();
    }

    @Test
    void searchByName_delegatesToSearchService() {
        when(searchService.findFilesByNamePart("inv")).thenReturn(List.of());

        List<StoredFileInfo> result = service.searchByName("inv", "pdfs");

        assertThat(result).isEmpty();
    }
}
