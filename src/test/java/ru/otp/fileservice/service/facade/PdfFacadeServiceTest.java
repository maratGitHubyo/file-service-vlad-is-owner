package ru.otp.fileservice.service.facade;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.InputStreamResource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import ru.otp.fileservice.dto.PdfMetadata;
import ru.otp.fileservice.dto.PdfPageRange;
import ru.otp.fileservice.dto.PdfUploadResult;
import ru.otp.fileservice.dto.UploadResponse;
import ru.otp.fileservice.service.pdf.PdfAnalysisService;
import ru.otp.fileservice.service.pdf.PdfExtractionService;
import ru.otp.fileservice.service.storage.FileStorageService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PdfFacadeServiceTest {

    @Mock
    private FileStorageService storage;

    @Mock
    private PdfAnalysisService analysisService;

    @Mock
    private PdfExtractionService extractionService;

    @InjectMocks
    private PdfFacadeService facade;

    @Test
    void upload_delegatesAndReturnsResult() {
        MultipartFile file = new MockMultipartFile("file", "doc.pdf",
                "application/pdf", "content".getBytes());
        UploadResponse uploadResp = new UploadResponse("id1", "doc.pdf", 7, "pdfs");
        when(storage.storeFile(eq(file), eq("pdfs"))).thenReturn(uploadResp);
        when(analysisService.analyze("id1")).thenReturn(new PdfMetadata("id1", 5));

        PdfUploadResult result = facade.upload(file, "pdfs");

        assertThat(result.id()).isEqualTo("id1");
        assertThat(result.originalFilename()).isEqualTo("doc.pdf");
        assertThat(result.size()).isEqualTo(7);
        assertThat(result.totalPages()).isEqualTo(5);
    }

    @Test
    void getPageCount_delegatesToAnalysis() {
        when(analysisService.analyze("doc-id")).thenReturn(new PdfMetadata("doc-id", 10));

        int count = facade.getPageCount("doc-id");

        assertThat(count).isEqualTo(10);
    }

    @Test
    void downloadPages_delegatesToExtraction() {
        InputStreamResource resource = new InputStreamResource(new java.io.ByteArrayInputStream(new byte[0]));
        when(extractionService.extractPagesDirect("doc", 1, 3)).thenReturn(resource);

        InputStreamResource result = facade.downloadPages("doc", 1, 3);

        assertThat(result).isSameAs(resource);
    }

    @Test
    void savePages_delegatesAndReturnsPdfPageRange() {
        when(extractionService.extractPages("source", 1, 2)).thenReturn("new-id");

        PdfPageRange result = facade.savePages("source", 1, 2);

        assertThat(result.id()).isEqualTo("new-id");
        assertThat(result.displayName()).contains("1-2");
        assertThat(result.totalPages()).isEqualTo(2);
    }
}
