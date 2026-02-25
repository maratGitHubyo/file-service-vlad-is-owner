package ru.otp.fileservice.service.storage;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class StoragePathsTest {

    @Test
    void objectName_buildsDatedPath() {
        String result = StoragePaths.objectName("pdfs", "abc123", LocalDate.of(2025, 2, 19));

        assertThat(result).isEqualTo("pdfs/2025-02-19/abc123");
    }

    @Test
    void legacyObjectName_buildsPathWithoutDate() {
        String result = StoragePaths.legacyObjectName("raw", "file-id-xyz");

        assertThat(result).isEqualTo("raw/file-id-xyz");
    }

    @Test
    void generateId_returns32CharHexString() {
        String id = StoragePaths.generateId();

        assertThat(id).hasSize(32);
        assertThat(id).matches("[a-f0-9]{32}");
        assertThat(id).doesNotContain("-");
    }

    @Test
    void generateId_returnsUniqueValues() {
        String id1 = StoragePaths.generateId();
        String id2 = StoragePaths.generateId();

        assertThat(id1).isNotEqualTo(id2);
    }
}
