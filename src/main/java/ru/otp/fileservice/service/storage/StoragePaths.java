package ru.otp.fileservice.service.storage;

import org.springframework.lang.NonNull;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Утилита для формирования путей хранилища и генерации ID.
 * <p>
 * Заменяет ObjectKeyStrategy и FileIdGenerator единым простым API.
 * Формат путей: {@code subfolder/yyyy-MM-dd/id}
 */
public final class StoragePaths {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;

    private StoragePaths() {
    }

    /**
     * Формирует objectName с датным префиксом: subfolder/yyyy-MM-dd/id
     */
    @NonNull
    public static String objectName(@NonNull String subfolder, @NonNull String id, @NonNull LocalDate date) {
        return subfolder + "/" + date.format(DATE_FMT) + "/" + id;
    }

    /**
     * Legacy путь без даты: subfolder/id
     */
    @NonNull
    public static String legacyObjectName(@NonNull String subfolder, @NonNull String id) {
        return subfolder + "/" + id;
    }

    /**
     * Генерирует уникальный ID файла (32 символа hex)
     */
    @NonNull
    public static String generateId() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
