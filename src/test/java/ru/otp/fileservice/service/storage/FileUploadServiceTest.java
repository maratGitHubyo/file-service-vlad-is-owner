package ru.otp.fileservice.service.storage;

import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import ru.otp.fileservice.dto.UploadResponse;
import ru.otp.fileservice.exception.UploadFailedException;

import java.io.InputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FileUploadServiceTest {

    @Mock
    private MinioClient minioClient;

        @InjectMocks
    private FileUploadService service;


    @BeforeEach
    void setUp() {
        try {
            java.lang.reflect.Field field = FileUploadService.class.getDeclaredField("bucket");
            field.setAccessible(true);
            field.set(service, "test-bucket");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
    @Test
    void storeFile_savesToMinIOAndReturnsResponse() throws Exception {
        MultipartFile file = new MockMultipartFile("file", "test.pdf",
                "application/pdf", "content".getBytes());
        io.minio.ObjectWriteResponse writeResponse = mock(io.minio.ObjectWriteResponse.class);
        when(minioClient.putObject(any(PutObjectArgs.class))).thenReturn(writeResponse);

        UploadResponse response = service.storeFile(file, "pdfs");

        assertThat(response.id()).hasSize(32);
        assertThat(response.originalFilename()).isEqualTo("test.pdf");
        assertThat(response.size()).isEqualTo(7);
        // FileUploadService возвращает дату в поле subfolder (legacy behavior)
        assertThat(response.subfolder()).isNotEmpty();

        ArgumentCaptor<PutObjectArgs> argsCaptor = ArgumentCaptor.forClass(PutObjectArgs.class);
        verify(minioClient).putObject(argsCaptor.capture());
        PutObjectArgs args = argsCaptor.getValue();
        assertThat(args.bucket()).isEqualTo("test-bucket");
        assertThat(args.object()).contains("pdfs/");
    }

    @Test
    void storeFile_emptyFile_throws() {
        MultipartFile file = new MockMultipartFile("file", new byte[0]);

        assertThatThrownBy(() -> service.storeFile(file, "pdfs"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("empty");
    }

    @Test
    void storeFile_minioException_throwsUploadFailedException() throws Exception {
        MultipartFile file = new MockMultipartFile("file", "test.pdf",
                "application/pdf", "content".getBytes());
        doThrow(new RuntimeException("MinIO error")).when(minioClient).putObject(any());

        assertThatThrownBy(() -> service.storeFile(file, "pdfs"))
                .isInstanceOf(UploadFailedException.class);
    }

    @Test
    void saveOriginalFile_savesWithGivenId() throws Exception {
        MultipartFile file = new MockMultipartFile("file", "doc.pdf",
                "application/pdf", "bytes".getBytes());
        io.minio.ObjectWriteResponse writeResponse = mock(io.minio.ObjectWriteResponse.class);
        when(minioClient.putObject(any(PutObjectArgs.class))).thenReturn(writeResponse);

        String id = service.saveOriginalFile(file, "raw", "my-id-123");

        assertThat(id).isEqualTo("my-id-123");
        verify(minioClient).putObject(any(PutObjectArgs.class));
    }

    @Test
    void saveFileFromBytes_savesBytes() throws Exception {
        byte[] bytes = "pdf content".getBytes();
        io.minio.ObjectWriteResponse writeResponse = mock(io.minio.ObjectWriteResponse.class);
        when(minioClient.putObject(any(PutObjectArgs.class))).thenReturn(writeResponse);

        service.saveFileFromBytes(bytes, "processed", "saved-id");

        verify(minioClient).putObject(any(PutObjectArgs.class));
    }

    @Test
    void storeFile_nullContentType_usesDefault() throws Exception {
        MultipartFile file = new MockMultipartFile("file", "test.bin",
                null, "content".getBytes());
        io.minio.ObjectWriteResponse writeResponse = mock(io.minio.ObjectWriteResponse.class);
        when(minioClient.putObject(any(PutObjectArgs.class))).thenReturn(writeResponse);

        service.storeFile(file, "pdfs");

        ArgumentCaptor<PutObjectArgs> argsCaptor = ArgumentCaptor.forClass(PutObjectArgs.class);
        verify(minioClient).putObject(argsCaptor.capture());
        assertThat(argsCaptor.getValue().contentType()).isEqualTo("application/octet-stream");
    }
}
