package ru.otp.fileservice.service.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.otp.fileservice.exception.InvalidFilenameException;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class FilenameValidationServiceTest {

    @InjectMocks
    private FilenameValidationService service;

    @Test
    void validate_validFilename_succeeds() {
        assertThatCode(() -> service.validate("invoice.pdf")).doesNotThrowAnyException();
        assertThatCode(() -> service.validate("document_2025.pdf")).doesNotThrowAnyException();
        assertThatCode(() -> service.validate("file-name.xlsx")).doesNotThrowAnyException();
    }

    @Test
    void validate_emptyOrBlank_throws() {
        assertThatThrownBy(() -> service.validate(""))
                .isInstanceOf(InvalidFilenameException.class)
                .hasMessageContaining("null or empty");

        assertThatThrownBy(() -> service.validate("   "))
                .isInstanceOf(InvalidFilenameException.class);
    }

    @Test
    void validate_forbiddenCharacters_throws() {
        assertThatThrownBy(() -> service.validate("file name.pdf"))
                .isInstanceOf(InvalidFilenameException.class)
                .hasMessageContaining("forbidden");

        assertThatThrownBy(() -> service.validate("path/to/file.pdf"))
                .isInstanceOf(InvalidFilenameException.class);

        assertThatThrownBy(() -> service.validate("file*.pdf"))
                .isInstanceOf(InvalidFilenameException.class);

        assertThatThrownBy(() -> service.validate("document:copy.pdf"))
                .isInstanceOf(InvalidFilenameException.class);
    }
}
