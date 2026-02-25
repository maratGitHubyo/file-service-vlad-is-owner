package ru.otp.fileservice.dto;

import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorResponseTest {

    @Test
    void of_createsWithCurrentTimestamp() {
        ErrorResponse response = ErrorResponse.of("ERROR_CODE", "Error message", "/api/test");

        assertThat(response.code()).isEqualTo("ERROR_CODE");
        assertThat(response.message()).isEqualTo("Error message");
        assertThat(response.path()).isEqualTo("/api/test");
        assertThat(response.timestamp()).isNotNull();
        assertThat(response.timestamp()).isBeforeOrEqualTo(OffsetDateTime.now());
    }

    @Test
    void constructor_createsCorrectly() {
        OffsetDateTime timestamp = OffsetDateTime.now();
        ErrorResponse response = new ErrorResponse("CODE", "msg", timestamp, "/path");

        assertThat(response.code()).isEqualTo("CODE");
        assertThat(response.message()).isEqualTo("msg");
        assertThat(response.timestamp()).isEqualTo(timestamp);
        assertThat(response.path()).isEqualTo("/path");
    }
}
