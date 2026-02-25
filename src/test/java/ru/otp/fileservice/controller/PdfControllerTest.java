package ru.otp.fileservice.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import ru.otp.fileservice.dto.PdfMetadata;
import ru.otp.fileservice.dto.PdfPageRange;
import ru.otp.fileservice.dto.PdfUploadResult;
import ru.otp.fileservice.exception.GlobalExceptionHandler;
import ru.otp.fileservice.service.facade.PdfFacadeService;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = PdfController.class,
        excludeAutoConfiguration = {SecurityAutoConfiguration.class, OAuth2ResourceServerAutoConfiguration.class}
)
@Import(GlobalExceptionHandler.class)
class PdfControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PdfFacadeService pdfFacadeService;

    // PdfController не имеет метода upload - он есть только в FileController

    @Test
    void getPageCount_returnsPageCount() throws Exception {
        when(pdfFacadeService.getPageCount("doc-id")).thenReturn(10);

        mockMvc.perform(get("/api/pdf/doc-id/pages"))
                .andExpect(status().isOk())
                .andExpect(content().string("10"));
    }

    @Test
    void downloadPages_returnsPdfContent() throws Exception {
        InputStreamResource resource = new InputStreamResource(
                new java.io.ByteArrayInputStream("pdf content".getBytes()));
        when(pdfFacadeService.downloadPages("doc-id", 1, 3)).thenReturn(resource);

        mockMvc.perform(get("/api/pdf/doc-id/download/1-3"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
    }

    @Test
    void savePages_returnsPdfPageRange() throws Exception {
        PdfPageRange range = new PdfPageRange("new-id", "doc_pages_1-3.pdf", 1, 3, 3);
        when(pdfFacadeService.savePages("source-id", 1, 3)).thenReturn(range);

        mockMvc.perform(post("/api/pdf/source-id/save-pages/1-3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("new-id"))
                .andExpect(jsonPath("$.totalPages").value(3));
    }
}
