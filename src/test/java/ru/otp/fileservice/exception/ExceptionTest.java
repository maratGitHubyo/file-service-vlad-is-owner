package ru.otp.fileservice.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExceptionTest {

    @Test
    void fileStorageException_hasMessageAndCause() {
        RuntimeException cause = new RuntimeException("root cause");
        FileStorageException ex = new FileStorageException("test message", cause);

        assertThat(ex.getMessage()).contains("test message");
        assertThat(ex.getCause()).isSameAs(cause);
    }

    @Test
    void fileNotFoundException_hasMessage() {
        FileNotFoundException ex = new FileNotFoundException("file-id");

        assertThat(ex.getMessage()).contains("file-id");
    }

    @Test
    void fileNotFoundException_withCause() {
        RuntimeException cause = new RuntimeException("io error");
        FileNotFoundException ex = new FileNotFoundException("file-id", cause);

        assertThat(ex.getMessage()).contains("file-id");
        assertThat(ex.getCause()).isSameAs(cause);
    }

    @Test
    void uploadFailedException_hasMessageAndCause() {
        RuntimeException cause = new RuntimeException("minio error");
        UploadFailedException ex = new UploadFailedException("file-id", cause);

        assertThat(ex.getMessage()).contains("file-id");
        assertThat(ex.getCause()).isSameAs(cause);
    }

    @Test
    void invalidPageRangeException_hasMessage() {
        InvalidPageRangeException ex = new InvalidPageRangeException("Invalid range 1-10");

        assertThat(ex.getMessage()).contains("Invalid range");
    }

    @Test
    void invalidFilenameException_hasMessage() {
        InvalidFilenameException ex = new InvalidFilenameException("Bad filename");

        assertThat(ex.getMessage()).contains("Bad filename");
    }

    @Test
    void invalidParameterException_hasMessage() {
        InvalidParameterException ex = new InvalidParameterException("Bad param");

        assertThat(ex.getMessage()).contains("Bad param");
    }

    @Test
    void pdfNotFoundException_hasMessage() {
        PdfNotFoundException ex = new PdfNotFoundException("doc-id");

        assertThat(ex.getMessage()).contains("doc-id");
    }

    @Test
    void pdfProcessingException_hasMessageAndCause() {
        RuntimeException cause = new RuntimeException("pdfbox error");
        PdfProcessingException ex = new PdfProcessingException("Processing failed", cause);

        assertThat(ex.getMessage()).contains("Processing failed");
        assertThat(ex.getCause()).isSameAs(cause);
    }

    @Test
    void invalidDateFormatException_hasMessage() {
        InvalidDateFormatException ex = new InvalidDateFormatException("Bad date format");

        assertThat(ex.getMessage()).contains("Bad date format");
    }
}
