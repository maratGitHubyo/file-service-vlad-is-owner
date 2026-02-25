package ru.otp.fileservice.service.pdf;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import ru.otp.fileservice.dto.PdfMetadata;
import ru.otp.fileservice.exception.PdfNotFoundException;
import ru.otp.fileservice.service.storage.FileStorageService;
import ru.otp.fileservice.TestPdfUtils;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PdfAnalysisServiceTest {

    @Mock
    private FileStorageService storage;

    private PdfAnalysisService service;

    @BeforeEach
    void setUp() {
        service = new PdfAnalysisService(storage);
        ReflectionTestUtils.setField(service, "defaultSubfolder", "pdfs");
    }

    @Test
    void analyze_returnsMetadataWithPageCount() throws Exception {
        byte[] pdfBytes = TestPdfUtils.createPdfWithPages(3);
        when(storage.getFileAsStream(eq("doc123"), eq("pdfs")))
                .thenReturn(new ByteArrayInputStream(pdfBytes));

        PdfMetadata metadata = service.analyze("doc123");

        assertThat(metadata.safeId()).isEqualTo("doc123");
        assertThat(metadata.totalPages()).isEqualTo(3);
    }

    @Test
    void getTotalPages_returnsPageCount() throws Exception {
        byte[] pdfBytes = TestPdfUtils.createPdfWithPages(5);
        when(storage.getFileAsStream(eq("x"), eq("pdfs")))
                .thenReturn(new ByteArrayInputStream(pdfBytes));

        int count = service.getTotalPages("x");

        assertThat(count).isEqualTo(5);
    }

    @Test
    void analyze_fileNotFound_throwsPdfNotFoundException() {
        when(storage.getFileAsStream(eq("missing"), eq("pdfs")))
                .thenThrow(new ru.otp.fileservice.exception.FileNotFoundException("missing"));

        assertThatThrownBy(() -> service.analyze("missing"))
                .isInstanceOf(PdfNotFoundException.class)
                .hasMessageContaining("not found");
    }
}
