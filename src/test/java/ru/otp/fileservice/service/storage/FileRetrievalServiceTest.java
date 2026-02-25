package ru.otp.fileservice.service.storage;

import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.StatObjectArgs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.otp.fileservice.exception.FileNotFoundException;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FileRetrievalServiceTest {

    @Mock
    private MinioClient minioClient;

    @InjectMocks
    private FileRetrievalService service;

    @BeforeEach
    void setUp() {
        try {
            java.lang.reflect.Field field = FileRetrievalService.class.getDeclaredField("bucket");
            field.setAccessible(true);
            field.set(service, "test-bucket");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void getFileAsStream_findsFileAtNewPath() throws Exception {
        String fileId = "abc123";
        String subfolder = "pdfs";
        io.minio.StatObjectResponse statResponse = mock(io.minio.StatObjectResponse.class);
        when(minioClient.statObject(any(StatObjectArgs.class))).thenReturn(statResponse);
        io.minio.GetObjectResponse mockResponse = mock(io.minio.GetObjectResponse.class);
        when(mockResponse.readAllBytes()).thenReturn("content".getBytes());
        when(minioClient.getObject(any(GetObjectArgs.class))).thenReturn(mockResponse);

        InputStream stream = service.getFileAsStream(fileId, subfolder);

        assertThat(new String(stream.readAllBytes())).isEqualTo("content");
        verify(minioClient).statObject(any(StatObjectArgs.class));
    }

    @Test
    void getFileAsStream_newPathFails_triesLegacyPath() throws Exception {
        String fileId = "abc123";
        String subfolder = "pdfs";
        doThrow(new RuntimeException("not found")).when(minioClient).statObject(any());
        io.minio.GetObjectResponse mockResponse = mock(io.minio.GetObjectResponse.class);
        when(mockResponse.readAllBytes()).thenReturn("legacy content".getBytes());
        when(minioClient.getObject(any(GetObjectArgs.class))).thenReturn(mockResponse);

        InputStream stream = service.getFileAsStream(fileId, subfolder);

        assertThat(new String(stream.readAllBytes())).isEqualTo("legacy content");
        verify(minioClient, times(1)).getObject(any(GetObjectArgs.class));
    }

    @Test
    void getFileAsStream_bothPathsFail_throwsFileNotFoundException() throws Exception {
        String fileId = "missing";
        String subfolder = "pdfs";
        doThrow(new RuntimeException()).when(minioClient).statObject(any());
        doThrow(new RuntimeException()).when(minioClient).getObject(any(GetObjectArgs.class));

        assertThatThrownBy(() -> service.getFileAsStream(fileId, subfolder))
                .isInstanceOf(FileNotFoundException.class);
    }

    @Test
    void getFileAsStreamByFullPath_returnsStream() throws Exception {
        String path = "pdfs/2025-02-19/file.pdf";
        io.minio.GetObjectResponse mockResponse = mock(io.minio.GetObjectResponse.class);
        when(mockResponse.readAllBytes()).thenReturn("file content".getBytes());
        when(minioClient.getObject(any(GetObjectArgs.class))).thenReturn(mockResponse);

        InputStream stream = service.getFileAsStreamByFullPath(path);

        assertThat(new String(stream.readAllBytes())).isEqualTo("file content");
    }

    @Test
    void getFileAsStreamByFullPath_notFound_throws() throws Exception {
        String path = "missing/path";
        doThrow(new RuntimeException()).when(minioClient).getObject(any(GetObjectArgs.class));

        assertThatThrownBy(() -> service.getFileAsStreamByFullPath(path))
                .isInstanceOf(FileNotFoundException.class);
    }

    @Test
    void downloadFileByFullPath_returnsInputStreamResource() throws Exception {
        String path = "pdfs/file.pdf";
        io.minio.GetObjectResponse mockResponse = mock(io.minio.GetObjectResponse.class);
        when(mockResponse.readAllBytes()).thenReturn("content".getBytes());
        when(minioClient.getObject(any(GetObjectArgs.class))).thenReturn(mockResponse);

        var resource = service.downloadFileByFullPath(path);

        assertThat(resource).isNotNull();
        assertThat(new String(resource.getInputStream().readAllBytes())).isEqualTo("content");
    }
}

