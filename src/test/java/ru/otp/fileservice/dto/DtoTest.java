package ru.otp.fileservice.dto;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DtoTest {

    @Test
    void uploadResponse_createsCorrectly() {
        UploadResponse response = new UploadResponse("id1", "file.pdf", 100L, "pdfs");

        assertThat(response.id()).isEqualTo("id1");
        assertThat(response.originalFilename()).isEqualTo("file.pdf");
        assertThat(response.size()).isEqualTo(100L);
        assertThat(response.subfolder()).isEqualTo("pdfs");
    }

    @Test
    void storedFileInfo_createsCorrectly() {
        StoredFileInfo info = new StoredFileInfo("id", "path/to/file", 200L, "2025-02-19");

        assertThat(info.id()).isEqualTo("id");
        assertThat(info.objectName()).isEqualTo("path/to/file");
        assertThat(info.size()).isEqualTo(200L);
        assertThat(info.uploadDate()).isEqualTo("2025-02-19");
    }

    @Test
    void pdfMetadata_createsCorrectly() {
        PdfMetadata metadata = new PdfMetadata("doc-id", 10);

        assertThat(metadata.safeId()).isEqualTo("doc-id");
        assertThat(metadata.totalPages()).isEqualTo(10);
    }

    @Test
    void pdfMetadata_isLargeDocument() {
        PdfMetadata large = new PdfMetadata("id", 100);
        PdfMetadata small = new PdfMetadata("id", 10);

        assertThat(large.isLargeDocument()).isTrue();
        assertThat(small.isLargeDocument()).isFalse();
    }

    @Test
    void pdfMetadata_canExtractPages() {
        PdfMetadata metadata = new PdfMetadata("id", 50);

        assertThat(metadata.canExtractPages(100)).isTrue();
        assertThat(metadata.canExtractPages(30)).isFalse();
    }

    @Test
    void pdfUploadResult_createsCorrectly() {
        PdfUploadResult result = new PdfUploadResult("id", "file.pdf", 500L, 5);

        assertThat(result.id()).isEqualTo("id");
        assertThat(result.originalFilename()).isEqualTo("file.pdf");
        assertThat(result.size()).isEqualTo(500L);
        assertThat(result.totalPages()).isEqualTo(5);
    }

    @Test
    void pdfPageRange_createsCorrectly() {
        PdfPageRange range = new PdfPageRange("id", "name.pdf", 1, 5, 5);

        assertThat(range.id()).isEqualTo("id");
        assertThat(range.displayName()).isEqualTo("name.pdf");
        assertThat(range.pageStart()).isEqualTo(1);
        assertThat(range.pageEnd()).isEqualTo(5);
        assertThat(range.totalPages()).isEqualTo(5);
    }

    @Test
    void pageCountResponse_createsCorrectly() {
        PageCountResponse response = new PageCountResponse(42);

        assertThat(response.totalPages()).isEqualTo(42);
    }
}
