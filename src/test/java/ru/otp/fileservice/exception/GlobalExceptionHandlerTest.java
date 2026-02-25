package ru.otp.fileservice.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import ru.otp.fileservice.dto.ErrorResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

    @Mock
    private HttpServletRequest request;

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        when(request.getRequestURI()).thenReturn("/api/files/upload");
    }

    @Test
    void handlePdfNotFound_returns404() {
        ResponseEntity<ErrorResponse> response = handler.handlePdfNotFound(
                new PdfNotFoundException("doc123"), request);

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().code()).isEqualTo("PDF_NOT_FOUND");
        assertThat(response.getBody().path()).isEqualTo("/api/files/upload");
    }

    @Test
    void handleInvalidPageRange_returns400() {
        ResponseEntity<ErrorResponse> response = handler.handleInvalidPageRange(
                new InvalidPageRangeException("Invalid range"), request);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().code()).isEqualTo("INVALID_PAGE_RANGE");
    }

    @Test
    void handleInvalidFilename_returns400() {
        ResponseEntity<ErrorResponse> response = handler.handleInvalidFilename(
                new InvalidFilenameException("Bad name"), request);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().code()).isEqualTo("INVALID_FILENAME");
    }

    @Test
    void handleFileNotFound_returns404() {
        ResponseEntity<ErrorResponse> response = handler.handleFileNotFound(
                new FileNotFoundException("path/to/file"), request);

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getBody().code()).isEqualTo("FILE_NOT_FOUND");
    }

    @Test
    void handleInvalidParameter_returns400() {
        ResponseEntity<ErrorResponse> response = handler.handleInvalidParameter(
                new InvalidParameterException("bad param"), request);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().code()).isEqualTo("INVALID_PARAMETER");
    }

    @Test
    void handlePdfProcessing_returns500() {
        ResponseEntity<ErrorResponse> response = handler.handlePdfProcessing(
                new PdfProcessingException("error", new RuntimeException()), request);

        assertThat(response.getStatusCode().value()).isEqualTo(500);
        assertThat(response.getBody().code()).isEqualTo("PDF_PROCESSING_ERROR");
    }

    @Test
    void handleUnexpected_returns500() {
        ResponseEntity<ErrorResponse> response = handler.handleUnexpected(
                new RuntimeException("unexpected"), request);

        assertThat(response.getStatusCode().value()).isEqualTo(500);
        assertThat(response.getBody().code()).isEqualTo("INTERNAL_ERROR");
    }

    @Test
    void handleInvalidDateFormat_returns400() {
        ResponseEntity<ErrorResponse> response = handler.handleInvalidDateFormat(
                new InvalidDateFormatException("bad format"), request);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().code()).isEqualTo("INVALID_DATE_FORMAT");
    }
}
