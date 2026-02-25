package ru.otp.fileservice.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import ru.otp.fileservice.exception.GlobalExceptionHandler;
import ru.otp.fileservice.dto.StoredFileInfo;
import ru.otp.fileservice.dto.UploadResponse;
import ru.otp.fileservice.service.facade.FileStorageFacade;

import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = FileController.class,
        excludeAutoConfiguration = {SecurityAutoConfiguration.class, OAuth2ResourceServerAutoConfiguration.class}
)
@Import(GlobalExceptionHandler.class)
class FileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FileStorageFacade fileStorageFacade;

    @Test
    void upload_returnsUploadResponse() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "test.pdf",
                "application/pdf", "content".getBytes());
        UploadResponse response = new UploadResponse("id1", "test.pdf", 7, "pdfs");
        when(fileStorageFacade.upload(any(), eq("pdfs"))).thenReturn(response);

        mockMvc.perform(multipart("/api/files/upload").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("id1"))
                .andExpect(jsonPath("$.originalFilename").value("test.pdf"));
    }

    @Test
    void download_returnsFileContent() throws Exception {
        FileStorageFacade.DownloadDescriptor descriptor = new FileStorageFacade.DownloadDescriptor(
                new org.springframework.core.io.InputStreamResource(new java.io.ByteArrayInputStream("content".getBytes())),
                "abc.pdf",
                MediaType.APPLICATION_OCTET_STREAM
        );
        when(fileStorageFacade.download("pdfs/2025-02-19/abc")).thenReturn(descriptor);

        mockMvc.perform(get("/api/files/download").param("objectName", "pdfs/2025-02-19/abc"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("abc.pdf")));
    }

    @Test
    void listFiles_returnsList() throws Exception {
        List<StoredFileInfo> files = List.of(
                new StoredFileInfo("a", "pdfs/2025-02-19/a", 10, "2025-02-19"));
        when(fileStorageFacade.listFiles("pdfs")).thenReturn(files);

        mockMvc.perform(get("/api/files/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].objectName").value("pdfs/2025-02-19/a"));
    }

    @Test
    void listFilesByDate_returnsFilteredList() throws Exception {
        when(fileStorageFacade.listFilesByDate(
                java.time.LocalDate.of(2025, 2, 19), "pdfs")).thenReturn(List.of());

        mockMvc.perform(get("/api/files/by-date")
                        .param("uploadDate", "2025-02-19"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void searchByName_returnsMatches() throws Exception {
        when(fileStorageFacade.searchByName("invoice", "pdfs")).thenReturn(List.of());

        mockMvc.perform(get("/api/files/search/name")
                        .param("namePart", "invoice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }
}