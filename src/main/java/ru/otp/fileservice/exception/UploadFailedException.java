package ru.otp.fileservice.exception;

import org.springframework.lang.NonNull;

/**
 * Исключение при ошибке загрузки файла в хранилище (MinIO, DFS и т.п.).
 */
public class UploadFailedException extends FileStorageException {

    /**
     * Создаёт исключение с контекстом fileId и root cause.
     *
     * @param fileId уникальный идентификатор файла (safeId/UUID)
     * @param cause оригинальное исключение (MinioException, IOException)
     */
    public UploadFailedException(@NonNull String fileId, @NonNull Throwable cause) {
        super("Upload failed for file ID: " + fileId, cause);
    }
}
