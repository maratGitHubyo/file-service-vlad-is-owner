package ru.otp.fileservice.service.pdf;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.InputStreamResource;
import org.springframework.test.util.ReflectionTestUtils;
import ru.otp.fileservice.exception.FileNotFoundException;
import ru.otp.fileservice.exception.InvalidPageRangeException;
import ru.otp.fileservice.service.storage.FileStorageService;
import ru.otp.fileservice.TestPdfUtils;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PdfExtractionServiceTest {

    @Mock
    private FileStorageService storage;

    private PdfExtractionService service;
    private byte[] pdfWith3Pages;

    @BeforeEach
    void setUp() throws Exception {
        service = new PdfExtractionService(storage);
        ReflectionTestUtils.setField(service, "defaultSubfolder", "pdfs");
        pdfWith3Pages = TestPdfUtils.createPdfWithPages(3);
    }

    @Test
    void extractPages_savesNewPdfAndReturnsId() throws Exception {
        when(storage.getFileAsStream(eq("source"), eq("pdfs")))
                .thenReturn(new ByteArrayInputStream(pdfWith3Pages));

        String newId = service.extractPages("source", 1, 2);

        assertThat(newId).hasSize(32);

        ArgumentCaptor<byte[]> bytesCaptor = ArgumentCaptor.forClass(byte[].class);
        verify(storage).saveFileFromBytes(bytesCaptor.capture(), eq("pdfs"), eq(newId));
        assertThat(bytesCaptor.getValue().length).isGreaterThan(0);
    }

    @Test
    void extractPages_invalidRange_throws() throws Exception {
        when(storage.getFileAsStream(eq("source"), eq("pdfs")))
                .thenReturn(new ByteArrayInputStream(pdfWith3Pages));

        assertThatThrownBy(() -> service.extractPages("source", 1, 10))
                .isInstanceOf(InvalidPageRangeException.class);
    }

    @Test
    void extractPagesDirect_returnsInputStreamResource() throws Exception {
        when(storage.getFileAsStream(eq("source"), eq("pdfs")))
                .thenReturn(new ByteArrayInputStream(pdfWith3Pages));

        InputStreamResource result = service.extractPagesDirect("source", 2, 3);

        assertThat(result).isNotNull();
        assertThat(result.getInputStream().readAllBytes().length).isGreaterThan(0);
    }

    @Test
    void extractPagesDirect_sourceNotFound_throws() {
        when(storage.getFileAsStream(eq("missing"), eq("pdfs")))
                .thenThrow(new FileNotFoundException("missing"));

        assertThatThrownBy(() -> service.extractPagesDirect("missing", 1, 1))
                .isInstanceOf(FileNotFoundException.class);
    }
}
