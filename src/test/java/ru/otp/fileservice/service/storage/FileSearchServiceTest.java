package ru.otp.fileservice.service.storage;

import io.minio.ListObjectsArgs;
import io.minio.MinioClient;
import io.minio.Result;
import io.minio.messages.Item;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.otp.fileservice.dto.StoredFileInfo;
import ru.otp.fileservice.exception.FileStorageException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class FileSearchServiceTest {

    @Mock
    private MinioClient minioClient;

        @InjectMocks
    private FileSearchService service;


    @BeforeEach
    void setUp() {
        try {
            java.lang.reflect.Field field = FileSearchService.class.getDeclaredField("bucket");
            field.setAccessible(true);
            field.set(service, "test-bucket");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
    @Test
    void listAllFiles_returnsFilesWithPrefix() throws Exception {
        Item item1 = mock(Item.class);
        when(item1.objectName()).thenReturn("pdfs/2025-02-19/file1.pdf");
        when(item1.size()).thenReturn(100L);

        Item item2 = mock(Item.class);
        when(item2.objectName()).thenReturn("pdfs/2025-02-19/file2.pdf");
        when(item2.size()).thenReturn(200L);

        Result<Item> result1 = mock(Result.class);
        when(result1.get()).thenReturn(item1);
        Result<Item> result2 = mock(Result.class);
        when(result2.get()).thenReturn(item2);

        List<Result<Item>> results = List.of(result1, result2);
        when(minioClient.listObjects(any(ListObjectsArgs.class)))
                .thenReturn(results);

        List<StoredFileInfo> files = service.listAllFiles("pdfs");

        assertThat(files).hasSize(2);
        assertThat(files.get(0).objectName()).contains("file1.pdf");
        assertThat(files.get(1).objectName()).contains("file2.pdf");
    }

    @Test
    void listAllFiles_subfolderWithSlash_handlesCorrectly() throws Exception {
        when(minioClient.listObjects(any(ListObjectsArgs.class)))
                .thenReturn(List.<Result<Item>>of());

        List<StoredFileInfo> files = service.listAllFiles("pdfs/");

        assertThat(files).isEmpty();
        verify(minioClient).listObjects(any(ListObjectsArgs.class));
    }

    @Test
    void findFilesByDay_filtersByDate() throws Exception {
        Item item = mock(Item.class);
        when(item.objectName()).thenReturn("pdfs/2025-02-19/file.pdf");
        when(item.size()).thenReturn(50L);

        Result<Item> result = mock(Result.class);
        when(result.get()).thenReturn(item);

        when(minioClient.listObjects(any(ListObjectsArgs.class)))
                .thenReturn(List.of(result));

        List<StoredFileInfo> files = service.findFilesByDay("pdfs", LocalDate.of(2025, 2, 19));

        assertThat(files).hasSize(1);
        assertThat(files.get(0).objectName()).contains("2025-02-19");
    }

    @Test
    void findFilesByNamePart_filtersByName() throws Exception {
        Item item1 = mock(Item.class);
        lenient().when(item1.objectName()).thenReturn("pdfs/2025-02-19/invoice.pdf");
        lenient().when(item1.size()).thenReturn(100L);

        Item item2 = mock(Item.class);
        lenient().when(item2.objectName()).thenReturn("pdfs/2025-02-19/report.pdf");
        lenient().when(item2.size()).thenReturn(200L);

        Result<Item> result1 = mock(Result.class);
        when(result1.get()).thenReturn(item1);
        Result<Item> result2 = mock(Result.class);
        lenient().when(result2.get()).thenReturn(item2);

        List<Result<Item>> results = List.of(result1, result2);
        when(minioClient.listObjects(any(ListObjectsArgs.class)))
                .thenReturn(results);

        List<StoredFileInfo> files = service.findFilesByNamePart("invoice");

        assertThat(files).hasSize(1);
        assertThat(files.get(0).objectName()).contains("invoice");
    }

    @Test
    void findFilesByNamePart_caseInsensitive() throws Exception {
        Item item = mock(Item.class);
        when(item.objectName()).thenReturn("pdfs/INVOICE.pdf");
        when(item.size()).thenReturn(100L);

        Result<Item> result = mock(Result.class);
        when(result.get()).thenReturn(item);

        Iterator<Result<Item>> iterator = List.of(result).iterator();
        when(minioClient.listObjects(any(ListObjectsArgs.class)))
                .thenReturn(() -> iterator);

        List<StoredFileInfo> files = service.findFilesByNamePart("invoice");

        assertThat(files).hasSize(1);
    }

    @Test
    void findFilesByNamePart_limitsTo100() throws Exception {
        // Создаем ровно 100 элементов для проверки лимита
        List<Result<Item>> results = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            Item item = mock(Item.class);
            when(item.objectName()).thenReturn("pdfs/file" + i + ".pdf");
            when(item.size()).thenReturn(10L);
            Result<Item> result = mock(Result.class);
            when(result.get()).thenReturn(item);
            results.add(result);
        }
        // Добавляем еще один, чтобы проверить лимит
        Item extraItem = mock(Item.class);
        when(extraItem.objectName()).thenReturn("pdfs/file100.pdf");
        when(extraItem.size()).thenReturn(10L);
        Result<Item> extraResult = mock(Result.class);
        when(extraResult.get()).thenReturn(extraItem);
        results.add(extraResult);

        when(minioClient.listObjects(any(ListObjectsArgs.class)))
                .thenReturn(results);

        List<StoredFileInfo> files = service.findFilesByNamePart("file");

        assertThat(files).hasSize(100);
    }

    @Test
    void listAllFiles_minioException_throwsFileStorageException() throws Exception {
        when(minioClient.listObjects(any(ListObjectsArgs.class)))
                .thenThrow(new RuntimeException("MinIO error"));

        assertThatThrownBy(() -> service.listAllFiles("pdfs"))
                .isInstanceOf(FileStorageException.class)
                .hasMessageContaining("Failed to list files");
    }
}
