package ru.otp.fileservice.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import ru.otp.fileservice.exception.GlobalExceptionHandler;
import ru.otp.fileservice.exception.InvalidFilenameException;
import ru.otp.fileservice.exception.UploadFailedException;
import ru.otp.fileservice.service.facade.FileStorageFacade;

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
class FileControllerErrorTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FileStorageFacade fileStorageFacade;

    @Test
    void upload_emptyFile_returns400() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", new byte[0]);
        when(fileStorageFacade.upload(any(), eq("pdfs")))
                .thenThrow(new InvalidFilenameException("Uploaded file is empty"));

        mockMvc.perform(multipart("/api/files/upload").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_FILENAME"));
    }

    @Test
    void upload_storageException_returns500() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "test.pdf",
                "application/pdf", "content".getBytes());
        when(fileStorageFacade.upload(any(), eq("pdfs")))
                .thenThrow(new RuntimeException("Storage error"));

        mockMvc.perform(multipart("/api/files/upload").file(file))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"));
    }

    @Test
    void download_fileNotFound_returns404() throws Exception {
        when(fileStorageFacade.download("missing/path"))
                .thenThrow(new ru.otp.fileservice.exception.FileNotFoundException("missing/path"));

        mockMvc.perform(get("/api/files/download").param("objectName", "missing/path"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("FILE_NOT_FOUND"));
    }

    @Test
    void listFilesByDate_missingDate_returns400() throws Exception {
        mockMvc.perform(get("/api/files/by-date"))
                .andExpect(status().isBadRequest());
    }
}
